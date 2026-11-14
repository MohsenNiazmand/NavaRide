package com.mnz.navaride.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val NavaRideDarkColorScheme = darkColorScheme(
    primary = NavaElectricCyan,
    onPrimary = NavaMidnight,
    primaryContainer = NavaNavy,
    onPrimaryContainer = NavaText,
    secondary = NavaElectricCyan,
    onSecondary = NavaMidnight,
    secondaryContainer = NavaSurface,
    onSecondaryContainer = NavaText,
    tertiary = NavaPurple,
    onTertiary = NavaText,
    background = NavaMidnight,
    onBackground = NavaText,
    surface = NavaNavy,
    onSurface = NavaText,
    surfaceVariant = NavaSurface,
    onSurfaceVariant = NavaMuted,
    error = NavaDestructive,
    onError = NavaText,
    outline = NavaMuted,
)

private val NavaRideLightColorScheme = lightColorScheme(
    primary = Color(0xFF007A99),
    onPrimary = NavaText,
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF006A78),
    onSecondary = NavaText,
    secondaryContainer = Color(0xFFAEECF8),
    onSecondaryContainer = Color(0xFF001F25),
    tertiary = Color(0xFF6B3FA0),
    onTertiary = NavaText,
    background = NavaLightBackground,
    onBackground = NavaLightOnSurface,
    surface = NavaLightSurface,
    onSurface = NavaLightOnSurface,
    surfaceVariant = Color(0xFFDDE3F0),
    onSurfaceVariant = NavaLightMuted,
    error = NavaDestructive,
    onError = NavaText,
    outline = NavaLightMuted,
)

enum class AppTheme { SYSTEM, DARK, LIGHT }

val LocalAppTheme = staticCompositionLocalOf { AppTheme.DARK }

@Composable
fun NavaRideTheme(
    appTheme: AppTheme = AppTheme.DARK,
    accentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val useDark = when (appTheme) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    val baseScheme = if (useDark) NavaRideDarkColorScheme else NavaRideLightColorScheme
    val colorScheme = if (accentColor != null) {
        baseScheme.copy(
            primary = accentColor,
            secondary = accentColor
        )
    } else {
        baseScheme
    }

    CompositionLocalProvider(LocalAppTheme provides appTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NavaRideTypography,
            content = content
        )
    }
}
