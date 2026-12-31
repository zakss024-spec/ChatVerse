package com.chatverse.app

/** Memeriksa tautan di pesan dari orang lain dan memberi peringatan ringan. Tidak memblokir apa pun. */
object LinkGuard {
    private val urlRegex = Regex("""(?i)\b((?:https?://|www\.)[^\s<>"']+|[a-z0-9-]+(?:\.[a-z0-9-]+)*\.(?:com|net|org|id|co\.id|xyz|top|click|icu|cfd|sbs|buzz|tk|ml|ga|cf|gq|link|site|online|shop|vip|app|apk|ly|gl|cc|is|at)(?:/[^\s<>"']*)?)""")
    private val shorteners = setOf("bit.ly", "tinyurl.com", "t.co", "s.id", "cutt.ly", "is.gd", "rb.gy", "shorturl.at", "tiny.cc", "ow.ly", "linktr.ee")
    private val riskyTlds = setOf("xyz", "top", "click", "icu", "cfd", "sbs", "buzz", "tk", "ml", "ga", "cf", "gq", "vip")
    private val brands = mapOf(
        "dana" to listOf("dana.id"),
        "gopay" to listOf("gopay.co.id", "gojek.com"),
        "ovo" to listOf("ovo.id"),
        "shopee" to listOf("shopee.co.id", "shopee.com"),
        "tokopedia" to listOf("tokopedia.com"),
        "bca" to listOf("bca.co.id"),
        "mandiri" to listOf("bankmandiri.co.id", "mandiri.co.id"),
        "bni" to listOf("bni.co.id"),
        "whatsapp" to listOf("whatsapp.com", "wa.me"),
        "instagram" to listOf("instagram.com"),
        "facebook" to listOf("facebook.com", "fb.com"),
        "tiktok" to listOf("tiktok.com"),
        "telegram" to listOf("telegram.org", "t.me"),
        "chatverse" to listOf("chatverse-id.vercel.app"),
    )
    private val bait = listOf("hadiah", "undian", "klaim", "selamat anda", "kode otp", "kode verifikasi", "blokir", "segera", "verifikasi akun")

    /** Daftar alasan kenapa pesan ini patut diwaspadai. Kosong kalau tidak ada tautan atau tampak biasa. */
    fun warnings(text: String): List<String> {
        val matches = urlRegex.findAll(text).map { it.value.trimEnd('.', ',', ')', '!', '?') }.toList()
        if (matches.isEmpty()) return emptyList()
        val result = linkedSetOf<String>()
        for (raw in matches) {
            val withScheme = if (raw.startsWith("http", ignoreCase = true)) raw else "http://$raw"
            val host = withScheme.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore(':').lowercase()
            val path = withScheme.substringAfter("://").substringAfter('/', "").lowercase()
            if (host.isBlank()) continue
            val registrable = host.split('.').takeLast(if (host.endsWith(".co.id")) 3 else 2).joinToString(".")
            if (registrable in shorteners || host in shorteners) result += "Tautan pendek menyembunyikan tujuan aslinya"
            if (Regex("""^\d{1,3}(\.\d{1,3}){3}$""").matches(host)) result += "Tautan memakai alamat angka, bukan nama situs"
            if (host.contains("xn--")) result += "Nama situs memakai karakter yang menyerupai huruf lain"
            if (path.substringBefore('?').endsWith(".apk") || host.endsWith(".apk")) result += "Tautan mengunduh aplikasi (APK) dari luar toko resmi"
            if (host.substringAfterLast('.') in riskyTlds) result += "Akhiran situs ini sering dipakai penipuan"
            for ((brand, official) in brands) {
                if (host.contains(brand) && official.none { host == it || host.endsWith(".$it") }) {
                    result += "Situs ini memakai nama $brand tetapi bukan situs resminya"
                }
            }
        }
        if (result.isNotEmpty() || matches.isNotEmpty()) {
            val lower = text.lowercase()
            if (result.isNotEmpty() && bait.any { lower.contains(it) }) result += "Pesan ini meminta tindakan cepat atau menjanjikan hadiah"
        }
        return result.toList()
    }
}
