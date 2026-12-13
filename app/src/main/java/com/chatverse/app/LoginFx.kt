package com.chatverse.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Short original sound effects for the login screen (generated, royalty free). */
object LoginSounds {
    private var pool: SoundPool? = null
    private val ids = HashMap<Int, Int>()
    private val loaded = HashSet<Int>()

    private fun ensure(context: Context): SoundPool {
        pool?.let { return it }
        val p = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            ).build()
        p.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded.add(sampleId) }
        listOf(R.raw.login_success, R.raw.login_error, R.raw.ui_tap).forEach {
            ids[it] = p.load(context.applicationContext, it, 1)
        }
        pool = p
        return p
    }

    fun warmUp(context: Context) { ensure(context) }

    fun play(context: Context, res: Int, volume: Float = 0.8f) {
        val p = ensure(context)
        val id = ids[res] ?: return
        if (id in loaded) p.play(id, volume, volume, 1, 0, 1f)
    }
}

/** Left-right shake used when a login attempt fails. Bump [trigger] to fire it. */
@Composable
fun rememberShake(trigger: Int): Modifier {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            for (target in listOf(-16f, 14f, -10f, 7f, -3f, 0f)) {
                offset.animateTo(target, tween(55, easing = LinearEasing))
            }
        }
    }
    return Modifier.graphicsLayer { translationX = offset.value }
}

/** Entrance: slide up + fade with a small delay so elements arrive one after another. */
@Composable
fun rememberEntrance(delayMs: Int): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMs.toLong())
        progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow))
    }
    return Modifier.graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * 48.dp.toPx()
    }
}

/** Logo pops in with a bouncy spring then floats very slightly. */
@Composable
fun rememberLogoMotion(): Modifier {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow)) }
    val infinite = rememberInfiniteTransition(label = "logoFloat")
    val float by infinite.animateFloat(
        initialValue = -3f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val tilt by infinite.animateFloat(
        initialValue = -2f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tilt"
    )
    return Modifier.graphicsLayer {
        scaleX = scale.value; scaleY = scale.value
        translationY = float.dp.toPx()
        rotationZ = tilt
    }
}

/** Flat, slowly drifting rings behind the login form. No gradients: solid shapes with low alpha. */
@Composable
fun DriftingRings(modifier: Modifier = Modifier, color: Color) {
    val infinite = rememberInfiniteTransition(label = "rings")
    val t by infinite.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    Canvas(modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val twoPi = (2 * Math.PI).toFloat()
        fun ring(cx: Float, cy: Float, r: Float, phase: Float, alpha: Float) {
            val dx = kotlin.math.sin(twoPi * (t + phase)) * 22.dp.toPx()
            val dy = kotlin.math.cos(twoPi * (t + phase)) * 18.dp.toPx()
            drawCircle(color.copy(alpha = alpha), r, Offset(cx + dx, cy + dy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
        ring(w * 0.12f, h * 0.14f, 120.dp.toPx(), 0f, 0.14f)
        ring(w * 0.9f, h * 0.3f, 80.dp.toPx(), 0.33f, 0.12f)
        ring(w * 0.2f, h * 0.78f, 150.dp.toPx(), 0.66f, 0.10f)
        drawCircle(color.copy(alpha = 0.10f), 7.dp.toPx(), Offset(w * 0.78f + kotlin.math.sin(twoPi * (t + 0.2f)) * 14.dp.toPx(), h * 0.12f))
        drawCircle(color.copy(alpha = 0.10f), 5.dp.toPx(), Offset(w * 0.08f, h * 0.5f + kotlin.math.cos(twoPi * (t + 0.5f)) * 20.dp.toPx()))
    }
}


/** Login background music (loops, fades in, fades out when the screen leaves). */
@Composable
fun LoginMusicEffect(context: Context) {
    androidx.compose.runtime.DisposableEffect(Unit) {
        val player = runCatching { android.media.MediaPlayer.create(context.applicationContext, R.raw.login_music) }.getOrNull()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)
        var job: kotlinx.coroutines.Job? = null
        if (player != null) {
            player.isLooping = true
            player.setVolume(0f, 0f)
            runCatching { player.start() }
            job = scope.launch {
                for (i in 1..20) { delay(75); val v = 0.7f * i / 20f; runCatching { player.setVolume(v, v) } }
            }
        }
        onDispose {
            job?.cancel()
            if (player != null) {
                scope.launch {
                    for (i in 9 downTo 0) { delay(60); val v = 0.7f * i / 9f; runCatching { player.setVolume(v, v) } }
                    runCatching { player.stop() }
                    runCatching { player.release() }
                }
            }
        }
    }
}

/**
 * "ChatVerse" where a few letters dangle from thin strings and swing in 3D like a mobile.
 * The other letters stay on the baseline, so the word is still easy to read.
 */
@Composable
fun HangingTitle(accent: Color, modifier: Modifier = Modifier) {
    val text = "ChatVerse"
    // letter index -> string length (dp); letters not listed sit on the baseline
    val hanging = mapOf(0 to 8, 3 to 26, 4 to 14, 7 to 22)
    val infinite = rememberInfiniteTransition(label = "hang")
    val phase by infinite.animateFloat(
        0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = androidx.compose.ui.Alignment.Top) {
        text.forEachIndexed { i, ch ->
            val string = hanging[i]
            val drop = remember { Animatable(-240f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(250L + i * 90L)
                drop.animateTo(0f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessLow))
            }
            if (string != null) {
                val offset = i * 0.37f
                val angle = 9f * kotlin.math.sin((phase + offset) * 2f * Math.PI.toFloat())
                val tilt = 14f * kotlin.math.cos((phase + offset) * 2f * Math.PI.toFloat())
                androidx.compose.foundation.layout.Column(
                    Modifier.graphicsLayer {
                        translationY = drop.value.dp.toPx()
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                        rotationZ = angle
                        rotationX = tilt
                        cameraDistance = 14f * density
                    },
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(width = 1.dp, height = string.dp).background(Color.White.copy(alpha = 0.4f)))
                    androidx.compose.material3.Text(
                        ch.toString(), color = accent, fontSize = 36.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold
                    )
                }
            } else {
                androidx.compose.material3.Text(
                    ch.toString(), color = Color.White, fontSize = 36.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 30.dp).graphicsLayer { translationY = drop.value.dp.toPx() * 0.4f; alpha = (1f + drop.value / 240f).coerceIn(0f, 1f) }
                )
            }
        }
    }
}
