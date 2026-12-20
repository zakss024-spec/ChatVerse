package com.chatverse.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Pengaturan dari server (tabel public.app_config, baris "flags"). Dipakai sebagai saklar fitur:
 * kalau sebuah fitur bermasalah, admin mematikannya dari database tanpa rilis APK baru.
 * Nilai terakhir disimpan di HP, jadi tanpa internet aplikasi memakai nilai terakhir yang diketahui.
 * Fitur yang tidak disebut di server dianggap menyala.
 */
object RemoteConfig {
    private const val PREFS = "chatverse_remote_config"
    private const val KEY = "flags"

    @Volatile private var flags: JSONObject = JSONObject()

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .callTimeout(9, TimeUnit.SECONDS)
        .build()

    fun load(context: Context) {
        flags = runCatching {
            JSONObject(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "{}") ?: "{}")
        }.getOrDefault(JSONObject())
    }

    fun enabled(name: String): Boolean = flags.optBoolean(name, true)

    const val DISABLED_MESSAGE = "Fitur ini dimatikan sementara. Coba lagi nanti."

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(BuildConfig.SUPABASE_URL + "/rest/v1/app_config?key=eq.flags&select=value")
                .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .header("Authorization", "Bearer " + BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use
                val rows = org.json.JSONArray(response.body?.string().orEmpty())
                if (rows.length() == 0) return@use
                val value = rows.getJSONObject(0).optJSONObject("value") ?: return@use
                flags = value
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, value.toString()).apply()
            }
        }
    }
}
