package app.swiss.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemePalette(val code: String, val label: String) {
    PAPER("paper", "Paper"),
    CREAM("cream", "Cream"),
    OLED("oled", "OLED"),
    SAGE("sage", "Sage");

    companion object {
        fun fromCode(code: String?): ThemePalette =
            entries.firstOrNull { it.code == code } ?: PAPER
    }
}

enum class ThemeMode(val code: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

@Immutable
data class SwissColors(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val hairline: Color,
    val inverseBg: Color,
    val inverseInk: Color,
    val isDark: Boolean,
)

object SwissPalettes {
    val PaperLight = SwissColors(
        background = Color(0xFFF5F2EA),
        surface = Color(0xFFFBF9F4),
        ink = Color(0xFF1A1A1A),
        inkMuted = Color(0xFF6B6760),
        hairline = Color(0xFFD9D4C7),
        inverseBg = Color(0xFF1A1A1A),
        inverseInk = Color(0xFFF5F2EA),
        isDark = false,
    )

    val PaperDark = SwissColors(
        background = Color(0xFF121212),
        surface = Color(0xFF1A1A19),
        ink = Color(0xFFECE8DF),
        inkMuted = Color(0xFF9A958B),
        hairline = Color(0xFF2E2C28),
        inverseBg = Color(0xFFECE8DF),
        inverseInk = Color(0xFF121212),
        isDark = true,
    )

    val CreamLight = SwissColors(
        background = Color(0xFFF3EBDD),
        surface = Color(0xFFF8F2E7),
        ink = Color(0xFF2A2520),
        inkMuted = Color(0xFF74695C),
        hairline = Color(0xFFD8CCB6),
        inverseBg = Color(0xFF2A2520),
        inverseInk = Color(0xFFF3EBDD),
        isDark = false,
    )

    val CreamDark = SwissColors(
        background = Color(0xFF17140F),
        surface = Color(0xFF1E1A14),
        ink = Color(0xFFEFE6D6),
        inkMuted = Color(0xFFA39885),
        hairline = Color(0xFF332D24),
        inverseBg = Color(0xFFEFE6D6),
        inverseInk = Color(0xFF17140F),
        isDark = true,
    )

    val OledLight = SwissColors(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        ink = Color(0xFF000000),
        inkMuted = Color(0xFF666666),
        hairline = Color(0xFFE0E0E0),
        inverseBg = Color(0xFF000000),
        inverseInk = Color(0xFFFFFFFF),
        isDark = false,
    )

    val OledDark = SwissColors(
        background = Color(0xFF000000),
        surface = Color(0xFF000000),
        ink = Color(0xFFFFFFFF),
        inkMuted = Color(0xFF8A8A8A),
        hairline = Color(0xFF262626),
        inverseBg = Color(0xFFFFFFFF),
        inverseInk = Color(0xFF000000),
        isDark = true,
    )

    val SageLight = SwissColors(
        background = Color(0xFFEEF1EA),
        surface = Color(0xFFF5F7F2),
        ink = Color(0xFF1F2A22),
        inkMuted = Color(0xFF5E6A60),
        hairline = Color(0xFFCBD3C6),
        inverseBg = Color(0xFF1F2A22),
        inverseInk = Color(0xFFEEF1EA),
        isDark = false,
    )

    val SageDark = SwissColors(
        background = Color(0xFF101512),
        surface = Color(0xFF161C18),
        ink = Color(0xFFE3EAE0),
        inkMuted = Color(0xFF8E9A8F),
        hairline = Color(0xFF27302A),
        inverseBg = Color(0xFFE3EAE0),
        inverseInk = Color(0xFF101512),
        isDark = true,
    )

    fun resolve(palette: ThemePalette, dark: Boolean): SwissColors = when (palette) {
        ThemePalette.PAPER -> if (dark) PaperDark else PaperLight
        ThemePalette.CREAM -> if (dark) CreamDark else CreamLight
        ThemePalette.OLED -> if (dark) OledDark else OledLight
        ThemePalette.SAGE -> if (dark) SageDark else SageLight
    }
}
