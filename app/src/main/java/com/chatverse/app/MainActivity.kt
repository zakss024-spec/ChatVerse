package com.chatverse.app

import com.chatverse.app.ui.nav.LiquidGlassNavBar
import com.chatverse.app.ui.nav.NavDestination
import com.chatverse.app.ui.nav.tabTransition
import com.chatverse.app.ui.nav.GlassBackdrop
import com.smarttoolfactory.bubble.bubble
import com.chatverse.app.ui.nav.LiquidGlassBackground
import com.chatverse.app.ui.nav.LocalGlassBackdrop
import com.chatverse.app.ui.nav.glassSource
import com.chatverse.app.ui.nav.glassSurface
import com.chatverse.app.ui.nav.rememberGlassBackdrop

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.net.URLEncoder
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.snapshotFlow
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.animation.Crossfade
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateContentSize
import com.chatverse.app.ui.call.CallApi
import com.chatverse.app.ui.call.CallLauncher
import com.chatverse.app.ui.loading.ChatVerseLoading
import com.chatverse.app.ui.loading.ChatVerseWelcome
import com.chatverse.app.ui.call.CallOverlay
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Download
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


private val httpClient = OkHttpClient()
private val jsonType = "application/json; charset=utf-8".toMediaType()

private data class UploadedChatMedia(val path: String, val mimeType: String, val size: Long, val name: String)

private suspend fun uploadChatMedia(context: Context, accessToken: String, conversationId: String, userId: String, uri: Uri, viewOnce: Boolean = false): UploadedChatMedia? =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: return@withContext null
        if (mime !in setOf("image/jpeg", "image/png", "image/webp", "video/mp4", "application/pdf")) return@withContext null
        if (viewOnce && !mime.startsWith("image/")) return@withContext null
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > 20 * 1024 * 1024) return@withContext null
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: return@withContext null
        if (bytes.isEmpty()) return@withContext null
        val rawName = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: "attachment"
        val safeName = rawName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "attachment" }
        val path = "$conversationId/$userId/${System.currentTimeMillis()}_" + (if (viewOnce) "once_" else "") + safeName
        val encodedPath = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val request = Request.Builder().url(BuildConfig.SUPABASE_URL + "/storage/v1/object/chat-media/" + encodedPath)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken").addHeader("Content-Type", mime)
            .addHeader("x-upsert", "false").post(bytes.toRequestBody(mime.toMediaType())).build()
        httpClient.newCall(request).execute().use { response -> if (!response.isSuccessful) return@withContext null }
        UploadedChatMedia(path, mime, bytes.size.toLong(), safeName)
    }

private suspend fun deleteUploadedChatMedia(accessToken: String, path: String): Boolean =
    withContext(Dispatchers.IO) {
        val encodedPath = path.split("/").joinToString("/") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        val request = Request.Builder()
            .url(BuildConfig.SUPABASE_URL + "/storage/v1/object/chat-media/" + encodedPath)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        runCatching {
            httpClient.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

private suspend fun sendUploadedMedia(accessToken: String, conversationId: String, myUserId: String, uploaded: UploadedChatMedia): String? {
    val type = when {
        uploaded.mimeType.startsWith("image/") -> "image"
        uploaded.mimeType.startsWith("video/") -> "video"
        else -> "file"
    }
    val body = JSONObject().put("conversation_id", conversationId).put("sender_id", myUserId)
        .put("message_type", type).put("content", uploaded.name).put("media_path", uploaded.path)
        .put("media_mime_type", uploaded.mimeType).put("media_size_bytes", uploaded.size)
    val sent = supabaseCall("/rest/v1/messages?select=id", accessToken, "POST", body, true)
    return if (sent.first in 200..299) {
        val messageId = org.json.JSONArray(sent.second).optJSONObject(0)?.optString("id").orEmpty()
        notifyConversationMembers(accessToken, conversationId, messageId)
        null
    } else {
        deleteUploadedChatMedia(accessToken, uploaded.path)
        "Pesan gagal dikirim (" + sent.first + ")."
    }
}

private suspend fun sendStickerMessage(accessToken: String, conversationId: String, myUserId: String, bytes: ByteArray): String? {
    val path = uploadChatBytes(accessToken, conversationId, myUserId, bytes, "image/png", "sticker_${System.currentTimeMillis()}.png")
        ?: return "Sticker gagal diunggah."
    return sendUploadedMedia(accessToken, conversationId, myUserId, UploadedChatMedia(path, "image/png", bytes.size.toLong(), "Stiker"))
}

private suspend fun sendVoiceMessage(accessToken: String, conversationId: String, myUserId: String, bytes: ByteArray, millis: Long): String? {
    val path = uploadChatBytes(accessToken, conversationId, myUserId, bytes, "audio/mp4", "voice_${System.currentTimeMillis()}.m4a")
        ?: return "Voice note gagal diunggah."
    val seconds = (millis / 1000).toInt()
    val label = "Pesan suara (${seconds / 60}:${"%02d".format(seconds % 60)})"
    return sendUploadedMedia(accessToken, conversationId, myUserId, UploadedChatMedia(path, "audio/mp4", bytes.size.toLong(), label))
}

private suspend fun openChatMedia(context: Context, accessToken: String, path: String): Boolean =
    withContext(Dispatchers.IO) {
        val encodedPath = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val body = JSONObject().put("expiresIn", 3600).toString().toRequestBody(jsonType)
        val request = Request.Builder().url(BuildConfig.SUPABASE_URL + "/storage/v1/object/sign/chat-media/" + encodedPath)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY).addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json").post(body).build()
        val signedUrl = httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext false
            val json = JSONObject(response.body?.string().orEmpty())
            val value = json.optString("signedURL").ifBlank { json.optString("signedUrl") }
            if (value.startsWith("http")) value else BuildConfig.SUPABASE_URL + value
        }
        withContext(Dispatchers.Main) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        }
    }

internal suspend fun supabaseCall(path: String, token: String, method: String = "GET", payload: JSONObject? = null, returnRepresentation: Boolean = false): Pair<Int, String> {
    val currentToken = SessionRefresh.accessToken.ifBlank { token }
    val first = supabaseCallOnce(path, currentToken, method, payload, returnRepresentation)
    if (first.first != 401) return first
    val renewed = SessionRefresh.refresh(currentToken) ?: return first
    return supabaseCallOnce(path, renewed, method, payload, returnRepresentation)
}

private suspend fun supabaseCallOnce(path: String, token: String, method: String = "GET", payload: JSONObject? = null, returnRepresentation: Boolean = false): Pair<Int, String> =
    withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(BuildConfig.SUPABASE_URL + path)
            .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .addHeader("Authorization", "Bearer " + token)
            .addHeader("Content-Type", "application/json")
        when (method) {
            "PATCH" -> builder.patch((payload ?: JSONObject()).toString().toRequestBody(jsonType))
            "POST" -> {
                if (returnRepresentation) builder.addHeader("Prefer", "return=representation")
                builder.post((payload ?: JSONObject()).toString().toRequestBody(jsonType))
            }
            "UPSERT" -> {
                builder.addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                builder.post((payload ?: JSONObject()).toString().toRequestBody(jsonType))
            }
            "DELETE" -> builder.delete()
            else -> builder.get()
        }
        httpClient.newCall(builder.build()).execute().use { response ->
            response.code to response.body?.string().orEmpty()
        }
    }

internal suspend fun notifyConversationMembers(accessToken: String, conversationId: String, messageId: String) {
    if (accessToken.isBlank() || conversationId.isBlank() || messageId.isBlank()) return
    runCatching {
        val payload = JSONObject()
            .put("conversation_id", conversationId)
            .put("message_id", messageId)
        val result = supabaseCall("/functions/v1/send-chat-notification", accessToken, "POST", payload)
        if (result.first !in 200..299) {
            android.util.Log.w("ChatVerseFCM", "Push request failed: HTTP ${result.first}")
        }
    }.onFailure {
        android.util.Log.w("ChatVerseFCM", "Push request unavailable", it)
    }
}

private suspend fun registerPushToken(context: Context, accessToken: String) {
    runCatching {
        val token = com.chatverse.app.push.ChatVersePush.currentToken() ?: return
        val me = supabaseCall("/auth/v1/user", accessToken)
        if (me.first !in 200..299) return
        val userId = JSONObject(me.second).optString("id")
        if (userId.isBlank()) return
        val deviceId = android.provider.Settings.Secure
            .getString(context.contentResolver, android.provider.Settings.Secure.ANDROID_ID)
            .orEmpty().ifBlank { "android" }
        val body = JSONObject()
            .put("user_id", userId)
            .put("token", token)
            .put("device_id", deviceId)
            .put("platform", "android")
            .put("data_push", true)
            .put("updated_at", java.time.Instant.now().toString())
        val result = supabaseCall("/rest/v1/device_push_tokens?on_conflict=user_id,device_id", accessToken, "UPSERT", body)
        if (result.first !in 200..299) {
            android.util.Log.w("ChatVerseFCM", "Token registration failed: HTTP ${result.first}")
        }
    }.onFailure {
        android.util.Log.w("ChatVerseFCM", "Token registration unavailable", it)
    }
}

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp = 64.dp) {
    androidx.compose.foundation.Image(
        painter = painterResource(id = R.drawable.chatverse_logo),
        contentDescription = "ChatVerse",
        modifier = Modifier.size(size)
    )
}

@Composable
private fun AuthGate() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sessionStore = remember { SecureSessionStore(context) }
    var restoredSession by remember { mutableStateOf(sessionStore.load()) }
    var accessToken by remember { mutableStateOf(restoredSession?.accessToken) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var isRegister by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var pendingLogin by remember { mutableStateOf<PendingLogin?>(null) }
    val focusManager = LocalFocusManager.current
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var sessionLoading by remember { mutableStateOf(accessToken != null) }
    var showWelcomeIntro by remember { mutableStateOf(accessToken != null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        context.getSharedPreferences("chatverse_push_state", Context.MODE_PRIVATE)
            .edit().putBoolean("notification_permission_asked", true).apply()
        if (!granted) message = "Notifikasi bisa diaktifkan kapan saja melalui pengaturan aplikasi."
    }
    var updateCheckFinished by remember { mutableStateOf(accessToken == null) }
    var availableUpdate by remember { mutableStateOf<ChatVerseUpdateInfo?>(null) }
    var updateDismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        SessionRefresh.onRenewed = { access, refresh ->
            runCatching {
                sessionStore.save(access, refresh)
                restoredSession = StoredSession(access, refresh)
            }.onFailure {
                android.util.Log.e("ChatVerseAuth", "Unable to persist refreshed session", it)
            }
        }
        SessionRefresh.onInvalid = {
            sessionStore.clear()
            restoredSession = null
            accessToken = null
        }
    }
    LaunchedEffect(accessToken, restoredSession?.refreshToken) {
        val currentAccess = accessToken
        val currentRefresh = restoredSession?.refreshToken.orEmpty()
        if (!currentAccess.isNullOrBlank()) {
            SessionRefresh.set(currentAccess, currentRefresh)
        } else {
            SessionRefresh.clear()
        }
    }

    LaunchedEffect(Unit) {
        if (accessToken != null) {
            val savedRefreshToken = restoredSession?.refreshToken
            if (savedRefreshToken.isNullOrBlank()) {
                sessionStore.clear()
                restoredSession = null
                accessToken = null
            } else {
                try {
                    val refreshPayload = JSONObject().put("refresh_token", savedRefreshToken)
                    val refreshRequest = Request.Builder()
                        .url(BuildConfig.SUPABASE_URL + "/auth/v1/token?grant_type=refresh_token")
                        .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                        .addHeader("Content-Type", "application/json")
                        .post(refreshPayload.toString().toRequestBody(jsonType))
                        .build()
                    val refreshResult = withContext(Dispatchers.IO) {
                        httpClient.newCall(refreshRequest).execute().use { response ->
                            val body = response.body?.string().orEmpty()
                            Triple(response.code, response.isSuccessful, runCatching { JSONObject(body) }.getOrNull())
                        }
                    }
                    val renewedAccess = refreshResult.third?.optString("access_token").orEmpty()
                    val renewedRefresh = refreshResult.third?.optString("refresh_token").orEmpty()
                    if (refreshResult.second && renewedAccess.isNotBlank()) {
                        val refresh = renewedRefresh.ifBlank { savedRefreshToken }
                        sessionStore.save(renewedAccess, refresh)
                        restoredSession = StoredSession(renewedAccess, refresh)
                        accessToken = renewedAccess
                    } else if (refreshResult.first in 400..499) {
                        sessionStore.clear()
                        restoredSession = null
                        accessToken = null
                    }
                } catch (_: Exception) {
                    // Keep the stored session during temporary network failures.
                }
            }
        }
        sessionLoading = false
    }

    LaunchedEffect(accessToken) {
        if (accessToken.isNullOrBlank()) {
            updateCheckFinished = true
            availableUpdate = null
            updateDismissed = false
        } else {
            updateCheckFinished = false
            val update = checkChatVerseUpdate()
            availableUpdate = update
            val dismissedVersion = context.getSharedPreferences("chatverse_update_state", Context.MODE_PRIVATE)
                .getInt("dismissed_version_code", -1)
            updateDismissed = update != null && !update.isMandatory &&
                dismissedVersion >= update.versionCode
            updateCheckFinished = true
        }
    }

    if (sessionLoading) {
        ChatVerseLoading()
        return
    }

    if (accessToken != null) {
        if (!updateCheckFinished) {
            ChatVerseLoading()
            return
        }
        if (showWelcomeIntro) {
            ChatVerseWelcome(onFinished = {
                showWelcomeIntro = false
                val prefs = context.getSharedPreferences("chatverse_push_state", Context.MODE_PRIVATE)
                val alreadyAsked = prefs.getBoolean("notification_permission_asked", false)
                if (!alreadyAsked && android.os.Build.VERSION.SDK_INT >= 33 &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.POST_NOTIFICATIONS
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else if (!alreadyAsked) {
                    prefs.edit().putBoolean("notification_permission_asked", true).apply()
                }
            })
            return
        }
        val pendingUpdate = availableUpdate
        if (pendingUpdate != null && !updateDismissed) {
            ChatVerseUpdateDialog(
                update = pendingUpdate,
                onLater = {
                    if (!pendingUpdate.isMandatory) {
                        context.getSharedPreferences("chatverse_update_state", Context.MODE_PRIVATE)
                            .edit()
                            .putInt("dismissed_version_code", pendingUpdate.versionCode)
                            .apply()
                        updateDismissed = true
                    }
                }
            )
            return
        }
        ChatVerseApp(accessToken = accessToken.orEmpty(), onLogout = {
            ChatVerseAnalytics.reset()
            SessionRefresh.clear()
            sessionStore.clear()
            restoredSession = null
            accessToken = null
            showWelcomeIntro = false
            availableUpdate = null
            updateDismissed = false
        })
        return
    }

    var errorTick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        LoginSounds.warmUp(context)
    }
    LoginMusicEffect(context, muted = false)
    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            errorTick++
            LoginSounds.play(context, R.raw.login_error, 0.7f)
        }
    }
    val shake = rememberShake(errorTick)
    Box(Modifier.fillMaxSize().background(Color(0xFF0A0C12))) {
        GlitchWordmark(Modifier.align(Alignment.TopCenter).zIndex(1f).statusBarsPadding().padding(top = 36.dp))
        Column(
            modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 220.dp, bottom = 92.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.then(rememberFade(180)).then(shake).fillMaxWidth().animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(if (isRegister) "Buat akun" else "Masuk",
                    color = CV.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFont)
                OutlinedTextField(
                    value = username,
                    onValueChange = { value -> username = AuthValidation.normalizeUsername(value) },
                    label = { Text("Username") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Mint, unfocusedBorderColor = CV.border, focusedContainerColor = Mint.copy(alpha = 0.06f),
                        focusedLabelColor = Mint, unfocusedLabelColor = Muted, cursorColor = Mint
                    )
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it.take(128) }, label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (isRegister) ImeAction.Next else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        onDone = { focusManager.clearFocus() }
                    ),
                    trailingIcon = {
                        Text(
                            if (showPassword) "Sembunyi" else "Lihat", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(end = 6.dp).clip(RoundedCornerShape(8.dp))
                                .clickable { showPassword = !showPassword }.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Mint, unfocusedBorderColor = CV.border, focusedContainerColor = Mint.copy(alpha = 0.06f),
                        focusedLabelColor = Mint, unfocusedLabelColor = Muted, cursorColor = Mint
                    )
                )
                if (isRegister) OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it.take(128) },
                    label = { Text("Konfirmasi password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = Mint, unfocusedBorderColor = CV.border, focusedContainerColor = Mint.copy(alpha = 0.06f),
                        focusedLabelColor = Mint, unfocusedLabelColor = Muted, cursorColor = Mint
                    )
                )
                if (message.isNotBlank()) Text(
                    message, fontSize = 13.sp,
                    color = if (busy || message.startsWith("Menghubungkan")) Muted else Color(0xFFFF8FA3),
                    modifier = Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite }
                )
                Button(
                    onClick = {
                        when {
                            !AuthValidation.isValidUsername(username.trim()) ->
                                message = "Username harus 3–30 karakter: huruf besar/kecil, angka, titik, atau garis bawah."
                            !AuthValidation.isValidPassword(password) ->
                                message = "Password harus 8–128 karakter."
                            isRegister && !AuthValidation.passwordsMatch(password, confirmPassword) ->
                                message = "Konfirmasi password belum cocok."
                            else -> {
                                busy = true
                                message = "Menghubungkan ke ChatVerse..."
                                val payload = JSONObject()
                                    .put("action", if (isRegister) "register" else "login")
                                    .put("username", username.trim())
                                    .put("password", password)
                                    .put("device", android.os.Build.MODEL.orEmpty())
                                    .put("device_id", DeviceIdentity.id(context))
                                val request = Request.Builder()
                                    .url(BuildConfig.SUPABASE_URL + "/functions/v1/username-auth")
                                    .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                                    .addHeader("Content-Type", "application/json")
                                    .post(payload.toString().toRequestBody(jsonType))
                                    .build()
                                httpClient.newCall(request).enqueue(object : Callback {
                                    override fun onFailure(call: Call, e: IOException) {
                                        (context as? ComponentActivity)?.runOnUiThread {
                                            busy = false
                                            message = "Koneksi gagal. Periksa internet lalu coba lagi."
                                        }
                                    }
                                    override fun onResponse(call: Call, response: Response) {
                                        val body = response.body?.string().orEmpty()
                                        val result = runCatching { JSONObject(body) }.getOrNull()
                                        val token = result?.optString("access_token").orEmpty()
                                        val refreshToken = result?.optString("refresh_token").orEmpty()
                                        (context as? ComponentActivity)?.runOnUiThread {
                                            busy = false
                                            if (response.code == 202 && result?.optString("status") == "pending_approval") {
                                                pendingLogin = PendingLogin(
                                                    result.optString("request_id"), result.optString("poll_secret"),
                                                    username.trim().lowercase(), password, result.optString("email_masked")
                                                )
                                                message = ""
                                                return@runOnUiThread
                                            }
                                            if (response.isSuccessful && token.isNotBlank() && refreshToken.isNotBlank()) {
                                                try {
                                                    sessionStore.save(token, refreshToken)
                                                    restoredSession = StoredSession(token, refreshToken)
                                                    accessToken = token
                                                    showWelcomeIntro = true
                                                    LoginSounds.play(context, R.raw.login_success)
                                                    ChatVerseAnalytics.capture(if (isRegister) "account_registered" else "account_login_succeeded")
                                                } catch (_: Exception) {
                                                    message = "Sesi tidak dapat disimpan dengan aman. Coba lagi."
                                                    return@runOnUiThread
                                                }
                                                password = ""
                                                confirmPassword = ""
                                                message = ""
                                            } else {
                                                ChatVerseAnalytics.capture("auth_flow_failed", mapOf("flow" to if (isRegister) "register" else "login"))
                                                message = result?.optString("error")?.takeIf { it.isNotBlank() }
                                                    ?: "Autentikasi gagal. Periksa username dan password."
                                            }
                                        }
                                    }
                                })
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = AccentThemeState.onAccent,
                        disabledContainerColor = Mint.copy(alpha = 0.6f), disabledContentColor = AccentThemeState.onAccent)
                ) {
                    if (busy) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), color = AccentThemeState.onAccent, strokeWidth = 2.dp)
                        Spacer(Modifier.width(9.dp))
                    }
                    Text(if (busy) "Menghubungkan..." else if (isRegister) "Buat akun" else "Masuk",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                TextButton(onClick = { LoginSounds.play(context, R.raw.ui_tap, 0.5f); isRegister = !isRegister; message = ""; confirmPassword = "" },
                    modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(if (isRegister) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar",
                        color = Cyan, fontSize = 13.sp)
                }
            }
        }
        DeveloperTikTokLinks(
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        pendingLogin?.let { pending ->
            PendingLoginDialog(
                requestId = pending.id, secret = pending.secret, username = pending.username,
                password = pending.password, emailMasked = pending.emailMasked,
                onSuccess = { token, refresh ->
                    try {
                        sessionStore.save(token, refresh)
                        restoredSession = StoredSession(token, refresh)
                        accessToken = token
                        showWelcomeIntro = true
                        LoginSounds.play(context, R.raw.login_success)
                        ChatVerseAnalytics.capture("account_login_succeeded")
                        pendingLogin = null
                        password = ""
                        message = ""
                    } catch (_: Exception) {
                        pendingLogin = null
                        message = "Sesi tidak dapat disimpan dengan aman. Coba lagi."
                    }
                },
                onCancel = { pendingLogin = null; message = "" }
            )
        }
    }
}

private class PendingLogin(val id: String, val secret: String, val username: String, val password: String, val emailMasked: String)
@Composable
private fun DeveloperTikTokLinks(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val developers = listOf(
        "ZAKSS" to "zakssstecuyy",
        "DAKA" to "dakaaaaa15",
        "NATHAN" to "nthnbvrdo"
    )
    val glassShape = RoundedCornerShape(17.dp)

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        developers.forEach { (name, username) ->
            Box(
                modifier = Modifier.weight(1f)
                    .height(72.dp)
                    .shadow(13.dp, glassShape, clip = false, ambientColor = Mint.copy(alpha = 0.16f), spotColor = Color.Black.copy(alpha = 0.48f))
                    .clip(glassShape)
                    .background(Color(0xCC2A2522))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), glassShape)
                    .clickable { openTikTokProfile(context, username) },
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.fillMaxWidth().height(1.dp).align(Alignment.TopCenter)
                            .background(Color.White.copy(alpha = 0.22f))
                    )
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = "TikTok $name",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp, maxLines = 1)
                        Text("@$username", color = Color(0xFFD9D2C8), fontSize = 8.sp, maxLines = 1)
                    }
                    Text(
                        "TIKTOK",
                        color = Mint.copy(alpha = 0.95f),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                    )
                }
            }
        }
    }
}
private fun openTikTokProfile(context: Context, username: String) {
    val profileUri = Uri.parse("https://www.tiktok.com/@$username")
    val appIntent = Intent(Intent.ACTION_VIEW, profileUri).apply {
        setPackage("com.zhiliaoapp.musically")
    }
    val openedInApp = runCatching {
        context.startActivity(appIntent)
    }.isSuccess

    if (!openedInApp) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, profileUri))
        }
    }
}

internal val Night = Color(0xFF000000)
internal val Panel: Color
    get() = if (LiquidGlassState.enabled) Color(0xE6262220) else CV.surface
internal object AppearanceState {
    var background by mutableStateOf(Color(0xFF0A0C12))
}
internal object LiquidGlassState {
    var enabled by mutableStateOf(false)
    /** Pengali keburaman kaca: 0 = tanpa blur, 1 = bawaan, 2 = dua kali lebih buram. */
    var blurScale by mutableStateOf(1f)
    /** 0 = tampilan bawaan, 1 = paling realistis (pembiasan tepi lebih kuat, kaca lebih bening, kilau lebih tajam). */
    var realism by mutableStateOf(0f)

