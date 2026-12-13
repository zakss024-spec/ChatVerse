package com.chatverse.app.ui.live

import com.chatverse.app.BuildConfig
import com.chatverse.app.SessionRefresh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class LiveStream(val id: String, val hostId: String, val title: String, val hostName: String)

data class LiveCredentials(val serverUrl: String, val token: String, val isHost: Boolean, val title: String)

internal object LiveApi {
    private val client = OkHttpClient()
    private val jsonType = "application/json".toMediaType()

    private suspend fun call(
        path: String, token: String, method: String = "GET", body: JSONObject? = null, prefer: String? = null
    ): Pair<Int, String> = withContext(Dispatchers.IO) {
        val t = SessionRefresh.accessToken.ifBlank { token }
        val b = Request.Builder().url(BuildConfig.SUPABASE_URL + path)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $t")
            .addHeader("Content-Type", "application/json")
        if (prefer != null) b.addHeader("Prefer", prefer)
        val rb = (body ?: JSONObject()).toString().toRequestBody(jsonType)
        when (method) {
            "POST" -> b.post(rb)
            "PATCH" -> b.patch(rb)
            else -> b.get()
        }
        client.newCall(b.build()).execute().use { it.code to it.body?.string().orEmpty() }
    }

    suspend fun listActive(token: String): List<LiveStream> = runCatching {
        val r = call("/rest/v1/live_streams?ended_at=is.null&started_at=gt.${java.net.URLEncoder.encode(java.time.Instant.now().minusSeconds(6 * 3600).toString(), "UTF-8")}&select=id,host_id,title&order=started_at.desc&limit=30", token)
        if (r.first !in 200..299) return@runCatching emptyList()
        val rows = JSONArray(r.second)
        val hosts = (0 until rows.length()).map { rows.getJSONObject(it).optString("host_id") }.distinct()
        val names = mutableMapOf<String, String>()
        if (hosts.isNotEmpty()) {
            val p = call("/rest/v1/profiles?id=in.(${hosts.joinToString(",")})&select=id,username,display_name", token)
            if (p.first in 200..299) {
                val pa = JSONArray(p.second)
                for (i in 0 until pa.length()) {
                    val x = pa.getJSONObject(i)
                    names[x.optString("id")] = x.optString("display_name").ifBlank { x.optString("username") }
                }
            }
        }
        (0 until rows.length()).map {
            val x = rows.getJSONObject(it)
            LiveStream(x.optString("id"), x.optString("host_id"), x.optString("title"), names[x.optString("host_id")] ?: "Pengguna")
        }
    }.getOrDefault(emptyList())

    suspend fun create(token: String, title: String): String? = runCatching {
        val r = call("/rest/v1/live_streams", token, "POST", JSONObject().put("title", title.take(80)), "return=representation")
        if (r.first !in 200..299) return@runCatching null
        JSONArray(r.second).getJSONObject(0).optString("id").ifBlank { null }
    }.getOrNull()

    suspend fun end(token: String, id: String) {
        runCatching {
            call("/rest/v1/live_streams?id=eq.$id", token, "PATCH",
                JSONObject().put("ended_at", java.time.Instant.now().toString()))
        }
    }

    suspend fun credentials(token: String, id: String): LiveCredentials? = runCatching {
        val r = call("/functions/v1/live-token", token, "POST", JSONObject().put("stream_id", id))
        if (r.first !in 200..299) return@runCatching null
        val b = JSONObject(r.second)
        LiveCredentials(b.optString("server_url"), b.optString("participant_token"), b.optString("role") == "host", b.optString("title"))
    }.getOrNull()
}
