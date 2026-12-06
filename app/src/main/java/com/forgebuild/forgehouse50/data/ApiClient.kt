package com.forgebuild.forgehouse50.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.delete
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

/**
 * Thin typed client for the existing ForgeHouse 50 Cloudflare Pages
 * Functions API (base https://forgehouse50.pages.dev/api). Route paths,
 * field names and error shapes match the functions API sources in the web repo
 * exactly — this client reimplements none of the backend logic.
 *
 * Auth: the backend issues an HttpOnly `fh50_session` cookie; the Android
 * client keeps the token in [SessionStore] (EncryptedSharedPreferences) and
 * sends it back as a Cookie header on every request.
 */
class ApiClient(private val session: SessionStore) {

    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    private val client = HttpClient(OkHttp) {
        expectSuccess = false
        // leaderboard_scripture_icon_fix_v1 / ISSUE 2: bounded timeouts so a
        // genuinely hung/slow request fails fast and the UI shows a clear error
        // instead of an infinite loading spinner. 25s request ceiling is ample
        // for the largest multi-chapter passage responses (~1.5s live median).
        install(io.ktor.client.plugins.HttpTimeout) {
            requestTimeoutMillis = 25_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 25_000
        }
        engine { config { followRedirects(true) } }
    }

    private fun HttpRequestBuilder.auth() {
        session.sessionToken?.let {
            header(HttpHeaders.Cookie, "fh50_session=$it")
            header(HttpHeaders.Authorization, "Bearer $it")
        }
        header(HttpHeaders.Accept, "application/json")
    }

    private suspend inline fun <reified T> get(path: String, crossinline params: HttpRequestBuilder.() -> Unit = {}): T {
        val res: HttpResponse = client.get("$BASE$path") { auth(); params() }
        return decode(res, path)
    }

    private suspend inline fun <reified T> post(path: String, body: JsonObject): T {
        val res: HttpResponse = client.post("$BASE$path") {
            auth(); contentType(ContentType.Application.Json); setBody(body.toString())
        }
        return decode(res, path)
    }

    private suspend inline fun <reified T> put(path: String, body: JsonObject): T {
        val res: HttpResponse = client.put("$BASE$path") {
            auth(); contentType(ContentType.Application.Json); setBody(body.toString())
        }
        return decode(res, path)
    }

    private suspend inline fun <reified T> del(path: String, body: JsonObject? = null): T {
        val res: HttpResponse = client.delete("$BASE$path") {
            auth()
            if (body != null) { contentType(ContentType.Application.Json); setBody(body.toString()) }
        }
        return decode(res, path)
    }

    private suspend inline fun <reified T> decode(res: HttpResponse, path: String = ""): T {
        val text = res.bodyAsText()
        val parsed = runCatching { json.decodeFromString<T>(text) }
        // Capture the session token from any Set-Cookie header that carries it.
        res.headers.getAll(HttpHeaders.SetCookie)?.forEach { cookie ->
            Regex("fh50_session=([a-f0-9]{64})").find(cookie)?.groupValues?.get(1)?.let {
                session.sessionToken = it
            }
        }
        if (res.status.value in 200..299) {
            if (parsed.isSuccess) return parsed.getOrThrow()
            // combined_fixes_v1 / Issue 3: a 2xx that failed to decode is a
            // RESPONSE-SHAPE problem, reported as such — never mislabeled as
            // a failed request carrying the success status code.
            throw ApiException(res.status.value,
                "Could not read the server response (HTTP ${res.status.value}). Please update the app if this persists.")
        }
        // Genuine failure: surface honest backend/status error without masking login/server faults.
        val msg = runCatching {
            json.decodeFromString<GenericOk>(text).error
        }.getOrNull()
        val reason = runCatching {
            val obj = kotlinx.serialization.json.Json.parseToJsonElement(text) as? kotlinx.serialization.json.JsonObject
            // Backends use `reason` (auth) or `code` (reading rules); both are stable machine codes.
            (obj?.get("reason") ?: obj?.get("code"))?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
        }.getOrNull()
        val friendlyMessage = ApiErrorMapper.mapHttpError(path, res.status.value, msg, reason)
        throw ApiException(res.status.value, friendlyMessage, reason, msg)
    }

    class ApiException(val status: Int, message: String, val reason: String? = null, val serverMessage: String? = null) : Exception(message)

