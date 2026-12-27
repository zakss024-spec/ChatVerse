package com.chatverse.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val INVITE_HOST = "chatverse-id.vercel.app"

/** Kode undangan yang masuk lewat link atau QR, menunggu pengguna masuk dan memutuskan. */
internal object InviteState {
    var pendingCode by mutableStateOf("")

    fun handle(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        val code = when {
            data.scheme == "chatverse" && data.host == "i" -> data.pathSegments.firstOrNull()
            (data.scheme == "https" || data.scheme == "http") && data.host == INVITE_HOST && data.pathSegments.firstOrNull() == "i" ->
                data.pathSegments.getOrNull(1)
            else -> null
        }.orEmpty()
        if (isValidCode(code)) pendingCode = code
    }

    /** Menerima link lengkap atau kode saja (hasil pindai QR). */
    fun fromText(text: String): String {
        val trimmed = text.trim()
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
        val candidate = if (uri?.host == INVITE_HOST) uri.pathSegments.getOrNull(1).orEmpty()
        else if (uri?.scheme == "chatverse" && uri.host == "i") uri.pathSegments.firstOrNull().orEmpty()
        else trimmed
        return candidate.takeIf(::isValidCode).orEmpty()
    }

    private fun isValidCode(code: String) = Regex("^[0-9a-f]{16}$").matches(code)
}

internal fun inviteLink(code: String) = "https://$INVITE_HOST/i/$code"

private suspend fun createInvite(token: String, kind: String, target: String?): String? {
    val body = JSONObject().put("p_kind", kind)
    if (target != null) body.put("p_target", target)
    val (status, text) = supabaseCall("/rest/v1/rpc/create_invite", token, "POST", body)
    return if (status in 200..299) text.trim().trim('"').takeIf { it.length == 16 } else null
}

private suspend fun qrBitmap(text: String, size: Int = 640): Bitmap = withContext(Dispatchers.Default) {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) {
        bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
    }
    bitmap
}

private fun scanQr(context: Context, onText: (String) -> Unit, onError: () -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE).build()
    GmsBarcodeScanning.getClient(context, options).startScan()
        .addOnSuccessListener { onText(it.rawValue.orEmpty()) }
        .addOnFailureListener { onError() }
}

/** Link undangan dan kode QR. kind: friend, group, atau community. */
@Composable
internal fun ShareInviteDialog(accessToken: String, kind: String, target: String?, title: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var qr by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(kind, target) {
        val created = createInvite(accessToken, kind, target)
        if (created == null) { error = "Link undangan belum bisa dibuat."; return@LaunchedEffect }
        code = created
        qr = qrBitmap(inviteLink(created))
    }

    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup") } },
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (error.isNotBlank()) Text(error, color = Color(0xFFE0594F), fontSize = 13.sp)
                qr?.let { Image(it.asImageBitmap(), contentDescription = "Kode QR undangan", modifier = Modifier.size(200.dp)) }
                if (code.isNotBlank()) Text(inviteLink(code), fontSize = 12.sp, color = Color(0xFF8A94AD))
                if (note.isNotBlank()) Text(note, fontSize = 12.sp)
                if (code.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            context.startActivity(Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_TEXT, "Gabung ke ChatVerse lewat link ini: ${inviteLink(code)}"),
                                "Bagikan undangan"
                            ))
                        }) { Text("Bagikan") }
                        TextButton(onClick = {
                            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                                .setPrimaryClip(ClipData.newPlainText("Link undangan", inviteLink(code)))
                            note = "Link disalin."
                        }) { Text("Salin") }
                    }
                }
                if (kind == "friend") {
                    TextButton(onClick = {
                        scanQr(context, { raw ->
                            val scanned = InviteState.fromText(raw)
                            if (scanned.isNotBlank()) { InviteState.pendingCode = scanned; onClose() } else note = "Kode QR ini bukan undangan ChatVerse."
                        }, { note = "Pemindai tidak tersedia di HP ini." })
                    }) { Text("Pindai kode teman") }
                    Text("Link ini tetap sama sampai kamu mencabutnya, jadi aman dicetak atau dipasang di profil.", fontSize = 11.sp, color = Color(0xFF8A94AD))
                } else {
                    Text("Link berlaku 7 hari. Siapa pun yang punya link bisa bergabung.", fontSize = 11.sp, color = Color(0xFF8A94AD))
                }
            }
        }
    )
}

/** Dialog yang muncul setelah membuka link atau memindai QR: pratinjau lalu Gabung. */
@Composable
internal fun InviteJoinDialog(accessToken: String, code: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var kind by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("loading") } // loading, ready, invalid, joined, failed
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(code) {
        val (status, text) = supabaseCall("/rest/v1/rpc/preview_invite", accessToken, "POST", JSONObject().put("p_code", code))
        val json = if (status in 200..299) runCatching { JSONObject(text) }.getOrNull() else null
        if (json?.optBoolean("valid") == true) {
            kind = json.optString("kind"); name = json.optString("name"); state = "ready"
        } else state = "invalid"
    }

    val what = when (kind) { "friend" -> "menambahkan $name sebagai teman"; "group" -> "bergabung ke grup $name"; else -> "bergabung ke komunitas $name" }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Undangan ChatVerse") },
        text = {
            Text(when (state) {
                "loading" -> "Memeriksa undangan…"
                "ready" -> "Kamu diundang untuk $what."
                "joined" -> if (kind == "friend") "$name sudah ada di daftar chatmu." else "Kamu sudah bergabung ke $name. Buka dari daftar chat atau komunitas."
                "failed" -> "Tidak bisa bergabung sekarang. Undangannya mungkin sudah penuh, dicabut, atau diblokir."
                else -> "Link undangan ini sudah tidak berlaku."
            })
        },
        confirmButton = {
            if (state == "ready") {
                TextButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        val (status, _) = supabaseCall("/rest/v1/rpc/redeem_invite", accessToken, "POST", JSONObject().put("p_code", code))
                        busy = false
                        state = if (status in 200..299) "joined" else "failed"
                    }
                }) { Text(if (kind == "friend") "Tambah" else "Gabung") }
            } else TextButton(onClick = onClose) { Text("Tutup") }
        },
        dismissButton = { if (state == "ready") TextButton(onClick = onClose) { Text("Nanti") } }
    )
}
