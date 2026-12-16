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
 * Edge refraction for glass (Android 13+): a signed-distance-field lens. Inside a band of
 * `refractionHeight` along the rim, the backdrop is pushed along the shape's normal by a
 * circular profile, so the rim bends the content behind it like a thick drop of glass.
 * With `chromaticAberration` > 0 seven samples are spread along the push and tinted by hue,
 * which gives the rainbow fringes of iOS "liquid glass".
 *
 * The SDF refraction and dispersion approach is adapted from Kyant0/AndroidLiquidGlass
 * (Apache License 2.0, Copyright 2025 Kyant). See THIRD_PARTY_NOTICES.md.
 */
private const val LENS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float2 offset;
uniform float radius;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float chromaticAberration;

float sdRoundedRect(float2 coord, float2 halfSize, float r) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(r));
    float outside = length(max(cornerCoord, 0.0)) - r;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float r) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(r));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, 0.0));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = (coord + offset) - halfSize;
    float sd = sdRoundedRect(centered, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);
    float d = circleMap(clamp(1.0 - (-sd) / refractionHeight, 0.0, 0.999)) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = normalize(gradSdRoundedRect(centered, halfSize, gradRadius) + 0.0001);
    float2 refracted = coord + d * grad;
    if (chromaticAberration <= 0.0) {
        return content.eval(refracted);
    }
    float intensity = chromaticAberration * ((centered.x * centered.y) / (halfSize.x * halfSize.y));
    float2 spread = d * grad * intensity;
    half4 c = half4(0.0);
    half4 s0 = content.eval(refracted + spread);
    c.r += s0.r / 3.5; c.a += s0.a / 7.0;
    half4 s1 = content.eval(refracted + spread * (2.0 / 3.0));
    c.r += s1.r / 3.5; c.g += s1.g / 7.0; c.a += s1.a / 7.0;
    half4 s2 = content.eval(refracted + spread * (1.0 / 3.0));
    c.r += s2.r / 3.5; c.g += s2.g / 3.5; c.a += s2.a / 7.0;
    half4 s3 = content.eval(refracted);
    c.g += s3.g / 3.5; c.a += s3.a / 7.0;
    half4 s4 = content.eval(refracted - spread * (1.0 / 3.0));
    c.g += s4.g / 3.5; c.b += s4.b / 3.0; c.a += s4.a / 7.0;
    half4 s5 = content.eval(refracted - spread * (2.0 / 3.0));
    c.b += s5.b / 3.0; c.a += s5.a / 7.0;
    half4 s6 = content.eval(refracted - spread);
    c.r += s6.r / 7.0; c.b += s6.b / 3.0; c.a += s6.a / 7.0;
    return c;
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(
    blurPx: Float,
    pad: Float,
    width: Float,
    height: Float,
    refractionHeight: Float,
    refractionAmount: Float,
    chromatic: Float
): androidx.compose.ui.graphics.RenderEffect {
    val blur = PlatformRenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    val shader = RuntimeShader(LENS_AGSL)
    shader.setFloatUniform("size", width, height)
    shader.setFloatUniform("offset", -pad, -pad)
    shader.setFloatUniform("radius", minOf(width, height) / 2f)
    shader.setFloatUniform("refractionHeight", refractionHeight)
    // Negative: the rim pulls content from further inside, as a convex lens does.
    shader.setFloatUniform("refractionAmount", -refractionAmount)
    shader.setFloatUniform("chromaticAberration", chromatic)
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
                val lensDp = 30.dp.toPx() * lens
                val useLensPad = lens > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                val pad = maxOf(blurPx * 2f, if (useLensPad) lensDp * 2f else 0f).roundToInt()
                val expandedSize = IntSize(
                    size.width.roundToInt() + pad * 2,
                    size.height.roundToInt() + pad * 2
                )
                val useLens = lens > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                val key = "${expandedSize.width}x${expandedSize.height}:$blurPx:$pad:${if (useLens) lens else 0f}:$dispersion"
                if (holder.effectKey != key) {
                    holder.effectKey = key
                    blurLayer.renderEffect = if (useLens) {
                        runCatching { lensEffect(
                                blurPx, pad.toFloat(), size.width, size.height,
                                refractionHeight = minOf(lensDp, size.minDimension / 2f),
                                refractionAmount = lensDp,
                                chromatic = dispersion
                            ) }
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
