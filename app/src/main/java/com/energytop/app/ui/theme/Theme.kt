package com.energytop.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("Системна"),
    LIGHT("Світла"),
    DARK("Темна"),
    CUSTOM("Кастомна (AMOLED)")
}

data class AccentOption(val name: String, val argb: Int, val premium: Boolean)

val DefaultAccent: Int = 0xFFFB8C00.toInt()

val AccentOptions = listOf(
    AccentOption("Помаранчевий", 0xFFFB8C00.toInt(), false),
    AccentOption("Червоний", 0xFFE53935.toInt(), false),
    AccentOption("Синій", 0xFF1E88E5.toInt(), false),
    AccentOption("Зелений", 0xFF43A047.toInt(), false),
    AccentOption("Рожевий", 0xFFEC407A.toInt(), true),
    AccentOption("Бірюзовий", 0xFF00BFA5.toInt(), true),
    AccentOption("Фіолетовий", 0xFF7C4DFF.toInt(), true),
    AccentOption("Золотий", 0xFFFFC107.toInt(), true),
)

val StatusEmojis = listOf("⚡", "🔥", "😎", "🦾", "👑", "🚀", "💀", "🐺", "🦄", "🍀", "🧃", "🏆")

@Composable
fun EnergyTheme(mode: ThemeMode, accent: Int, content: @Composable () -> Unit) {
    val primary = Color(accent)
    val onPrimary = if (primary.luminance() > 0.5f) Color.Black else Color.White
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.CUSTOM -> true
    }

    val base = if (dark) darkColorScheme() else lightColorScheme()
    var scheme = base.copy(
        primary = primary,
        onPrimary = onPrimary,
        secondaryContainer = primary.copy(alpha = 0.25f),
        onSecondaryContainer = if (dark) Color.White else Color.Black
    )
    if (mode == ThemeMode.CUSTOM) {
        scheme = scheme.copy(
            background = Color.Black,
            surface = Color(0xFF0B0B0B),
            surfaceVariant = Color(0xFF1A1A1A),
            surfaceContainer = Color(0xFF121212),
            surfaceContainerHigh = Color(0xFF181818),
            surfaceContainerHighest = Color(0xFF202020)
        )
    }

    // Іконки статус-бару мають відповідати темі апки, а не системі
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(colorScheme = scheme, content = content)
}
