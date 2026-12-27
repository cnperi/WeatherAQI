package com.weatheraqi.app.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.weatheraqi.app.data.model.AppThemeMode

data class WeatherAqiExtendedColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val innerSurface: Color,
    val divider: Color,
    val pillBg: Color,
    val navBg: Color,
    val navActiveBg: Color,
    val topButtonBg: Color
)

private val LightExtendedColors = WeatherAqiExtendedColors(
    isDark = false,
    bgTop = Color(0xFFE7F0FF),
    bgBottom = Color(0xFFF6F9FF),
    cardBg = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE2EAF8),
    innerSurface = Color(0xFFF3F6FC),
    divider = Color(0xFFE8EEF8),
    pillBg = Color(0xFFF0F4FC),
    navBg = Color(0xFFFFFFFF),
    navActiveBg = Color(0xFFE5F0FF),
    topButtonBg = Color(0xFFF5F8FF)
)

private val DarkExtendedColors = WeatherAqiExtendedColors(
    isDark = true,
    bgTop = Color(0xFF0E1222),
    bgBottom = Color(0xFF0B0E1A),
    cardBg = Color(0xFF1B2136),
    cardBorder = Color(0xFF343E5C),
    innerSurface = Color(0xFF21283E),
    divider = Color(0xFF303852),
    pillBg = Color(0xFF2A3452),
    navBg = Color(0xFF14192B),
    navActiveBg = Color(0xFF2E3A66),
    topButtonBg = Color(0xFF20273E)
)

val LocalWeatherAqiColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F0FF),
    onPrimaryContainer = Color(0xFF1D4ED8),
    secondary = Color(0xFF0EA5E9),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    background = Color(0xFFF1F5FF),
    onBackground = Color(0xFF161C2A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161C2A),
    surfaceVariant = Color(0xFFF0F4FC),
    onSurfaceVariant = Color(0xFF64728A),
    outline = Color(0xFFCBD5E8),
    outlineVariant = Color(0xFFE2EAF8)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6C8CFF),
    onPrimary = Color(0xFF0A1229),
    primaryContainer = Color(0xFF2B3560),
    onPrimaryContainer = Color(0xFFD6E2FF),
    secondary = Color(0xFF38BDF8),
    secondaryContainer = Color(0xFF1E3250),
    onSecondaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF0E1220),
    onBackground = Color(0xFFF4F7FF),
    surface = Color(0xFF1B2136),
    onSurface = Color(0xFFF4F7FF),
    surfaceVariant = Color(0xFF232A42),
    onSurfaceVariant = Color(0xFF9CA8C6),
    outline = Color(0xFF475478),
    outlineVariant = Color(0xFF343E5C)
)

@Composable
fun WeatherAqiTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) DarkColors else LightColors
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.setBackgroundDrawable(ColorDrawable(extendedColors.bgBottom.toArgb()))
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalWeatherAqiColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
