package com.chatverse.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chatverse.app.ui.call.CallApi
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * One person as the current user sees them. Until the person is saved as a contact the only
 * thing shown is their ID number (62001, 62002, ...). After saving, the name the user chose is shown.
 */
internal data class PersonLabel(
    val id: String,
    val number: Long,
    val contactName: String,
    val avatarUrl: String = "",
    val bio: String = ""
) {
    val saved: Boolean get() = contactName.isNotBlank()
    /** Custom contact name when saved, otherwise the ID number. */
    val title: String get() = if (saved) contactName else number.toString()
}

internal object ContactApi {
    private fun parse(row: JSONObject) = PersonLabel(
        id = row.optString("id"),
        number = row.optLong("user_number"),
        contactName = row.optString("contact_name").let { if (it == "null") "" else it },
        avatarUrl = row.optString("avatar_url").let { if (it == "null") "" else it },
        bio = row.optString("bio").let { if (it == "null") "" else it }
    )

    /** Labels for many users at once (one request). */
    suspend fun labels(token: String, ids: Collection<String>): Map<String, PersonLabel> {
        val clean = ids.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return emptyMap()
        return runCatching {
            val r = supabaseCall("/rest/v1/rpc/profile_labels", token, "POST", JSONObject().put("p_ids", JSONArray(clean)))
            if (r.first !in 200..299) return emptyMap()
            val a = JSONArray(r.second)
            (0 until a.length()).map { parse(a.getJSONObject(it)) }.associateBy { it.id }
        }.getOrDefault(emptyMap())
    }

    /** Label plus bio for the profile screen. */
    suspend fun profile(token: String, id: String): PersonLabel? {
        val base = labels(token, listOf(id))[id] ?: return null
        val bio = runCatching {
            val r = supabaseCall("/rest/v1/profiles?id=eq.$id&select=bio", token)
            if (r.first in 200..299) JSONArray(r.second).optJSONObject(0)?.optString("bio").orEmpty() else ""
        }.getOrDefault("")
        return base.copy(bio = if (bio == "null") "" else bio)
    }

    /**
     * Search by exact ID number (digits) or, otherwise, by the custom name of people already saved.
     * Usernames are deliberately not searchable.
     */
    suspend fun search(token: String, myId: String, query: String): List<PersonLabel> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return runCatching {
            if (q.all { it.isDigit() } && q.length <= 12) {
                val r = supabaseCall("/rest/v1/profiles?user_number=eq.$q&select=id", token)
                if (r.first !in 200..299) return emptyList()
                val id = JSONArray(r.second).optJSONObject(0)?.optString("id").orEmpty()
                if (id.isBlank() || id == myId) emptyList() else listOfNotNull(labels(token, listOf(id))[id])
            } else {
                val enc = URLEncoder.encode(q, "UTF-8")
                val r = supabaseCall("/rest/v1/contacts?contact_name=ilike.*$enc*&select=contact_id&limit=20", token)
                if (r.first !in 200..299) return emptyList()
                val a = JSONArray(r.second)
                val ids = (0 until a.length()).map { a.getJSONObject(it).optString("contact_id") }
                labels(token, ids).values.toList()
            }
        }.getOrDefault(emptyList())
    }

    /** All saved contacts, for people pickers. */
    suspend fun saved(token: String): List<PersonLabel> = runCatching {
        val r = supabaseCall("/rest/v1/contacts?select=contact_id&order=contact_name.asc&limit=200", token)
        if (r.first !in 200..299) return emptyList()
        val a = JSONArray(r.second)
        labels(token, (0 until a.length()).map { a.getJSONObject(it).optString("contact_id") }).values.sortedBy { it.title.lowercase() }
    }.getOrDefault(emptyList())

    suspend fun save(token: String, myId: String, contactId: String, name: String): Boolean = runCatching {
        val body = JSONObject().put("owner_id", myId).put("contact_id", contactId).put("contact_name", name.trim().take(40))
        supabaseCall("/rest/v1/contacts", token, "UPSERT", body).first in 200..299
    }.getOrDefault(false)

    suspend fun remove(token: String, myId: String, contactId: String): Boolean = runCatching {
        supabaseCall("/rest/v1/contacts?owner_id=eq.$myId&contact_id=eq.$contactId", token, "DELETE").first in 200..299
    }.getOrDefault(false)
}

