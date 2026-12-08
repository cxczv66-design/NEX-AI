package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Clon ai Warm Cream Light Palette (matched to reference screens)
val ClonCreamTop = Color(0xFFFFFBF6)
val ClonCreamMid = Color(0xFFFCF5EC)
val ClonCreamBottom = Color(0xFFFAEFE3)
val ClonSurfaceWhite = Color(0xFFFFFFFF)
val ClonSurfaceWarm = Color(0xFFFDF7F0)
val ClonPeachCircle = Color(0xFFFCEBE1)
val ClonPeachSwitchTrack = Color(0xFFF7D6C4)
val ClonWarmBorder = Color(0xFFEBDED2)
val ClonWarmBorderStrong = Color(0xFFDDCBB9)

val ClonInkPrimary = Color(0xFF171311)
val ClonInkSecondary = Color(0xFF6A5F57)
val ClonInkMuted = Color(0xFF968A81)

// Clon ai Dark Obsidian Warm Palette
val NexObsidian = Color(0xFF0E0A08)
val NexDeepSpace = Color(0xFF150F0C)
val NexGlassDark = Color(0xCC1B1410)
val NexGlassDarkElevated = Color(0xEB261C17)
val NexGlassBorderLight = Color(0x2EFFFFFF)
val NexGlassBorderSubtle = Color(0x18FFFFFF)

// Ambient Lighting & Brand Accents
val ClonBurntOrange = Color(0xFFDF5722)
val ClonEmberBright = Color(0xFFFF7A35)
val ClonAmberSoft = Color(0xFFEB9536)
val ClonSageGreen = Color(0xFF679A6D)
val ClonSlateBlue = Color(0xFF4577A3)
val ClonPlum = Color(0xFF935390)

val NexPurpleGlow = Color(0xFF6B4EFF)
val NexIndigoGlow = Color(0xFF333D99)
val NexAmberGlow = Color(0xFFD97224)
val NexEmberOrange = ClonBurntOrange
val NexEmberRed = Color(0xFFD64518)
val NexWarmGold = ClonBurntOrange
val NexUpgradeOrange = ClonBurntOrange

// Dark Text Colors
val NexTextPrimary = Color(0xFFF8F4F0)
val NexTextSecondary = Color(0xBFECE5DF)
val NexTextMuted = Color(0x8ACBC1B9)

// Status Colors
val NexSuccess = Color(0xFF28A745)
val NexWarning = Color(0xFFE5951A)
val NexError = Color(0xFFD94A29)

// Light Theme Aliases
val NexLightBg = ClonCreamMid
val NexLightSurface = ClonSurfaceWhite
val NexLightTextPrimary = ClonInkPrimary
val NexLightTextSecondary = ClonInkSecondary

enum class AccentPreset(
    val id: String,
    val primary: Color,
    val highlight: Color,
    val softTintLight: Color,
    val softTintDark: Color
) {
    ORANGE(
        id = "orange",
        primary = ClonBurntOrange,
        highlight = Color(0xFFF37D3B),
        softTintLight = Color(0xFFFCEBE1),
        softTintDark = Color(0xFF311B11)
    ),
    AMBER(
        id = "amber",
        primary = ClonAmberSoft,
        highlight = Color(0xFFF5B258),
        softTintLight = Color(0xFFFBEEE0),
        softTintDark = Color(0xFF312212)
    ),
    GREEN(
        id = "green",
        primary = ClonSageGreen,
        highlight = Color(0xFF83B889),
        softTintLight = Color(0xFFE4F0E6),
        softTintDark = Color(0xFF17281A)
    ),
    BLUE(
        id = "blue",
        primary = ClonSlateBlue,
        highlight = Color(0xFF6597C4),
        softTintLight = Color(0xFFE3EDF5),
        softTintDark = Color(0xFF152432)
    ),
    PLUM(
        id = "plum",
        primary = ClonPlum,
        highlight = Color(0xFFB572B2),
        softTintLight = Color(0xFFF2E6F2),
        softTintDark = Color(0xFF2B182A)
    );

    companion object {
        fun fromId(id: String): AccentPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ORANGE
    }
}
