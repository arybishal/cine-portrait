package app.cineportrait.player.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Cine Portrait colours: cool neutrals and one deep teal accent. No warm palette. */
@Immutable
data class CineColors(
    val background: Color,
    val surface: Color,
    val onBackground: Color,
    val secondaryText: Color,
    val accent: Color,
    val onAccent: Color,
    val track: Color,
    val border: Color,
    val glassTint: Color,
    val pillDark: Color,
    val danger: Color,
    val isDark: Boolean,
)

val LightCineColors = CineColors(
    background = Color(0xFFF5F7F9),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1A1A1C),
    secondaryText = Color(0xFF5D686C),
    accent = Color(0xFF0F766E),
    onAccent = Color(0xFFFFFFFF),
    track = Color(0xFFDCE3E6),
    border = Color(0xFFCBD5D9),
    glassTint = Color(0x99FFFFFF),
    pillDark = Color(0x99000000),
    danger = Color(0xFFB3261E),
    isDark = false,
)

val DarkCineColors = CineColors(
    background = Color(0xFF101012),
    surface = Color(0xFF1C1C1F),
    onBackground = Color(0xFFF2F5F5),
    secondaryText = Color(0xFF9AA6A8),
    accent = Color(0xFF2BB3A3),
    onAccent = Color(0xFF04201D),
    track = Color(0xFF2C3236),
    border = Color(0xFF3A4347),
    glassTint = Color(0x991C1C1F),
    pillDark = Color(0x99000000),
    danger = Color(0xFFF2B8B5),
    isDark = true,
)

val LocalCineColors = staticCompositionLocalOf { LightCineColors }

object CineTheme {
    val colors: CineColors
        @Composable get() = LocalCineColors.current
}

@Composable
fun CinePortraitTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkCineColors else LightCineColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            surface = colors.surface,
            onBackground = colors.onBackground,
            onSurface = colors.onBackground,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            surface = colors.surface,
            onBackground = colors.onBackground,
            onSurface = colors.onBackground,
        )
    }
    CompositionLocalProvider(LocalCineColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