    fun load(context: Context) {
        val p = context.getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE)
        blurScale = p.getFloat("glass_blur_scale", 1f).coerceIn(0f, 2f)
        realism = p.getFloat("glass_realism", 0f).coerceIn(0f, 1f)
    }

    fun save(context: Context) {
        context.getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE).edit()
            .putFloat("glass_blur_scale", blurScale).putFloat("glass_realism", realism).apply()
    }
}
private fun applyLiquidGlassPalette(context: Context, enabled: Boolean) {
    LiquidGlassState.enabled = enabled
    if (enabled) {
        // Secret appearance: near-black canvas, charcoal surfaces, lavender active controls.
        AppearanceState.background = Color(0xFF0A0C12)
        AccentThemeState.accent = Color(0xFF22E5F0)
    } else {
        // Original standard ChatVerse palette remains unchanged.
        AppearanceState.background = Color(0xFF0A0C12)
        AccentThemeState.accent = Color(0xFF22E5F0)
    }
    context.getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("liquid_glass_enabled", enabled)
        .putString("background_hex", accentColorHex(AppearanceState.background))
        .putString("accent_hex", accentColorHex(AccentThemeState.accent))
        .apply()
}
private fun hasReadableWhiteText(background: Color): Boolean {
    fun linearize(channel: Float): Float =
        if (channel <= 0.04045f) channel / 12.92f
        else Math.pow(((channel + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()

    val luminance = 0.2126f * linearize(background.red) +
        0.7152f * linearize(background.green) +
        0.0722f * linearize(background.blue)
    return luminance <= 0.18f
}

internal object AccentThemeState {
    var accent by mutableStateOf(Color(0xFF22E5F0))
    val onAccent: Color
        get() {
            val luminance = accent.red * 0.2126f + accent.green * 0.7152f + accent.blue * 0.0722f
            return if (luminance > 0.52f) Night else Color.White
        }
}
internal val Mint: Color get() = AccentThemeState.accent
internal val Cyan = Color(0xFFFF2E97)
internal val Muted = Color(0xFF8A94AD)

private fun parseAccentColor(value: String): Color? {
    val normalized = value.trim().let { if (it.startsWith("#")) it else "#$it" }
    val argb = runCatching { android.graphics.Color.parseColor(normalized) }.getOrNull() ?: return null
    return Color(
        android.graphics.Color.red(argb) / 255f,
        android.graphics.Color.green(argb) / 255f,
        android.graphics.Color.blue(argb) / 255f,
        1f
    )
}

private fun accentColorHex(color: Color): String {
    val red = (color.red * 255).toInt().coerceIn(0, 255)
    val green = (color.green * 255).toInt().coerceIn(0, 255)
    val blue = (color.blue * 255).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(red, green, blue)
}


class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { RemoteConfig.refresh(applicationContext) }
        AppLock.onStart()
        com.chatverse.app.push.AppForeground.started = true
        runCatching {
            getSystemService(android.app.NotificationManager::class.java)
                ?.cancel(com.chatverse.app.push.ChatVersePush.CALL_NOTIFICATION_ID)
        }
    }
    override fun onStop() {
        com.chatverse.app.push.AppForeground.started = false
        AppLock.onStop()
        super.onStop()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        InviteState.handle(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ChatVerseUpdateNotifications.schedule(this)
        RemoteConfig.load(this)
        InviteState.handle(intent)
        val themePrefs = getSharedPreferences("chatverse_theme", Context.MODE_PRIVATE)
        LiquidGlassState.enabled = themePrefs.getBoolean("liquid_glass_enabled", false)
        LiquidGlassState.load(this)
        if (LiquidGlassState.enabled) {
            AppearanceState.background = Color(0xFF0A0C12)
            AccentThemeState.accent = Color(0xFF22E5F0)
        } else {
            themePrefs.getString("accent_hex", null)?.let { parseAccentColor(it)?.let { color -> AccentThemeState.accent = color } }
        }
        if (LiquidGlassState.enabled) {
            AppearanceState.background = Color(0xFF0A0C12)
            AccentThemeState.accent = Color(0xFF22E5F0)
        } else if (!themePrefs.getBoolean("black_glass_default_v1", false)) {
            AppearanceState.background = Color(0xFF0A0C12)
            themePrefs.edit()
                .putString("background_hex", "#12100F")
                .putBoolean("black_glass_default_v1", true)
                .apply()
        } else {
            themePrefs.getString("background_hex", null)?.let { parseAccentColor(it)?.let { color -> AppearanceState.background = color } }
        }
        if (!themePrefs.getBoolean("warm_mineral_v070", false)) {
            // v0.7.0 palette: move people still on the old mint/lavender defaults to the new look,
            // but keep any colour they picked themselves.
            val oldDefaults = setOf("#68E5C1", "#D9B8F5")
            val saved = themePrefs.getString("accent_hex", null)?.uppercase()
            if (saved == null || saved in oldDefaults) {
                AccentThemeState.accent = Color(0xFF22E5F0)
                AppearanceState.background = Color(0xFF0A0C12).takeIf { LiquidGlassState.enabled } ?: Color(0xFF0A0C12)
                themePrefs.edit()
                    .putString("accent_hex", accentColorHex(AccentThemeState.accent))
                    .putString("background_hex", accentColorHex(AppearanceState.background))
                    .apply()
            }
            themePrefs.edit().putBoolean("warm_mineral_v070", true).apply()
        }
        if (!themePrefs.getBoolean("neon_night_v090", false)) {
            // v0.9.0 "Neon Night": everyone on the old warm defaults moves to the new palette,
            // a colour the user picked themselves is kept.
            val warm = setOf("#E0794F", "#68E5C1", "#D9B8F5")
            val saved = themePrefs.getString("accent_hex", null)?.uppercase()
            if (saved == null || saved in warm) AccentThemeState.accent = CV.primary
            AppearanceState.background = CV.bg
            themePrefs.edit()
                .putString("accent_hex", accentColorHex(AccentThemeState.accent))
                .putString("background_hex", accentColorHex(AppearanceState.background))
                .putBoolean("neon_night_v090", true).apply()
        }
        ChatThemes.load(this)
        if (!themePrefs.getBoolean("appearance_from_theme_v095", false)) {
            // Accent and background are no longer separate settings; they follow the chat theme.
            ChatThemes.apply(this, ChatThemes.current)
            themePrefs.edit().putBoolean("appearance_from_theme_v095", true).apply()
        }
        AppLock.load(this)
        StarStore.load(this)
        A11yState.load(this)
        ChatLocks.load(this)
        DataSaver.load(this)
        setContent {
            MaterialTheme(
                typography = chatVerseTypography(),
                colorScheme = if (Light.on) androidx.compose.material3.lightColorScheme(
                    primary = Mint,
                    secondary = Cyan,
                    background = CV.bg,
                    surface = CV.surface,
                    onPrimary = AccentThemeState.onAccent,
                    onBackground = CV.text,
                    onSurface = CV.text,
                    surfaceVariant = CV.surfaceHigh,
                    outlineVariant = CV.border,
                    error = CV.danger,
                    onSurfaceVariant = Muted,
                ) else androidx.compose.material3.darkColorScheme(
                    primary = Mint,
                    secondary = Cyan,
                    background = Night,
                    surface = Panel,
                    onPrimary = AccentThemeState.onAccent,
                    onSecondary = Night,
                    onBackground = CV.text,
                    onSurface = CV.text,
                    surfaceVariant = CV.surfaceHigh,
                    outlineVariant = CV.border,
                    error = CV.danger,
                    onSurfaceVariant = Muted,
                    outline = Muted.copy(alpha = 0.65f)
                )
            ) {
                val view = androidx.compose.ui.platform.LocalView.current
                androidx.compose.runtime.SideEffect {
                    val window = (view.context as? android.app.Activity)?.window
                    if (window != null) {
                        val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = Light.on
                        controller.isAppearanceLightNavigationBars = Light.on
                    }
                }
                val baseDensity = androidx.compose.ui.platform.LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(baseDensity.density, baseDensity.fontScale * A11yState.textScale)
                ) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        AuthGate()
                        CrashReportDialog()
                        if (AppLock.locked) AppLockScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatVerseApp(accessToken: String, onLogout: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        ChatVerseAppContent(accessToken, onLogout)
        CallOverlay(accessToken)
        LoginApprovalWatcher(accessToken)
        if (InviteState.pendingCode.isNotBlank()) InviteJoinDialog(accessToken, InviteState.pendingCode) { InviteState.pendingCode = "" }
        val deviceContext = androidx.compose.ui.platform.LocalContext.current
        LaunchedEffect(accessToken) { DeviceIdentity.registerCurrent(deviceContext, accessToken) }
    }
}

/** Tab-bar badge counts shared between screens and the floating tab bar. */
private object NavBadges {
    var chats by androidx.compose.runtime.mutableIntStateOf(0)
}

@Composable
private fun ChatVerseAppContent(accessToken: String, onLogout: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(3) }
    val navPosition = remember { androidx.compose.runtime.mutableFloatStateOf(3f) }
    var pendingChatUsername by remember { mutableStateOf<String?>(null) }
    val glassBackdrop = rememberGlassBackdrop()
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val pushContext = androidx.compose.ui.platform.LocalContext.current
    // True while a conversation is open: like WhatsApp, the tab bar and top bar get out of the way.
    var chatOpen by remember { mutableStateOf(false) }
    val navbarShown = !imeVisible && !chatOpen
    LaunchedEffect(selectedTab, navbarShown) {
        // The tab bar drives the page position; while it is hidden just follow the selection.
        if (!navbarShown) navPosition.floatValue = selectedTab.toFloat()
    }
    LaunchedEffect(accessToken) {
        registerPushToken(pushContext, accessToken)
    }
    val chatBadge = NavBadges.chats
    val navDestinations = remember(chatBadge) {
        listOf(
            NavDestination("Pembaruan", Icons.Outlined.DonutLarge, selectedIcon = Icons.Filled.DonutLarge),
            NavDestination("Panggilan", Icons.Outlined.Call, selectedIcon = Icons.Filled.Call),
            NavDestination("Komunitas", Icons.Outlined.Groups, selectedIcon = Icons.Filled.Groups),
            NavDestination("Chat", Icons.Outlined.ChatBubbleOutline, badge = chatBadge, selectedIcon = Icons.Filled.ChatBubble),
            NavDestination("Pengaturan", Icons.Outlined.Settings, selectedIcon = Icons.Filled.Settings)
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppearanceState.background
    ) {
        CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
        // Ganti mode (standar <-> liquid glass) membangun ulang seluruh tampilan, bukan mengubahnya di tempat:
        // mengubah cabang tata letak sambil mengukur memicu "LayoutNode should be attached to an owner".
        androidx.compose.runtime.key(LiquidGlassState.enabled) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (LiquidGlassState.enabled) Modifier.glassSource(glassBackdrop) else Modifier)
            ) {
                if (LiquidGlassState.enabled) {
                    LiquidGlassBackground(
                        base = AppearanceState.background,
                        accent = AccentThemeState.accent,
                        modifier = Modifier.fillMaxSize(),
                        animated = false
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(AppearanceState.background))
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, top = if (chatOpen) 8.dp else if (LiquidGlassState.enabled) 76.dp else 12.dp, bottom = if (chatOpen) 6.dp else if (imeVisible || LiquidGlassState.enabled) 0.dp else 100.dp)
                ) {
                if (!LiquidGlassState.enabled && !chatOpen) Header(onProfileClick = { selectedTab = 4 })
                // Layar berada DI DALAM lapisan sumber kaca. Permukaan kaca di dalamnya tidak boleh membaca lapisan
                // yang sama (lapisan itu berisi dirinya sendiri), karena pohon render jadi berulang tanpa henti dan
                // RenderThread kehabisan stack (SIGSEGV di RenderNode::prepareTreeImpl). Di dalam layar, kaca
                // jadi permukaan solid; hanya bar bawah dan header di luar sumber yang memakai backdrop.
                val renderTab: @Composable (Int) -> Unit = { tab ->
                    CompositionLocalProvider(LocalGlassBackdrop provides null) {
                    when (tab) {
                        3 -> ChatsHubScreen(
                            accessToken = accessToken,
                            initialSearchUsername = pendingChatUsername,
                            onInitialSearchHandled = { pendingChatUsername = null },
                            onConversationOpenChange = { chatOpen = it }
                        )
                        0 -> UpdatesScreen(accessToken)
                        2 -> CommunitiesScreen(accessToken)
                        1 -> CallsScreen(accessToken)
                        else -> ProfileScreen(
                            accessToken,
                            onLogout,
                            onDeveloperContactClick = {
                                pendingChatUsername = "ZakssX"
                                selectedTab = 3
                            }
                        )
                    }
                    }
                }
                if (LiquidGlassState.enabled) {
                    // Halaman mengikuti gelembung kaca frame demi frame. Memakai HorizontalPager bawaan
                    // Compose (lazy layout) supaya halaman dipasang dan dilepas dengan aman; sebelumnya
                    // dirakit manual dan bisa memicu "LayoutNode should be attached to an owner".
                    val pagerState = androidx.compose.foundation.pager.rememberPagerState(initialPage = selectedTab.coerceIn(0, 4)) { 5 }
                    LaunchedEffect(pagerState) {
                        snapshotFlow { navPosition.floatValue }.collectLatest { pos ->
                            val clamped = pos.coerceIn(0f, 4f)
                            val page = clamped.roundToInt().coerceIn(0, 4)
                            pagerState.scrollToPage(page, (clamped - page).coerceIn(-0.5f, 0.5f))
                        }
                    }
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        userScrollEnabled = false,
                        beyondViewportPageCount = 0,
                        key = { it }
                    ) { page -> renderTab(page) }
                } else {
                    AnimatedContent(
                        targetState = selectedTab,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = { tabTransition() },
                        label = "mainTabSlide"
                    ) { tab -> renderTab(tab) }
                }
            }
            }

            if (LiquidGlassState.enabled && !chatOpen) {
                // Floats above the content (outside the captured source) so the list really
                // scrolls underneath it and gets blurred and refracted by the glass.
                Header(
                    onProfileClick = { selectedTab = 4 },
                    glass = true,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                )
            }

            AnimatedVisibility(
                visible = !imeVisible && !chatOpen,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                if (LiquidGlassState.enabled) {
                    LiquidGlassNavBar(
                        destinations = navDestinations,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        accent = AccentThemeState.accent,
                        backdrop = glassBackdrop,
                        modifier = Modifier.padding(start = 28.dp, end = 28.dp, bottom = 14.dp),
                        onPosition = { navPosition.floatValue = it }
                    )
                } else {
                    com.chatverse.app.ui.nav.StandardNavBar(
                        destinations = navDestinations,
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        accent = AccentThemeState.accent,
                        background = CV.surface
                    )
                }
            }
        }
        }
        }
    }
}

@Composable
private fun Header(onProfileClick: () -> Unit, modifier: Modifier = Modifier, glass: Boolean = false) {
    val headerShape = RoundedCornerShape(28.dp)
    Row(
        modifier = modifier.fillMaxWidth()
            .then(
                if (glass) {
                    Modifier
                        .androidxShadow(headerShape)
                        .clip(headerShape)
                        .glassSurface(
                            shape = headerShape,
                            blurRadius = 16.dp,
                            tint = CV.surface.copy(alpha = 0.40f),
                            saturation = 1.45f,
                            lens = 0.3f
                        )
                } else {
                    Modifier.background(CV.surface)
                }
            )
            .padding(start = 18.dp, end = 12.dp, top = if (glass) 8.dp else 12.dp, bottom = if (glass) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(Modifier.padding(2.dp)) { BrandMark(32.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("ChatVerse", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.45).sp)
            }
        }
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape)
                .background(if (LiquidGlassState.enabled) Color(0x663C6A55) else CV.surfaceHigh)
                .border(1.dp, Ink.copy(alpha = 0.06f), CircleShape)
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) { Text("Z", color = CV.text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
    }
}
private data class SearchProfile(val id: String, val username: String, val displayName: String)
/** Numbers show as "ID 62001"; anything else (developer shortcut) keeps the @username form. */
private fun idLabel(value: String) = if (value.isNotEmpty() && value.all { it.isDigit() }) "ID $value" else "@$value"
private data class ConversationPreview(val id: String, val type: String, val title: String, val peerId: String, val peerUsername: String, val peerName: String, val lastMessage: String, val lastAt: String = "")

