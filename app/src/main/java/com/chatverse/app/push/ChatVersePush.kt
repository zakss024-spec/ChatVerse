package com.chatverse.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

object ChatVersePush {
    const val CHANNEL_MESSAGES = "chatverse_messages"
    const val CHANNEL_CALLS = "chatverse_calls"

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
class ChatVerseMessagingService : FirebaseMessagingService()
