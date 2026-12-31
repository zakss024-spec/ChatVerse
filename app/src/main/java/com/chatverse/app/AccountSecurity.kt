package com.chatverse.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Calls the public username-auth function (no session yet). Returns HTTP code + JSON body. */
private val securityClient = OkHttpClient()

internal suspend fun authFunction(payload: JSONObject): Pair<Int, JSONObject?> = withContext(Dispatchers.IO) {
    try {
        val request = Request.Builder()
            .url(BuildConfig.SUPABASE_URL + "/functions/v1/username-auth")
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        securityClient.newCall(request).execute().use { r ->
            r.code to runCatching { JSONObject(r.body?.string().orEmpty()) }.getOrNull()
        }
    } catch (_: Exception) {
        0 to null
    }
}

/** Another device tried to sign in to a protected account: wait for approval or an email code. */
@Composable
internal fun PendingLoginDialog(
    requestId: String,
    secret: String,
    username: String,
    password: String,
    emailMasked: String,
    onSuccess: (String, String) -> Unit,
    onCancel: () -> Unit,
) {
    var info by remember { mutableStateOf("") }
    var fatal by remember { mutableStateOf(false) }
    var codeMode by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun base() = JSONObject().put("request_id", requestId).put("poll_secret", secret)
        .put("username", username).put("password", password)

    fun handle(result: Pair<Int, JSONObject?>): Boolean {
        val body = result.second
        val token = body?.optString("access_token").orEmpty()
        val refresh = body?.optString("refresh_token").orEmpty()
        if (result.first in 200..299 && token.isNotBlank() && refresh.isNotBlank()) {
            onSuccess(token, refresh)
            return true
        }
        return false
    }

    LaunchedEffect(requestId) {
        while (!fatal) {
            delay(3000)
            if (busy) continue
            val result = authFunction(base().put("action", "poll"))
            if (handle(result)) return@LaunchedEffect
            val status = result.second?.optString("status").orEmpty()
            if (status == "denied" || status == "expired" || result.first == 401) {
                info = result.second?.optString("error")?.takeIf { it.isNotBlank() } ?: "Permintaan masuk tidak berlaku lagi."
                fatal = true
            }
        }
    }

    AlertDialog(
        onDismissRequest = {},
        title = { Text("Menunggu persetujuan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (fatal) {
                    Text(info, color = Color(0xFFFF8FA3), fontSize = 14.sp)
                } else {
                    Text(
                        "Akun ini dilindungi. Buka ChatVerse di perangkat lain yang sudah masuk, lalu pilih Terima. Permintaan berlaku 5 menit.",
                        fontSize = 14.sp
                    )
                    if (!codeMode && emailMasked.isNotBlank()) {
                        TextButton(onClick = {
                            busy = true
                            scope.launch {
                                val r = authFunction(base().put("action", "email_code"))
                                busy = false
                                if (r.first in 200..299) { codeMode = true; info = "Kode dikirim ke $emailMasked." }
                                else info = r.second?.optString("error")?.takeIf { it.isNotBlank() } ?: "Kode belum dapat dikirim."
                            }
                        }, enabled = !busy) { Text("Tidak punya perangkat lain? Kirim kode ke $emailMasked") }
                    } else if (emailMasked.isNotBlank()) {
                        OutlinedTextField(
                            value = code, onValueChange = { code = it.filter(Char::isDigit).take(6) },
                            label = { Text("Kode 6 angka") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(onClick = {
                            busy = true
                            scope.launch {
                                val r = authFunction(base().put("action", "verify_email_code").put("code", code))
                                busy = false
                                if (!handle(r)) info = r.second?.optString("error")?.takeIf { it.isNotBlank() } ?: "Kode belum dapat diperiksa."
                            }
                        }, enabled = !busy && code.length == 6) { Text("Verifikasi kode") }
                    }
                    if (info.isNotBlank()) Text(info, color = Color(0xFF8A94AD), fontSize = 13.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text(if (fatal) "Tutup" else "Batal") } }
    )
}

/** Shows "somebody wants to sign in" with Terima / Tolak while the app is open. */
@Composable
internal fun LoginApprovalWatcher(accessToken: String) {
    var requestId by remember { mutableStateOf("") }
    var device by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(accessToken) {
        while (true) {
            if (requestId.isBlank()) {
                runCatching {
                    val now = java.time.Instant.now().toString()
                    val r = supabaseCall(
                        "/rest/v1/login_requests?status=eq.pending&expires_at=gt.$now&select=id,device_label&order=created_at.desc&limit=1",
                        accessToken
                    )
                    if (r.first in 200..299) {
                        val arr = org.json.JSONArray(r.second)
                        if (arr.length() > 0) {
                            val o = arr.getJSONObject(0)
                            requestId = o.optString("id")
                            device = o.optString("device_label")
                        }
                    }
                }
            }
            delay(4000)
        }
    }

    if (requestId.isNotBlank()) {
        fun decide(approve: Boolean) {
            busy = true
            scope.launch {
                val r = runCatching {
                    supabaseCall(
                        "/rest/v1/rpc/decide_login_request", accessToken, "POST",
                        JSONObject().put("p_id", requestId).put("p_approve", approve)
                    )
                }.getOrNull()
                busy = false
                if (r != null && r.first in 200..299) { requestId = ""; error = "" }
                else error = "Gagal memproses. Coba lagi."
            }
        }
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Ada yang mencoba masuk") },
            text = {
                Column {
                    Text("Perangkat: ${device.ifBlank { "tidak dikenal" }} ingin masuk ke akunmu. Terima hanya jika itu kamu.")
                    if (error.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(error, color = Color(0xFFFF8FA3), fontSize = 13.sp) }
                }
            },
            confirmButton = { TextButton(onClick = { decide(true) }, enabled = !busy) { Text("Terima") } },
            dismissButton = { TextButton(onClick = { decide(false) }, enabled = !busy) { Text("Tolak", color = Color(0xFFFF5470)) } }
        )
    }
}

/** Settings dialog: link / unlink the account's email with a 6-digit code. */
@Composable
internal fun EmailLinkDialog(accessToken: String, onClose: () -> Unit) {
    var loading by remember { mutableStateOf(true) }
    var linkedMasked by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("link") }
    var codeSent by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    suspend fun call(payload: JSONObject): Pair<Int, JSONObject?> {
        val r = runCatching { supabaseCall("/functions/v1/account-link", accessToken, "POST", payload) }.getOrNull()
            ?: return 0 to null
        return r.first to runCatching { JSONObject(r.second) }.getOrNull()
    }

    suspend fun refresh() {
        val r = call(JSONObject().put("action", "status"))
        linkedMasked = if (r.second?.optBoolean("linked") == true) r.second?.optString("email_masked").orEmpty() else ""
        loading = false
    }
    LaunchedEffect(accessToken) { refresh() }

    fun sendCode(p: String) {
        busy = true; message = ""
        scope.launch {
            val payload = JSONObject().put("action", "send_code").put("purpose", p)
            if (p == "link") payload.put("email", email.trim())
            val r = call(payload)
            busy = false
            if (r.first in 200..299) { purpose = p; codeSent = true; code = ""; message = "Kode 6 angka sudah dikirim. Berlaku 10 menit." }
            else message = r.second?.optString("error")?.takeIf { it.isNotBlank() } ?: "Kode belum dapat dikirim."
        }
    }

    fun verify() {
        busy = true; message = ""
        scope.launch {
            val r = call(JSONObject().put("action", "verify_code").put("purpose", purpose).put("code", code))
            busy = false
            if (r.first in 200..299) {
                codeSent = false; code = ""; email = ""
                refresh()
                message = if (purpose == "link") "Email berhasil ditautkan." else "Tautan email dilepas."
            } else message = r.second?.optString("error")?.takeIf { it.isNotBlank() } ?: "Kode belum dapat diperiksa."
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Tautkan email") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    loading -> Text("Memuat...")
                    codeSent -> {
                        Text(if (purpose == "link") "Masukkan kode yang dikirim ke emailmu." else "Masukkan kode yang dikirim ke $linkedMasked untuk melepas tautan.", fontSize = 14.sp)
                        OutlinedTextField(
                            value = code, onValueChange = { code = it.filter(Char::isDigit).take(6) },
                            label = { Text("Kode 6 angka") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    linkedMasked.isNotBlank() -> Text(
                        "Email tertaut: $linkedMasked\n\nSetiap login baru ke akunmu harus kamu setujui dari perangkat yang sudah masuk, atau lewat kode email.",
                        fontSize = 14.sp
                    )
                    else -> {
                        Text("Tautkan email supaya akunmu tidak mudah dibobol. Kami kirim kode 6 angka untuk memastikan email itu milikmu.", fontSize = 14.sp)
                        OutlinedTextField(
                            value = email, onValueChange = { email = it.take(254) },
                            label = { Text("Alamat email") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (message.isNotBlank()) Text(message, color = Color(0xFF8A94AD), fontSize = 13.sp)
            }
        },
        confirmButton = {
            when {
                loading -> {}
                codeSent -> TextButton(onClick = { verify() }, enabled = !busy && code.length == 6) { Text("Verifikasi") }
                linkedMasked.isNotBlank() -> TextButton(onClick = { sendCode("unlink") }, enabled = !busy) { Text("Lepas tautan", color = Color(0xFFFF5470)) }
                else -> TextButton(onClick = { sendCode("link") }, enabled = !busy && email.contains("@")) { Text("Kirim kode") }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Tutup") } }
    )
}