@Composable
private fun ChatsHubScreen(
    accessToken: String,
    initialSearchUsername: String? = null,
    onInitialSearchHandled: () -> Unit = {},
    onConversationOpenChange: (Boolean) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(listOf<SearchProfile>()) }
    var status by remember { mutableStateOf("Cari nama kontak yang sudah kamu simpan.") }
    var showNewContact by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var activeId by remember { mutableStateOf("") }
    var activeTitle by remember { mutableStateOf("") }
    var showGroups by remember { mutableStateOf(false) }
    var showMessageSearch by remember { mutableStateOf(false) }
    var inbox by remember { mutableStateOf(listOf<ConversationPreview>()) }
    var inboxStatus by remember { mutableStateOf("Memuat daftar chat...") }
    var avatars by remember { mutableStateOf(mapOf<String, String>()) }
    var unread by remember { mutableStateOf(mapOf<String, Int>()) }
    var meId by remember { mutableStateOf("") }
    var chatFilter by remember { mutableStateOf("all") }
    var rowMenuFor by remember { mutableStateOf("") }
    val hubContext = androidx.compose.ui.platform.LocalContext.current
    val uiPrefs = remember { hubContext.getSharedPreferences("chatverse_ui", Context.MODE_PRIVATE) }
    var pinned by remember { mutableStateOf(uiPrefs.getStringSet("pinned", emptySet()).orEmpty().toSet()) }
    val hubHaptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val inConversation = activeId.isNotBlank() || showGroups
    LaunchedEffect(inConversation) { onConversationOpenChange(inConversation) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onConversationOpenChange(false) } }

    LaunchedEffect(initialSearchUsername, accessToken) {
        val requestedUsername = initialSearchUsername?.trim().orEmpty()
        if (requestedUsername.isNotBlank()) {
            query = requestedUsername
            searching = true
            status = "Mencari akun developer..."
            try {
                val encoded = URLEncoder.encode(requestedUsername, "UTF-8")
                val response = supabaseCall(
                    "/rest/v1/profiles?username=ilike.$encoded&select=id,username,display_name&limit=5",
                    accessToken
                )
                if (response.first in 200..299) {
                    val array = org.json.JSONArray(response.second)
                    results = (0 until array.length()).map { index ->
                        val row = array.getJSONObject(index)
                        SearchProfile(row.optString("id"), row.optString("username"), row.optString("display_name"))
                    }
                    status = if (results.isEmpty()) "Akun @ZakssX belum ditemukan."
                    else "Akun developer ditemukan. Ketuk untuk membuka chat."
                } else {
                    status = "Pencarian akun developer gagal (${response.first})."
                }
            } catch (_: Exception) {
                status = "Tidak dapat mencari akun developer. Periksa koneksi."
            } finally {
                searching = false
                onInitialSearchHandled()
            }
        }
    }

    LaunchedEffect(accessToken) {
        while (true) {
            try {
                val response = supabaseCall("/rest/v1/rpc/list_my_conversations", accessToken, "POST", JSONObject())
                if (response.first in 200..299) {
                    val array = org.json.JSONArray(response.second)
                    val loaded = mutableListOf<ConversationPreview>()
                    for (i in 0 until array.length()) {
                        val row = array.getJSONObject(i)
                        loaded.add(ConversationPreview(
                            row.optString("conversation_id"),
                            row.optString("conversation_type"),
                            row.optString("conversation_title"),
                            row.optString("peer_id"),
                            row.optString("peer_username"),
                            row.optString("peer_display_name"),
                            row.optString("last_message"),
                            row.optString("last_message_at")
                        ))
                    }
                    inbox = loaded
                    runCatching { supabaseCall("/rest/v1/rpc/mark_my_messages_delivered", accessToken, "POST", JSONObject()) }
                    avatars = avatars + loadAvatarUrls(accessToken, loaded.map { it.peerId })
                    runCatching {
                        if (meId.isBlank()) meId = CallApi.myId(accessToken).orEmpty()
                        if (meId.isNotBlank() && loaded.isNotEmpty()) {
                            val memberRows = supabaseCall("/rest/v1/conversation_members?user_id=eq.$meId&select=conversation_id,last_read_at", accessToken)
                            if (memberRows.first in 200..299) {
                                val members = org.json.JSONArray(memberRows.second)
                                val lastRead = mutableMapOf<String, String>()
                                for (i in 0 until members.length()) {
                                    val row = members.getJSONObject(i)
                                    lastRead[row.optString("conversation_id")] = row.optString("last_read_at").takeIf { it != "null" }.orEmpty()
                                }
                                val oldest = lastRead.values.filter { it.isNotBlank() }.minOrNull()
                                val since = if (oldest != null && lastRead.values.none { it.isBlank() }) "&created_at=gt." + URLEncoder.encode(oldest, "UTF-8") else ""
                                val ids = loaded.map { it.id }.joinToString(",")
                                val fresh = supabaseCall("/rest/v1/messages?conversation_id=in.($ids)&sender_id=neq.$meId&deleted_at=is.null$since&select=conversation_id,created_at&limit=500", accessToken)
                                if (fresh.first in 200..299) {
                                    val rows = org.json.JSONArray(fresh.second)
                                    val counts = mutableMapOf<String, Int>()
                                    for (i in 0 until rows.length()) {
                                        val row = rows.getJSONObject(i)
                                        val conversation = row.optString("conversation_id")
                                        val readAt = parseMoment(lastRead[conversation].orEmpty())?.toInstant()
                                        val sentAt = parseMoment(row.optString("created_at"))?.toInstant()
                                        if (readAt == null || (sentAt != null && sentAt.isAfter(readAt))) {
                                            counts[conversation] = (counts[conversation] ?: 0) + 1
                                        }
                                    }
                                    unread = counts
                                    NavBadges.chats = counts.values.sum()
                                }
                            }
                        }
                    }
                    inboxStatus = if (loaded.isEmpty()) "Belum ada percakapan pribadi." else "Percakapan terbaru"
                } else inboxStatus = "Daftar chat belum dapat dimuat."
            } catch (_: Exception) {
                inboxStatus = "Periksa koneksi untuk memuat chat."
            }
            delay(10000)
        }
    }

    if (showGroups) {
        BackHandler { showGroups = false }
        Column {
            BackBar("Chat") { showGroups = false }
            GroupsScreen(accessToken)
        }
        return
    }

    if (showNewContact) {
        NewContactDialog(accessToken, onClose = { showNewContact = false }) { p ->
            showNewContact = false
            scope.launch {
                try {
                    val response = supabaseCall("/rest/v1/rpc/open_direct_conversation", accessToken, "POST", JSONObject().put("p_other_user", p.id))
                    if (response.first in 200..299) { activeId = response.second.trim().trim('"'); activeTitle = p.contactName }
                    else status = "Tidak dapat membuka chat. Pastikan pengguna tidak memblokirmu."
                } catch (_: Exception) { status = "Gagal membuka chat. Periksa koneksi." }
            }
        }
    }
    if (showMessageSearch) {
        MessageSearchDialog(
            accessToken,
            labelFor = { cid -> inbox.firstOrNull { it.id == cid && it.type != "global" && it.type != "group" }?.let { it.peerName.ifBlank { it.peerUsername } } },
            onOpen = { cid, title -> activeId = cid; activeTitle = title },
            onClose = { showMessageSearch = false }
        )
    }
    if (activeId.isNotBlank()) {
        AnimatedVisibility(
            visible = true,
            enter = androidx.compose.animation.slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
                initialOffsetX = { it }
            ) + fadeIn()
        ) {
            BackHandler { activeId = ""; activeTitle = "" }
            DirectChatScreen(
                accessToken, activeId, activeTitle,
                onBack = { activeId = ""; activeTitle = "" },
                avatarUrl = inbox.firstOrNull { it.id == activeId }?.let { avatars[it.peerId] }.orEmpty()
            )
        }
        return
    }

    LaunchedEffect(query) {
        if (query.isBlank()) { results = emptyList(); return@LaunchedEffect }
        kotlinx.coroutines.delay(250)
        searching = true
        try {
            if (meId.isBlank()) meId = CallApi.myId(accessToken).orEmpty()
            val found = ContactApi.search(accessToken, meId, query).map { SearchProfile(it.id, it.number.toString(), it.contactName) }
            results = found
            status = if (found.isEmpty()) "Tidak ada kontak tersimpan yang cocok. Tambahkan lewat Kontak baru." else "Pilih kontak untuk membuka chat."
        } catch (_: Exception) {
            status = "Tidak dapat mencari kontak. Periksa internet."
        } finally { searching = false }
    }

    fun runSearch() {
        if (query.isBlank() || searching) return
        searching = true
        status = "Mencari kontak..."
        scope.launch {
            try {
                if (meId.isBlank()) meId = CallApi.myId(accessToken).orEmpty()
                val found = ContactApi.search(accessToken, meId, query).map { SearchProfile(it.id, it.number.toString(), it.contactName) }
                results = found
                status = if (found.isEmpty()) "Tidak ada kontak tersimpan yang cocok. Tambahkan lewat Kontak baru."
                else "Pilih kontak untuk membuka chat."
            } catch (_: Exception) {
                status = "Tidak dapat mencari pengguna. Periksa internet."
            } finally {
                searching = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        contentPadding = PaddingValues(bottom = if (LiquidGlassState.enabled) 110.dp else 16.dp)
    ) {
        item {
            Text(
                "Chat",
                color = Ink,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 10.dp)
            )
        }
        item {
            // Pill search field like the iOS WhatsApp chat list; Enter on the keyboard runs the search.
            Row(
                Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp))
                    .background(CV.surfaceHigh).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF8A94AD), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 16.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Mint),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("Cari kontak tersimpan", color = Color(0xFF8A94AD), fontSize = 16.sp)
                            inner()
                        }
                    }
                )
                if (searching) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF8A94AD)
                    )
                } else if (query.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close, contentDescription = "Hapus",
                        tint = Color(0xFF8A94AD),
                        modifier = Modifier.size(18.dp).clickable { query = ""; results = emptyList() }
                    )
                }
            }
        }
        if (results.isNotEmpty() || status.startsWith("Tidak ada kontak") || status.startsWith("Pengguna tidak") || status.startsWith("Pencarian gagal") || status.startsWith("Tidak dapat")) {
            item { Text(status, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp)) }
        }
        item {
            val totalUnread = inbox.count { (unread[it.id] ?: 0) > 0 && it.id != activeId }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Semua", chatFilter == "all") { chatFilter = "all" },
                    Triple(if (totalUnread > 0) "Belum dibaca $totalUnread" else "Belum dibaca", chatFilter == "unread") { chatFilter = "unread" },
                    Triple("Cari pesan", false) { showMessageSearch = true },
                    Triple("+ Kontak baru", false) { showNewContact = true },
                    Triple("Grup ›", false) { showGroups = true }
                ).forEach { (label, selected, action) ->
                    Box(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (selected) Mint.copy(alpha = 0.18f) else CV.surfaceHigh)
                            .then(if (selected) Modifier.border(1.dp, Mint.copy(alpha = 0.6f), RoundedCornerShape(50)) else Modifier)
                            .clickable(onClick = action).padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(label, color = if (selected) Mint else CV.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        val directChats = inbox.filterNot { it.type == "global" || it.type == "group" }
            .filter { query.isBlank() || it.peerName.contains(query, ignoreCase = true) }
            .filter { chatFilter != "unread" || ((unread[it.id] ?: 0) > 0 && it.id != activeId) }
            .sortedByDescending { it.id in pinned }
        items(if (results.isNotEmpty()) emptyList() else directChats, key = { it.id }) { item ->
            val label = item.peerName.ifBlank { item.peerUsername }
            val unreadCount = if (item.id == activeId) 0 else unread[item.id] ?: 0
            val isPinned = item.id in pinned
            Box {
                Row(
                    Modifier.fillMaxWidth()
                        .pointerInput(item.id) {
                            detectTapGestures(
                                onTap = {
                                    activeId = item.id
                                    activeTitle = label
                                },
                                onLongPress = {
                                    hubHaptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    rowMenuFor = item.id
                                }
                            )
                        }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarCircle(avatars[item.peerId].orEmpty(), label, 54.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, modifier = Modifier.weight(1f))
                            Text(
                                formatChatTime(item.lastAt),
                                color = if (unreadCount > 0) Mint else Color(0xFF8A94AD),
                                fontSize = 13.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (ChatLocks.isLocked(item.id)) "Chat terkunci" else if (PollMarker.idOf(item.lastMessage) != null) "📊 " + PollMarker.title(item.lastMessage) else if (GeoMarker.parse(item.lastMessage) != null) "📍 Lokasi" else item.lastMessage.ifBlank { "Mulai percakapan" },
                                color = if (unreadCount > 0) CV.text else Color(0xFF8A94AD),
                                fontSize = 15.sp, maxLines = 2, modifier = Modifier.weight(1f)
                            )
                            if (isPinned) {
                                Icon(Icons.Rounded.PushPin, contentDescription = "Disematkan", tint = Color(0xFF8A94AD), modifier = Modifier.padding(start = 6.dp).size(16.dp))
                            }
                            if (unreadCount > 0) {
                                Box(
                                    Modifier.padding(start = 8.dp).defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                        .clip(CircleShape).background(Mint).padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (unreadCount > 99) "99+" else unreadCount.toString(), color = Color(0xFF021417), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                DropdownMenu(expanded = rowMenuFor == item.id, onDismissRequest = { rowMenuFor = "" }) {
                    DropdownMenuItem(
                        text = { Text(if (isPinned) "Lepas sematan" else "Sematkan chat") },
                        onClick = {
                            val updated = if (isPinned) pinned - item.id else pinned + item.id
                            pinned = updated
                            uiPrefs.edit().putStringSet("pinned", updated).apply()
                            rowMenuFor = ""
                        }
                    )
                }
            }
            Box(Modifier.fillMaxWidth().padding(start = 70.dp).height(0.5.dp).background(Ink.copy(alpha = 0.12f)))
        }
        if (chatFilter == "unread" && directChats.isEmpty() && results.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                    Text("Tidak ada chat yang belum dibaca.", color = Color(0xFF8A94AD), fontSize = 14.sp)
                }
            }
        }
        if (chatFilter == "all" && results.isEmpty() && inbox.none { it.type != "global" && it.type != "group" }) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                    Text("Belum ada chat. Cari nomor ID untuk memulai.", color = Color(0xFF8A94AD), fontSize = 14.sp)
                }
            }
        }
        items(results, key = { it.id }) { profile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
                    .background(CV.surfaceHigh, RoundedCornerShape(12.dp))
                    .clickable {
                        scope.launch {
                            try {
                                val body = JSONObject().put("p_other_user", profile.id)
                                val response = supabaseCall("/rest/v1/rpc/open_direct_conversation", accessToken, "POST", body)
                                if (response.first in 200..299) {
                                    activeId = response.second.trim().trim('"')
                                    activeTitle = profile.displayName.ifBlank { profile.username }
                                } else status = "Tidak dapat membuka chat. Pastikan pengguna tidak memblokirmu."
                            } catch (_: Exception) {
                                status = "Gagal membuka chat. Periksa koneksi."
                            }
                        }
                    }
            ) {
                Column(Modifier.padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(profile.displayName.ifBlank { profile.username }, color = Ink, fontWeight = FontWeight.SemiBold)
                        if (profile.username.equals("ZakssX", ignoreCase = true)) {
                            Box(
                                Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF25D366)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", color = Color(0xFF0A0C12), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(idLabel(profile.username), color = Mint, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun DirectChatScreen(accessToken: String, conversationId: String, title: String, onBack: () -> Unit = {}, avatarUrl: String = "") {
    if (ChatLocks.needsUnlock(conversationId)) {
        ChatLockGate(conversationId, title, onBack)
        return
    }
    DirectChatScreenInner(accessToken, conversationId, title, onBack, avatarUrl)
}

@Composable
private fun DirectChatScreenInner(accessToken: String, conversationId: String, title: String, onBack: () -> Unit = {}, avatarUrl: String = "") {
    var messages by remember { mutableStateOf(listOf<GlobalMessage>()) }
    var myUserId by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var showSecretModeChooser by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Memuat percakapan...") }
    var sending by remember { mutableStateOf(false) }
    var peerTyping by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<GlobalMessage?>(null) }
    var messageMenuFor by remember { mutableStateOf("") }
    var reactionMenuFor by remember { mutableStateOf("") }
    var chatSearching by remember { mutableStateOf(false) }
    var chatQuery by remember { mutableStateOf("") }
    var chatFilter by remember { mutableStateOf("Semua") }
    var showSchedule by remember { mutableStateOf(false) }
    var showPollCreate by remember { mutableStateOf(false) }
    var pickOnce by remember { mutableStateOf(false) }
    var showDisappear by remember { mutableStateOf(false) }
    var disappearSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(conversationId) { disappearSeconds = loadDisappearSeconds(accessToken, conversationId) }
    var attachMenuOpen by remember { mutableStateOf(false) }
    var shownTitle by remember(title) { mutableStateOf(title) }
    var peerUserId by remember(conversationId) { mutableStateOf("") }
    var peerProfileOpen by remember { mutableStateOf(false) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var reactions by remember { mutableStateOf(mapOf<String, List<Pair<String, String>>>()) }

    LaunchedEffect(conversationId, accessToken) {
        while (true) {
            val ids = messages.take(40).map { it.id }.filter { it.isNotBlank() }
            if (ids.isNotEmpty()) {
                try {
                    val r = supabaseCall(
                        "/rest/v1/message_reactions?message_id=in.(${ids.joinToString(",")})&select=message_id,user_id,emoji",
                        accessToken
                    )
                    if (r.first in 200..299) {
                        val rows = org.json.JSONArray(r.second)
                        val grouped = mutableMapOf<String, MutableList<Pair<String, String>>>()
                        for (i in 0 until rows.length()) {
                            val row = rows.getJSONObject(i)
                            grouped.getOrPut(row.optString("message_id")) { mutableListOf() }
                                .add(row.optString("user_id") to row.optString("emoji"))
                        }
                        reactions = grouped
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            delay(5000)
        }
    }
    var editingMessageId by remember { mutableStateOf("") }
    var editDraft by remember { mutableStateOf("") }
    var deletingMessage by remember { mutableStateOf<GlobalMessage?>(null) }
    var uploadingMedia by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var showLocationConfirm by remember { mutableStateOf(false) }
    fun shareLocationNow() {
        status = "Mencari lokasimu..."
        scope.launch {
            val loc = currentLocation(context)
            status = if (loc == null) "Lokasi belum didapat. Nyalakan lokasi HP lalu coba lagi."
            else sendLocationMessage(accessToken, conversationId, myUserId, loc.latitude, loc.longitude) ?: "Lokasi terkirim."
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) shareLocationNow() else status = "Izin lokasi diperlukan untuk membagikan lokasi."
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && myUserId.isNotBlank()) {
            uploadingMedia = true
            scope.launch {
                try {
                    val onceNow = pickOnce
                    pickOnce = false
                    val uploaded = uploadChatMedia(context, accessToken, conversationId, myUserId, uri, viewOnce = onceNow)
                    if (uploaded == null) status = "File tidak didukung atau melebihi batas 20 MB."
                    else {
                        val type = when {
                            uploaded.mimeType.startsWith("image/") -> "image"
                            uploaded.mimeType.startsWith("video/") -> "video"
                            else -> "file"
                        }
                        val body = JSONObject().put("conversation_id", conversationId).put("sender_id", myUserId)
                            .put("message_type", type).put("content", uploaded.name).put("media_path", uploaded.path)
                            .put("media_mime_type", uploaded.mimeType).put("media_size_bytes", uploaded.size)
                        val sent = supabaseCall("/rest/v1/messages?select=id", accessToken, "POST", body, true)
                        if (sent.first in 200..299) {
                            val messageId = org.json.JSONArray(sent.second).optJSONObject(0)?.optString("id").orEmpty()
                            notifyConversationMembers(accessToken, conversationId, messageId)
                            status = "Lampiran berhasil dikirim."
                        } else {
                            val cleaned = deleteUploadedChatMedia(accessToken, uploaded.path)
                            status = if (cleaned) {
                                "Pesan gagal dikirim (" + sent.first + "). File sementara sudah dibersihkan."
                            } else {
                                "Pesan gagal dikirim (" + sent.first + "). File sementara perlu dibersihkan."
                            }
                        }
                    }
                } catch (_: Exception) { status = "Gagal mengirim lampiran. Periksa koneksi." }
                finally { uploadingMedia = false }
            }
        }
    }

    var stickerOpen by remember { mutableStateOf(false) }
    fun sendSticker(bytes: ByteArray) {
        stickerOpen = false
        uploadingMedia = true
        scope.launch {
            try {
                status = sendStickerMessage(accessToken, conversationId, myUserId, bytes) ?: "Sticker terkirim."
            } catch (_: Exception) {
                status = "Gagal mengirim sticker."
            } finally {
                uploadingMedia = false
            }
        }
    }
    val recorder = remember { VoiceRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var recordMs by remember { mutableStateOf(0L) }
    fun beginRecording() {
        if (recorder.start()) {
            recordMs = 0L
            recording = true
        } else {
            status = "Tidak bisa mulai merekam."
        }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginRecording() else status = "Izin mikrofon diperlukan untuk voice note."
    }
    LaunchedEffect(recording) {
        while (recording) {
            recordMs = recorder.elapsedMs()
            delay(200)
        }
    }
    DisposableEffect(Unit) { onDispose { recorder.cancel() } }
    fun finishRecording(send: Boolean) {
        recording = false
        if (!send) {
            recorder.cancel()
            return
        }
        val result = recorder.stop()
        if (result == null || result.second < 1000L) {
            result?.first?.delete()
            status = "Rekaman terlalu singkat."
            return
        }
        val (file, millis) = result
        uploadingMedia = true
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { file.readBytes().also { file.delete() } }
                val path = uploadChatBytes(
                    accessToken, conversationId, myUserId, bytes, "audio/mp4", "voice_${System.currentTimeMillis()}.m4a"
                )
                if (path == null) {
                    status = "Voice note gagal diunggah."
                } else {
                    val seconds = (millis / 1000).toInt()
                    val label = "Pesan suara (${seconds / 60}:${"%02d".format(seconds % 60)})"
                    val body = JSONObject().put("conversation_id", conversationId).put("sender_id", myUserId)
                        .put("message_type", "file").put("content", label).put("media_path", path)
                        .put("media_mime_type", "audio/mp4").put("media_size_bytes", bytes.size.toLong())
                    val sent = supabaseCall("/rest/v1/messages?select=id", accessToken, "POST", body, true)
                    if (sent.first in 200..299) {
                        val messageId = org.json.JSONArray(sent.second).optJSONObject(0)?.optString("id").orEmpty()
                        notifyConversationMembers(accessToken, conversationId, messageId)
                        status = "Voice note terkirim."
                    } else {
                        deleteUploadedChatMedia(accessToken, path)
                        status = "Voice note gagal dikirim (" + sent.first + ")."
                    }
                }
            } catch (_: Exception) {
                status = "Gagal mengirim voice note."
            } finally {
                uploadingMedia = false
            }
        }
    }

    LaunchedEffect(draft, myUserId, conversationId) {
        if (myUserId.isNotBlank()) {
            delay(if (draft.isBlank()) 0 else 450)
            val typingBody = JSONObject()
                .put("conversation_id", conversationId)
                .put("user_id", myUserId)
                .put("is_typing", draft.isNotBlank())
                .put("updated_at", java.time.Instant.now().toString())
            runCatching {
                supabaseCall("/rest/v1/conversation_typing?on_conflict=conversation_id,user_id", accessToken, "UPSERT", typingBody)
            }
        }
    }

    LaunchedEffect(accessToken, conversationId) {
        try {
            val user = supabaseCall("/auth/v1/user", accessToken)
            if (user.first !in 200..299) {
                status = "Sesi login perlu diperbarui."
                return@LaunchedEffect
            }
            myUserId = JSONObject(user.second).optString("id")
            while (true) {
                try {
                // Online berarti pesan sudah diterima HP ini (centang 2). Dibaca (biru) hanya kalau layar chat benar-benar terlihat.
                supabaseCall("/rest/v1/rpc/mark_my_messages_delivered", accessToken, "POST", JSONObject())
                if (com.chatverse.app.push.AppForeground.started) {
                    supabaseCall("/rest/v1/rpc/mark_conversation_messages_read", accessToken, "POST", JSONObject().put("p_conversation_id", conversationId))
                }
                val typingResponse = supabaseCall("/rest/v1/conversation_typing?conversation_id=eq.$conversationId&user_id=neq.$myUserId&is_typing=eq.true&updated_at=gt.${java.net.URLEncoder.encode(java.time.Instant.now().minusSeconds(12).toString(), "UTF-8")}&select=user_id&limit=1", accessToken)
                peerTyping = typingResponse.first in 200..299 && org.json.JSONArray(typingResponse.second).length() > 0
                val response = supabaseCall("/rest/v1/messages?conversation_id=eq.$conversationId&select=id,sender_id,content,deleted_at,media_path,media_mime_type,reply_to_message_id,created_at,edited_at&order=created_at.desc&limit=100", accessToken)
                if (response.first in 200..299) {
                    val array = org.json.JSONArray(response.second)
                    val loaded = mutableListOf<GlobalMessage>()
                    for (i in 0 until array.length()) {
                        val row = array.getJSONObject(i)
                        loaded.add(GlobalMessage(
                            row.optString("id"),
                            row.optString("sender_id"),
                            row.optString("content"),
                            false,
                            false,
                            row.optString("reply_to_message_id").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                            "",
                            "",
                            row.optString("deleted_at").let { it.isNotBlank() && it != "null" },
                            row.optString("media_path").takeIf { it != "null" }.orEmpty(),
                            row.optString("media_mime_type").takeIf { it != "null" }.orEmpty(),
                            createdAt = row.optString("created_at").takeIf { it != "null" }.orEmpty(),
                            edited = row.optString("edited_at").let { it.isNotBlank() && it != "null" }
                        ))
                    }
                    val byId = loaded.associateBy { it.id }
                    var resolved = loaded.map { m ->
                        val original = if (m.replyToId.isNotBlank()) byId[m.replyToId] else null
                        if (original == null) m else m.copy(
                            replyContent = if (original.isDeleted) "Pesan dihapus" else original.content.ifBlank { "Lampiran" },
                            replySenderId = original.senderId
                        )
                    }
                    val mineIds = resolved.filter { it.senderId == myUserId && !it.isDeleted }.take(60).map { it.id }
                    if (mineIds.isNotEmpty()) {
                        val receipts = supabaseCall("/rest/v1/message_receipts?message_id=in.(${mineIds.joinToString(",")})&select=message_id,delivered_at,read_at", accessToken)
                        if (receipts.first in 200..299) {
                            val rows = org.json.JSONArray(receipts.second)
                            val delivered = mutableSetOf<String>()
                            val read = mutableSetOf<String>()
                            for (i in 0 until rows.length()) {
                                val row = rows.getJSONObject(i)
                                val id = row.optString("message_id")
                                if (row.optString("read_at").let { it.isNotBlank() && it != "null" }) read.add(id)
                                if (row.optString("delivered_at").let { it.isNotBlank() && it != "null" }) delivered.add(id)
                            }
                            resolved = resolved.map { m ->
                                if (m.id in read) m.copy(isRead = true, isDelivered = true)
                                else if (m.id in delivered) m.copy(isDelivered = true) else m
                            }
                        }
                    }
                    messages = resolved
                    status = "Pesan diperbarui otomatis"
                } else {
                    android.util.Log.e("ChatVerseChat", "Load messages failed HTTP ${response.first}: ${response.second.take(500)}")
                    status = "Gagal memuat pesan (HTTP ${response.first})."
                }
                delay(2500)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    status = "Koneksi terputus. Mencoba menyambungkan kembali..."
                    delay(4000)
                }
            }
        } catch (_: Exception) {
            status = "Koneksi terputus. Periksa internet."
        }
    }

    Column(Modifier.fillMaxSize().chatWallpaper()) {
    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(Icons.Rounded.ChevronLeft, "Kembali", Modifier.padding(start = 4.dp, end = 8.dp), onClick = onBack)
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable(enabled = peerUserId.isNotBlank()) { peerProfileOpen = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
        AvatarCircle(avatarUrl, shownTitle, 38.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(shownTitle, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                if (peerTyping) "Sedang mengetik..." else "Ketuk untuk lihat profil",
                color = if (peerTyping) Mint else Color(0xFF8A94AD),
                fontSize = 12.sp
            )
        }
        }
        GlassCapsule(Modifier.padding(start = 6.dp, end = 4.dp)) {
            GlassCapsuleIcon(Icons.Rounded.Search, "Cari di chat") { chatSearching = !chatSearching; if (!chatSearching) { chatQuery = ""; chatFilter = "Semua" } }
            val chatLockContext = androidx.compose.ui.platform.LocalContext.current
            GlassCapsuleIcon(Icons.Rounded.Lock, if (ChatLocks.isLocked(conversationId)) "Buka kunci chat ini" else "Kunci chat ini", if (ChatLocks.isLocked(conversationId)) Mint else Ink) {
                if (!AppLock.supported(chatLockContext)) {
                    status = "Kunci chat butuh PIN, pola, atau sidik jari di HP."
                } else if (ChatLocks.isLocked(conversationId)) {
                    AppLock.authenticate(chatLockContext, "Lepas kunci chat") { ChatLocks.set(chatLockContext, conversationId, false) }
                } else {
                    ChatLocks.set(chatLockContext, conversationId, true)
                    ChatLocks.markUnlocked(conversationId)
                    status = "Chat ini dikunci. Akan minta sidik jari atau PIN saat dibuka lagi."
                }
            }
            GlassCapsuleIcon(Icons.Rounded.Timer, "Pesan hilang sendiri", if (disappearSeconds > 0) Mint else Ink) { showDisappear = true }
            GlassCapsuleIcon(Icons.Rounded.Videocam, "Panggilan video") {
                scope.launch { CallLauncher.start(accessToken, conversationId, shownTitle, video = true)?.let { status = it } }
            }
            GlassCapsuleIcon(Icons.Rounded.Call, "Panggilan suara", Mint) {
                scope.launch { CallLauncher.start(accessToken, conversationId, shownTitle, video = false)?.let { status = it } }
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(Ink.copy(alpha = 0.12f)))
    LaunchedEffect(conversationId, accessToken) {
        val me = CallApi.myId(accessToken).orEmpty()
        if (me.isNotBlank()) peerUserId = CallApi.peerOf(accessToken, conversationId, me).orEmpty()
    }
    if (peerProfileOpen && peerUserId.isNotBlank()) {
        PersonProfileDialog(
            accessToken, peerUserId,
            onClose = { peerProfileOpen = false },
            onChanged = { updated -> if (updated != null) shownTitle = updated.title }
        )
    }
    if (status.contains("gagal", ignoreCase = true) || status.contains("terputus", ignoreCase = true)) {
        Text(status, color = Color(0xFFFF8A80), fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
    if (chatSearching) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp))
                .background(Ink.copy(alpha = 0.10f)).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF8A94AD), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = chatQuery,
                onValueChange = { chatQuery = it.take(60) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Mint),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (chatQuery.isEmpty()) Text("Cari pesan", color = Color(0xFF8A94AD), fontSize = 16.sp)
                        inner()
                    }
                }
            )
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Semua", "Dari saya", "Dari lawan", "7 hari", "Foto & video", "Dokumen", "Suara").forEach { label ->
                val on = chatFilter == label
                Text(
                    label,
                    color = if (on) Color(0xFF021417) else Ink,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp))
                        .background(if (on) Mint else Ink.copy(alpha = 0.10f))
                        .clickable { chatFilter = label }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    val shownMessages = if (chatQuery.isBlank() && chatFilter == "Semua") messages else messages.filter { m ->
        val textOk = chatQuery.isBlank() || m.content.contains(chatQuery.trim(), ignoreCase = true)
        val filterOk = when (chatFilter) {
            "Dari saya" -> m.senderId == myUserId
            "Dari lawan" -> m.senderId != myUserId
            "7 hari" -> runCatching { java.time.Instant.parse(m.createdAt).isAfter(java.time.Instant.now().minusSeconds(7L * 86400)) }.getOrDefault(false)
            "Foto & video" -> m.mediaMime.startsWith("image/") || m.mediaMime.startsWith("video/")
            "Dokumen" -> m.mediaPath.isNotBlank() && !m.mediaMime.startsWith("image/") && !m.mediaMime.startsWith("video/") && !m.mediaMime.startsWith("audio/")
            "Suara" -> m.mediaMime.startsWith("audio/")
            else -> true
        }
        textOk && filterOk && !m.isDeleted
    }
    // After you send something (text, photo, sticker...) jump to it, so there is no manual scrolling down.
    val newestMessage = messages.firstOrNull()
    LaunchedEffect(newestMessage?.id) {
        if (newestMessage != null && myUserId.isNotBlank() && newestMessage.senderId == myUserId) listState.animateScrollToItem(0)
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f), reverseLayout = true, contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        itemsIndexed(shownMessages, key = { _, m -> m.id }) { index, item ->
            val mine = item.senderId == myUserId
            val olderMessage = shownMessages.getOrNull(index + 1)
            val showDay = item.createdAt.isNotBlank() && (olderMessage == null || chatDayKey(olderMessage.createdAt) != chatDayKey(item.createdAt))
            val sameAsOlderDirect = olderMessage != null && olderMessage.senderId == item.senderId && !showDay
            val newerMessage = shownMessages.getOrNull(index - 1)
            val lastInGroupDirect = newerMessage == null || newerMessage.senderId != item.senderId ||
                (newerMessage.createdAt.isNotBlank() && chatDayKey(newerMessage.createdAt) != chatDayKey(item.createdAt))
            Column(Modifier.padding(top = if (sameAsOlderDirect) 0.dp else 8.dp)) {
            if (showDay) DaySeparator(formatDayLabel(item.createdAt))
            var dragX by remember { mutableStateOf(0f) }
            val swipeX by animateFloatAsState(dragX, spring(dampingRatio = 0.72f, stiffness = 520f), label = "swipeReply")
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + slideInVertically(
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                    initialOffsetY = { it / 6 }
                )
            ) {
            Row(
                Modifier.fillMaxWidth()
                    .pointerInput(item.id, item.isDeleted) {
                        if (item.isDeleted) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragX > 110f) replyingTo = item
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f }
                        ) { _, delta -> dragX = (dragX + delta * 0.55f).coerceIn(0f, 150f) }
                    }
                    .graphicsLayer(translationX = swipeX),
                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val directIsSticker = item.mediaPath.isNotBlank() && isStickerPath(item.mediaPath)
                val directBubbleColor = if (directIsSticker) Color.Transparent else if (mine) ChatThemes.ownBubble else ChatThemes.peerBubble
                // The tail on the last bubble of a run is drawn by Compose-Bubble (SmartToolFactory, Apache-2.0).
                val tailState = com.smarttoolfactory.bubble.rememberBubbleState(
                    cornerRadius = 18.dp,
                    alignment = if (mine) com.smarttoolfactory.bubble.ArrowAlignment.RightBottom else com.smarttoolfactory.bubble.ArrowAlignment.LeftBottom,
                    arrowShape = com.smarttoolfactory.bubble.ArrowShape.Curved,
                    arrowWidth = 8.dp, arrowHeight = 12.dp, arrowOffsetY = (-1).dp
                )
                Column(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .then(
                            if (lastInGroupDirect && !directIsSticker) Modifier.bubble(tailState, directBubbleColor)
                            else Modifier
                                .padding(start = if (!mine && !directIsSticker) 8.dp else 0.dp, end = if (mine && !directIsSticker) 8.dp else 0.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(directBubbleColor)
                        )
                        .pointerInput(item.id, item.isDeleted) {
                            if (item.isDeleted) return@pointerInput
                            detectTapGestures(onLongPress = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                reactionMenuFor = item.id
                            })
                        }
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    horizontalAlignment = if (mine) Alignment.End else Alignment.Start
                ) {
                    DropdownMenu(expanded = reactionMenuFor == item.id, onDismissRequest = { reactionMenuFor = "" }) {
                        Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("👍", "❤️", "😂", "😮", "😢", "🙏").forEach { emoji ->
                                Text(
                                    emoji, fontSize = 26.sp,
                                    modifier = Modifier.clip(CircleShape).clickable {
                                        val target = item.id
                                        val already = reactions[target].orEmpty().any { it.first == myUserId && it.second == emoji }
                                        reactionMenuFor = ""
                                        // Optimistic update; the poll above reconciles with the server.
                                        val others = reactions[target].orEmpty().filterNot { it.first == myUserId }
                                        reactions = reactions + (target to (if (already) others else others + (myUserId to emoji)))
                                        scope.launch {
                                            supabaseCall("/rest/v1/message_reactions?message_id=eq.$target&user_id=eq.$myUserId", accessToken, "DELETE")
                                            if (!already) {
                                                supabaseCall(
                                                    "/rest/v1/message_reactions", accessToken, "POST",
                                                    JSONObject().put("message_id", target).put("user_id", myUserId).put("emoji", emoji)
                                                )
                                            }
                                        }
                                    }.padding(6.dp)
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text(if (StarStore.isStarred(item.id)) "Hapus bintang" else "Bintangi") },
                            onClick = {
                                reactionMenuFor = ""
                                StarStore.toggle(context, StarredMessage(item.id, item.content.ifBlank { "Lampiran" }, shownTitle, item.createdAt))
                            }
                        )
                    }
                    if (item.replyContent.isNotBlank()) {
                        Text(
                            "↪ ${if (item.replySenderId == myUserId) "You" else "Reply"}: ${item.replyContent}",
                            color = if (mine) ChatThemes.onOwn.copy(alpha = 0.8f) else Mint,
                            fontSize = 10.sp,
                            maxLines = 2
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    if (item.mediaPath.isNotBlank() && !item.isDeleted) {
                        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides if (mine) ChatThemes.onOwn else Ink) {
                        ChatAttachment(
                            accessToken = accessToken,
                            path = item.mediaPath,
                            mime = item.mediaMime,
                            name = item.content,
                            onOpen = {
                                scope.launch {
                                    val opened = openChatMedia(context, accessToken, item.mediaPath)
                                    if (!opened) status = "Lampiran tidak dapat dibuka."
                                }
                            }
                        )
                        }
                    } else {
                        val pollId = if (item.isDeleted) null else PollMarker.idOf(item.content)
                        val geoPoint = if (item.isDeleted) null else GeoMarker.parse(item.content)
                        if (geoPoint != null) {
                            LocationCard(geoPoint.first, geoPoint.second, if (mine) ChatThemes.onOwn else Ink)
                        } else if (pollId != null) {
                            PollCard(accessToken, pollId, myUserId, PollMarker.title(item.content), if (mine) ChatThemes.onOwn else Ink)
                        } else {
                            Text(if (item.isDeleted) "Pesan telah dihapus" else item.content, color = if (item.isDeleted) Muted else if (mine) ChatThemes.onOwn else Ink, fontSize = 15.sp)
                        }
                        if (!item.isDeleted && !mine) {
                            val linkWarnings = remember(item.content) { LinkGuard.warnings(item.content) }
                            if (linkWarnings.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Hati-hati: " + linkWarnings.first() + ". Jangan masukkan kata sandi atau kode OTP.", color = Color(0xFFB3261E), fontSize = 12.sp)
                            }
                        }
                    }
                    val reactionList = reactions[item.id].orEmpty()
                    if (reactionList.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            reactionList.groupBy { it.second }.forEach { (emoji, who) ->
                                Text(
                                    if (who.size > 1) "$emoji ${who.size}" else emoji,
                                    fontSize = 12.sp,
                                    color = Ink,
                                    modifier = Modifier.clip(RoundedCornerShape(50))
                                        .background(Ink.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.align(Alignment.End).padding(top = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val metaColor = if (mine) ChatThemes.onOwn.copy(alpha = 0.65f) else Ink.copy(alpha = 0.55f)
                        if (item.edited && !item.isDeleted) Text("diedit", color = metaColor, fontSize = 10.sp)
                        if (StarStore.isStarred(item.id)) Text("★", color = Color(0xFFFFC83D), fontSize = 11.sp)
                        val clock = formatClock(item.createdAt)
                        if (clock.isNotEmpty()) Text(clock, color = metaColor, fontSize = 11.sp)
                        if (mine && !item.isDeleted) {
                            Text(
                                if (item.isRead || item.isDelivered) "✓✓" else "✓",
                                color = if (item.isRead) Color(0xFF53BDEB) else metaColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (mine && !item.isDeleted) {
                    Box {
                        IconButton(onClick = { messageMenuFor = item.id }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Opsi pesan", tint = Muted)
                        }
                        DropdownMenu(expanded = messageMenuFor == item.id, onDismissRequest = { messageMenuFor = "" }) {
                            DropdownMenuItem(text = { Text("Edit pesan") }, onClick = {
                                editingMessageId = item.id
                                editDraft = item.content
                                messageMenuFor = ""
                            })
                            DropdownMenuItem(text = { Text("Hapus pesan") }, onClick = {
                                deletingMessage = item
                                messageMenuFor = ""
                            })
                        }
                    }
                }
            }
            }
            }
        }
        if (messages.isEmpty()) item { Text("Belum ada pesan. Sapa pengguna ini!", color = Muted, fontSize = 13.sp) }
    }
    if (editingMessageId.isNotBlank()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(10.dp)) {
            Text("Edit pesan", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(value = editDraft, onValueChange = { editDraft = it.take(2000) }, modifier = Modifier.fillMaxWidth(), maxLines = 4)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { editingMessageId = ""; editDraft = "" }) { Text("Batal", color = Muted) }
                TextButton(onClick = {
                    val targetId = editingMessageId
                    val updated = editDraft.trim()
                    if (updated.isNotBlank()) scope.launch {
                        val result = supabaseCall("/rest/v1/messages?id=eq.$targetId", accessToken, "PATCH", JSONObject().put("content", updated))
                        if (result.first in 200..299) {
                            messages = messages.map { if (it.id == targetId) it.copy(content = updated) else it }
                            status = "Pesan berhasil diedit."
                            editingMessageId = ""
                            editDraft = ""
                        } else status = "Edit pesan gagal (${result.first})."
                    }
                }) { Text("Simpan", color = Mint) }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    if (deletingMessage != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deletingMessage = null },
            title = { Text("Hapus pesan?") },
            text = { Text("Pesan akan ditandai sebagai dihapus untuk semua anggota chat.") },
            confirmButton = {
                TextButton(onClick = {
                    val target = deletingMessage ?: return@TextButton
                    scope.launch {
                        val result = supabaseCall("/rest/v1/messages?id=eq.${target.id}", accessToken, "PATCH",
                            JSONObject().put("deleted_at", java.time.Instant.now().toString()).put("deleted_by", myUserId))
                        if (result.first in 200..299) {
                            messages = messages.map { if (it.id == target.id) it.copy(isDeleted = true) else it }
                            status = "Pesan dihapus."
                        } else status = "Hapus pesan gagal (${result.first})."
                        deletingMessage = null
                    }
                }) { Text("Hapus", color = Color(0xFFFF8A80)) }
            },
            dismissButton = { TextButton(onClick = { deletingMessage = null }) { Text("Batal") } }
        )
    }
    if (replyingTo != null) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Membalas pesan", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(replyingTo?.content.orEmpty(), color = Ink, fontSize = 12.sp, maxLines = 1)
            }
            TextButton(onClick = { replyingTo = null }) { Text("Batal", color = Muted) }
        }
        Spacer(Modifier.height(6.dp))
    }
    if (recording) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Ink.copy(alpha = 0.10f)).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { finishRecording(false) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Batalkan", tint = Color(0xFFFF5470))
            }
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5470)))
            Spacer(Modifier.width(8.dp))
            val secs = (recordMs / 1000).toInt()
            Text("${secs / 60}:${"%02d".format(secs % 60)}", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("Merekam…", color = Color(0xFF8A94AD), fontSize = 13.sp)
            Spacer(Modifier.width(8.dp))
            IconButton(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(Mint),
                onClick = { finishRecording(true) }
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Kirim voice note", tint = Color(0xFF021417), modifier = Modifier.size(20.dp))
            }
        }
    } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(
            Icons.Rounded.Add, "Lampirkan file", Modifier.padding(end = 8.dp).graphicsLayer(rotationZ = if (attachMenuOpen) 45f else 0f),
            size = 40.dp, iconTint = Mint
        ) { if (!uploadingMedia && !sending) { attachMenuOpen = !attachMenuOpen; if (attachMenuOpen) stickerOpen = false } }
        // One rounded capsule holds the field, sticker and camera, like the newer WhatsApp composer.
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(26.dp))
                .glassSurface(shape = RoundedCornerShape(26.dp), blurRadius = 16.dp, tint = Color(0xFF1C1C1E).copy(alpha = 0.60f), saturation = 1.4f, lens = 0.3f)
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.05f), Color(0xFF9FE8FF).copy(alpha = 0.16f))), RoundedCornerShape(26.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = draft,
                onValueChange = { value -> draft = value.take(2000) },
                modifier = Modifier.weight(1f).padding(start = 16.dp, top = 11.dp, bottom = 11.dp),
                maxLines = 5,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Mint),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) Text("Pesan", color = Color(0xFF8A94AD), fontSize = 16.sp)
                        inner()
                    }
                }
            )
            IconButton(onClick = { stickerOpen = !stickerOpen }, enabled = !uploadingMedia && !sending, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.EmojiEmotions, contentDescription = "Sticker", tint = if (stickerOpen) Mint else Color(0xFF8A94AD))
            }
            if (draft.isBlank()) IconButton(
                onClick = { mediaPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                enabled = !uploadingMedia && !sending, modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Kirim foto", tint = Color(0xFF8A94AD))
            }
        }
        Spacer(Modifier.width(8.dp))
        if (draft.isBlank()) IconButton(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(Mint),
            enabled = !uploadingMedia && !sending && myUserId.isNotBlank(),
            onClick = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) beginRecording() else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
            }
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = "Rekam voice note", tint = Color(0xFF021417), modifier = Modifier.size(20.dp))
        } else IconButton(
            modifier = Modifier.size(38.dp).clip(CircleShape)
                .background(if (draft.isNotBlank() && !sending) Mint else Color(0xFF3A3A3C)),
            enabled = draft.isNotBlank() && !sending && !uploadingMedia && myUserId.isNotBlank(), onClick = {
            val content = draft.trim()
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            if (content.equals("ZakssSigma", ignoreCase = true)) {
                draft = ""
                showSecretModeChooser = true
                return@IconButton
            }
            val replyId = replyingTo?.id
            sending = true
            scope.launch {
                try {
                    val body = JSONObject()
                        .put("conversation_id", conversationId)
                        .put("sender_id", myUserId)
                        .put("message_type", "text")
                        .put("content", content)
                    if (!replyId.isNullOrBlank()) body.put("reply_to_message_id", replyId)
                    val response = supabaseCall("/rest/v1/messages?select=id", accessToken, "POST", body, true)
                    if (response.first in 200..299) {
                        val messageId = org.json.JSONArray(response.second).optJSONObject(0)?.optString("id").orEmpty()
                        if (messageId.isNotBlank()) {
                            val optimistic = GlobalMessage(
                                messageId, myUserId, content,
                                replyToId = replyId.orEmpty(),
                                replyContent = replyingTo?.content.orEmpty(),
                                replySenderId = replyingTo?.senderId.orEmpty(),
                                createdAt = java.time.Instant.now().toString()
                            )
                            messages = listOf(optimistic) + messages.filterNot { it.id == messageId }
                        }
                        listState.scrollToItem(0)
                        notifyConversationMembers(accessToken, conversationId, messageId)
                        ChatVerseAnalytics.capture("chat_message_sent")
                        draft = ""
                        replyingTo = null
                        status = "Pesan terkirim"
                        supabaseCall("/rest/v1/conversation_typing?conversation_id=eq.$conversationId&user_id=eq.$myUserId", accessToken, "PATCH", JSONObject().put("is_typing", false).put("updated_at", java.time.Instant.now().toString()))
                    } else {
                        android.util.Log.e("ChatVerseChat", "Send message failed HTTP ${response.first}: ${response.second.take(500)}")
                        status = "Pesan gagal dikirim (HTTP ${response.first})."
                    }
                } catch (_: Exception) {
                    status = "Gagal mengirim pesan."
                } finally {
                    sending = false
                }
            }
        }) {
            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Kirim", tint = Color(0xFF021417), modifier = Modifier.size(20.dp))
        }
    }
    if (attachMenuOpen && !recording) AttachTray(
        onPhoto = { attachMenuOpen = false; mediaPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp", "video/mp4")) },
        onDocument = { attachMenuOpen = false; mediaPicker.launch(arrayOf("application/pdf")) },
        onSticker = { attachMenuOpen = false; stickerOpen = true },
        onSchedule = { attachMenuOpen = false; showSchedule = true },
        onPoll = { attachMenuOpen = false; showPollCreate = true },
        onOnce = { attachMenuOpen = false; pickOnce = true; mediaPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
        onLocation = { attachMenuOpen = false; showLocationConfirm = true },
    )
    if (showLocationConfirm) {
        ShareLocationDialog(
            onConfirm = {
                showLocationConfirm = false
                if (hasLocationPermission(context)) shareLocationNow()
                else locationPermission.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION))
            },
            onClose = { showLocationConfirm = false }
        )
    }
    if (stickerOpen && !recording) StickerPanel(onSend = { sendSticker(it) }, modifier = Modifier.padding(top = 6.dp))
    }
    if (showDisappear) {
        DisappearingDialog(accessToken, conversationId, disappearSeconds, onChanged = { disappearSeconds = it }, onClose = { showDisappear = false })
    }
    if (showPollCreate) {
        PollCreateDialog(accessToken, conversationId, onCreated = { id -> scope.launch { notifyConversationMembers(accessToken, conversationId, id) } }, onClose = { showPollCreate = false })
    }
    if (showSchedule) {
        ScheduleMessageDialog(
            accessToken, conversationId, myUserId, draft,
            onScheduled = { draft = "" },
            onClose = { showSchedule = false }
        )
    }
    if (showSecretModeChooser) {
        AlertDialog(
            onDismissRequest = { showSecretModeChooser = false },
            title = { Text("ChatVerse appearance", color = Ink) },
            text = { Text("Kode rahasia diterima. Pilih tampilan yang ingin digunakan.", color = Color(0xFFD6E6DE)) },
            confirmButton = {
                TextButton(onClick = {
                    applyLiquidGlassPalette(context, true)
                    showSecretModeChooser = false
                    status = "Liquid Glass Mode diaktifkan."
                }) { Text("Liquid Glass Mode", color = Mint) }
            },
            dismissButton = {
                TextButton(onClick = {
                    applyLiquidGlassPalette(context, false)
                    showSecretModeChooser = false
                    status = "Mode Standar diaktifkan."
                }) { Text("Mode Standar", color = Ink) }
            },
            containerColor = if (LiquidGlassState.enabled) Color(0xF21A3027) else Panel
        )
    }
}

