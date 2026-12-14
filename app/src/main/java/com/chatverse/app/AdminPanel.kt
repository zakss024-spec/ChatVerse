package com.chatverse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chatverse.app.ui.live.LiveApi
import com.chatverse.app.ui.live.LiveStream
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class Announcement(
    val id: String, val title: String, val body: String, val kind: String,
    val pinned: Boolean, val createdAt: String
)

data class AdminUser(
    val id: String, val username: String, val displayName: String,
    val createdAt: String, val isAdmin: Boolean, val messages: Long
)

internal object AdminApi {
    suspend fun isAdmin(token: String): Boolean = runCatching {
        val r = supabaseCall("/rest/v1/rpc/is_admin", token, "POST", JSONObject())
        r.first in 200..299 && r.second.trim() == "true"
    }.getOrDefault(false)

    suspend fun announcements(token: String, limit: Int = 30): List<Announcement> = runCatching {
        val r = supabaseCall(
            "/rest/v1/announcements?select=id,title,body,kind,pinned,created_at&order=pinned.desc,created_at.desc&limit=$limit", token
        )
        if (r.first !in 200..299) return@runCatching emptyList()
        val a = JSONArray(r.second)
        (0 until a.length()).map {
            val x = a.getJSONObject(it)
            Announcement(x.optString("id"), x.optString("title"), x.optString("body"), x.optString("kind"), x.optBoolean("pinned"), x.optString("created_at"))
        }
    }.getOrDefault(emptyList())

    suspend fun post(token: String, title: String, body: String, kind: String, pinned: Boolean): Boolean = runCatching {
        supabaseCall("/rest/v1/announcements", token, "POST",
            JSONObject().put("title", title).put("body", body).put("kind", kind).put("pinned", pinned)).first in 200..299
    }.getOrDefault(false)

    suspend fun setPinned(token: String, id: String, pinned: Boolean): Boolean = runCatching {
        supabaseCall("/rest/v1/announcements?id=eq.$id", token, "PATCH", JSONObject().put("pinned", pinned)).first in 200..299
    }.getOrDefault(false)

    suspend fun delete(token: String, id: String): Boolean = runCatching {
        supabaseCall("/rest/v1/announcements?id=eq.$id", token, "DELETE").first in 200..299
    }.getOrDefault(false)

    suspend fun overview(token: String): JSONObject? = runCatching {
        val r = supabaseCall("/rest/v1/rpc/admin_overview", token, "POST", JSONObject())
        if (r.first in 200..299) JSONObject(r.second) else null
    }.getOrNull()

    suspend fun users(token: String, search: String): List<AdminUser> = runCatching {
        val r = supabaseCall("/rest/v1/rpc/admin_list_users", token, "POST",
            JSONObject().put("p_search", search).put("p_limit", 100))
        if (r.first !in 200..299) return@runCatching emptyList()
        val a = JSONArray(r.second)
        (0 until a.length()).map {
            val x = a.getJSONObject(it)
            AdminUser(x.optString("id"), x.optString("username"), x.optString("display_name"),
                x.optString("created_at"), x.optBoolean("is_admin"), x.optLong("messages_sent"))
        }
    }.getOrDefault(emptyList())

    suspend fun setAdmin(token: String, username: String, make: Boolean): String? = runCatching {
        val r = supabaseCall("/rest/v1/rpc/admin_set_admin", token, "POST",
            JSONObject().put("p_username", username).put("p_make", make))
        if (r.first in 200..299) null
        else if (r.second.contains("last_admin")) "Admin terakhir tidak bisa dicabut."
        else "Gagal (${r.first})."
    }.getOrDefault("Gagal terhubung.")

    suspend fun endLive(token: String, id: String): Boolean = runCatching {
        supabaseCall("/rest/v1/rpc/admin_end_live", token, "POST", JSONObject().put("p_id", id)).first in 200..299
    }.getOrDefault(false)
}

private val Ink = Color(0xFF12100F)
private val PanelFill = Color(0xFF1C1A18)
private val Hairline = Color.White.copy(alpha = 0.09f)

fun shortDate(iso: String): String = runCatching {
    val t = java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault())
    val months = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    "${t.dayOfMonth} ${months[t.monthValue - 1]} %02d.%02d".format(t.hour, t.minute)
}.getOrDefault("")