    // ── Public endpoints ──────────────────────────────────────────────────
    suspend fun config(): ConfigResponse = get("/config")
    suspend fun programme(): ProgrammeInfo = get("/programme")
    suspend fun translations(): TranslationsResponse = get("/translations")

    // ── Auth ──────────────────────────────────────────────────────────────
    suspend fun signup(email: String, password: String, name: String, surname: String, avatarId: String): SignupResponse =
        post("/auth/signup", buildJsonObject {
            put("email", email); put("password", password); put("name", name); put("surname", surname); put("avatar_id", avatarId)
        })

    suspend fun verify(email: String, code: String): GenericOk =
        post("/auth/verify", buildJsonObject { put("email", email); put("code", code) })

    suspend fun resend(email: String): GenericOk =
        post("/auth/resend", buildJsonObject { put("email", email) })

    suspend fun forgotPassword(email: String): GenericOk =
        post("/auth/forgot_password", buildJsonObject { put("email", email) })

    suspend fun resetPassword(email: String, code: String, newPassword: String): LoginResponse =
        post("/auth/reset_password", buildJsonObject {
            put("email", email)
            put("code", code)
            put("new_password", newPassword)
        })

    suspend fun login(email: String, password: String): LoginResponse {
        // m3: a stale token must never ride along with a fresh sign-in attempt.
        session.sessionToken = null
        return post("/auth/login", buildJsonObject { put("email", email); put("password", password) })
    }

    suspend fun logout(): GenericOk = post("/auth/logout", buildJsonObject {})

    suspend fun me(): MeResponse = get("/auth/me")

    suspend fun setAvatar(avatarId: String): GenericOk =
        post("/auth/avatar", buildJsonObject { put("avatar_id", avatarId) })

    // ── Reading ───────────────────────────────────────────────────────────
    suspend fun today(): TodayResponse = get("/today")

    suspend fun day(n: Int): DayResponse = get("/read/day") { parameter("n", n) }

    suspend fun passage(book: String, cs: Int, ce: Int, translation: String): PassageResponse =
        get("/read/passage") {
            parameter("book", book); parameter("chapter_start", cs)
            parameter("chapter_end", ce); parameter("translation", translation)
        }


    suspend fun completeDay(
        n: Int,
        readingSeconds: Int? = null,
        firstOpenedAt: String? = null,
        finalChapterReached: Boolean = true,
        viewedChapters: List<String> = emptyList()
    ): GenericOk =
        post("/read/complete", buildJsonObject {
            put("day_number", n)
            if (readingSeconds != null) put("readingSeconds", readingSeconds)
            if (firstOpenedAt != null) put("firstOpenedAt", firstOpenedAt)
            put("finalChapterReached", finalChapterReached)
            if (viewedChapters.isNotEmpty()) {
                put("viewed_chapters", buildJsonArray {
                    viewedChapters.forEach { add(it) }
                })
            }
        })


    suspend fun addReadingTime(n: Int, seconds: Int): GenericOk =
        post("/read/time", buildJsonObject { put("day_number", n); put("seconds", seconds) })

    // ── Quiz ──────────────────────────────────────────────────────────────
    suspend fun quiz(day: Int): QuizResponse = get("/quiz/$day")

