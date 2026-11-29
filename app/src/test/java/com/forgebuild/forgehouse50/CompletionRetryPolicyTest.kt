package com.forgebuild.forgehouse50

import com.forgebuild.forgehouse50.data.ApiClient
import com.forgebuild.forgehouse50.data.CompletionRetryPolicy
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** m1 regression: a server rejection is never queued as "offline"; only transport/server faults retry. */
class CompletionRetryPolicyTest {
    private fun api(status: Int, reason: String? = null, msg: String = "x") =
        ApiClient.ApiException(status, msg, reason, msg)

    @Test fun `network failures are retryable`() {
        assertTrue(CompletionRetryPolicy.isRetryable(UnknownHostException("Unable to resolve host")))
        assertTrue(CompletionRetryPolicy.isRetryable(RuntimeException("wrap", java.net.SocketTimeoutException("timeout"))))
    }

    @Test fun `5xx and 429 are retryable`() {
        for (s in listOf(500, 502, 503, 504, 429, 408)) assertTrue("status $s", CompletionRetryPolicy.isRetryable(api(s)))
    }

    @Test fun `definite 4xx rejections are not queued`() {
        for (s in listOf(400, 401, 403, 409, 422)) assertFalse("status $s", CompletionRetryPolicy.isRetryable(api(s)))
        assertFalse(CompletionRetryPolicy.isRetryable(RuntimeException("w", api(422, "reading_time_too_short"))))
    }

    @Test fun `rejection messages come from the machine reason code`() {
        assertEquals("Minimum 5 minutes of reading required. Please keep reading.",
            CompletionRetryPolicy.rejectionMessage(api(422, "reading_time_too_short")))
        assertEquals("Catch-up closes at 7pm today for Bible Study, continue tomorrow.",
            CompletionRetryPolicy.rejectionMessage(api(409, "rest_day_catchup_closed")))
        assertEquals("Today is a rest day. Scheduled reading resumes tomorrow.",
            CompletionRetryPolicy.rejectionMessage(api(409, "normal_reading_locked_on_rest_day")))
        assertEquals("Finish the previous reading day first.",
            CompletionRetryPolicy.rejectionMessage(api(409, null, "Finish the previous reading day first.")))
    }
}
