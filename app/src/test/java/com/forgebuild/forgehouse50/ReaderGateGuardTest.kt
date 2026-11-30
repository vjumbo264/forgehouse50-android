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

/** n2 (FH-008): the gate is derived from the current layout + a user-driven flag, never from a scroll-event edge. */
class ReaderEndGateTest {
    private fun end(sentinel: Boolean = true, scrolling: Boolean = false, loaded: Boolean = true, already: Boolean = false,
                    gesture: Boolean = true, restoring: Boolean = false, all: Boolean = true) =
        ReadingCompletionLogic.shouldMarkEndReached(sentinel, scrolling, loaded, already, gesture, restoring, all)

    @Test fun stoppingExactlyAtTheEndStillCounts() = assertTrue(end(scrolling = false))
    @Test fun restoredEndPositionAloneNeverUnlocks() = assertFalse(end(gesture = false))
    @Test fun realScrollAfterRestoreUnlocksImmediately() { assertFalse(end(gesture = false)); assertTrue(end(gesture = true)) }
    @Test fun notBeforeEveryChapterOfTheDayIsLoaded() = assertFalse(end(all = false))
    @Test fun endOfChapterOneIsNotEndOfDay() = assertFalse(end(sentinel = false))
    @Test fun latchStaysAfterLayoutChange() = assertTrue(end(sentinel = false, gesture = false, already = true))
    @Test fun timerFirstThenEndEnablesAtTheEnd() {
        assertFalse(ReadingCompletionLogic.canMarkComplete(22 * 60, end(sentinel = false)))
        assertTrue(ReadingCompletionLogic.canMarkComplete(22 * 60, end()))
    }
    @Test fun endFirstThenTimerEnablesExactlyAtFiveMinutes() {
        assertFalse(ReadingCompletionLogic.canMarkComplete(299, true))
        assertTrue(ReadingCompletionLogic.canMarkComplete(300, true))
    }
    @Test fun dayLatchesAreSeparate() {
        val s = com.forgebuild.forgehouse50.data.InMemoryReaderPositionStorage()
        s.setReachedEnd("u", 19, true)
        assertTrue(s.hasReachedEnd("u", 19)); assertFalse(s.hasReachedEnd("u", 20))
    }
}
