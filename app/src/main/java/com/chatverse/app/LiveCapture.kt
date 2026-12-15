package com.chatverse.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File

private const val LIVE_PHOTO_MS = 3000L

/**
 * In-app camera for "Foto Live": one tap records exactly 3 seconds in the best quality the phone
 * offers (up to Full HD) and returns the finished MP4. No audio is recorded, because a Foto Live
 * loops silently. Replaces the system camera, which ignored the 3 s limit and was forced to low quality.
 */
@Composable
fun LiveCaptureDialog(onClose: () -> Unit, onCaptured: (File) -> Unit) {
    val context = LocalContext.current
    val owner = context as? LifecycleOwner
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var denied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok; denied = !ok
    }
    LaunchedEffect(Unit) { if (!granted) permission.launch(Manifest.permission.CAMERA) }

    var useFront by remember { mutableStateOf(false) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var message by remember { mutableStateOf("") }
    val progress = remember { Animatable(0f) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Old captures left in the cache are cleaned up when the camera opens.
    LaunchedEffect(Unit) {
        runCatching { context.cacheDir.listFiles { f -> f.name.startsWith("livephoto_") }?.forEach { it.delete() } }
    }

    DisposableEffect(granted, useFront) {
        if (!granted || owner == null) return@DisposableEffect onDispose { }
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            try {
                val p = future.get()
                provider = p
                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                if (!p.hasCamera(selector)) { message = "Kamera tidak tersedia di perangkat ini."; return@addListener }
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.fromOrderedList(
                            listOf(Quality.FHD, Quality.HD, Quality.SD),
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                        )
                    ).build()
                val capture = VideoCapture.withOutput(recorder)
                p.unbindAll()
                p.bindToLifecycle(owner, selector, preview, capture)
                videoCapture = capture
                message = ""
            } catch (e: Exception) {
                message = "Kamera gagal dibuka. Tutup dan coba lagi."
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { recording?.stop() }
            runCatching { provider?.unbindAll() }
            videoCapture = null
        }
    }

    fun startRecording() {
        val capture = videoCapture ?: return
        if (recording != null) return
        val file = File(context.cacheDir, "livephoto_${System.currentTimeMillis()}.mp4")
        recording = runCatching {
            capture.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
                .start(ContextCompat.getMainExecutor(context)) { event ->
                    if (event is VideoRecordEvent.Finalize) {
                        recording = null
                        if (!event.hasError() && file.length() > 0) onCaptured(file)
                        else { runCatching { file.delete() }; message = "Rekaman gagal. Coba lagi." }
                    }
                }
        }.getOrElse { message = "Rekaman gagal dimulai."; null }
    }

    // Stop exactly 3 seconds after the recording started.
    LaunchedEffect(recording != null) {
        if (recording != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(LIVE_PHOTO_MS.toInt(), easing = LinearEasing))
            runCatching { recording?.stop() }
        } else progress.snapTo(0f)
    }

    Dialog(
        onDismissRequest = { if (recording == null) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (granted) AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            else Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (denied) "Izin kamera ditolak. Aktifkan lewat Pengaturan HP untuk membuat Foto Live." else "Meminta izin kamera...",
                    color = Color.White, fontSize = 15.sp
                )
            }
            Text(
                "Tutup", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(14.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = recording == null) { onClose() }.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (message.isNotBlank()) Text(message, color = Color(0xFFFF8FA3), fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
                else Text(
                    if (recording != null) "Merekam... tahan kamera diam" else "Ketuk untuk merekam 3 detik",
                    color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp)
                )
                Box(
                    Modifier.size(84.dp).clip(CircleShape).clickable(enabled = granted && videoCapture != null && recording == null) { startRecording() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        drawCircle(Color.White.copy(alpha = 0.35f), radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
                        drawArc(
                            CV.primary, -90f, 360f * progress.value, false,
                            topLeft = androidx.compose.ui.geometry.Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawCircle(
                            if (recording != null) CV.secondary else Color.White,
                            radius = size.minDimension / 2f - stroke * 2.2f
                        )
                    }
                }
            }
            Text(
                if (useFront) "Kamera belakang" else "Kamera depan", color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 52.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = recording == null) { useFront = !useFront }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
