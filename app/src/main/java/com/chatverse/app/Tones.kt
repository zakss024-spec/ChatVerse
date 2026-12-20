package com.chatverse.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.chatverse.app.push.ChatVersePush
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ToneKind(val key: String, val title: String) {
    CALL("call", "Nada dering telepon"),
    MESSAGE("message", "Nada notifikasi")
}

data class BuiltinTone(val id: String, val label: String, val res: Int, val kind: ToneKind)

/**
 * Pilihan nada untuk panggilan dan notifikasi pesan: nada bawaan aplikasi, nada bawaan sistem,
 * atau satu file audio dari HP yang disalin ke penyimpanan aplikasi.
 */
object Tones {
    val builtins = listOf(
        BuiltinTone("asek", "Asek", R.raw.tone_asek, ToneKind.CALL),
        BuiltinTone("awas_ombak", "Awas ombak", R.raw.tone_awas_ombak, ToneKind.CALL),
        BuiltinTone("your_phone", "Your phone", R.raw.tone_your_phone, ToneKind.CALL),
        BuiltinTone("klontar", "Klontar", R.raw.tone_klontar, ToneKind.MESSAGE),
        BuiltinTone("fahh", "Fahh", R.raw.tone_fahh, ToneKind.MESSAGE)
    )

    private const val MAX_CUSTOM_BYTES = 12L * 1024 * 1024

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("chatverse_tones", Context.MODE_PRIVATE)

    fun choice(c: Context, kind: ToneKind): String = prefs(c).getString("${kind.key}_choice", "system") ?: "system"

    private fun builtin(id: String) = builtins.firstOrNull { it.id == id }

    fun customName(c: Context, kind: ToneKind): String? =
        if (customFile(c, kind).exists()) prefs(c).getString("${kind.key}_custom_name", null) else null

    fun label(c: Context, kind: ToneKind): String = when (val ch = choice(c, kind)) {
        "system" -> "Bawaan sistem"
        "custom" -> customName(c, kind) ?: "File sendiri"
        else -> builtin(ch)?.label ?: "Bawaan sistem"
    }

    /** Menyimpan pilihan. Nomor versi naik supaya saluran notifikasi dibuat ulang dengan suara baru. */
    fun select(c: Context, kind: ToneKind, choice: String) {
        prefs(c).edit()
            .putString("${kind.key}_choice", choice)
            .putLong("${kind.key}_ver", System.currentTimeMillis())
            .apply()
    }

    private fun customFile(c: Context, kind: ToneKind): File =
        File(File(c.applicationContext.filesDir, "tones").apply { mkdirs() }, "${kind.key}.audio")

