package com.forgebuild.forgehouse50.ui.read

/**
 * Chapter progress for the thin bar under the Reader header (m4 / FH-004).
 *
 * Root cause of the "stops at ~80%" bug: progress was (firstVisibleItemIndex - chapterStart) /
 * (itemCount - 1). At the end of a chapter the FIRST visible item is still several items above the
 * last one (the screen shows a whole page of verses), so the fraction topped out far below 1.
 *
 * The fix measures how far the viewport top can travel inside the chapter (item count minus the
 * number of items that fit on screen) and pins the result to exactly 1.0 as soon as the chapter's
 * last item (the attribution line) is fully inside the viewport, or the list cannot scroll
 * further (bottom padding / dock overlay included, since padding is outside the viewport).
 */
object ReaderProgress {
    /**
     * @param startIndex      index of the chapter's first LazyColumn item
     * @param itemCount       number of items belonging to the chapter
     * @param firstVisibleIndex / firstVisibleOffsetPx / firstVisibleSizePx  viewport-top item and how far it is scrolled off
     * @param lastVisibleIndex / lastVisibleBottomPx  viewport-bottom item and its bottom edge
     * @param viewportEndPx   end of the viewport in the same coordinates as lastVisibleBottomPx
     * @param viewportPx      viewport height
     * @param avgItemPx       mean size of the currently visible items
     * @param canScrollForward false when the list is at its very end
     * @param isLastChapter   true for the last chapter of the day
     */
    fun chapterFraction(
        startIndex: Int,
        itemCount: Int,
        firstVisibleIndex: Int,
        firstVisibleOffsetPx: Int,
        firstVisibleSizePx: Int,
        lastVisibleIndex: Int,
        lastVisibleBottomPx: Int,
        viewportEndPx: Int,
        viewportPx: Int,
        avgItemPx: Float,
        canScrollForward: Boolean,
        isLastChapter: Boolean,
    ): Float {
        if (itemCount <= 0) return 0f
        val endItem = startIndex + itemCount - 1
        val endFullyVisible = lastVisibleIndex > endItem ||
            (lastVisibleIndex == endItem && lastVisibleBottomPx <= viewportEndPx)
        if (endFullyVisible && firstVisibleIndex <= endItem) return 1f
        if (isLastChapter && !canScrollForward) return 1f
        if (firstVisibleIndex < startIndex) return 0f
        if (firstVisibleIndex > endItem) return 1f

        val offsetFrac = if (firstVisibleSizePx > 0) (firstVisibleOffsetPx.toFloat() / firstVisibleSizePx).coerceIn(0f, 1f) else 0f
        val topPos = (firstVisibleIndex - startIndex) + offsetFrac
        val itemsOnScreen = if (avgItemPx > 0f) viewportPx / avgItemPx else 1f
        val maxTop = (itemCount - itemsOnScreen).coerceAtLeast(1f)
        return (topPos / maxTop).coerceIn(0f, 1f)
    }
}
