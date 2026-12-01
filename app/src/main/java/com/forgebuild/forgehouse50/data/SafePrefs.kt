package com.forgebuild.forgehouse50.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Crash hardening (emergency Dec 1).
 *
 * Root cause being closed: [SessionStore] opened EncryptedSharedPreferences with no protection. When the
 * encrypted file and the Android Keystore master key get out of step (Titanium Backup / device restore that
 * brings back the app data but not the Keystore key, an OS keystore reset, a corrupted file) the call throws
 * (AEADBadTagException / KeyStoreException / InvalidProtocolBufferException) on EVERY launch, from the
 * activity AND from every worker/receiver that builds a SessionStore, until the app is reinstalled.
 *
 * Now: an unreadable secure store is reset (only that store; the member simply signs in again), and if secure
 * storage is impossible on a device the app keeps working with an in-memory store. It can never throw.
 */
object SecurePrefs {
    const val FILE = "fh50_secure_session"
    private const val MASTER_KEY_ALIAS = "_androidx_security_master_key_"

    fun open(context: Context): SharedPreferences = open(
        create = {
            val app = context.applicationContext
            EncryptedSharedPreferences.create(
                app, FILE,
                MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        },
        reset = { resetSecureStore(context.applicationContext) },
    )

    /** Testable core: [create] builds the store, [reset] wipes only that store (file + keystore alias). */
    fun open(create: () -> SharedPreferences, reset: () -> Unit): SharedPreferences {
        fun attempt(): SharedPreferences? = try {
            create().also { it.all } // force-decrypt everything now so a bad file fails here, not later
        } catch (_: Throwable) { null }
        val store = attempt() ?: run { runCatching(reset); attempt() }
        return SafeSharedPreferences(store ?: MemoryPrefs())
    }

    fun resetSecureStore(context: Context) {
        runCatching { context.deleteSharedPreferences(FILE) }
        runCatching {
            val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias(MASTER_KEY_ALIAS)) ks.deleteEntry(MASTER_KEY_ALIAS)
        }
    }
}

/** Never throws: any failure while reading/writing returns the default / does nothing. */
class SafeSharedPreferences(private val d: SharedPreferences) : SharedPreferences {
    private inline fun <T> safe(default: T, block: () -> T): T = try { block() } catch (_: Throwable) { default }
    override fun getAll(): MutableMap<String, *> = safe(mutableMapOf<String, Any?>()) { d.all }
    override fun getString(k: String?, v: String?): String? = safe(v) { d.getString(k, v) }
    override fun getStringSet(k: String?, v: MutableSet<String>?): MutableSet<String>? = safe(v) { d.getStringSet(k, v) }
    override fun getInt(k: String?, v: Int): Int = safe(v) { d.getInt(k, v) }
    override fun getLong(k: String?, v: Long): Long = safe(v) { d.getLong(k, v) }
    override fun getFloat(k: String?, v: Float): Float = safe(v) { d.getFloat(k, v) }
    override fun getBoolean(k: String?, v: Boolean): Boolean = safe(v) { d.getBoolean(k, v) }
    override fun contains(k: String?): Boolean = safe(false) { d.contains(k) }
    override fun edit(): SharedPreferences.Editor = SafeEditor(safe<SharedPreferences.Editor?>(null) { d.edit() })
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) { safe(Unit) { d.registerOnSharedPreferenceChangeListener(l) } }
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) { safe(Unit) { d.unregisterOnSharedPreferenceChangeListener(l) } }

    private class SafeEditor(private val e: SharedPreferences.Editor?) : SharedPreferences.Editor {
        private inline fun run(block: SharedPreferences.Editor.() -> Unit): SharedPreferences.Editor { try { e?.block() } catch (_: Throwable) {}; return this }
        override fun putString(k: String?, v: String?) = run { putString(k, v) }
        override fun putStringSet(k: String?, v: MutableSet<String>?) = run { putStringSet(k, v) }
        override fun putInt(k: String?, v: Int) = run { putInt(k, v) }
        override fun putLong(k: String?, v: Long) = run { putLong(k, v) }
        override fun putFloat(k: String?, v: Float) = run { putFloat(k, v) }
        override fun putBoolean(k: String?, v: Boolean) = run { putBoolean(k, v) }
        override fun remove(k: String?) = run { remove(k) }
        override fun clear() = run { clear() }
        override fun commit(): Boolean = try { e?.commit() ?: false } catch (_: Throwable) { false }
        override fun apply() { try { e?.apply() } catch (_: Throwable) {} }
    }
}

/** In-memory last resort (session lasts until the process ends). */
class MemoryPrefs : SharedPreferences {
    private val m = java.util.concurrent.ConcurrentHashMap<String, Any>()
    override fun getAll(): MutableMap<String, *> = HashMap(m)
    override fun getString(k: String?, v: String?) = (m[k] as? String) ?: v
    @Suppress("UNCHECKED_CAST") override fun getStringSet(k: String?, v: MutableSet<String>?) = (m[k] as? MutableSet<String>) ?: v
    override fun getInt(k: String?, v: Int) = (m[k] as? Int) ?: v
    override fun getLong(k: String?, v: Long) = (m[k] as? Long) ?: v
    override fun getFloat(k: String?, v: Float) = (m[k] as? Float) ?: v
    override fun getBoolean(k: String?, v: Boolean) = (m[k] as? Boolean) ?: v
    override fun contains(k: String?) = m.containsKey(k)
    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val pending = HashMap<String, Any?>(); private var clear = false
        private fun put(k: String?, v: Any?) = apply { if (k != null) pending[k] = v }
        override fun putString(k: String?, v: String?) = put(k, v)
        override fun putStringSet(k: String?, v: MutableSet<String>?) = put(k, v)
        override fun putInt(k: String?, v: Int) = put(k, v)
        override fun putLong(k: String?, v: Long) = put(k, v)
        override fun putFloat(k: String?, v: Float) = put(k, v)
        override fun putBoolean(k: String?, v: Boolean) = put(k, v)
        override fun remove(k: String?) = put(k, null)
        override fun clear() = apply { clear = true }
        override fun commit(): Boolean { if (clear) m.clear(); pending.forEach { (k, v) -> if (v == null) m.remove(k) else m[k] = v }; return true }
        override fun apply() { commit() }
    }
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener?) {}
}
