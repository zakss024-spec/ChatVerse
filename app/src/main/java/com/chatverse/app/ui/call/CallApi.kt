package com.chatverse.app.ui.call

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.chatverse.app.BuildConfig
import com.chatverse.app.SessionRefresh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/** A call shown on screen, either one we placed or one we are answering. */
data class ActiveCall(
    val callId: String,
    val peerName: String,
    val video: Boolean,
    val outgoing: Boolean
)

/** Process-wide call state observed by [CallOverlay]. */
object CallCenter {
    var active by mutableStateOf<ActiveCall?>(null)
    var incoming by mutableStateOf<ActiveCall?>(null)
}

data class LiveKitCredentials(val serverUrl: String, val participantToken: String)

data class RingingCall(val id: String, val callerId: String, val video: Boolean)

/** Small REST client for the call RPCs and the livekit-token Edge Function. */
internal object CallApi {
    private val client = OkHttpClient()
    private val jsonType = "application/json".toMediaType()

    private fun bearer(token: String) = SessionRefresh.accessToken.ifBlank { token }

    private suspend fun request(
        path: String,
        token: String,
        method: String = "GET",
        body: JSONObject? = null
    ): Pair<Int, String> = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(BuildConfig.SUPABASE_URL + path)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer " + bearer(token))
            .addHeader("Content-Type", "application/json")
        if (method == "POST") builder.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
        else builder.get()
        client.newCall(builder.build()).execute().use { it.code to it.body?.string().orEmpty() }
    }

    /** Asks the server to push a "calling you" notification to the callee's device(s). Best effort. */
    suspend fun notifyCallee(token: String, callId: String) {
        runCatching {
            request("/functions/v1/send-call-notification", token, "POST", JSONObject().put("call_id", callId))
        }
    }

    suspend fun myId(token: String): String? = runCatching {
        val r = request("/auth/v1/user", token)
        if (r.first in 200..299) JSONObject(r.second).optString("id").ifBlank { null } else null
    }.getOrNull()

    suspend fun peerOf(token: String, conversationId: String, myId: String): String? = runCatching {
        val r = request(
            "/rest/v1/conversation_members?conversation_id=eq.$conversationId&select=user_id",
            token
        )
        if (r.first !in 200..299) return@runCatching null
        val rows = JSONArray(r.second)
        (0 until rows.length()).map { rows.getJSONObject(it).optString("user_id") }
            .firstOrNull { it.isNotBlank() && it != myId }
    }.getOrNull()

    /** Returns the new call id, or null with [error] populated by the caller. */
    suspend fun start(token: String, conversationId: String, calleeId: String, video: Boolean): Pair<String?, String?> =
        runCatching {
            val r = request(
                "/rest/v1/rpc/start_call", token, "POST",
                JSONObject().put("p_conversation_id", conversationId)
                    .put("p_callee_id", calleeId)
                    .put("p_call_type", if (video) "video" else "audio")
            )
            if (r.first in 200..299) {
                r.second.trim().trim('"').ifBlank { null } to null
            } else {
                val message = runCatching { JSONObject(r.second).optString("message") }.getOrDefault("")
                null to when {
                    message.contains("active call") -> "Masih ada panggilan aktif di chat ini."
                    else -> "Panggilan gagal dimulai (${r.first})."
                }
            }
        }.getOrElse { null to "Koneksi bermasalah. Panggilan tidak dapat dimulai." }

    suspend fun setStatus(token: String, callId: String, status: String): Boolean = runCatching {
        request(
            "/rest/v1/rpc/update_call_status", token, "POST",
            JSONObject().put("p_call_id", callId).put("p_status", status)
        ).first in 200..299
    }.getOrDefault(false)

    suspend fun status(token: String, callId: String): String? = runCatching {
        val r = request("/rest/v1/call_sessions?id=eq.$callId&select=status", token)
        if (r.first !in 200..299) return@runCatching null
        val rows = JSONArray(r.second)
        if (rows.length() == 0) null else rows.getJSONObject(0).optString("status").ifBlank { null }
    }.getOrNull()

    suspend fun findRinging(token: String, myId: String): RingingCall? = runCatching {
        val r = request(
            "/rest/v1/call_sessions?callee_id=eq.$myId&status=eq.ringing&select=id,caller_id,call_type&order=created_at.desc&limit=1",
            token
        )
        if (r.first !in 200..299) return@runCatching null
        val rows = JSONArray(r.second)
        if (rows.length() == 0) return@runCatching null
        val row = rows.getJSONObject(0)
        RingingCall(row.optString("id"), row.optString("caller_id"), row.optString("call_type") == "video")
    }.getOrNull()

    suspend fun displayName(token: String, userId: String): String = runCatching {
        val r = request("/rest/v1/profiles?id=eq.$userId&select=username,display_name", token)
        if (r.first !in 200..299) return@runCatching "ChatVerse"
        val rows = JSONArray(r.second)
        if (rows.length() == 0) return@runCatching "ChatVerse"
        val row = rows.getJSONObject(0)
        row.optString("display_name").ifBlank { row.optString("username") }.ifBlank { "ChatVerse" }
    }.getOrDefault("ChatVerse")

    suspend fun livekitCredentials(token: String, callId: String): LiveKitCredentials? = runCatching {
        val r = request("/functions/v1/livekit-token", token, "POST", JSONObject().put("call_id", callId))
        if (r.first !in 200..299) return@runCatching null
        val body = JSONObject(r.second)
        val url = body.optString("server_url")
        val participant = body.optString("participant_token")
        if (url.isBlank() || participant.isBlank()) null else LiveKitCredentials(url, participant)
    }.getOrNull()
}

/** Entry point used by the chat screen to place a call. */
object CallLauncher {
    /** Returns a user-facing error message, or null when the call screen was opened. */
    suspend fun start(accessToken: String, conversationId: String, peerName: String, video: Boolean): String? {
        if (CallCenter.active != null || CallCenter.incoming != null) return "Selesaikan panggilan yang sedang berjalan dulu."
        val me = CallApi.myId(accessToken) ?: return "Sesi perlu diperbarui. Coba lagi."
        val peer = CallApi.peerOf(accessToken, conversationId, me)
            ?: return "Panggilan hanya tersedia untuk chat pribadi."
        val (callId, error) = CallApi.start(accessToken, conversationId, peer, video)
        if (callId == null) return error ?: "Panggilan gagal dimulai."
        CallCenter.active = ActiveCall(callId, peerName, video, outgoing = true)
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            CallApi.notifyCallee(accessToken, callId)
        }
        return null
    }
}
