package com.forgebuild.forgehouse50.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingCompletion(
    val dayNumber: Int,
    val readingSeconds: Int,
    val firstOpenedAt: String,
    val finalChapterReached: Boolean = true,
    val enqueuedAt: Long = System.currentTimeMillis()
)

/**
 * m1 root cause: ReadScreen used to treat EVERY failure that was not one of three named
 * messages as "offline" and silently queued the completion; server rejections (4xx) were then
 * replayed forever (or never) while the quiz, which is independent of completion, still paid
 * its 35 points. Only transport failures and server faults are retryable; a definite server
 * rejection is shown to the member and never queued.
 */
object CompletionRetryPolicy {
    fun isRetryable(t: Throwable): Boolean {
        val api = generateSequence<Throwable>(t) { it.cause }.filterIsInstance<ApiClient.ApiException>().firstOrNull()
        if (api != null) return api.status in 500..599 || api.status == 429 || api.status == 408
        return true // no HTTP response at all: connectivity / timeout
    }

    /** Message for a definite server rejection of a completion attempt. */
    fun rejectionMessage(t: Throwable): String {
        val api = generateSequence<Throwable>(t) { it.cause }.filterIsInstance<ApiClient.ApiException>().firstOrNull()
        return when (api?.reason) {
            "reading_time_too_short" -> "Minimum 5 minutes of reading required. Please keep reading."
            "rest_day_catchup_closed" -> "Catch-up closes at 7pm today for Bible Study, continue tomorrow."
            "normal_reading_locked_on_rest_day" -> "Today is a rest day. Scheduled reading resumes tomorrow."
            "final_chapter_not_reached" -> "Scroll to the end of the last chapter, then mark the day complete."
            else -> api?.message?.takeIf { it.isNotBlank() } ?: "Could not mark the day complete. Please try again."
        }
    }
}

class OfflineCompletionQueue(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("fh50_offline_completions", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun enqueue(userId: String, completion: PendingCompletion) {
        val list = getPending(userId).toMutableList()
        list.removeAll { it.dayNumber == completion.dayNumber }
        list.add(completion)
        prefs.edit().putString("pending_$userId", json.encodeToString(list)).apply()
    }

    fun getPending(userId: String): List<PendingCompletion> {
        val raw = prefs.getString("pending_$userId", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PendingCompletion>>(raw) }.getOrDefault(emptyList())
    }

    fun remove(userId: String, dayNumber: Int) {
        val list = getPending(userId).filter { it.dayNumber != dayNumber }
        prefs.edit().putString("pending_$userId", json.encodeToString(list)).apply()
    }

    suspend fun processQueue(userId: String, api: ApiClient): List<Int> = withContext(Dispatchers.IO) {
        val pending = getPending(userId)
        val succeeded = mutableListOf<Int>()
        for (item in pending) {
            val res = runCatching {
                api.completeDay(
                    n = item.dayNumber,
                    readingSeconds = item.readingSeconds,
                    firstOpenedAt = item.firstOpenedAt,
                    finalChapterReached = item.finalChapterReached
                )
            }
            if (res.isSuccess) {
                remove(userId, item.dayNumber)
                succeeded.add(item.dayNumber)
            } else if (!CompletionRetryPolicy.isRetryable(res.exceptionOrNull() ?: Exception())) {
                // Definite rejection: replaying cannot succeed; keep the queue clean.
                remove(userId, item.dayNumber)
            }
        }
        succeeded
    }
}
