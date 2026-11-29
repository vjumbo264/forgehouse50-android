package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.ui.read.*
import org.junit.Assert.*
import org.junit.Test

class ReaderChromeLogicTest {
    private fun scroll(a: ReaderChromeLogic.Acc, dy: Float, user: Boolean = true, top: Boolean = false, end: Boolean = false, pin: Boolean = false) =
        ReaderChromeLogic.onScroll(a, dy, user, top, end, pin)
    private val shown = ReaderChromeLogic.Acc()

    @Test fun scrollingDownHidesAndUpShows() {
        var a = scroll(shown, -30f); assertFalse(a.visible)
        a = scroll(a, 30f); assertTrue(a.visible)
    }
    @Test fun smallJitterDoesNotHide() { assertTrue(scroll(shown, -10f).visible) }
    @Test fun programmaticScrollNeverChangesBars() {
        val hidden = ReaderChromeLogic.Acc(visible = false)
        assertFalse(scroll(hidden, 500f, user = false).visible)
        assertTrue(scroll(shown, -900f, user = false).visible)
    }
    @Test fun alwaysShownAtTopNearEndAndWhenPinned() {
        assertTrue(scroll(shown, -100f, top = true).visible)
        assertTrue(scroll(shown, -100f, end = true).visible)
        assertTrue(scroll(shown, -100f, pin = true).visible)
    }
    @Test fun tapTogglesButNotWhenPinned() {
        assertFalse(ReaderChromeLogic.onTapToggle(shown, false).visible)
        assertTrue(ReaderChromeLogic.onTapToggle(ReaderChromeLogic.Acc(false), false).visible)
        assertTrue(ReaderChromeLogic.onTapToggle(shown, true).visible)
    }
    @Test fun titleAndRemaining() {
        assertEquals("Acts 12 · 1/5", ReaderChromeLogic.title("Acts", 12, 0, 5))
        assertEquals("17 verses · 4 chapters left", ReaderChromeLogic.remainingLine(17, 4))
        assertEquals("1 verse · 1 chapter left", ReaderChromeLogic.remainingLine(1, 1))
        assertEquals("3 verses left", ReaderChromeLogic.remainingLine(3, 0))
    }
    @Test fun waveOnlyWhileScrollingAndAnimationsOn() {
        assertEquals(1f, ReaderChromeLogic.waveAmplitude(true, true), 0f)
        assertEquals(0f, ReaderChromeLogic.waveAmplitude(false, true), 0f)
        assertEquals(0f, ReaderChromeLogic.waveAmplitude(true, false), 0f)
    }
    @Test fun bottomBarModesAndPinning() {
        assertEquals(BottomBarMode.READING, ReaderBottomBarLogic.mode(false, false))
        assertEquals(BottomBarMode.READY, ReaderBottomBarLogic.mode(false, true))
        assertEquals(BottomBarMode.DONE, ReaderBottomBarLogic.mode(true, true))
        assertTrue(ReaderBottomBarLogic.pinsBars(BottomBarMode.READY))
        assertFalse(ReaderBottomBarLogic.pinsBars(BottomBarMode.READING))
        assertEquals("4:43 left", ReaderBottomBarLogic.leftLabel(17))
        assertEquals(0f, ReaderBottomBarLogic.ringFraction(0), 0f)
        assertEquals(1f, ReaderBottomBarLogic.ringFraction(999), 0f)
    }
    @Test fun bubbleClampSnapAndAvoidBar() {
        val w = 1080f; val h = 2400f; val s = 144f; val m = 24f
        val c = BubbleLogic.clamp(-50f, 99999f, s, w, h, 100f, 130f, 250f, m)
        assertEquals(m, c.x, 0f)
        assertEquals(h - 130f - 250f - s - m, c.y, 0.01f)       // settles above the bottom bar
        val left = BubbleLogic.snap(300f, 800f, s, w, h, 100f, 130f, 250f, m)
        assertEquals(m, left.x, 0f)
        val right = BubbleLogic.snap(700f, 800f, s, w, h, 100f, 130f, 250f, m)
        assertEquals(w - s - m, right.x, 0f)
        assertEquals(800f, right.y, 0f)
    }
    @Test fun cardOpensTowardSpaceAndStaysOnScreen() {
        val w = 1080f; val s = 144f
        assertTrue(BubbleLogic.opensTowardLeft(900f, s, w))
        assertFalse(BubbleLogic.opensTowardLeft(24f, s, w))
        val o = BubbleLogic.cardOrigin(BubbleLogic.Pos(900f, 2000f), s, 840f, 700f, w, 2400f, 100f, 130f, 250f, 24f)
        assertTrue(o.x >= 24f && o.x + 840f <= w)
        assertTrue(o.y + 700f <= 2400f - 130f - 250f)
    }
    @Test fun positionPersistenceRoundTrip() {
        assertEquals(true to 0.4f, BubbleLogic.decode(BubbleLogic.encode(true, 0.4f)))
        assertNull(BubbleLogic.decode("garbage")); assertNull(BubbleLogic.decode(null))
        assertEquals("port", BubbleLogic.orientationKey(1080, 2400))
        assertEquals("land", BubbleLogic.orientationKey(2400, 1080))
        assertEquals("1.25x", BubbleLogic.speedLabel(1.25f)); assertEquals("1x", BubbleLogic.speedLabel(1f))
    }
    @Test fun helperNamesOnlyOneMissingPart() {
        assertEquals("Read 4:43 more", ReaderBottomBarLogic.shortHelper(17, false))
        assertEquals("Read 4:43 more", ReaderBottomBarLogic.shortHelper(17, true))
        assertEquals("Scroll to the end", ReaderBottomBarLogic.shortHelper(300, false))
        assertEquals("", ReaderBottomBarLogic.shortHelper(300, true))
    }
    @Test fun downloadLabelUsesSizeWhenKnown() {
        assertEquals("Download audio (3.2 MB)", ReaderBottomBarLogic.downloadLabel("Tap to download (3.2 MB)"))
        assertEquals("Download audio", ReaderBottomBarLogic.downloadLabel("Tap to download audio"))
    }
}
