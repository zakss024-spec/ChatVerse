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

/** Plain fade-in with a small delay. No bouncing, no sliding. */
@Composable
fun rememberFade(delayMs: Int): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMs.toLong())
        progress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }
    return Modifier.graphicsLayer { alpha = progress.value }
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
        // Pause as soon as the app is no longer visible (home button, app switcher, screen off).
        val lifecycle = (context as? androidx.lifecycle.LifecycleOwner)?.lifecycle
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (player == null) return@LifecycleEventObserver
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> runCatching { if (player.isPlaying) player.pause() }
                androidx.lifecycle.Lifecycle.Event.ON_START -> runCatching { player.start() }
                else -> Unit
            }
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            job?.cancel()
            if (player != null) {
                scope.launch {
                    val visible = lifecycle?.currentState?.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED) != false
                    for (i in (if (visible) 9 else 0) downTo 0) { delay(60); val v = 0.7f * i / 9f; runCatching { player.setVolume(v, v) } }
                    runCatching { player.stop() }
                    runCatching { player.release() }
                }
            }
        }
    }
}
