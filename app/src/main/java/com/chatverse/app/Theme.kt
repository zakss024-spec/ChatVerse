package com.chatverse.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * ChatVerse design tokens ("Neon Night"): near-black blue base, flat cyan primary and magenta secondary.
 * Contrast (WCAG): text on bg 16:1, muted on bg 6:1, onPrimary on primary 11:1, white on magenta 4.6:1.
 */
internal object Light {
    var on by androidx.compose.runtime.mutableStateOf(false)
}

/** Main text/icon ink: white on the dark theme, near-black on the light one. */
internal val Ink: Color get() = if (Light.on) Color(0xFF111B21) else Color.White

internal object CV {
    val bg get() = if (Light.on) Color(0xFFF2F2F7) else Color(0xFF0A0C12)
    val surface get() = if (Light.on) Color(0xFFFFFFFF) else Color(0xFF121620)
    val surfaceHigh get() = if (Light.on) Color(0xFFE9EBF0) else Color(0xFF1A2030)
    val border get() = if (Light.on) Color(0xFFD8DBE2) else Color(0xFF262D40)
    val primary = Color(0xFF22E5F0)
    val onPrimary = Color(0xFF021417)
    val secondary = Color(0xFFFF2E97)
    val accent = Color(0xFFB6FF3B)
    val text get() = if (Light.on) Color(0xFF111B21) else Color(0xFFEAF0FA)
    val muted get() = if (Light.on) Color(0xFF667085) else Color(0xFF8A94AD)
    val success = Color(0xFF3DDC97)
    val danger = Color(0xFFFF5470)

    // spacing / radius scale
    const val RadiusSmall = 10
    const val RadiusMedium = 16
    const val RadiusLarge = 24
}

internal val DisplayFont = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
    Font(R.font.space_grotesk_bold, FontWeight.SemiBold)
)
internal val BodyFont = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold)
)

/** Space Grotesk for headings, Inter for everything else. */
internal fun chatVerseTypography(): Typography {
    val d = TextStyle(fontFamily = DisplayFont)
    val b = TextStyle(fontFamily = BodyFont)
    return Typography(
        displayLarge = d.copy(fontWeight = FontWeight.Bold, fontSize = 48.sp),
        displayMedium = d.copy(fontWeight = FontWeight.Bold, fontSize = 38.sp),
        displaySmall = d.copy(fontWeight = FontWeight.Bold, fontSize = 30.sp),
        headlineLarge = d.copy(fontWeight = FontWeight.Bold, fontSize = 28.sp),
        headlineMedium = d.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
        headlineSmall = d.copy(fontWeight = FontWeight.Medium, fontSize = 20.sp),
        titleLarge = d.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        titleMedium = d.copy(fontWeight = FontWeight.Medium, fontSize = 16.sp),
        titleSmall = d.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
        bodyLarge = b.copy(fontSize = 16.sp),
        bodyMedium = b.copy(fontSize = 14.sp),
        bodySmall = b.copy(fontSize = 12.sp),
        labelLarge = b.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        labelMedium = b.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp),
        labelSmall = b.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp)
    )
}
