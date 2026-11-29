package com.forgebuild.forgehouse50.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.forgebuild.forgehouse50.BuildConfig
import java.io.File

/**
 * Installs the downloaded APK through the PackageInstaller session API so the app
 * receives the real status code and message (m2) instead of the system's generic
 * "App not installed".
 */
object ApkInstaller {
    const val ACTION_RESULT = "com.forgebuild.forgehouse50.INSTALL_RESULT"
    const val EXTRA_OFFERED = "offered_version_code"

    fun deviceInfo(offered: Int) = InstallDeviceInfo(
        model = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        androidVersion = Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString(),
        abis = Build.SUPPORTED_ABIS.joinToString("/"),
        installedVersionCode = BuildConfig.VERSION_CODE,
        offeredVersionCode = offered,
    )

    fun install(context: Context, apk: File, offeredVersionCode: Int) {
        try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setAppPackageName(context.packageName)
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("base.apk", 0, apk.length()).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                val intent = Intent(context, InstallResultReceiver::class.java)
                    .setAction(ACTION_RESULT)
                    .setPackage(context.packageName)
                    .putExtra(EXTRA_OFFERED, offeredVersionCode)
                var flags = PendingIntent.FLAG_UPDATE_CURRENT
                if (Build.VERSION.SDK_INT >= 31) flags = flags or PendingIntent.FLAG_MUTABLE
                val pi = PendingIntent.getBroadcast(context, sessionId, intent, flags)
                session.commit(pi.intentSender)
            }
        } catch (e: Exception) {
            // Could not even start a session: report it, then fall back to the system installer intent.
            val failure = InstallStatusMapper.toFailure(
                InstallStatusMapper.STATUS_FAILURE,
                "SESSION_ERROR: ${e.javaClass.simpleName}: ${e.message}",
                deviceInfo(offeredVersionCode),
            )
            InstallReporter.report(failure)
            runCatching { UpdateChecker.installApk(context, apk) }
        }
    }
}

class InstallResultReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, InstallStatusMapper.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            InstallStatusMapper.STATUS_PENDING_USER_ACTION -> {
                val confirm: Intent? = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirm?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(it) }
                }
            }
            InstallStatusMapper.STATUS_SUCCESS -> Unit
            else -> {
                val offered = intent.getIntExtra(ApkInstaller.EXTRA_OFFERED, 0)
                val failure = InstallStatusMapper.toFailure(status, message, ApkInstaller.deviceInfo(offered))
                UpdateManager.onInstallFailure(failure)
                InstallReporter.report(failure)
            }
        }
    }
}
