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

/**
 * Captures the content behind glass surfaces so their blur is based on the real UI,
 * rather than a flat translucent fill.
 */
@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var coords: LayoutCoordinates? = null
    /** Window the captured content lives in. Surfaces in another window (dialogs) must not use it. */
    internal var window: android.view.View? = null
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    val root = androidx.compose.ui.platform.LocalView.current.rootView
    return remember(layer) { GlassBackdrop(layer) }.also { it.window = root }
}

val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

/** Apply to the content that should be visible through glass surfaces. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier = this
    .onGloballyPositioned { backdrop.coords = it }
    .drawWithContent {
        val recordedSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
        if (recordedSize.width > 0 && recordedSize.height > 0) {
            backdrop.layer.record(this, layoutDirection, recordedSize) {
                this@drawWithContent.drawContent()
            }
            drawLayer(backdrop.layer)
        } else {
            drawContent()
        }
    }

private class GlassCoordsHolder {
    var coords: LayoutCoordinates? = null
    var effectKey: String? = null
}

/**
 * Edge refraction for glass (Android 13+). Content near the rim of the surface is sampled from
 * further towards the centre, with a slight per-channel offset, which is what makes the edge of
 * iOS glass look like a thick lens instead of a flat frosted sheet.
 */
private const val LENS_AGSL = """
uniform shader content;
uniform float4 rect;
uniform float strength;
uniform float dispersion;
half4 main(float2 coord) {
    float2 hs = rect.zw * 0.5;
    float2 c = rect.xy + hs;
    float r = max(min(hs.x, hs.y), 1.0);
    float2 cp = float2(
        clamp(coord.x, c.x - (hs.x - r), c.x + (hs.x - r)),
        clamp(coord.y, c.y - (hs.y - r), c.y + (hs.y - r))
    );
    float2 v = coord - cp;
    float t = clamp(length(v) / r, 0.0, 1.0);
    float e = smoothstep(0.28, 1.0, t);
    float bend = min(strength * e * e, 0.78);
    if (dispersion <= 0.0) {
        half4 g = content.eval(cp + v * (1.0 - bend));
        half4 rr = content.eval(cp + v * (1.0 - bend * 1.15));
        half4 b = content.eval(cp + v * (1.0 - bend * 0.85));
        return half4(rr.r, g.g, b.b, g.a);
    }
    // Spectral dispersion: seven samples with a different bend each, tinted by their hue,
    // so the rim of the lens splits into a rainbow like light through a prism.
    half3 acc = half3(0.0);
    half3 wsum = half3(0.0);
    half alpha = 0.0;
    for (int i = 0; i < 7; i++) {
        float k = float(i) / 6.0;
        float spread = 1.0 + dispersion * e * (k - 0.5) * 0.9;
        half4 s = content.eval(cp + v * (1.0 - bend * spread));
        float h = k * 5.0 / 6.0;
        half3 w = half3(
            clamp(abs(h * 6.0 - 3.0) - 1.0, 0.0, 1.0),
            clamp(2.0 - abs(h * 6.0 - 2.0), 0.0, 1.0),
            clamp(2.0 - abs(h * 6.0 - 4.0), 0.0, 1.0)
        );
        acc += s.rgb * w;
        wsum += w;
        alpha += s.a;
    }
    return half4(acc / max(wsum, half3(0.001)), alpha / 7.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(
    blurPx: Float,
    pad: Float,
    width: Float,
    height: Float,
    strength: Float,
    dispersion: Float
): androidx.compose.ui.graphics.RenderEffect {
    val blur = PlatformRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    val shader = RuntimeShader(LENS_AGSL)
    shader.setFloatUniform("rect", pad, pad, width, height)
    shader.setFloatUniform("strength", strength)
    shader.setFloatUniform("dispersion", dispersion)
    val lens = PlatformRenderEffect.createRuntimeShaderEffect(shader, "content")
    return PlatformRenderEffect.createChainEffect(lens, blur).asComposeRenderEffect()
}

/**
 * Frosted-glass surface with real backdrop blur on Android 12+ and a lightweight
 * tinted fallback on Android 8–11.
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape,
    backdrop: GlassBackdrop? = LocalGlassBackdrop.current,
    blurRadius: Dp = 18.dp,
    tint: Color = Color.White.copy(alpha = 0.10f),
    saturation: Float = 1.35f,
    highlight: Float = 1f,
    lens: Float = 0f,
    /** 0 = plain refraction, >0 = rainbow fringes at the lens rim (Android 13+). */
    dispersion: Float = 0f,
    /** 0..1: draws a spectrum-coloured rim, used while the nav bubble travels. */
    rainbow: Float = 0f,
    /** Without real blur (Android < 12) draw a solid surface instead of a crisp, dimmed copy of the UI behind. */
    opaqueFallback: Boolean = true
): Modifier {
    val holder = remember { GlassCoordsHolder() }
    // A backdrop captured in the main window has the wrong coordinates inside a Dialog window,
    // which showed random fragments of the screen inside buttons. Treat it as unavailable there.
    val myRoot = androidx.compose.ui.platform.LocalView.current.rootView
    val effectiveBackdrop = if (backdrop != null && backdrop.window != null && backdrop.window !== myRoot) null else backdrop
    val blurLayer = rememberGraphicsLayer()
    val blurPx = with(LocalDensity.current) { blurRadius.toPx() }
    val supportsRenderBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    SideEffect {
        // Slight brightness lift so the glass reads as luminous, not as a dark smoked panel.
        val lift = 1.1f
        blurLayer.colorFilter = ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(saturation)
                timesAssign(
                    ColorMatrix(
                        floatArrayOf(
                            lift, 0f, 0f, 0f, 0f,
                            0f, lift, 0f, 0f, 0f,
                            0f, 0f, lift, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        )
    }

    return this
        .onGloballyPositioned { holder.coords = it }
        .drawWithContent {
            drawGlassSurface(
                scope = this,
                shape = shape,
                backdrop = effectiveBackdrop,
                surfaceCoords = holder.coords,
                blurLayer = blurLayer,
                blurPx = blurPx,
                supportsRenderBlur = supportsRenderBlur,
                tint = tint,
                highlight = highlight,
                lens = lens,
                dispersion = dispersion,
                rainbow = rainbow,
                holder = holder,
                opaqueFallback = opaqueFallback
            )
            drawContent()
        }
}

private fun drawGlassSurface(
    scope: DrawScope,
    shape: Shape,
    backdrop: GlassBackdrop?,
    surfaceCoords: LayoutCoordinates?,
    blurLayer: GraphicsLayer,
    blurPx: Float,
    supportsRenderBlur: Boolean,
    tint: Color,
    highlight: Float,
    lens: Float,
    dispersion: Float,
    rainbow: Float,
    holder: GlassCoordsHolder,
    opaqueFallback: Boolean
) {
    with(scope) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val clip = Path().apply { addOutline(outline) }
    val sourceCoords = backdrop?.coords
    val sourceReady = backdrop != null &&
        sourceCoords != null &&
        sourceCoords.isAttached &&
        surfaceCoords != null &&
        surfaceCoords.isAttached

    clipPath(clip) {
        if (sourceReady) {
            val sourceOffset = sourceCoords!!.localPositionOf(surfaceCoords!!, Offset.Zero)
            if (supportsRenderBlur && blurPx > 0f) {
                val pad = (blurPx * 2f).roundToInt()
                val expandedSize = IntSize(
                    size.width.roundToInt() + pad * 2,
                    size.height.roundToInt() + pad * 2
                )
                val useLens = lens > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                val key = "${expandedSize.width}x${expandedSize.height}:$blurPx:$pad:${if (useLens) lens else 0f}:$dispersion"
                if (holder.effectKey != key) {
                    holder.effectKey = key
                    blurLayer.renderEffect = if (useLens) {
                        runCatching { lensEffect(blurPx, pad.toFloat(), size.width, size.height, lens, dispersion) }
                            .getOrElse { BlurEffect(blurPx, blurPx, TileMode.Clamp) }
                    } else {
                        BlurEffect(blurPx, blurPx, TileMode.Clamp)
                    }
                }
                blurLayer.record(density = this, layoutDirection = layoutDirection, size = expandedSize) {
                    translate(pad - sourceOffset.x, pad - sourceOffset.y) {
                        drawLayer(backdrop!!.layer)
                    }
                }
                translate(-pad.toFloat(), -pad.toFloat()) { drawLayer(blurLayer) }
                drawRect(tint)
            } else {
                // Android 8-11 cannot blur. Showing the raw backdrop here made the UI behind the
                // bar readable through it (text crossing the icons). Use a solid surface instead.
                if (opaqueFallback) drawRect(Color(0xFF121620).copy(alpha = 0.94f))
                drawRect(tint)
            }
        } else {
            if (opaqueFallback) drawRect(Color(0xFF121620).copy(alpha = 0.94f))
            drawRect(tint)
        }

        drawRect(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.09f * highlight),
                0.42f to Color.Transparent
            )
        )
        drawRect(
            Brush.verticalGradient(
                0.6f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.07f)
            )
        )
        // Soft inner rim: the clip keeps only the half of the stroke that lies inside the shape.
        drawPath(clip, Color.White.copy(alpha = (0.10f * highlight).coerceAtMost(0.3f)), style = Stroke(width = 6.dp.toPx()))
    }

    drawPath(
        path = clip,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.78f * highlight).coerceAtMost(1f)),
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = (0.48f * highlight).coerceAtMost(1f))
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        ),
        style = Stroke(width = 1.15.dp.toPx())
    )
    // Soft light caught on the upper rim, fading out towards the middle of the surface.
    drawPath(
        path = clip,
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = (0.42f * highlight).coerceAtMost(0.8f)),
            0.38f to Color.Transparent
        ),
        style = Stroke(width = 2.4.dp.toPx())
    )
    if (rainbow > 0.01f) {
        val spectrum = listOf(
            Color(0xFFFF3B6B), Color(0xFFFFA23B), Color(0xFFFFE53B), Color(0xFF4BE37A),
            Color(0xFF3BC4FF), Color(0xFF7A5BFF), Color(0xFFFF3BD0), Color(0xFFFF3B6B)
        ).map { it.copy(alpha = 0.85f * rainbow.coerceIn(0f, 1f)) }
        drawPath(
            path = clip,
            brush = Brush.sweepGradient(spectrum, center = Offset(size.width / 2f, size.height / 2f)),
            style = Stroke(width = 2.6.dp.toPx())
        )
    }
    }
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
