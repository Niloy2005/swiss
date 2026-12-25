package app.swiss.feature.qr.domain

import java.net.URLEncoder

enum class QrType(val code: String, val label: String) {
    TEXT("text", "Text"),
    URL("url", "URL"),
    UPI("upi", "UPI"),
    WIFI("wifi", "Wi-Fi");

    companion object {
        fun fromCode(code: String?): QrType =
            entries.firstOrNull { it.code == code } ?: TEXT
    }
}

enum class WifiSecurity(val code: String, val label: String) {
    WPA("WPA", "WPA/WPA2"),
    WEP("WEP", "WEP"),
    NONE("nopass", "None"),
}

object QrPayloads {
    private val VPA_REGEX = Regex("^[\\w.\\-]{2,}@[A-Za-z]{2,}$")

    fun url(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val hasScheme = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.contains("://")
        return if (hasScheme) trimmed else "https://$trimmed"
    }

    fun isValidVpa(vpa: String): Boolean = VPA_REGEX.matches(vpa.trim())

    fun upi(
        vpa: String,
        payeeName: String,
        amount: String = "",
        note: String = "",
    ): String {
        val cleanVpa = vpa.trim()
        require(isValidVpa(cleanVpa)) { "Invalid UPI VPA" }
        val params = mutableListOf("pa=$cleanVpa")
        if (payeeName.isNotBlank()) params += "pn=${encodeQuery(payeeName.trim())}"
        if (amount.isNotBlank()) params += "am=${encodeQuery(amount.trim())}"
        params += "cu=INR"
        if (note.isNotBlank()) params += "tn=${encodeQuery(note.trim())}"
        return "upi://pay?${params.joinToString("&")}"
    }

    fun wifi(
        ssid: String,
        password: String,
        security: WifiSecurity,
        hidden: Boolean = false,
    ): String {
        val escSsid = escapeWifi(ssid)
        val escPass = if (security == WifiSecurity.NONE) "" else escapeWifi(password)
        return "WIFI:T:${security.code};S:$escSsid;P:$escPass;H:$hidden;;"
    }

    private fun encodeQuery(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun escapeWifi(value: String): String = buildString {
        for (ch in value) {
            if (ch == '\\' || ch == ';' || ch == ',' || ch == ':' || ch == '"') {
                append('\\')
            }
            append(ch)
        }
    }
}
