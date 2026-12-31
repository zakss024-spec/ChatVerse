package com.chatverse.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.foundation.Image
import com.chatverse.app.ui.call.CallApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

private val mediaHttp = OkHttpClient()

private fun encodeStoragePath(path: String): String =
    path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

/** Asks Supabase for a one-hour signed URL for a private chat-media object. */
suspend fun signChatMediaUrl(accessToken: String, path: String): String? =
    signMediaUrl(accessToken, "chat-media", path)

/** Signed one-hour URL for a private object in any storage bucket. */
suspend fun signMediaUrl(accessToken: String, bucket: String, path: String): String? = withContext(Dispatchers.IO) {
    runCatching {
        val body = JSONObject().put("expiresIn", 3600).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(BuildConfig.SUPABASE_URL + "/storage/v1/object/sign/" + bucket + "/" + encodeStoragePath(path))
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .post(body)
            .build()
        mediaHttp.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val json = JSONObject(response.body?.string().orEmpty())
            val value = json.optString("signedURL").ifBlank { json.optString("signedUrl") }
            when {
                value.isBlank() -> null
                value.startsWith("http") -> value
                value.startsWith("/storage/v1") -> BuildConfig.SUPABASE_URL + value
                else -> BuildConfig.SUPABASE_URL + "/storage/v1" + (if (value.startsWith("/")) value else "/$value")
            }
        }
    }.getOrNull()
}

private object ChatMediaCache {
    val bitmaps = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
}

private suspend fun loadChatBitmap(accessToken: String, path: String): Bitmap? {
    ChatMediaCache.bitmaps.get(path)?.let { return it }
    val url = signChatMediaUrl(accessToken, path) ?: return null
    val bitmap = loadBitmapFromUrl(url)
    if (bitmap != null) ChatMediaCache.bitmaps.put(path, bitmap)
    return bitmap
}

/** Downloads and decodes an image (sampled down to at most ~1400px per side). */
suspend fun loadBitmapFromUrl(url: String): Bitmap? {
    return withContext(Dispatchers.IO) {
        runCatching {
            val bytes = mediaHttp.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) null else response.body?.bytes()
            } ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1400 || bounds.outHeight / sample > 1400) sample *= 2
            val bitmap = BitmapFactory.decodeByteArray(
                bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }
            )
            bitmap
        }.getOrNull()
    }
}

/** Uploads raw bytes (used for voice notes) to chat-media and returns the object path. */
suspend fun uploadChatBytes(
    accessToken: String,
    conversationId: String,
    userId: String,
    bytes: ByteArray,
    mime: String,
    fileName: String
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val path = "$conversationId/$userId/${System.currentTimeMillis()}_$fileName"
        val request = Request.Builder()
            .url(BuildConfig.SUPABASE_URL + "/storage/v1/object/chat-media/" + encodeStoragePath(path))
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", mime)
            .addHeader("x-upsert", "false")
            .post(bytes.toRequestBody(mime.toMediaType()))
            .build()
        mediaHttp.newCall(request).execute().use { if (it.isSuccessful) path else null }
    }.getOrNull()
}

