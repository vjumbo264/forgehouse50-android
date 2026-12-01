package com.forgebuild.forgehouse50

import android.app.Application
import android.os.Build
import com.forgebuild.forgehouse50.data.CrashGuard

class ForgeHouseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            runCatching {
                CrashGuard(getSharedPreferences(GUARD_PREFS, MODE_PRIVATE))
                    .recordCrash(e, BuildConfig.VERSION_NAME, Build.VERSION.RELEASE ?: "?", "${Build.MANUFACTURER} ${Build.MODEL}")
            }
            prev?.uncaughtException(thread, e)
        }
    }
    companion object { const val GUARD_PREFS = "fh50_crash_guard" }
}
