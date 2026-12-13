package com.chatverse.app.ui.call

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.camera.core.ImageAnalysis
import androidx.lifecycle.LifecycleOwner
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.video.CameraCapturerUtils
import io.livekit.android.track.processing.video.VirtualBackgroundVideoProcessor
import livekit.org.webrtc.CameraXHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import livekit.org.webrtc.EglBase

/** Choices shown in the "Efek" tray. */
sealed class CallEffect(val label: String) {
    object None : CallEffect("Tanpa")
    object Blur : CallEffect("Blur")
    class Backdrop(label: String, val bitmap: Bitmap) : CallEffect(label)
}

/** Flat, non-gradient backgrounds drawn at runtime. */
fun builtinBackdrops(): List<CallEffect.Backdrop> {
    fun solid(name: String, base: Int, accent: Int? = null, dots: Boolean = false): CallEffect.Backdrop {
        val bmp = Bitmap.createBitmap(540, 960, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = base; c.drawRect(0f, 0f, 540f, 960f, p)
        if (accent != null) { p.color = accent; c.drawRect(0f, 640f, 540f, 960f, p) }
        if (dots) {
            p.color = 0x22FFFFFF
            for (y in 0 until 960 step 60) for (x in 0 until 540 step 60) c.drawCircle(x + 30f, y + 30f, 4f, p)
        }
        return CallEffect.Backdrop(name, bmp)
    }
    return listOf(
        solid("Terakota", 0xFFB4532F.toInt()),
        solid("Lumut", 0xFF4F6B4A.toInt()),
        solid("Pasir", 0xFFD8C7A6.toInt(), 0xFFBFA982.toInt()),
        solid("Arang", 0xFF1E1B19.toInt(), 0xFF2A2623.toInt()),
        solid("Titik", 0xFF3F4F5C.toInt(), null, dots = true),
        solid("Studio", 0xFFEDE6DA.toInt(), 0xFFD9D0C1.toInt())
    )
}

/**
 * Wraps LiveKit's virtual background processor. The camera is published through a CameraX
 * capturer so ML Kit can segment the person from the background in real time.
 */
@androidx.annotation.OptIn(androidx.camera.camera2.interop.ExperimentalCamera2Interop::class)
class CallEffects(private val context: Context, private val owner: LifecycleOwner?) {
    private var processor: VirtualBackgroundVideoProcessor? = null
    private var providerRegistered = false
    var track: LocalVideoTrack? = null
        private set

    private fun ensureProcessor(): VirtualBackgroundVideoProcessor? {
        processor?.let { return it }
        val lifecycle = owner ?: return null
        val p = VirtualBackgroundVideoProcessor(EglBase.create())
        val analysis = ImageAnalysis.Builder().build().apply {
            setAnalyzer(Dispatchers.IO.asExecutor(), p.imageAnalyzer)
        }
        val provider = CameraXHelper.createCameraProvider(lifecycle, arrayOf(analysis))
        if (!provider.isSupported(context.applicationContext as android.app.Application)) { p.dispose(); return null }
        CameraCapturerUtils.registerCameraProvider(provider)
        providerRegistered = true
        processor = p
        return p
    }

    /** Applies [effect]; publishes an effect-enabled camera track the first time. Returns the track to preview. */
    suspend fun apply(room: Room, effect: CallEffect): LocalVideoTrack? {
        val lp = room.localParticipant
        if (effect is CallEffect.None && processor == null) return null
        val p = ensureProcessor() ?: return null
        when (effect) {
            is CallEffect.None -> p.enabled = false
            is CallEffect.Blur -> { p.backgroundImage = null; p.enabled = true }
            is CallEffect.Backdrop -> { p.backgroundImage = effect.bitmap; p.enabled = true }
        }
        if (track == null) {
            runCatching { lp.setCameraEnabled(false) }
            val t = lp.createVideoTrack(videoProcessor = p)
            t.startCapture()
            lp.publishVideoTrack(t)
            track = t
        }
        return track
    }

    suspend fun stopTrack(room: Room) {
        val t = track ?: return
        runCatching { room.localParticipant.unpublishTrack(t) }
        runCatching { t.stop() }
        track = null
    }

    fun release() {
        runCatching { processor?.dispose() }
        processor = null
        track = null
        providerRegistered = false
    }
}
