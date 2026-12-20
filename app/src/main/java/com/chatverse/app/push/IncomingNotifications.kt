package com.chatverse.app.push

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import com.chatverse.app.ContactApi
import com.chatverse.app.R
import com.chatverse.app.SecureSessionStore
import com.chatverse.app.SessionRefresh
import com.chatverse.app.ToneKind
import com.chatverse.app.Tones
import com.chatverse.app.supabaseCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/** Sesi tersimpan untuk kode yang berjalan tanpa layar (layanan push dan balasan dari notifikasi). */
internal object PushSession {
    fun ensure(context: Context): String? {
        val existing = SessionRefresh.accessToken
        if (existing.isNotBlank()) return existing
        val store = SecureSessionStore(context.applicationContext)
        val saved = store.load() ?: return null
        SessionRefresh.set(saved.accessToken, saved.refreshToken)
        if (SessionRefresh.onRenewed == null) {
            // Token penyegar berputar setiap dipakai, jadi hasil pembaruan harus ikut disimpan.
            SessionRefresh.onRenewed = { access, refresh -> runCatching { store.save(access, refresh) } }
        }
        return saved.accessToken
    }
}

internal object IncomingNotifications {
    const val REPLY_KEY = "reply_text"
    const val ACTION_REPLY = "com.chatverse.app.REPLY"
    const val EXTRA_CONVERSATION = "conversation_id"
    const val EXTRA_NOTIFICATION_ID = "notification_id"

    private fun openAppIntent(context: Context): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            ?: Intent()
        return PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** Nama kontak yang kamu simpan, kalau ada; null berarti pakai nama dari server. */
    private fun savedName(context: Context, userId: String?): String? {
        if (userId.isNullOrBlank()) return null
        return runCatching {
            runBlocking {
                withTimeoutOrNull(2500) {
                    val token = PushSession.ensure(context) ?: return@withTimeoutOrNull null
                    ContactApi.labels(token, listOf(userId))[userId]?.takeIf { it.saved }?.contactName
                }
            }
        }.getOrNull()
    }

    fun chatBuilder(
        context: Context,
        channelId: String,
        conversationId: String,
        notificationId: Int,
        title: CharSequence,
        text: CharSequence,
        style: NotificationCompat.MessagingStyle
    ): NotificationCompat.Builder {
        val replyIntent = Intent(context, ReplyReceiver::class.java)
            .setAction(ACTION_REPLY)
            .putExtra(EXTRA_CONVERSATION, conversationId)
            .putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        val replyFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        val replyPending = PendingIntent.getBroadcast(context, notificationId, replyIntent, replyFlags)
        val remoteInput = RemoteInput.Builder(REPLY_KEY).setLabel("Balas").build()
        val replyAction = NotificationCompat.Action.Builder(R.drawable.ic_notification, "Balas", replyPending)
            .addRemoteInput(remoteInput)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .setAllowGeneratedReplies(true)
            .build()
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF22E5F0.toInt())
            .setStyle(style)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .addAction(replyAction)
    }

    fun showChat(context: Context, data: Map<String, String>) {
        if (AppForeground.started) return
        val conversationId = data["conversation_id"].orEmpty()
        if (conversationId.isBlank()) return
        val text = data["body"].orEmpty().ifBlank { "Pesan baru" }
        val title = savedName(context, data["sender_id"]) ?: data["title"].orEmpty().ifBlank { "Pesan baru" }
        val notificationId = conversationId.hashCode()
        val channelId = Tones.ensureChannel(context, ToneKind.MESSAGE)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val me = Person.Builder().setName("Kamu").build()
        val sender = Person.Builder().setName(title).build()
        val existing = manager.activeNotifications.firstOrNull { it.id == notificationId }?.notification
        val style = existing?.let { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(it) }
            ?: NotificationCompat.MessagingStyle(me)
        style.addMessage(text, System.currentTimeMillis(), sender)

        val notification = chatBuilder(context, channelId, conversationId, notificationId, title, text, style).build()
        runCatching { manager.notify(notificationId, notification) }
    }

    fun showCall(context: Context, data: Map<String, String>) {
        if (AppForeground.started) return
        val caller = savedName(context, data["caller_id"]) ?: data["caller"].orEmpty().ifBlank { "Seseorang" }
        val video = data["video"] == "true"
        val channelId = Tones.ensureChannel(context, ToneKind.CALL)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF22E5F0.toInt())
            .setContentTitle(if (video) "Panggilan video masuk" else "Panggilan suara masuk")
            .setContentText("$caller sedang memanggil kamu")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setAutoCancel(true)
            .setTimeoutAfter(30_000)
            .setContentIntent(openAppIntent(context))
            .build()
        // Dering diulang sampai notifikasi dibuka atau habis waktunya.
        notification.flags = notification.flags or Notification.FLAG_INSISTENT
        runCatching { manager.notify(ChatVersePush.CALL_NOTIFICATION_ID, notification) }
    }
}

/** Menerima balasan yang diketik langsung di notifikasi dan mengirimnya sebagai pesan teks. */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reply = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(IncomingNotifications.REPLY_KEY)
            ?.toString()?.trim().orEmpty()
        val conversationId = intent.getStringExtra(IncomingNotifications.EXTRA_CONVERSATION).orEmpty()
        val notificationId = intent.getIntExtra(IncomingNotifications.EXTRA_NOTIFICATION_ID, 0)
        if (reply.isEmpty() || conversationId.isBlank()) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val sent = try {
                withTimeoutOrNull(8000) { send(app, conversationId, reply) } ?: false
            } catch (_: Exception) {
                false
            }
            try {
                finish(app, conversationId, notificationId, reply, sent)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun send(context: Context, conversationId: String, text: String): Boolean {
        val token = PushSession.ensure(context) ?: return false
        val me = supabaseCall("/auth/v1/user", token)
        if (me.first !in 200..299) return false
        val myId = JSONObject(me.second).optString("id")
        if (myId.isBlank()) return false
        val body = JSONObject().put("conversation_id", conversationId).put("sender_id", myId)
            .put("message_type", "text").put("content", text)
        val result = supabaseCall("/rest/v1/messages?select=id", token, "POST", body, true)
        if (result.first !in 200..299) return false
        val messageId = org.json.JSONArray(result.second).optJSONObject(0)?.optString("id").orEmpty()
        if (messageId.isNotBlank()) {
            runCatching {
                supabaseCall(
                    "/functions/v1/send-chat-notification", token, "POST",
                    JSONObject().put("conversation_id", conversationId).put("message_id", messageId)
                )
            }
        }
        return true
    }

    private fun finish(context: Context, conversationId: String, notificationId: Int, text: String, sent: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val active = manager.activeNotifications.firstOrNull { it.id == notificationId }?.notification
        if (active != null) {
            val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(active)
            if (style != null) {
                if (sent) style.addMessage(text, System.currentTimeMillis(), null as Person?)
                val title = active.extras.getCharSequence(Notification.EXTRA_TITLE) ?: "Pesan"
                val last = active.extras.getCharSequence(Notification.EXTRA_TEXT) ?: ""
                val rebuilt = IncomingNotifications
                    .chatBuilder(context, active.channelId, conversationId, notificationId, title, if (sent) text else last, style)
                    .setOnlyAlertOnce(true)
                    .build()
                manager.notify(notificationId, rebuilt)
            } else if (sent) {
                manager.cancel(notificationId)
            }
        }
        if (!sent) {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(context, "Balasan gagal terkirim. Coba lagi.", Toast.LENGTH_LONG).show()
            }
        }
    }
}