    /** Menyalin file audio pilihan pengguna. Mengembalikan pesan galat, atau null kalau berhasil. */
    suspend fun importCustom(c: Context, kind: ToneKind, uri: Uri): String? = withContext(Dispatchers.IO) {
        val app = c.applicationContext
        val target = customFile(app, kind)
        val temp = File(target.parentFile, "${kind.key}.tmp")
        try {
            var name = "File sendiri"
            runCatching {
                app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
                    if (cur.moveToFirst()) cur.getString(0)?.let { name = it.substringBeforeLast('.').ifBlank { it } }
                }
            }
            var total = 0L
            app.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_CUSTOM_BYTES) return@withContext "File terlalu besar. Maksimal 12 MB."
                        out.write(buf, 0, n)
                    }
                }
            } ?: return@withContext "File tidak bisa dibuka."
            val hasAudio = runCatching {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(temp.absolutePath)
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                } finally {
                    r.release()
                }
            }.getOrDefault(false)
            if (!hasAudio) return@withContext "File itu bukan audio yang bisa diputar."
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) return@withContext "File gagal disimpan."
            prefs(app).edit().putString("${kind.key}_custom_name", name.take(60)).apply()
            select(app, kind, "custom")
            null
        } catch (e: Exception) {
            "File gagal disimpan."
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    /** Alamat suara untuk saluran notifikasi; null berarti pakai bawaan sistem. */
    fun soundUri(c: Context, kind: ToneKind): Uri? {
        val app = c.applicationContext
        return when (val ch = choice(app, kind)) {
            "system" -> null
            "custom" -> {
                val file = customFile(app, kind)
                if (!file.exists()) null else runCatching {
                    val uri = FileProvider.getUriForFile(app, app.packageName + ".updatefiles", file)
                    app.grantUriPermission("com.android.systemui", uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    uri
                }.getOrNull()
            }
            else -> builtin(ch)?.let { Uri.parse("android.resource://${app.packageName}/${it.res}") }
        }
    }

    fun channelId(c: Context, kind: ToneKind): String {
        val app = c.applicationContext
        val ch = choice(app, kind)
        if (ch == "system" || soundUri(app, kind) == null) {
            return if (kind == ToneKind.CALL) ChatVersePush.CHANNEL_CALLS else ChatVersePush.CHANNEL_MESSAGES
        }
        val ver = prefs(app).getLong("${kind.key}_ver", 0L)
        return "chatverse_${kind.key}_${ch}_$ver"
    }

    /** Membuat saluran untuk pilihan saat ini (kalau belum ada), menghapus saluran nada lama, lalu mengembalikan id-nya. */
    fun ensureChannel(c: Context, kind: ToneKind): String {
        val app = c.applicationContext
        ChatVersePush.ensureChannels(app)
        val manager = app.getSystemService(NotificationManager::class.java) ?: return channelId(app, kind)
        val id = channelId(app, kind)
        if (manager.getNotificationChannel(id) == null) {
            val uri = soundUri(app, kind)
            val channel = NotificationChannel(
                id,
                (if (kind == ToneKind.CALL) "Panggilan" else "Pesan") + " · " + label(app, kind),
                NotificationManager.IMPORTANCE_HIGH
            )
            val attrs = AudioAttributes.Builder()
                .setUsage(if (kind == ToneKind.CALL) AudioAttributes.USAGE_NOTIFICATION_RINGTONE else AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (uri != null) channel.setSound(uri, attrs)
            if (kind == ToneKind.CALL) channel.enableVibration(true)
            manager.createNotificationChannel(channel)
        }
        val prefix = "chatverse_${kind.key}_"
        manager.notificationChannels
            .filter { it.id.startsWith(prefix) && it.id != id }
            .forEach { manager.deleteNotificationChannel(it.id) }
        return id
    }
}

/** Memutar satu nada: untuk pratinjau di pemilih dan untuk dering panggilan masuk saat aplikasi terbuka. */
class TonePlayer(context: Context) {
    private val app = context.applicationContext
    private var player: MediaPlayer? = null

    fun playChosen(kind: ToneKind, loop: Boolean) = play(kind, Tones.choice(app, kind), loop)

    fun play(kind: ToneKind, choice: String, loop: Boolean) {
        stop()
        val mp = MediaPlayer()
        val ok = runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(if (kind == ToneKind.CALL) AudioAttributes.USAGE_NOTIFICATION_RINGTONE else AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            when (choice) {
                "system" -> mp.setDataSource(
                    app,
                    RingtoneManager.getDefaultUri(if (kind == ToneKind.CALL) RingtoneManager.TYPE_RINGTONE else RingtoneManager.TYPE_NOTIFICATION)
                )
                "custom" -> mp.setDataSource(File(File(app.filesDir, "tones"), "${kind.key}.audio").absolutePath)
                else -> {
                    val tone = Tones.builtins.first { it.id == choice }
                    app.resources.openRawResourceFd(tone.res).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                }
            }
            mp.isLooping = loop
            mp.setOnCompletionListener { if (!loop) stop() }
            mp.prepare()
            mp.start()
        }.isSuccess
        if (ok) player = mp else runCatching { mp.release() }
    }

    fun stop() {
        player?.let { p ->
            runCatching { if (p.isPlaying) p.stop() }
            runCatching { p.release() }
        }
        player = null
    }
}

@Composable
fun TonePickerDialog(kind: ToneKind, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf(Tones.choice(context, kind)) }
    var customName by remember { mutableStateOf(Tones.customName(context, kind)) }
    var error by remember { mutableStateOf<String?>(null) }
    val player = remember { TonePlayer(context) }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            error = Tones.importCustom(context, kind, uri)
            if (error == null) {
                current = "custom"
                customName = Tones.customName(context, kind)
                player.play(kind, "custom", false)
            }
        }
    }

    @Composable
    fun Option(label: String, selected: Boolean, onPick: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onPick).padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onPick)
            Text(label, fontSize = 16.sp)
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Selesai") } },
        title = { Text(kind.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Option("Bawaan sistem", current == "system") {
                    Tones.select(context, kind, "system"); current = "system"; error = null; player.stop()
                }
                Tones.builtins.filter { it.kind == kind }.forEach { tone ->
                    Option(tone.label, current == tone.id) {
                        Tones.select(context, kind, tone.id); current = tone.id; error = null
                        player.play(kind, tone.id, false)
                    }
                }
                customName?.let { name ->
                    Option(name, current == "custom") {
                        Tones.select(context, kind, "custom"); current = "custom"; error = null
                        player.play(kind, "custom", false)
                    }
                }
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { player.stop(); picker.launch(arrayOf("audio/*")) }) {
                    Text(if (customName == null) "Pilih dari file HP" else "Ganti dengan file lain")
                }
                error?.let { Text(it, color = Color(0xFFD32F2F), fontSize = 13.sp) }
            }
        }
    )
}
