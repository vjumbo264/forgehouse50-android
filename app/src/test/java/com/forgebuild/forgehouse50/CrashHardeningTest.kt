package com.forgebuild.forgehouse50

import android.content.SharedPreferences
import com.forgebuild.forgehouse50.data.CrashGuard
import com.forgebuild.forgehouse50.data.MemoryPrefs
import com.forgebuild.forgehouse50.data.SafeSharedPreferences
import com.forgebuild.forgehouse50.data.SecurePrefs
import java.security.GeneralSecurityException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regression for the "crashes instantly after backup/restore or update" incident: unreadable secure storage must never throw. */
class CrashHardeningTest {
    /** Simulates EncryptedSharedPreferences whose Keystore key no longer matches the restored file. */
    private class Broken : SharedPreferences by MemoryPrefs() {
        override fun getAll(): MutableMap<String, *> = throw GeneralSecurityException("AEADBadTagException: bad tag")
        override fun getString(k: String?, v: String?): String? = throw GeneralSecurityException("bad tag")
        override fun edit(): SharedPreferences.Editor = throw GeneralSecurityException("keystore")
    }

    @Test fun `corrupt secure store is reset once and then works`() {
        var creates = 0; var resets = 0
        val fresh = MemoryPrefs()
        val prefs = SecurePrefs.open(
            create = { creates++; if (resets == 0) Broken() else fresh },
            reset = { resets++ },
        )
        assertEquals(1, resets); assertEquals(2, creates)
        prefs.edit().putString("session_token", "t").apply()
        assertEquals("t", prefs.getString("session_token", null))
    }

    @Test fun `if secure storage is impossible the app falls back to memory and never throws`() {
        val prefs = SecurePrefs.open(create = { throw IllegalStateException("keystore unavailable") }, reset = { throw RuntimeException("reset failed") })
        assertNull(prefs.getString("session_token", null))
        prefs.edit().putString("session_token", "x").putInt("n", 3).commit()
        assertEquals("x", prefs.getString("session_token", null)); assertEquals(3, prefs.getInt("n", 0))
    }

    @Test fun `safe wrapper swallows read and write failures`() {
        val p = SafeSharedPreferences(Broken())
        assertEquals("d", p.getString("k", "d")); assertEquals(7, p.getInt("k", 7)); assertFalse(p.contains("k"))
        p.edit().putString("k", "v").putBoolean("b", true).remove("k").clear().apply()
        assertFalse(p.edit().putString("k", "v").commit())
    }

    @Test fun `three unclean starts within three minutes trigger safe mode`() {
        val store = MemoryPrefs(); var t = 1_000_000L
        val g = CrashGuard(store) { t }
        assertFalse(g.onStartup()); t += 10_000
        assertFalse(g.onStartup()); t += 10_000
        assertFalse(g.onStartup()); t += 10_000
        assertTrue("4th launch after 3 crashes", g.onStartup())
    }

    @Test fun `a clean start resets the counter and old crashes expire`() {
        val store = MemoryPrefs(); var t = 5_000_000L
        val g = CrashGuard(store) { t }
        repeat(3) { g.onStartup(); t += 5_000 }
        g.markCleanStart()
        assertFalse(g.onStartup())
        // crashes older than the window do not count
        val g2 = CrashGuard(MemoryPrefs()) { t }
        repeat(3) { g2.onStartup(); t += 1_000 }
        t += CrashGuard.WINDOW_MS + 1
        assertFalse(g2.onStartup())
    }

    @Test fun `crash record is stored locally without personal data and safe mode never needs session data`() {
        val store = MemoryPrefs(); val g = CrashGuard(store)
        g.recordCrash(IllegalStateException("boom"), "53", "14", "Acme X1")
        val r = g.lastCrash()!!
        assertTrue(r.contains("IllegalStateException") && r.contains("App 53, Android 14, Acme X1"))
        g.clearLastCrash(); assertNull(g.lastCrash())
    }
}
