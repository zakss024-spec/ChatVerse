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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.animation.core.animateFloat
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
data class StoryMusic(val title: String, val builtinRes: Int = 0, val uri: Uri? = null, val startMs: Int = 0)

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

private fun formatSeconds(ms: Int): String { val t = ms / 1000; return "%d:%02d".format(t / 60, t % 60) }

private fun artworkColor(index: Int): Color = Color.hsv(((index * 47) % 360).toFloat(), 0.55f, 0.78f)

/**
 * Music picker modelled on WhatsApp's status music: a searchable list with artwork tiles, tap to
 * preview, then pick which 15 seconds of the song play with the status.
 * There is no licensed song catalogue: the list is ChatVerse's own loops plus audio files from the phone.
 */
@Composable
fun MusicPickerDialog(
    selected: StoryMusic?,
    onPick: (StoryMusic?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var previewing by remember { mutableStateOf<StoryMusic?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var query by remember { mutableStateOf("") }
    // Second step: choose the 15 s window of [trimming].
    var trimming by remember { mutableStateOf<StoryMusic?>(null) }
    var durationMs by remember { mutableStateOf(0) }
    var startMs by remember { mutableStateOf(0) }

    fun stopPreview() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        previewing = null
    }
    fun open(m: StoryMusic, from: Int = 0): MediaPlayer? {
        stopPreview()
        val p = runCatching {
            if (m.uri != null) MediaPlayer().apply { setDataSource(context, m.uri); prepare() } else MediaPlayer.create(context, m.builtinRes)
        }.getOrNull() ?: return null
        runCatching { p.isLooping = true; if (from > 0) p.seekTo(from); p.start() }.onFailure { runCatching { p.release() }; return null }
        player = p
        previewing = m
        return p
    }
    DisposableEffect(Unit) { onDispose { stopPreview() } }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val m = StoryMusic(displayNameOf(context, uri), uri = uri)
            val p = open(m)
            durationMs = runCatching { p?.duration ?: 0 }.getOrDefault(0)
            startMs = 0
            trimming = m
        }
    }
    // While trimming, keep the preview inside the chosen 15 s window.
    LaunchedEffect(trimming, startMs, player) {
        val p = player ?: return@LaunchedEffect
        if (trimming == null) return@LaunchedEffect
        runCatching { p.seekTo(startMs) }
        while (true) {
            kotlinx.coroutines.delay(250)
            val pos = runCatching { p.currentPosition }.getOrDefault(0)
            if (pos >= startMs + 15000 || pos < startMs) runCatching { p.seekTo(startMs) }
        }
    }

    Dialog(
        onDismissRequest = { stopPreview(); onDismiss() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(28.dp)).background(CV.surface).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val t = trimming
            if (t == null) {
                Text("Musik", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFont)
                androidx.compose.material3.OutlinedTextField(
                    value = query, onValueChange = { query = it.take(40) }, singleLine = true,
                    placeholder = { Text("Cari musik", color = Muted) },
                    leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Search, contentDescription = null, tint = Muted) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)
                )
                val shown = builtinStoryMusic.filter { query.isBlank() || it.title.contains(query.trim(), ignoreCase = true) }
                LazyColumn(Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(shown) { m ->
                        val index = builtinStoryMusic.indexOf(m)
                        val on = previewing == m
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (selected?.title == m.title) Mint.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { if (on) stopPreview() else open(m) }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(50.dp).clip(RoundedCornerShape(10.dp)).background(artworkColor(index)),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Icon(
                                    if (on) androidx.compose.material.icons.Icons.Rounded.Pause else androidx.compose.material.icons.Icons.Rounded.PlayArrow,
                                    contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                                Text("ChatVerse Studio", color = Muted, fontSize = 12.sp, maxLines = 1)
                            }
                            androidx.compose.material3.TextButton(onClick = {
                                val p = open(m)
                                durationMs = runCatching { p?.duration ?: 0 }.getOrDefault(0)
                                startMs = 0
                                trimming = m
                            }) { Text("Pilih", color = Mint, fontWeight = FontWeight.Bold) }
                        }
                    }
                    if (shown.isEmpty()) item { Text("Tidak ada musik yang cocok.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(8.dp)) }
                }
                androidx.compose.material3.Button(
                    onClick = { filePicker.launch("audio/*") }, modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Mint, contentColor = CV.onPrimary)
                ) { Text("Pilih dari file HP", fontWeight = FontWeight.Bold) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.TextButton(onClick = { stopPreview(); onPick(null) }) { Text("Tanpa musik", color = Muted) }
                    androidx.compose.material3.TextButton(onClick = { stopPreview(); onDismiss() }) { Text("Tutup", color = Muted) }
                }
            } else {
                Text("Pilih 15 detik", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFont)
                Text(t.title, color = Mint, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                val maxStart = (durationMs - 15000).coerceAtLeast(0)
                if (maxStart > 0) {
                    androidx.compose.material3.Slider(
                        value = startMs.toFloat().coerceIn(0f, maxStart.toFloat()),
                        onValueChange = { startMs = it.toInt() },
                        valueRange = 0f..maxStart.toFloat()
                    )
                }
                Text(
                    "Mulai ${formatSeconds(startMs)} \u2022 sampai ${formatSeconds(startMs + 15000)}",
                    color = Muted, fontSize = 13.sp
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    androidx.compose.material3.TextButton(onClick = { stopPreview(); trimming = null }) { Text("Kembali", color = Muted) }
                    androidx.compose.material3.Button(
                        onClick = { stopPreview(); onPick(t.copy(startMs = startMs)) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Mint, contentColor = CV.onPrimary)
                    ) { Text("Selesai", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** Small "now playing" pill: three bouncing bars and the song name, like WhatsApp's status music tag. */
@Composable
fun MusicPill(title: String, modifier: Modifier = Modifier) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "musicPill")
    val bars = listOf(380, 520, 440).mapIndexed { i, ms ->
        transition.animateFloat(
            0.25f, 1f,
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(ms, easing = androidx.compose.animation.core.LinearEasing),
                androidx.compose.animation.core.RepeatMode.Reverse,
                androidx.compose.animation.core.StartOffset(i * 120)
            ),
            label = "bar$i"
        )
    }
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            bars.forEach { h ->
                androidx.compose.foundation.layout.Box(
                    Modifier.width(3.dp).height((14 * h.value).dp).clip(RoundedCornerShape(2.dp)).background(Color.White)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(title.ifBlank { "Musik" }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/**
 * Plays a status' music while it is visible. [path] is "builtin:<name>" or a story-media storage path.
 * Stops at 15 seconds of audio and follows [paused].
 */
@Composable
fun StoryMusicPlayer(path: String, accessToken: String, paused: Boolean, key: String, startMs: Int = 0) {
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
        if (p != null) runCatching { p.isLooping = true; if (startMs > 0) p.seekTo(startMs) }
        player = p
    }
    LaunchedEffect(player, paused) {
        val p = player ?: return@LaunchedEffect
        runCatching { if (paused) p.pause() else p.start() }
        // Stop at 15 s of audio even if the file is longer.
        while (!paused) {
            kotlinx.coroutines.delay(250)
            val pos = runCatching { p.currentPosition }.getOrDefault(0)
            if (pos >= startMs + 15000 || pos < startMs) runCatching { p.seekTo(startMs) }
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
