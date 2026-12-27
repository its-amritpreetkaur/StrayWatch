package com.example.straywatch.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun StrayWatchTheme(content: @Composable () -> Unit) {
    val dark = AppTheme.isDark

    // Colors are read from the theme-aware getters, so the scheme always matches the current mode
    val scheme = if (dark) {
        darkColorScheme(
            primary = Primary, onPrimary = Color.White,
            secondary = Warning, tertiary = Success, error = Danger,
            background = Background, surface = Surface,
            onBackground = TextPrimaryColor, onSurface = TextPrimaryColor,
            outline = BorderColor
        )
    } else {
        lightColorScheme(
            primary = Primary, onPrimary = Color.White,
            secondary = Warning, tertiary = Success, error = Danger,
            background = Background, surface = Surface,
            onBackground = TextPrimaryColor, onSurface = TextPrimaryColor,
            outline = BorderColor
        )
    }

    // Keep status bar icons readable: dark icons on light theme, light icons on dark theme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
        }
    }

    MaterialTheme(colorScheme = scheme, content = content)
}