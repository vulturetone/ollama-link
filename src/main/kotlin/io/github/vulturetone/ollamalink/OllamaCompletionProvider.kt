package io.github.vulturetone.ollamalink

import com.intellij.codeInsight.inline.completion.InlineCompletionEvent
import com.intellij.codeInsight.inline.completion.InlineCompletionProvider
import com.intellij.codeInsight.inline.completion.InlineCompletionProviderID
import com.intellij.codeInsight.inline.completion.InlineCompletionRequest
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionGrayTextElement
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSingleSuggestion
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSuggestion
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSuggestionUpdateManager
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSuggestionUpdateManager.UpdateResult
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionVariant
import com.intellij.openapi.application.readAction
import com.intellij.openapi.diagnostic.logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

class OllamaCompletionProvider : InlineCompletionProvider {
    override val id = InlineCompletionProviderID("OllamaLink")

    override fun isEnabled(event: InlineCompletionEvent): Boolean =
        OllamaLinkSettings.getInstance().state.enabled &&
            (event is InlineCompletionEvent.DocumentChange || event is InlineCompletionEvent.DirectCall)

    /**
     * The platform's default handling. Any edit the user makes to a shown suggestion (typing over it, backspace) also
     * stops [SuggestionRestorer] from bringing it back, since the line it remembers no longer matches.
     */
    override val suggestionUpdateManager = object : InlineCompletionSuggestionUpdateManager {
        private val default = InlineCompletionSuggestionUpdateManager.Default()

        override fun update(event: InlineCompletionEvent, variant: InlineCompletionVariant.Snapshot): UpdateResult =
            default.update(event, variant).also { if (it != UpdateResult.Same) SuggestionRestorer.forget() }
    }

    override suspend fun getSuggestion(request: InlineCompletionRequest): InlineCompletionSuggestion {
        if (request.event is InlineCompletionEvent.DirectCall) {
            val restored = readAction {
                val (before, after) = SuggestionRestorer.caretLine(request.document, request.endOffset)
                SuggestionRestorer.take(request.editor, request.document.modificationStamp, before, after)
            }
            if (restored != null) return suggestion(restored)
        }

        val settings = OllamaLinkSettings.getInstance().state
        // The platform cancels this coroutine when the user types again, so the debounce is just a delay.
        delay(settings.debounceMs.toLong())

        val context = readAction {
            val text = request.document.charsSequence
            val caret = request.endOffset.coerceIn(0, text.length)
            val before = settings.contextChars
            val after = settings.contextChars / 4
            Context(
                text.substring((caret - before).coerceAtLeast(0), caret),
                text.substring(caret, (caret + after).coerceAtMost(text.length)),
                SuggestionRestorer.caretLine(request.document, caret),
                request.document.modificationStamp,
            )
        }
        val prefix = context.prefix
        val suffix = context.suffix

        val completion = try {
            OllamaClient.complete(settings, LanguagePrimer.apply(request.file.name, prefix), suffix)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LOG.warn("Ollama request failed: ${e.message}")
            return InlineCompletionSuggestion.Empty
        }

        val line = (if (settings.singleLine) completion.substringBefore('\n') else completion).trimEnd()
        val text = CompletionText.trimOverlap(line, suffix.substringBefore('\n'))
        if (text.isBlank()) return InlineCompletionSuggestion.Empty
        SuggestionRestorer.remember(request.editor, context.stamp, context.line.first, context.line.second, text)
        return suggestion(text)
    }

    private fun suggestion(text: String) =
        InlineCompletionSingleSuggestion.build { emit(InlineCompletionGrayTextElement(text)) }

    private class Context(val prefix: String, val suffix: String, val line: Pair<String, String>, val stamp: Long)

    private companion object {
        val LOG = logger<OllamaCompletionProvider>()
    }
}
