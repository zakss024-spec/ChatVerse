package com.chatverse.app

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.random.Random

/** True when the user switched animations off (Developer options / battery saver). */
@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/**
 * "ChatVerse" wordmark with a glitch effect: cyan/magenta RGB split, horizontal slices that jump,
 * jitter and scanlines. Its strength follows the loudness of the login music ([LoginAudio]);
 * when the music is off it only twitches now and then.
 */
@Composable
internal fun GlitchWordmark(modifier: Modifier = Modifier, word: String = "ChatVerse") {
    val reduced = rememberReducedMotion()
    val measurer = rememberTextMeasurer()
    val style = remember {
        TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 54.sp, letterSpacing = (-1).sp)
    }
    var frame by remember { mutableLongStateOf(0L) }
    val state = remember { GlitchState() }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                state.step(t, LoginAudio.level(), LoginAudio.muted || LoginAudio.player == null)
                frame = t
            }
        }
    }
    Canvas(
        modifier.fillMaxWidth().height(110.dp).clipToBounds()
            .semantics { contentDescription = word }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        frame // read to redraw every frame
        val layout = measurer.measure(word, style)
        val x0 = (size.width - layout.size.width) / 2f
        val y0 = (size.height - layout.size.height) / 2f
        val k = if (reduced) 0.12f else state.intensity
        val split = 1.5.dp.toPx() + k * 10.dp.toPx()
        val jx = state.jitterX * k * 6.dp.toPx()
        val jy = state.jitterY * k * 3.dp.toPx()
        val origin = Offset(x0 + jx, y0 + jy)

        // RGB split
        drawText(layout, Color(0xFF22E5F0), origin + Offset(-split, 0f), blendMode = BlendMode.Plus)
        drawText(layout, Color(0xFFFF2E97), origin + Offset(split, 0f), blendMode = BlendMode.Plus)
        drawText(layout, CV.text, origin)

        // Sliced displacement: a few random horizontal bands jump sideways.
        if (!reduced) {
            for (s in state.slices) {
                val top = y0 + s.y * layout.size.height
                val bottom = top + s.h * layout.size.height
                val shift = s.dx * k * 28.dp.toPx()
                if (k < 0.18f) continue
                clipRect(0f, top, size.width, bottom) {
                    drawRect(Color.Transparent, blendMode = BlendMode.Clear)
                    translate(shift, 0f) {
                        drawText(layout, s.color, origin + Offset(-split * 0.5f, 0f), blendMode = BlendMode.Plus)
                        drawText(layout, CV.text, origin)
                    }
                }
            }
        }

        // Scanlines + a slow bright sweep
        val gap = 3.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawRect(Color.Black.copy(alpha = 0.22f), Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, 1f), blendMode = BlendMode.SrcAtop)
            y += gap
        }
        if (!reduced) {
            val sweepY = ((frame / 1_000_000L) % 2600L) / 2600f * (size.height + 40.dp.toPx()) - 20.dp.toPx()
            drawRect(Color.White.copy(alpha = 0.10f + 0.12f * k), Offset(0f, sweepY), androidx.compose.ui.geometry.Size(size.width, 6.dp.toPx()), blendMode = BlendMode.SrcAtop)
        }
    }
}

private class Slice(val y: Float, val h: Float, val dx: Float, val color: Color)

private class GlitchState {
    var intensity = 0.15f
    var jitterX = 0f
    var jitterY = 0f
    var slices: List<Slice> = emptyList()
    private var nextShuffle = 0L
    private var burstUntil = 0L
    private var nextBurst = 0L
    private val rnd = Random(7)

    fun step(now: Long, level: Float, silent: Boolean) {
        val ms = now / 1_000_000L
        // Silent: calm baseline with an occasional short twitch. Playing: follow the music.
        if (silent) {
            if (ms > nextBurst) { burstUntil = ms + 140 + rnd.nextInt(180); nextBurst = ms + 1800 + rnd.nextInt(2600) }
        }
        val target = if (silent) (if (ms < burstUntil) 0.7f else 0.06f) else (0.1f + level * 0.95f).coerceAtMost(1f)
        // fast attack, slower release: hits feel sharp, then settle
        intensity += (target - intensity) * (if (target > intensity) 0.6f else 0.14f)
        // new random pattern every 40-110 ms, faster when loud
        if (ms >= nextShuffle) {
            nextShuffle = ms + (110 - 70 * intensity).toLong().coerceAtLeast(35)
            jitterX = rnd.nextFloat() * 2f - 1f
            jitterY = rnd.nextFloat() * 2f - 1f
            val n = (intensity * 5f).toInt().coerceAtMost(5)
            slices = List(n) {
                Slice(
                    y = rnd.nextFloat() * 0.85f, h = 0.06f + rnd.nextFloat() * 0.16f,
                    dx = (rnd.nextFloat() * 2f - 1f) * max(0.3f, intensity),
                    color = if (rnd.nextBoolean()) Color(0xFF22E5F0) else Color(0xFFFF2E97)
                )
            }
        }
    }
}
