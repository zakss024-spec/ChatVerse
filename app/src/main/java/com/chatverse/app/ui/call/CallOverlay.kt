package com.chatverse.app.ui.call

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.RoomOptions
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.VideoPreset169
import livekit.org.webrtc.VideoFrame
import livekit.org.webrtc.VideoSink
import io.livekit.android.room.Room
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CallMint = Color(0xFF22E5F0)
private val CallRed = Color(0xFFE5484D)
private val CallMuted = Color(0xFF8696A0)

/**
 * Hosts the incoming-call prompt and the in-call screen above the rest of the app.
 * Incoming calls are discovered by short polling of call_sessions (RLS limits rows to participants).
 */
@Composable
fun CallOverlay(accessToken: String) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(accessToken) {
        val me = CallApi.myId(accessToken) ?: return@LaunchedEffect
        while (true) {
            val incoming = CallCenter.incoming
            if (CallCenter.active == null) {
                if (incoming == null) {
                    val ringing = CallApi.findRinging(accessToken, me)
                    if (ringing != null) {
                        val name = CallApi.displayName(accessToken, ringing.callerId)
                        if (CallCenter.active == null && CallCenter.incoming == null) {
                            CallCenter.incoming = ActiveCall(ringing.id, name, ringing.video, outgoing = false)
                        }
                    }
                } else if (CallApi.status(accessToken, incoming.callId) != "ringing") {
                    // The caller hung up (or it timed out) before we answered.
                    CallCenter.incoming = null
                }
            }
            delay(2500)
        }
    }

    val incoming = CallCenter.incoming
    val active = CallCenter.active
    if (active != null) {
        InCallScreen(accessToken, active) { CallCenter.active = null }
    } else if (incoming != null) {
        IncomingCallScreen(
            call = incoming,
            onAccept = {
                scope.launch {
                    if (CallApi.setStatus(accessToken, incoming.callId, "accepted")) {
                        CallCenter.incoming = null
                        CallCenter.active = incoming
                    } else {
                        CallCenter.incoming = null
                    }
                }
            },
            onDecline = {
                scope.launch {
                    CallApi.setStatus(accessToken, incoming.callId, "rejected")
                    CallCenter.incoming = null
                }
            }
        )
    }
}

@Composable
private fun CallBackdrop(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .background(SolidColor(Color(0xFF0A0C12)))
            .clickable(enabled = true, onClick = {}),
        content = { content() }
    )
}

@Composable
private fun PulsingAvatar(name: String, pulsing: Boolean) {
    val transition = rememberInfiniteTransition(label = "callPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (pulsing) 1.18f else 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "callPulseScale"
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(150.dp).scale(pulse).alpha(0.18f)
                .clip(CircleShape).background(CallMint)
        )
        Box(
            Modifier.size(112.dp).clip(CircleShape)
                .background(SolidColor(Color(0xFF0E7C8A)))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(name.firstOrNull()?.uppercase() ?: "?", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    background: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(background).clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(28.dp)) }
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}

@Composable
private fun IncomingCallScreen(call: ActiveCall, onAccept: () -> Unit, onDecline: () -> Unit) {
    val ringContext = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.DisposableEffect(call.callId) {
        val ring = com.chatverse.app.TonePlayer(ringContext)
        ring.playChosen(com.chatverse.app.ToneKind.CALL, true)
        onDispose { ring.stop() }
    }
    CallBackdrop {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (call.video) "Panggilan video masuk" else "Panggilan suara masuk",
                    color = CallMuted, fontSize = 14.sp
                )
                Text(call.peerName, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            PulsingAvatar(call.peerName, pulsing = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RoundAction(Icons.Rounded.CallEnd, "Tolak", CallRed, onDecline)
                RoundAction(if (call.video) Icons.Rounded.Videocam else Icons.Rounded.Call, "Terima", CallMint, onAccept)
            }
        }
    }
}

/**
 * Phones in the budget range (MediaTek) cannot software-encode 720p with three simulcast layers: the encoder
 * stalls and the other side only ever gets a black picture while audio keeps working. One 360p layer is enough
 * for a call or a phone-sized live stream.
 */