    suspend fun submitQuiz(day: Int, answers: List<Int>): QuizSubmitResponse {
        val arr = kotlinx.serialization.json.buildJsonArray { answers.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }
        val res: HttpResponse = client.post("$BASE/quiz/submit") {
            auth(); contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("day_number", day); put("answers", arr) }.toString())
        }
        return decode(res, "/quiz/submit")
    }

    // ── Notes ─────────────────────────────────────────────────────────────
    suspend fun notes(q: String = "", type: String = "", day: Int = 0): NotesResponse =
        get("/notes") {
            if (q.isNotBlank()) parameter("q", q)
            if (type.isNotBlank()) parameter("type", type)
            if (day in 1..50) parameter("day", day)
        }

    suspend fun createNote(noteType: String, body: String, book: String, chapter: Int, verse: Int?, dayNumber: Int?, showName: Boolean = false, allowGroupShare: Boolean = false): GenericOk =
        post("/notes", buildJsonObject {
            put("note_type", noteType); put("body", body); put("book", book); put("chapter", chapter)
            put("show_name", showName); put("allow_group_share", allowGroupShare)
            verse?.let { put("verse", it) }; dayNumber?.let { put("day_number", it) }
        })

    suspend fun updateNote(id: String, noteType: String, body: String, showName: Boolean? = null, allowGroupShare: Boolean? = null): GenericOk =
        put("/notes/$id", buildJsonObject {
            put("id", id)
            put("note_type", noteType)
            put("body", body)
            showName?.let { put("show_name", it) }
            allowGroupShare?.let { put("allow_group_share", it) }
        })

    // ── Community ──────────────────────────────────────────────────────────
    suspend fun communityLatest(): CommunityLatestResponse = get("/community/latest")
    suspend fun communityPosts(cursor: String? = null): CommunityPostsResponse =
        get("/community/posts") {
            if (!cursor.isNullOrBlank()) parameter("cursor", cursor)
        }

    // ── Announcements ──────────────────────────────────────────────────────
    suspend fun announcementLatest(): AnnouncementLatestResponse =
        get("/announcements/latest") {
            header(HttpHeaders.CacheControl, "no-cache")
            parameter("_t", System.currentTimeMillis())
        }

    suspend fun announcements(cursor: String? = null, status: String = "all"): AnnouncementsResponse =
        get("/announcements") {
            header(HttpHeaders.CacheControl, "no-cache")
            parameter("_t", System.currentTimeMillis())
            parameter("status", status)
            if (!cursor.isNullOrBlank()) parameter("cursor", cursor)
        }

    suspend fun adminAnnouncements(): AnnouncementsResponse =
        get("/admin/announcements") {
            header(HttpHeaders.CacheControl, "no-cache")
            parameter("_t", System.currentTimeMillis())
        }

    suspend fun adminCreateAnnouncement(title: String, body: String, status: String = "active"): GenericOk =
        post("/admin/announcements", buildJsonObject {
            put("title", title)
            put("body", body)
            put("status", status)
        })

    suspend fun adminUpdateAnnouncement(id: String, title: String, body: String, status: String = "active"): GenericOk =
        put("/admin/announcements/$id", buildJsonObject {
            put("title", title)
            put("body", body)
            put("status", status)
        })

    suspend fun adminDeleteAnnouncement(id: String): GenericOk =
        del("/admin/announcements/$id")

    // ── Admin Inbox ────────────────────────────────────────────────────────
    suspend fun adminInbox(
        status: String = "all",
        type: String? = null,
        userId: String? = null,
        q: String? = null,
        page: Int = 1,
        limit: Int = 30
    ): LeaderInboxResponse {
        val params = mutableListOf<String>()
        if (status.isNotBlank()) params.add("status=" + java.net.URLEncoder.encode(status, "UTF-8"))
        if (!type.isNullOrBlank()) params.add("type=" + java.net.URLEncoder.encode(type, "UTF-8"))
        if (!userId.isNullOrBlank()) params.add("userId=" + java.net.URLEncoder.encode(userId, "UTF-8"))
        if (!q.isNullOrBlank()) params.add("q=" + java.net.URLEncoder.encode(q, "UTF-8"))
        params.add("page=$page")
        params.add("limit=$limit")
        val queryStr = "?" + params.joinToString("&")
        return get("/admin/inbox$queryStr")
    }

    suspend fun adminInboxReply(inboxId: String, text: String): GenericOk =
        post("/admin/inbox/$inboxId/reply", buildJsonObject { put("text", text) })

    suspend fun adminInboxDeleteReply(inboxId: String): GenericOk =
        del("/admin/inbox/$inboxId/reply")

    suspend fun adminInboxPublish(inboxId: String, publish: Boolean = true): GenericOk =
        post("/admin/inbox/$inboxId/publish", buildJsonObject { put("publish", publish) })

    suspend fun adminInboxHide(inboxId: String, hide: Boolean = true): GenericOk =
        post("/admin/inbox/$inboxId/hide", buildJsonObject { put("hide", hide) })

    suspend fun deleteNote(id: String): GenericOk = del("/notes/$id")

    // ── Progress / leaderboard / finals ───────────────────────────────────
    suspend fun progress(): ProgressResponse = get("/progress")

    suspend fun leaderboard(category: String = "overall"): LeaderboardResponse =
        get("/leaderboard") { parameter("category", category) }

    suspend fun finalResults(): FinalResultsResponse = get("/final_results")

    suspend fun ackFinalResults(): GenericOk =
        post("/final_results", buildJsonObject { put("ack", true) })

    // ── Admin ─────────────────────────────────────────────────────────────
    suspend fun adminParticipants(): ParticipantsResponse = get("/admin/participants")
    suspend fun adminParticipantDetail(userId: String): ParticipantDetailResponse = get("/admin/users/$userId")
    suspend fun adminResetLatestDay(userId: String, requestId: String = java.util.UUID.randomUUID().toString()): ResetLatestDayResponse =
        post("/admin/users/$userId/reset-latest-day", buildJsonObject { put("request_id", requestId) })
    suspend fun adminNotes(
        type: String = "all-visible",
        userId: String? = null,
        day: Int? = null,
        q: String? = null,
        page: Int = 1,
        limit: Int = 25
    ): AdminNotesResponse {
        val params = mutableListOf<String>()
        if (type.isNotBlank()) params.add("type=" + java.net.URLEncoder.encode(type, "UTF-8"))
        if (!userId.isNullOrBlank()) params.add("userId=" + java.net.URLEncoder.encode(userId, "UTF-8"))
        if (day != null && day in 1..50) params.add("day=$day")
        if (!q.isNullOrBlank()) params.add("q=" + java.net.URLEncoder.encode(q, "UTF-8"))
        params.add("page=$page")
        params.add("limit=$limit")
        val qs = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
        return get("/admin/notes$qs")
    }
    suspend fun adminStats(): AdminStats = get("/admin/stats")
    suspend fun adminProgramme(): AdminProgramme = get("/admin/programme")
    suspend fun adminSettings(): AdminSettingsResponse = get("/admin/settings")
    suspend fun adminUpdateSettings(restDayCutoffTime: String): GenericOk =
        put("/admin/settings", buildJsonObject {
            put("rest_day_catchup_cutoff_time", restDayCutoffTime)
        })

    suspend fun adminAssignment(day: Int, book: String, cs: Int, ce: Int): GenericOk =
        post("/admin/manage", buildJsonObject {
            put("action", "assignment"); put("day_number", day); put("book", book)
            put("chapter_start", cs); put("chapter_end", ce)
        })

    suspend fun adminBadge(userId: String, badgeId: String, grant: Boolean): GenericOk =
        post("/admin/manage", buildJsonObject {
            put("action", "badge"); put("user_id", userId); put("badge_id", badgeId); put("grant", grant)
        })

    /** Leader fallback: one-time 6-digit sign-in code (single use, 15 min). The member enters it in the normal reset step. */
    suspend fun adminHelpSignin(userId: String): HelpSigninResponse =
        post("/admin/help_signin", buildJsonObject { put("user_id", userId) })

    suspend fun adminAdjustPoints(userId: String, points: Int, reason: String): GenericOk =
        post("/admin/adjust", buildJsonObject {
            put("action", "points"); put("user_id", userId); put("points", points); put("reason", reason)
        })

    suspend fun adminSetCompletion(userId: String, day: Int, completed: Boolean): GenericOk =
        post("/admin/adjust", buildJsonObject {
            put("action", "completion"); put("user_id", userId); put("day_number", day); put("completed", completed)
        })

    suspend fun adminStartProgramme(confirm: String = "START"): GenericOk =
        post("/admin/programme", buildJsonObject { put("action", "start"); put("confirm", confirm) })

    // ── Scripture bundles (Issue 3) + admin end-testing (Issue 1) ─────────
    suspend fun bundleManifest(): BundleManifest {
        val res: HttpResponse = client.get("https://forgehouse50.pages.dev/bundles/manifest.json") {
            header(HttpHeaders.Accept, "application/json")
        }
        return decode(res, "/bundles/manifest.json")
    }

    /** Download one translation's single bundle file; reports real bytes read. */
    suspend fun fetchBundleFile(urlPath: String, onProgress: (read: Long, total: Long) -> Unit): ByteArray {
        val res: HttpResponse = client.get("https://forgehouse50.pages.dev" + urlPath) { auth() }
        if (res.status.value !in 200..299) throw ApiException(res.status.value, "Bundle download failed (HTTP ${res.status.value})")
        val total = res.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
        val buf = java.io.ByteArrayOutputStream(if (total > 0) total.toInt() else 1 shl 20)
        var read = 0L
        val ch: io.ktor.utils.io.ByteReadChannel = res.body()
        val tmp = ByteArray(64 * 1024)
        while (true) {
            val n = ch.readAvailable(tmp, 0, tmp.size)
            if (n == -1) break
            if (n > 0) { buf.write(tmp, 0, n); read += n; onProgress(read, total) }
        }
        return buf.toByteArray()
    }

    /** Issue 1: End Testing Phase & Reset — wipes all non-admin users + data. */
    suspend fun adminEndTesting(confirm: String = "END_TESTING"): GenericOk =
        post("/admin/end_testing", buildJsonObject { put("confirm", confirm) })

    /** Admin: Dedicated username+password login (contract Part B). */
    suspend fun adminLogin(username: String, password: String): AdminLoginResponse {
        session.sessionToken = null // m3: clear any stale token before a login attempt
        return post("/admin/login", buildJsonObject { put("username", username); put("password", password) })
    }

    /** Admin: Delete single user permanently with confirm: true or name/id confirmation. */
    suspend fun adminDeleteUser(userId: String, confirm: Boolean = true): GenericOk =
        post("/admin/users/$userId/delete", buildJsonObject { put("confirm", confirm) })

    /** Admin: Batch delete multiple users with confirmation word DELETE. */
    suspend fun adminBatchDelete(userIds: List<String>, confirmWord: String = "DELETE"): BatchDeleteResponse =
        post("/admin/users/delete", buildJsonObject {
            put("ids", JsonArray(userIds.map { JsonPrimitive(it) }))
            put("confirm_word", confirmWord)
        })

    /** Admin: Change password and invalidate other sessions (contract Part B). */
    suspend fun adminChangePassword(currentPassword: String, newPassword: String): GenericOk =
        post("/admin/change_password", buildJsonObject {
            put("current_password", currentPassword)
            put("new_password", newPassword)
        })

    /** Upload user profile photo (JPEG/WebP <= 100KB). */
    suspend fun uploadProfilePicture(bytes: ByteArray, contentType: String): GenericOk {
        val res: HttpResponse = client.put("$BASE/profile/picture") {
            auth()
            header(HttpHeaders.ContentType, contentType)
            setBody(bytes)
        }
        return decode(res, "/profile/picture")
    }

    /** Remove user profile photo and revert to illustration avatar. */
    suspend fun removeProfilePicture(): GenericOk = del("/profile/picture")

    /** Admin: Remove a participant's profile photo (moderation). */
    suspend fun adminRemoveProfilePicture(userId: String): GenericOk =
        post("/admin/users/$userId/remove-picture", buildJsonObject {})

    /** Admin (i8): List all app releases and rollout audit entries. */
    suspend fun adminReleases(): AdminReleasesResponse = get("/admin/releases")

    /** Admin (i8): Set rollout channel ('hold' | 'admins_only' | 'everyone') for a release. */
    suspend fun adminUpdateRelease(
        versionCode: Int,
        action: String,
        confirm: String? = null,
        mandatory: Boolean? = null,
        publishToForgebuild: Boolean? = null,
    ): AdminReleaseUpdateResponse = post("/admin/releases", buildJsonObject {
        put("version_code", versionCode)
        put("action", action)
        if (confirm != null) put("confirm", confirm)
        if (mandatory != null) put("mandatory", mandatory)
        if (publishToForgebuild != null) put("publish_to_forgebuild", publishToForgebuild)
    })


    // ── Item i9: Community Chat & Admin Direct Messages ─────────────────────

    suspend fun chatGroupMessages(
        since: String? = null,
        before: String? = null,
        limit: Int = 50,
    ): ChatMessagesResponse = get("/community/chat/messages") {
        parameter("limit", limit)
        if (!since.isNullOrBlank()) parameter("since", since)
        if (!before.isNullOrBlank()) parameter("before", before)
    }

    suspend fun sendGroupMessage(
        text: String,
        replyToId: String? = null,
        clientMsgId: String? = null,
    ): ChatSendResponse = post("/community/chat/messages", buildJsonObject {
        put("text", text)
        if (!replyToId.isNullOrBlank()) put("reply_to_id", replyToId)
        if (!clientMsgId.isNullOrBlank()) put("client_msg_id", clientMsgId)
    })

    suspend fun chatDirectMessages(
        threadId: String? = null,
        since: String? = null,
        before: String? = null,
        limit: Int = 50,
    ): ChatMessagesResponse = get("/community/chat/direct") {
        parameter("limit", limit)
        if (!threadId.isNullOrBlank()) parameter("thread_id", threadId)
        if (!since.isNullOrBlank()) parameter("since", since)
        if (!before.isNullOrBlank()) parameter("before", before)
    }

    suspend fun sendDirectMessage(
        text: String,
        targetUserId: String? = null,
        replyToId: String? = null,
        clientMsgId: String? = null,
    ): ChatSendResponse = post("/community/chat/direct", buildJsonObject {
        put("text", text)
        if (!targetUserId.isNullOrBlank()) put("target_user_id", targetUserId)
        if (!replyToId.isNullOrBlank()) put("reply_to_id", replyToId)
        if (!clientMsgId.isNullOrBlank()) put("client_msg_id", clientMsgId)
    })

    suspend fun chatThreads(): ChatThreadsResponse = get("/community/chat/threads")

    suspend fun chatSync(
        groupSince: String? = null,
        directSince: String? = null,
        threadId: String? = null,
        unreadOnly: Boolean = false,
        background: Boolean = false,
    ): ChatSyncResponse = get("/community/chat/sync") {
        if (unreadOnly) parameter("unread_only", "1")
        if (background) parameter("bg", "1")
        if (!groupSince.isNullOrBlank()) parameter("group_since", groupSince)
        if (!directSince.isNullOrBlank()) parameter("direct_since", directSince)
        if (!threadId.isNullOrBlank()) parameter("thread_id", threadId)
    }

    suspend fun markChatRead(
        channelType: String,
        threadId: String? = null,
        timestamp: String? = null,
    ): GenericOk = post("/community/chat/read", buildJsonObject {
        put("channel_type", channelType)
        if (!threadId.isNullOrBlank()) put("thread_id", threadId)
        if (!timestamp.isNullOrBlank()) put("timestamp", timestamp)
    })

    suspend fun deleteChatMessage(messageId: String): ChatDeleteResponse =
        del("/community/chat/messages/$messageId")

    suspend fun adminDeleteChatMessage(messageId: String): GenericOk =
        del("/admin/community/chat/messages/$messageId")

    suspend fun adminSetChatMute(userId: String, mute: Boolean): ChatMuteResponse =
        post("/admin/community/chat/mute", buildJsonObject {
            put("user_id", userId)
            put("action", if (mute) "mute" else "unmute")
        })

    companion object {
        const val BASE = "https://forgehouse50.pages.dev/api"
    }
}

