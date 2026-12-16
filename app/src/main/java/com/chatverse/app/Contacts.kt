package com.chatverse.app

import androidx.compose.foundation.background
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chatverse.app.ui.nav.GlassBackdrop
import com.chatverse.app.ui.nav.glassSource
import com.chatverse.app.ui.nav.glassSurface
import com.chatverse.app.ui.nav.rememberGlassBackdrop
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

private fun profileHue(seed: String): Color {
    val h = ((seed.hashCode() and 0x7fffffff) % 360).toFloat()
    return Color.hsv(h, 0.55f, 0.90f)
}

/** Round liquid-glass action button with a caption, drawn over the profile's blurred photo. */
@Composable
internal fun GlassCircleButton(
    icon: ImageVector,
    label: String,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Color.White.copy(alpha = 0.16f),
    iconTint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(58.dp).glassSurface(
                shape = CircleShape, backdrop = backdrop, blurRadius = 14.dp,
                tint = tint, lens = 0.5f, dispersion = 0.6f
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = if (enabled) iconTint else iconTint.copy(alpha = 0.4f), modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(label, color = Color.White.copy(alpha = if (enabled) 0.95f else 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/**
 * Profile of another user, full screen: blurred photo backdrop, large avatar with a slowly
 * turning ring, liquid-glass action buttons, and cards for bio and contact details.
 */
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
    var copied by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        myId = CallApi.myId(accessToken).orEmpty()
        val p = ContactApi.profile(accessToken, userId)
        person = p
        loadFailed = p == null
        if (p != null && p.avatarUrl.isNotBlank()) photo = loadAvatarBitmap(p.avatarUrl)
    }
    LaunchedEffect(Unit) { shown = true }
    LaunchedEffect(copied) { if (copied) { kotlinx.coroutines.delay(1600); copied = false } }

    val p = person
    val isMe = p != null && p.id == myId
    val hue = profileHue(p?.id ?: userId)
    val backdrop = rememberGlassBackdrop()
    val appear by animateFloatAsState(if (shown) 1f else 0f, tween(520), label = "profileAppear")
    val ringTurn by rememberInfiniteTransition(label = "ring").animateFloat(
        0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "ringTurn"
    )
    val clipboard = LocalClipboardManager.current

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(CV.bg)) {
            // Backdrop that the glass buttons refract: blurred photo (or a tint of the person's colour).
            Box(Modifier.fillMaxWidth().height(440.dp).clipToBounds().glassSource(backdrop)) {
                val bmp = photo
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().blur(38.dp, BlurredEdgeTreatment.Unbounded)
                    )
                } else {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.radialGradient(listOf(hue.copy(alpha = 0.55f), Color(0xFF0A0C12)), radius = 900f)
                        )
                    )
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.30f),
                            0.72f to Color.Black.copy(alpha = 0.50f),
                            1f to CV.bg
                        )
                    )
                )
            }

            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).glassSurface(CircleShape, backdrop, blurRadius = 12.dp, tint = Color.White.copy(alpha = 0.14f), lens = 0.4f)
                            .clip(CircleShape).clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(18.dp)) }
                }

                Column(
                    Modifier.fillMaxWidth().graphicsLayer { alpha = appear; translationY = (1f - appear) * 24.dp.toPx() },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.size(150.dp).graphicsLayer { scaleX = 0.88f + 0.12f * appear; scaleY = 0.88f + 0.12f * appear }, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            rotate(ringTurn) {
                                drawCircle(
                                    brush = Brush.sweepGradient(listOf(hue, Color.White.copy(alpha = 0.9f), hue.copy(alpha = 0.15f), hue)),
                                    radius = size.minDimension / 2f - 2.dp.toPx(),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }
                        AvatarCircle(p?.avatarUrl.orEmpty(), p?.title ?: "?", 130.dp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        p?.title ?: "Memuat...", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                        fontFamily = DisplayFont, maxLines = 1, modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    if (p != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "ID ${p.number}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.glassSurface(RoundedCornerShape(50), backdrop, blurRadius = 10.dp, tint = Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                            Text(
                                when { isMe -> "Akunmu"; p.saved -> "Kontak tersimpan"; else -> "Belum disimpan" },
                                color = if (p.saved || isMe) Mint else Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.glassSurface(RoundedCornerShape(50), backdrop, blurRadius = 10.dp, tint = Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    if (p != null) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            if (!isMe && onMessage != null) GlassCircleButton(Icons.Rounded.ChatBubble, "Pesan", backdrop, iconTint = Mint) { onMessage(p); onClose() }
                            GlassCircleButton(Icons.Rounded.ContentCopy, if (copied) "Tersalin" else "Salin ID", backdrop) {
                                clipboard.setText(AnnotatedString(p.number.toString())); copied = true
                            }
                            if (!isMe) GlassCircleButton(
                                if (p.saved) Icons.Rounded.Edit else Icons.Rounded.PersonAdd,
                                if (p.saved) "Ubah nama" else "Simpan", backdrop
                            ) { nameDraft = p.contactName; editing = true }
                            if (!isMe && p.saved) GlassCircleButton(
                                Icons.Rounded.Delete, "Hapus", backdrop, enabled = !busy,
                                tint = Color(0xFFFF5470).copy(alpha = 0.22f), iconTint = Color(0xFFFF8FA3)
                            ) {
                                busy = true; error = ""
                                scope.launch {
                                    val ok = ContactApi.remove(accessToken, myId, p.id)
                                    busy = false
                                    if (ok) { val updated = p.copy(contactName = ""); person = updated; editing = false; onChanged(updated) }
                                    else error = "Gagal menghapus kontak."
                                }
                            }
                        }
                    }
                }

                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 22.dp)
                        .graphicsLayer { alpha = appear; translationY = (1f - appear) * 48.dp.toPx() },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (loadFailed) ProfileCard("Gagal memuat") {
                        Text("Profil tidak dapat dimuat. Periksa koneksi.", color = Color(0xFFFF8FA3), fontSize = 14.sp)
                    }
                    if (p != null && (editing || (!p.saved && !isMe))) {
                        ProfileCard(if (p.saved) "Ubah nama kontak" else "Simpan sebagai kontak") {
                            if (!p.saved) Text(
                                "Orang yang belum disimpan hanya terlihat sebagai nomor ID. Beri nama supaya mudah dikenali.",
                                color = CV.muted, fontSize = 13.sp
                            )
                            OutlinedTextField(
                                value = nameDraft, onValueChange = { nameDraft = it.take(40) },
                                label = { Text("Nama kontak") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    enabled = !busy && nameDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = CV.onPrimary),
                                    shape = RoundedCornerShape(50),
                                    onClick = {
                                        busy = true; error = ""
                                        scope.launch {
                                            val ok = ContactApi.save(accessToken, myId, p.id, nameDraft)
                                            busy = false
                                            if (ok) {
                                                val updated = p.copy(contactName = nameDraft.trim())
                                                person = updated; editing = false; onChanged(updated)
                                            } else error = "Gagal menyimpan. Coba lagi."
                                        }
                                    }
                                ) { Text(if (p.saved) "Simpan nama" else "Simpan kontak", fontWeight = FontWeight.Bold) }
                                if (editing) TextButton(onClick = { editing = false; error = "" }) { Text("Batal", color = CV.muted) }
                            }
                        }
                    }
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF8FA3), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
                    if (p != null) {
                        ProfileCard("Tentang") {
                            Text(
                                if (p.bio.isNotBlank()) p.bio else "Belum ada bio.",
                                color = if (p.bio.isNotBlank()) CV.text else CV.muted, fontSize = 15.sp, lineHeight = 21.sp
                            )
                        }
                        ProfileCard("Info") {
                            ProfileRow("ID", p.number.toString())
                            ProfileRow("Status", if (isMe) "Akunmu sendiri" else if (p.saved) "Tersimpan di kontakmu" else "Belum jadi kontak")
                            if (!isMe && p.saved) Text("Kontak tersimpan juga bisa menonton livestream-mu.", color = CV.muted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CV.surface)
            .border(1.dp, CV.border, RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title.uppercase(), color = CV.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        content()
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = CV.muted, fontSize = 14.sp, modifier = Modifier.width(76.dp))
        Text(value, color = CV.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