internal fun callRoomOptions(): RoomOptions = RoomOptions(
    videoTrackCaptureDefaults = LocalVideoTrackOptions(captureParams = VideoPreset169.H360.capture),
    videoTrackPublishDefaults = VideoTrackPublishDefaults(videoEncoding = VideoPreset169.H360.encoding, simulcast = false)
)

/** Counts the frames a track delivers, so a black picture can be told apart from "no frames arrive". */
internal class FrameProbe : VideoSink {
    @Volatile var frames = 0
    @Volatile var width = 0
    @Volatile var height = 0
    override fun onFrame(frame: VideoFrame) {
        frames += 1
        width = frame.rotatedWidth
        height = frame.rotatedHeight
    }
    fun summary(): String = if (frames == 0) "belum ada frame" else "${width}x$height · $frames frame"
}

/**
 * Draws a video track by converting its frames to bitmaps (about 12 per second) and showing them as a normal
 * Compose image. The GPU renderers (TextureView/SurfaceView) stayed black on some phones and on mirrored
 * displays even though frames were arriving, so this path uses no EGL, Surface or TextureView at all.
 */
private class BitmapSink(private val mirror: Boolean, private val onBitmap: (ImageBitmap) -> Unit) : VideoSink {
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private var lastMs = 0L
    @Volatile private var closed = false

    fun close() { closed = true }

    override fun onFrame(frame: VideoFrame) {
        val now = android.os.SystemClock.uptimeMillis()
        if (closed || now - lastMs < 80) return
        lastMs = now
        val i420 = runCatching { frame.buffer.toI420() }.getOrNull() ?: return
        try {
            val w = i420.width
            val h = i420.height
            val cw = (w + 1) / 2
            val ch = (h + 1) / 2
            val nv21 = ByteArray(w * h + cw * ch * 2)
            var p = 0
            val y = i420.dataY
            for (r in 0 until h) { y.position(r * i420.strideY); y.get(nv21, p, w); p += w }
            val u = i420.dataU
            val v = i420.dataV
            for (r in 0 until ch) for (c in 0 until cw) {
                nv21[p++] = v.get(r * i420.strideV + c)
                nv21[p++] = u.get(r * i420.strideU + c)
            }
            val jpeg = java.io.ByteArrayOutputStream()
            android.graphics.YuvImage(nv21, android.graphics.ImageFormat.NV21, w, h, null)
                .compressToJpeg(android.graphics.Rect(0, 0, w, h), 72, jpeg)
            val raw = android.graphics.BitmapFactory.decodeByteArray(jpeg.toByteArray(), 0, jpeg.size()) ?: return
            val m = android.graphics.Matrix()
            if (frame.rotation != 0) m.postRotate(frame.rotation.toFloat())
            if (mirror) m.postScale(-1f, 1f)
            val bmp = if (frame.rotation != 0 || mirror) android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true) else raw
            main.post { if (!closed) onBitmap(bmp.asImageBitmap()) }
        } finally {
            i420.release()
        }
    }
}

