package com.chatverse.app

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

internal data class StarredMessage(val id: String, val text: String, val chat: String, val at: String)

/** Starred ("berbintang") messages, kept on this device only. */
internal object StarStore {
    private const val PREFS = "chatverse_starred"
    private const val MAX = 200
    val items = mutableStateListOf<StarredMessage>()

    fun load(context: Context) {
        items.clear()
        runCatching {
            val arr = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("items", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(StarredMessage(o.optString("id"), o.optString("text"), o.optString("chat"), o.optString("at")))
            }
        }
    }

    fun isStarred(id: String): Boolean = items.any { it.id == id }

    fun toggle(context: Context, message: StarredMessage) {
        val existing = items.indexOfFirst { it.id == message.id }
        if (existing >= 0) items.removeAt(existing)
        else { items.add(0, message); while (items.size > MAX) items.removeAt(items.size - 1) }
        save(context)
    }

    private fun save(context: Context) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("text", it.text).put("chat", it.chat).put("at", it.at)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("items", arr.toString()).apply()
    }
}

@Composable
internal fun StarredDialog(onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CV.surface,
        titleContentColor = CV.text,
        textContentColor = CV.text,
        title = { Text("Pesan berbintang", fontFamily = DisplayFont) },
        text = {
            if (StarStore.items.isEmpty()) {
                Text("Belum ada. Tekan lama pesan di chat, lalu pilih Bintangi.", color = CV.muted, fontSize = 14.sp)
            } else {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StarStore.items.toList().forEach { m ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CV.surfaceHigh).padding(12.dp)) {
                            Text(m.text, color = CV.text, fontSize = 14.sp, maxLines = 6)
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(m.chat, color = CV.muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                Text(
                                    "Hapus bintang", color = Color(0xFFFFC83D), fontSize = 11.sp,
                                    modifier = Modifier.clickable { StarStore.toggle(context, m) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup", color = Mint) } }
    )
}
