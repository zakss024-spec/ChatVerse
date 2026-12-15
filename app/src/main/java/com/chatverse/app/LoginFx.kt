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
import androidx.compose.runtime.setValue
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

/** Shared state of the login music so the wordmark can follow it and the mute button can control it. */
internal object LoginAudio {
    var muted by androidx.compose.runtime.mutableStateOf(false)
    @Volatile var player: android.media.MediaPlayer? = null
    @Volatile var envelope: ByteArray = ByteArray(0)

    /** 0..1 loudness at the current playback position (precomputed, 25 steps per second). */
    fun level(): Float {
        val p = player ?: return 0f
        if (muted || envelope.isEmpty()) return 0f
        val pos = runCatching { if (p.isPlaying) p.currentPosition else -1 }.getOrDefault(-1)
        if (pos < 0) return 0f
        val i = (pos / 40).coerceIn(0, envelope.size - 1)
        return (envelope[i].toInt() and 0xFF) / 255f
    }
}

/** Login background music (loops, fades in, fades out when the screen leaves). */
@Composable
fun LoginMusicEffect(context: Context, muted: Boolean) {
    LaunchedEffect(Unit) {
        LoginAudio.envelope = runCatching {
            context.resources.openRawResource(R.raw.login_envelope).use { it.readBytes() }
        }.getOrDefault(ByteArray(0))
    }
    LaunchedEffect(muted) {
        LoginAudio.muted = muted
        val v = if (muted) 0f else 0.7f
        runCatching { LoginAudio.player?.setVolume(v, v) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val player = runCatching { android.media.MediaPlayer.create(context.applicationContext, R.raw.login_music) }.getOrNull()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)
        var job: kotlinx.coroutines.Job? = null
        if (player != null) {
            player.isLooping = true
            LoginAudio.player = player
            player.setVolume(0f, 0f)
            runCatching { player.start() }
            job = scope.launch {
                for (i in 1..20) { delay(75); val v = if (LoginAudio.muted) 0f else 0.7f * i / 20f; runCatching { player.setVolume(v, v) } }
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
            if (LoginAudio.player === player) LoginAudio.player = null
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
