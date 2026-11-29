package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.ApiErrorMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ApiErrorMappingTest {

    @Test
    fun `401 on login shows invalid credentials message instead of session expired`() {
        val msg = ApiErrorMapper.mapHttpError("/auth/login", 401, "Invalid email or password")
        assertEquals("Invalid email or password. Please try again.", msg)
        assertFalse(msg.contains("Session expired", ignoreCase = true))

        val adminMsg = ApiErrorMapper.mapHttpError("/admin/login", 401, "Invalid username or password")
        assertEquals("Invalid username or password. Please try again.", adminMsg)
        assertFalse(adminMsg.contains("Session expired", ignoreCase = true))

        val fallbackLogin = ApiErrorMapper.mapHttpError("/auth/login", 401, null)
        assertEquals("Invalid email or password. Please try again.", fallbackLogin)
    }

    @Test
    fun `401 on authenticated endpoints shows session expired`() {
        assertEquals(
            "Session expired. Please sign in again.",
            ApiErrorMapper.mapHttpError("/auth/me", 401, "Not authenticated")
        )
        assertEquals(
            "Session expired. Please sign in again.",
            ApiErrorMapper.mapHttpError("/today", 401, "Session expired. Please sign in again.")
        )
    }

    @Test
    fun `5xx server faults map to honest server problem message`() {
        for (code in listOf(500, 502, 503, 504)) {
            val msg = ApiErrorMapper.mapHttpError("/auth/login", code, "D1 internal error")
            assertEquals("Server problem, please try again.", msg)
            assertFalse(msg.contains("Session expired", ignoreCase = true))
        }
    }

    @Test
    fun `429 and 403 preserve backend guidance`() {
        assertEquals(
            "Please wait 25s before requesting another reset code.",
            ApiErrorMapper.mapHttpError("/auth/forgot_password", 429, "Please wait 25s before requesting another reset code.")
        )
        assertEquals(
            "Email not verified",
            ApiErrorMapper.mapHttpError("/auth/login", 403, "Email not verified")
        )
    }

    @Test
    fun `wrong password never yields the session expired text for any reason or status combination`() {
        for (path in listOf("/auth/login", "/admin/login")) for (status in listOf(401, 403, 429, 500, 503)) {
            for (reason in listOf(null, "invalid_credentials", "token_expired", "token_revoked", "rate_limited")) {
                val m = ApiErrorMapper.mapHttpError(path, status, "Session expired. Please sign in again.", reason)
                assertFalse("$path $status $reason -> $m", m.contains("Session expired", ignoreCase = true))
            }
        }
    }

    @Test
    fun `reason codes map to the exact member facing texts`() {
        assertEquals("Too many attempts. Please wait a few minutes.", ApiErrorMapper.mapHttpError("/auth/login", 429, "x", "rate_limited"))
        assertEquals("Too many attempts. Please wait a few minutes.", ApiErrorMapper.mapHttpError("/admin/login", 429, "x", "rate_limited"))
        assertEquals("Session expired. Please sign in again.", ApiErrorMapper.mapHttpError("/today", 401, "Not authenticated", "token_expired"))
        assertEquals("Session expired. Please sign in again.", ApiErrorMapper.mapHttpError("/today", 401, "Not authenticated", "token_revoked"))
        assertEquals("No internet connection.", ApiErrorMapper.NO_INTERNET)
    }
}
