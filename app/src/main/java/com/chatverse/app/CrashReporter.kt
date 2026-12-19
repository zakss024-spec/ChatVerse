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
