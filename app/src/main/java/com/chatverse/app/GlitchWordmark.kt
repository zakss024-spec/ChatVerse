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
 * "ChatVerse" wordmark in three phases. 1) The letters are scrambled and settle one by one into
 * the real name. 2) The tracking expands: the gaps between letters widen smoothly. Both happen once.
 * The glitch already runs while the tracking expands; when it finishes the word is locked at that width. 3) After that it only glitches now and then:
 * short bursts of RGB split, jumping slices and jitter, at random moments that do not follow
 * the music. The glitch repeats; the scramble does not.
 */
@Composable
internal fun GlitchWordmark(modifier: Modifier = Modifier, word: String = "ChatVerse") {
    val reduced = rememberReducedMotion()
    val measurer = rememberTextMeasurer()
    val style = remember {
        TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 54.sp, letterSpacing = (-1).sp)
    }
    var frame by remember { mutableLongStateOf(0L) }
    val state = remember { GlitchState(word.length) }
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                state.step(t)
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
        val full = measurer.measure(word, style)
        val x0 = (size.width - full.size.width) / 2f
        val y0 = (size.height - full.size.height) / 2f
        val k = if (reduced) 0f else state.intensity
        val split = 1.dp.toPx() + k * 11.dp.toPx()
        val jx = state.jitterX * k * 7.dp.toPx()
        val jy = state.jitterY * k * 3.dp.toPx()
        val origin = Offset(x0 + jx, y0 + jy)
        val shown = if (reduced) word else state.display(word)
        // Widest tracking that still fits the line, at most 10 dp per gap.
        val room = (size.width - full.size.width - 24.dp.toPx()) / (word.length - 1).coerceAtLeast(1)
        val track = if (reduced) 0f else state.tracking * room.coerceIn(0f, 10.dp.toPx())
        // Every letter keeps the slot it has in the real word, so scrambling never makes the line jump.
        val letters = shown.mapIndexed { i, c ->
            val slot = full.getBoundingBox(i)
            val glyph = measurer.measure(c.toString(), style)
            // Tracking: after the letters settle, the gaps between them widen from the centre outwards.
            val spread = (i - (word.length - 1) / 2f) * track
            glyph to Offset(slot.left + (slot.width - glyph.size.width) / 2f + spread, 0f)
        }
        fun drawWord(color: Color, at: Offset, blend: BlendMode = BlendMode.SrcOver, alpha: Float = 1f) {
            for ((glyph, off) in letters) drawText(glyph, color.copy(alpha = alpha), at + off, blendMode = blend)
        }

        val settled = state.settled
        val scrambleAlpha = if (settled) 1f else 0.92f
        if (k > 0.02f) {
            drawWord(Color(0xFF22E5F0), origin + Offset(-split, 0f), BlendMode.Plus)
            drawWord(Color(0xFFFF2E97), origin + Offset(split, 0f), BlendMode.Plus)
        }
        drawWord(CV.text, origin, alpha = scrambleAlpha)

        // Sliced displacement, only while a glitch burst is happening.
        if (!reduced && k > 0.2f) {
            for (s in state.slices) {
                val top = y0 + s.y * full.size.height
                val bottom = top + s.h * full.size.height
                val shift = s.dx * k * 30.dp.toPx()
                clipRect(0f, top, size.width, bottom) {
                    drawRect(Color.Transparent, blendMode = BlendMode.Clear)
                    translate(shift, 0f) {
                        drawWord(s.color, origin + Offset(-split * 0.5f, 0f), BlendMode.Plus)
                        drawWord(CV.text, origin)
                    }
                }
            }
        }

        // Faint scanlines all the time; a bright sweep only during a glitch.
        val gap = 3.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawRect(Color.Black.copy(alpha = 0.18f), Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, 1f), blendMode = BlendMode.SrcAtop)
            y += gap
        }
        if (!reduced && k > 0.2f) {
            val sweepY = state.sweep * (size.height + 40.dp.toPx()) - 20.dp.toPx()
            drawRect(Color.White.copy(alpha = 0.10f + 0.12f * k), Offset(0f, sweepY), androidx.compose.ui.geometry.Size(size.width, 6.dp.toPx()), blendMode = BlendMode.SrcAtop)
        }
    }
}