/** Profile of another user: ID number, bio, save / rename / remove as contact, and a message shortcut. */
@Composable
internal fun PersonProfileDialog(
    accessToken: String,
    userId: String,
    onClose: () -> Unit,
    onChanged: (PersonLabel?) -> Unit = {},
    onMessage: ((PersonLabel) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    var person by remember { mutableStateOf<PersonLabel?>(null) }
    var myId by remember { mutableStateOf("") }
    var loadFailed by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(userId) {
        myId = CallApi.myId(accessToken).orEmpty()
        val p = ContactApi.profile(accessToken, userId)
        person = p
        loadFailed = p == null
    }

    val p = person
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = CV.surface,
        titleContentColor = CV.text,
        textContentColor = CV.text,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarCircle(p?.avatarUrl.orEmpty(), p?.title ?: "?", 56.dp)
                Column {
                    Text(p?.title ?: "Memuat...", fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFont, maxLines = 1)
                    if (p != null) Text(
                        if (p.saved) "ID ${p.number}" else "ID ${p.number} · belum disimpan",
                        color = Muted, fontSize = 13.sp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (loadFailed) Text("Profil tidak dapat dimuat. Periksa koneksi.", color = Color(0xFFFF8FA3), fontSize = 13.sp)
                if (p != null && p.bio.isNotBlank()) Text(p.bio, color = Muted, fontSize = 14.sp)
                if (p != null && p.id == myId) Text("Ini akunmu sendiri.", color = Muted, fontSize = 13.sp)
                if (p != null && p.id != myId) {
                    if (editing || !p.saved) {
                        Text(
                            if (p.saved) "Ubah nama kontak" else "Simpan sebagai kontak supaya namanya tampil. Orang yang belum disimpan hanya terlihat sebagai nomor ID.",
                            color = Muted, fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = nameDraft, onValueChange = { nameDraft = it.take(40) },
                            label = { Text("Nama kontak") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                    if (p.saved) Text("Kontak tersimpan juga bisa menonton livestream-mu.", color = Muted, fontSize = 12.sp)
                }
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF8FA3), fontSize = 12.sp)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (p != null && p.id != myId) {
                    if (editing || !p.saved) {
                        TextButton(enabled = !busy && nameDraft.isNotBlank(), onClick = {
                            busy = true; error = ""
                            scope.launch {
                                val ok = ContactApi.save(accessToken, myId, p.id, nameDraft)
                                busy = false
                                if (ok) {
                                    val updated = p.copy(contactName = nameDraft.trim())
                                    person = updated; editing = false; onChanged(updated)
                                } else error = "Gagal menyimpan. Coba lagi."
                            }
                        }) { Text(if (p.saved) "Simpan nama" else "Simpan kontak", color = Mint, fontWeight = FontWeight.Bold) }
                    } else {
                        if (onMessage != null) TextButton(onClick = { onMessage(p); onClose() }) { Text("Kirim pesan", color = Mint, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (p != null && p.id != myId && p.saved && !editing) {
                    TextButton(onClick = { nameDraft = p.contactName; editing = true }) { Text("Ubah nama", color = Muted) }
                    TextButton(enabled = !busy, onClick = {
                        busy = true; error = ""
                        scope.launch {
                            val ok = ContactApi.remove(accessToken, myId, p.id)
                            busy = false
                            if (ok) { val updated = p.copy(contactName = ""); person = updated; onChanged(updated) }
                            else error = "Gagal menghapus kontak."
                        }
                    }) { Text("Hapus", color = Color(0xFFFF8FA3)) }
                }
                TextButton(onClick = onClose) { Text("Tutup", color = Muted) }
            }
        }
    )
    LaunchedEffect(p?.id, p?.saved) { if (p != null && !p.saved && nameDraft.isBlank()) nameDraft = "" }
}
