package io.github.vulturetone.ollamalink

import com.intellij.codeInsight.inline.completion.InlineCompletionEvent
import com.intellij.codeInsight.inline.completion.InlineCompletionProvider
import com.intellij.codeInsight.inline.completion.InlineCompletionProviderID
import com.intellij.codeInsight.inline.completion.InlineCompletionRequest
import com.intellij.codeInsight.inline.completion.elements.InlineCompletionGrayTextElement
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSingleSuggestion
import com.intellij.codeInsight.inline.completion.suggestion.InlineCompletionSuggestion
import com.intellij.openapi.application.readAction
import com.intellij.openapi.diagnostic.logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

class OllamaCompletionProvider : InlineCompletionProvider {
    override val id = InlineCompletionProviderID("OllamaLink")

    override fun isEnabled(event: InlineCompletionEvent): Boolean =
        OllamaLinkSettings.getInstance().state.enabled &&
            (event is InlineCompletionEvent.DocumentChange || event is InlineCompletionEvent.DirectCall)

    override suspend fun getSuggestion(request: InlineCompletionRequest): InlineCompletionSuggestion {
        val settings = OllamaLinkSettings.getInstance().state
        // The platform cancels this coroutine when the user types again, so the debounce is just a delay.
        delay(settings.debounceMs.toLong())

        val (prefix, suffix) = readAction {
            val text = request.document.charsSequence
            val caret = request.endOffset.coerceIn(0, text.length)
            val before = settings.contextChars
            val after = settings.contextChars / 4
            text.substring((caret - before).coerceAtLeast(0), caret) to
                text.substring(caret, (caret + after).coerceAtMost(text.length))
        }

        val completion = try {
            OllamaClient.complete(settings, prefix, suffix)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LOG.warn("Ollama request failed: ${e.message}")
            return InlineCompletionSuggestion.Empty
        }

        val line = (if (settings.singleLine) completion.substringBefore('\n') else completion).trimEnd()
        val text = CompletionText.trimOverlap(line, suffix.substringBefore('\n'))
        if (text.isBlank()) return InlineCompletionSuggestion.Empty
        return InlineCompletionSingleSuggestion.build { emit(InlineCompletionGrayTextElement(text)) }
    }

    private companion object {
        val LOG = logger<OllamaCompletionProvider>()
    }
}
