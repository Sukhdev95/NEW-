package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalTestKoshColors = staticCompositionLocalOf { TestKoshColors.Light }

private val LightColorScheme = lightColorScheme(
    primary = TestKoshPalette.Primary,
    onPrimary = TestKoshColors.Light.onPrimary,
    primaryContainer = TestKoshPalette.PrimarySoft,
    onPrimaryContainer = TestKoshPalette.Primary,
    secondary = TestKoshPalette.Accent,
    onSecondary = TestKoshColors.Light.onPrimary,
    secondaryContainer = TestKoshPalette.AccentSoft,
    onSecondaryContainer = TestKoshPalette.TextPrimary,
    background = TestKoshPalette.Background,
    onBackground = TestKoshPalette.TextPrimary,
    surface = TestKoshPalette.Surface,
    onSurface = TestKoshPalette.TextPrimary,
    surfaceVariant = TestKoshPalette.SurfaceSoft,
    onSurfaceVariant = TestKoshPalette.TextSecondary,
    outline = TestKoshPalette.Border,
    error = TestKoshPalette.Error,
    onError = TestKoshColors.Light.onPrimary,
    errorContainer = TestKoshPalette.ErrorSoft,
    onErrorContainer = TestKoshPalette.Error,
)

private val DarkColorScheme = darkColorScheme(
    primary = TestKoshPalette.DarkPrimary,
    onPrimary = TestKoshColors.Dark.onPrimary,
    primaryContainer = TestKoshColors.Dark.primarySoft,
    onPrimaryContainer = TestKoshPalette.DarkPrimary,
    secondary = TestKoshPalette.DarkAccent,
    onSecondary = TestKoshColors.Dark.onPrimary,
    secondaryContainer = TestKoshColors.Dark.accentSoft,
    onSecondaryContainer = TestKoshPalette.DarkTextPrimary,
    background = TestKoshPalette.DarkBackground,
    onBackground = TestKoshPalette.DarkTextPrimary,
    surface = TestKoshPalette.DarkSurface,
    onSurface = TestKoshPalette.DarkTextPrimary,
    surfaceVariant = TestKoshPalette.DarkSurfaceSoft,
    onSurfaceVariant = TestKoshPalette.DarkTextSecondary,
    outline = TestKoshPalette.DarkBorder,
    error = TestKoshPalette.DarkError,
    onError = TestKoshColors.Dark.onPrimary,
    errorContainer = TestKoshColors.Dark.errorSoft,
    onErrorContainer = TestKoshPalette.DarkError,
)

enum class AppThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

object TestKoshTheme {
    val colors: TestKoshColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTestKoshColors.current
}

@Composable
fun TestKoshTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val tkColors = if (darkTheme) TestKoshColors.Dark else TestKoshColors.Light

    CompositionLocalProvider(LocalTestKoshColors provides tkColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
