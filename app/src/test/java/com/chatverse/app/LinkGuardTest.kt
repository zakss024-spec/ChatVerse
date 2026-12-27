package com.chatverse.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkGuardTest {
    @Test fun plainTextHasNoWarning() = assertEquals(emptyList<String>(), LinkGuard.warnings("Besok jam 7 ya"))

    @Test fun normalLinkHasNoWarning() = assertEquals(emptyList<String>(), LinkGuard.warnings("Lihat https://www.wikipedia.org/wiki/Jawa"))

    @Test fun shortenerIsFlagged() = assertTrue(LinkGuard.warnings("klik bit.ly/abc123").isNotEmpty())

    @Test fun apkLinkIsFlagged() = assertTrue(LinkGuard.warnings("pasang https://contoh.com/app.apk").any { it.contains("APK") })

    @Test fun lookalikeBrandIsFlagged() = assertTrue(LinkGuard.warnings("login di https://dana-verifikasi.xyz/masuk").any { it.contains("dana") })

    @Test fun officialBrandIsNotFlagged() = assertEquals(emptyList<String>(), LinkGuard.warnings("https://www.dana.id/promo"))

    @Test fun ipHostIsFlagged() = assertTrue(LinkGuard.warnings("http://192.168.1.5/login").isNotEmpty())

    @Test fun baitWithRiskyLinkAddsReason() =
        assertTrue(LinkGuard.warnings("Selamat anda menang hadiah, klaim di https://hadiah.top/x").any { it.contains("hadiah") })
}
