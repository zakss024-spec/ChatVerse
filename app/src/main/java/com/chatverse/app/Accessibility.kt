package com.chatverse.app

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/** Pengali ukuran teks di dalam aplikasi, di atas pengaturan ukuran huruf sistem. */
internal object A11yState {
    var textScale by mutableStateOf(1f)

    fun load(context: Context) {
        textScale = context.getSharedPreferences("chatverse_a11y", Context.MODE_PRIVATE).getFloat("text_scale", 1f).coerceIn(0.85f, 1.4f)
    }

    fun save(context: Context) {
        context.getSharedPreferences("chatverse_a11y", Context.MODE_PRIVATE).edit().putFloat("text_scale", textScale).apply()
    }
}

@Composable
internal fun TextSizeDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Ukuran teks") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text("Contoh teks chat: Besok jam 7 ya, jangan telat.", fontSize = 16.sp)
                Text("Ukuran: ${(A11yState.textScale * 100).roundToInt()}%", fontSize = 13.sp)
                Slider(
                    value = A11yState.textScale,
                    onValueChange = { A11yState.textScale = it },
                    onValueChangeFinished = { A11yState.save(context) },
                    valueRange = 0.85f..1.4f
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Selesai") } },
        dismissButton = { TextButton(onClick = { A11yState.textScale = 1f; A11yState.save(context) }) { Text("Bawaan") } }
    )
}

private fun sizeOf(file: File): Long =
    if (file.isFile) file.length() else file.listFiles()?.sumOf { sizeOf(it) } ?: 0L

private fun readable(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

/** Ruang yang dipakai ChatVerse di HP dan tombol untuk membersihkan file sementara. */
@Composable
internal fun StorageDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var tick by androidx.compose.runtime.remember { mutableStateOf(0) }
    var cache by androidx.compose.runtime.remember { mutableStateOf(0L) }
    var stickers by androidx.compose.runtime.remember { mutableStateOf(0L) }
    var tones by androidx.compose.runtime.remember { mutableStateOf(0L) }
    var cleared by androidx.compose.runtime.remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(tick) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            cache = sizeOf(context.cacheDir)
            stickers = sizeOf(File(context.filesDir, "stickers"))
            tones = sizeOf(File(context.filesDir, "tones"))
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Penyimpanan") },
        text = {
            Column {
                Text("File sementara (foto, suara, unduhan update): ${readable(cache)}")
                Text("Stiker buatanmu: ${readable(stickers)}")
                Text("Nada dering pilihanmu: ${readable(tones)}")
                Text("Membersihkan file sementara tidak menghapus pesan, stiker, atau nada. Foto dan video chat diunduh ulang saat dibuka.", fontSize = 12.sp)
                if (cleared) Text("File sementara dibersihkan.", fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.cacheDir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
                    }
                    cleared = true; tick++
                }
            }) { Text("Bersihkan file sementara") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Tutup") } }
    )
}

/** Mode hemat data: foto di chat baru diunduh saat diketuk. */
internal object DataSaver {
    var on by mutableStateOf(false)

    fun load(context: Context) {
        on = context.getSharedPreferences("chatverse_a11y", Context.MODE_PRIVATE).getBoolean("data_saver", false)
    }

    fun set(context: Context, value: Boolean) {
        on = value
        context.getSharedPreferences("chatverse_a11y", Context.MODE_PRIVATE).edit().putBoolean("data_saver", value).apply()
    }
}