private data class GlobalMessage(val id: String, val senderId: String, val content: String, val isRead: Boolean = false, val isDelivered: Boolean = false, val replyToId: String = "", val replyContent: String = "", val replySenderId: String = "", val isDeleted: Boolean = false, val mediaPath: String = "", val mediaMime: String = "", val createdAt: String = "", val edited: Boolean = false)

private data class ChatItem(
    val name: String,
    val message: String,
    val time: String,
    val initial: String,
    val unread: Boolean
)

@Composable
private fun ChatRow(chat: ChatItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF24201D))
            .clickable { }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Color(0xFF0E7C8A)),
            contentAlignment = Alignment.Center
        ) {
            Text(chat.initial, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(chat.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(chat.message, color = Muted, fontSize = 12.sp, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(chat.time, color = Muted, fontSize = 10.sp)
            if (chat.unread) {
                Spacer(Modifier.height(7.dp))
                Box(Modifier.size(7.dp).clip(CircleShape).background(Mint))
            }
        }
    }
}

@Composable
private fun GroupsScreen(accessToken: String) {
    var groups by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var title by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(listOf<SearchProfile>()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var status by remember { mutableStateOf("Memuat grup...") }
    var busy by remember { mutableStateOf(false) }
    var activeId by remember { mutableStateOf("") }
    var activeTitle by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LaunchedEffect(accessToken) {
        while (true) {
            try {
                val response = supabaseCall("/rest/v1/conversations?type=eq.group&select=id,title,created_at&order=created_at.desc", accessToken)
                if (response.first in 200..299) {
                    val rows = org.json.JSONArray(response.second)
                    val loaded = mutableListOf<Pair<String, String>>()
                    for (i in 0 until rows.length()) {
                        val row = rows.getJSONObject(i)
                        loaded.add(row.optString("id") to row.optString("title", "Group"))
                    }
                    groups = loaded
                    status = if (loaded.isEmpty()) "Belum ada grup. Buat grup pertamamu!" else "Grup yang kamu ikuti"
                } else status = "Grup belum dapat dimuat (" + response.first + ")."
            } catch (_: Exception) {
                status = "Periksa koneksi untuk memuat grup."
            }
            delay(10000)
        }
    }

    if (activeId.isNotBlank()) {
        Column {
            TextButton(onClick = { activeId = ""; activeTitle = "" }) { Text("← Kembali ke Groups", color = Mint) }
            GroupChatScreen(accessToken, activeId, activeTitle) { activeId = ""; activeTitle = "" }
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    Text("Groups", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("Buat ruang obrolan bersama teman-temanmu.", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(12.dp))
    Text(status, color = Mint, fontSize = 11.sp)
    LazyColumn(Modifier.fillMaxWidth().height(145.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(groups, key = { it.first }) { group ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp),
                modifier = Modifier.fillMaxWidth().clickable { activeId = group.first; activeTitle = group.second }) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF0E4650)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = Mint)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(group.second, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text("Buka percakapan grup", color = Muted, fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = Cyan)
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Text("Create a group", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    OutlinedTextField(value = title, onValueChange = { title = it.take(60) }, label = { Text("Nama grup") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = query, onValueChange = { query = it.take(40) },
        label = { Text("Cari username teman") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    val groupSearchInteraction = remember { MutableInteractionSource() }
    val groupSearchPressed by groupSearchInteraction.collectIsPressedAsState()
    val groupSearchScale by animateFloatAsState(
        targetValue = if (groupSearchPressed) 0.96f else 1f,
        animationSpec = spring(),
        label = "groupSearchPress"
    )
    Button(onClick = {
        busy = true
        scope.launch {
            try {
                val me = CallApi.myId(accessToken).orEmpty()
                val found = ContactApi.search(accessToken, me, query).map { SearchProfile(it.id, it.number.toString(), it.contactName) }
                results = found
                status = if (found.isEmpty()) "Tidak ada kontak tersimpan yang cocok. Simpan dulu lewat Kontak baru." else "Ketuk nama untuk memilih anggota."
            } catch (_: Exception) { status = "Tidak dapat mencari pengguna." }
            finally { busy = false }
        }
    }, enabled = query.length >= 2 && !busy,
        interactionSource = groupSearchInteraction,
        modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = groupSearchScale, scaleY = groupSearchScale)) {
        Text(if (busy) "Mencari..." else "Cari anggota")
    }
    if (results.isNotEmpty()) {
        LazyColumn(Modifier.fillMaxWidth().height(115.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(results, key = { it.id }) { person ->
                val chosen = selected.contains(person.id)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (chosen) Color(0xFF0E4650) else Panel)
                    .clickable { selected = if (chosen) selected - person.id else selected + person.id }
                    .padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(person.displayName.ifBlank { person.username }, color = Ink, fontSize = 13.sp)
                        Text(idLabel(person.username), color = Muted, fontSize = 10.sp)
                    }
                    Text(if (chosen) "Dipilih ✓" else "Pilih", color = if (chosen) Mint else Cyan, fontSize = 11.sp)
                }
            }
        }
    }
    Text(selected.size.toString() + " anggota dipilih • kamu otomatis menjadi admin", color = Muted, fontSize = 11.sp)
    val createGroupInteraction = remember { MutableInteractionSource() }
    val createGroupPressed by createGroupInteraction.collectIsPressedAsState()
    val createGroupScale by animateFloatAsState(
        targetValue = if (createGroupPressed) 0.96f else 1f,
        animationSpec = spring(),
        label = "createGroupPress"
    )
    Button(onClick = {
        busy = true
        scope.launch {
            try {
                val memberArray = org.json.JSONArray()
                selected.forEach { memberArray.put(it) }
                val body = JSONObject().put("p_title", title.trim()).put("p_member_ids", memberArray)
                val result = supabaseCall("/rest/v1/rpc/create_group_conversation", accessToken, "POST", body)
                if (result.first in 200..299) {
                    val newId = result.second.trim().trim('"')
                    if (newId.isNotBlank()) {
                        activeId = newId
                        activeTitle = title.trim()
                        title = ""
                        query = ""
                        results = emptyList()
                        selected = emptySet()
                        status = "Grup berhasil dibuat."
                    } else status = "Grup dibuat. Muat ulang daftar grup."
                } else status = "Gagal membuat grup (" + result.first + "). Periksa nama dan anggota."
            } catch (_: Exception) { status = "Gagal membuat grup. Periksa koneksi." }
            finally { busy = false }
        }
    }, enabled = title.trim().length >= 2 && !busy,
        interactionSource = createGroupInteraction,
        modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = createGroupScale, scaleY = createGroupScale)) {
        Text(if (busy) "Memproses..." else "Buat grup")
    }
    }
}

@Composable
private fun GroupChatScreen(accessToken: String, conversationId: String, title: String, onLeave: () -> Unit) {
    var myUserId by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<GlobalMessage>()) }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Menghubungkan...") }
    var sending by remember { mutableStateOf(false) }
    var members by remember { mutableStateOf(listOf<Triple<String, String, String>>()) }
    var showMembers by remember { mutableStateOf(false) }
    var pendingRemoval by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var removingMember by remember { mutableStateOf(false) }
    var memberSearch by remember { mutableStateOf("") }
    var memberSearchResults by remember { mutableStateOf(listOf<SearchProfile>()) }
    var addingMemberId by remember { mutableStateOf("") }
    var groupTitle by remember { mutableStateOf(title) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showGroupInvite by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf(title) }
    var pendingRoleChange by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var changingRole by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var leavingGroup by remember { mutableStateOf(false) }
    var groupCreatorId by remember { mutableStateOf("") }
    var showTransferDialog by remember { mutableStateOf(false) }
    var transferringOwnership by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletingGroup by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var uploadingMedia by remember { mutableStateOf(false) }
    var attachMenuOpen by remember { mutableStateOf(false) }
    var showPollCreate by remember { mutableStateOf(false) }
    var stickerOpen by remember { mutableStateOf(false) }
    var headerMenuOpen by remember { mutableStateOf(false) }
    val recorder = remember { VoiceRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var recordMs by remember { mutableStateOf(0L) }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && myUserId.isNotBlank()) {
            uploadingMedia = true
            scope.launch {
                try {
                    val uploaded = uploadChatMedia(context, accessToken, conversationId, myUserId, uri)
                    status = if (uploaded == null) "File tidak didukung atau melebihi batas 20 MB."
                    else sendUploadedMedia(accessToken, conversationId, myUserId, uploaded) ?: "Lampiran terkirim."
                } catch (_: Exception) { status = "Gagal mengirim lampiran." }
                finally { uploadingMedia = false }
            }
        }
    }
    fun sendSticker(bytes: ByteArray) {
        stickerOpen = false
        uploadingMedia = true
        scope.launch {
            try { status = sendStickerMessage(accessToken, conversationId, myUserId, bytes) ?: "Sticker terkirim." }
            catch (_: Exception) { status = "Gagal mengirim sticker." }
            finally { uploadingMedia = false }
        }
    }
    fun beginRecording() {
        if (recorder.start()) { recordMs = 0L; recording = true } else status = "Tidak bisa mulai merekam."
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginRecording() else status = "Izin mikrofon diperlukan untuk voice note."
    }
    LaunchedEffect(recording) {
        while (recording) { recordMs = recorder.elapsedMs(); delay(200) }
    }
    DisposableEffect(Unit) { onDispose { recorder.cancel() } }
    fun finishRecording(send: Boolean) {
        recording = false
        if (!send) { recorder.cancel(); return }
        val result = recorder.stop()
        if (result == null || result.second < 1000L) {
            result?.first?.delete()
            status = "Rekaman terlalu singkat."
            return
        }
        val (file, millis) = result
        uploadingMedia = true
        scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { file.readBytes().also { file.delete() } }
                status = sendVoiceMessage(accessToken, conversationId, myUserId, bytes, millis) ?: "Voice note terkirim."
            } catch (_: Exception) { status = "Gagal mengirim voice note." }
            finally { uploadingMedia = false }
        }
    }

    LaunchedEffect(accessToken, conversationId) {
        try {
            val user = supabaseCall("/auth/v1/user", accessToken)
            if (user.first !in 200..299) {
                status = "Sesi login perlu diperbarui."
                return@LaunchedEffect
            }
            myUserId = JSONObject(user.second).optString("id")
            val groupInfo = supabaseCall("/rest/v1/conversations?id=eq." + conversationId + "&select=created_by", accessToken)
            if (groupInfo.first in 200..299) {
                val groupRows = org.json.JSONArray(groupInfo.second)
                if (groupRows.length() > 0) groupCreatorId = groupRows.getJSONObject(0).optString("created_by")
            }
            while (true) {
                try {
                val memberResponse = supabaseCall("/rest/v1/conversation_members?conversation_id=eq." + conversationId + "&select=user_id,role&order=joined_at.asc", accessToken)
                if (memberResponse.first in 200..299) {
                    val memberRows = org.json.JSONArray(memberResponse.second)
                    val loadedMembers = mutableListOf<Triple<String, String, String>>()
                    val memberLabels = ContactApi.labels(accessToken, (0 until memberRows.length()).map { memberRows.getJSONObject(it).optString("user_id") })
                    for (i in 0 until memberRows.length()) {
                        val row = memberRows.getJSONObject(i)
                        val display = memberLabels[row.optString("user_id")]?.title.orEmpty()
                        val role = row.optString("role", "member")
                        loadedMembers.add(Triple(row.optString("user_id"), if (display.isBlank()) "User " + row.optString("user_id").take(6) else display, role))
                    }
                    members = loadedMembers
                }
                val result = supabaseCall("/rest/v1/messages?conversation_id=eq." + conversationId + "&select=id,sender_id,content,deleted_at,created_at,edited_at,media_path,media_mime_type&order=created_at.desc&limit=150", accessToken)
                if (result.first in 200..299) {
                    val rows = org.json.JSONArray(result.second)
                    val loaded = mutableListOf<GlobalMessage>()
                    for (i in 0 until rows.length()) {
                        val row = rows.getJSONObject(i)
                        loaded.add(GlobalMessage(
                            row.optString("id"), row.optString("sender_id"), row.optString("content"),
                            isDeleted = !row.isNull("deleted_at"),
                            mediaPath = row.optString("media_path").takeIf { it != "null" }.orEmpty(),
                            mediaMime = row.optString("media_mime_type").takeIf { it != "null" }.orEmpty(),
                            createdAt = row.optString("created_at").takeIf { it != "null" }.orEmpty(),
                            edited = !row.isNull("edited_at")
                        ))
                    }
                    messages = loaded
                    status = "Grup • pembaruan otomatis"
                } else status = "Tidak dapat memuat pesan (" + result.first + ")."
                delay(4000)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    status = "Koneksi terputus. Mencoba menyambungkan kembali..."
                    delay(4000)
                }
            }
        } catch (_: Exception) { status = "Koneksi terputus. Periksa internet." }
    }

    Column(Modifier.fillMaxSize().chatWallpaper()) {
    val myRole = members.firstOrNull { it.first == myUserId }?.third.orEmpty()
    val isAdmin = myRole == "admin" || myRole == "owner"
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { showMembers = !showMembers }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape)
                .background(CV.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(groupTitle.firstOrNull()?.uppercase() ?: "G", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(groupTitle, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                if (members.isEmpty()) status else "${members.size} anggota \u2022 ketuk untuk info",
                color = Color(0xFF8A94AD), fontSize = 13.sp, maxLines = 1
            )
        }
        Box {
            IconButton(onClick = { headerMenuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Menu grup", tint = Color(0xFF8A94AD))
            }
            DropdownMenu(expanded = headerMenuOpen, onDismissRequest = { headerMenuOpen = false }) {
                DropdownMenuItem(text = { Text("Info grup") }, onClick = { headerMenuOpen = false; showMembers = true })
                if (isAdmin) DropdownMenuItem(text = { Text("Link undangan") }, onClick = {
                    headerMenuOpen = false; showGroupInvite = true
                })
                if (isAdmin) DropdownMenuItem(text = { Text("Ubah nama") }, onClick = {
                    headerMenuOpen = false; renameDraft = groupTitle; showRenameDialog = true
                })
                if (myUserId == groupCreatorId && groupCreatorId.isNotBlank()) {
                    if (members.any { it.first != myUserId }) DropdownMenuItem(text = { Text("Transfer kepemilikan") }, onClick = {
                        headerMenuOpen = false; showTransferDialog = true
                    })
                    DropdownMenuItem(text = { Text("Hapus grup", color = Color(0xFFFF5470)) }, onClick = {
                        headerMenuOpen = false; showDeleteDialog = true
                    })
                }
                DropdownMenuItem(text = { Text("Keluar dari grup", color = Color(0xFFFF5470)) }, onClick = {
                    headerMenuOpen = false; showLeaveDialog = true
                })
            }
        }
    }
    if (!status.startsWith("Grup \u2022") && !status.startsWith("Menghubungkan") && members.isNotEmpty()) {
        Text(status, color = Mint, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
    }
    var memberProfileFor by remember { mutableStateOf("") }
    if (memberProfileFor.isNotBlank()) {
        PersonProfileDialog(
            accessToken, memberProfileFor,
            onClose = { memberProfileFor = "" },
            onChanged = { updated ->
                if (updated != null) members = members.map { if (it.first == updated.id) Triple(it.first, updated.title, it.third) else it }
            }
        )
    }
    if (showMembers) {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp),
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Anggota grup", color = Ink, fontWeight = FontWeight.SemiBold)
                if (members.isEmpty()) Text("Belum ada data anggota.", color = Muted, fontSize = 12.sp)
                members.forEach { member ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF0E4650)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = Mint, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(9.dp))
                        Text(member.second, color = Ink, fontSize = 12.sp,
                            modifier = Modifier.weight(1f).clickable { memberProfileFor = member.first })
                        Text(when (member.third) { "owner" -> "OWNER"; "admin" -> "ADMIN"; else -> "MEMBER" },
                            color = if (member.third == "owner" || member.third == "admin") Mint else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        if ((myRole == "admin" || myRole == "owner") && member.first != myUserId && member.first != groupCreatorId) {
                            TextButton(onClick = { pendingRoleChange = member }) {
                                Text(if (member.third == "admin") "Jadikan member" else "Jadikan admin", color = Cyan, fontSize = 9.sp)
                            }
                        }
                        if ((myRole == "admin" || myRole == "owner") && member.third == "member") {
                            TextButton(onClick = { pendingRemoval = member }) { Text("Keluarkan", color = Color(0xFFFF9A9A), fontSize = 10.sp) }
                        }
                    }
                }
                if (myRole == "admin" || myRole == "owner") {
                    Spacer(Modifier.height(8.dp))
                    Text("Tambah anggota", color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    OutlinedTextField(value = memberSearch, onValueChange = {
                        memberSearch = it.take(40)
                    }, label = { Text("Nama kontak") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        scope.launch {
                            try {
                                val found = ContactApi.search(accessToken, myUserId, memberSearch)
                                    .filter { p -> members.none { it.first == p.id } && p.id != myUserId }
                                    .map { SearchProfile(it.id, it.number.toString(), it.contactName) }
                                memberSearchResults = found
                                status = if (found.isEmpty()) "Tidak ada kontak tersimpan yang cocok. Simpan dulu lewat Kontak baru." else "Pilih pengguna untuk ditambahkan."
                            } catch (_: Exception) { status = "Tidak dapat mencari pengguna." }
                        }
                    }, enabled = memberSearch.length >= 2, modifier = Modifier.fillMaxWidth()) { Text("Cari pengguna") }
                    memberSearchResults.forEach { person ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(person.displayName.ifBlank { person.username }, color = Ink, fontSize = 12.sp)
                                Text(idLabel(person.username), color = Muted, fontSize = 10.sp)
                            }
                            TextButton(enabled = addingMemberId.isBlank(), onClick = {
                                addingMemberId = person.id
                                scope.launch {
                                    try {
                                        val payload = JSONObject().put("p_conversation_id", conversationId).put("p_member_id", person.id)
                                        val result = supabaseCall("/rest/v1/rpc/add_group_member", accessToken, "POST", payload)
                                        if (result.first in 200..299) {
                                            memberSearchResults = memberSearchResults.filterNot { it.id == person.id }
                                            status = "Anggota berhasil ditambahkan."
                                        } else status = "Gagal menambahkan anggota (" + result.first + ")."
                                    } catch (_: Exception) { status = "Tidak dapat menambahkan anggota." }
                                    finally { addingMemberId = "" }
                                }
                            }) { Text(if (addingMemberId == person.id) "..." else "Tambah", color = Mint, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    if (showGroupInvite) ShareInviteDialog(accessToken, "group", conversationId, "Undang ke $groupTitle") { showGroupInvite = false }
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Ubah nama grup") },
            text = {
                OutlinedTextField(value = renameDraft, onValueChange = { renameDraft = it.take(60) },
                    label = { Text("Nama grup") }, singleLine = true)
            },
            confirmButton = {
                TextButton(enabled = renameDraft.trim().length >= 2, onClick = {
                    scope.launch {
                        try {
                            val payload = JSONObject().put("p_conversation_id", conversationId).put("p_title", renameDraft.trim())
                            val result = supabaseCall("/rest/v1/rpc/rename_group_conversation", accessToken, "POST", payload)
                            if (result.first in 200..299) {
                                groupTitle = renameDraft.trim()
                                status = "Nama grup berhasil diperbarui."
                                showRenameDialog = false
                            } else status = "Gagal mengubah nama grup (" + result.first + ")."
                        } catch (_: Exception) { status = "Tidak dapat mengubah nama grup." }
                    }
                }) { Text("Simpan", color = Mint) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Batal") } }
        )
    }
    if (showTransferDialog) {
        AlertDialog(
            onDismissRequest = { if (!transferringOwnership) showTransferDialog = false },
            title = { Text("Transfer kepemilikan grup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pilih anggota yang akan menjadi pemilik baru. Kamu akan tetap menjadi admin.", color = Muted, fontSize = 12.sp)
                    members.filter { it.first != myUserId }.forEach { candidate ->
                        TextButton(enabled = !transferringOwnership, onClick = {
                            transferringOwnership = true
                            scope.launch {
                                try {
                                    val payload = JSONObject().put("p_conversation_id", conversationId).put("p_new_owner", candidate.first)
                                    val result = supabaseCall("/rest/v1/rpc/transfer_group_ownership", accessToken, "POST", payload)
                                    if (result.first in 200..299) {
                                        groupCreatorId = candidate.first
                                        members = members.map { member ->
                                            when (member.first) {
                                                candidate.first -> Triple(member.first, member.second, "owner")
                                                myUserId -> Triple(member.first, member.second, "admin")
                                                else -> member
                                            }
                                        }
                                        status = "Kepemilikan grup berhasil dipindahkan."
                                        showTransferDialog = false
                                    } else status = "Transfer gagal (" + result.first + ")."
                                } catch (_: Exception) { status = "Tidak dapat memindahkan kepemilikan." }
                                finally { transferringOwnership = false }
                            }
                        }) { Text(candidate.second + "  •  Jadikan pemilik", color = Cyan) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTransferDialog = false }, enabled = !transferringOwnership) { Text("Tutup") } }
        )
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!deletingGroup) showDeleteDialog = false },
            title = { Text("Hapus grup secara permanen?") },
            text = { Text("Semua pesan dan keanggotaan grup ini akan dihapus untuk seluruh anggota. Tindakan ini tidak dapat dibatalkan.") },
            confirmButton = {
                TextButton(enabled = !deletingGroup, onClick = {
                    deletingGroup = true
                    scope.launch {
                        try {
                            val payload = JSONObject().put("p_conversation_id", conversationId)
                            val result = supabaseCall("/rest/v1/rpc/delete_group_conversation", accessToken, "POST", payload)
                            if (result.first in 200..299) onLeave()
                            else status = "Tidak dapat menghapus grup (" + result.first + ")."
                        } catch (_: Exception) { status = "Gagal menghapus grup. Periksa koneksi." }
                        finally { deletingGroup = false; showDeleteDialog = false }
                    }
                }) { Text(if (deletingGroup) "Menghapus..." else "Hapus permanen", color = Color(0xFFFF7777)) }
            },
            dismissButton = { TextButton(enabled = !deletingGroup, onClick = { showDeleteDialog = false }) { Text("Batal") } }
        )
    }
    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!leavingGroup) showLeaveDialog = false },
            title = { Text("Keluar dari grup?") },
            text = { Text("Kamu akan dikeluarkan dari daftar anggota dan tidak bisa lagi membaca atau mengirim pesan grup ini. Pembuat grup harus memindahkan kepemilikan atau menghapus grup terlebih dahulu.") },
            confirmButton = {
                TextButton(enabled = !leavingGroup, onClick = {
                    leavingGroup = true
                    scope.launch {
                        try {
                            val payload = JSONObject().put("p_conversation_id", conversationId)
                            val result = supabaseCall("/rest/v1/rpc/leave_group_conversation", accessToken, "POST", payload)
                            if (result.first in 200..299) {
                                showLeaveDialog = false
                                onLeave()
                            } else {
                                status = "Tidak dapat keluar dari grup (" + result.first + "). Jika kamu pembuat grup, pindahkan kepemilikan atau hapus grup terlebih dahulu."
                            }
                        } catch (_: Exception) { status = "Tidak dapat keluar dari grup. Periksa koneksi." }
                        finally { leavingGroup = false }
                    }
                }) { Text(if (leavingGroup) "Memproses..." else "Keluar", color = Color(0xFFFF7777)) }
            },
            dismissButton = {
                TextButton(enabled = !leavingGroup, onClick = { showLeaveDialog = false }) { Text("Batal") }
            }
        )
    }
    if (pendingRoleChange != null) {
        val target = pendingRoleChange!!
        val promote = target.third != "admin"
        AlertDialog(
            onDismissRequest = { if (!changingRole) pendingRoleChange = null },
            title = { Text(if (promote) "Jadikan admin?" else "Turunkan menjadi anggota?") },
            text = { Text(if (promote) target.second + " akan mendapat hak admin grup." else target.second + " tidak lagi memiliki hak admin.") },
            confirmButton = {
                TextButton(enabled = !changingRole, onClick = {
                    changingRole = true
                    scope.launch {
                        try {
                            val payload = JSONObject().put("p_conversation_id", conversationId)
                                .put("p_member_id", target.first).put("p_make_admin", promote)
                            val result = supabaseCall("/rest/v1/rpc/set_group_member_admin", accessToken, "POST", payload)
                            if (result.first in 200..299) {
                                members = members.map { if (it.first == target.first) Triple(it.first, it.second, if (promote) "admin" else "member") else it }
                                status = if (promote) "Hak admin berhasil diberikan." else "Hak admin berhasil dicabut."
                            } else status = "Gagal mengubah peran (" + result.first + ")."
                        } catch (_: Exception) { status = "Tidak dapat mengubah peran anggota." }
                        finally { changingRole = false; pendingRoleChange = null }
                    }
                }) { Text(if (changingRole) "Memproses..." else "Konfirmasi", color = Mint) }
            },
            dismissButton = { TextButton(enabled = !changingRole, onClick = { pendingRoleChange = null }) { Text("Batal") } }
        )
    }
    if (pendingRemoval != null) {
        val target = pendingRemoval!!
        AlertDialog(
            onDismissRequest = { if (!removingMember) pendingRemoval = null },
            title = { Text("Keluarkan anggota?") },
            text = { Text("Keluarkan ${target.second} dari grup ini? Anggota tersebut tidak dapat mengirim atau membaca pesan grup setelah dikeluarkan.") },
            confirmButton = {
                TextButton(enabled = !removingMember, onClick = {
                    removingMember = true
                    scope.launch {
                        try {
                            val payload = JSONObject().put("p_conversation_id", conversationId).put("p_member_id", target.first)
                            val result = supabaseCall("/rest/v1/rpc/remove_group_member", accessToken, "POST", payload)
                            if (result.first in 200..299) {
                                members = members.filterNot { it.first == target.first }
                                status = "Anggota berhasil dikeluarkan."
                            } else status = "Gagal mengeluarkan anggota (${result.first})."
                        } catch (_: Exception) { status = "Tidak dapat mengeluarkan anggota." }
                        finally { removingMember = false; pendingRemoval = null }
                    }
                }) { Text(if (removingMember) "Memproses..." else "Keluarkan", color = Color(0xFFFF7777)) }
            },
            dismissButton = {
                TextButton(enabled = !removingMember, onClick = { pendingRemoval = null }) { Text("Batal") }
            }
        )
    }
    Spacer(Modifier.height(6.dp))
    val nameById = members.associate { it.first to it.second }
    val senderPalette = listOf(0xFF53BDEB, 0xFFFFA726, 0xFFAB47BC, 0xFF66BB6A, 0xFFEF5350, 0xFF26C6DA, 0xFFFFCA28, 0xFF8D6E63)
    LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(), reverseLayout = true, contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
            val mine = message.senderId == myUserId
            val older = messages.getOrNull(index + 1)
            val showDay = message.createdAt.isNotBlank() && (older == null || chatDayKey(older.createdAt) != chatDayKey(message.createdAt))
            val sameAsOlder = older != null && older.senderId == message.senderId && !showDay
            val newer = messages.getOrNull(index - 1)
            val lastInGroup = newer == null || newer.senderId != message.senderId ||
                (newer.createdAt.isNotBlank() && chatDayKey(newer.createdAt) != chatDayKey(message.createdAt))
            val isSticker = message.mediaPath.isNotBlank() && isStickerPath(message.mediaPath)
            Column(Modifier.padding(top = if (sameAsOlder) 0.dp else 6.dp)) {
                if (showDay) DaySeparator(formatDayLabel(message.createdAt))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp, bottomStart = if (mine || !lastInGroup) 17.dp else 4.dp, bottomEnd = if (!mine || !lastInGroup) 17.dp else 4.dp))
                            .background(if (isSticker) Color.Transparent else if (mine) ChatThemes.ownBubble else ChatThemes.peerBubble)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        if (!mine && !sameAsOlder) {
                            Text(
                                nameById[message.senderId] ?: ("User " + message.senderId.take(6)),
                                color = Color(senderPalette[kotlin.math.abs(message.senderId.hashCode()) % senderPalette.size]),
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                            )
                        }
                        if (message.mediaPath.isNotBlank() && !message.isDeleted) {
                            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides if (mine) ChatThemes.onOwn else Ink) {
                            ChatAttachment(
                                accessToken = accessToken,
                                path = message.mediaPath,
                                mime = message.mediaMime,
                                name = message.content,
                                onOpen = {
                                    scope.launch {
                                        if (!openChatMedia(context, accessToken, message.mediaPath)) status = "Lampiran tidak dapat dibuka."
                                    }
                                }
                            )
                            }
                        } else {
                            val groupPollId = if (message.isDeleted) null else PollMarker.idOf(message.content)
                            if (groupPollId != null) {
                                PollCard(accessToken, groupPollId, myUserId, PollMarker.title(message.content), if (mine) ChatThemes.onOwn else Ink)
                            } else {
                                Text(
                                    if (message.isDeleted) "Pesan telah dihapus" else message.content,
                                    color = if (message.isDeleted) Muted else if (mine) ChatThemes.onOwn else Ink, fontSize = 15.sp
                                )
                            }
                        }
                        val clock = formatClock(message.createdAt)
                        if (clock.isNotEmpty()) {
                            Text(
                                if (message.edited && !message.isDeleted) "diedit  $clock" else clock,
                                color = if (mine) ChatThemes.onOwn.copy(alpha = 0.65f) else Ink.copy(alpha = 0.55f), fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.End).padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        if (messages.isEmpty()) item { Text("Belum ada pesan di grup ini.", color = Muted, fontSize = 12.sp) }
    }
    Spacer(Modifier.height(8.dp))
    if (recording) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Ink.copy(alpha = 0.10f)).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { finishRecording(false) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Batalkan", tint = Color(0xFFFF5470))
            }
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5470)))
            Spacer(Modifier.width(8.dp))
            val secs = (recordMs / 1000).toInt()
            Text("${secs / 60}:${"%02d".format(secs % 60)}", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("Merekam…", color = Color(0xFF8A94AD), fontSize = 13.sp)
            Spacer(Modifier.width(8.dp))
            IconButton(modifier = Modifier.size(38.dp).clip(CircleShape).background(Mint), onClick = { finishRecording(true) }) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Kirim voice note", tint = Color(0xFF021417), modifier = Modifier.size(20.dp))
            }
        }
    } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GlassIconButton(
            Icons.Rounded.Add, "Lampirkan file", Modifier.padding(end = 8.dp).graphicsLayer(rotationZ = if (attachMenuOpen) 45f else 0f),
            size = 40.dp, iconTint = Mint
        ) { if (!uploadingMedia && !sending) { attachMenuOpen = !attachMenuOpen; if (attachMenuOpen) stickerOpen = false } }
        // One rounded capsule holds the field, sticker and camera, like the newer WhatsApp composer.
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(26.dp))
                .glassSurface(shape = RoundedCornerShape(26.dp), blurRadius = 16.dp, tint = Color(0xFF1C1C1E).copy(alpha = 0.60f), saturation = 1.4f, lens = 0.3f)
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.05f), Color(0xFF9FE8FF).copy(alpha = 0.16f))), RoundedCornerShape(26.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = draft,
                onValueChange = { value -> draft = value.take(2000) },
                modifier = Modifier.weight(1f).padding(start = 16.dp, top = 11.dp, bottom = 11.dp),
                maxLines = 5,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 16.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Mint),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) Text("Pesan", color = Color(0xFF8A94AD), fontSize = 16.sp)
                        inner()
                    }
                }
            )
            IconButton(onClick = { stickerOpen = !stickerOpen }, enabled = !uploadingMedia && !sending, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.EmojiEmotions, contentDescription = "Sticker", tint = if (stickerOpen) Mint else Color(0xFF8A94AD))
            }
            if (draft.isBlank()) IconButton(
                onClick = { mediaPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp")) },
                enabled = !uploadingMedia && !sending, modifier = Modifier.size(40.dp)
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Kirim foto", tint = Color(0xFF8A94AD))
            }
        }
        Spacer(Modifier.width(8.dp))
        if (draft.isBlank()) IconButton(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(Mint),
            enabled = !uploadingMedia && !sending && myUserId.isNotBlank(),
            onClick = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) beginRecording() else micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
            }
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = "Rekam voice note", tint = Color(0xFF021417), modifier = Modifier.size(20.dp))
        } else IconButton(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(if (!sending) Mint else Color(0xFF3A3A3C)),
            enabled = !sending && !uploadingMedia && myUserId.isNotBlank(),
            onClick = {
                val content = draft.trim()
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                sending = true
                scope.launch {
                    try {
                        val payload = JSONObject().put("conversation_id", conversationId).put("sender_id", myUserId)
                            .put("message_type", "text").put("content", content)
                        val result = supabaseCall("/rest/v1/messages?select=id,sender_id,content,deleted_at", accessToken, "POST", payload, true)
                        if (result.first in 200..299) {
                            val created = org.json.JSONArray(result.second).optJSONObject(0)
                            val messageId = created?.optString("id").orEmpty()
                            if (created != null && messageId.isNotBlank()) {
                                messages = listOf(
                                    GlobalMessage(
                                        messageId,
                                        created.optString("sender_id", myUserId),
                                        created.optString("content", content),
                                        isDeleted = !created.isNull("deleted_at"),
                                        createdAt = java.time.Instant.now().toString()
                                    )
                                ) + messages.filterNot { it.id == messageId }
                            }
                            listState.scrollToItem(0)
                            notifyConversationMembers(accessToken, conversationId, messageId)
                            draft = ""
                            status = "Pesan terkirim"
                        } else status = "Pesan gagal dikirim (" + result.first + ")."
                    } catch (_: Exception) { status = "Gagal mengirim pesan." }
                    finally { sending = false }
                }
            }
        ) {
            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Kirim", tint = Color(0xFF021417), modifier = Modifier.size(20.dp))
        }
    }
    if (attachMenuOpen && !recording) AttachTray(
        onPhoto = { attachMenuOpen = false; mediaPicker.launch(arrayOf("image/jpeg", "image/png", "image/webp", "video/mp4")) },
        onDocument = { attachMenuOpen = false; mediaPicker.launch(arrayOf("application/pdf")) },
        onSticker = { attachMenuOpen = false; stickerOpen = true },
        onPoll = { attachMenuOpen = false; showPollCreate = true },
    )
    if (showPollCreate) {
        PollCreateDialog(accessToken, conversationId, onCreated = { id -> scope.launch { notifyConversationMembers(accessToken, conversationId, id) } }, onClose = { showPollCreate = false })
    }
    if (stickerOpen && !recording) StickerPanel(onSend = { sendSticker(it) }, modifier = Modifier.padding(top = 6.dp))
}

    }
 
