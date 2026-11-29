package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.audio.AudioPositionStorage
import com.forgebuild.forgehouse50.audio.AudioResumePolicy
import com.forgebuild.forgehouse50.audio.AudioResumeStore
import com.forgebuild.forgehouse50.audio.SavedAudioPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AudioResumeTest {
    private class FakeStorage : AudioPositionStorage {
        val map = HashMap<String, SavedAudioPosition>()
        override fun get(key: String) = map[key]
        override fun put(key: String, value: SavedAudioPosition) { map[key] = value }
        override fun remove(key: String) { map.remove(key) }
    }
    private val dur = 600_000L

    @Test fun `saves and restores per chapter and per translation`() {
        val st = FakeStorage(); val store = AudioResumeStore(st)
        store.save("KJV|Acts|11", 83_000, dur, "sha-a")
        store.save("NIV|Acts|11", 12_000, dur, "sha-b")
        store.save("KJV|Acts|12", 44_000, dur, "sha-c")
        assertEquals(83_000L, store.restore("KJV|Acts|11", "sha-a", dur))
        assertEquals(12_000L, store.restore("NIV|Acts|11", "sha-b", dur))
        assertEquals(44_000L, store.restore("KJV|Acts|12", "sha-c", dur))
        assertNull(store.restore("TLB|Acts|11", "x", dur))
    }

    @Test fun `does not save the very start or the last seconds`() {
        val store = AudioResumeStore(FakeStorage())
        store.save("k", 1_000, dur, "f")
        assertNull(store.restore("k", "f", dur))
        store.save("k", dur - 2_000, dur, "f")
        assertNull(store.restore("k", "f", dur))
        store.save("k", dur - 10_000, dur, "f")
        assertEquals(dur - 10_000, store.restore("k", "f", dur))
    }

    @Test fun `finished chapter is cleared so next listen starts at zero`() {
        val store = AudioResumeStore(FakeStorage())
        store.save("k", 90_000, dur, "f")
        store.clear("k")
        assertNull(store.restore("k", "f", dur))
    }

    @Test fun `start over forgets the position`() {
        val st = FakeStorage(); val store = AudioResumeStore(st)
        store.save("k", 90_000, dur, "f")
        store.clear("k") // what startOver() does
        assertTrue(st.map.isEmpty())
    }

    @Test fun `re-downloaded file with a different checksum resets and drops the stale entry`() {
        val st = FakeStorage(); val store = AudioResumeStore(st)
        store.save("k", 90_000, dur, "old-sha")
        assertNull(store.restore("k", "new-sha", dur))
        assertTrue("stale entry removed", st.map.isEmpty())
    }

    @Test fun `resume label formatting`() {
        assertEquals("Resume from 1:23", AudioResumePolicy.resumeLabel(83_000))
        assertEquals("Resume from 0:05", AudioResumePolicy.resumeLabel(5_000))
    }

    @Test fun `periodic save interval is five seconds`() {
        assertEquals(5_000L, AudioResumePolicy.SAVE_INTERVAL_MS)
    }

    @Test fun `preload never starts playback and never touches reading credit`() {
        // Source-level guard: the restore path must not call play() or the reading timer.
        val src = listOf("app/src/main/java", "src/main/java").map { File(it, "com/forgebuild/forgehouse50/audio/AudioPlayerController.kt") }
            .first { it.exists() }.readText()
        val body = src.substringAfter("fun preloadSavedPosition").substringBefore("fun startOver")
        assertTrue("preload must not call play()", !Regex("\\.play\\(\\)").containsMatchIn(body))
        assertTrue("preload keeps playWhenReady false", body.contains("playWhenReady = false"))
        assertTrue(!src.contains("ReadingTimer."))
    }
}