object ApiErrorMapper {
    const val SESSION_EXPIRED = "Session expired. Please sign in again."
    const val MEMBER_BAD_CREDENTIALS = "Invalid email or password. Please try again."
    const val ADMIN_BAD_CREDENTIALS = "Invalid username or password. Please try again."
    const val RATE_LIMITED = "Too many attempts. Please wait a few minutes."
    const val NO_INTERNET = "No internet connection."
    const val SERVER_PROBLEM = "Server problem, please try again."

    private fun isLoginPath(cleanPath: String) = cleanPath == "/auth/login" || cleanPath == "/admin/login"

    /**
     * Maps by login-vs-session context and backend reason code, never by HTTP status alone:
     * a wrong password on a login endpoint can never produce the session-expired text.
     */
    fun mapHttpError(path: String, status: Int, serverMessage: String?, reason: String? = null): String {
        val cleanPath = path.substringBefore('?')
        val login = isLoginPath(cleanPath)
        // On login endpoints a "session expired" text from the server is never valid (nobody has a session yet).
        val trimmed = serverMessage?.trim()?.takeIf { it.isNotEmpty() }
            ?.takeUnless { login && it.contains("session expired", ignoreCase = true) }
        return when {
            login && status == 401 ->
                if (cleanPath == "/admin/login") ADMIN_BAD_CREDENTIALS else MEMBER_BAD_CREDENTIALS
            status == 429 && (login || reason == "rate_limited") && cleanPath != "/auth/forgot_password" -> RATE_LIMITED
            status == 401 -> SESSION_EXPIRED // token_expired / token_revoked / token_missing on a session endpoint
            status == 400 -> trimmed ?: "Invalid request details. Please check your input."
            status == 403 -> trimmed ?: "You do not have permission to perform this action."
            status == 404 -> trimmed ?: "The requested item could not be found."
            status == 405 -> "Could not save your note. Please try again."
            status == 429 -> trimmed ?: "Rate limit reached. Please wait a moment and try again."
            status in 500..599 -> SERVER_PROBLEM
            else -> trimmed ?: "Request failed. Please try again."
        }
    }
}
