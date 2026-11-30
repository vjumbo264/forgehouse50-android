package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.InMemoryTimerStorage
import com.forgebuild.forgehouse50.data.ReaderIdle
import com.forgebuild.forgehouse50.data.ReaderIdleController
import com.forgebuild.forgehouse50.data.ReadingTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** n1 (FH-007): inactivity pause, fake clock. */
class ReaderIdleTest {
    private val clock = FakeMonotonicClock(5_000L)
    private fun idle(startPaused: Boolean = false) = ReaderIdleController(clock, startPaused = startPaused)
    private fun timer() = ReadingTimer("u", 1, InMemoryTimerStorage(), clock, FakeWallClock(), idleTimeoutMs = ReaderIdle.IDLE_TIMEOUT_MS)

    @Test fun idleConstantIsOneMinute() = assertEquals(60_000L, ReaderIdle.IDLE_TIMEOUT_MS)

    @Test fun noActivityForSixtySecondsPauses() {
        val c = idle()
        clock.advance(59_999); assertFalse(c.poll(false)); assertFalse(c.isPaused)
        clock.advance(1); assertTrue(c.poll(false)); assertTrue(c.isPaused)
        assertFalse("pause starts exactly once", c.poll(false))
    }

    @Test fun activityBeforeSixtySecondsKeepsRunning() {
        val c = idle()
        clock.advance(50_000); c.onUserActivity()
        clock.advance(50_000); assertFalse(c.poll(false))
        clock.advance(10_000); assertTrue(c.poll(false))
    }

    @Test fun programmaticScrollAudioProgressAndTimersDoNotResetDeadline() {
        val c = idle()
        // Those sources never call onUserActivity(); only time passes.
        repeat(12) { clock.advance(5_000) }
        assertTrue(c.poll(true))
    }

    @Test fun activityWhileOverlayShownIsIgnoredAndTapResumes() {
        val c = idle(); clock.advance(60_000); c.poll(false)
        c.onUserActivity(); assertTrue(c.isPaused)
        c.dismiss(); assertFalse(c.isPaused)
        clock.advance(59_000); assertFalse(c.poll(false))   // deadline restarted at the tap
        clock.advance(1_000); assertTrue(c.poll(false))
    }

    @Test fun audioMatrix() {
        val playing = idle(); clock.advance(60_000); playing.poll(true)
        assertTrue("was playing -> resumes", playing.dismiss())
        val userPaused = idle(); clock.advance(60_000); userPaused.poll(false)
        assertFalse("user paused it -> stays paused", userPaused.dismiss())
        val none = idle(); clock.advance(60_000); none.poll(false)
        assertFalse(none.dismiss())
    }

    @Test fun backgroundThenQuickReturnContinues() {
        val c = idle(); clock.advance(10_000)
        c.onBackground(); clock.advance(20_000)
        assertFalse(c.onForeground()); assertFalse(c.isPaused)
    }

    @Test fun backgroundOverSixtySecondsShowsOverlayWithoutAudioResume() {
        val c = idle(); c.onBackground(); clock.advance(61_000)
        assertTrue(c.onForeground()); assertTrue(c.isPaused)
        assertFalse(c.dismiss())
    }

    @Test fun noPollingWhileBackgrounded() {
        val c = idle(); c.onBackground(); clock.advance(120_000)
        assertFalse(c.poll(true))
    }

    @Test fun recreationWhileOverlayShownShowsItAgain() {
        val c = idle(startPaused = true)
        assertTrue(c.isPaused)
    }

    @Test fun noTimeAccruesWhilePaused() {
        val t = timer(); val c = idle()
        t.start()
        var secs = 0
        repeat(60) { clock.advance(1000); c.onUserActivity(); t.onInteraction(); secs = t.tick() }
        assertEquals(60, secs)
        clock.advance(60_000)                     // idle minute
        assertTrue(c.poll(false)); t.pause()      // overlay shown, timer paused
        val atPause = t.getReadingSeconds()
        repeat(600) { clock.advance(1000); t.tick() }   // 10 minutes under the overlay
        assertEquals(atPause, t.getReadingSeconds())
        c.dismiss(); t.start()
        clock.advance(5_000); assertEquals(atPause + 5, t.tick())
    }
}
