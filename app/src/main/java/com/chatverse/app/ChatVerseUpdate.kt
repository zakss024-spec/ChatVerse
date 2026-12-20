package com.chatverse.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File
import java.security.MessageDigest
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

internal data class ChatVerseUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val minimumSupportedVersionCode: Int,
    val downloadUrl: String,
    val sha256: String,
    val releaseNotes: List<String>
) {
    val isMandatory: Boolean
        get() = BuildConfig.VERSION_CODE < minimumSupportedVersionCode

    val hasNewVersion: Boolean
        get() = versionCode > BuildConfig.VERSION_CODE

    val hasVerifiedReleaseUrl: Boolean
        get() = isOfficialReleaseUrl(downloadUrl)
}

private val updateHttpClient = OkHttpClient.Builder()
    .connectTimeout(7, TimeUnit.SECONDS)
    .readTimeout(7, TimeUnit.SECONDS)
    .callTimeout(10, TimeUnit.SECONDS)
    .build()

private const val UPDATE_METADATA_URL =
    "https://raw.githubusercontent.com/zakss024-spec/ChatVerse/main/latest_version.json"

private fun isOfficialReleaseUrl(value: String): Boolean = runCatching {
    val uri = URI(value)
    uri.scheme == "https" &&
        uri.host.equals("github.com", ignoreCase = true) &&
        uri.path.orEmpty().startsWith("/zakss024-spec/ChatVerse/releases/download/")
}.getOrDefault(false)

internal suspend fun checkChatVerseUpdate(): ChatVerseUpdateInfo? = withContext(Dispatchers.IO) {
    runCatching {
        val request = Request.Builder()
            .url(UPDATE_METADATA_URL)
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .build()
        updateHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext null
            val json = JSONObject(response.body?.string().orEmpty())
            val versionCode = json.optInt("versionCode", -1)
            val versionName = json.optString("versionName").take(32)
            val minimum = json.optInt("minimumSupportedVersionCode", 1)
            val downloadUrl = json.optString("downloadUrl").take(2048)
            val sha256 = json.optString("sha256").take(64)
            val notesJson = json.optJSONArray("releaseNotes")
            val notes = buildList {
                if (notesJson != null) {
                    for (index in 0 until minOf(notesJson.length(), 8)) {
                        val note = notesJson.optString(index).trim().take(180)
                        if (note.isNotBlank()) add(note)
                    }
                }
            }
            if (versionCode < 1 || minimum < 1 || versionName.isBlank()) return@withContext null
            if (downloadUrl.isNotBlank() && !isOfficialReleaseUrl(downloadUrl)) return@withContext null
            ChatVerseUpdateInfo(versionCode, versionName, minimum, downloadUrl, sha256, notes)
                .takeIf { it.hasNewVersion || it.isMandatory }
        }
    }.getOrNull()
}

internal sealed interface UpdateInstallState {
    data object Idle : UpdateInstallState
    data class Downloading(val percent: Int) : UpdateInstallState
    data object Verifying : UpdateInstallState
    data object NeedsPermission : UpdateInstallState
    data class Failed(val message: String) : UpdateInstallState
}

private val downloadHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()

private fun sha256Of(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/**
 * Downloads the APK inside the app, checks it against the published SHA-256 and returns the file,
 * so a truncated or altered download is reported clearly instead of as Android's generic
 * "package appears to be invalid".
 */
internal suspend fun downloadUpdateApk(
    context: Context,
    update: ChatVerseUpdateInfo,
    onProgress: (Int) -> Unit
): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(directory, "ChatVerse-${update.versionName}.apk")
        val expectedHash = update.sha256.trim().lowercase()
        if (target.exists() && expectedHash.length == 64 && sha256Of(target) == expectedHash) {
            onProgress(100)
            return@runCatching target
        }
        directory.listFiles()?.forEach { it.delete() }
        val partial = File(directory, "ChatVerse-update.part")
        val request = Request.Builder().url(update.downloadUrl).build()
        downloadHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Server menjawab HTTP ${response.code}.")
            val body = response.body ?: error("Respons unduhan kosong.")
            val total = body.contentLength()
            var written = 0L
            partial.outputStream().use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var lastPercent = -1
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        written += count
                        if (total > 0) {
                            val percent = (written * 100 / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
            if (total > 0 && written != total) error("Unduhan terputus ($written dari $total byte).")
        }
        val expected = update.sha256.trim().lowercase()
        if (expected.length == 64) {
            val actual = sha256Of(partial)
            if (actual != expected) {
                partial.delete()
                error("File unduhan tidak cocok dengan rilis resmi. Coba lagi.")
            }
        }
        if (!partial.renameTo(target)) error("Tidak dapat menyimpan file unduhan.")
        target
    }
}

private fun launchInstaller(context: Context, apk: File): Boolean = runCatching {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".updatefiles", apk)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    true
}.getOrDefault(false)

