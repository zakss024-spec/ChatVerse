package com.chatverse.app

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** Music attached to a status. Either a bundled original loop or an audio file from the phone. */
data class StoryMusic(val title: String, val builtinRes: Int = 0, val uri: Uri? = null)

/** Original instrumental loops made for ChatVerse (royalty free). */
val builtinStoryMusic = listOf(
    StoryMusic("Senja", R.raw.sm_senja),
    StoryMusic("Hujan", R.raw.sm_hujan),
    StoryMusic("Pagi Cerah", R.raw.sm_pagi),
    StoryMusic("Malam", R.raw.sm_malam),
    StoryMusic("Pantai", R.raw.sm_pantai),
    StoryMusic("Semangat", R.raw.sm_semangat),
    StoryMusic("Santai", R.raw.sm_santai),
    StoryMusic("Nostalgia", R.raw.sm_nostalgia)
)

private val builtinNames = mapOf(
    "sm_senja" to R.raw.sm_senja, "sm_hujan" to R.raw.sm_hujan, "sm_pagi" to R.raw.sm_pagi,
    "sm_malam" to R.raw.sm_malam, "sm_pantai" to R.raw.sm_pantai, "sm_semangat" to R.raw.sm_semangat,
    "sm_santai" to R.raw.sm_santai, "sm_nostalgia" to R.raw.sm_nostalgia
)

/** Value stored in stories.music_path for a bundled loop. */
fun StoryMusic.builtinKey(): String? =
    builtinNames.entries.firstOrNull { it.value == builtinRes && builtinRes != 0 }?.key?.let { "builtin:$it" }

fun displayNameOf(context: Context, uri: Uri): String {
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull().orEmpty()
    return name.substringBeforeLast('.').ifBlank { "Musik" }.take(40)
}

@Composable
fun MusicPickerDialog(
    selected: StoryMusic?,
    onPick: (StoryMusic?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var previewing by remember { mutableStateOf<StoryMusic?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    fun stopPreview() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        previewing = null
    }
    fun preview(m: StoryMusic) {
        stopPreview()
        val p = runCatching {
            if (m.uri != null) MediaPlayer().apply {
                setDataSource(context, m.uri); prepare()
            } else MediaPlayer.create(context, m.builtinRes)
        }.getOrNull() ?: return
        runCatching { p.isLooping = true; p.start() }.onFailure { runCatching { p.release() }; return }
        player = p
        previewing = m
    }
    DisposableEffect(Unit) { onDispose { stopPreview() } }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            stopPreview()
            onPick(StoryMusic(displayNameOf(context, uri), uri = uri))
        }
    }
    Dialog(onDismissRequest = { stopPreview(); onDismiss() }) {
        Column(
            Modifier.clip(RoundedCornerShape(26.dp)).background(Color(0xFF121620)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Pilih musik status", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Dimainkan 15 detik pertama saat status dilihat. Ketuk lagu untuk mendengarkan.", color = Muted, fontSize = 12.sp)
            LazyColumn(Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(builtinStoryMusic) { m ->
                    val on = previewing == m
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (selected == m) Mint.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                            .clickable { if (on) stopPreview() else preview(m) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (on) "■" else "▶", color = Mint, fontSize = 14.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(m.title, color = Color.White, modifier = Modifier.weight(1f))
                        TextButton(onClick = { stopPreview(); onPick(m) }) { Text("Pakai") }
                    }
                }
            }
            Button(onClick = { filePicker.launch("audio/*") }, modifier = Modifier.fillMaxWidth()) { Text("Pilih dari file HP") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { stopPreview(); onPick(null) }) { Text("Tanpa musik", color = Muted) }
                TextButton(onClick = { stopPreview(); onDismiss() }) { Text("Tutup", color = Muted) }
            }
        }
    }
}

/**
 * Plays a status' music while it is visible. [path] is "builtin:<name>" or a story-media storage path.
 * Stops at 15 seconds of audio and follows [paused].
 */
@Composable
fun StoryMusicPlayer(path: String, accessToken: String, paused: Boolean, key: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var player by remember(key) { mutableStateOf<MediaPlayer?>(null) }
    LaunchedEffect(key, path) {
        if (path.isBlank()) return@LaunchedEffect
        val p: MediaPlayer? = if (path.startsWith("builtin:")) {
            builtinNames[path.removePrefix("builtin:")]?.let { runCatching { MediaPlayer.create(context, it) }.getOrNull() }
        } else {
            val url = signMediaUrl(accessToken, "story-media", path)
            if (url == null) null else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { MediaPlayer().apply { setDataSource(url); prepare() } }.getOrNull()
            }
        }
        if (p != null) runCatching { p.isLooping = true }
        player = p
    }
    LaunchedEffect(player, paused) {
        val p = player ?: return@LaunchedEffect
        runCatching { if (paused) p.pause() else p.start() }
        // Stop at 15 s of audio even if the file is longer.
        while (!paused) {
            kotlinx.coroutines.delay(250)
            if (runCatching { p.currentPosition }.getOrDefault(0) >= 15000) runCatching { p.seekTo(0) }
        }
    }
    DisposableEffect(key) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }
}