/** Shows an attachment inside the bubble: photos inline, voice notes with a player, others as a card. */
@Composable
fun ChatAttachment(
    accessToken: String,
    path: String,
    mime: String,
    name: String,
    onOpen: () -> Unit
) {
    when {
        mime.startsWith("image/") && isStickerPath(path) -> ChatSticker(accessToken, path)
        mime.startsWith("image/") && isOncePath(path) -> ChatOnceImage(accessToken, path)
        mime.startsWith("image/") -> ChatImage(accessToken, path)
        mime.startsWith("audio/") -> VoiceNotePlayer(accessToken, path, name)
        else -> {
            val isVideo = mime.startsWith("video/")
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.10f))
                    .clickable { onOpen() }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Description,
                    contentDescription = null,
                    tint = androidx.compose.material3.LocalContentColor.current,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(if (isVideo) "Video" else "Dokumen", color = androidx.compose.material3.LocalContentColor.current, fontSize = 13.sp)
                    Text(name, color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.6f), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

/** Foto sekali lihat diunggah dengan nama file yang memuat `_once_`. */
fun isOncePath(path: String): Boolean = path.substringAfterLast('/').contains("_once_")

/**
 * Foto sekali lihat. Penerima membuka sekali: foto diunduh dulu, lalu server mencatat "sudah dilihat" dan
 * storage menolak URL baru untuk akun itu. Layar dilindungi dari tangkapan layar selama foto terbuka.
 */
@Composable
private fun ChatOnceImage(accessToken: String, path: String) {
    val scope = rememberCoroutineScope()
    val owner = remember(path) { path.split('/').getOrNull(1).orEmpty() }
    var me by remember { mutableStateOf("") }
    var seen by remember(path) { mutableStateOf<Boolean?>(null) }
    var shown by remember(path) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var busy by remember(path) { mutableStateOf(false) }
    var error by remember(path) { mutableStateOf("") }
    LaunchedEffect(path) {
        me = CallApi.myId(accessToken).orEmpty()
        val (code, text) = supabaseCall("/rest/v1/view_once_seen?select=path&path=eq." + URLEncoder.encode(path, "UTF-8"), accessToken)
        seen = if (code in 200..299) text.trim() != "[]" else false
    }
    val mine = me.isNotBlank() && me == owner
    val label = when {
        mine -> "Foto sekali lihat terkirim"
        seen == true -> "Foto sekali lihat sudah dibuka"
        seen == null -> "Memuat…"
        busy -> "Membuka…"
        else -> "Foto sekali lihat · ketuk untuk buka"
    }
    Row(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.10f))
            .clickable(enabled = !mine && seen == false && !busy) {
                busy = true
                error = ""
                scope.launch {
                    val bitmap = withContext(Dispatchers.IO) {
                        val url = signChatMediaUrl(accessToken, path) ?: return@withContext null
                        loadBitmapFromUrl(url)
                    }
                    if (bitmap == null) {
                        error = "Foto belum bisa dibuka. Coba lagi."
                    } else {
                        val (code, _) = supabaseCall("/rest/v1/rpc/mark_once_seen", accessToken, "POST", JSONObject().put("p_path", path))
                        if (code in 200..299) { seen = true; shown = bitmap } else error = "Foto belum bisa dibuka. Coba lagi."
                    }
                    busy = false
                }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Rounded.Description, contentDescription = null, tint = androidx.compose.material3.LocalContentColor.current, modifier = Modifier.size(28.dp))
        Column {
            Text(label, color = androidx.compose.material3.LocalContentColor.current, fontSize = 13.sp)
            if (error.isNotBlank()) Text(error, color = Color(0xFFE0594F), fontSize = 11.sp)
        }
    }
    shown?.let { bmp ->
        Dialog(
            onDismissRequest = { shown = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn)
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black).clickable { shown = null }, contentAlignment = Alignment.Center) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "Foto sekali lihat", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Text("Ketuk untuk menutup. Foto ini tidak bisa dibuka lagi.", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp))
            }
        }
    }
}

/** Stickers are uploaded as images whose file name contains `_sticker_`. */
fun isStickerPath(path: String): Boolean = path.substringAfterLast('/').contains("_sticker_")

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ChatSticker(accessToken: String, path: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var bitmap by remember(path) { mutableStateOf(ChatMediaCache.bitmaps.get(path)) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(path) {
        if (bitmap == null) bitmap = loadChatBitmap(accessToken, path)
    }
    val current = bitmap
    Box(
        Modifier.size(150.dp).clip(RoundedCornerShape(12.dp)).combinedClickable(
            enabled = current != null,
            onClick = {},
            onLongClick = { menu = true }
        ),
        contentAlignment = Alignment.Center
    ) {
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = "Sticker",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = androidx.compose.material3.LocalContentColor.current)
        }
        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Simpan ke koleksi sticker") },
                onClick = {
                    menu = false
                    val saved = current?.let { StickerStore.saveBitmap(context, it) }
                    android.widget.Toast.makeText(
                        context,
                        if (saved != null) "Sticker disimpan." else "Gagal menyimpan sticker.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }
}

@Composable
private fun ChatImage(accessToken: String, path: String) {
    var bitmap by remember(path) { mutableStateOf(ChatMediaCache.bitmaps.get(path)) }
    var failed by remember(path) { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    var userRequested by remember(path) { mutableStateOf(false) }
    val deferLoad = DataSaver.on && bitmap == null && !userRequested
    LaunchedEffect(path, deferLoad) {
        if (bitmap == null && !deferLoad) {
            val loaded = loadChatBitmap(accessToken, path)
            if (loaded == null) failed = true else bitmap = loaded
        }
    }
    val current = bitmap
    val ratio = current?.let { (it.width.toFloat() / it.height).coerceIn(0.65f, 1.8f) } ?: 1.2f
    Box(
        Modifier
            .width(230.dp)
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(12.dp))
            .background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.08f))
            .clickable(enabled = current != null || deferLoad) { if (deferLoad) userRequested = true else fullscreen = true },
        contentAlignment = Alignment.Center
    ) {
        if (deferLoad) {
            Text("Mode hemat data · ketuk untuk memuat foto", color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.75f), fontSize = 12.sp, modifier = Modifier.padding(12.dp))
        } else if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = "Foto",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (failed) {
            Text("Foto tidak dapat dimuat", color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.6f), fontSize = 12.sp)
        } else {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = androidx.compose.material3.LocalContentColor.current)
        }
    }
    if (fullscreen && current != null) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                Modifier.fillMaxSize().background(Color.Black).clickable { fullscreen = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = current.asImageBitmap(),
                    contentDescription = "Foto",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private object VoiceCoordinator {
    var stopCurrent: (() -> Unit)? = null
}

private fun formatVoiceTime(ms: Int): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "${total / 60}:${"%02d".format(total % 60)}"
}

