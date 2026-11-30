package com.forgebuild.forgehouse50.data

/** n1 (FH-007): the one place the Reader's idle time lives. Change it here only. */
object ReaderIdle {
    const val IDLE_TIMEOUT_MS: Long = 60_000L
}

/**
 * Pure idle/pause state for the Reader. Only a genuine member touch/drag/scroll may call [onUserActivity].
 * Programmatic scrolling, restored positions, audio progress and timers must never call it.
 * The reading timer and the audio player are driven by the caller from the results (no Android types here).
 */
class ReaderIdleController(
    private val clock: MonotonicClock,
    private val timeoutMs: Long = ReaderIdle.IDLE_TIMEOUT_MS,
    startPaused: Boolean = false,
    resumeAudioOnContinue: Boolean = false,
) {
    private var lastActivityAt: Long = clock.elapsedRealtime()
    private var inBackground: Boolean = false

    var isPaused: Boolean = startPaused
        private set
    var resumeAudioOnContinue: Boolean = resumeAudioOnContinue
        private set

    /** Genuine interaction. While the overlay is up the overlay tap handles continuing, so this is ignored. */
    fun onUserActivity() {
        if (!isPaused && !inBackground) lastActivityAt = clock.elapsedRealtime()
    }

    fun isIdleExpired(): Boolean =
        !isPaused && !inBackground && clock.elapsedRealtime() - lastActivityAt >= timeoutMs

    /** Call periodically. Returns true exactly once, at the moment the pause starts. */
    fun poll(audioPlaying: Boolean): Boolean {
        if (!isIdleExpired()) return false
        isPaused = true
        resumeAudioOnContinue = audioPlaying
        return true
    }

    /** Member tapped the overlay. Returns true if audio should be resumed (it was playing when we paused it). */
    fun dismiss(): Boolean {
        if (!isPaused) return false
        isPaused = false
        lastActivityAt = clock.elapsedRealtime()
        val resume = resumeAudioOnContinue
        resumeAudioOnContinue = false
        return resume
    }

    fun onBackground() { inBackground = true }

    /**
     * Returns true when the overlay must be shown on return (more than the idle time passed since the last touch).
     * Audio is never auto-resumed after a background trip.
     */
    fun onForeground(): Boolean {
        if (!inBackground) return false
        inBackground = false
        if (!isPaused && clock.elapsedRealtime() - lastActivityAt >= timeoutMs) {
            isPaused = true
            resumeAudioOnContinue = false
        }
        return isPaused
    }
}
