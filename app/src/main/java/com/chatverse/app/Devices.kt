package com.chatverse.app

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Identitas perangkat ini. Diturunkan dari ANDROID_ID, jadi tetap sama setelah pasang ulang aplikasi. */
internal object DeviceIdentity {
    fun id(context: Context): String {
        val raw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val bytes = MessageDigest.getInstance("SHA-256").digest(("chatverse-device:$raw").toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun label(): String = android.os.Build.MODEL.orEmpty().take(60)

    /** Mendaftarkan perangkat ini kalau akun belum punya perangkat terdaftar. Hasil: trusted, registered, denied. */
    suspend fun registerCurrent(context: Context, accessToken: String): String {
        val body = JSONObject().put("p_device_id", id(context)).put("p_label", label())
        val (code, text) = supabaseCall("/rest/v1/rpc/register_current_device", accessToken, "POST", body)
        return if (code in 200..299) text.trim().trim('"') else ""
    }
}

private class TrustedDevice(val id: String, val deviceId: String, val label: String, val lastSeen: String)

private fun parseDevices(text: String): List<TrustedDevice> = runCatching {
    val rows = JSONArray(text)
    (0 until rows.length()).map { i ->
        val o = rows.getJSONObject(i)
        TrustedDevice(o.optString("id"), o.optString("device_id"), o.optString("label"), o.optString("last_seen_at"))
    }
}.getOrDefault(emptyList())

/** Daftar perangkat terdaftar. Perangkat lain bisa dicabut; perangkat ini tidak. */
@Composable
internal fun DevicesDialog(accessToken: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentId = remember { DeviceIdentity.id(context) }
    var devices by remember { mutableStateOf<List<TrustedDevice>?>(null) }
    var error by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }

    LaunchedEffect(tick) {
        val (code, text) = supabaseCall("/rest/v1/trusted_devices?select=id,device_id,label,last_seen_at&order=last_seen_at.desc", accessToken)
        if (code in 200..299) { devices = parseDevices(text); error = "" } else error = "Daftar perangkat belum bisa dimuat."
    }

    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup") } },
        title = { Text("Perangkat terdaftar") },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Hanya perangkat di daftar ini yang bisa masuk tanpa persetujuan. Perangkat baru harus kamu setujui dari perangkat lama. " +
                        "Mencabut perangkat tidak mengeluarkannya sekarang; ia hanya tidak bisa masuk lagi setelah keluar.",
                    fontSize = 13.sp, color = Color(0xFF8A94AD)
                )
                if (error.isNotBlank()) Text(error, color = Color(0xFFE0594F), fontSize = 13.sp)
                val list = devices
                if (list == null && error.isBlank()) Text("Memuat…", fontSize = 13.sp)
                list?.let {
                    if (it.isEmpty()) Text("Perangkat ini belum terdaftar. Keluar lalu masuk lagi untuk mendaftarkannya.", fontSize = 13.sp)
                    it.forEach { d ->
                        val self = d.deviceId == currentId
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(d.label.ifBlank { "Perangkat tanpa nama" } + if (self) " (perangkat ini)" else "", fontSize = 15.sp)
                                Text("Terakhir aktif ${d.lastSeen.take(10)}", fontSize = 12.sp, color = Color(0xFF8A94AD))
                            }
                            if (!self) {
                                TextButton(onClick = {
                                    scope.launch {
                                        val (code, _) = supabaseCall("/rest/v1/rpc/revoke_device", accessToken, "POST", JSONObject().put("p_id", d.id))
                                        if (code in 200..299) tick++ else error = "Gagal mencabut perangkat."
                                    }
                                }) { Text("Cabut", color = Color(0xFFE0594F)) }
                            }
                        }
                    }
                }
            }
        }
    )
}
