package com.chatverse.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private data class ScheduledItem(val id: String, val text: String, val at: ZonedDateTime)

private val scheduleFormat = DateTimeFormatter.ofPattern("d MMM HH:mm")

/**
 * Schedule the text in the message box to be sent later, and see / cancel what is already scheduled
 * in this chat. The server sends it at the chosen time even when the app is closed. Text only.
 */
@Composable
internal fun ScheduleMessageDialog(
    accessToken: String,
    conversationId: String,
    myUserId: String,
    draft: String,
    onScheduled: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val zone = remember { ZoneId.systemDefault() }
    var pending by remember { mutableStateOf(listOf<ScheduledItem>()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val text = draft.trim()

    suspend fun reload() {
        val r = runCatching {
            supabaseCall(
                "/rest/v1/scheduled_messages?conversation_id=eq.$conversationId&status=eq.pending&select=id,content,send_at&order=send_at.asc",
                accessToken
            )
        }.getOrNull()
        if (r != null && r.first in 200..299) {
            val a = JSONArray(r.second)
            pending = (0 until a.length()).map {
                val o = a.getJSONObject(it)
                ScheduledItem(o.optString("id"), o.optString("content"), Instant.parse(o.optString("send_at")).atZone(zone))
            }
        }
    }
    LaunchedEffect(conversationId) { reload() }

    fun schedule(at: ZonedDateTime) {
        if (busy || text.isEmpty() || myUserId.isBlank()) return
        if (!RemoteConfig.enabled("scheduled")) { status = RemoteConfig.DISABLED_MESSAGE; return }
        if (!at.isAfter(ZonedDateTime.now(zone).plusSeconds(30))) { status = "Pilih waktu yang lebih nanti."; return }
        busy = true; status = ""
        scope.launch {
            val body = JSONObject().put("conversation_id", conversationId).put("sender_id", myUserId)
                .put("content", text.take(2000)).put("send_at", at.toInstant().toString())
            val r = runCatching { supabaseCall("/rest/v1/scheduled_messages", accessToken, "POST", body) }.getOrNull()
            busy = false
            if (r != null && r.first in 200..299) { onScheduled(); reload(); status = "Dijadwalkan ${at.format(scheduleFormat)}" }
            else status = "Gagal menjadwalkan (${r?.first ?: "koneksi"})."
        }
    }

    fun pickCustom() {
        val now = ZonedDateTime.now(zone)
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min ->
                schedule(ZonedDateTime.of(y, m + 1, d, h, min, 0, 0, zone))
            }, now.hour, now.minute, true).show()
        }, now.year, now.monthValue - 1, now.dayOfMonth).show()
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CV.surface,
        titleContentColor = CV.text,
        textContentColor = CV.text,
        title = { Text("Jadwalkan pesan", fontFamily = DisplayFont) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (text.isEmpty()) {
                    Text("Tulis pesan di kolom chat dulu, lalu buka menu ini lagi.", color = CV.muted, fontSize = 13.sp)
                } else {
                    Text("“${text.take(120)}”", color = CV.text, fontSize = 14.sp, maxLines = 3)
                    val now = ZonedDateTime.now(zone)
                    val options = buildList {
                        add("15 menit lagi" to now.plusMinutes(15))
                        add("1 jam lagi" to now.plusHours(1))
                        val tonight = now.withHour(20).withMinute(0).withSecond(0).withNano(0)
                        if (tonight.isAfter(now.plusMinutes(5))) add("Nanti malam 20.00" to tonight)
                        add("Besok pagi 08.00" to now.plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0))
                    }
                    options.forEach { (label, at) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CV.surfaceHigh)
                                .clickable(enabled = !busy) { schedule(at) }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = CV.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(at.format(scheduleFormat), color = CV.muted, fontSize = 12.sp)
                        }
                    }
                    Text(
                        "Pilih tanggal dan jam sendiri", color = Mint, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        modifier = Modifier.clickable(enabled = !busy) { pickCustom() }.padding(vertical = 4.dp)
                    )
                }
                if (status.isNotBlank()) Text(status, color = if (status.startsWith("Dijadwalkan")) Mint else Color(0xFFFF8FA3), fontSize = 12.sp)
                if (pending.isNotEmpty()) {
                    Text("TERJADWAL DI CHAT INI", color = CV.muted, fontSize = 11.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 1.sp)
                    pending.forEach { p ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CV.surfaceHigh).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.text, color = CV.text, fontSize = 13.sp, maxLines = 2)
                                Text(p.at.format(scheduleFormat), color = CV.muted, fontSize = 11.sp)
                            }
                            Text(
                                "Batalkan", color = Color(0xFFFF8FA3), fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        runCatching { supabaseCall("/rest/v1/scheduled_messages?id=eq.${p.id}", accessToken, "DELETE") }
                                        reload()
                                    }
                                }.padding(start = 10.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup", color = CV.muted) } }
    )
}
