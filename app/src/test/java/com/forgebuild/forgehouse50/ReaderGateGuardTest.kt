package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.ReadingCompletionLogic
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** u0 guard: the reader redesign must never change the completion gate. */
class ReaderGateGuardTest {
    private fun end(sentinel: Boolean = true, scrolling: Boolean = true, loaded: Boolean = true,
                    already: Boolean = false, gesture: Boolean = true, restoring: Boolean = false) =
        ReadingCompletionLogic.shouldMarkEndReached(sentinel, scrolling, loaded, already, gesture, restoring)

    @Test fun needsBothFiveMinutesAndRealEnd() {
        assertFalse(ReadingCompletionLogic.canMarkComplete(299, true))
        assertFalse(ReadingCompletionLogic.canMarkComplete(900, false))
        assertTrue(ReadingCompletionLogic.canMarkComplete(300, true))
        assertTrue(ReadingCompletionLogic.MINIMUM_READING_SECONDS == 300)
    }
    @Test fun programmaticScrollNeverCountsAsEnd() {
        assertFalse(end(gesture = false))            // jump / chapter picker, no finger gesture
        assertFalse(end(restoring = true))           // saved position restore
        assertFalse(end(sentinel = false))
        assertFalse(end(loaded = false))
    }
    @Test fun realUserScrollToEndCounts() { assertTrue(end()) }
    @Test fun helperNamesOnlyTheMissingPart() {
        assertTrue(ReadingCompletionLogic.completionHelperText(17, false).contains("4:43"))
        assertTrue(ReadingCompletionLogic.completionHelperText(300, false).contains("Scroll"))
        assertTrue(ReadingCompletionLogic.completionHelperText(300, true).isEmpty())
    }
}
