package com.example.meteomate.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.meteomate.data.ThemeMode
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val NeoColorScheme = lightColorScheme(
    primary = NeoAccent,
    onPrimary = Color.White,
    secondary = NeoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE3F3),
    onSecondaryContainer = Color(0xFF344B7E),
    background = NeoBackground,
    onBackground = NeoInk,
    surface = NeoSurface,
    onSurface = NeoInk,
    surfaceVariant = Color(0xFFE1E4EE),
    onSurfaceVariant = NeoMuted,
    outline = NeoShadow,
    outlineVariant = Color(0xFFE0E2EC)
)

private val DarkNeoColorScheme = darkColorScheme(
    primary = Color(0xFFAEC7FF), onPrimary = Color(0xFF142A4B),
    secondary = Color(0xFFB2C7E8), onSecondary = Color(0xFF17283D),
    secondaryContainer = Color(0xFF34445D), onSecondaryContainer = Color(0xFFDEE9FF),
    background = Color(0xFF1D2330), onBackground = Color(0xFFE7ECF6),
    surface = Color(0xFF252D3A), onSurface = Color(0xFFE7ECF6),
    surfaceVariant = Color(0xFF303A4A), onSurfaceVariant = Color(0xFFB9C6D9),
    outline = Color(0xFF69788C), outlineVariant = Color(0xFF414D60),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

val LocalNeoDark = staticCompositionLocalOf { false }

@Composable
fun MeteoMateTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = themeMode.isDark(isSystemInDarkTheme())
    val colorScheme = if (dark) DarkNeoColorScheme else NeoColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalNeoDark provides dark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
