package io.github.vulturetone.ollamalink

/**
 * A short example of a language, sent before the code. Small local models know little Odin and drift into Go without
 * one, especially in a new file. The text never changes between requests, so Ollama reuses its evaluated context.
 */
object LanguagePrimer {
    private val odin by lazy { LanguagePrimer::class.java.getResource("/primers/primer.odin")!!.readText() }

    /** [prefix] with the primer and the file name in front for `.odin` files, unchanged for other files. */
    fun apply(fileName: String, prefix: String): String =
        if (fileName.endsWith(".odin")) "$odin// Odin source file: $fileName\n$prefix" else prefix
}
