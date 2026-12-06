package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.ApiErrorMapper
import com.forgebuild.forgehouse50.data.HelpSigninResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpSigninTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Test
    fun `leader code response decodes`() {
        val r = json.decodeFromString<HelpSigninResponse>(
            """{"ok":true,"code":"123456","expires_at":"2026-12-06T10:15:00Z","share_text":"Hi","member":{"id":"u1","name":"Ada","email":"a@b.co"},"extra":1}"""
        )
        assertTrue(r.ok)
        assertEquals("123456", r.code)
        assertEquals("Ada", r.member?.name)
    }

    @Test
    fun `delivery failed 424 shows the server message not a generic error`() {
        val msg = ApiErrorMapper.mapHttpError(
            "/auth/forgot_password", 424,
            "We could not send the code right now. Please try again in a few minutes, or ask a leader to help you.",
            "email_delivery_failed",
        )
        assertTrue(msg.contains("ask a leader"))
    }
}
