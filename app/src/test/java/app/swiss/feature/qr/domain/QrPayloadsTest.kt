package app.swiss.feature.qr.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QrPayloadsTest {

    @Test
    fun buildsUrlAndWifiPayloads() {
        assertEquals("https://example.com", QrPayloads.url("example.com"))
        assertEquals("https://example.com", QrPayloads.url("https://example.com"))
        assertEquals("", QrPayloads.url("   "))

        assertEquals(
            "WIFI:T:WPA;S:my\\;net;P:p\\:a\\,s;H:false;;",
            QrPayloads.wifi("my;net", "p:a,s", WifiSecurity.WPA, hidden = false),
        )
        assertEquals(
            "WIFI:T:nopass;S:GuestNet;P:;H:true;;",
            QrPayloads.wifi("GuestNet", "ignored", WifiSecurity.NONE, hidden = true),
        )
    }

    @Test
    fun legacyUpiTypeSafelyFallsBackToText() {
        assertEquals(QrType.TEXT, QrType.fromCode("upi"))
        assertEquals(QrType.TEXT, QrType.fromCode(null))
        assertEquals(QrType.URL, QrType.fromCode("url"))
        assertEquals(QrType.WIFI, QrType.fromCode("wifi"))
        assertEquals(listOf(QrType.TEXT, QrType.URL, QrType.WIFI), QrType.entries)
    }
}
