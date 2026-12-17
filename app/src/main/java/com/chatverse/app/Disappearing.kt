package com.chatverse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Current disappearing-message timer of a chat in seconds, 0 when off or unknown. */
internal suspend fun loadDisappearSeconds(accessToken: String, conversationId: String): Int {
    val r = runCatching {
        supabaseCall("/rest/v1/conversations?id=eq.$conversationId&select=disappear_seconds", accessToken)
    }.getOrNull() ?: return 0
    if (r.first !in 200..299) return 0
    return runCatching { JSONArray(r.second).getJSONObject(0).optInt("disappear_seconds", 0) }.getOrDefault(0)
}

private val disappearOptions = listOf(
    0 to "Mati",
    86_400 to "24 jam",
    604_800 to "7 hari",
    7_776_000 to "90 hari"
)

/** Lets either person in a private chat turn disappearing messages on or off. */
@Composable
internal fun DisappearingDialog(
    accessToken: String,
    conversationId: String,
    current: Int,
    onChanged: (Int) -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CV.surface,
        titleContentColor = CV.text,
        textContentColor = CV.text,
        title = { Text("Pesan hilang sendiri", fontFamily = DisplayFont) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Pesan yang lebih lama dari waktu ini dihapus permanen dari chat ini, untuk kedua pihak, termasuk pesan yang sudah ada. Foto dan file ikut hilang dari chat tapi bisa tertinggal di penyimpanan server.",
                    color = CV.muted, fontSize = 12.sp
                )
                disappearOptions.forEach { (seconds, label) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (current == seconds) Mint.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable(enabled = !busy) {
                                busy = true; error = ""
                                scope.launch {
                                    val r = runCatching {
                                        supabaseCall(
                                            "/rest/v1/rpc/set_disappearing_messages", accessToken, "POST",
                                            JSONObject().put("p_conversation_id", conversationId).put("p_seconds", seconds)
                                        )
                                    }.getOrNull()
                                    busy = false
                                    if (r != null && r.first in 200..299) { onChanged(seconds); onClose() }
                                    else error = "Gagal mengubah (${r?.first ?: "koneksi"})."
                                }
                            }.padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == seconds, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = Mint), modifier = Modifier.padding(8.dp))
                        Text(label, color = CV.text, fontSize = 15.sp, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF8FA3), fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup", color = CV.muted) } }
    )
}
