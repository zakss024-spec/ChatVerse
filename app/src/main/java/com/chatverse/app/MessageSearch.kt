package com.chatverse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.net.URLEncoder

private data class MessageHit(val id: String, val conversationId: String, val text: String, val at: String)

/**
 * Search the text of messages across all private chats. The server only returns messages from
 * conversations the user belongs to, so no extra filtering is needed for privacy.
 * [labelFor] returns the chat name, or null for chats that cannot be opened from here (those are skipped).
 */
@Composable
internal fun MessageSearchDialog(
    accessToken: String,
    labelFor: (String) -> String?,
    onOpen: (conversationId: String, title: String) -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf(listOf<MessageHit>()) }
    var state by remember { mutableStateOf("") }

    LaunchedEffect(query) {
        val q = query.trim().replace("*", "").replace("%", "")
        if (q.length < 2) { hits = emptyList(); state = ""; return@LaunchedEffect }
        delay(350)
        state = "Mencari..."
        val enc = URLEncoder.encode("*$q*", "UTF-8")
        val r = runCatching {
            supabaseCall(
                "/rest/v1/messages?content=ilike.$enc&deleted_at=is.null&select=id,conversation_id,content,created_at&order=created_at.desc&limit=60",
                accessToken
            )
        }.getOrNull()
        if (r == null || r.first !in 200..299) { state = "Pencarian gagal. Coba lagi."; return@LaunchedEffect }
        val arr = JSONArray(r.second)
        val found = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            MessageHit(o.optString("id"), o.optString("conversation_id"), o.optString("content"), o.optString("created_at"))
        }.filter { labelFor(it.conversationId) != null }
        hits = found
        state = if (found.isEmpty()) "Tidak ada pesan yang cocok." else "${found.size} pesan ditemukan"
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CV.surface,
        titleContentColor = CV.text,
        textContentColor = CV.text,
        title = { Text("Cari pesan", fontFamily = DisplayFont) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(60) },
                    label = { Text("Kata yang dicari") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                if (state.isNotBlank()) Text(state, color = CV.muted, fontSize = 12.sp)
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    hits.forEach { h ->
                        val title = labelFor(h.conversationId).orEmpty()
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CV.surfaceHigh)
                                .clickable { onOpen(h.conversationId, title); onClose() }.padding(12.dp)
                        ) {
                            Text(title, color = Mint, fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                            Text(h.text.ifBlank { "Lampiran" }, color = CV.text, fontSize = 14.sp, maxLines = 3)
                            val clock = formatClock(h.at)
                            if (clock.isNotEmpty()) Text(clock, color = CV.muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup", color = CV.muted) } }
    )
}