private class Slice(val y: Float, val h: Float, val dx: Float, val color: Color)

private class GlitchState(private val letters: Int) {
    var intensity = 0f
    var jitterX = 0f
    var jitterY = 0f
    var sweep = 0f
    /** 0 while scrambling, then eases to 1 as the tracking expands. */
    var tracking = 0f
    var slices: List<Slice> = emptyList()
    var settled = false
        private set
    private var startMs = -1L
    private var settledAt = -1L
    private var nowMs = 0L
    private var nextShuffle = 0L
    private var burstStart = 0L
    private var burstEnd = 0L
    private var nextBurst = 0L
    private val rnd = Random(11)
    private val pool = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789#%&@$<>/\\=+*"

    /** The text to draw this frame: letters left of the settle point are real, the rest are random. */
    fun display(word: String): String {
        if (settled) return word
        val t = nowMs - startMs
        val bucket = t / 110L
        val sb = StringBuilder()
        for (i in word.indices) {
            val resolveAt = SCRAMBLE_BASE_MS + i * SCRAMBLE_STEP_MS
            if (t >= resolveAt) sb.append(word[i])
            else {
                val r = Random(bucket * 31 + i * 17)
                sb.append(pool[r.nextInt(pool.length)])
            }
        }
        return sb.toString()
    }

    fun step(now: Long) {
        val ms = now / 1_000_000L
        if (startMs < 0) {
            startMs = ms
            // Order: scramble -> tracking expand -> glitch (first glitch shortly after the expand ends).
            nextBurst = ms + SCRAMBLE_BASE_MS + letters * SCRAMBLE_STEP_MS + TRACK_MS
        }
        nowMs = ms
        if (!settled && ms - startMs >= SCRAMBLE_BASE_MS + letters * SCRAMBLE_STEP_MS) {
            settled = true; settledAt = ms
            // One short punch right when the tracking locks in place; the rare bursts follow it.
            nextBurst = ms + TRACK_MS
        }
        if (settled) {
            val x = ((ms - settledAt).toFloat() / TRACK_MS).coerceIn(0f, 1f)
            tracking = 1f - (1f - x) * (1f - x) * (1f - x) // ease-out cubic
        }

        // Rare bursts at random moments (about every 4-10 s), independent of the music.
        if (settled && ms >= nextBurst) {
            burstStart = ms
            burstEnd = ms + 160 + rnd.nextInt(260)
            nextBurst = burstEnd + 4000 + rnd.nextInt(6000)
        }
        val expanding = settled && ms - settledAt < TRACK_MS
        val active = ms in burstStart until burstEnd
        // While the tracking is still expanding the glitch runs continuously, then it stops and the word stays locked.
        val target = if (active) 0.85f else if (expanding) 0.55f else 0f
        intensity += (target - intensity) * (if (target > intensity) 0.7f else 0.25f)
        if (intensity < 0.01f) intensity = 0f
        if (active) sweep = ((ms - burstStart).toFloat() / (burstEnd - burstStart).coerceAtLeast(1)).coerceIn(0f, 1f)
        else if (expanding) sweep = ((ms - settledAt).toFloat() / TRACK_MS).coerceIn(0f, 1f)

        if (ms >= nextShuffle) {
            nextShuffle = ms + 45 + rnd.nextInt(40)
            jitterX = rnd.nextFloat() * 2f - 1f
            jitterY = rnd.nextFloat() * 2f - 1f
            val n = if (intensity > 0.2f) 2 + rnd.nextInt(3) else 0
            slices = List(n) {
                Slice(
                    y = rnd.nextFloat() * 0.85f, h = 0.06f + rnd.nextFloat() * 0.16f,
                    dx = (rnd.nextFloat() * 2f - 1f) * max(0.4f, intensity),
                    color = if (rnd.nextBoolean()) Color(0xFF22E5F0) else Color(0xFFFF2E97)
                )
            }
        }
    }

    private companion object {
        const val SCRAMBLE_BASE_MS = 1100L
        const val SCRAMBLE_STEP_MS = 420L
        const val TRACK_MS = 1500L
    }
}
