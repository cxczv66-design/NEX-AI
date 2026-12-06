package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class NexExtraColors(
    val isDark: Boolean,
    val glassFill: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val glassBorderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val warmAccent: Color,
    val emberAccent: Color
)

val LocalNexColors = staticCompositionLocalOf {
    NexExtraColors(
        isDark = true,
        glassFill = NexGlassDark,
        glassElevated = NexGlassDarkElevated,
        glassBorder = NexGlassBorderLight,
        glassBorderSubtle = NexGlassBorderSubtle,
        textPrimary = NexTextPrimary,
        textSecondary = NexTextSecondary,
        textMuted = NexTextMuted,
        warmAccent = NexWarmGold,
        emberAccent = NexEmberOrange
    )
}

private val NexDarkColorScheme = darkColorScheme(
    primary = NexEmberOrange,
    onPrimary = Color.White,
    secondary = NexPurpleGlow,
    onSecondary = Color.White,
    tertiary = NexWarmGold,
    background = NexObsidian,
    onBackground = NexTextPrimary,
    surface = Color(0xFF14100E),
    onSurface = NexTextPrimary,
    surfaceVariant = Color(0xFF221A15),
    onSurfaceVariant = NexTextSecondary,
    outline = NexGlassBorderLight,
    error = NexError
)

private val NexLightColorScheme = lightColorScheme(
    primary = Color(0xFFD4551B),
    onPrimary = Color.White,
    secondary = NexPurpleGlow,
    onSecondary = Color.White,
    tertiary = NexAmberGlow,
    background = NexLightBg,
    onBackground = NexLightTextPrimary,
    surface = NexLightSurface,
    onSurface = NexLightTextPrimary,
    surfaceVariant = Color(0xFFEDE8E4),
    onSurfaceVariant = NexLightTextSecondary,
    outline = Color(0x26000000),
    error = Color(0xFFDC2626)
)

@Composable
fun NexAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NexDarkColorScheme else NexLightColorScheme
    val extraColors = if (darkTheme) {
        NexExtraColors(
            isDark = true,
            glassFill = Color(0x8A1A1411),
            glassElevated = Color(0xB8251C17),
            glassBorder = Color(0x33FFFFFF),
            glassBorderSubtle = Color(0x18FFFFFF),
            textPrimary = NexTextPrimary,
            textSecondary = NexTextSecondary,
            textMuted = NexTextMuted,
            warmAccent = NexWarmGold,
            emberAccent = NexEmberOrange
        )
    } else {
        NexExtraColors(
            isDark = false,
            glassFill = Color(0xCCFFFFFF),
            glassElevated = Color(0xE6F7F2EE),
            glassBorder = Color(0x24000000),
            glassBorderSubtle = Color(0x12000000),
            textPrimary = NexLightTextPrimary,
            textSecondary = NexLightTextSecondary,
            textMuted = Color(0xFF7D746D),
            warmAccent = Color(0xFFD97224),
            emberAccent = Color(0xFFD4551B)
        )
    }

    CompositionLocalProvider(LocalNexColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexTypography,
            content = content
        )
    }
}
