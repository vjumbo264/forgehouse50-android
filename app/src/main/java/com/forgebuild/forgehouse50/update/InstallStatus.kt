package com.forgebuild.forgehouse50.update

/** Device facts attached to an install failure (no personal data). */
data class InstallDeviceInfo(
    val model: String,
    val androidVersion: String,
    val abis: String,
    val installedVersionCode: Int,
    val offeredVersionCode: Int,
)

data class InstallFailure(
    val statusCode: Int,
    val reasonKey: String,
    /** Plain-language message for the member. */
    val userMessage: String,
    /** Raw system message (may be null). */
    val systemMessage: String?,
    val device: InstallDeviceInfo,
) {
    /** The text copied by "Copy details". */
    fun copyText(): String =
        "Install failed: $reasonKey. Device: ${device.model}, Android ${device.androidVersion}, " +
            "ABI ${device.abis}, version ${device.installedVersionCode} (offered ${device.offeredVersionCode}), status $statusCode"
}

/**
 * Pure mapping from PackageInstaller status codes / system messages to member-friendly text.
 * Status constants are the PackageInstaller.STATUS_* values (literals so this is JVM-testable).
 */
object InstallStatusMapper {
    const val STATUS_PENDING_USER_ACTION = -1
    const val STATUS_SUCCESS = 0
    const val STATUS_FAILURE = 1
    const val STATUS_FAILURE_BLOCKED = 2
    const val STATUS_FAILURE_ABORTED = 3
    const val STATUS_FAILURE_INVALID = 4
    const val STATUS_FAILURE_CONFLICT = 5
    const val STATUS_FAILURE_STORAGE = 6
    const val STATUS_FAILURE_INCOMPATIBLE = 7
    const val STATUS_FAILURE_TIMEOUT = 8

    fun reasonKey(status: Int, message: String?): String {
        val m = message?.uppercase().orEmpty()
        // The system message is more specific than the generic status, so check it first.
        return when {
            "VERSION_DOWNGRADE" in m || "DOWNGRADE" in m -> "downgrade"
            "UPDATE_INCOMPATIBLE" in m || "SIGNATURES DO NOT MATCH" in m || "SIGNATURE" in m && "INCONSISTENT" in m -> "signature_mismatch"
            "INSUFFICIENT_STORAGE" in m || "NO SPACE" in m -> "storage"
            "NO_MATCHING_ABIS" in m || "NATIVE" in m && "ABI" in m -> "abi_mismatch"
            "OLDER_SDK" in m || "MIN_SDK" in m -> "sdk_too_old"
            "USER_RESTRICTED" in m || "VERIFICATION_FAILURE" in m || "VERIFICATION_TIMEOUT" in m -> "blocked"
            status == STATUS_FAILURE_ABORTED -> "cancelled"
            status == STATUS_FAILURE_BLOCKED -> "blocked"
            status == STATUS_FAILURE_INVALID -> "invalid_apk"
            status == STATUS_FAILURE_CONFLICT -> "conflict"
            status == STATUS_FAILURE_STORAGE -> "storage"
            status == STATUS_FAILURE_INCOMPATIBLE -> "incompatible"
            status == STATUS_FAILURE_TIMEOUT -> "timeout"
            else -> "failure"
        }
    }

    fun userMessage(reasonKey: String): String = when (reasonKey) {
        "downgrade" ->
            "A newer or equal version of ForgeHouse 50 is already installed on this phone, so this update was skipped. Open the app from your home screen."
        "signature_mismatch" ->
            "This phone has a copy of ForgeHouse 50 that came from a different source. Uninstall ForgeHouse 50 once (your progress is saved online), then install the update again."
        "storage" ->
            "Your phone does not have enough free space to install the update. Free some space and try again."
        "abi_mismatch", "incompatible" ->
            "This update is not compatible with this phone. Please contact your leader and send them the details."
        "sdk_too_old" ->
            "This update needs a newer Android version than this phone has."
        "blocked" ->
            "Your phone blocked the installation (a security or Play Protect setting). Allow the install when asked, or try again."
        "cancelled" ->
            "The installation was cancelled. Tap Install to try again."
        "invalid_apk" ->
            "The update file looks damaged. Please download the update again."
        "conflict" ->
            "The update conflicts with the copy already on this phone. Uninstall ForgeHouse 50 once (your progress is saved online), then install again."
        "timeout" ->
            "The installation took too long. Please try again."
        else ->
            "The installation did not complete. Tap Copy details and send them to your leader."
    }

    fun toFailure(status: Int, message: String?, device: InstallDeviceInfo): InstallFailure {
        val key = reasonKey(status, message)
        return InstallFailure(status, key, userMessage(key), message, device)
    }
}