@Composable
private fun AnimatedActionButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(),
        label = "actionButtonPress"
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(if (LiquidGlassState.enabled) 28.dp else 16.dp))
            .background(Mint)
            .border(if (LiquidGlassState.enabled) 1.dp else 0.dp, Ink.copy(alpha = if (LiquidGlassState.enabled) 0.18f else 0f), RoundedCornerShape(if (LiquidGlassState.enabled) 28.dp else 16.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = AccentThemeState.onAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun AnimatedSendButton(enabled: Boolean, sending: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.93f else 1f,
        animationSpec = spring(),
        label = "sendButtonPress"
    )
    Box(
        modifier = Modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(if (LiquidGlassState.enabled) 28.dp else 16.dp))
            .background(if (enabled) Mint else Mint.copy(alpha = 0.35f))
            .border(if (LiquidGlassState.enabled) 1.dp else 0.dp, Ink.copy(alpha = if (LiquidGlassState.enabled) 0.16f else 0f), RoundedCornerShape(if (LiquidGlassState.enabled) 28.dp else 16.dp))
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(if (sending) "Mengirim…" else "Send", color = AccentThemeState.onAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

private data class StoryItem(val id:String,val userId:String,val type:String,val text:String,val caption:String,val audience:String,val mediaPath:String,val expiresAt:String,val createdAt:String="",val musicPath:String="",val musicTitle:String="",val musicStartMs:Int=0)

@Composable
private fun UpdatesScreen(accessToken:String) {
    var myId by remember { mutableStateOf("") }
    var stories by remember { mutableStateOf(listOf<StoryItem>()) }
    var viewerAuthor by remember { mutableStateOf<String?>(null) }
    var viewerStart by remember { mutableStateOf(0) }
    var draft by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("everyone") }
    var composeText by remember { mutableStateOf(false) }
    var draftMusic by remember { mutableStateOf<StoryMusic?>(null) }
    var musicPickerOpen by remember { mutableStateOf(false) }
    var liveList by remember { mutableStateOf(listOf<com.chatverse.app.ui.live.LiveStream>()) }
    var liveRoom by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var liveTitleOpen by remember { mutableStateOf(false) }
    var liveTitle by remember { mutableStateOf("") }
    var liveCameraOpen by remember { mutableStateOf(false) }
    LaunchedEffect(accessToken, liveRoom) {
        while (true) {
            liveList = com.chatverse.app.ui.live.LiveApi.listActive(accessToken)
            kotlinx.coroutines.delay(15000)
        }
    }
    var friendsOpen by remember { mutableStateOf(false) }
    var closeFriends by remember { mutableStateOf(listOf<Pair<String,String>>()) }
    var friendQuery by remember { mutableStateOf("") }
    var friendResults by remember { mutableStateOf(listOf<Triple<String,String,String>>()) }
    var status by remember { mutableStateOf("Memuat Stories...") }
    var storyProfiles by remember { mutableStateOf(mapOf<String, Pair<String, String>>()) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiPrefs = remember { context.getSharedPreferences("chatverse_ui", android.content.Context.MODE_PRIVATE) }
    var seenIds by remember { mutableStateOf(uiPrefs.getStringSet("seen_stories", emptySet()).orEmpty().toSet()) }
    fun markSeen(id: String) {
        if (id in seenIds) return
        seenIds = seenIds + id
        uiPrefs.edit().putStringSet("seen_stories", seenIds.toList().takeLast(400).toSet()).apply()
    }
    suspend fun reload() {
        try {
            val u=supabaseCall("/auth/v1/user",accessToken)
            if(u.first !in 200..299){status="Sesi perlu diperbarui.";return}
            myId=JSONObject(u.second).optString("id")
            val now=java.time.Instant.now().toString()
            val r=supabaseCall("/rest/v1/stories?expires_at=gt.${URLEncoder.encode(now,"UTF-8")}&select=id,user_id,story_type,text_content,caption,audience,media_path,expires_at,created_at,music_path,music_title,music_start_ms&order=created_at.desc&limit=100",accessToken)
            if(r.first !in 200..299){status="Stories gagal dimuat (${r.first}).";return}
            val a=org.json.JSONArray(r.second)
            stories=(0 until a.length()).map { i -> val x=a.getJSONObject(i); StoryItem(x.optString("id"),x.optString("user_id"),x.optString("story_type"),x.optString("text_content"),x.optString("caption"),x.optString("audience"),x.optString("media_path").let{if(it=="null")"" else it},x.optString("expires_at"),x.optString("created_at"),x.optString("music_path").let{if(it=="null")"" else it},x.optString("music_title").let{if(it=="null")"" else it},x.optInt("music_start_ms",0)) }
            val authorIds=(stories.map{it.userId}+myId).filter{it.isNotBlank()}.distinct()
            if(authorIds.isNotEmpty()){
                storyProfiles=ContactApi.labels(accessToken,authorIds).mapValues{it.value.title to it.value.avatarUrl}
            }
            val cf=supabaseCall("/rest/v1/story_close_friends?owner_id=eq.$myId&select=friend_id",accessToken)
            if(cf.first in 200..299){
                val ar=org.json.JSONArray(cf.second)
                val ids=(0 until ar.length()).map{ar.getJSONObject(it).optString("friend_id")}.filter{it.isNotBlank()}
                if(ids.isEmpty()) closeFriends=emptyList() else {
                    val names=ContactApi.labels(accessToken,ids)
                    closeFriends=ids.map{it to (names[it]?.title.orEmpty())}
                }
            }
            status=if(stories.isEmpty())"Belum ada Story aktif." else "Story aktif • kedaluwarsa otomatis 24 jam"
        }catch(_:Exception){status="Koneksi bermasalah."}
    }

    // Uploads the chosen music (if any) and returns (music_path, music_title) for the stories row.
    suspend fun prepareMusic(storyId: String): Pair<String, String>? {
        val m = draftMusic ?: return null
        m.builtinKey()?.let { return it to m.title }
        val uri = m.uri ?: return null
        val mime = context.contentResolver.getType(uri).orEmpty().let { if (it.startsWith("audio/")) it else "audio/mpeg" }
        val ext = when (mime) { "audio/mp4", "audio/x-m4a" -> "m4a"; "audio/aac" -> "aac"; "audio/ogg" -> "ogg"; "audio/wav", "audio/x-wav" -> "wav"; else -> "mp3" }
        val bytes = withContext(Dispatchers.IO) {
            // Bounded read: a long lossless file used to be loaded completely into memory and crashed the app.
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val limit = 8 * 1024 * 1024
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > limit) return@use null
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                }
            }.getOrNull()
        } ?: return null
        val path = "$myId/$storyId/music.$ext"
        val ok = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(BuildConfig.SUPABASE_URL + "/storage/v1/object/story-media/" + path)
                .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", mime)
                .post(bytes.toRequestBody(mime.toMediaType()))
                .build()
            runCatching { httpClient.newCall(request).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
        return if (ok) path to m.title else null
    }
    val uploadStoryMedia: (Uri, String) -> Unit = { uri, type ->
        scope.launch {
            busy = true
            try {
                val mime = (context.contentResolver.getType(uri).orEmpty().ifBlank { if (uri.scheme == "file") "video/mp4" else "" }).let { if (type == "live" && it.startsWith("video/")) "video/mp4" else it }
                val allowed = if (type == "image") listOf("image/jpeg","image/png","image/webp") else listOf("video/mp4")
                if (mime !in allowed && !(type == "live" && mime.startsWith("video/"))) {
                    status = if (type == "image") "Format foto harus JPG, PNG, atau WEBP." else "Video harus MP4."
                } else {
                    // Read with a hard cap so oversized videos cannot consume unbounded memory.
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            var exceededLimit = false
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > 20 * 1024 * 1024) {
                                    exceededLimit = true
                                    break
                                }
                                output.write(buffer, 0, count)
                            }
                            if (exceededLimit) null else output.toByteArray()
                        }
                    }
                    if (bytes == null || bytes.isEmpty()) {
                        status = "File kosong atau melebihi batas 20 MB."
                    } else {
                        val storyId = java.util.UUID.randomUUID().toString()
                        val extension = when (mime) { "image/jpeg" -> "jpg"; "image/png" -> "png"; "image/webp" -> "webp"; else -> "mp4" }
                        val path = "$myId/$storyId/media.$extension"
                        val music = prepareMusic(storyId)
                        if (draftMusic != null && music == null) status = "Musik tidak bisa diunggah (maks. 8 MB), status dikirim tanpa musik."
                        val row = JSONObject().put("id",storyId).put("user_id",myId).put("story_type",type)
                            .put("text_content","").put("caption",caption.trim()).put("audience",audience).put("media_path",path)
                        if (music != null) row.put("music_path",music.first).put("music_title",music.second).put("music_start_ms",draftMusic?.startMs ?: 0)
                        val record = supabaseCall("/rest/v1/stories", accessToken, "POST", row)
                        if (record.first !in 200..299) {
                            status = "Data Story gagal dibuat (${record.first})."
                        } else {
                            val uploaded = withContext(Dispatchers.IO) {
                                val request = Request.Builder()
                                    .url(BuildConfig.SUPABASE_URL + "/storage/v1/object/story-media/" + path)
                                    .addHeader("apikey",BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                                    .addHeader("Authorization","Bearer $accessToken")
                                    .addHeader("Content-Type",mime)
                                    .post(bytes.toRequestBody(mime.toMediaType()))
                                    .build()
                                httpClient.newCall(request).execute().use { it.isSuccessful }
                            }
                            if (uploaded) {
                                caption = ""
                                draftMusic = null
                                reload()
                                status = "Story media berhasil diunggah dan berlaku 24 jam."
                            } else {
                                supabaseCall("/rest/v1/stories?id=eq.$storyId",accessToken,"DELETE")
                                status = "Upload gagal. Data Story dibersihkan."
                            }
                        }
                    }
                }
            } catch (_: Exception) { status = "Upload gagal. Periksa koneksi dan izin file." }
            finally { busy = false }
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) uploadStoryMedia(uri,"image")
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) uploadStoryMedia(uri,"video")
    }
    if (liveCameraOpen) {
        LiveCaptureDialog(
            onClose = { liveCameraOpen = false },
            onCaptured = { file -> liveCameraOpen = false; uploadStoryMedia(Uri.fromFile(file), "live") }
        )
    }
    liveRoom?.let { (id, host, _) ->
        com.chatverse.app.ui.live.LiveRoomDialog(accessToken, id, host, onClose = { liveRoom = null })
    }
    if (liveTitleOpen) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { liveTitleOpen = false },
            containerColor = CV.surface,
            title = { Text("Mulai Live", color = Ink) },
            text = {
                OutlinedTextField(value = liveTitle, onValueChange = { liveTitle = it.take(80) },
                    label = { Text("Judul live (opsional)") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    liveTitleOpen = false
                    scope.launch {
                        if (!RemoteConfig.enabled("live")) { status = RemoteConfig.DISABLED_MESSAGE; return@launch }
                        val id = com.chatverse.app.ui.live.LiveApi.create(accessToken, liveTitle.trim())
                        if (id == null) status = "Live gagal dimulai. Coba lagi."
                        else { liveTitle = ""; liveRoom = Triple(id, "Kamu", true) }
                    }
                }) { Text("Mulai") }
            },
            dismissButton = { TextButton(onClick = { liveTitleOpen = false }) { Text("Batal", color = Muted) } }
        )
    }
    if (musicPickerOpen) {
        MusicPickerDialog(selected = draftMusic, onPick = { draftMusic = it; musicPickerOpen = false }, onDismiss = { musicPickerOpen = false })
    }

    LaunchedEffect(accessToken){reload()}
    val viewing = viewerAuthor
    if (viewing != null) {
        val authorStories = stories.filter { it.userId == viewing }.sortedBy { it.createdAt }
        if (authorStories.isEmpty()) {
            LaunchedEffect(Unit) { viewerAuthor = null }
        } else {
            StoryViewer(
                accessToken = accessToken,
                myId = myId,
                stories = authorStories,
                startIndex = viewerStart.coerceIn(0, authorStories.lastIndex),
                profile = storyProfiles[viewing],
                onClose = { viewerAuthor = null },
                onSeen = { markSeen(it) },
                onDeleted = { id -> stories = stories.filterNot { it.id == id } }
            )
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = if (LiquidGlassState.enabled) 110.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Pembaruan", color = CV.text, fontFamily = DisplayFont, fontSize = 34.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        )
        val myStories = stories.filter { it.userId == myId }
        val myProfile = storyProfiles[myId]
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel)
                .clickable(enabled = myStories.isNotEmpty()) { viewerStart = 0; viewerAuthor = myId }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                AvatarCircle(myProfile?.second.orEmpty(), myProfile?.first.orEmpty(), 56.dp,
                    modifier = if (myStories.isNotEmpty()) Modifier.border(2.dp, Mint, CircleShape).padding(3.dp) else Modifier)
                Box(
                    Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(Mint).clickable { composeText = true },
                    contentAlignment = Alignment.Center
                ) { Text("+", color = AccentThemeState.onAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Status saya", color = CV.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    if (myStories.isEmpty()) "Belum ada status. Hilang setelah 24 jam." else "${myStories.size} status \u2022 " + storyAgo(myStories.maxOf { it.createdAt }),
                    color = Muted, fontSize = 13.sp
                )
            }
        }
        StatusSectionLabel("BUAT STATUS")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusActionTile("Teks", Icons.Rounded.Edit, composeText, Modifier.weight(1f)) { composeText = !composeText }
            StatusActionTile("Foto", Icons.Rounded.Image, false, Modifier.weight(1f)) { if (!busy) imagePicker.launch("image/*") }
            StatusActionTile("Video", Icons.Rounded.Videocam, false, Modifier.weight(1f)) { if (!busy) videoPicker.launch("video/mp4") }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(if (draftMusic != null) Mint.copy(alpha = 0.14f) else Ink.copy(alpha = 0.06f))
                .clickable { musicPickerOpen = true }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (draftMusic != null) Mint else Muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(draftMusic?.title ?: "Tambah musik", color = CV.text, fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1)
                Text(if (draftMusic != null) "Dipasang di status berikutnya" else "Pilih lagu bawaan atau dari HP", color = Muted, fontSize = 12.sp)
            }
            if (draftMusic != null) TextButton(onClick = { draftMusic = null }) { Text("Hapus", color = Muted) }
        }
        Text("Foto dan video maks. 20 MB. Musik diputar 15 detik pilihanmu.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
        if (composeText) {
        OutlinedTextField(value=draft,onValueChange={draft=it.take(2000)},label={Text("Tulis Story (maks. 2000)")},modifier=Modifier.fillMaxWidth(),minLines=2)
        OutlinedTextField(value=caption,onValueChange={caption=it.take(500)},label={Text("Caption opsional")},modifier=Modifier.fillMaxWidth())
        TextButton(onClick={audience=if(audience=="everyone")"close_friends" else "everyone"}){Text(if(audience=="everyone")"Audiens: Semua pengguna" else "Audiens: Close Friends",color=Cyan)}
        Button(enabled=draft.isNotBlank()&&!busy,modifier=Modifier.fillMaxWidth(),onClick={scope.launch{busy=true;try{val sid=java.util.UUID.randomUUID().toString();val music=prepareMusic(sid);val row=JSONObject().put("id",sid).put("user_id",myId).put("story_type","text").put("text_content",draft.trim()).put("caption",caption.trim()).put("audience",audience);if(music!=null)row.put("music_path",music.first).put("music_title",music.second).put("music_start_ms",draftMusic?.startMs ?: 0);val r=supabaseCall("/rest/v1/stories",accessToken,"POST",row);if(r.first in 200..299){ChatVerseAnalytics.capture("story_published");draft="";caption="";draftMusic=null;reload();status="Story diterbitkan; berlaku 24 jam."}else status="Gagal membuat Story (${r.first})."}finally{busy=false}}}){Text(if(busy)"Menerbitkan..." else "Terbitkan Story")}
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(Ink.copy(alpha = 0.07f))
                .clickable { friendsOpen = !friendsOpen }.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Teman dekat", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(if (closeFriends.isEmpty()) "Pilih siapa yang bisa melihat status privatmu" else "${closeFriends.size} teman dipilih", color = Color(0xFF8A94AD), fontSize = 13.sp)
            }
            Icon(if (friendsOpen) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF8A94AD))
        }
        if (friendsOpen) {
        OutlinedTextField(value=friendQuery,onValueChange={friendQuery=it.take(40)},label={Text("Nama kontak")},singleLine=true,modifier=Modifier.fillMaxWidth())
        Button(enabled=friendQuery.length>=2&&!busy,modifier=Modifier.fillMaxWidth(),onClick={scope.launch{busy=true;try{val found=ContactApi.search(accessToken,myId,friendQuery);friendResults=found.map{Triple(it.id,it.number.toString(),it.contactName)};status=if(friendResults.isEmpty())"Tidak ada kontak tersimpan yang cocok. Simpan dulu lewat Kontak baru." else "Pilih akun untuk menambahkan."}finally{busy=false}}}){Text("Cari teman")}
        friendResults.forEach{f->Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(f.third.ifBlank{f.second},color=Color.White,fontSize=12.sp);Text(idLabel(f.second),color=Muted,fontSize=10.sp)};TextButton(enabled=!busy&&closeFriends.none{it.first==f.first},onClick={scope.launch{busy=true;try{val r=supabaseCall("/rest/v1/story_close_friends",accessToken,"POST",JSONObject().put("owner_id",myId).put("friend_id",f.first));if(r.first in 200..299){closeFriends=closeFriends+(f.first to f.second);friendResults=friendResults.filterNot{it.first==f.first}}else status="Gagal menambahkan (${r.first})."}finally{busy=false}}}){Text("Tambah",color=Mint)}}}
        closeFriends.forEach{friend->Row(verticalAlignment=Alignment.CenterVertically){Text(friend.second.ifBlank{friend.first.take(8)},color=Color.White,modifier=Modifier.weight(1f));TextButton(enabled=!busy,onClick={scope.launch{busy=true;try{val r=supabaseCall("/rest/v1/story_close_friends?owner_id=eq.$myId&friend_id=eq.${friend.first}",accessToken,"DELETE");if(r.first in 200..299)closeFriends=closeFriends.filterNot{it.first==friend.first}else status="Gagal menghapus (${r.first})."}finally{busy=false}}}){Text("Hapus",color=Color(0xFFFF9A9A))}}}
        val others = stories.filter { it.userId != myId }.groupBy { it.userId }.entries.sortedWith(
            compareByDescending<Map.Entry<String, List<StoryItem>>> { e -> e.value.any { it.id !in seenIds } }
                .thenByDescending { e -> e.value.maxOf { it.createdAt } }
        )
        if (others.isNotEmpty()) {
            StatusSectionLabel("TERBARU")
        }
        others.forEach { (authorId, authorStories) ->
            val profile = storyProfiles[authorId]
            val unseen = authorStories.any { it.id !in seenIds }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                    val ordered = authorStories.sortedBy { it.createdAt }
                    viewerStart = ordered.indexOfFirst { it.id !in seenIds }.let { if (it < 0) 0 else it }
                    viewerAuthor = authorId
                }.padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarCircle(profile?.second.orEmpty(), profile?.first.orEmpty().ifBlank { "?" }, 56.dp,
                    modifier = Modifier.border(2.dp, if (unseen) Mint else Color(0xFF55565A), CircleShape).padding(3.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile?.first.orEmpty().ifBlank { "Pengguna" }, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                    Text(
                        (if (authorStories.size > 1) "${authorStories.size} cerita" else if (authorStories.first().type == "video") "Video" else if (authorStories.first().type == "live") "Foto Live" else if (authorStories.first().type == "image") "Foto" else "Teks") + " \u2022 " + storyAgo(authorStories.maxOf { it.createdAt }),
                        color = Color(0xFF8A94AD), fontSize = 14.sp
                    )
                }
            }
            Box(Modifier.fillMaxWidth().padding(start = 74.dp).height(0.5.dp).background(Ink.copy(alpha = 0.12f)))
        }
        if (others.isEmpty() && myStories.isEmpty()) {
            Text("Belum ada status dari orang lain.", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp))
        }
        Text(status, color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
        StatusSectionLabel("LIVE")
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel)
                .clickable { liveTitleOpen = true }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("LIVE", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(CV.danger).padding(horizontal = 9.dp, vertical = 4.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Mulai Live", color = CV.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("Hanya kontak yang kamu simpan yang bisa menonton.", color = Muted, fontSize = 12.sp)
            }
            Text("Mulai", color = Mint, fontWeight = FontWeight.SemiBold)
        }
        if (liveList.none { it.hostId != myId }) {
            Text("Belum ada kontak yang sedang live.", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
        }
        liveList.forEach { stream ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.copy(alpha = 0.06f))
                    .clickable { liveRoom = Triple(stream.id, stream.hostName, stream.hostId == myId) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LIVE", color = Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(CV.danger).padding(horizontal = 8.dp, vertical = 3.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (stream.hostId == myId) "Live kamu" else stream.hostName, color = CV.text, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (stream.title.isNotBlank()) Text(stream.title, color = Muted, fontSize = 13.sp, maxLines = 1)
                }
                Text(if (stream.hostId == myId) "Lanjut" else "Tonton", color = Mint, fontWeight = FontWeight.SemiBold)
            }
        }
        }
    }
}

