package com.chatverse.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.io.File

/**
 * Pembaruan kecil (naik di angka patch, misalnya 1.0.2 ke 1.0.3) diunduh di latar belakang lewat
 * Wi-Fi dan dipasang tanpa dialog kalau Android mengizinkan. Rilis yang mengubah angka kedua atau
 * pertama (1.1.0, 2.0.0) tetap memakai dialog update biasa.
 */
internal object AutoUpdate {
    private const val PREFS = "chatverse_update_state"
    private const val KEY_ENABLED = "auto_update_enabled"
    private const val KEY_TRIES = "auto_update_tries_"
    private const val MAX_TRIES = 3
    const val NOTIFICATION_ID = 4202
    const val CHANNEL_ID = "chatverse_updates"

    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, value).apply()
    }

    /** Sama kombinasi mayor.minor dengan versi terpasang; hanya patch yang naik. */
    fun isSmall(update: ChatVerseUpdateInfo): Boolean =
        update.versionCode / 100 == BuildConfig.VERSION_CODE / 100 && update.versionCode > BuildConfig.VERSION_CODE

    private fun metered(context: Context): Boolean =
        (context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).isActiveNetworkMetered

    private fun eligible(context: Context, update: ChatVerseUpdateInfo): Boolean {
        if (!enabled(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (update.isMandatory || !isSmall(update) || !update.hasVerifiedReleaseUrl) return false
        if (!context.packageManager.canRequestPackageInstalls()) return false
        if (com.chatverse.app.push.AppForeground.started || com.chatverse.app.ui.call.CallCenter.active != null) return false
        if (metered(context)) return false
        val tries = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_TRIES + update.versionCode, 0)
        return tries < MAX_TRIES
    }

    /** True kalau pemasangan sudah diserahkan ke Android (hasilnya datang lewat [InstallResultReceiver]). */
    suspend fun tryInstall(context: Context, update: ChatVerseUpdateInfo): Boolean {
        if (!eligible(context, update)) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val triesKey = KEY_TRIES + update.versionCode
        prefs.edit().putInt(triesKey, prefs.getInt(triesKey, 0) + 1).apply()
        val apk = downloadUpdateApk(context, update) { }.getOrNull() ?: return false
        if (com.chatverse.app.push.AppForeground.started) return false
        return runCatching { commit(context, apk) }.getOrDefault(false)
    }

    private fun commit(context: Context, apk: File): Boolean {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val callback = PendingIntent.getBroadcast(
                context, id,
                Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            session.commit(callback.intentSender)
        }
        return true
    }
}

/** Menerima hasil pemasangan. Kalau Android tetap minta konfirmasi, tampilkan notifikasi untuk diketuk. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status != PackageInstaller.STATUS_PENDING_USER_ACTION) return
        @Suppress("DEPRECATION")
        val confirm = (if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        else intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)) ?: return
        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(AutoUpdate.CHANNEL_ID, "Pembaruan ChatVerse", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val tap = PendingIntent.getActivity(
            context, AutoUpdate.NOTIFICATION_ID, confirm,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val notification = NotificationCompat.Builder(context, AutoUpdate.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Pembaruan ChatVerse siap dipasang")
            .setContentText("Ketuk untuk memasang. Tidak perlu mengunduh lagi.")
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        try {
            NotificationManagerCompat.from(context).notify(AutoUpdate.NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }
}
