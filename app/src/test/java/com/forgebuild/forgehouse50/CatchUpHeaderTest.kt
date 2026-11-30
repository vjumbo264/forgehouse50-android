package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.ProgressDay
import com.forgebuild.forgehouse50.data.ProgressResponse
import com.forgebuild.forgehouse50.data.ReadingSession
import com.forgebuild.forgehouse50.ui.read.ReaderChromeLogic
import org.junit.Assert.*
import org.junit.Test

/** Regression (Nov 30): Today card showed Day 36 while the member was catching up on days 19+20. */
class CatchUpHeaderTest {
    private fun prog() = ProgressResponse(days = listOf(
        ProgressDay(day_number = 19, assignment = "Acts 12 – Acts 16", chapter_count = 5),
        ProgressDay(day_number = 20, assignment = "Acts 17 – Acts 21", chapter_count = 5),
    ))

    @Test fun catchUpHeadlinesOutstandingDaysNotToday() {
        val plan = ReadingSession.SessionPlan(days = listOf(19, 20), catchup = true, backlogCount = 18)
        val h = ReadingSession.catchUpHeader(plan, prog())!!
        assertEquals("Day 19 + 20 of 50", h.label)
        assertEquals(listOf(19 to "Acts 12 – Acts 16", 20 to "Acts 17 – Acts 21"), h.lines)
        assertEquals(10, h.chapterCount)
    }

    @Test fun noHeaderWhenNotCatchingUp() {
        assertNull(ReadingSession.catchUpHeader(ReadingSession.SessionPlan(days = listOf(36), catchup = false), prog()))
        assertNull(ReadingSession.catchUpHeader(null, prog()))
    }

    @Test fun waveOnlyWhileFingerDragging() {
        assertEquals(1f, ReaderChromeLogic.waveAmplitude(true, true), 0f)
        assertEquals(0f, ReaderChromeLogic.waveAmplitude(false, true), 0f)
        assertEquals(0f, ReaderChromeLogic.waveAmplitude(true, false), 0f)
    }

    @Test fun endNotReachedWhileChaptersStillLoadingOrNotAtBottom() {
        val base = { loaded: Boolean, bottom: Boolean -> com.forgebuild.forgehouse50.data.ReadingCompletionLogic.shouldMarkEndReached(
            isSentinelVisible = true, isScrollInProgress = true, dayLoaded = true, alreadyReached = false,
            userGestureSeen = true, restoring = false, allChaptersLoaded = loaded, atBottom = bottom) }
        assertFalse(base(false, true))
        assertFalse(base(true, false))
        assertTrue(base(true, true))
    }

    @Test fun timerAloneNeverEnablesComplete() {
        assertFalse(com.forgebuild.forgehouse50.data.ReadingCompletionLogic.canMarkComplete(314, false))
        assertTrue(com.forgebuild.forgehouse50.data.ReadingCompletionLogic.canMarkComplete(314, true))
    }
}
