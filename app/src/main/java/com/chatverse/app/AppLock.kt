package com.chatverse.app

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Optional app lock. When on, the app asks for the phone's fingerprint / face / PIN when it is
 * opened and again after it has been in the background for a short while.
 * Uses the platform BiometricPrompt (Android 10+) and only offers itself when the phone has a screen lock.
 */
internal object AppLock {
    var enabled by mutableStateOf(false)
    var locked by mutableStateOf(false)
    private var leftAt = 0L
    private const val GRACE_MS = 20_000L
    private const val PREFS = "chatverse_lock"

    fun supported(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    fun load(context: Context) {
        enabled = supported(context) &&
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", false)
        locked = enabled
    }

    fun setEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", on).apply()
        enabled = on
        if (!on) locked = false
    }

    fun onStop() { leftAt = SystemClock.elapsedRealtime() }

    fun onStart() {
        if (enabled && !locked && leftAt != 0L && SystemClock.elapsedRealtime() - leftAt > GRACE_MS) locked = true
    }

    /** Shows the system prompt. [onSuccess] runs only when the user really authenticated. */
    fun authenticate(context: Context, title: String, onSuccess: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        runCatching { prompt(context, title, onSuccess) }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun prompt(context: Context, title: String, onSuccess: () -> Unit) {
        val builder = BiometricPrompt.Builder(context).setTitle(title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        builder.build().authenticate(
            CancellationSignal(), context.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) { onSuccess() }
            }
        )
    }
}

/** Full-screen cover shown while the app is locked. */
@Composable
internal fun AppLockScreen() {
    val context = LocalContext.current
    val unlock = { AppLock.authenticate(context, "Buka ChatVerse") { AppLock.locked = false } }
    LaunchedEffect(AppLock.locked) { if (AppLock.locked) unlock() }
    Column(
        Modifier.fillMaxSize().background(CV.bg)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Mint, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(16.dp))
        Text("ChatVerse terkunci", color = CV.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFont)
        Spacer(Modifier.height(6.dp))
        Text(
            "Gunakan sidik jari, wajah, atau PIN HP untuk membuka.",
            color = CV.muted, fontSize = 14.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { unlock() },
            colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = CV.onPrimary)
        ) { Text("Buka kunci", fontWeight = FontWeight.Bold) }
    }
}