@Composable
private fun StatusSectionLabel(text: String) {
    Text(text, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp))
}

@Composable
private fun StatusActionTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(76.dp).clip(RoundedCornerShape(18.dp))
            .background(if (active) Mint.copy(alpha = 0.22f) else Ink.copy(alpha = 0.08f))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

private data class CommunityItem(val id: String, val name: String, val description: String)
private data class CommunityChannelItem(val id: String, val name: String, val type: String)
private data class CommunityPostItem(val id: String, val content: String, val authorId: String, val createdAt: String)
private data class CommunityMemberItem(val userId: String, val displayName: String, val role: String)

@Composable
private fun CommunitiesScreen(accessToken: String) {
    var communities by remember { mutableStateOf(listOf<CommunityItem>()) }
    var joinedIds by remember { mutableStateOf(setOf<String>()) }
    var roles by remember { mutableStateOf(mapOf<String, String>()) }
    var channels by remember { mutableStateOf(listOf<CommunityChannelItem>()) }
    var posts by remember { mutableStateOf(listOf<CommunityPostItem>()) }
    var members by remember { mutableStateOf(listOf<CommunityMemberItem>()) }
    var selectedCommunity by remember { mutableStateOf<CommunityItem?>(null) }
    var selectedChannel by remember { mutableStateOf<CommunityChannelItem?>(null) }
    var myUserId by remember { mutableStateOf("") }
    var communityName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var communityDescription by remember { mutableStateOf("") }
    var channelName by remember { mutableStateOf("") }
    var channelType by remember { mutableStateOf("general") }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Memuat komunitas...") }
    var busy by remember { mutableStateOf(false) }
    var pendingOwnershipTransfer by remember { mutableStateOf<CommunityMemberItem?>(null) }
    var showDeleteCommunityConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun refreshCommunities() {
        try {
            val userResponse = supabaseCall("/auth/v1/user", accessToken)
            if (userResponse.first !in 200..299) {
                status = "Sesi perlu diperbarui."
                return
            }
            myUserId = JSONObject(userResponse.second).optString("id")
            val communityResponse = supabaseCall("/rest/v1/communities?select=id,name,description&order=created_at.desc", accessToken)
            if (communityResponse.first !in 200..299) {
                status = "Komunitas belum dapat dimuat (${communityResponse.first})."
                return
            }
            val rows = org.json.JSONArray(communityResponse.second)
            val loaded = mutableListOf<CommunityItem>()
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                loaded.add(CommunityItem(row.optString("id"), row.optString("name"), row.optString("description")))
            }
            communities = loaded
            val membershipResponse = supabaseCall("/rest/v1/community_members?user_id=eq.$myUserId&select=community_id,role", accessToken)
            if (membershipResponse.first in 200..299) {
                val memberships = org.json.JSONArray(membershipResponse.second)
                val ids = mutableSetOf<String>()
                val loadedRoles = mutableMapOf<String, String>()
                for (i in 0 until memberships.length()) {
                    val row = memberships.getJSONObject(i)
                    val id = row.optString("community_id")
                    ids.add(id)
                    loadedRoles[id] = row.optString("role", "member")
                }
                joinedIds = ids
                roles = loadedRoles
            }
            status = if (loaded.isEmpty()) "Belum ada komunitas publik. Buat komunitas pertama!" else "Temukan komunitas dan bergabung."
        } catch (_: Exception) {
            status = "Koneksi bermasalah. Coba muat ulang."
        }
    }

    suspend fun refreshChannels(communityId: String) {
        val response = supabaseCall("/rest/v1/community_channels?community_id=eq.$communityId&select=id,name,channel_type&order=created_at.asc", accessToken)
        if (response.first in 200..299) {
            val rows = org.json.JSONArray(response.second)
            val loaded = mutableListOf<CommunityChannelItem>()
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                loaded.add(CommunityChannelItem(row.optString("id"), row.optString("name"), row.optString("channel_type", "general")))
            }
            channels = loaded
            if (selectedChannel != null && loaded.none { it.id == selectedChannel?.id }) selectedChannel = null
        } else status = "Channel gagal dimuat (${response.first})."
    }

    suspend fun refreshMembers(communityId: String) {
        val response = supabaseCall("/rest/v1/community_members?community_id=eq.$communityId&select=user_id,role&order=joined_at.asc", accessToken)
        if (response.first !in 200..299) {
            status = "Daftar anggota gagal dimuat (${response.first})."
            return
        }
        val rows = org.json.JSONArray(response.second)
        val ids = (0 until rows.length()).map { rows.getJSONObject(it).optString("user_id") }.filter { it.isNotBlank() }
        val roleMap = (0 until rows.length()).associate {
            val row = rows.getJSONObject(it)
            row.optString("user_id") to row.optString("role", "member")
        }
        if (ids.isEmpty()) {
            members = emptyList()
            return
        }
        val labelMap = ContactApi.labels(accessToken, ids)
        val names = labelMap.mapValues { it.value.title }
        members = ids.map { id -> CommunityMemberItem(id, names[id].orEmpty().ifBlank { "Anggota " + id.take(8) }, roleMap[id] ?: "member") }
    }

    suspend fun refreshPosts(channelId: String) {
        val response = supabaseCall("/rest/v1/community_posts?channel_id=eq.$channelId&select=id,content,author_id,created_at&deleted_at=is.null&order=created_at.desc&limit=50", accessToken)
        if (response.first in 200..299) {
            val rows = org.json.JSONArray(response.second)
            val loaded = mutableListOf<CommunityPostItem>()
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                loaded.add(CommunityPostItem(row.optString("id"), row.optString("content"), row.optString("author_id"), row.optString("created_at")))
            }
            posts = loaded
            status = "Channel tersinkron"
        } else status = "Posting belum dapat dimuat (${response.first})."
    }

    LaunchedEffect(accessToken) { refreshCommunities() }
    LaunchedEffect(selectedCommunity?.id, joinedIds) {
        val current = selectedCommunity
        if (current != null && current.id in joinedIds) {
            selectedChannel = null
            refreshChannels(current.id)
            refreshMembers(current.id)
        } else members = emptyList()
    }
    LaunchedEffect(selectedChannel?.id) {
        val current = selectedChannel
        if (current != null) refreshPosts(current.id)
    }

    if (selectedCommunity != null) {
        val current = selectedCommunity!!
        if (pendingOwnershipTransfer != null) {
            val target = pendingOwnershipTransfer!!
            AlertDialog(
                onDismissRequest = { if (!busy) pendingOwnershipTransfer = null },
                title = { Text("Serahkan kepemilikan?") },
                text = { Text(target.displayName + " akan menjadi owner komunitas. Role kamu akan berubah menjadi admin.") },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val result = supabaseCall("/rest/v1/rpc/transfer_community_ownership", accessToken, "POST",
                                    JSONObject().put("p_community_id", current.id).put("p_new_owner_id", target.userId))
                                if (result.first in 200..299) {
                                    pendingOwnershipTransfer = null
                                    refreshCommunities()
                                    refreshMembers(current.id)
                                    status = "Kepemilikan komunitas berhasil diserahkan."
                                } else status = "Gagal menyerahkan kepemilikan (" + result.first + ")."
                            } finally { busy = false }
                        }
                    }) { Text(if (busy) "Memproses..." else "Serahkan") }
                },
                dismissButton = { TextButton(enabled = !busy, onClick = { pendingOwnershipTransfer = null }) { Text("Batal") } }
            )
        }
        if (showDeleteCommunityConfirm) {
            AlertDialog(
                onDismissRequest = { if (!busy) showDeleteCommunityConfirm = false },
                title = { Text("Hapus komunitas?") },
                text = { Text("Komunitas " + current.name + ", channel, dan keanggotaannya akan dihapus. Tindakan ini tidak dapat dibatalkan.") },
                confirmButton = {
                    TextButton(enabled = !busy, onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val result = supabaseCall("/rest/v1/rpc/delete_community", accessToken, "POST",
                                    JSONObject().put("p_community_id", current.id))
                                if (result.first in 200..299) {
                                    showDeleteCommunityConfirm = false
                                    selectedCommunity = null
                                    selectedChannel = null
                                    channels = emptyList()
                                    posts = emptyList()
                                    members = emptyList()
                                    refreshCommunities()
                                    status = "Komunitas berhasil dihapus."
                                } else status = "Gagal menghapus komunitas (" + result.first + ")."
                            } finally { busy = false }
                        }
                    }) { Text(if (busy) "Menghapus..." else "Hapus", color = Color(0xFFFF7777)) }
                },
                dismissButton = { TextButton(enabled = !busy, onClick = { showDeleteCommunityConfirm = false }) { Text("Batal") } }
            )
        }
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectedCommunity = null; selectedChannel = null; channels = emptyList(); posts = emptyList() }) {
                    Text("← Komunitas", color = Mint)
                }
                Text(current.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            }
            Text(current.description.ifBlank { "Komunitas ChatVerse" }, color = Muted, fontSize = 12.sp)
            Text(status, color = Mint, fontSize = 11.sp)
            if (selectedChannel == null && members.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Anggota • ${members.size}", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { scope.launch { refreshMembers(current.id) } }) { Text("Muat ulang", color = Cyan) }
                }
                members.take(8).forEach { member ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(member.displayName, color = Ink, fontSize = 12.sp)
                            Text(member.role, color = Muted, fontSize = 10.sp)
                        }
                        if (roles[current.id] == "owner" && member.userId != myUserId && member.role != "owner") {
                            TextButton(enabled = !busy, onClick = { pendingOwnershipTransfer = member }) {
                                Text("Jadikan owner", color = Color(0xFF8DF3F8), fontSize = 10.sp)
                            }
                            TextButton(enabled = !busy, onClick = {
                                scope.launch {
                                    busy = true
                                    try {
                                        val nextRole = if (member.role == "admin") "member" else "admin"
                                        val result = supabaseCall("/rest/v1/rpc/set_community_member_role", accessToken, "POST",
                                            JSONObject().put("p_community_id", current.id).put("p_member_id", member.userId).put("p_role", nextRole))
                                        if (result.first in 200..299) { refreshMembers(current.id); status = "Role anggota diperbarui." }
                                        else status = "Gagal mengubah role (${result.first})."
                                    } finally { busy = false }
                                }
                            }) { Text(if (member.role == "admin") "Jadikan anggota" else "Jadikan admin", color = Cyan, fontSize = 10.sp) }
                        }
                        if ((roles[current.id] == "owner" || (roles[current.id] == "admin" && member.role == "member")) &&
                            member.userId != myUserId && member.role != "owner") {
                            TextButton(enabled = !busy, onClick = {
                                scope.launch {
                                    busy = true
                                    try {
                                        val result = supabaseCall("/rest/v1/rpc/remove_community_member", accessToken, "POST",
                                            JSONObject().put("p_community_id", current.id).put("p_member_id", member.userId))
                                        if (result.first in 200..299) { refreshMembers(current.id); refreshCommunities(); status = "Anggota dikeluarkan." }
                                        else status = "Gagal mengeluarkan anggota (${result.first})."
                                    } finally { busy = false }
                                }
                            }) { Text("Keluarkan", color = Color(0xFFFF9A9A), fontSize = 10.sp) }
                        }
                    }
                }
                if (members.size > 8) Text("Menampilkan 8 dari ${members.size} anggota.", color = Muted, fontSize = 10.sp)
            }
            if (selectedChannel == null) {
                Text("Channels", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(channels, key = { it.id }) { channel ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectedChannel = channel }) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = Mint)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("# ${channel.name}", color = Ink, fontWeight = FontWeight.SemiBold)
                                    Text(if (channel.type == "announcement") "Pengumuman • admin only" else "Diskusi komunitas", color = Muted, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                if (roles[current.id] == "owner" || roles[current.id] == "admin") {
                    var showCommunityInvite by remember(current.id) { mutableStateOf(false) }
                    TextButton(onClick = { showCommunityInvite = true }) { Text("Link undangan komunitas", color = Cyan) }
                    if (showCommunityInvite) ShareInviteDialog(accessToken, "community", current.id, "Undang ke ${current.name}") { showCommunityInvite = false }
                    OutlinedTextField(value = channelName, onValueChange = { channelName = it.take(40) },
                        label = { Text("Nama channel baru") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { channelType = if (channelType == "general") "announcement" else "general" }) {
                            Text(if (channelType == "general") "Tipe: Diskusi" else "Tipe: Pengumuman", color = Cyan)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(enabled = channelName.trim().length >= 2 && !busy, onClick = {
                            scope.launch {
                                busy = true
                                try {
                                    val payload = JSONObject().put("p_community_id", current.id).put("p_name", channelName.trim())
                                        .put("p_description", "").put("p_type", channelType)
                                    val result = supabaseCall("/rest/v1/rpc/create_community_channel", accessToken, "POST", payload)
                                    if (result.first in 200..299) { channelName = ""; refreshChannels(current.id); status = "Channel dibuat." }
                                    else status = "Gagal membuat channel (${result.first})."
                                } finally { busy = false }
                            }
                        }) { Text("Tambah channel") }
                    }
                }
                if (roles[current.id] == "owner") {
                    Text("Owner tidak bisa keluar sebelum menyerahkan kepemilikan. Kamu juga bisa menghapus komunitas.", color = Muted, fontSize = 11.sp)
                    TextButton(enabled = !busy, onClick = { showDeleteCommunityConfirm = true }) {
                        Text("Hapus komunitas", color = Color(0xFFFF7777))
                    }
                } else TextButton(enabled = !busy, onClick = {
                    scope.launch {
                        busy = true
                        try {
                            val result = supabaseCall("/rest/v1/rpc/leave_community", accessToken, "POST", JSONObject().put("p_community_id", current.id))
                            if (result.first in 200..299) {
                                selectedCommunity = null
                                selectedChannel = null
                                refreshCommunities()
                                status = "Kamu sudah keluar dari komunitas."
                            } else status = "Tidak dapat keluar (${result.first})."
                        } finally { busy = false }
                    }
                }) { Text("Keluar komunitas", color = Color(0xFFFF9A9A)) }
            } else {
                val channel = selectedChannel!!
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selectedChannel = null; posts = emptyList() }) { Text("← Channels", color = Mint) }
                    Text("# ${channel.name}", color = Ink, fontWeight = FontWeight.SemiBold)
                }
                LazyColumn(Modifier.weight(1f), reverseLayout = true, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(posts, key = { it.id }) { post ->
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(if (post.authorId == myUserId) "Kamu" else "Anggota komunitas", color = Mint, fontSize = 10.sp)
                                Text(post.content, color = Ink, fontSize = 14.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(value = draft, onValueChange = { draft = it.take(4000) },
                    label = { Text("Tulis pesan komunitas") }, modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 4)
                Button(enabled = draft.trim().isNotEmpty() && !busy && (channel.type != "announcement" || roles[current.id] in listOf("owner","admin")),
                    modifier = Modifier.fillMaxWidth(), onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val payload = JSONObject().put("channel_id", channel.id).put("author_id", myUserId).put("content", draft.trim())
                                val result = supabaseCall("/rest/v1/community_posts", accessToken, "POST", payload)
                                if (result.first in 200..299) { ChatVerseAnalytics.capture("community_post_created"); draft = ""; refreshPosts(channel.id) }
                                else status = "Pesan tidak terkirim (${result.first})."
                            } finally { busy = false }
                        }
                    }) { Text(if (busy) "Mengirim..." else "Kirim") }
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = if (LiquidGlassState.enabled) 110.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(
            "Communities", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp)
        )
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { creating = !creating }
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)).background(Mint),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF021417), modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Komunitas baru", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("Kumpulkan anggota dalam satu ruang", color = Color(0xFF8A94AD), fontSize = 14.sp)
            }
        }
        if (creating) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(20.dp))
                    .background(Ink.copy(alpha = 0.07f)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = communityName, onValueChange = { communityName = it.take(60) }, label = { Text("Nama komunitas (3–60)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = communityDescription, onValueChange = { communityDescription = it.take(500) }, label = { Text("Deskripsi (opsional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { creating = false }, modifier = Modifier.weight(1f)) { Text("Batal", color = Color(0xFF8A94AD)) }
                    Button(enabled = communityName.trim().length in 3..60 && !busy, modifier = Modifier.weight(2f), shape = RoundedCornerShape(50), onClick = {
                        scope.launch {
                            busy = true
                            try {
                                val result = supabaseCall("/rest/v1/rpc/create_community", accessToken, "POST",
                                    JSONObject().put("p_name", communityName.trim()).put("p_description", communityDescription.trim()))
                                if (result.first in 200..299) {
                                    communityName = ""
                                    communityDescription = ""
                                    creating = false
                                    refreshCommunities()
                                    status = "Komunitas berhasil dibuat."
                                } else status = "Gagal membuat komunitas (${result.first})."
                            } finally { busy = false }
                        }
                    }) { Text(if (busy) "Memproses..." else "Buat komunitas") }
                }
            }
        }
        if (communities.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color(0xFF8A94AD), modifier = Modifier.size(44.dp))
                Text("Belum ada komunitas", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Ketuk Komunitas baru di atas untuk membuat ruang pertama.", color = Color(0xFF8A94AD), fontSize = 14.sp)
            }
        }
        communities.forEach { community ->
            val joined = community.id in joinedIds
            Row(
                Modifier.fillMaxWidth()
                    .clickable(enabled = joined) { selectedCommunity = community }
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(15.dp))
                        .background(CV.surfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(community.name.firstOrNull()?.uppercase() ?: "?", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(community.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                    Text(
                        community.description.ifBlank { "Komunitas ChatVerse" },
                        color = Color(0xFF8A94AD), fontSize = 14.sp, maxLines = 2
                    )
                }
                if (joined) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Buka", tint = Color(0xFF8A94AD),
                        modifier = Modifier.size(22.dp).graphicsLayer(rotationZ = 180f))
                } else {
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Mint.copy(alpha = 0.22f))
                            .clickable(enabled = !busy) {
                                scope.launch {
                                    busy = true
                                    try {
                                        val result = supabaseCall("/rest/v1/rpc/join_community", accessToken, "POST", JSONObject().put("p_community_id", community.id))
                                        if (result.first in 200..299) { refreshCommunities(); status = "Berhasil bergabung." }
                                        else status = "Tidak dapat bergabung (${result.first})."
                                    } finally { busy = false }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) { Text("Gabung", color = Mint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
            Box(Modifier.fillMaxWidth().padding(start = 68.dp).height(0.5.dp).background(Ink.copy(alpha = 0.12f)))
        }
        if (status.isNotBlank() && communities.isNotEmpty() && !status.startsWith("Temukan")) {
            Text(status, color = Color(0xFF8A94AD), fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 8.dp))
        }
    }
}

