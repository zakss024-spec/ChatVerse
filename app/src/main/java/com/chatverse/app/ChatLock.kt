package com.chatverse.app

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Kunci per chat: chat terkunci minta sidik jari atau PIN HP tiap kali dibuka. Disimpan di HP ini saja. */
internal object ChatLocks {
    private const val PREFS = "chatverse_chat_locks"
    private val locked = mutableStateListOf<String>()
    private val unlocked = mutableStateListOf<String>()

    fun load(context: Context) {
        locked.clear()
        locked.addAll(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet("ids", emptySet()).orEmpty())
    }

    fun isLocked(id: String) = id in locked

    fun needsUnlock(id: String) = id in locked && id !in unlocked

    fun markUnlocked(id: String) { if (id !in unlocked) unlocked.add(id) }

    fun relock(id: String) { unlocked.remove(id) }

    fun set(context: Context, id: String, on: Boolean) {
        if (on && id !in locked) locked.add(id)
        if (!on) { locked.remove(id); unlocked.remove(id) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet("ids", locked.toSet()).apply()
    }
}

/** Layar pengganti chat sampai pemilik membuktikan dirinya lewat sidik jari atau PIN. */
@Composable
internal fun ChatLockGate(conversationId: String, title: String, onBack: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(conversationId) { onDispose { ChatLocks.relock(conversationId) } }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Chat dengan $title dikunci", fontSize = 18.sp)
        Text("Buka dengan sidik jari atau PIN HP.", fontSize = 13.sp, color = Color(0xFF8A94AD), modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
        TextButton(onClick = {
            AppLock.authenticate(context, "Buka chat terkunci") { ChatLocks.markUnlocked(conversationId) }
        }) { Text("Buka kunci") }
        TextButton(onClick = onBack) { Text("Kembali") }
    }
}
