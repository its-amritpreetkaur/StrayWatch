package com.example.straywatch.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class AppThemeStyle {
    ORANGE, PINK, LAVENDER, BLUE
}

/**
 * Global theme switch. Because this is Compose state, every screen that reads a color below
 * recomposes automatically the moment isDark or style changes, with no other screen needing edits.
 */
object AppTheme {
    var isDark by mutableStateOf(true)
    var style by mutableStateOf(AppThemeStyle.ORANGE)
}

// ---- Palettes ----
private val DkBg = Color(0xFF0F1115)
private val LtBg = Color(0xFFF5F6F8)
private val DkSurface = Color(0xFF181B20)
private val LtSurface = Color(0xFFFFFFFF)
private val DkElevated = Color(0xFF20242B)
private val LtElevated = Color(0xFFEEF0F3)
private val DkBorder = Color(0xFF2A2E35)
private val LtBorder = Color(0xFFDDE1E7)
private val DkText = Color(0xFFF2F3F5)
private val LtText = Color(0xFF111827)
private val DkText2 = Color(0xFF9CA3AF)
private val LtText2 = Color(0xFF6B7280)

// ---- Theme-aware colors (switch with AppTheme.isDark) ----
val Background: Color get() = if (AppTheme.isDark) DkBg else LtBg
val Surface: Color get() = if (AppTheme.isDark) DkSurface else LtSurface
val SurfaceElevated: Color get() = if (AppTheme.isDark) DkElevated else LtElevated
val BorderColor: Color get() = if (AppTheme.isDark) DkBorder else LtBorder
val TextPrimaryColor: Color get() = if (AppTheme.isDark) DkText else LtText
val TextSecondaryColor: Color get() = if (AppTheme.isDark) DkText2 else LtText2

// ---- Dynamic Brand Primary color (Classic Orange, Soothing Pink, Calm Lavender, Professional Blue) ----
val Primary: Color get() = when (AppTheme.style) {
    AppThemeStyle.ORANGE -> if (AppTheme.isDark) Color(0xFFFF7A00) else Color(0xFFFF6B4A)
    AppThemeStyle.PINK -> if (AppTheme.isDark) Color(0xFFFF4081) else Color(0xFFE91E63)
    AppThemeStyle.LAVENDER -> if (AppTheme.isDark) Color(0xFFB39DDB) else Color(0xFF7E57C2)
    AppThemeStyle.BLUE -> if (AppTheme.isDark) Color(0xFF2196F3) else Color(0xFF1976D2)
}

// ---- Status colors (same in both themes) ----
val Success = Color(0xFF22C55E) // resolved
val Warning = Color(0xFFF59E0B) // active / reported
val Danger = Color(0xFFEF4444)  // stale / destructive

// ---- Aliases so every existing screen keeps compiling ----
val DarkBackground: Color get() = Background
val LightText: Color get() = TextPrimaryColor
val BrandBlue = Primary

val DarkBg: Color get() = Background
val SurfaceDark: Color get() = Surface
val BrandOrange = Primary
val TextPrimary: Color get() = TextPrimaryColor
val TextSecondary: Color get() = TextSecondaryColor
