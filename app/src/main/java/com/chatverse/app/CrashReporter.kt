package com.chatverse.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Keeps the last crash on the phone (never sent anywhere). On the next launch the user can copy the report,
 * so "app closes by itself" can be traced to the exact line instead of guessed.
 */
internal object CrashReporter {
    private const val PREFS = "crash_report"
    private const val KEY = "last"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = "ChatVerse ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                    "Android ${android.os.Build.VERSION.SDK_INT} · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                    "Thread: ${thread.name}\n\n" + summarize(error)
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, text).commit()
            }
            previous?.uncaughtException(thread, error)
        }
        runCatching { recordSystemExit(app) }
    }

    /**
     * Crashes that are not Kotlin exceptions (native/GPU crash, ANR, killed for memory) never reach the handler
     * above, so the app just "closes by itself" with no report. Android keeps the reason of the last exits; read it
     * on the next launch so those cases leave a report too.
     */
    private fun recordSystemExit(app: Context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val seen = prefs.getLong("exit_seen", 0L)
        val interesting = setOf(
            android.app.ApplicationExitInfo.REASON_CRASH_NATIVE,
            android.app.ApplicationExitInfo.REASON_ANR,
            android.app.ApplicationExitInfo.REASON_SIGNALED,
            android.app.ApplicationExitInfo.REASON_LOW_MEMORY,
            android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE,
            android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
            android.app.ApplicationExitInfo.REASON_UNKNOWN
        )
        val exits = am.getHistoricalProcessExitReasons(app.packageName, 0, 5).filter { it.timestamp > seen }
        if (exits.isEmpty()) return
        prefs.edit().putLong("exit_seen", exits.maxOf { it.timestamp }).apply()
        val hit = exits.firstOrNull { it.reason in interesting } ?: return
        if (prefs.getString(KEY, null) != null) return
        val isNative = hit.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE
        val trace = when {
            hit.reason == android.app.ApplicationExitInfo.REASON_ANR ->
                runCatching { hit.traceInputStream?.bufferedReader()?.use { it.readText().take(3500) } }.getOrNull()
            // Android 12+ gives the native tombstone as protobuf; pull out the readable names (threads, libraries, functions).
            isNative -> runCatching { hit.traceInputStream?.use { nativeStrings(it.readBytes()) } }.getOrNull()
            else -> null
        }
        // A crash inside the graphics stack means the glass effects broke on this phone: fall back to the standard
        // mode so the app does not crash again, instead of leaving the user in a crash loop.
        val graphics = isNative && trace != null &&
            Regex("libhwui|libskia|RenderThread|libGLES|libEGL|libvulkan|vulkan|mali|adreno|gralloc|libagsl|SkSL", RegexOption.IGNORE_CASE).containsMatchIn(trace)
        var fallback = false
        if (graphics) {
            val theme = app.getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE)
            if (theme.getBoolean("liquid_glass_enabled", false)) {
                theme.edit().putBoolean("liquid_glass_enabled", false).apply()
                fallback = true
            }
        }
        val text = "ChatVerse ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
            "Android ${android.os.Build.VERSION.SDK_INT} · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n\n" +
            "Penutupan oleh sistem (bukan error Kotlin)\n" +
            "Alasan kode: ${hit.reason}\nStatus/sinyal: ${hit.status}\nKeterangan: ${hit.description}\n" +
            "Penting: ${hit.importance} · RSS: ${hit.rss / 1024} MB\n" +
            (if (fallback) "\nCrash ada di sistem grafis HP ini, jadi Mode tampilan dikembalikan ke Standar. Bisa diaktifkan lagi di Pengaturan.\n" else "") +
            (if (trace != null) "\n$trace" else "")
        prefs.edit().putString(KEY, text.take(7000)).apply()
    }

    /**
     * The first frames of a Compose crash are all library code; the frame that points at ChatVerse is far
     * below and used to be cut off. Keep the root cause, the top frames, and every com.chatverse frame.
     */
    private fun summarize(error: Throwable): String {
        var root: Throwable = error
        while (root.cause != null && root.cause !== root) root = root.cause!!
        val lines = error.stackTraceToString().lines()
        val own = lines.filter { it.contains("com.chatverse") }.take(30)
        val out = StringBuilder()
        out.append("Penyebab: ").append(root.javaClass.name).append(": ").append(root.message).append("\n\n")
        out.append("Frame ChatVerse:\n").append(if (own.isEmpty()) "(tidak ada)" else own.joinToString("\n")).append("\n\n")
        out.append("Awal stack trace:\n").append(lines.take(25).joinToString("\n"))
        return out.toString().take(7000)
    }

    private fun nativeStrings(bytes: ByteArray): String {
        val out = LinkedHashSet<String>()
        val cur = StringBuilder()
        fun flush() {
            if (cur.length >= 6 && (cur.contains('/') || cur.contains("::") || cur.startsWith("lib") || cur.contains("Thread") || cur.contains("_Z"))) out.add(cur.toString())
            cur.setLength(0)
        }
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 0x20..0x7E) cur.append(c.toChar()) else flush()
        }
        flush()
        return out.take(70).joinToString("\n") { it.take(120) }
    }

    fun pending(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}

@Composable
internal fun CrashReportDialog() {
    val context = LocalContext.current
    var report by remember { mutableStateOf(CrashReporter.pending(context)) }
    val text = report ?: return
    AlertDialog(
        onDismissRequest = { CrashReporter.clear(context); report = null },
        containerColor = CV.surface,
        title = { Text("ChatVerse sempat berhenti", color = CV.text) },
        text = {
            Column {
                Text("Laporan ini hanya ada di HP-mu. Salin lalu kirim ke pengembang supaya masalahnya bisa diperbaiki.", color = Muted, fontSize = 13.sp)
                Text(
                    text, color = CV.text, fontSize = 10.sp, lineHeight = 13.sp,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState())
                        .padding(top = 10.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("ChatVerse crash", text))
            }) { Text("Salin laporan", color = Mint) }
        },
        dismissButton = {
            TextButton(onClick = { CrashReporter.clear(context); report = null }) { Text("Tutup", color = Color(0xFF8A94AD)) }
        }
    )
}
