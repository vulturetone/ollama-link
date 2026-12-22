package io.github.vulturetone.ollamalink

import com.intellij.codeInsight.inline.completion.session.InlineCompletionSession
import com.intellij.ide.DataManager
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.runReadActionBlocking
import com.intellij.openapi.command.CommandEvent
import com.intellij.openapi.command.CommandListener
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.actionSystem.EditorActionManager
import java.lang.ref.WeakReference

/**
 * Brings a suggestion back after an edit the user did not type removes it, such as Reformat on Save stripping the
 * space just typed before the caret (issue #3). The platform hides a suggestion on any such edit without asking the
 * provider. After each command, if the caret line changed only by whitespace removed right before the caret, the
 * same text is shown again with that whitespace put back in front, so accepting it restores the line as typed.
 *
 * Edits the user makes while a suggestion shows (typing, backspace) go through the provider's update manager, which
 * calls [forget], so those are never undone.
 */
internal object SuggestionRestorer {
    /** A formatter that keeps changing the line would otherwise bring the suggestion back forever. */
    private const val MAX_RESTORES = 3

    /** The platform's "call inline completion" editor action, which asks the providers again via a direct call. */
    private const val CALL_ACTION_ID = "CallInlineCompletionAction"

    private data class Shown(
        val editor: WeakReference<Editor>,
        val stamp: Long,
        val lineBefore: String,
        val lineAfter: String,
        val text: String,
        val restores: Int,
        /** Set while a restore is on its way to the provider: the text to show, and the line it expects. */
        val restore: Restore? = null,
    )

    private data class Restore(val text: String, val lineBefore: String, val lineAfter: String)

    @Volatile
    private var shown: Shown? = null

    /** Caret line split at [offset]. Needs read access. */
    fun caretLine(document: Document, offset: Int): Pair<String, String> {
        val line = document.getLineNumber(offset)
        val text = document.immutableCharSequence
        return text.substring(document.getLineStartOffset(line), offset) to
            text.substring(offset, document.getLineEndOffset(line))
    }

    /** Records a suggestion the provider returned. [restores] counts how often this one has been brought back. */
    fun remember(editor: Editor, stamp: Long, lineBefore: String, lineAfter: String, text: String, restores: Int = 0) {
        shown = Shown(WeakReference(editor), stamp, lineBefore, lineAfter, text, restores)
    }

    fun forget() {
        shown = null
    }

    /**
     * For a direct call this class triggered: the text to show again, if the caret line in [editor] is still what the
     * restore expects. Records it as the shown suggestion. Null for any other call.
     */
    fun take(editor: Editor, stamp: Long, lineBefore: String, lineAfter: String): String? {
        val s = shown ?: return null
        val r = s.restore ?: return null
        if (s.editor.get() !== editor || r.lineBefore != lineBefore || r.lineAfter != lineAfter) return null
        remember(editor, stamp, lineBefore, lineAfter, r.text, s.restores + 1)
        return r.text
    }

    /** Runs on the EDT after a command, once the platform has finished hiding anything the command invalidated. */
    private fun restoreIfInvalidated() {
        val s = shown ?: return
        val editor = s.editor.get()
        if (editor == null || editor.isDisposed) return forget()
        if (s.restore != null) return
        // Still showing, or a new request is already running for whatever the user did.
        if (InlineCompletionSession.getOrNull(editor) != null) return
        val document = editor.document
        // Unchanged document: hidden by Escape, focus or caret movement, which the user meant.
        if (document.modificationStamp == s.stamp || s.restores >= MAX_RESTORES) return forget()
        val (before, after) = runReadActionBlocking { caretLine(document, editor.caretModel.offset) }
        val removed = CompletionText.whitespaceRemovedBeforeCaret(s.lineBefore, s.lineAfter, before, after)
            ?: return forget()
        val call = EditorActionManager.getInstance().getActionHandler(CALL_ACTION_ID) ?: return forget()
        shown = s.copy(restore = Restore(removed + s.text, before, after))
        call.execute(editor, editor.caretModel.currentCaret, DataManager.getInstance().getDataContext(editor.contentComponent))
    }

    class CommandWatcher : CommandListener {
        override fun commandFinished(event: CommandEvent) {
            if (shown == null) return
            ApplicationManager.getApplication().invokeLater(::restoreIfInvalidated)
        }
    }
}
