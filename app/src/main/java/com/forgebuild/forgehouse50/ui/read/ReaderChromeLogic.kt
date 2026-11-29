package com.forgebuild.forgehouse50.ui.read

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Pure logic for the immersive Reader chrome (u2/u3/u4). No Compose, fully unit-testable. */
object ReaderChromeLogic {
    const val HIDE_THRESHOLD_PX = 24f

    data class Acc(val visible: Boolean = true, val accum: Float = 0f)

    /**
     * Auto-hide state machine. [deltaY] is the nested-scroll delta (negative = finger moving up =
     * content scrolling down = hide). ONLY real user input counts: programmatic jumps, restores and
     * chapter-picker scrolls pass [isUserInput] = false and never change anything.
     */
    fun onScroll(
        acc: Acc, deltaY: Float, isUserInput: Boolean,
        atTop: Boolean, nearEnd: Boolean, pinned: Boolean,
        threshold: Float = HIDE_THRESHOLD_PX,
    ): Acc {
        if (!isUserInput) return acc
        if (pinned || atTop || nearEnd) return Acc(visible = true, accum = 0f)
        val sameDir = acc.accum == 0f || (acc.accum > 0f) == (deltaY > 0f)
        val sum = (if (sameDir) acc.accum else 0f) + deltaY
        return when {
            sum <= -threshold -> Acc(visible = false, accum = 0f)
            sum >= threshold -> Acc(visible = true, accum = 0f)
            else -> acc.copy(accum = sum)
        }
    }

    /** Tapping the middle of the text toggles the bars (unless pinned open). */
    fun onTapToggle(acc: Acc, pinned: Boolean): Acc = if (pinned) Acc(true, 0f) else Acc(!acc.visible, 0f)

    /** Title in the slim top bar, e.g. "Acts 12 · 1/5". */
    fun title(book: String, chapter: Int, index: Int, total: Int): String =
        if (book.isBlank()) "Reader" else "$book $chapter · ${index + 1}/${max(total, 1)}"

    /** "17 verses · 4 chapters left" shown in the Reader sheet. */
    fun remainingLine(versesLeft: Int, chaptersLeft: Int): String {
        val v = if (versesLeft == 1) "1 verse" else "$versesLeft verses"
        return when {
            chaptersLeft <= 0 -> "$v left"
            chaptersLeft == 1 -> "$v · 1 chapter left"
            else -> "$v · $chaptersLeft chapters left"
        }
    }

    /** Wave amplitude (0..1): on while actively scrolling, flat when idle or animations disabled. */
    fun waveAmplitude(isScrolling: Boolean, animationsEnabled: Boolean): Float =
        if (isScrolling && animationsEnabled) 1f else 0f
}

enum class BottomBarMode { READING, READY, DONE }

/** Pure logic for the floating bottom bar (u3). Does NOT touch the completion gate. */
object ReaderBottomBarLogic {
    const val GOAL_SECONDS = 300

    fun mode(isDone: Boolean, canComplete: Boolean): BottomBarMode = when {
        isDone -> BottomBarMode.DONE
        canComplete -> BottomBarMode.READY
        else -> BottomBarMode.READING
    }

    fun ringFraction(seconds: Int): Float = (seconds.toFloat() / GOAL_SECONDS).coerceIn(0f, 1f)

    fun leftLabel(seconds: Int): String {
        val left = (GOAL_SECONDS - seconds).coerceAtLeast(0)
        return if (left == 0) "Time done" else String.format("%d:%02d left", left / 60, left % 60)
    }

    /** Short helper naming ONLY the missing part (never both). Empty when nothing is missing. */
    fun shortHelper(seconds: Int, hasReachedEnd: Boolean): String {
        val left = (GOAL_SECONDS - seconds).coerceAtLeast(0)
        return when {
            left > 0 -> String.format("Read %d:%02d more", left / 60, left % 60)
            !hasReachedEnd -> "Scroll to the end"
            else -> ""
        }
    }

    /** "Download audio (3.2 MB)" from the resolver subtitle "Tap to download (3.2 MB)". */
    fun downloadLabel(subtitle: String): String {
        val hint = Regex("\\(([^)]+)\\)").find(subtitle)?.groupValues?.get(1)
        return if (hint.isNullOrBlank()) "Download audio" else "Download audio ($hint)"
    }

    /** The bar must stay visible while the Mark complete button is enabled. */
    fun pinsBars(mode: BottomBarMode): Boolean = mode == BottomBarMode.READY
}

/** Pure geometry + persistence format for the movable audio bubble (u4). All values in px. */
object BubbleLogic {
    data class Pos(val x: Float, val y: Float)

    fun clamp(
        x: Float, y: Float, size: Float, screenW: Float, screenH: Float,
        insetTop: Float, insetBottom: Float, reservedBottom: Float, margin: Float,
    ): Pos {
        val minX = margin
        val maxX = max(minX, screenW - size - margin)
        val minY = insetTop + margin
        val maxY = max(minY, screenH - insetBottom - reservedBottom - size - margin)
        return Pos(min(max(x, minX), maxX), min(max(y, minY), maxY))
    }

    /** Snap to the nearest side by centre; vertical stays free but clamped. */
    fun snap(
        x: Float, y: Float, size: Float, screenW: Float, screenH: Float,
        insetTop: Float, insetBottom: Float, reservedBottom: Float, margin: Float,
    ): Pos {
        val c = clamp(x, y, size, screenW, screenH, insetTop, insetBottom, reservedBottom, margin)
        val left = (c.x + size / 2f) < screenW / 2f
        val sx = if (left) margin else screenW - size - margin
        return Pos(sx, c.y)
    }

    fun opensTowardLeft(bubbleX: Float, size: Float, screenW: Float): Boolean = (bubbleX + size / 2f) > screenW / 2f

    /** Top-left of the expanded card so it sits at the bubble and stays on screen. */
    fun cardOrigin(
        bubble: Pos, size: Float, cardW: Float, cardH: Float, screenW: Float, screenH: Float,
        insetTop: Float, insetBottom: Float, reservedBottom: Float, margin: Float,
    ): Pos {
        val left = opensTowardLeft(bubble.x, size, screenW)
        val x = if (left) bubble.x + size - cardW else bubble.x
        return clamp(x, bubble.y, cardW, screenW, screenH, insetTop, insetBottom, reservedBottom, margin)
            .let { Pos(it.x, min(it.y, max(insetTop + margin, screenH - insetBottom - reservedBottom - cardH - margin))) }
    }

    fun orientationKey(w: Int, h: Int): String = if (w > h) "land" else "port"

    // Persistence: side (0 left / 1 right) and vertical fraction, so rotation/size changes stay valid.
    fun encode(sideRight: Boolean, yFraction: Float): String = "${if (sideRight) 1 else 0}|${yFraction.coerceIn(0f, 1f)}"
    fun decode(raw: String?): Pair<Boolean, Float>? {
        val p = raw?.split("|") ?: return null
        if (p.size != 2) return null
        val side = p[0].toIntOrNull() ?: return null
        val f = p[1].toFloatOrNull() ?: return null
        if (side !in 0..1 || abs(f) > 1f) return null
        return (side == 1) to f.coerceIn(0f, 1f)
    }

    val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f)
    fun speedLabel(s: Float): String = (if (s == s.toInt().toFloat()) "${s.toInt()}" else "$s") + "x"
}