private data class CallHistoryItem(
    val id: String,
    val type: String,
    val status: String,
    val callerId: String,
    val calleeId: String,
    val createdAt: String,
    val conversationId: String = ""
)

@Composable
private fun CallsScreen(accessToken: String) {
    var calls by remember { mutableStateOf(emptyList<CallHistoryItem>()) }
    var myUserId by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }
    var names by remember { mutableStateOf(emptyMap<String, String>()) }
    var callAvatars by remember { mutableStateOf(emptyMap<String, String>()) }
    val callScope = rememberCoroutineScope()

    LaunchedEffect(calls, myUserId) {
        val ids = calls.map { if (it.callerId == myUserId) it.calleeId else it.callerId }
            .distinct().filter { it.isNotBlank() && it !in names }
        if (ids.isNotEmpty()) {
            val loaded = mutableMapOf<String, String>()
            ids.forEach { id -> loaded[id] = CallApi.displayName(accessToken, id) }
            names = names + loaded
            callAvatars = callAvatars + loadAvatarUrls(accessToken, ids)
        }
    }

    LaunchedEffect(accessToken) {
        loading = true
        try {
            val user = supabaseCall("/auth/v1/user", accessToken)
            if (user.first in 200..299) {
                myUserId = JSONObject(user.second).optString("id")
                val result = supabaseCall(
                    "/rest/v1/call_sessions?select=id,call_type,status,caller_id,callee_id,created_at,conversation_id&or=(caller_id.eq.${myUserId},callee_id.eq.${myUserId})&order=created_at.desc&limit=40",
                    accessToken
                )
                if (result.first in 200..299) {
                    val rows = org.json.JSONArray(result.second)
                    calls = (0 until rows.length()).map { index ->
                        val row = rows.getJSONObject(index)
                        CallHistoryItem(row.optString("id"), row.optString("call_type"),
                            row.optString("status"), row.optString("caller_id"),
                            row.optString("callee_id"), row.optString("created_at"),
                            row.optString("conversation_id"))
                    }
                    status = ""
                } else status = "Riwayat panggilan belum dapat dimuat (${result.first})."
            } else status = "Sesi perlu diperbarui."
        } catch (_: Exception) {
            status = "Koneksi bermasalah. Coba muat ulang."
        } finally { loading = false }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = if (LiquidGlassState.enabled) 110.dp else 16.dp)) {
        Text(
            "Panggilan", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 10.dp)
        )
        when {
            loading -> Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = Mint, strokeWidth = 2.dp)
            }
            calls.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 36.dp), contentAlignment = Alignment.Center) {
                Text("Belum ada panggilan. Mulai dari ikon telepon di dalam chat.", color = Color(0xFF8A94AD), fontSize = 14.sp)
            }
            else -> calls.forEach { call ->
                val outgoing = call.callerId == myUserId
                val peerId = if (outgoing) call.calleeId else call.callerId
                val name = names[peerId].orEmpty().ifBlank { "Pengguna" }
                val missed = !outgoing && (call.status == "missed" || call.status == "rejected")
                val video = call.type == "video"
                Row(
                    Modifier.fillMaxWidth()
                        .clickable(enabled = call.conversationId.isNotBlank()) {
                            callScope.launch {
                                CallLauncher.start(accessToken, call.conversationId, name, video)?.let { status = it }
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarCircle(callAvatars[peerId].orEmpty(), name, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = if (missed) Color(0xFFFF5470) else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (video) Icons.Rounded.Videocam else Icons.Rounded.Call, null, tint = Color(0xFF8A94AD), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (outgoing) "Keluar" else if (missed) "Tidak terjawab" else "Masuk",
                                color = Color(0xFF8A94AD), fontSize = 14.sp
                            )
                        }
                    }
                    Text(formatChatTime(call.createdAt), color = Color(0xFF8A94AD), fontSize = 13.sp)
                    Spacer(Modifier.width(12.dp))
                    Icon(if (video) Icons.Rounded.Videocam else Icons.Rounded.Call, contentDescription = "Telepon kembali", tint = Mint, modifier = Modifier.size(22.dp))
                }
                Box(Modifier.fillMaxWidth().padding(start = 64.dp).height(0.5.dp).background(Ink.copy(alpha = 0.12f)))
            }
        }
        if (status.isNotBlank()) Text(status, color = Color(0xFFFFB4A9), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ProfileScreen(
    accessToken: String,
    onLogout: () -> Unit,
    onDeveloperContactClick: () -> Unit = {}
) {
    var userId by remember { mutableStateOf("") }
    var myNumber by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Memuat profil...") }
    var saving by remember { mutableStateOf(false) }
    var avatarUrl by remember { mutableStateOf("") }
    var uploadingAvatar by remember { mutableStateOf(false) }
    var openSection by remember { mutableStateOf("") }
    var showEmailLink by remember { mutableStateOf(false) }
    var showChatThemes by remember { mutableStateOf(false) }
    val profileContext = androidx.compose.ui.platform.LocalContext.current
    val profileScope = rememberCoroutineScope()
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && userId.isNotBlank() && !uploadingAvatar) {
            uploadingAvatar = true
            status = "Mengunggah foto profil..."
            profileScope.launch {
                val url = uploadAvatar(profileContext, accessToken, userId, uri)
                if (url != null) {
                    avatarUrl = url
                    status = "Foto profil diperbarui."
                } else {
                    status = "Foto profil gagal diunggah. Pakai JPG, PNG, atau WEBP."
                }
                uploadingAvatar = false
            }
        }
    }

    LaunchedEffect(accessToken) {
        try {
            val userResult = supabaseCall("/auth/v1/user", accessToken)
            if (userResult.first !in 200..299) {
                status = "Sesi tidak valid. Silakan keluar lalu masuk kembali."
            } else {
                val id = JSONObject(userResult.second).optString("id")
                userId = id
                val profileResult = supabaseCall("/rest/v1/profiles?id=eq.$id&select=id,username,display_name,bio,avatar_url,user_number", accessToken)
                if (profileResult.first in 200..299) {
                    val rows = org.json.JSONArray(profileResult.second)
                    if (rows.length() > 0) {
                        val row = rows.getJSONObject(0)
                        username = row.optString("username")
                        myNumber = row.optLong("user_number")
                        displayName = row.optString("display_name")
                        bio = row.optString("bio")
                        avatarUrl = row.optString("avatar_url").let { if (it == "null") "" else it }
                        status = "Profil tersinkron"
                    } else status = "Profil belum tersedia."
                } else status = "Gagal memuat profil (${profileResult.first})."
            }
        } catch (_: Exception) {
            status = "Tidak dapat terhubung. Periksa internet."
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = if (LiquidGlassState.enabled) 110.dp else 16.dp)) {
    Text(
        "Pengaturan", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp)
    )
    androidx.compose.foundation.text.BasicTextField(
        value = SettingsSearch.query,
        onValueChange = { SettingsSearch.query = it.take(40) },
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 16.sp),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(Mint),
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(24.dp))
            .background(CV.surfaceHigh).border(1.dp, CV.border, RoundedCornerShape(24.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (SettingsSearch.query.isEmpty()) Text("Cari pengaturan", color = Muted, fontSize = 16.sp)
                inner()
            }
        }
    )
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.copy(alpha = 0.07f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box {
            AvatarCircle(
                avatarUrl, displayName.ifBlank { username }, 68.dp,
                modifier = Modifier.clickable(enabled = userId.isNotBlank() && !uploadingAvatar) { avatarPicker.launch("image/*") }
            )
            Box(
                Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape).background(Mint)
                    .clickable(enabled = userId.isNotBlank() && !uploadingAvatar) { avatarPicker.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (uploadingAvatar) {
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF021417))
                } else {
                    Icon(Icons.Rounded.Edit, contentDescription = "Ganti foto profil", tint = Color(0xFF021417), modifier = Modifier.size(14.dp))
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(displayName.ifBlank { username.ifBlank { "Profil" } }, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (myNumber > 0) Text("ID kamu: $myNumber", color = Mint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Bagikan nomor ID ini ke temanmu, bukan nomor HP.", color = Color(0xFF8A94AD), fontSize = 12.sp)
            if (bio.isNotBlank()) Text(bio, color = Color(0xFF8A94AD), fontSize = 13.sp, maxLines = 2)
        }
    }
    if (!status.startsWith("Profil tersinkron")) {
        Text(status, color = Mint, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp))
    }
    SettingsHeading("AKUN")
    SettingsRow(Icons.Rounded.Edit, Color(0xFF0E7C8A), "Edit profil", "Nama, username, dan bio") {
        openSection = if (openSection == "profile") "" else "profile"
    }
    if (openSection == "profile") {
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
    OutlinedTextField(value = username, onValueChange = { value -> username = AuthValidation.normalizeUsername(value) }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
    OutlinedTextField(value = bio, onValueChange = { bio = it.take(160) }, label = { Text("Bio (maks. 160 karakter)") }, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), minLines = 2)
    Button(onClick = {
            if (!username.trim().matches(Regex("[A-Za-z0-9_.]{3,30}"))) status = "Username harus 3–30 karakter: huruf, angka, titik, atau garis bawah."
            else saving = true
        }, enabled = !saving && userId.isNotBlank(), modifier = Modifier.fillMaxWidth().height(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = AccentThemeState.onAccent)) {
        if (saving) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(17.dp),
                color = AccentThemeState.onAccent,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(9.dp))
        }
        Text(if (saving) "Menyimpan..." else "Simpan profil", fontWeight = FontWeight.SemiBold)
    }
    }
    LaunchedEffect(saving) {
        if (saving && userId.isNotBlank()) {
            try {
                val body = JSONObject().put("display_name", displayName.trim()).put("username", username.trim().lowercase()).put("bio", bio.trim())
                val result = supabaseCall("/rest/v1/profiles?id=eq.$userId", accessToken, "PATCH", body)
                status = if (result.first in 200..299) "Profil berhasil disimpan." else "Gagal menyimpan (${result.first}). Username mungkin sudah dipakai."
            } catch (_: Exception) {
                status = "Gagal menyimpan. Periksa koneksi."
            }
            saving = false
        }
    }
    SettingsHeading("TEMAN DAN PESAN")
    var showMyInvite by remember { mutableStateOf(false) }
    SettingsRow(Icons.Rounded.Share, Color(0xFF3B82F6), "Undang teman", "Link dan kode QR milikmu, atau pindai kode teman", pos = RowPos.Top) {
        showMyInvite = true
    }
    if (showMyInvite) ShareInviteDialog(accessToken, "friend", null, "Undang teman") { showMyInvite = false }
    var showStarred by remember { mutableStateOf(false) }
    SettingsRow(Icons.Rounded.Star, Color(0xFFE0A100), "Pesan berbintang", if (StarStore.items.isEmpty()) "Belum ada" else "${StarStore.items.size} pesan", pos = RowPos.Bottom) {
        showStarred = true
    }
    if (showStarred) StarredDialog { showStarred = false }

    SettingsHeading("NOTIFIKASI DAN NADA")
    var toneKind by remember { mutableStateOf<ToneKind?>(null) }
    var toneTick by remember { mutableStateOf(0) }
    SettingsRow(Icons.Rounded.Notifications, Color(0xFFE5484D), "Notifikasi", "Pesan dan panggilan masuk", pos = RowPos.Top) {
        val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, profileContext.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { profileContext.startActivity(intent) }
    }
    SettingsRow(Icons.Rounded.Call, Color(0xFF30A46C), ToneKind.CALL.title, "Sekarang: " + Tones.label(profileContext, ToneKind.CALL) + if (toneTick < 0) "" else "", pos = RowPos.Middle) {
        toneKind = ToneKind.CALL
    }
    SettingsRow(Icons.Rounded.MusicNote, Color(0xFFE0A100), ToneKind.MESSAGE.title, "Sekarang: " + Tones.label(profileContext, ToneKind.MESSAGE) + if (toneTick < 0) "" else "", pos = RowPos.Bottom) {
        toneKind = ToneKind.MESSAGE
    }
    toneKind?.let { kind -> TonePickerDialog(kind) { toneKind = null; toneTick++ } }

    SettingsHeading("KEAMANAN")
    SettingsRow(Icons.Rounded.Lock, Color(0xFF0E7C8A), "Tautkan email", "Pulihkan akun lewat email", pos = RowPos.Top) {
        showEmailLink = true
    }
    if (showEmailLink) EmailLinkDialog(accessToken) { showEmailLink = false }
    var showDevices by remember { mutableStateOf(false) }
    SettingsRow(Icons.Rounded.Devices, Color(0xFF0E7C8A), "Perangkat terdaftar", "Lihat dan cabut perangkat yang bisa masuk", pos = if (AppLock.supported(profileContext)) RowPos.Middle else RowPos.Bottom) {
        showDevices = true
    }
    if (showDevices) DevicesDialog(accessToken) { showDevices = false }
    if (AppLock.supported(profileContext)) {
        SettingsRow(
            Icons.Rounded.Fingerprint, Color(0xFF5B6EE1), "Kunci aplikasi",
            if (AppLock.enabled) "Aktif · minta sidik jari atau PIN saat dibuka" else "Minta sidik jari atau PIN HP saat membuka",
            pos = RowPos.Bottom
        ) {
            AppLock.authenticate(profileContext, if (AppLock.enabled) "Matikan kunci aplikasi" else "Aktifkan kunci aplikasi") {
                AppLock.setEnabled(profileContext, !AppLock.enabled)
            }
        }
    }

    SettingsHeading("TAMPILAN")
    SettingsRow(Icons.Rounded.Palette, Color(0xFFB01E6B), "Tema chat", ChatThemes.current.name + " · warna dan wallpaper", pos = RowPos.Top) {
        showChatThemes = true
    }
    if (showChatThemes) ChatThemeDialog { showChatThemes = false }
    var showTextSize by remember { mutableStateOf(false) }
    SettingsRow(Icons.Rounded.TextFields, Color(0xFF5B6EE1), "Ukuran teks", "${(A11yState.textScale * 100).toInt()}% · lebih besar atau lebih kecil", pos = RowPos.Middle) {
        showTextSize = true
    }
    if (showTextSize) TextSizeDialog { showTextSize = false }
    SettingsRow(Icons.Rounded.AutoAwesome, Color(0xFF8A3FFC), "Mode tampilan", if (LiquidGlassState.enabled) "Liquid Glass" else "Standar", pos = RowPos.Bottom) {
        openSection = if (openSection == "mode") "" else "mode"
    }
    if (openSection == "mode") { Spacer(Modifier.height(8.dp)); AppearanceModeSection() }

    SettingsHeading("DATA DAN PENYIMPANAN")
    var showStorage by remember { mutableStateOf(false) }
    SettingsRow(Icons.Rounded.Storage, Color(0xFF3B82F6), "Penyimpanan", "Lihat dan bersihkan file sementara", pos = RowPos.Top) {
        showStorage = true
    }
    if (showStorage) StorageDialog { showStorage = false }
    SettingsRow(Icons.Rounded.DataSaverOn, Color(0xFF30A46C), "Mode hemat data", if (DataSaver.on) "Aktif · foto dimuat saat diketuk" else "Mati · foto dimuat otomatis", pos = RowPos.Middle) {
        DataSaver.set(profileContext, !DataSaver.on)
    }
    var autoUpdateOn by remember { mutableStateOf(AutoUpdate.enabled(profileContext)) }
    SettingsRow(Icons.Rounded.Download, Color(0xFF0E7C8A), "Pembaruan kecil otomatis", if (autoUpdateOn) "Aktif: dipasang sendiri lewat Wi-Fi" else "Mati: kamu yang memasang", pos = RowPos.Bottom) {
        autoUpdateOn = !autoUpdateOn
        AutoUpdate.setEnabled(profileContext, autoUpdateOn)
    }

    val isAppAdmin = rememberIsAppAdmin(accessToken)
    if (isAppAdmin) {
        var showAdminPanel by remember { mutableStateOf(false) }
        SettingsHeading("ADMIN")
        SettingsRow(Icons.Rounded.AdminPanelSettings, Color(0xFF8A3FFC), "Panel admin", "Tambah dan cabut admin", pos = RowPos.Only) {
            showAdminPanel = true
        }
        if (showAdminPanel) AdminPanelDialog(accessToken, userId) { showAdminPanel = false }
    }
    SettingsHeading("BANTUAN")
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onDeveloperContactClick)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(CV.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text("Z", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("ZakssX", color = Ink, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Official ChatVerse Developer", color = Muted, fontSize = 11.sp)
                    Box(
                        Modifier.size(15.dp).clip(CircleShape).background(Color(0xFF25D366)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = Color(0xFF0A0C12), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("@ZakssX", color = Muted, fontSize = 10.sp)
                Text("Ketuk untuk mencari dan membuka chat", color = Mint, fontSize = 10.sp)
            }
            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Buka chat developer", tint = Mint)
        }
    }
    Spacer(Modifier.height(12.dp))
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFB01E6B).copy(alpha = 0.14f))
            .clickable { onLogout() }.padding(vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) { Text("Keluar", color = Color(0xFFFF5470), fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
    Text(
        "ChatVerse ${BuildConfig.VERSION_NAME}", color = Color(0xFF8A94AD), fontSize = 12.sp,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp), textAlign = TextAlign.Center
    )
    }
}

internal enum class RowPos { Only, Top, Middle, Bottom }

