package com.chatverse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Pesan jajak adalah pesan teks yang baris terakhirnya penanda [[poll:id]]. */
internal object PollMarker {
    private val regex = Regex("""\[\[poll:([0-9a-fA-F-]{36})]]""")

    fun idOf(content: String): String? = regex.find(content)?.groupValues?.get(1)

    /** Teks pesan tanpa penanda, untuk ditampilkan sebagai judul jajak. */
    fun title(content: String): String = content.replace(regex, "").trim().removePrefix("📊").trim()
}

@Composable
internal fun PollCreateDialog(accessToken: String, conversationId: String, onCreated: (messageId: String) -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var multi by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val filled = options.map { it.trim() }.filter { it.isNotEmpty() }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text("Buat jajak pendapat") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(question, { question = it.take(200) }, label = { Text("Pertanyaan") }, modifier = Modifier.fillMaxWidth())
                options.forEachIndexed { i, text ->
                    OutlinedTextField(text, { options[i] = it.take(100) }, label = { Text("Pilihan ${i + 1}") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (options.size < 6) TextButton(onClick = { options.add("") }) { Text("Tambah pilihan") }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Boleh pilih lebih dari satu", Modifier.weight(1f), fontSize = 14.sp)
                    Switch(multi, { multi = it })
                }
                if (error.isNotBlank()) Text(error, color = Color(0xFFE0594F), fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && question.isNotBlank() && filled.size >= 2, onClick = {
                busy = true
                scope.launch {
                    val body = JSONObject().put("p_conversation", conversationId).put("p_question", question.trim())
                        .put("p_options", JSONArray(filled)).put("p_multi", multi)
                    val (code, text) = supabaseCall("/rest/v1/rpc/create_poll", accessToken, "POST", body)
                    busy = false
                    if (code in 200..299) {
                        onCreated(runCatching { JSONObject(text).optString("message_id") }.getOrDefault(""))
                        onClose()
                    } else error = "Jajak gagal dibuat."
                }
            }) { Text(if (busy) "Membuat…" else "Kirim") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Batal") } }
    )
}

private class PollOption(val id: String, val label: String, val position: Int)

private class PollData(
    val multi: Boolean,
    val closed: Boolean,
    val creator: String,
    val options: List<PollOption>,
    val counts: Map<String, Int>,
    val mine: Set<String>
)

private suspend fun loadPoll(accessToken: String, pollId: String, myUserId: String): PollData? {
    val (c1, t1) = supabaseCall("/rest/v1/polls?id=eq.$pollId&select=multi,closed_at,created_by,poll_options(id,position,label)", accessToken)
    if (c1 !in 200..299) return null
    val poll = runCatching { JSONArray(t1).getJSONObject(0) }.getOrNull() ?: return null
    val (c2, t2) = supabaseCall("/rest/v1/poll_votes?poll_id=eq.$pollId&select=option_id,user_id", accessToken)
    if (c2 !in 200..299) return null
    val optionsJson = poll.optJSONArray("poll_options") ?: JSONArray()
    val options = (0 until optionsJson.length()).map {
        val o = optionsJson.getJSONObject(it)
        PollOption(o.optString("id"), o.optString("label"), o.optInt("position"))
    }.sortedBy { it.position }
    val votes = runCatching { JSONArray(t2) }.getOrDefault(JSONArray())
    val counts = HashMap<String, Int>()
    val mine = HashSet<String>()
    for (i in 0 until votes.length()) {
        val v = votes.getJSONObject(i)
        val option = v.optString("option_id")
        counts[option] = (counts[option] ?: 0) + 1
        if (v.optString("user_id") == myUserId) mine.add(option)
    }
    return PollData(poll.optBoolean("multi"), !poll.isNull("closed_at"), poll.optString("created_by"), options, counts, mine)
}

/** Kartu jajak di dalam gelembung pesan. Hasil diperbarui tiap beberapa detik selama kartu terlihat. */
@Composable
internal fun PollCard(accessToken: String, pollId: String, myUserId: String, title: String, textColor: Color) {
    val scope = rememberCoroutineScope()
    var data by remember(pollId) { mutableStateOf<PollData?>(null) }
    var note by remember(pollId) { mutableStateOf("") }
    var tick by remember(pollId) { mutableStateOf(0) }
    LaunchedEffect(pollId, tick) { loadPoll(accessToken, pollId, myUserId)?.let { data = it } }
    LaunchedEffect(pollId) {
        while (true) {
            delay(5000)
            loadPoll(accessToken, pollId, myUserId)?.let { data = it }
        }
    }
    Column(Modifier.widthIn(min = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = textColor, fontSize = 15.sp)
        val d = data
        if (d == null) {
            Text("Memuat jajak…", color = textColor.copy(alpha = 0.6f), fontSize = 12.sp)
        } else {
            val total = d.counts.values.sum()
            d.options.forEach { o ->
                val n = d.counts[o.id] ?: 0
                val chosen = o.id in d.mine
                val share = if (total > 0) n.toFloat() / total else 0f
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(textColor.copy(alpha = 0.10f))
                        .clickable(enabled = !d.closed) {
                            scope.launch {
                                val body = JSONObject().put("p_poll", pollId).put("p_option", o.id).put("p_on", !chosen)
                                val (code, text) = supabaseCall("/rest/v1/rpc/vote_poll", accessToken, "POST", body)
                                note = if (code !in 200..299) "Suara gagal dikirim." else if (text.contains("closed")) "Jajak sudah ditutup." else ""
                                tick++
                            }
                        }
                ) {
                    Box(Modifier.fillMaxWidth(share.coerceIn(0f, 1f)).height(34.dp).background(textColor.copy(alpha = if (chosen) 0.30f else 0.16f)))
                    Row(Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text((if (chosen) "✓ " else "") + o.label, color = textColor, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("$n", color = textColor, fontSize = 13.sp)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (d.closed) "Ditutup · " else "") + "$total suara" + if (d.multi) " · boleh pilih banyak" else "",
                    color = textColor.copy(alpha = 0.65f), fontSize = 11.sp, modifier = Modifier.weight(1f)
                )
                if (!d.closed && d.creator == myUserId) {
                    Text(
                        "Tutup jajak", color = textColor, fontSize = 11.sp,
                        modifier = Modifier.clickable {
                            scope.launch {
                                supabaseCall("/rest/v1/rpc/close_poll", accessToken, "POST", JSONObject().put("p_poll", pollId))
                                tick++
                            }
                        }.padding(start = 8.dp)
                    )
                }
            }
            if (note.isNotBlank()) Text(note, color = Color(0xFFE0594F), fontSize = 11.sp)
        }
    }
}
