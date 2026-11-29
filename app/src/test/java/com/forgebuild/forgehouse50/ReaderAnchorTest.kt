package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.ChapterShape
import com.forgebuild.forgehouse50.data.InMemoryReaderAnchorStorage
import com.forgebuild.forgehouse50.data.ReaderAnchor
import com.forgebuild.forgehouse50.data.ReaderAnchorLogic
import com.forgebuild.forgehouse50.data.ReadingCompletionLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderAnchorTest {
    private val chapters = listOf("Acts" to 10, "Acts" to 11, "1 John" to 1)

    /** Different translations have different verse counts / intros / attribution: indices differ, anchors don't. */
    private fun keys(introCount: Int, versesPerChapter: Int, attr: Boolean) =
        ReaderAnchorLogic.buildKeys(chapters) { ChapterShape(introCount, (1..versesPerChapter).toList(), attr) }

    @Test fun `anchor from a verse key parses book chapter verse and offset permille`() {
        val a = ReaderAnchorLogic.anchorFor("v_1 John_1_7", 50, 200, now = 1)!!
        assertEquals(ReaderAnchor("1 John", 1, 7, 250, 1), a)
        assertEquals(ReaderAnchor("Acts", 10, 0, 0, 5), ReaderAnchorLogic.anchorFor("ch_head_Acts_10", 0, 100, now = 5))
        assertEquals(ReaderAnchor.CHAPTER_END, ReaderAnchorLogic.anchorFor("ch_attr_Acts_11", 0, 100)!!.verse)
        assertNull(ReaderAnchorLogic.anchorFor("day_end_sentinel_3", 0, 100))
        assertNull(ReaderAnchorLogic.anchorFor(null, 0, 100))
    }

    @Test fun `restores to the same verse after a translation change even though item indices differ`() {
        val a = ReaderAnchorLogic.anchorFor("v_Acts_11_9", 0, 100)!!
        val kjv = keys(introCount = 0, versesPerChapter = 30, attr = true)
        val tlb = keys(introCount = 2, versesPerChapter = 30, attr = false)
        val i1 = ReaderAnchorLogic.resolveIndex(a, kjv)!!
        val i2 = ReaderAnchorLogic.resolveIndex(a, tlb)!!
        assertEquals("v_Acts_11_9", kjv[i1]); assertEquals("v_Acts_11_9", tlb[i2])
        assertTrue(i1 != i2)
    }

    @Test fun `missing verse falls back to the next verse then the last verse then the chapter heading`() {
        val k = ReaderAnchorLogic.buildKeys(chapters) { ChapterShape(0, listOf(1, 2, 4), true) }
        assertEquals("v_Acts_10_4", k[ReaderAnchorLogic.resolveIndex(ReaderAnchor("Acts", 10, 3), k)!!])
        assertEquals("v_Acts_10_4", k[ReaderAnchorLogic.resolveIndex(ReaderAnchor("Acts", 10, 99), k)!!])
        assertEquals("ch_head_Acts_10", k[ReaderAnchorLogic.resolveIndex(ReaderAnchor("Acts", 10, 0), k)!!])
        assertEquals("ch_attr_Acts_10", k[ReaderAnchorLogic.resolveIndex(ReaderAnchor("Acts", 10, ReaderAnchor.CHAPTER_END), k)!!])
        assertNull(ReaderAnchorLogic.resolveIndex(ReaderAnchor("Romans", 1, 1), k))
    }

    @Test fun `waits until all chapters up to the anchor chapter are loaded`() {
        val a = ReaderAnchor("Acts", 11, 5)
        assertFalse(ReaderAnchorLogic.isReadyToRestore(a, chapters) { it == ("Acts" to 11) })
        assertTrue(ReaderAnchorLogic.isReadyToRestore(a, chapters) { it.second != 1 || it.first != "1 John" })
    }

    @Test fun `positions are stored per member and per day and reset on completion`() {
        val s = InMemoryReaderAnchorStorage()
        s.save("u1", 5, ReaderAnchor("Acts", 10, 3)); s.save("u1", 6, ReaderAnchor("Acts", 11, 9)); s.save("u2", 5, ReaderAnchor("Acts", 10, 20))
        assertEquals(3, s.get("u1", 5)!!.verse); assertEquals(9, s.get("u1", 6)!!.verse); assertEquals(20, s.get("u2", 5)!!.verse)
        s.clear("u1", 5)
        assertNull(s.get("u1", 5)); assertNotNull(s.get("u1", 6)); assertNotNull(s.get("u2", 5))
    }

    @Test fun `a restored end position never unlocks mark complete by itself`() {
        // programmatic restore: scroll "in progress" and sentinel visible, but no user gesture yet
        assertFalse(ReadingCompletionLogic.shouldMarkEndReached(true, true, true, false, userGestureSeen = false))
        assertFalse(ReadingCompletionLogic.shouldMarkEndReached(true, true, true, false, userGestureSeen = true, restoring = true))
        // genuine user scroll to the end still works
        assertTrue(ReadingCompletionLogic.shouldMarkEndReached(true, true, true, false, userGestureSeen = true))
        // a persisted flag from a real earlier scroll remains valid
        assertTrue(ReadingCompletionLogic.shouldMarkEndReached(false, false, true, true, userGestureSeen = false))
        // and the timer gate is unchanged: end reached alone is not enough without 5 minutes
        assertFalse(ReadingCompletionLogic.canMarkComplete(120, true))
    }
}