/** Baris pengaturan bergaya iOS: baris yang berurutan menyatu jadi satu kelompok bersudut bulat dengan garis tipis di antaranya. */
@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    pos: RowPos = RowPos.Only,
    onClick: () -> Unit
) {
    val q = SettingsSearch.query.trim()
    if (q.isNotBlank() && !title.contains(q, ignoreCase = true) && !subtitle.contains(q, ignoreCase = true)) return
    val r = 14.dp
    val shape = when (pos) {
        RowPos.Only -> RoundedCornerShape(r)
        RowPos.Top -> RoundedCornerShape(topStart = r, topEnd = r)
        RowPos.Middle -> RoundedCornerShape(0.dp)
        RowPos.Bottom -> RoundedCornerShape(bottomStart = r, bottomEnd = r)
    }
    val line = Ink.copy(alpha = 0.10f)
    val divide = pos == RowPos.Top || pos == RowPos.Middle
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Ink.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .drawBehind {
                if (divide) {
                    val inset = 58.dp.toPx()
                    drawLine(line, androidx.compose.ui.geometry.Offset(inset, size.height - 0.5f), androidx.compose.ui.geometry.Offset(size.width, size.height - 0.5f), strokeWidth = 1f)
                }
            }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(tint), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 16.sp)
            Text(subtitle, color = Color(0xFF8A94AD), fontSize = 12.5.sp, maxLines = 2)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color(0xFF5E6880),
            modifier = Modifier.size(20.dp).graphicsLayer(rotationZ = 180f))
    }
}
@Composable
private fun AppearanceModeSection() {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Panel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ChatVerse Mode", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text("Ubah tampilan kapan saja. Pilihan tersimpan di perangkat ini.", color = Muted, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { applyLiquidGlassPalette(context, false) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!LiquidGlassState.enabled) Mint else CV.surfaceHigh,
                    contentColor = if (!LiquidGlassState.enabled) AccentThemeState.onAccent else Color.White
                )
            ) { Text(if (!LiquidGlassState.enabled) "✓ Standar" else "Mode Standar") }
            Button(
                onClick = { applyLiquidGlassPalette(context, true) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (LiquidGlassState.enabled) Mint else CV.surfaceHigh,
                    contentColor = if (LiquidGlassState.enabled) AccentThemeState.onAccent else Color.White
                )
            ) { Text(if (LiquidGlassState.enabled) "✓ Liquid Glass" else "Liquid Glass") }
        }
        Text("Aktif: " + if (LiquidGlassState.enabled) "Liquid Glass Mode" else "Mode Standar", color = Mint, fontSize = 11.sp)
        if (LiquidGlassState.enabled) {
            // Pratinjau: kaca di atas latar berwarna dengan tulisan tajam, supaya blur dan pembiasan kelihatan langsung.
            val previewBackdrop = com.chatverse.app.ui.nav.rememberGlassBackdrop()
            Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp))) {
                Column(
                    Modifier.matchParentSize()
                        .glassSource(previewBackdrop)
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFF6B6B), Color(0xFFFFD93D), Color(0xFF22E5F0), Color(0xFF7C5CFF))))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(4) { i ->
                        Text("ChatVerse  62001  Liquid Glass  ${i + 1}", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    Modifier.align(Alignment.Center).size(width = 230.dp, height = 64.dp)
                        .glassSurface(
                            shape = RoundedCornerShape(32.dp), backdrop = previewBackdrop, blurRadius = 16.dp,
                            tint = Color(0xFF1C1C1E).copy(alpha = 0.35f), saturation = 1.4f, lens = 0.45f
                        ),
                    contentAlignment = Alignment.Center
                ) { Text("Pratinjau kaca", color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
            val sliderColors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Mint, activeTrackColor = Mint)
            Text("Keburaman: ${(LiquidGlassState.blurScale * 100).roundToInt()}%", color = Ink, fontSize = 14.sp)
            androidx.compose.material3.Slider(
                value = LiquidGlassState.blurScale,
                onValueChange = { LiquidGlassState.blurScale = it },
                onValueChangeFinished = { LiquidGlassState.save(context) },
                valueRange = 0f..2f,
                colors = sliderColors
            )
            Text("Kerealistisan: ${(LiquidGlassState.realism * 100).roundToInt()}%", color = Ink, fontSize = 14.sp)
            androidx.compose.material3.Slider(
                value = LiquidGlassState.realism,
                onValueChange = { LiquidGlassState.realism = it },
                onValueChangeFinished = { LiquidGlassState.save(context) },
                valueRange = 0f..1f,
                colors = sliderColors
            )
            Text("Kerealistisan menambah pembiasan di tepi kaca, membuat kaca lebih bening, dan menajamkan kilau.", color = Muted, fontSize = 11.sp)
            TextButton(onClick = { LiquidGlassState.blurScale = 1f; LiquidGlassState.realism = 0f; LiquidGlassState.save(context) }) {
                Text("Kembalikan ke bawaan", color = Mint)
            }
        }
    }
}


@Composable
private fun FeatureCard(title: String, subtitle: String) {
    Box(Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(22.dp)).padding(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun GlassPanelSurface(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(22.dp)).padding(16.dp)
    ) { content() }
}

private fun Modifier.glassPanel(shape: RoundedCornerShape): Modifier = this
    .clip(shape)
    .background(
        if (LiquidGlassState.enabled) Color(0xF02A2A2C) else CV.surfaceHigh
    )
    .border(
        width = 1.dp,
        color = if (LiquidGlassState.enabled) Ink.copy(alpha = 0.10f) else Color(0xFF293943),
        shape = shape
    )

private fun Modifier.androidxShadow(shape: androidx.compose.ui.graphics.Shape): Modifier =
    this.shadow(
        elevation = 14.dp,
        shape = shape,
        ambientColor = Color.Black.copy(alpha = 0.24f),
        spotColor = Color.Black.copy(alpha = 0.34f)
    )

/** "14.05" for today, "Kemarin", weekday within a week, otherwise dd/MM/yy. Empty if unparseable. */
private fun formatChatTime(iso: String): String {
    if (iso.isBlank() || iso == "null") return ""
    return try {
        val zone = java.time.ZoneId.systemDefault()
        val moment = java.time.OffsetDateTime.parse(iso).atZoneSameInstant(zone)
        val today = java.time.LocalDate.now(zone)
        val days = java.time.temporal.ChronoUnit.DAYS.between(moment.toLocalDate(), today)
        when {
            days <= 0L -> String.format(java.util.Locale.US, "%02d.%02d", moment.hour, moment.minute)
            days == 1L -> "Kemarin"
            days < 7L -> moment.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("id", "ID"))
            else -> String.format(java.util.Locale.US, "%02d/%02d/%02d", moment.dayOfMonth, moment.monthValue, moment.year % 100)
        }
    } catch (_: Exception) {
        ""
    }
}

@Composable
private fun BackBar(label: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onBack).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Kembali", tint = Mint, modifier = Modifier.size(30.dp))
        Text(label, color = Mint, fontSize = 17.sp)
    }
}

internal object SettingsSearch {
    var query by mutableStateOf("")
}

@Composable
private fun SettingsHeading(text: String) {
    if (SettingsSearch.query.isNotBlank()) return
    Text(
        text, color = Color(0xFF8A94AD), fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 8.dp)
    )
}

private val avatarCache = java.util.concurrent.ConcurrentHashMap<String, android.graphics.Bitmap>()

/** Round avatar: the profile photo when there is one, otherwise a gray gradient with the initial. */
@Composable
internal fun AvatarCircle(url: String, label: String, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    var bitmap by remember(url) { mutableStateOf(avatarCache[url]) }
    LaunchedEffect(url) {
        if (url.isNotBlank() && bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    httpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                        if (!response.isSuccessful) null
                        else response.body?.byteStream()?.use { android.graphics.BitmapFactory.decodeStream(it) }
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                avatarCache[url] = loaded
                bitmap = loaded
            }
        }
    }
    Box(
        modifier.size(size).clip(CircleShape)
            .background(Color(0xFF5E5852)),
        contentAlignment = Alignment.Center
    ) {
        val photo = bitmap
        if (photo != null) {
            androidx.compose.foundation.Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        } else {
            Text(
                label.removePrefix("@").firstOrNull()?.uppercase() ?: "?",
                color = Ink, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.4f).sp
            )
        }
    }
}

/** Loads (and caches) an avatar bitmap, for backdrops that need the picture itself. */
internal suspend fun loadAvatarBitmap(url: String): android.graphics.Bitmap? {
    if (url.isBlank()) return null
    avatarCache[url]?.let { return it }
    val loaded = withContext(Dispatchers.IO) {
        runCatching {
            httpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) null
                else response.body?.byteStream()?.use { android.graphics.BitmapFactory.decodeStream(it) }
            }
        }.getOrNull()
    }
    if (loaded != null) avatarCache[url] = loaded
    return loaded
}

/** id -> avatar URL for the profiles that have one. Failures just return an empty map. */
private suspend fun loadAvatarUrls(accessToken: String, ids: List<String>): Map<String, String> {
    val clean = ids.filter { it.isNotBlank() }.distinct()
    if (clean.isEmpty()) return emptyMap()
    return runCatching {
        val r = supabaseCall("/rest/v1/profiles?id=in.(${clean.joinToString(",")})&select=id,avatar_url", accessToken)
        if (r.first !in 200..299) return@runCatching emptyMap<String, String>()
        val rows = org.json.JSONArray(r.second)
        val result = mutableMapOf<String, String>()
        for (i in 0 until rows.length()) {
            val row = rows.getJSONObject(i)
            val url = row.optString("avatar_url")
            if (url.isNotBlank() && url != "null") result[row.optString("id")] = url
        }
        result
    }.getOrDefault(emptyMap())
}

/** Center-crops to a square, scales to 512 px and re-encodes as JPEG so uploads stay small. */
private suspend fun prepareAvatarJpeg(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
        val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val source = context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, options)
        } ?: return@runCatching null
        val side = minOf(source.width, source.height)
        val square = android.graphics.Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        val scaled = android.graphics.Bitmap.createScaledBitmap(square, 512, 512, true)
        val output = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, output)
        output.toByteArray()
    }.getOrNull()
}

/** Uploads a new profile photo and stores its public URL on the profile. Returns the URL, or null on failure. */
private suspend fun uploadAvatar(context: Context, accessToken: String, userId: String, uri: Uri): String? {
    val bytes = prepareAvatarJpeg(context, uri) ?: return null
    val path = "$userId/avatar_${System.currentTimeMillis()}.jpg"
    val uploaded = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url(BuildConfig.SUPABASE_URL + "/storage/v1/object/avatars/" + path)
                .addHeader("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer " + (SessionRefresh.accessToken.ifBlank { accessToken }))
                .addHeader("Content-Type", "image/jpeg")
                .post(bytes.toRequestBody("image/jpeg".toMediaType()))
                .build()
            httpClient.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }
    if (!uploaded) return null
    val publicUrl = BuildConfig.SUPABASE_URL + "/storage/v1/object/public/avatars/" + path
    val patch = supabaseCall("/rest/v1/profiles?id=eq.$userId", accessToken, "PATCH", JSONObject().put("avatar_url", publicUrl))
    return if (patch.first in 200..299) publicUrl else null
}

private fun parseMoment(iso: String): java.time.ZonedDateTime? {
    if (iso.isBlank() || iso == "null") return null
    return try {
        java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault())
    } catch (_: Exception) {
        null
    }
}

/** "14.05" in the device time zone, or empty when there is no timestamp. */
internal fun formatClock(iso: String): String {
    val moment = parseMoment(iso) ?: return ""
    return String.format(java.util.Locale.US, "%02d.%02d", moment.hour, moment.minute)
}

private fun chatDayKey(iso: String): String = parseMoment(iso)?.toLocalDate()?.toString().orEmpty()

private fun formatDayLabel(iso: String): String {
    val moment = parseMoment(iso) ?: return ""
    val days = java.time.temporal.ChronoUnit.DAYS.between(moment.toLocalDate(), java.time.LocalDate.now(moment.zone))
    return when {
        days <= 0L -> "Hari ini"
        days == 1L -> "Kemarin"
        else -> moment.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale("id", "ID")))
    }
}

@Composable
private fun DaySeparator(label: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            label, color = Color(0xFFD1D1D6), fontSize = 12.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(Ink.copy(alpha = 0.10f))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

private fun storyAgo(iso: String): String {
    val moment = parseMoment(iso) ?: return ""
    val minutes = java.time.Duration.between(moment.toInstant(), java.time.Instant.now()).toMinutes()
    return when {
        minutes < 1 -> "Baru saja"
        minutes < 60 -> "$minutes mnt lalu"
        minutes < 24 * 60 -> "${minutes / 60} jam lalu"
        else -> "Kemarin"
    }
}

private val storyGradients = listOf(
    listOf(Color(0xFF0E7C8A)),
    listOf(CV.surfaceHigh),
    listOf(Color(0xFF8A6A2F)),
    listOf(Color(0xFF262D40)),
    listOf(Color(0xFF6E3F4A))
)

/** Full-screen story player: progress bars, tap to skip, hold to pause, reactions, replies and viewers. */
@Composable
private fun StoryViewer(
    accessToken: String,
    myId: String,
    stories: List<StoryItem>,
    startIndex: Int,
    profile: Pair<String, String>?,
    onClose: () -> Unit,
    onSeen: (String) -> Unit,
    onDeleted: (String) -> Unit
) {
    var index by remember { mutableStateOf(startIndex) }
    var paused by remember { mutableStateOf(false) }
    var inputFocused by remember { mutableStateOf(false) }
    var mediaBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var mediaUrl by remember { mutableStateOf<String?>(null) }
    var mediaState by remember { mutableStateOf("loading") }
    var reply by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var viewers by remember { mutableStateOf(listOf<String>()) }
    var viewersOpen by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var reactedWith by remember { mutableStateOf(mapOf<String, String>()) }
    var videoView by remember { mutableStateOf<android.widget.VideoView?>(null) }
    var busy by remember { mutableStateOf(false) }
    val story = stories.getOrNull(index)
    val scope = rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val progress = remember(index) { androidx.compose.animation.core.Animatable(0f) }
    val mine = story?.userId == myId
    val isPaused = paused || inputFocused || viewersOpen || deleteConfirm || menuOpen

    fun next() {
        if (index < stories.lastIndex) index++ else onClose()
    }
    fun prev() {
        if (index > 0) index--
    }

    LaunchedEffect(story == null) { if (story == null) onClose() }
    LaunchedEffect(notice) {
        if (notice.isNotBlank()) {
            delay(2200)
            notice = ""
        }
    }
    LaunchedEffect(story?.id) {
        val current = story ?: return@LaunchedEffect
        mediaBitmap = null
        mediaUrl = null
        viewers = emptyList()
        videoView = null
        mediaState = if (current.mediaPath.isBlank()) "ready" else "loading"
        if (current.mediaPath.isNotBlank()) {
            val url = signMediaUrl(accessToken, "story-media", current.mediaPath)
            if (url == null) {
                mediaState = "failed"
            } else {
                mediaUrl = url
                if (current.type == "image") {
                    val bitmap = loadBitmapFromUrl(url)
                    if (bitmap == null) mediaState = "failed" else { mediaBitmap = bitmap; mediaState = "ready" }
                } else mediaState = "ready"
            }
        }
        onSeen(current.id)
        try {
            if (!mine) {
                supabaseCall("/rest/v1/story_views", accessToken, "POST", JSONObject().put("story_id", current.id).put("viewer_id", myId))
            } else {
                val rows = supabaseCall("/rest/v1/story_views?story_id=eq.${current.id}&select=viewer_id&order=viewed_at.desc", accessToken)
                if (rows.first in 200..299) {
                    val array = org.json.JSONArray(rows.second)
                    val ids = (0 until array.length()).map { array.getJSONObject(it).optString("viewer_id") }.filter { it.isNotBlank() }
                    if (ids.isNotEmpty()) {
                        val names = ContactApi.labels(accessToken, ids).mapValues { it.value.title }
                        viewers = ids.map { names[it] ?: ("User " + it.take(6)) }
                    }
                }
            }
        } catch (_: Exception) {
        }
    }
    LaunchedEffect(story?.id, mediaState, isPaused) {
        val current = story ?: return@LaunchedEffect
        if (mediaState != "ready" || isPaused || current.type == "video") return@LaunchedEffect
        val remaining = ((1f - progress.value) * 6000f).toInt().coerceAtLeast(1)
        progress.animateTo(1f, androidx.compose.animation.core.tween(remaining, easing = androidx.compose.animation.core.LinearEasing))
        next()
    }
    LaunchedEffect(story?.id, mediaState, isPaused, videoView) {
        val current = story ?: return@LaunchedEffect
        if (current.type != "video" || mediaState != "ready") return@LaunchedEffect
        val video = videoView ?: return@LaunchedEffect
        if (isPaused) {
            runCatching { video.pause() }
            return@LaunchedEffect
        }
        runCatching { video.start() }
        while (true) {
            val total = video.duration
            if (total > 0) progress.snapTo((video.currentPosition.toFloat() / total).coerceIn(0f, 1f))
            delay(50)
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black).imePadding()) {
            if (story != null) {
                val gradient = storyGradients[kotlin.math.abs(story.id.hashCode()) % storyGradients.size]
                when {
                    story.mediaPath.isBlank() -> Box(
                        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.SolidColor(gradient.first())),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            story.text.ifBlank { story.caption },
                            color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                    mediaState == "loading" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(color = Color.White)
                    }
                    mediaState == "failed" -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Media status tidak dapat dimuat.", color = Color.White)
                    }
                    story.type == "image" && mediaBitmap != null -> androidx.compose.foundation.Image(
                        bitmap = mediaBitmap!!.asImageBitmap(),
                        contentDescription = "Foto status",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                    )
                    story.type == "live" && mediaUrl != null -> Box(Modifier.fillMaxSize()) {
                        // key(...) so moving to the next Foto Live builds a new player instead of reusing the old one.
                        androidx.compose.runtime.key(story.id, mediaUrl) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                android.widget.VideoView(ctx).apply {
                                    setOnPreparedListener { runCatching { it.isLooping = true; it.setVolume(0f, 0f) } }
                                    setOnErrorListener { _, _, _ -> true }
                                    setVideoURI(Uri.parse(mediaUrl))
                                    start()
                                }
                            },
                            onRelease = { v -> runCatching { v.stopPlayback() } }
                        )
                        }
                        Text(
                            "◉ LIVE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 54.dp, end = 14.dp)
                                .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    story.type == "video" && mediaUrl != null -> androidx.compose.runtime.key(story.id, mediaUrl) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            android.widget.VideoView(ctx).apply {
                                setOnPreparedListener { runCatching { it.isLooping = false } }
                                setOnErrorListener { _, _, _ -> true }
                                setOnCompletionListener { next() }
                                setVideoURI(Uri.parse(mediaUrl))
                                videoView = this
                            }
                        },
                        onRelease = { v -> runCatching { v.stopPlayback() }; if (videoView === v) videoView = null }
                    )
                    }
                }

                if (story.musicPath.isNotBlank() && story.type != "video") {
                    StoryMusicPlayer(story.musicPath, accessToken, isPaused, story.id, story.musicStartMs)
                    MusicPill(
                        story.musicTitle,
                        Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 14.dp, bottom = 92.dp)
                    )
                }

                // Tap left third = previous, otherwise next; hold anywhere = pause.
                Box(
                    Modifier.fillMaxSize().pointerInput(story.id) {
                        detectTapGestures(
                            onPress = {
                                paused = true
                                tryAwaitRelease()
                                paused = false
                            },
                            onTap = { offset ->
                                focusManager.clearFocus()
                                if (offset.x < size.width * 0.33f) prev() else next()
                            }
                        )
                    }
                )

                Box(
                    Modifier.fillMaxWidth().height(150.dp).align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                )
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        stories.forEachIndexed { i, _ ->
                            Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.32f))) {
                                val fraction = when {
                                    i < index -> 1f
                                    i == index -> progress.value
                                    else -> 0f
                                }
                                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Color.White))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        AvatarCircle(profile?.second.orEmpty(), profile?.first.orEmpty().ifBlank { "?" }, 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (mine) "Status saya" else profile?.first.orEmpty().ifBlank { "Pengguna" }, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                            Text(
                                storyAgo(story.createdAt) + if (story.audience == "close_friends") " • Teman dekat" else "",
                                color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp
                            )
                        }
                        if (mine) {
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Menu status", tint = Color.White)
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(text = { Text("Hapus status", color = Color(0xFFFF5470)) }, onClick = {
                                        menuOpen = false
                                        deleteConfirm = true
                                    })
                                }
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = Color.White)
                        }
                    }
                }

                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))))
                        .navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val captionText = if (story.mediaPath.isNotBlank()) story.caption else if (story.text.isNotBlank()) story.caption else ""
                    if (captionText.isNotBlank()) {
                        Text(captionText, color = Color.White, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    if (notice.isNotBlank()) {
                        Text(notice, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    if (mine) {
                        Box(
                            Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { viewersOpen = true }.padding(horizontal = 18.dp, vertical = 9.dp)
                        ) { Text("👁  ${viewers.size} dilihat", color = Color.White, fontSize = 14.sp) }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            listOf("❤️", "😂", "😮", "😢", "👏", "🔥").forEach { emoji ->
                                val chosen = reactedWith[story.id] == emoji
                                Box(
                                    Modifier.size(if (chosen) 46.dp else 40.dp).clip(CircleShape)
                                        .background(Color.White.copy(alpha = if (chosen) 0.30f else 0.14f))
                                        .clickable(enabled = !busy) {
                                            scope.launch {
                                                busy = true
                                                try {
                                                    val r = supabaseCall("/rest/v1/story_reactions", accessToken, "POST",
                                                        JSONObject().put("story_id", story.id).put("user_id", myId).put("emoji", emoji))
                                                    if (r.first in 200..299 || r.first == 409) {
                                                        reactedWith = reactedWith + (story.id to emoji)
                                                        notice = if (r.first == 409) "Kamu sudah bereaksi." else "Reaksi terkirim."
                                                    } else notice = "Reaksi gagal (${r.first})."
                                                } catch (_: Exception) {
                                                    notice = "Reaksi gagal. Periksa koneksi."
                                                } finally { busy = false }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) { Text(emoji, fontSize = 20.sp) }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.foundation.text.BasicTextField(
                                value = reply,
                                onValueChange = { reply = it.take(1000) },
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                                    .onFocusChanged { inputFocused = it.isFocused },
                                maxLines = 3,
                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 16.sp),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(Mint),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (reply.isEmpty()) Text("Balas status...", color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                                        inner()
                                    }
                                }
                            )
                            if (reply.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Mint),
                                    enabled = !busy,
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            try {
                                                val r = supabaseCall("/rest/v1/story_replies", accessToken, "POST",
                                                    JSONObject().put("story_id", story.id).put("sender_id", myId).put("content", reply.trim()))
                                                if (r.first in 200..299) {
                                                    reply = ""
                                                    focusManager.clearFocus()
                                                    notice = "Balasan terkirim."
                                                } else notice = "Balasan gagal (${r.first})."
                                            } catch (_: Exception) {
                                                notice = "Balasan gagal. Periksa koneksi."
                                            } finally { busy = false }
                                        }
                                    }
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Kirim balasan", tint = Color(0xFF021417), modifier = Modifier.size(20.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (viewersOpen) {
        AlertDialog(
            onDismissRequest = { viewersOpen = false },
            title = { Text("Dilihat oleh ${viewers.size} akun") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viewers.isEmpty()) Text("Belum ada yang melihat.", color = Muted)
                    viewers.forEach { Text(it, color = Color.White) }
                }
            },
            confirmButton = { TextButton(onClick = { viewersOpen = false }) { Text("Tutup") } }
        )
    }
    if (deleteConfirm && story != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            title = { Text("Hapus status ini?") },
            text = { Text("Status akan dihapus untuk semua orang dan tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    scope.launch {
                        busy = true
                        try {
                            val r = supabaseCall("/rest/v1/stories?id=eq.${story.id}", accessToken, "DELETE")
                            if (r.first in 200..299) {
                                if (story.mediaPath.isNotBlank()) {
                                    runCatching { supabaseCall("/storage/v1/object/story-media/${story.mediaPath}", accessToken, "DELETE") }
                                }
                                deleteConfirm = false
                                if (index >= stories.lastIndex) index = (stories.lastIndex - 1).coerceAtLeast(0)
                                onDeleted(story.id)
                            } else {
                                deleteConfirm = false
                                notice = "Gagal menghapus status (${r.first})."
                            }
                        } catch (_: Exception) {
                            deleteConfirm = false
                            notice = "Gagal menghapus status."
                        } finally { busy = false }
                    }
                }) { Text("Hapus", color = Color(0xFFFF5470)) }
            },
            dismissButton = { TextButton(onClick = { deleteConfirm = false }) { Text("Batal") } }
        )
    }
}

/** WhatsApp-style attachment tray: coloured tiles in a grid instead of a dropdown. */
@Composable
private fun AttachTray(onPhoto: () -> Unit, onDocument: () -> Unit, onSticker: () -> Unit, onSchedule: (() -> Unit)? = null, onPoll: (() -> Unit)? = null, onOnce: (() -> Unit)? = null, onLocation: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp)).background(CV.surface)
            .border(1.dp, CV.border, RoundedCornerShape(20.dp)).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        listOfNotNull(
            Triple("Foto dan video", Icons.Rounded.Image to Color(0xFF168BFF), onPhoto),
            Triple("Dokumen", Icons.Rounded.Description to Color(0xFFFF8A3D), onDocument),
            Triple("Stiker", Icons.Rounded.EmojiEmotions to Color(0xFFFF2E97), onSticker),
            onSchedule?.let { Triple("Jadwalkan", Icons.Rounded.Schedule to Color(0xFF7B61FF), it) },
            onPoll?.let { Triple("Jajak", Icons.Rounded.Description to Color(0xFF30A46C), it) },
            onOnce?.let { Triple("Sekali lihat", Icons.Rounded.Image to Color(0xFFE0594F), it) },
            onLocation?.let { Triple("Lokasi", Icons.Rounded.Place to Color(0xFF0E7C8A), it) },
        ).forEach { (label, iconColor, action) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = action).padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(iconColor.second.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(iconColor.first, contentDescription = null, tint = iconColor.second, modifier = Modifier.size(26.dp))
                }
                Text(label, color = CV.text, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}
