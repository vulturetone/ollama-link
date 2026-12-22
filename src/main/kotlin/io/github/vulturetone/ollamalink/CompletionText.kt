package io.github.vulturetone.ollamalink

object CompletionText {
    /**
     * Drops from the end of [completion] the part that repeats the start of [restOfLine], the text after the caret on
     * its line. The line ends up as prefix + completion + restOfLine, so without this a completion that runs on to the
     * closing brackets already there would show them twice.
     *
     * The repeated part is never cut out of the middle of a word, and a repeat of only whitespace is left alone.
     */
    fun trimOverlap(completion: String, restOfLine: String): String {
        for (k in minOf(completion.length, restOfLine.length) downTo 1) {
            val start = completion.length - k
            if (!completion.regionMatches(start, restOfLine, 0, k)) continue
            if (restOfLine.substring(0, k).isBlank()) continue
            if (start > 0 && completion[start - 1].isWordChar() && restOfLine[0].isWordChar()) continue
            return completion.substring(0, start)
        }
        return completion
    }

    /**
     * Compares the caret line before ([oldBefore], [oldAfter]) and after ([newBefore], [newAfter]) an edit the user did
     * not make. If the only change is spaces or tabs removed right before the caret, such as a formatter stripping the
     * space just typed, returns the removed text ("" when the line is unchanged). Otherwise returns null. Trailing
     * whitespace after the caret is ignored, since a formatter may strip that too.
     */
    fun whitespaceRemovedBeforeCaret(oldBefore: String, oldAfter: String, newBefore: String, newAfter: String): String? {
        if (oldAfter.trimEnd() != newAfter.trimEnd() || !oldBefore.startsWith(newBefore)) return null
        val removed = oldBefore.substring(newBefore.length)
        return removed.takeIf { r -> r.all { it == ' ' || it == '\t' } }
    }

    private fun Char.isWordChar() = isLetterOrDigit() || this == '_'
}
