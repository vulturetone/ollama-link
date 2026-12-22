package io.github.vulturetone.ollamalink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePrimerTest {
    @Test fun leavesOtherLanguagesAlone() = assertEquals("x", LanguagePrimer.apply("main.rs", "x"))

    @Test fun putsOdinExampleBeforeTheCode() {
        val prompt = LanguagePrimer.apply("spell.odin", "package game\n")
        assertTrue(prompt.contains(":: proc"))
        assertTrue(prompt.endsWith("// Odin source file: spell.odin\npackage game\n"))
    }
}
