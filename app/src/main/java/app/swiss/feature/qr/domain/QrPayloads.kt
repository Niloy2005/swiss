package app.swiss.feature.qr.domain

enum class QrType(val code: String, val label: String) {
    TEXT("text", "Text"),
    URL("url", "URL"),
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

    fun url(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val hasScheme = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.contains("://")
        return if (hasScheme) trimmed else "https://$trimmed"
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

    private fun escapeWifi(value: String): String = buildString {
        for (ch in value) {
            if (ch == '\\' || ch == ';' || ch == ',' || ch == ':' || ch == '"') {
                append('\\')
            }
            append(ch)
        }
    }
}
