package com.chatverse.app.ui.nav

import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CornerBasedShape
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens as backdropLens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

/*
 * Liquid glass for ChatVerse. The rendering engine (backdrop capture, blur, SDF lens refraction,
 * chromatic dispersion, specular highlight) is Kyant0/AndroidLiquidGlass, vendored under
 * com.kyant.backdrop (Apache-2.0, see THIRD_PARTY_NOTICES.md). This file is the thin layer that
 * the rest of the app calls.
 */

/** What glass surfaces look at. Create one at the root, mark the content with [glassSource]. */
class GlassBackdrop internal constructor(internal val layer: LayerBackdrop) {
    /** Window the backdrop was recorded in; glass in another window (a Dialog) must not use it. */
    internal var window: android.view.View? = null
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberLayerBackdrop()
    val root = androidx.compose.ui.platform.LocalView.current.rootView
    return remember(layer) { GlassBackdrop(layer) }.also { it.window = root }
}

val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/** Apply to the content that should be visible through glass surfaces. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier = this.layerBackdrop(backdrop.layer)

/**
 * Glass surface: backdrop blur + vibrancy on Android 12+, real lens refraction (optionally with
 * chromatic dispersion) on Android 13+, a solid tinted surface below that.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape,
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    blurRadius: Dp = 18.dp,
    tint: Color = Color.White.copy(alpha = 0.16f),
    saturation: Float = 1.35f,
    highlight: Float = 1f,
    /** 0 = flat, 1 = strong edge refraction. */
    lens: Float = 0f,
    /** Tidak dipakai lagi: tepi kaca tidak diberi pinggiran pelangi. */
    dispersion: Float = 0f,
    rainbow: Float = 0f,
    opaqueFallback: Boolean = true
): Modifier {
    // A backdrop recorded in the main window has the wrong coordinates inside a Dialog window.
    val myRoot = androidx.compose.ui.platform.LocalView.current.rootView
    val usable = if (backdrop != null && backdrop.window != null && backdrop.window !== myRoot) null else backdrop
    // Mode Standar never runs backdrop/blur/shader effects, wherever a glass helper is used.
    if (!com.chatverse.app.LiquidGlassState.enabled || usable == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        val solid = if (opaqueFallback) tint.copy(alpha = maxOf(tint.alpha, 0.88f)) else tint
        return this.clip(shape).background(solid)
    }
    val lensOk = shape is CornerBasedShape
    // Pengaturan pengguna: keburaman dan kerealistisan (0 = tampilan bawaan).
    val realism = com.chatverse.app.LiquidGlassState.realism
    val blurPx = blurRadius * com.chatverse.app.LiquidGlassState.blurScale
    val lensEff = (lens * (1f + realism) + realism * 0.35f).coerceAtMost(1f)
    val highlightEff = highlight * (1f + realism * 0.8f)
    val saturationEff = saturation + realism * 0.25f
    val tintEff = tint.copy(alpha = tint.alpha * (1f - 0.45f * realism))
    return this.drawBackdrop(
        backdrop = usable.layer,
        shape = { shape },
        effects = {
            colorControls(saturation = saturationEff, brightness = 0.05f)
            if (blurPx.toPx() > 0f) blur(blurPx.toPx())
            if (lensOk && lensEff > 0f) {
                val h = (size.minDimension / 2f * lensEff).coerceAtMost(24.dp.toPx())
                backdropLens(h, h, chromaticAberration = false)
            }
        },
        highlight = if (highlightEff > 0f) ({ Highlight.Default.copy(alpha = highlightEff.coerceIn(0f, 1f)) }) else null,
        shadow = null,
        onDrawSurface = { drawRect(tintEff) }
    )
}

/** Optional animated ambient background used by screens that want a more vivid glass backdrop. */
@Composable
fun LiquidGlassBackground(
    base: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    animated: Boolean = false
) {
    // Intentionally flat. Glass reads best against real content; decorative colour blobs
    // behind it only make the surface look generic.
    Box(modifier = modifier.background(base))
}

/** Reusable glass button with a soft spring press response. */
@Composable
fun GlassButton(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "glassButtonScale"
    )
    Box(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .glassSurface(
                shape = RoundedCornerShape(percent = 50),
                blurRadius = 14.dp,
                tint = accent.copy(alpha = if (pressed) 0.30f else 0.18f),
                highlight = if (pressed) 1.25f else 1f
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/** Page depth treatment for pager-based screens. */
fun Modifier.liquidPageTransition(pageOffset: () -> Float): Modifier = graphicsLayer {
    val offset = kotlin.math.abs(pageOffset()).coerceIn(0f, 1f)
    alpha = 1f - 0.30f * offset
    val scale = 1f - 0.045f * offset
    scaleX = scale
    scaleY = scale
}

@Composable
fun glassTextFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = Color.White.copy(alpha = 0.10f),
    unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
    focusedBorderColor = accent.copy(alpha = 0.90f),
    unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
    cursorColor = accent,
    focusedLabelColor = accent,
    unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
)
