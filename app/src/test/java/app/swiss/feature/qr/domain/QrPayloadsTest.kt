package app.swiss.feature.qr.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadsTest {

    @Test
    fun buildsUrlUpiAndWifiPayloads() {
        assertEquals("https://example.com", QrPayloads.url("example.com"))
        assertEquals("https://example.com", QrPayloads.url("https://example.com"))

        assertTrue(QrPayloads.isValidVpa("alice.dev@okaxis"))
        assertFalse(QrPayloads.isValidVpa("not-a-vpa"))

        assertEquals(
            "upi://pay?pa=alice@upi&pn=Alice%20Smith&am=250&cu=INR&tn=Coffee%20run",
            QrPayloads.upi("alice@upi", "Alice Smith", "250", "Coffee run"),
        )

        assertEquals(
            "WIFI:T:WPA;S:my\\;net;P:p\\:a\\,s;H:false;;",
            QrPayloads.wifi("my;net", "p:a,s", WifiSecurity.WPA, hidden = false),
        )
    }
}
