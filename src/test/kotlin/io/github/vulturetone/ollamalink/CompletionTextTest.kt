package io.github.vulturetone.ollamalink

import org.junit.Assert.assertEquals
import org.junit.Test

class CompletionTextTest {
    private fun trim(completion: String, rest: String) = CompletionText.trimOverlap(completion, rest)

    @Test fun dropsClosingParenAlreadyAfterCaret() = assertEquals("baz", trim("baz)", ")"))

    @Test fun dropsWholeBracketSequence() = assertEquals("a, b", trim("a, b)];", ")];"))

    @Test fun dropsOnlyTheRepeatedTail() = assertEquals("baz)", trim("baz))", ")"))

    @Test fun keepsCompletionThatDoesNotRepeatTheRest() = assertEquals("baz)", trim("baz)", "]"))

    @Test fun emptiesCompletionThatIsOnlyTheExistingBrackets() = assertEquals("", trim("))", "))"))

    @Test fun matchesAfterLeadingSpaceInRest() = assertEquals("baz", trim("baz )", " )"))

    @Test fun leavesWhitespaceOnlyRepeatAlone() = assertEquals("x ", trim("x ", " y"))

    @Test fun doesNotCutInsideAWord() = assertEquals("list", trim("list", "t.size"))

    @Test fun dropsRepeatedWordThatStartsAtABoundary() = assertEquals("bar ", trim("bar foo)", "foo)"))

    @Test fun nothingAfterCaretLeavesCompletionAlone() = assertEquals("baz)", trim("baz)", ""))
}
