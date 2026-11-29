package com.forgebuild.forgehouse50.update

import com.forgebuild.forgehouse50.data.ApiClient
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** Sends anonymous install-failure details (no personal data) to the backend. Best effort. */
object InstallReporter {
    fun buildJson(f: InstallFailure): String {
        fun q(s: String?) = if (s == null) "null" else "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").take(300) + "\""
        return "{" +
            "\"status_code\":${f.statusCode}," +
            "\"reason\":${q(f.reasonKey)}," +
            "\"system_message\":${q(f.systemMessage)}," +
            "\"device_model\":${q(f.device.model)}," +
            "\"android_version\":${q(f.device.androidVersion)}," +
            "\"abis\":${q(f.device.abis)}," +
            "\"installed_version_code\":${f.device.installedVersionCode}," +
            "\"offered_version_code\":${f.device.offeredVersionCode}" +
            "}"
    }

    fun report(f: InstallFailure) {
        thread(name = "install-report", isDaemon = true) {
            runCatching {
                val conn = URL("${ApiClient.BASE}/install_report").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(buildJson(f).toByteArray()) }
                conn.responseCode
                conn.disconnect()
            }
        }
    }
}