@Composable
private fun KindTag(kind: String) {
    val (label, loud) = when (kind) {
        "penting" -> "PENTING" to true
        "update" -> "UPDATE" to false
        "perawatan" -> "PERAWATAN" to false
        else -> "INFO" to false
    }
    Text(
        label, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
        color = if (loud) Color(0xFF1A0E08) else Mint,
        modifier = Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (loud) Mint else Color.Transparent)
            .then(if (loud) Modifier else Modifier.border(1.dp, Mint.copy(alpha = 0.6f), RoundedCornerShape(4.dp)))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** Card shown at the top of the Updates tab. Opens the full list. */
@Composable
fun AnnouncementCard(accessToken: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("chatverse_ui", android.content.Context.MODE_PRIVATE) }
    var all by remember { mutableStateOf(listOf<Announcement>()) }
    var open by remember { mutableStateOf(false) }
    var seen by remember { mutableStateOf(prefs.getString("seen_announcement", "").orEmpty()) }
    LaunchedEffect(accessToken) { all = AdminApi.announcements(accessToken) }
    val latest = all.firstOrNull() ?: return
    val unseen = latest.id != seen
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PanelFill)
            .clickable { open = true }.height(androidx.compose.foundation.layout.IntrinsicSize.Min)
    ) {
        Box(Modifier.width(4.dp).fillMaxSize().background(if (unseen) Mint else Hairline))
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KindTag(latest.kind)
                Text(shortDate(latest.createdAt), color = Muted, fontSize = 11.sp)
            }
            Text(latest.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(latest.body, color = Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    if (open) {
        LaunchedEffect(Unit) {
            prefs.edit().putString("seen_announcement", latest.id).apply()
            seen = latest.id
        }
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Column(Modifier.fillMaxSize().background(Ink).statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Pengumuman", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { open = false }) { Text("Tutup", color = Muted) }
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(all, key = { it.id }) { a ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PanelFill).padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KindTag(a.kind)
                                if (a.pinned) Text("Disematkan", color = Muted, fontSize = 11.sp)
                                Spacer(Modifier.weight(1f))
                                Text(shortDate(a.createdAt), color = Muted, fontSize = 11.sp)
                            }
                            Text(a.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(a.body, color = Color(0xFFD9D2C8), fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun fieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedBorderColor = Mint, unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
    focusedLabelColor = Mint, unfocusedLabelColor = Muted, cursorColor = Mint
)

@Composable
fun AdminPanelDialog(accessToken: String, onClose: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("Ringkasan", "Pengumuman", "Pengguna", "Live")
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Ink).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Panel admin", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Hanya terlihat oleh admin ChatVerse", color = Muted, fontSize = 12.sp)
                }
                TextButton(onClick = onClose) { Text("Tutup", color = Muted) }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                tabs.forEachIndexed { i, label ->
                    Column(Modifier.weight(1f).clickable { tab = i }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = if (tab == i) Color.White else Muted, fontSize = 13.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.width(28.dp).height(2.dp).background(if (tab == i) Mint else Color.Transparent))
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
            when (tab) {
                0 -> OverviewTab(accessToken)
                1 -> AnnouncementsTab(accessToken)
                2 -> UsersTab(accessToken)
                else -> LiveTab(accessToken)
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(PanelFill).padding(16.dp)) {
        Text(value, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"))
        Text(label, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun OverviewTab(token: String) {
    var data by remember { mutableStateOf<JSONObject?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(token) { data = AdminApi.overview(token); failed = data == null }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val d = data
        if (d == null) { Text(if (failed) "Statistik gagal dimuat." else "Memuat...", color = Muted); return@Column }
        fun v(k: String) = d.optLong(k).toString()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Pengguna", v("users_total"), Modifier.weight(1f))
            Stat("Baru hari ini", v("users_today"), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Pesan hari ini", v("messages_today"), Modifier.weight(1f))
            Stat("Pesan total", v("messages_total"), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Status aktif", v("stories_active"), Modifier.weight(1f))
            Stat("Sedang live", v("lives_active"), Modifier.weight(1f))
        }
        Text("${v("users_7d")} pengguna baru dalam 7 hari terakhir.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun AnnouncementsTab(token: String) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf(listOf<Announcement>()) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("info") }
    var pinned by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Announcement?>(null) }
    fun reload() { scope.launch { list = AdminApi.announcements(token, 50) } }
    LaunchedEffect(token) { reload() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pengumuman baru", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(title, { title = it.take(80) }, label = { Text("Judul") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = fieldColors())
                OutlinedTextField(body, { body = it.take(1000) }, label = { Text("Isi pengumuman") }, minLines = 3,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = fieldColors())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("info" to "Info", "update" to "Update", "perawatan" to "Perawatan", "penting" to "Penting").forEach { (k, label) ->
                        Text(
                            label, color = if (kind == k) Color(0xFF1A0E08) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(if (kind == k) Mint else Color.White.copy(alpha = 0.08f))
                                .clickable { kind = k }.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Sematkan di atas", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
                if (note.isNotBlank()) Text(note, color = Mint, fontSize = 12.sp)
                Button(
                    onClick = {
                        if (title.isBlank() || body.isBlank()) { note = "Judul dan isi wajib diisi."; return@Button }
                        busy = true
                        scope.launch {
                            val ok = AdminApi.post(token, title.trim(), body.trim(), kind, pinned)
                            busy = false
                            if (ok) { title = ""; body = ""; pinned = false; kind = "info"; note = "Terkirim. Pengguna melihatnya di tab Updates."; reload() }
                            else note = "Gagal mengirim. Cek koneksi atau hak admin."
                        }
                    },
                    enabled = !busy, modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Mengirim..." else "Kirim pengumuman") }
                Spacer(Modifier.height(6.dp))
                Text("Riwayat", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (list.isEmpty()) Text("Belum ada pengumuman.", color = Muted, fontSize = 13.sp)
            }
        }
        items(list, key = { it.id }) { a ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PanelFill).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KindTag(a.kind)
                    if (a.pinned) Text("Disematkan", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text(shortDate(a.createdAt), color = Muted, fontSize = 11.sp)
                }
                Text(a.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(a.body, color = Muted, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { scope.launch { AdminApi.setPinned(token, a.id, !a.pinned); reload() } }) { Text(if (a.pinned) "Lepas sematan" else "Sematkan") }
                    TextButton(onClick = { deleting = a }) { Text("Hapus", color = Color(0xFFFF8A80)) }
                }
            }
        }
    }
    deleting?.let { a ->
        AlertDialog(
            onDismissRequest = { deleting = null }, containerColor = Color(0xFF1E1B19),
            title = { Text("Hapus pengumuman?", color = Color.White) },
            text = { Text("\"${a.title}\" akan hilang dari semua pengguna.", color = Muted) },
            confirmButton = { Button(onClick = { deleting = null; scope.launch { AdminApi.delete(token, a.id); reload() } }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal", color = Muted) } }
        )
    }
}

@Composable
private fun UsersTab(token: String) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var users by remember { mutableStateOf(listOf<AdminUser>()) }
    var target by remember { mutableStateOf<AdminUser?>(null) }
    var note by remember { mutableStateOf("") }
    fun load() { scope.launch { users = AdminApi.users(token, query.trim()) } }
    LaunchedEffect(query) { kotlinx.coroutines.delay(250); load() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(query, { query = it.take(30) }, label = { Text("Cari username atau nama") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = fieldColors())
        if (note.isNotBlank()) Text(note, color = Mint, fontSize = 12.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(users, key = { it.id }) { u ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PanelFill).clickable { target = u }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(u.displayName.ifBlank { u.username }, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            if (u.isAdmin) Text("ADMIN", color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                        Text("@${u.username} · gabung ${shortDate(u.createdAt).substringBeforeLast(' ')}", color = Muted, fontSize = 12.sp)
                    }
                    Text("${u.messages} pesan", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
    target?.let { u ->
        AlertDialog(
            onDismissRequest = { target = null }, containerColor = Color(0xFF1E1B19),
            title = { Text("@${u.username}", color = Color.White) },
            text = { Text(if (u.isAdmin) "Akun ini admin. Cabut akses admin?" else "Jadikan akun ini admin? Admin bisa mengirim pengumuman dan mengelola admin lain.", color = Muted) },
            confirmButton = {
                Button(onClick = {
                    target = null
                    scope.launch { note = AdminApi.setAdmin(token, u.username, !u.isAdmin) ?: "Tersimpan."; load() }
                }) { Text(if (u.isAdmin) "Cabut admin" else "Jadikan admin") }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text("Batal", color = Muted) } }
        )
    }
}

@Composable
private fun LiveTab(token: String) {
    val scope = rememberCoroutineScope()
    var lives by remember { mutableStateOf(listOf<LiveStream>()) }
    fun load() { scope.launch { lives = LiveApi.listActive(token) } }
    LaunchedEffect(token) { load() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (lives.isEmpty()) Text("Tidak ada live yang sedang berjalan.", color = Muted, fontSize = 14.sp)
        lives.forEach { s ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PanelFill).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.hostName, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(s.title.ifBlank { "Tanpa judul" }, color = Muted, fontSize = 13.sp)
                }
                TextButton(onClick = { scope.launch { AdminApi.endLive(token, s.id); load() } }) { Text("Akhiri", color = Color(0xFFFF8A80)) }
            }
        }
        TextButton(onClick = { load() }) { Text("Muat ulang") }
    }
}
