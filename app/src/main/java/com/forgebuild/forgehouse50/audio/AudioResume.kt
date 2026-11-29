package com.forgebuild.forgehouse50.audio

import android.content.Context

/** A saved audio playback position for one chapter of one translation. */
data class SavedAudioPosition(val positionMs: Long, val fingerprint: String)

/**
 * Pure rules for remembering where a member stopped listening (m6).
 * - Saved per chapter key (translation + book + chapter), locally.
 * - Never saved at the very start or within the last few seconds (chapter finished).
 * - Ignored when the audio file changed (different checksum after a re-download).
 * - Restoring only positions the audio paused at; callers must never auto-play.
 */
object AudioResumePolicy {
    const val MIN_SAVE_MS = 3_000L
    const val END_WINDOW_MS = 3_000L
    const val SAVE_INTERVAL_MS = 5_000L

    fun shouldSave(positionMs: Long, durationMs: Long): Boolean {
        if (positionMs < MIN_SAVE_MS) return false
        if (durationMs > 0L && durationMs - positionMs <= END_WINDOW_MS) return false
        return true
    }

    /** The position to restore, or null when there is nothing valid to resume from. */
    fun restorePosition(saved: SavedAudioPosition?, currentFingerprint: String, durationMs: Long): Long? {
        if (saved == null) return null
        if (saved.fingerprint != currentFingerprint) return null
        if (!shouldSave(saved.positionMs, durationMs)) return null
        return saved.positionMs
    }

    fun resumeLabel(positionMs: Long): String = "Resume from ${AudioLogic.formatDurationMs(positionMs)}"
}

interface AudioPositionStorage {
    fun get(key: String): SavedAudioPosition?
    fun put(key: String, value: SavedAudioPosition)
    fun remove(key: String)
}

class AudioResumeStore(private val storage: AudioPositionStorage) {
    fun save(chapterKey: String, positionMs: Long, durationMs: Long, fingerprint: String) {
        if (AudioResumePolicy.shouldSave(positionMs, durationMs)) {
            storage.put(chapterKey, SavedAudioPosition(positionMs, fingerprint))
        }
    }

    fun clear(chapterKey: String) = storage.remove(chapterKey)

    /** Returns the position to resume from; drops stale entries (file changed). */
    fun restore(chapterKey: String, fingerprint: String, durationMs: Long): Long? {
        val saved = storage.get(chapterKey) ?: return null
        if (saved.fingerprint != fingerprint) {
            storage.remove(chapterKey)
            return null
        }
        return AudioResumePolicy.restorePosition(saved, fingerprint, durationMs)
    }
}

class PrefsAudioPositionStorage(context: Context) : AudioPositionStorage {
    private val prefs = context.applicationContext.getSharedPreferences("audio_resume_positions", Context.MODE_PRIVATE)
    override fun get(key: String): SavedAudioPosition? {
        val raw = prefs.getString("pos:$key", null) ?: return null
        val i = raw.indexOf('|')
        if (i <= 0) return null
        val ms = raw.substring(0, i).toLongOrNull() ?: return null
        return SavedAudioPosition(ms, raw.substring(i + 1))
    }
    override fun put(key: String, value: SavedAudioPosition) {
        prefs.edit().putString("pos:$key", "${value.positionMs}|${value.fingerprint}").apply()
    }
    override fun remove(key: String) { prefs.edit().remove("pos:$key").apply() }
}