@Composable
internal fun LiveVideo(
    room: Room,
    track: VideoTrack?,
    modifier: Modifier,
    mirror: Boolean = false,
    probe: FrameProbe? = null,
    crop: Boolean = false
) {
    var picture by remember { mutableStateOf<ImageBitmap?>(null) }
    DisposableEffect(track, mirror) {
        if (track == null) {
            picture = null
            onDispose { }
        } else {
            val sink = BitmapSink(mirror) { picture = it }
            runCatching { track.addRenderer(sink) }
            if (probe != null) runCatching { track.addRenderer(probe) }
            onDispose {
                sink.close()
                runCatching { track.removeRenderer(sink) }
                if (probe != null) runCatching { track.removeRenderer(probe) }
            }
        }
    }
    Box(modifier.background(Color.Black)) {
        picture?.let {
            androidx.compose.foundation.Image(
                bitmap = it, contentDescription = null,
                contentScale = if (crop) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** One line under the title: how many frames each side delivers. Shown for video calls and live streams. */
@Composable
internal fun VideoStatusLine(local: FrameProbe, remote: FrameProbe?, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            text = "Kamera: ${local.summary()}" + (if (remote != null) " · Lawan: ${remote.summary()}" else "")
            delay(1000)
        }
    }
    Text(text, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, modifier = modifier)
}

@Composable
private fun InCallScreen(accessToken: String, call: ActiveCall, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val room = remember { LiveKit.create(context.applicationContext, callRoomOptions()) }
    val localProbe = remember { FrameProbe() }
    val remoteProbe = remember { FrameProbe() }
    var phase by remember { mutableStateOf(if (call.outgoing) "Memanggil..." else "Menghubungkan...") }
    var connected by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var micOn by remember { mutableStateOf(true) }
    var camOn by remember { mutableStateOf(call.video) }
    var remoteVideo by remember { mutableStateOf<VideoTrack?>(null) }
    var localVideo by remember { mutableStateOf<VideoTrack?>(null) }
    var seconds by remember { mutableStateOf(0) }
    val effects = remember { CallEffects(context, context as? androidx.lifecycle.LifecycleOwner) }
    val backdrops = remember { builtinBackdrops() }
    var customBackdrop by remember { mutableStateOf<CallEffect.Backdrop?>(null) }
    var effectTrayOpen by remember { mutableStateOf(false) }
    var activeEffect by remember { mutableStateOf<CallEffect>(CallEffect.None) }
    var effectNotice by remember { mutableStateOf("") }
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val bmp = runCatching {
                context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bmp != null) customBackdrop = CallEffect.Backdrop("Foto saya", bmp)
        }
    }
    fun chooseEffect(effect: CallEffect) {
        scope.launch {
            val t = effects.apply(room, effect)
            if (t == null && effect !is CallEffect.None) {
                effectNotice = "Efek tidak tersedia di perangkat ini."
            } else {
                activeEffect = effect
                if (t != null) { localVideo = t; camOn = true }
            }
        }
    }

    val needed = remember(call.video) {
        if (call.video) arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        else arrayOf(Manifest.permission.RECORD_AUDIO)
    }
    var permissionsGranted by remember {
        mutableStateOf(needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
    }
    var permissionAsked by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionsGranted = needed.all { result[it] == true }
        permissionAsked = true
    }

    val tornDown = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    fun tearDown() {
        if (tornDown.compareAndSet(false, true)) teardownRoom(room, effects)
    }

    fun hangUp(label: String) {
        if (finished) return
        finished = true
        phase = label
        scope.launch {
            CallApi.setStatus(accessToken, call.callId, "ended")
            tearDown()
            delay(700)
            onClose()
        }
    }

    DisposableEffect(Unit) {
        onDispose { tearDown() }
    }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) permissionLauncher.launch(needed)
    }

    LaunchedEffect(permissionAsked, permissionsGranted) {
        if (permissionAsked && !permissionsGranted && !finished) {
            hangUp("Izin mikrofon/kamera diperlukan.")
        }
    }

    LaunchedEffect(room) {
        room.events.events.collect { event ->
            when (event) {
                is RoomEvent.TrackSubscribed -> {
                    val track = event.track
                    if (track is VideoTrack) remoteVideo = track
                }
                is RoomEvent.TrackUnsubscribed -> if (event.track == remoteVideo) remoteVideo = null
                is RoomEvent.Disconnected -> if (connected && !finished) {
                    finished = true
                    phase = "Panggilan berakhir"
                    delay(700)
                    onClose()
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(permissionsGranted) {
        if (!permissionsGranted) return@LaunchedEffect
        var waited = 0
        var joining = false
        while (!finished) {
            val status = CallApi.status(accessToken, call.callId)
            when (status) {
                "accepted" -> if (!joining && !connected) {
                    joining = true
                    phase = "Menghubungkan..."
                    val creds = CallApi.livekitCredentials(accessToken, call.callId)
                    if (creds == null) {
                        hangUp("Layanan panggilan belum siap.")
                        return@LaunchedEffect
                    }
                    try {
                        room.connect(creds.serverUrl, creds.participantToken)
                        room.localParticipant.setMicrophoneEnabled(true)
                        if (call.video) room.localParticipant.setCameraEnabled(true)
                        localVideo = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
                        connected = true
                        phase = "Terhubung"
                    } catch (_: Exception) {
                        hangUp("Gagal terhubung ke panggilan.")
                        return@LaunchedEffect
                    }
                }
                "rejected" -> { finished = true; phase = "Panggilan ditolak"; delay(900); onClose(); return@LaunchedEffect }
                "missed", "ended" -> { finished = true; phase = "Panggilan berakhir"; delay(700); onClose(); return@LaunchedEffect }
                else -> Unit
            }
            if (call.outgoing && status == "ringing") {
                waited += 1
                if (waited > 40) { hangUp("Tidak dijawab"); return@LaunchedEffect }
            }
            delay(1000)
        }
    }

    LaunchedEffect(connected) {
        while (connected && !finished) {
            delay(1000)
            seconds += 1
        }
    }

    CallBackdrop {
        if (call.video && remoteVideo != null) {
            LiveVideo(room, remoteVideo, Modifier.fillMaxSize(), probe = remoteProbe)
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(call.peerName, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (connected) "%02d:%02d".format(seconds / 60, seconds % 60) else phase,
                    color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp
                )
            }
            if (!(call.video && remoteVideo != null)) {
                PulsingAvatar(call.peerName, pulsing = !connected)
            } else {
                Spacer(Modifier.height(1.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (call.video && localVideo != null && camOn) {
                    Box(
                        Modifier.align(Alignment.End).width(96.dp).height(136.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    ) { LiveVideo(room, localVideo, Modifier.fillMaxSize(), mirror = true, probe = localProbe, crop = true) }
                }
                if (effectTrayOpen && call.video) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (effectNotice.isNotBlank()) Text(effectNotice, color = Color.White, fontSize = 12.sp)
                        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val all = listOf<CallEffect>(CallEffect.None, CallEffect.Blur) + backdrops + listOfNotNull(customBackdrop)
                            items(all.size) { i ->
                                val e = all[i]
                                val on = activeEffect === e
                                Box(
                                    Modifier.clip(RoundedCornerShape(50))
                                        .background(if (on) CallMint else Color.White.copy(alpha = 0.16f))
                                        .clickable { chooseEffect(e) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) { Text(e.label, color = if (on) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                            }
                            item {
                                Box(
                                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.16f))
                                        .clickable { galleryPicker.launch("image/*") }.padding(horizontal = 14.dp, vertical = 9.dp)
                                ) { Text("+ Foto", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    RoundAction(
                        if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        if (micOn) "Mikrofon" else "Bisu",
                        Color.White.copy(alpha = 0.18f)
                    ) {
                        if (connected) scope.launch {
                            micOn = !micOn
                            runCatching { room.localParticipant.setMicrophoneEnabled(micOn) }
                        }
                    }
                    if (call.video) {
                        RoundAction(
                            if (camOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            if (camOn) "Kamera" else "Mati",
                            Color.White.copy(alpha = 0.18f)
                        ) {
                            if (connected) scope.launch {
                                camOn = !camOn
                                if (activeEffect !is CallEffect.None) {
                                    if (camOn) localVideo = effects.apply(room, activeEffect) else { effects.stopTrack(room); localVideo = null }
                                } else {
                                    runCatching { room.localParticipant.setCameraEnabled(camOn) }
                                    localVideo = room.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack
                                }
                            }
                        }
                    }
                    if (call.video) {
                        RoundAction(
                            Icons.Rounded.AutoAwesome, "Efek",
                            if (effectTrayOpen || activeEffect !is CallEffect.None) CallMint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f)
                        ) { if (connected) effectTrayOpen = !effectTrayOpen }
                    }
                    RoundAction(Icons.Rounded.CallEnd, "Akhiri", CallRed) { hangUp("Panggilan berakhir") }
                }
            }
        }
    }
}

private val teardownScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)

/**
 * Menutup room di thread latar. Room.disconnect() memblokir sampai kamera berhenti; di thread utama itu
 * bisa membuat ANR. Urutannya penting: disconnect (menghentikan capturer) dulu, baru efek latar dilepas.
 */
internal fun teardownRoom(room: io.livekit.android.room.Room, effects: CallEffects? = null) {
    teardownScope.launch {
        runCatching { room.disconnect() }
        effects?.let { runCatching { it.release() } }
        runCatching { room.release() }
    }
}
