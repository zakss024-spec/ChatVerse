package com.chatverse.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chatverse.app.ui.call.CallApi
import kotlinx.coroutines.launch

/**
 * "Kontak baru" like WhatsApp: type someone's exact ID number, check who it is, give them a name and save.
 * Only saved contacts appear when searching in the chat list.
 */
@Composable
internal fun NewContactDialog(accessToken: String, onClose: () -> Unit, onChat: (PersonLabel) -> Unit) {
    val scope = rememberCoroutineScope()
    var idText by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<PersonLabel?>(null) }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var savedAs by remember { mutableStateOf<PersonLabel?>(null) }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Panel,
        title = { Text(if (savedAs != null) "Kontak tersimpan" else "Kontak baru", color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (savedAs == null) {
                    OutlinedTextField(
                        value = idText, onValueChange = { idText = it.filter(Char::isDigit).take(12); found = null; message = "" },
                        label = { Text("Nomor ID (contoh 62001)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (found == null) {
                        TextButton(enabled = idText.isNotEmpty() && !busy, onClick = {
                            busy = true; message = ""
                            scope.launch {
                                val me = CallApi.myId(accessToken).orEmpty()
                                val p = ContactApi.lookup(accessToken, me, idText)
                                if (p == null) message = "ID tidak ditemukan, atau itu ID-mu sendiri."
                                else { found = p; name = p.contactName }
                                busy = false
                            }
                        }) { Text(if (busy) "Mencari..." else "Cari ID", color = Mint) }
                    } else {
                        Text("ID ${found!!.number} ditemukan. Beri nama untuk kontak ini.", color = Muted, fontSize = 13.sp)
                        OutlinedTextField(
                            value = name, onValueChange = { name = it.take(40) },
                            label = { Text("Nama kontak") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text("${savedAs!!.contactName} sekarang ada di kontakmu. Kamu bisa mencarinya dengan nama itu di daftar chat.", color = Muted, fontSize = 14.sp)
                }
                if (message.isNotEmpty()) Text(message, color = Muted, fontSize = 12.sp)
            }
        },
        confirmButton = {
            if (savedAs != null) {
                TextButton(onClick = { onChat(savedAs!!) }) { Text("Mulai chat", color = Mint) }
            } else if (found != null) {
                TextButton(enabled = name.isNotBlank() && !busy, onClick = {
                    busy = true
                    scope.launch {
                        val me = CallApi.myId(accessToken).orEmpty()
                        val f = found!!
                        if (ContactApi.save(accessToken, me, f.id, name)) savedAs = f.copy(contactName = name.trim())
                        else message = "Gagal menyimpan. Periksa koneksi."
                        busy = false
                    }
                }) { Text(if (busy) "Menyimpan..." else "Simpan", color = Mint) }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Tutup", color = Muted) } }
    )
}
