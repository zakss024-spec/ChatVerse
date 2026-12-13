package com.chatverse.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawOutline
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chatverse.app.ui.nav.glassSurface

/**
 * ChatVerse buttons. They shadow the stock Material buttons inside this package (the explicit
 * Material imports were removed), so every screen gets the same glass-edged look: a translucent
 * body, a thin lit rim that is brighter towards the light source, and a springy press.
 * In Liquid Glass mode the body samples and refracts what is behind it; in standard mode it is a
 * flat, slightly translucent fill with the same rim.
 */
class GlassButtonColors(
    val container: Color,
    val content: Color,
    val disabledContainer: Color,
    val disabledContent: Color
)

object ButtonDefaults {
    fun buttonColors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        disabledContainerColor: Color = Color.Unspecified,
        disabledContentColor: Color = Color.Unspecified
    ) = GlassButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)
}

private fun readableOn(color: Color): Color {
    val luminance = color.red * 0.2126f + color.green * 0.7152f + color.blue * 0.0722f
    return if (luminance > 0.52f) Color(0xFF16120F) else Color.White
}

/** Translucent body plus a lit rim. Cheap enough to use on every small control. */
fun Modifier.glassLite(shape: Shape, tint: Color, rim: Float = 1f): Modifier = this
    .clip(shape)
    .background(tint)
    .drawWithContent {
        drawContent()
        val stroke = 1.2.dp.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline = outline,
            brush = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.42f * rim),
                0.5f to Color.White.copy(alpha = 0.06f * rim),
                1f to Color.White.copy(alpha = 0.22f * rim),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(size.width, size.height)
            ),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
    }

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    colors: GlassButtonColors? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "buttonScale"
    )
    val container = (colors?.container ?: Color.Unspecified).takeOrElse { AccentThemeState.accent }
    val glass = LiquidGlassState.enabled
    val body = if (enabled) container else (colors?.disabledContainer ?: Color.Unspecified).takeOrElse { Color.White.copy(alpha = 0.10f) }
    val contentColor = if (!enabled) {
        (colors?.disabledContent ?: Color.Unspecified).takeOrElse { Color.White.copy(alpha = 0.4f) }
    } else if (glass) {
        Color.White
    } else {
        (colors?.content ?: Color.Unspecified).takeOrElse { readableOn(container) }
    }
    val surface = if (glass && enabled) {
        Modifier.glassSurface(
            shape = shape,
            blurRadius = 14.dp,
            tint = body.copy(alpha = if (pressed) 0.40f else 0.28f),
            highlight = if (pressed) 1.3f else 1f
        )
    } else {
        Modifier.glassLite(shape, body.copy(alpha = if (pressed) 0.82f else 0.94f), rim = if (enabled) 1f else 0.4f)
    }
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(surface)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)) {
                Row(
                    Modifier.defaultMinSize(minHeight = 46.dp).padding(horizontal = 22.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    colors: GlassButtonColors? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "textButtonScale"
    )
    val tone = (colors?.content ?: Color.Unspecified).takeOrElse { AccentThemeState.accent }
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.4f }
            .glassLite(shape, if (pressed) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.045f), rim = if (pressed) 1f else 0.55f)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides tone) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)) {
                Row(
                    Modifier.defaultMinSize(minHeight = 40.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "iconButtonScale"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 42.dp, minHeight = 42.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.4f }
            .glassLite(CircleShape, if (pressed) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f), rim = 0.8f)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) { content() }
    }
}
