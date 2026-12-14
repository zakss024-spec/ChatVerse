package com.chatverse.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * A row of solid, extruded letter plates, each hung from a metal rail on its own wire.
 *
 * It is a real (small) physics simulation, not a looping animation:
 *  - every plate is a damped pendulum with slightly different length, so the swing spreads out
 *    and dies down by itself,
 *  - plates push their neighbours a little (air / shared rail),
 *  - you can drag a finger through the word, tap a plate, or shake the phone to set them swinging,
 *  - when nothing moves the simulation goes to sleep and the word is perfectly still.
 * Colours are flat (warm off-white faces, one terracotta letter) with a fixed light from the top left.
 */
private class HangSim(val n: Int) {
    val theta = FloatArray(n)          // radians, positive = bottom swings to the right
    val omega = FloatArray(n)
    private val w0 = FloatArray(n) { 3.9f * (0.93f + 0.014f * it) }
    private val fired = BooleanArray(n)
    var time = 0f
    var shake = 0f
    var wake = true

    fun kick(i: Int, impulse: Float) { omega[i] += impulse; wake = true }

    fun asleep(): Boolean {
        if (wake) return false
        for (i in 0 until n) if (abs(theta[i]) > 0.0015f || abs(omega[i]) > 0.01f) return false
        return time > 1.5f
    }

    fun step(dt: Float) {
        time += dt
        for (i in 0 until n) if (!fired[i] && time > 0.45f + 0.07f * i) { omega[i] += 1.35f; fired[i] = true }
        val c = 0.62f
        val kc = 2.6f
        for (i in 0 until n) {
            val left = if (i > 0) theta[i - 1] else theta[i]
            val right = if (i < n - 1) theta[i + 1] else theta[i]
            val a = -w0[i] * w0[i] * sin(theta[i]) - c * omega[i] + kc * (left + right - 2f * theta[i]) - shake * 0.32f
            omega[i] += a * dt
        }
        for (i in 0 until n) theta[i] += omega[i] * dt
        shake *= 0.6f
        if (time > 2f) wake = false
    }
}

@Composable
fun HangingWordmark(
    word: String,
    accentIndex: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = remember { TextStyle(fontSize = 50.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.2).sp) }
    val n = word.length
    val sim = remember(word) { HangSim(n) }
    val tick = remember { mutableLongStateOf(0L) }
    val centers = remember(word) { FloatArray(n) }
    val layers = 8
    val stepPx = with(density) { 0.85.dp.toPx() }
    val padPx = with(density) { 14.dp.toPx() }
    val wire = 40.dp

    // Fixed-step physics driven by the display's frame clock; sleeps when the word is still.
    LaunchedEffect(sim) {
        var last = 0L
        while (true) {
            if (sim.asleep()) { kotlinx.coroutines.delay(100); last = 0L; continue }
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) {
                    var remaining = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    while (remaining > 0f) { val d = minOf(remaining, 1f / 120f); sim.step(d); remaining -= d }
                }
                last = now
                tick.longValue = now
            }
        }
    }

    // Shaking the phone swings the plates.
    DisposableEffect(sim) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var low = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val x = e.values[0]
                low += 0.12f * (x - low)
                val hp = x - low
                if (abs(hp) > 0.7f) { sim.shake += hp.coerceIn(-12f, 12f) * 0.25f; sim.wake = true }
            }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        if (sm != null && sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }

    fun nearest(x: Float): Int {
        var best = 0; var d = Float.MAX_VALUE
        for (i in 0 until n) { val dd = abs(centers[i] - x); if (dd < d) { d = dd; best = i } }
        return best
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .drawBehind {
                    tick.longValue // redraw the rail with the letters
                    if (centers.all { it == 0f }) return@drawBehind
                    val y = 2.dp.toPx()
                    drawLine(Color(0xFF8C8379), Offset(centers.first() - 26.dp.toPx(), y), Offset(centers.last() + 26.dp.toPx(), y), 3.dp.toPx(), StrokeCap.Round)
                    for (cx in centers) drawCircle(Color(0xFF5C554C), 2.4.dp.toPx(), Offset(cx, y))
                }
                .pointerInput(sim) {
                    detectDragGestures { change, drag ->
                        val reach = 52.dp.toPx()
                        for (i in 0 until n) {
                            val dx = (centers[i] - change.position.x) / reach
                            sim.kick(i, drag.x * 0.011f * exp(-dx * dx))
                        }
                    }
                }
                .pointerInput(sim) {
                    detectTapGestures { p ->
                        val i = nearest(p.x)
                        sim.kick(i, if (p.x < centers[i]) 2.1f else -2.1f)
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            word.forEachIndexed { i, ch ->
                val text = ch.toString()
                val layout = remember(text) { measurer.measure(text, style) }
                val shadowLayout = remember(text) {
                    measurer.measure(text, style.copy(shadow = Shadow(Color(0x73000000), Offset(14f, 20f), 26f)))
                }
                val wPx = layout.size.width + layers * stepPx + padPx * 2
                val hPx = layout.size.height + layers * stepPx + padPx * 2
                val isAccent = i == accentIndex
                val face = if (isAccent) accent else Color(0xFFF1E9DD)
                val faceShade = if (isAccent) Color(0xFFB9552F) else Color(0xFFC9BDAB)
                val sideNear = if (isAccent) Color(0xFF8A3F22) else Color(0xFF8F8576)
                val sideFar = if (isAccent) Color(0xFF4F2312) else Color(0xFF3F3A33)
                Column(
                    Modifier
                        .onGloballyPositioned { centers[i] = it.positionInParent().x + it.size.width / 2f }
                        .graphicsLayer {
                            tick.longValue
                            val t = sim.theta[i]
                            val appear = ((sim.time - 0.1f * i) / 0.5f).coerceIn(0f, 1f)
                            alpha = appear
                            // Positive theta swings the bottom to the right, which is a negative rotation.
                            rotationZ = -Math.toDegrees(t.toDouble()).toFloat()
                            rotationY = (sim.omega[i] * 6f).coerceIn(-11f, 11f)
                            cameraDistance = 22f * this.density
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(
                        Modifier.width(1.6.dp).height(wire).background(Color(0xFF8C8379))
                    )
                    Canvas(Modifier.size(with(density) { wPx.toDp() }, with(density) { hPx.toDp() }).padding(0.dp)) {
                        tick.longValue
                        val move = (abs(sim.omega[i]) * 0.10f + abs(sim.theta[i]) * 0.35f).coerceIn(0f, 0.4f)
                        val topLeft = Offset(padPx, padPx)
                        for (k in layers downTo 1) {
                            val f = k / layers.toFloat()
                            drawText(
                                if (k == layers) shadowLayout else layout,
                                color = lerp(sideNear, sideFar, f),
                                topLeft = topLeft + Offset(k * stepPx, k * stepPx)
                            )
                        }
                        // Face loses a little brightness while it turns away from the light.
                        drawText(layout, color = lerp(face, faceShade, move), topLeft = topLeft)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Chat tanpa nomor telepon.", color = Color(0xFF9B958C), fontSize = 14.sp)
    }
}
