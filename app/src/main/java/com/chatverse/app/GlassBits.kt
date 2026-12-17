package com.chatverse.app

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.chatverse.app.ui.nav.glassSurface

private val GlassRim = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.05f), Color(0xFF9FE8FF).copy(alpha = 0.20f))
)

/** Round glass button used in chat headers (blurs and bends whatever scrolls behind it). */
@Composable
internal fun GlassIconButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 38.dp,
    iconTint: Color = Ink,
    onClick: () -> Unit
) {
    Box(
        modifier.size(size)
            .clip(CircleShape)
            .glassSurface(shape = CircleShape, blurRadius = 16.dp, tint = Color(0xFF1C1C1E).copy(alpha = 0.55f), saturation = 1.4f, lens = 0.45f, dispersion = 0.5f)
            .border(1.dp, GlassRim, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = iconTint, modifier = Modifier.size(size * 0.52f))
    }
}

/** Glass capsule that holds a row of icon buttons. */
@Composable
internal fun GlassCapsule(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.clip(shape)
            .glassSurface(shape = shape, blurRadius = 16.dp, tint = Color(0xFF1C1C1E).copy(alpha = 0.55f), saturation = 1.4f, lens = 0.45f, dispersion = 0.5f)
            .border(1.dp, GlassRim, shape),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
internal fun GlassCapsuleIcon(icon: ImageVector, description: String, tint: Color = Ink, onClick: () -> Unit) {
    Box(Modifier.size(width = 38.dp, height = 38.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}