@Composable
internal fun ChatVerseUpdateDialog(
    update: ChatVerseUpdateInfo,
    onLater: () -> Unit
) {
    val mandatory = update.isMandatory
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateInstallState>(UpdateInstallState.Idle) }
    var downloaded by remember { mutableStateOf<File?>(null) }
    val busy = state is UpdateInstallState.Downloading || state is UpdateInstallState.Verifying

    fun install(file: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            state = UpdateInstallState.NeedsPermission
            runCatching {
                context.startActivity(
                    Intent(
                        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        android.net.Uri.parse("package:" + context.packageName)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        } else if (!launchInstaller(context, file)) {
            state = UpdateInstallState.Failed("Pemasang aplikasi tidak dapat dibuka.")
        }
    }

    fun start() {
        val ready = downloaded
        if (ready != null && ready.exists()) {
            install(ready)
            return
        }
        state = UpdateInstallState.Downloading(0)
        scope.launch {
            val result = downloadUpdateApk(context, update) { percent ->
                state = UpdateInstallState.Downloading(percent)
            }
            result.onSuccess { file ->
                downloaded = file
                install(file)
            }.onFailure { error ->
                state = UpdateInstallState.Failed(error.message ?: "Unduhan gagal.")
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!mandatory && !busy) onLater() },
        shape = RoundedCornerShape(28.dp),
        containerColor = CV.surface,
        titleContentColor = Ink,
        textContentColor = Color(0xFFC3CBDD),
        title = {
            Text("ChatVerse Update Available", color = Ink, fontSize = 21.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(
                    if (mandatory) "Pembaruan ini diperlukan agar ChatVerse tetap aman dan kompatibel."
                    else "A new version of ChatVerse is available."
                )
                Text("Latest Version: ${update.versionName} (${update.versionCode})", color = Color(0xFF22E5F0))
                if (update.releaseNotes.isNotEmpty()) {
                    Text("What's New", color = Ink)
                    update.releaseNotes.forEach { note ->
                        Text("• $note", fontSize = 13.sp)
                    }
                }
                when (val current = state) {
                    is UpdateInstallState.Downloading -> {
                        LinearProgressIndicator(
                            progress = { current.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF22E5F0)
                        )
                        Text("Mengunduh ${current.percent}%", fontSize = 12.sp)
                    }
                    UpdateInstallState.Verifying -> Text("Memeriksa file...", fontSize = 12.sp)
                    UpdateInstallState.NeedsPermission -> Text(
                        "Izinkan ChatVerse memasang aplikasi di layar yang terbuka, lalu kembali dan ketuk Pasang.",
                        color = Color(0xFF8DF3F8), fontSize = 12.sp
                    )
                    is UpdateInstallState.Failed -> Text(current.message, color = Color(0xFFFF8A80), fontSize = 12.sp)
                    UpdateInstallState.Idle -> Unit
                }
                if (!update.hasVerifiedReleaseUrl) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Rilis APK resmi belum dipublikasikan. Coba lagi nanti.",
                        color = Color(0xFF8DF3F8),
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { start() },
                enabled = update.hasVerifiedReleaseUrl && !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF22E5F0),
                    contentColor = Color(0xFF021417),
                    disabledContainerColor = Color(0xFF262D40),
                    disabledContentColor = Color(0xFF8A94AD)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    when (state) {
                        is UpdateInstallState.Failed -> "Coba lagi"
                        UpdateInstallState.NeedsPermission -> "Pasang"
                        is UpdateInstallState.Downloading, UpdateInstallState.Verifying -> "Mengunduh..."
                        UpdateInstallState.Idle -> if (downloaded != null) "Pasang" else "Update Now"
                    }
                )
            }
        },
        dismissButton = {
            if (!mandatory) {
                TextButton(onClick = onLater, enabled = !busy) {
                    Text("Later", color = Color(0xFF22E5F0))
                }
            }
        }
    )
}


internal object ChatVerseUpdateNotifications {
    private const val UNIQUE_WORK_NAME = "chatverse_periodic_update_check"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<ChatVerseUpdateWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

class ChatVerseUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val update = checkChatVerseUpdate() ?: return Result.success()
        if (AutoUpdate.tryInstall(applicationContext, update)) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val preferences = applicationContext.getSharedPreferences(
            "chatverse_update_notifications",
            Context.MODE_PRIVATE
        )
        if (preferences.getInt("last_notified_version_code", -1) >= update.versionCode) {
            return Result.success()
        }

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    "chatverse_updates",
                    "Pembaruan ChatVerse",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Pemberitahuan saat versi baru ChatVerse tersedia."
                }
            )
        }

        val launchIntent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        val contentIntent = launchIntent?.let {
            PendingIntent.getActivity(
                applicationContext,
                4201,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val notification = NotificationCompat.Builder(applicationContext, "chatverse_updates")
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Pembaruan ChatVerse tersedia")
            .setContentText("ChatVerse versi ${update.versionName} sudah tersedia.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Versi ${update.versionName} tersedia. Ketuk notifikasi untuk membuka ChatVerse dan melihat pilihan pembaruan."
                )
            )
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return runCatching {
            NotificationManagerCompat.from(applicationContext).notify(4201, notification)
            preferences.edit().putInt("last_notified_version_code", update.versionCode).apply()
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
