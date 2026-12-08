package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
    val emberAccent: Color,
    val peachCircle: Color = ClonPeachCircle,
    val accentSoft: Color = ClonPeachSwitchTrack,
    val bgTop: Color = ClonCreamTop,
    val bgBottom: Color = ClonCreamBottom,
    val accentPreset: AccentPreset = AccentPreset.ORANGE,
    val chatDensity: String = "cozy",
    val bubbleStyle: String = "rounded",
    val showChatAvatars: Boolean = true,
    val backgroundWaves: Boolean = true,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true
)

val LocalNexColors = staticCompositionLocalOf {
    NexExtraColors(
        isDark = false,
        glassFill = Color(0xF5FFFFFF),
        glassElevated = ClonSurfaceWarm,
        glassBorder = ClonWarmBorderStrong,
        glassBorderSubtle = ClonWarmBorder,
        textPrimary = ClonInkPrimary,
        textSecondary = ClonInkSecondary,
        textMuted = ClonInkMuted,
        warmAccent = ClonBurntOrange,
        emberAccent = ClonBurntOrange,
        peachCircle = ClonPeachCircle,
        accentSoft = ClonPeachSwitchTrack,
        bgTop = ClonCreamTop,
        bgBottom = ClonCreamBottom
    )
}

@Composable
fun NexAiTheme(
    darkTheme: Boolean = false,
    themeMode: String? = null,
    accentColorId: String = "orange",
    fontSizeScale: String = "medium",
    chatDensity: String = "cozy",
    fontStyle: String = "sans",
    bubbleStyle: String = "rounded",
    showChatAvatars: Boolean = true,
    backgroundWaves: Boolean = true,
    highContrast: Boolean = false,
    reduceMotion: Boolean = false,
    hapticFeedbackEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val resolvedDark = when (themeMode?.lowercase()) {
        "dark" -> true
        "light" -> false
        "auto" -> isSystemInDarkTheme()
        else -> darkTheme
    }
    val preset = AccentPreset.fromId(accentColorId)

    val colorScheme = if (resolvedDark) {
        darkColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            secondary = preset.highlight,
            onSecondary = Color.White,
            tertiary = preset.highlight,
            background = if (highContrast) Color(0xFF050403) else NexObsidian,
            onBackground = Color.White,
            surface = if (highContrast) Color(0xFF100C0A) else Color(0xFF18120F),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF241B16),
            onSurfaceVariant = NexTextSecondary,
            outline = if (highContrast) Color(0x66FFFFFF) else NexGlassBorderLight,
            error = NexError
        )
    } else {
        lightColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            secondary = preset.highlight,
            onSecondary = Color.White,
            tertiary = preset.highlight,
            background = if (highContrast) Color(0xFFFFFFFF) else ClonCreamMid,
            onBackground = Color(0xFF0A0807),
            surface = ClonSurfaceWhite,
            onSurface = Color(0xFF0A0807),
            surfaceVariant = Color(0xFFF6ECE2),
            onSurfaceVariant = if (highContrast) Color(0xFF2D2724) else ClonInkSecondary,
            outline = if (highContrast) Color(0xFF8C7D72) else ClonWarmBorder,
            error = NexError
        )
    }

    val extraColors = if (resolvedDark) {
        NexExtraColors(
            isDark = true,
            glassFill = if (highContrast) Color(0xFF1B1410) else Color(0xD91D1511),
            glassElevated = if (highContrast) Color(0xFF261C17) else Color(0xEB281E18),
            glassBorder = if (highContrast) Color(0x66FFFFFF) else Color(0x2EFFFFFF),
            glassBorderSubtle = if (highContrast) Color(0x3DFFFFFF) else Color(0x18FFFFFF),
            textPrimary = if (highContrast) Color.White else NexTextPrimary,
            textSecondary = if (highContrast) Color(0xFFE6DDD6) else NexTextSecondary,
            textMuted = if (highContrast) Color(0xFFB5ABA4) else NexTextMuted,
            warmAccent = preset.highlight,
            emberAccent = preset.primary,
            peachCircle = preset.softTintDark,
            accentSoft = preset.primary.copy(alpha = 0.32f),
            bgTop = if (highContrast) Color(0xFF060403) else Color(0xFF120C09),
            bgBottom = if (highContrast) Color(0xFF080504) else Color(0xFF0A0706),
            accentPreset = preset,
            chatDensity = chatDensity,
            bubbleStyle = bubbleStyle,
            showChatAvatars = showChatAvatars,
            backgroundWaves = backgroundWaves,
            highContrast = highContrast,
            reduceMotion = reduceMotion,
            hapticFeedbackEnabled = hapticFeedbackEnabled
        )
    } else {
        NexExtraColors(
            isDark = false,
            glassFill = if (highContrast) Color.White else Color(0xF7FFFFFF),
            glassElevated = if (highContrast) Color(0xFFFFF8F2) else ClonSurfaceWarm,
            glassBorder = if (highContrast) Color(0xFF9E8D7F) else ClonWarmBorderStrong,
            glassBorderSubtle = if (highContrast) Color(0xFFBCA999) else ClonWarmBorder,
            textPrimary = if (highContrast) Color.Black else ClonInkPrimary,
            textSecondary = if (highContrast) Color(0xFF2E2824) else ClonInkSecondary,
            textMuted = if (highContrast) Color(0xFF564D47) else ClonInkMuted,
            warmAccent = preset.primary,
            emberAccent = preset.primary,
            peachCircle = preset.softTintLight,
            accentSoft = preset.primary.copy(alpha = 0.24f),
            bgTop = if (highContrast) Color(0xFFFFFFFF) else ClonCreamTop,
            bgBottom = if (highContrast) Color(0xFFFFFAF5) else ClonCreamBottom,
            accentPreset = preset,
            chatDensity = chatDensity,
            bubbleStyle = bubbleStyle,
            showChatAvatars = showChatAvatars,
            backgroundWaves = backgroundWaves,
            highContrast = highContrast,
            reduceMotion = reduceMotion,
            hapticFeedbackEnabled = hapticFeedbackEnabled
        )
    }

    val typography = buildClonTypography(fontStyle = fontStyle, fontSizeScale = fontSizeScale)

    CompositionLocalProvider(LocalNexColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
