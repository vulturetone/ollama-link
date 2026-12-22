package io.github.vulturetone.ollamalink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    private fun removed(oldBefore: String, oldAfter: String, newBefore: String, newAfter: String) =
        CompletionText.whitespaceRemovedBeforeCaret(oldBefore, oldAfter, newBefore, newAfter)

    @Test fun reportsStrippedSpaceBeforeCaret() = assertEquals(" ", removed("// swap ", "", "// swap", ""))

    @Test fun reportsStrippedTabsAndSpaces() = assertEquals("\t  ", removed("x :=\t  ", "", "x :=", ""))

    @Test fun unchangedLineGivesEmptyString() = assertEquals("", removed("// swap ", ")", "// swap ", ")"))

    @Test fun ignoresTrailingWhitespaceStrippedAfterCaret() = assertEquals(" ", removed("a ", "  ", "a", ""))

    @Test fun rejectsRemovedNonWhitespace() = assertNull(removed("foo(x", "", "foo(", ""))

    @Test fun rejectsTextAddedBeforeCaret() = assertNull(removed("// swap ", "", "// swap x", ""))

    @Test fun rejectsChangedTextAfterCaret() = assertNull(removed("f(", ")", "f(", "))"))

    @Test fun rejectsReindentedLine() = assertNull(removed("    x = ", "", "  x = ", ""))
}
