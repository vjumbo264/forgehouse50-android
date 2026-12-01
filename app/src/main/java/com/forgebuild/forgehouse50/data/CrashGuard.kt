package com.forgebuild.forgehouse50.data

import android.content.SharedPreferences

/**
 * Crash-loop guard + local crash record (c2). Uses PLAIN prefs on purpose so it works even when the secure
 * store is broken. Counts only UI starts (MainActivity), never background worker wake-ups.
 * Safe mode = skip optional startup work and clear rebuildable caches. It never deletes login, progress,
 * notes or downloaded audio.
 */
class CrashGuard(private val prefs: SharedPreferences, private val now: () -> Long = System::currentTimeMillis) {
    companion object {
        const val WINDOW_MS = 3 * 60 * 1000L
        const val THRESHOLD = 3
        private const val K_PENDING = "pending_starts"
        private const val K_LAST = "last_crash"
    }

    private fun pending(): List<Long> =
        (prefs.getString(K_PENDING, "") ?: "").split(',').mapNotNull { it.toLongOrNull() }

    /** Call at the start of MainActivity. Returns true when this launch must run in safe mode. */
    fun onStartup(): Boolean {
        val t = now()
        val recent = pending().filter { t - it in 0..WINDOW_MS }
        prefs.edit().putString(K_PENDING, (recent + t).joinToString(",")).apply()
        return recent.size >= THRESHOLD
    }

    /** Call once the first screen has been up for a couple of seconds: the start was clean. */
    fun markCleanStart() { prefs.edit().putString(K_PENDING, "").apply() }

    fun recordCrash(t: Throwable, versionName: String, androidVersion: String, device: String) {
        val frames = t.stackTrace.take(8).joinToString("\n") { "  at $it" }
        val text = "${t.javaClass.name}: ${t.message?.take(200)}\n$frames\nApp $versionName, Android $androidVersion, $device"
        prefs.edit().putString(K_LAST, text).commit()
    }

    fun lastCrash(): String? = prefs.getString(K_LAST, null)
    fun clearLastCrash() { prefs.edit().remove(K_LAST).apply() }
}
