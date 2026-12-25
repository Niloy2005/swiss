package app.swiss.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf

val LocalSwissColors = staticCompositionLocalOf { SwissPalettes.PaperLight }
val LocalSwissTypography = staticCompositionLocalOf { SwissTypography() }

object SwissTheme {
    val colors: SwissColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSwissColors.current

    val typography: SwissTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalSwissTypography.current
}

@Composable
fun SwissTheme(
    palette: ThemePalette = ThemePalette.PAPER,
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val target = SwissPalettes.resolve(palette, useDark)
    val crossfadeSpec = tween<androidx.compose.ui.graphics.Color>(
        durationMillis = SwissMotion.ThemeCrossfadeMs,
        easing = SwissMotion.EaseOutStrong,
    )

    val bg by animateColorAsState(target.background, crossfadeSpec, label = "bg")
    val surface by animateColorAsState(target.surface, crossfadeSpec, label = "surface")
    val ink by animateColorAsState(target.ink, crossfadeSpec, label = "ink")
    val inkMuted by animateColorAsState(target.inkMuted, crossfadeSpec, label = "inkMuted")
    val hairline by animateColorAsState(target.hairline, crossfadeSpec, label = "hairline")
    val inverseBg by animateColorAsState(target.inverseBg, crossfadeSpec, label = "inverseBg")
    val inverseInk by animateColorAsState(target.inverseInk, crossfadeSpec, label = "inverseInk")

    val colors = SwissColors(
        background = bg,
        surface = surface,
        ink = ink,
        inkMuted = inkMuted,
        hairline = hairline,
        inverseBg = inverseBg,
        inverseInk = inverseInk,
        isDark = useDark,
    )
    val swissType = SwissTypography()

    val m3Scheme = if (useDark) {
        darkColorScheme(
            primary = colors.ink,
            onPrimary = colors.inverseInk,
            secondary = colors.inkMuted,
            onSecondary = colors.background,
            background = colors.background,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.inkMuted,
            outline = colors.hairline,
            outlineVariant = colors.hairline,
            inverseSurface = colors.inverseBg,
            inverseOnSurface = colors.inverseInk,
            error = colors.ink,
            onError = colors.inverseInk,
        )
    } else {
        lightColorScheme(
            primary = colors.ink,
            onPrimary = colors.inverseInk,
            secondary = colors.inkMuted,
            onSecondary = colors.background,
            background = colors.background,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.inkMuted,
            outline = colors.hairline,
            outlineVariant = colors.hairline,
            inverseSurface = colors.inverseBg,
            inverseOnSurface = colors.inverseInk,
            error = colors.ink,
            onError = colors.inverseInk,
        )
    }

    val m3Type = Typography(
        displaySmall = swissType.display,
        headlineSmall = swissType.headline,
        titleMedium = swissType.title,
        bodyLarge = swissType.body,
        bodyMedium = swissType.body,
        bodySmall = swissType.bodySmall,
        labelMedium = swissType.label,
        labelSmall = swissType.label,
    )

    CompositionLocalProvider(
        LocalSwissColors provides colors,
        LocalSwissTypography provides swissType,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = m3Type,
            content = content,
        )
    }
}
