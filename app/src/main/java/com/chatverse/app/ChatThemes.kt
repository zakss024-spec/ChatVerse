package com.chatverse.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** A chat theme = accent colour + app background + an optional chat wallpaper. */
internal class ChatTheme(
    val id: String,
    val name: String,
    val accent: Color,
    val background: Color,
    val wallpaperTop: Color?,
    val wallpaperBottom: Color?,
    val light: Boolean = false,
    val bubble: Color? = null,
    val onBubble: Color? = null,
)

internal object ChatThemes {
    val all = listOf(
        ChatTheme("neon", "Neon Night", Color(0xFF22E5F0), Color(0xFF0A0C12), null, null),
        ChatTheme("hutan", "Hutan", Color(0xFF3DDC97), Color(0xFF08110E), Color(0xFF0B1A15), Color(0xFF07100D)),
        ChatTheme("senja", "Senja", Color(0xFFFF8A3D), Color(0xFF120D0A), Color(0xFF2A160D), Color(0xFF130C09)),
        ChatTheme("laut", "Laut", Color(0xFF3A9BFF), Color(0xFF080F1C), Color(0xFF0E2340), Color(0xFF08111F)),
        ChatTheme("ungu", "Malam Ungu", Color(0xFFA78BFA), Color(0xFF0F0B1A), Color(0xFF1E1438), Color(0xFF0E0A19)),
        ChatTheme("mawar", "Mawar", Color(0xFFFF5DA2), Color(0xFF150A10), Color(0xFF2E1020), Color(0xFF140910)),
        ChatTheme("terang", "Terang", Color(0xFF00A884), Color(0xFFF2F2F7), Color(0xFFEFEAE2), Color(0xFFEFEAE2),
            light = true, bubble = Color(0xFFD9FDD3), onBubble = Color(0xFF111B21)),
        ChatTheme("arang", "Arang", Color(0xFFF5F5F5), Color(0xFF000000), Color(0xFF16181C), Color(0xFF050506)),
    )

    var currentId by mutableStateOf("neon")
        private set
    val current: ChatTheme get() = all.firstOrNull { it.id == currentId } ?: all[0]

    fun load(context: Context) {
        currentId = context.getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE).getString("chat_theme_id", "neon") ?: "neon"
        Light.on = current.light && !LiquidGlassState.enabled
    }

    /** Colour of your own bubbles: the theme's own, else the accent. */
    val ownBubble: Color get() = current.bubble ?: AccentThemeState.accent
    val onOwn: Color get() = current.onBubble ?: AccentThemeState.onAccent
    val peerBubble: Color get() = if (Light.on) Color.White else CV.surfaceHigh

    fun apply(context: Context, theme: ChatTheme) {
        currentId = theme.id
        Light.on = theme.light
        AccentThemeState.accent = theme.accent
        AppearanceState.background = theme.background
        context.getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE).edit()
            .putString("chat_theme_id", theme.id)
            .putString("accent_hex", "#%06X".format(0xFFFFFF and theme.accent.toArgb()))
            .putString("background_hex", "#%06X".format(0xFFFFFF and theme.background.toArgb()))
            .apply()
    }
}

/** Paints the active theme's wallpaper (a soft vertical wash plus a faint dot grid) behind a chat. */
internal fun Modifier.chatWallpaper(): Modifier = this.drawBehind {
    val t = ChatThemes.current
    val top = t.wallpaperTop ?: return@drawBehind
    val bottom = t.wallpaperBottom ?: return@drawBehind
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
    val step = 26.dp.toPx()
    val dot = Color.White.copy(alpha = 0.035f)
    var y = step / 2
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) step / 2 else step
        while (x < size.width) {
            drawCircle(dot, radius = 1.2.dp.toPx(), center = Offset(x, y))
            x += step
        }
        y += step
        row++
    }
}

@Composable
private fun SampleChat(theme: ChatTheme, modifier: Modifier = Modifier, large: Boolean = false) {
    val shape = RoundedCornerShape(if (large) 18.dp else 8.dp)
    Box(
        modifier.clip(RoundedCornerShape(if (large) 0.dp else 14.dp))
            .background(
                if (theme.wallpaperTop != null) Brush.verticalGradient(listOf(theme.wallpaperTop, theme.wallpaperBottom!!))
                else Brush.verticalGradient(listOf(theme.background, theme.background))
            )
    ) {
        Column(Modifier.fillMaxSize().padding(if (large) 20.dp else 8.dp), verticalArrangement = Arrangement.spacedBy(if (large) 14.dp else 6.dp)) {
            Box(
                Modifier.clip(shape).background(Color(0xFF1E2433)).padding(horizontal = if (large) 14.dp else 0.dp, vertical = if (large) 10.dp else 0.dp)
                    .then(if (large) Modifier else Modifier.width(48.dp).height(12.dp))
            ) { if (large) Text("Gesek ke kiri atau kanan untuk melihat tema lainnya.", color = Color.White, fontSize = 15.sp) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier.clip(shape).background(theme.accent)
                        .padding(horizontal = if (large) 14.dp else 0.dp, vertical = if (large) 10.dp else 0.dp)
                        .then(if (large) Modifier else Modifier.width(56.dp).height(12.dp))
                ) {
                    if (large) {
                        val on = if ((theme.accent.red * 0.2126f + theme.accent.green * 0.7152f + theme.accent.blue * 0.0722f) > 0.52f) Color(0xFF0A0C12) else Color.White
                        Text("Ini akan mengganti tema chat. Hanya kamu yang melihatnya.", color = on, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

/** Full-screen theme picker with a live preview. */
@Composable
internal fun ChatThemeDialog(onClose: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var preview by remember { mutableStateOf<ChatTheme?>(null) }
    Dialog(onDismissRequest = { if (preview != null) preview = null else onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(CV.bg)) {
            val pv = preview
            if (pv == null) {
                Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onClose) { Text("Tutup", color = Mint) }
                        Spacer(Modifier.weight(1f))
                        Text("Tema chat", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, fontFamily = DisplayFont)
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(64.dp))
                    }
                    Text("Warna chat dan wallpaper akan berubah.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ChatThemes.all) { theme ->
                            val selected = theme.id == ChatThemes.currentId
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { preview = theme }) {
                                SampleChat(
                                    theme,
                                    Modifier.fillMaxWidth().aspectRatio(0.62f)
                                        .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else CV.border, RoundedCornerShape(14.dp))
                                )
                                Text(theme.name, color = if (selected) Color.White else Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { preview = null }) { Text("Batal", color = Muted) }
                        Spacer(Modifier.weight(1f))
                        Text("Pratinjau ${pv.name}", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.clip(RoundedCornerShape(20.dp)).background(pv.accent)
                                .clickable { ChatThemes.apply(context, pv); preview = null }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            val on = if ((pv.accent.red * 0.2126f + pv.accent.green * 0.7152f + pv.accent.blue * 0.0722f) > 0.52f) Color(0xFF0A0C12) else Color.White
                            Text("Atur", color = on, fontWeight = FontWeight.Bold)
                        }
                    }
                    SampleChat(pv, Modifier.weight(1f).fillMaxWidth(), large = true)
                }
            }
        }
    }
}
