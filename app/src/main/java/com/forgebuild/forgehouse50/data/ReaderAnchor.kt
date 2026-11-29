package com.forgebuild.forgehouse50.data

import android.content.Context
import android.content.SharedPreferences

/**
 * m5 / FH-001: remember where the member stopped reading.
 *
 * The position is a stable ANCHOR (book, chapter, verse, offset inside that verse as permille of its
 * height) rather than a LazyColumn item index or pixel offset, so it still lands on the right verse
 * after a translation, font-size, screen-size or orientation change. It is stored per member per DAY
 * (each catch-up day has its own place), locally, so it works offline and survives process death.
 * Restoring is PROGRAMMATIC: callers must never treat it as genuine reading (see
 * [ReadingCompletionLogic.shouldMarkEndReached], which requires a real user gesture).
 */
data class ReaderAnchor(
    val book: String,
    val chapter: Int,
    /** 0 = chapter heading / intro area, [CHAPTER_END] = after the last verse, otherwise verse number. */
    val verse: Int,
    /** 0..999: how far the viewport top is inside that item. */
    val offsetPermille: Int = 0,
    val savedAt: Long = 0L,
) {
    companion object { const val CHAPTER_END = -1 }
}

/** Minimal description of a loaded chapter used to rebuild the LazyColumn key order. */
data class ChapterShape(val introCount: Int, val verses: List<Int>, val hasAttribution: Boolean)

object ReaderAnchorLogic {
    fun headKey(book: String, ch: Int) = "ch_head_${book}_$ch"
    fun introKey(book: String, ch: Int, i: Int) = "ch_intro_${book}_${ch}_$i"
    fun verseKey(book: String, ch: Int, v: Int) = "v_${book}_${ch}_$v"
    fun attrKey(book: String, ch: Int) = "ch_attr_${book}_$ch"

    /** Same item order the Reader builds: head, intros, verses, attribution per chapter. */
    fun buildKeys(chapters: List<Pair<String, Int>>, shapeOf: (Pair<String, Int>) -> ChapterShape?): List<String> {
        val keys = mutableListOf<String>()
        for (ch in chapters) {
            keys += headKey(ch.first, ch.second)
            val shape = shapeOf(ch) ?: continue
            repeat(shape.introCount) { keys += introKey(ch.first, ch.second, it) }
            shape.verses.forEach { keys += verseKey(ch.first, ch.second, it) }
            if (shape.hasAttribution) keys += attrKey(ch.first, ch.second)
        }
        return keys
    }

    private fun splitTail(s: String, n: Int): Pair<String, List<Int>>? {
        var rest = s
        val tail = ArrayList<Int>()
        repeat(n) {
            val i = rest.lastIndexOf('_')
            if (i <= 0) return null
            tail.add(0, rest.substring(i + 1).toIntOrNull() ?: return null)
            rest = rest.substring(0, i)
        }
        return rest to tail
    }

    /** Turns the first visible item's key + scroll offset into an anchor (null for non-scripture items). */
    fun anchorFor(key: Any?, offsetPx: Int, sizePx: Int, now: Long = System.currentTimeMillis()): ReaderAnchor? {
        val k = key as? String ?: return null
        val permille = if (sizePx > 0) ((offsetPx.coerceAtLeast(0).toLong() * 1000) / sizePx).toInt().coerceIn(0, 999) else 0
        return when {
            k.startsWith("v_") -> splitTail(k.removePrefix("v_"), 2)?.let { (b, t) -> ReaderAnchor(b, t[0], t[1], permille, now) }
            k.startsWith("ch_head_") -> splitTail(k.removePrefix("ch_head_"), 1)?.let { (b, t) -> ReaderAnchor(b, t[0], 0, permille, now) }
            k.startsWith("ch_intro_") -> splitTail(k.removePrefix("ch_intro_"), 2)?.let { (b, t) -> ReaderAnchor(b, t[0], 0, permille, now) }
            k.startsWith("ch_attr_") -> splitTail(k.removePrefix("ch_attr_"), 1)?.let { (b, t) -> ReaderAnchor(b, t[0], ReaderAnchor.CHAPTER_END, permille, now) }
            else -> null
        }
    }

    /** True once every chapter up to and including the anchor's chapter has its passage loaded. */
    fun isReadyToRestore(anchor: ReaderAnchor, chapters: List<Pair<String, Int>>, isLoaded: (Pair<String, Int>) -> Boolean): Boolean {
        val idx = chapters.indexOfFirst { it.first == anchor.book && it.second == anchor.chapter }
        if (idx < 0) return true // chapter no longer part of the day: nothing to wait for
        return (0..idx).all { isLoaded(chapters[it]) }
    }

    /** Item index to scroll to for [anchor] in [keys], or null when the chapter is not in the list. */
    fun resolveIndex(anchor: ReaderAnchor, keys: List<String>): Int? {
        val b = anchor.book; val c = anchor.chapter
        val verseKeys = keys.withIndex().mapNotNull { (i, k) ->
            if (k.startsWith("v_")) splitTail(k.removePrefix("v_"), 2)?.takeIf { it.first == b && it.second[0] == c }?.let { it.second[1] to i } else null
        }
        val head = keys.indexOf(headKey(b, c)).takeIf { it >= 0 }
        return when {
            anchor.verse == ReaderAnchor.CHAPTER_END ->
                keys.indexOf(attrKey(b, c)).takeIf { it >= 0 } ?: verseKeys.lastOrNull()?.second ?: head
            anchor.verse <= 0 -> head
            else -> keys.indexOf(verseKey(b, c, anchor.verse)).takeIf { it >= 0 }
                ?: verseKeys.firstOrNull { it.first >= anchor.verse }?.second
                ?: verseKeys.lastOrNull()?.second
                ?: head
        }
    }
}

interface ReaderAnchorStorage {
    fun get(userId: String, day: Int): ReaderAnchor?
    fun save(userId: String, day: Int, anchor: ReaderAnchor)
    fun clear(userId: String, day: Int)
}

class InMemoryReaderAnchorStorage : ReaderAnchorStorage {
    private val m = mutableMapOf<String, ReaderAnchor>()
    override fun get(userId: String, day: Int) = m["${userId}_$day"]
    override fun save(userId: String, day: Int, anchor: ReaderAnchor) { m["${userId}_$day"] = anchor }
    override fun clear(userId: String, day: Int) { m.remove("${userId}_$day") }
}

class PrefsReaderAnchorStorage(context: Context) : ReaderAnchorStorage {
    private val prefs: SharedPreferences = context.getSharedPreferences("fh50_reader_anchor_v1", Context.MODE_PRIVATE)
    private fun key(u: String, d: Int) = "anchor_${u}_$d"

    override fun get(userId: String, day: Int): ReaderAnchor? {
        val p = prefs.getString(key(userId, day), null)?.split("|") ?: return null
        if (p.size < 5) return null
        return ReaderAnchor(p[0], p[1].toIntOrNull() ?: return null, p[2].toIntOrNull() ?: return null, p[3].toIntOrNull() ?: 0, p[4].toLongOrNull() ?: 0L)
    }

    override fun save(userId: String, day: Int, anchor: ReaderAnchor) {
        prefs.edit().putString(key(userId, day), "${anchor.book}|${anchor.chapter}|${anchor.verse}|${anchor.offsetPermille}|${anchor.savedAt}").apply()
    }

    override fun clear(userId: String, day: Int) { prefs.edit().remove(key(userId, day)).apply() }
}
