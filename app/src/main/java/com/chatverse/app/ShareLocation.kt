package com.chatverse.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.Locale
import kotlin.coroutines.resume

/** Pesan lokasi: teks biasa yang baris terakhirnya penanda [[geo:lat,lng]]. Dibuka lewat aplikasi peta di HP. */
internal object GeoMarker {
    private val regex = Regex("""\[\[geo:(-?\d{1,3}(?:\.\d+)?),(-?\d{1,3}(?:\.\d+)?)]]""")

    fun parse(content: String): Pair<Double, Double>? {
        val m = regex.find(content) ?: return null
        val lat = m.groupValues[1].toDoubleOrNull() ?: return null
        val lng = m.groupValues[2].toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return lat to lng
    }

    fun build(lat: Double, lng: Double): String =
        "📍 Lokasi saya\n[[geo:" + String.format(Locale.US, "%.5f", lat) + "," + String.format(Locale.US, "%.5f", lng) + "]]"
}

internal fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Lokasi terbaru yang bisa didapat dalam beberapa detik, atau null kalau HP belum punya lokasi. */
@SuppressLint("MissingPermission")
internal suspend fun currentLocation(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
    val last = withContext(Dispatchers.IO) {
        providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    }
    if (last != null && System.currentTimeMillis() - last.time < 2 * 60_000) return last
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && providers.isNotEmpty()) {
        val provider = if (LocationManager.GPS_PROVIDER in providers) LocationManager.GPS_PROVIDER else providers.first()
        val fresh = withTimeoutOrNull(8_000) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = android.os.CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { cont.resume(it) }
            }
        }
        if (fresh != null) return fresh
    }
    return last
}

@Composable
internal fun ShareLocationDialog(onConfirm: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Bagikan lokasimu?") },
        text = { Text("Titik lokasimu saat ini dikirim ke chat ini, akurat sampai beberapa meter. Semua orang di chat bisa melihatnya. Lokasi tidak diperbarui otomatis setelah terkirim.") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Bagikan") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Batal") } }
    )
}

/** Kartu lokasi di gelembung pesan. Ketuk untuk membuka aplikasi peta di HP. */
@Composable
internal fun LocationCard(lat: Double, lng: Double, textColor: Color) {
    val context = LocalContext.current
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).background(textColor.copy(alpha = 0.10f))
            .clickable {
                val label = Uri.encode("Lokasi dari ChatVerse")
                val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($label)")
                val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }.onFailure {
                    android.widget.Toast.makeText(context, "Tidak ada aplikasi peta di HP ini.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text("📍 Lokasi dibagikan", color = textColor, fontSize = 14.sp)
        Text(String.format(Locale.US, "%.5f, %.5f", lat, lng), color = textColor.copy(alpha = 0.65f), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
        Text("Ketuk untuk buka di aplikasi peta", color = textColor, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

internal suspend fun sendLocationMessage(accessToken: String, conversationId: String, myUserId: String, lat: Double, lng: Double): String? {
    val body = JSONObject().put("conversation_id", conversationId).put("sender_id", myUserId)
        .put("message_type", "text").put("content", GeoMarker.build(lat, lng))
    val sent = supabaseCall("/rest/v1/messages?select=id", accessToken, "POST", body, true)
    if (sent.first !in 200..299) return "Lokasi gagal dikirim (" + sent.first + ")."
    val id = runCatching { org.json.JSONArray(sent.second).optJSONObject(0)?.optString("id").orEmpty() }.getOrDefault("")
    notifyConversationMembers(accessToken, conversationId, id)
    return null
}
