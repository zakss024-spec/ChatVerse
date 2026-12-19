package com.chatverse.app.ui.live

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.chatverse.app.Button
import com.chatverse.app.IconButton
import com.chatverse.app.Mint
import com.chatverse.app.TextButton
import com.chatverse.app.ui.call.LiveVideo
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class LiveChatLine(val id: Long, val name: String, val text: String)

private class Heart(val id: Long, val dx: Float)

/** Full-screen live room. The host publishes camera + mic; viewers only watch, chat and send hearts. */
@Composable
fun LiveRoomDialog(accessToken: String, streamId: String, hostName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val room = remember { LiveKit.create(context.applicationContext, com.chatverse.app.ui.call.callRoomOptions()) }
    val probe = remember { com.chatverse.app.ui.call.FrameProbe() }
    var creds by remember { mutableStateOf<LiveCredentials?>(null) }
    var phase by remember { mutableStateOf("Menghubungkan...") }
    var connected by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var remoteVideo by remember { mutableStateOf<VideoTrack?>(null) }
    var localVideo by remember { mutableStateOf<VideoTrack?>(null) }
    var viewers by remember { mutableStateOf(0) }
    var likes by remember { mutableStateOf(0) }
    var draft by remember { mutableStateOf("") }
    var nextId by remember { mutableStateOf(0L) }
    val chat = remember { mutableStateListOf<LiveChatLine>() }
    val nameCache = remember { mutableMapOf<String, String>() }
    val hearts = remember { mutableStateListOf<Heart>() }
    val listState = rememberLazyListState()

    // First, ask the server who we are (host or viewer).
    LaunchedEffect(streamId) {
        val c = LiveApi.credentials(accessToken, streamId)
        if (c == null) { phase = "Live tidak tersedia atau sudah berakhir."; ended = true } else creds = c
    }
    val isHost = creds?.isHost == true
    val needed = remember(isHost) {
        if (isHost) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA) else emptyArray()
    }
    var granted by remember(isHost) { mutableStateOf(needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        granted = needed.all { r[it] == true }
        if (!granted) { phase = "Izin kamera dan mikrofon diperlukan untuk live."; ended = true }
    }
    LaunchedEffect(creds) { if (creds != null && !granted) launcher.launch(needed) }

    fun addHeart() {
        val h = Heart(nextId++, (-50..50).random().toFloat())
        hearts.add(h)
        if (hearts.size > 24) hearts.removeAt(0)
    }

    LaunchedEffect(room) {
        room.events.events.collect { event ->
            when (event) {
                is RoomEvent.TrackSubscribed -> { val t = event.track; if (t is VideoTrack) remoteVideo = t }
                is RoomEvent.TrackUnsubscribed -> if (event.track == remoteVideo) remoteVideo = null
                is RoomEvent.ParticipantConnected, is RoomEvent.ParticipantDisconnected -> viewers = room.remoteParticipants.size
                is RoomEvent.DataReceived -> {
                    val text = String(event.data, Charsets.UTF_8)
                    when (event.topic) {
                        "chat" -> {
                            // Participants are identified by user id; show the name the viewer saved for them.
                            val who = event.participant
                            val ident = who?.identity?.value.orEmpty()
                            val shown = if (ident.isBlank()) who?.name.orEmpty().ifBlank { "Penonton" }
                            else nameCache.getOrPut(ident) {
                                com.chatverse.app.ContactApi.labels(accessToken, listOf(ident))[ident]?.title
                                    ?: who?.name.orEmpty().ifBlank { "Penonton" }
                            }
                            chat.add(LiveChatLine(nextId++, shown, text.take(300)))
                        }
                        "like" -> { likes += 1; addHeart() }
                    }
                }
                is RoomEvent.Disconnected -> if (connected && !ended) { ended = true; phase = "Live berakhir" }
                else -> Unit
            }
        }
    }
    LaunchedEffect(creds, granted) {
        val c = creds ?: return@LaunchedEffect
        if (!granted || connected || ended) return@LaunchedEffect
        try {
            room.connect(c.serverUrl, c.token)
            if (c.isHost) {
                room.localParticipant.setMicrophoneEnabled(true)
                room.localParticipant.setCameraEnabled(true)
                localVideo = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
            } else {
                // The host may already be publishing before we joined.
                remoteVideo = room.remoteParticipants.values.firstNotNullOfOrNull { p ->
                    p.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
                }
            }
            viewers = room.remoteParticipants.size
            connected = true
        } catch (_: Exception) {
            phase = "Gagal terhubung ke live."
            ended = true
        }
    }
    // Viewers: if the host leaves, the stream is over.
    LaunchedEffect(connected, viewers) {
        if (connected && !isHost && room.remoteParticipants.isEmpty()) {
            delay(4000)
            if (room.remoteParticipants.isEmpty()) { ended = true; phase = "Host telah mengakhiri live." }
        }
    }
    LaunchedEffect(chat.size) { if (chat.isNotEmpty()) listState.animateScrollToItem(chat.lastIndex) }
    val tornDown = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    fun tearDown() { if (tornDown.compareAndSet(false, true)) com.chatverse.app.ui.call.teardownRoom(room) }
    DisposableEffect(Unit) { onDispose { tearDown() } }

    fun leave() {
        scope.launch {
            if (isHost) LiveApi.end(accessToken, streamId)
            tearDown()
            onClose()
        }
    }

    Dialog(onDismissRequest = { leave() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0A0C12)).imePadding()) {
            val shown = if (isHost) localVideo else remoteVideo
            if (shown != null && !ended) LiveVideo(room, shown, Modifier.fillMaxSize(), mirror = isHost, probe = probe)
            else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (ended) phase else if (connected) "Menunggu host..." else phase, color = Color.White, fontSize = 15.sp)
            }

            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LIVE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFF5470)).padding(horizontal = 10.dp, vertical = 4.dp))
                Spacer(Modifier.width(8.dp))
                Text("👁 $viewers", color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 10.dp, vertical = 4.dp))
                Spacer(Modifier.width(8.dp))
                Text("♥ $likes", color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 10.dp, vertical = 4.dp))
                Spacer(Modifier.weight(1f))
                Text(if (isHost) "Kamu" else hostName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.width(8.dp))
                Button(onClick = { leave() }, shape = RoundedCornerShape(50)) { Text(if (isHost && !ended) "Akhiri" else "Tutup") }
            }

            if (connected) com.chatverse.app.ui.call.VideoStatusLine(
                probe, null, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 14.dp, top = 54.dp)
            )

            // Floating hearts
            hearts.forEach { h -> key(h.id) { FloatingHeart(h) { hearts.remove(h) } } }

            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyColumn(Modifier.height(170.dp).fillMaxWidth(0.78f), state = listState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(chat, key = { it.id }) { line ->
                        Text(
                            "${line.name}  ${line.text}", color = Color.White, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.40f)).padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                if (!ended) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it.take(200) },
                        placeholder = { Text("Tulis komentar...") }, singleLine = true,
                        shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val t = draft.trim()
                        if (t.isNotEmpty() && connected) {
                            draft = ""
                            chat.add(LiveChatLine(nextId++, "Kamu", t))
                            scope.launch { runCatching { room.localParticipant.publishData(t.toByteArray(Charsets.UTF_8), topic = "chat") } }
                        }
                    }) { Text("Kirim") }
                    if (isHost) {
                        IconButton(onClick = {
                            (localVideo as? LocalVideoTrack)?.switchCamera()
                        }) { Text("⟲", color = Color.White, fontSize = 20.sp) }
                    } else {
                        IconButton(onClick = {
                            if (connected) {
                                likes += 1; addHeart()
                                scope.launch { runCatching { room.localParticipant.publishData("1".toByteArray(), topic = "like") } }
                            }
                        }) { Text("♥", color = Mint, fontSize = 22.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingHeart(heart: Heart, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(2200))
        onDone()
    }
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 90.dp, end = 26.dp), contentAlignment = Alignment.BottomEnd) {
        Text(
            "♥", color = Mint, fontSize = 28.sp,
            modifier = Modifier
                .offset(x = heart.dx.dp)
                .graphicsLayer {
                    translationY = -progress.value * 420.dp.toPx()
                    alpha = 1f - progress.value
                    val s = 0.7f + 0.5f * progress.value
                    scaleX = s; scaleY = s
                }
        )
    }
}
