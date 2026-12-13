package com.chatverse.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min

/** Stickers saved on this device ("Koleksi saya"). */
object StickerStore {
    private fun dir(context: Context): File = File(context.filesDir, "stickers").also { it.mkdirs() }

    fun list(context: Context): List<File> =
        dir(context).listFiles { f -> f.extension == "png" }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun saveBitmap(context: Context, bitmap: Bitmap): File? = runCatching {
        val file = File(dir(context), "s_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        file
    }.getOrNull()

    /** Turns any picture into a square 512px sticker with rounded corners and a white border. */
    fun fromUri(context: Context, uri: Uri): File? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
        val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return@runCatching null
        saveBitmap(context, stickerize(source))
    }.getOrNull()

    fun delete(file: File) {
        runCatching { file.delete() }
    }
}

private fun stickerize(source: Bitmap): Bitmap {
    val size = 512
    val side = min(source.width, source.height)
    val sx = (source.width - side) / 2
    val sy = (source.height - side) / 2
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val pad = 14f
    val rect = RectF(pad, pad, size - pad, size - pad)
    val clip = Path().apply { addRoundRect(rect, 96f, 96f, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(clip)
    canvas.drawBitmap(source, Rect(sx, sy, sx + side, sy + side), RectF(0f, 0f, size.toFloat(), size.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()
    canvas.drawRoundRect(
        rect, 96f, 96f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 12f
            color = android.graphics.Color.WHITE
        }
    )
    return out
}

/** Built-in sticker designs: a big emoji with a bold outlined caption, drawn at runtime. */
val builtinStickers: List<Pair<String, String>> = listOf(
    "👍" to "OKE!", "😂" to "WKWK", "🙏" to "MAKASIH", "😍" to "LOVE",
    "🔥" to "GAS!", "😴" to "NGANTUK", "😭" to "HUHU", "😎" to "SANTUY",
    "🤝" to "SIAP", "🥳" to "HORE!", "😡" to "KESEL", "🤔" to "HMM...",
    "👋" to "HAI!", "😘" to "MUACH", "🙈" to "MALU", "💪" to "SEMANGAT",
    "🍜" to "LAPER", "☕" to "NGOPI", "🚀" to "OTW", "🎉" to "SELAMAT",
    "😅" to "HEHE", "😱" to "WAH!", "❤️" to "SAYANG", "🙌" to "MANTAP"
)

fun renderSticker(emoji: String, caption: String, size: Int = 512): Bitmap {
    val k = size / 512f
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 290f * k
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(emoji, size / 2f, 300f * k, emojiPaint)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 92f * k
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        strokeJoin = Paint.Join.ROUND
    }
    while (textPaint.measureText(caption) > 450f * k && textPaint.textSize > 20f) textPaint.textSize -= 4f
    textPaint.style = Paint.Style.STROKE
    textPaint.strokeWidth = 24f * k
    textPaint.color = android.graphics.Color.WHITE
    canvas.drawText(caption, size / 2f, 452f * k, textPaint)
    textPaint.style = Paint.Style.FILL
    textPaint.color = 0xFF1B1B2F.toInt()
    canvas.drawText(caption, size / 2f, 452f * k, textPaint)
    return bitmap
}

private fun Bitmap.toPngBytes(): ByteArray = ByteArrayOutputStream().also { compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StickerPanel(onSend: (ByteArray) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var mine by remember { mutableStateOf(StickerStore.list(context)) }
    var deleting by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { StickerStore.fromUri(context, uri) }
                if (saved != null) {
                    mine = StickerStore.list(context)
                    tab = 1
                } else {
                    android.widget.Toast.makeText(context, "Gambar tidak bisa dijadikan sticker.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val previews = remember { builtinStickers.map { (e, c) -> renderSticker(e, c, 240).asImageBitmap() } }

    Column(
        modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Color(0xFF1C1C1E))
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Bawaan", "Koleksi saya").forEachIndexed { index, label ->
                Box(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (tab == index) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.07f))
                        .clickable { tab = index }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) { Text(label, color = Color.White, fontSize = 13.sp) }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (tab == 0) {
                items(builtinStickers.size) { i ->
                    Image(
                        bitmap = previews[i],
                        contentDescription = builtinStickers[i].second,
                        modifier = Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).clickable {
                            scope.launch {
                                val bytes = withContext(Dispatchers.Default) {
                                    renderSticker(builtinStickers[i].first, builtinStickers[i].second, 512).toPngBytes()
                                }
                                onSend(bytes)
                            }
                        },
                        contentScale = ContentScale.Fit
                    )
                }
            } else {
                item {
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f))
                            .clickable { picker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Tambah sticker", tint = Color.White, modifier = Modifier.size(30.dp)) }
                }
                items(mine, key = { it.absolutePath }) { file ->
                    val image = remember(file.absolutePath) {
                        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
                    }
                    if (image != null) {
                        Image(
                            bitmap = image,
                            contentDescription = "Sticker",
                            modifier = Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).combinedClickable(
                                onClick = {
                                    scope.launch {
                                        val bytes = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
                                        if (bytes != null) onSend(bytes)
                                    }
                                },
                                onLongClick = { deleting = file }
                            ),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
        }
    }
    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus sticker?") },
            text = { Text("Sticker ini dihapus dari koleksimu. Pesan yang sudah terkirim tidak berubah.") },
            confirmButton = {
                TextButton(onClick = {
                    StickerStore.delete(target)
                    mine = StickerStore.list(context)
                    deleting = null
                }) { Text("Hapus", color = Color(0xFFFF6B63)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } }
        )
    }
}
