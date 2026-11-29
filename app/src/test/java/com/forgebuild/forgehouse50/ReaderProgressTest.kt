package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.ui.read.ReaderProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM "gesture" simulation of a LazyColumn: items of given pixel heights, a viewport, bottom content padding
 * (the dock/timer overlay), scrolled from 0 to the true maximum. At every scroll offset the layout inputs a
 * real LazyListState would report are derived and fed to ReaderProgress.
 */
class ReaderProgressTest {
    private class Sim(val sizes: List<Int>, val viewport: Int, val bottomPadding: Int) {
        val total = sizes.sum()
        // scrolling stops when the last item's bottom is at the viewport end (padding sits below it)
        val maxScroll = (total + bottomPadding - viewport).coerceAtLeast(0)
        fun fraction(scroll: Int, start: Int, count: Int, isLast: Boolean): Float {
            var acc = 0; var firstIdx = 0; var firstOff = 0
            for ((i, h) in sizes.withIndex()) { if (acc + h > scroll) { firstIdx = i; firstOff = scroll - acc; break }; acc += h; if (i == sizes.lastIndex) { firstIdx = i; firstOff = scroll - acc + h } }
            val vis = mutableListOf<Triple<Int, Int, Int>>() // index, offset(top in viewport), size
            var top = -firstOff
            var i = firstIdx
            while (i < sizes.size && top < viewport) { vis += Triple(i, top, sizes[i]); top += sizes[i]; i++ }
            val last = vis.last()
            return ReaderProgress.chapterFraction(
                startIndex = start, itemCount = count,
                firstVisibleIndex = vis.first().first, firstVisibleOffsetPx = firstOff, firstVisibleSizePx = vis.first().third,
                lastVisibleIndex = last.first, lastVisibleBottomPx = last.second + last.third,
                viewportEndPx = viewport, viewportPx = viewport,
                avgItemPx = vis.map { it.third }.average().toFloat(),
                canScrollForward = scroll < maxScroll, isLastChapter = isLast,
            )
        }
    }

    private fun chapter(verses: Int, scale: Float) = listOf((120 * scale).toInt()) + List(verses) { (90 * scale + (it % 5) * 20 * scale).toInt() } + listOf((60 * scale).toInt())

    @Test fun `top is 0 and end is exactly 1 for the last chapter incl bottom padding`() {
        for (scale in listOf(1f, 1.3f, 1.6f)) {
            val sim = Sim(chapter(30, scale), viewport = 1800, bottomPadding = 420)
            assertEquals(0f, sim.fraction(0, 0, sim.sizes.size, true), 0f)
            assertEquals("scale $scale", 1f, sim.fraction(sim.maxScroll, 0, sim.sizes.size, true), 0f)
            var prev = -1f
            var s = 0
            while (s <= sim.maxScroll) {
                val f = sim.fraction(s, 0, sim.sizes.size, true)
                assertTrue("monotonic at $s: $f < $prev", f >= prev - 0.04f)
                prev = f; s += 37
            }
            val mid = sim.fraction(sim.maxScroll / 2, 0, sim.sizes.size, true)
            assertTrue("mid=$mid", mid in 0.25f..0.8f)
        }
    }

    @Test fun `end of a middle chapter reaches 1 when its attribution is fully visible`() {
        val a = chapter(20, 1f); val b = chapter(25, 1f)
        val sim = Sim(a + b, viewport = 1800, bottomPadding = 420)
        var s = 0; var hit = false
        while (s <= sim.maxScroll) { if (sim.fraction(s, 0, a.size, false) == 1f) { hit = true; break }; s += 10 }
        assertTrue(hit)
        assertEquals(0f, sim.fraction(0, 0, a.size, false), 0f)
    }

    @Test fun `short chapter that fits the screen is 1`() {
        val sim = Sim(chapter(3, 1f), viewport = 2400, bottomPadding = 300)
        assertEquals(1f, sim.fraction(0, 0, sim.sizes.size, true), 0f)
    }

    @Test fun `old formula could not reach 1 at the end (documents the bug)`() {
        val sim = Sim(chapter(30, 1f), viewport = 1800, bottomPadding = 420)
        // first visible index at max scroll is well below the last item
        var acc = 0; var first = 0
        for ((i, h) in sim.sizes.withIndex()) { if (acc + h > sim.maxScroll) { first = i; break }; acc += h }
        val old = first.toFloat() / (sim.sizes.size - 1)
        assertTrue("old=$old", old < 0.95f)
    }
}
