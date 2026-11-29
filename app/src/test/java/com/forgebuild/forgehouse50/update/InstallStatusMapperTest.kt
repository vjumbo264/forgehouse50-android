package com.forgebuild.forgehouse50.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallStatusMapperTest {
    private val dev = InstallDeviceInfo("Tecno KG5", "13", "arm64-v8a/armeabi-v7a", 40, 44)

    @Test fun `status codes map to reasons`() {
        assertEquals("cancelled", InstallStatusMapper.reasonKey(3, null))
        assertEquals("blocked", InstallStatusMapper.reasonKey(2, null))
        assertEquals("invalid_apk", InstallStatusMapper.reasonKey(4, null))
        assertEquals("conflict", InstallStatusMapper.reasonKey(5, null))
        assertEquals("storage", InstallStatusMapper.reasonKey(6, null))
        assertEquals("incompatible", InstallStatusMapper.reasonKey(7, null))
        assertEquals("timeout", InstallStatusMapper.reasonKey(8, null))
        assertEquals("failure", InstallStatusMapper.reasonKey(1, null))
    }

    @Test fun `system message is more specific than status`() {
        assertEquals("downgrade", InstallStatusMapper.reasonKey(1, "INSTALL_FAILED_VERSION_DOWNGRADE: Downgrade detected"))
        assertEquals("signature_mismatch", InstallStatusMapper.reasonKey(5, "INSTALL_FAILED_UPDATE_INCOMPATIBLE: Existing package signatures do not match"))
        assertEquals("storage", InstallStatusMapper.reasonKey(1, "INSTALL_FAILED_INSUFFICIENT_STORAGE"))
        assertEquals("abi_mismatch", InstallStatusMapper.reasonKey(1, "INSTALL_FAILED_NO_MATCHING_ABIS: Failed to extract native libraries"))
        assertEquals("sdk_too_old", InstallStatusMapper.reasonKey(1, "INSTALL_FAILED_OLDER_SDK"))
    }

    @Test fun `specific advice for downgrade and signature mismatch`() {
        assertTrue(InstallStatusMapper.userMessage("downgrade").contains("already installed"))
        assertTrue(InstallStatusMapper.userMessage("signature_mismatch").contains("Uninstall"))
    }

    @Test fun `every reason has a message and never says admin`() {
        listOf("downgrade", "signature_mismatch", "storage", "abi_mismatch", "incompatible", "sdk_too_old",
            "blocked", "cancelled", "invalid_apk", "conflict", "timeout", "failure").forEach {
            val m = InstallStatusMapper.userMessage(it)
            assertTrue(it, m.isNotBlank())
            assertTrue(it, !m.contains("admin", ignoreCase = true))
        }
    }

    @Test fun `copy text has the device details`() {
        val f = InstallStatusMapper.toFailure(1, "INSTALL_FAILED_VERSION_DOWNGRADE", dev)
        val t = f.copyText()
        assertTrue(t.startsWith("Install failed: downgrade."))
        assertTrue(t.contains("Device: Tecno KG5, Android 13, ABI arm64-v8a/armeabi-v7a, version 40 (offered 44)"))
    }

    @Test fun `report json escapes quotes and has no personal fields`() {
        val f = InstallStatusMapper.toFailure(1, "bad \"quote\"\nline", dev)
        val j = InstallReporter.buildJson(f)
        assertTrue(j.contains("\\\"quote\\\""))
        assertTrue(!j.contains("\n"))
        assertTrue(j.contains("\"offered_version_code\":44"))
        assertTrue(!j.contains("email") && !j.contains("token"))
    }
}
