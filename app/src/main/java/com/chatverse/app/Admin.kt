package com.chatverse.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Apakah akun ini admin aplikasi. Server yang memutuskan; tombol di aplikasi hanya mengikuti hasilnya. */
@Composable
internal fun rememberIsAppAdmin(accessToken: String): Boolean {
    var admin by remember(accessToken) { mutableStateOf(false) }
    LaunchedEffect(accessToken) {
        val (code, text) = supabaseCall("/rest/v1/rpc/is_app_admin", accessToken, "POST", JSONObject())
        admin = code in 200..299 && text.trim() == "true"
    }
    return admin
}

private class AdminRow(val userId: String, val username: String, val displayName: String)

private fun parseAdmins(text: String): List<AdminRow> = runCatching {
    val rows = JSONArray(text)
    (0 until rows.length()).map { i ->
        val o = rows.getJSONObject(i)
        AdminRow(o.optString("user_id"), o.optString("username"), o.optString("display_name"))
    }
}.getOrDefault(emptyList())

/** Panel admin: daftar admin, tambah admin lewat username, dan cabut admin lain. */
@Composable
internal fun AdminPanelDialog(accessToken: String, myUserId: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var admins by remember { mutableStateOf<List<AdminRow>?>(null) }
    var newUsername by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }

    LaunchedEffect(tick) {
        val (code, text) = supabaseCall("/rest/v1/rpc/admin_list", accessToken, "POST", JSONObject())
        if (code in 200..299) admins = parseAdmins(text) else message = "Daftar admin belum bisa dimuat."
    }

    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Tutup") } },
        title = { Text("Panel admin") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Admin bisa menambah dan mencabut admin lain. Pastikan username-nya benar sebelum menambah.", fontSize = 13.sp, color = Color(0xFF8A94AD))
                admins?.forEach { a ->
                    val self = a.userId == myUserId
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(a.displayName.ifBlank { a.username } + if (self) " (kamu)" else "", fontSize = 15.sp)
                            Text("@" + a.username, fontSize = 12.sp, color = Color(0xFF8A94AD))
                        }
                        if (!self) {
                            TextButton(onClick = {
                                scope.launch {
                                    val (code, _) = supabaseCall("/rest/v1/rpc/admin_remove", accessToken, "POST", JSONObject().put("p_user", a.userId))
                                    if (code in 200..299) { message = "Admin dicabut."; tick++ } else message = "Gagal mencabut admin."
                                }
                            }) { Text("Cabut", color = Color(0xFFE0594F)) }
                        }
                    }
                }
                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it.take(32); message = "" },
                    label = { Text("Username admin baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    enabled = newUsername.trim().length >= 3,
                    onClick = {
                        scope.launch {
                            val (code, text) = supabaseCall("/rest/v1/rpc/admin_add", accessToken, "POST", JSONObject().put("p_username", newUsername.trim()))
                            val result = text.trim().trim('"')
                            message = when {
                                code !in 200..299 -> "Gagal menambah admin."
                                result == "not_found" -> "Username itu belum terdaftar."
                                else -> { newUsername = ""; tick++; "Admin ditambahkan." }
                            }
                        }
                    }
                ) { Text("Tambah admin") }
                if (message.isNotBlank()) Text(message, fontSize = 13.sp)
            }
        }
    )
}
