package com.chatverse.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

object ChatVersePush {
    const val CHANNEL_MESSAGES = "chatverse_messages"
    const val CHANNEL_CALLS = "chatverse_calls"
    const val CALL_NOTIFICATION_ID = 7001

    /** Channels must exist before FCM delivers a notification that names them. */
    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_MESSAGES, "Pesan", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Pesan baru dari percakapan kamu"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_CALLS, "Panggilan", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Panggilan suara dan video masuk"
            }
        )
    }

    /** The device's current FCM token, or null if Firebase could not provide one. */
    suspend fun currentToken(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (continuation.isActive) {
                continuation.resume(if (task.isSuccessful) task.result else null)
            }
        }
    }
}

/**
 * Notification messages are shown by the system while the app is in the background. While the app is
 * open the chat screens already refresh themselves, so foreground messages are intentionally ignored.
 * A refreshed token is picked up by the registration that runs on every app start.
 */
class ChatVerseMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        when (data["type"]) {
            // Hanya pesan "data" dari server baru yang berisi title/caller; pesan lama ditampilkan sistem sendiri.
            "chat_message" -> if (!data["title"].isNullOrBlank()) IncomingNotifications.showChat(applicationContext, data)
            "call" -> if (!data["caller"].isNullOrBlank()) IncomingNotifications.showCall(applicationContext, data)
        }
    }
}

/** True selama MainActivity terlihat; saat itu layar chat sendiri yang menampilkan pesan dan panggilan. */
object AppForeground {
    @Volatile
    var started: Boolean = false
}