@Composable
private fun VoiceNotePlayer(accessToken: String, path: String, label: String) {
    val hint = remember(label) {
        Regex("\\((\\d+):(\\d{2})\\)").find(label)?.let {
            it.groupValues[1].toInt() * 60000 + it.groupValues[2].toInt() * 1000
        } ?: 0
    }
    var playing by remember(path) { mutableStateOf(false) }
    var loading by remember(path) { mutableStateOf(false) }
    var position by remember(path) { mutableStateOf(0) }
    var duration by remember(path) { mutableStateOf(hint) }
    val holder = remember(path) { arrayOfNulls<MediaPlayer>(1) }
    val scope = rememberCoroutineScope()
    var speed by remember { mutableStateOf(1f) }

    // Kecepatan hanya diterapkan saat memutar; mengubah playbackParams pada player yang dijeda bisa memulainya.
    fun startAt(p: MediaPlayer) {
        runCatching { p.playbackParams = p.playbackParams.setSpeed(speed) }
        p.start()
    }

    fun stop() {
        holder[0]?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        holder[0] = null
        playing = false
        position = 0
    }

    DisposableEffect(path) { onDispose { stop() } }
    LaunchedEffect(playing) {
        while (playing) {
            position = holder[0]?.currentPosition ?: 0
            delay(100)
        }
    }

    fun toggle() {
        val existing = holder[0]
        if (existing != null) {
            if (existing.isPlaying) {
                existing.pause()
                playing = false
            } else {
                VoiceCoordinator.stopCurrent?.invoke()
                VoiceCoordinator.stopCurrent = { stop() }
                startAt(existing)
                playing = true
            }
            return
        }
        if (loading) return
        loading = true
        scope.launch {
            val url = signChatMediaUrl(accessToken, path)
            if (url == null) {
                loading = false
                return@launch
            }
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                player.setDataSource(url)
                player.setOnPreparedListener {
                    duration = it.duration
                    loading = false
                    VoiceCoordinator.stopCurrent?.invoke()
                    VoiceCoordinator.stopCurrent = { stop() }
                    startAt(it)
                    playing = true
                }
                player.setOnCompletionListener { stop() }
                player.setOnErrorListener { _, _, _ ->
                    stop()
                    loading = false
                    true
                }
                holder[0] = player
                player.prepareAsync()
            } catch (_: Exception) {
                runCatching { player.release() }
                holder[0] = null
                loading = false
            }
        }
    }

    val progress = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val bars = remember(path) {
        val seed = path.hashCode()
        List(30) { i -> 0.25f + 0.75f * (((seed ushr (i % 24)) xor (i * 2654435761L.toInt())) and 0xFF) / 255f }
    }
    Row(
        Modifier.width(220.dp).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.18f))
                .clickable { toggle() },
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = androidx.compose.material3.LocalContentColor.current)
            } else {
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playing) "Jeda" else "Putar",
                    tint = androidx.compose.material3.LocalContentColor.current,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth().height(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                bars.forEachIndexed { i, h ->
                    val played = (i + 1f) / bars.size <= progress
                    Box(
                        Modifier.width(3.dp).height((6 + 16 * h).dp).clip(RoundedCornerShape(2.dp))
                            .background(androidx.compose.material3.LocalContentColor.current.copy(alpha = if (played) 1f else 0.38f))
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatVoiceTime(if (playing || position > 0) position else duration),
                    color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.65f),
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    if (speed == 1f) "1x" else if (speed == 1.5f) "1,5x" else "2x",
                    color = androidx.compose.material3.LocalContentColor.current,
                    fontSize = 11.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.16f))
                        .clickable {
                            speed = when (speed) { 1f -> 1.5f; 1.5f -> 2f; else -> 1f }
                            val p = holder[0]
                            if (p != null && playing) runCatching { p.playbackParams = p.playbackParams.setSpeed(speed) }
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/** Thin wrapper around MediaRecorder that records AAC in an .m4a container. */
class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    fun start(): Boolean {
        val target = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64000)
            r.setAudioSamplingRate(44100)
            r.setOutputFile(target.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file = target
            startedAt = SystemClock.elapsedRealtime()
            true
        } catch (_: Exception) {
            runCatching { r.release() }
            target.delete()
            false
        }
    }

    fun elapsedMs(): Long = if (recorder == null) 0L else SystemClock.elapsedRealtime() - startedAt

    /** Stops and returns the file with its duration, or null when the recording is unusable. */
    fun stop(): Pair<File, Long>? {
        val r = recorder ?: return null
        recorder = null
        val duration = SystemClock.elapsedRealtime() - startedAt
        val target = file
        file = null
        return try {
            r.stop()
            r.release()
            if (target != null) target to duration else null
        } catch (_: Exception) {
            runCatching { r.release() }
            target?.delete()
            null
        }
    }

    fun cancel() {
        recorder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        recorder = null
        file?.delete()
        file = null
    }
}
