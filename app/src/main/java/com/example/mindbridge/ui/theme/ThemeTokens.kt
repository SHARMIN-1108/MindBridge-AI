package com.example.mindbridge.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Dreamy Lavender Theme Palette & Reversible Theme Manager
 *
 * Provides instant, zero-friction toggle between the experimental
 * Dreamy Lavender theme and the original Warm Teal theme.
 */
enum class ThemeMode {
    ORIGINAL_TEAL,
    DREAMY_LAVENDER
}

object DreamyLavenderPalette {
    // Official Palette Direction
    val MistyLavender = Color(0xFFDCCDEB)
    val DustyViolet   = Color(0xFFA99ACD)
    val MauvePurple   = Color(0xFF8879B5)
    val RoseMist      = Color(0xFFE8C9D8)
    val WarmPeach     = Color(0xFFD9B5A5)
    val CloudCream    = Color(0xFFFFF8F2)
    val DeepPlum      = Color(0xFF514365)
    val BlueLavender  = Color(0xFFBFC7E4)

    // Semantic, high-contrast accessible tokens
    val AppBackground   = Color(0xFFF9F6FB)
    val PrimaryBrand    = Color(0xFF7E6AA8)
    val PrimaryDark     = Color(0xFF514365)
    val PrimaryLight    = Color(0xFFDCCDEB)
    val TextPrimary     = Color(0xFF2E243A) // Very high contrast deep plum
    val TextSecondary   = Color(0xFF5A4D6B) // Clear readable muted plum
    val SurfaceWhite    = Color(0xFFFFFFFF)
    val BorderSubtle    = Color(0xFFE5DBED)

    // Solid, high-contrast accessible card backgrounds for elderly care
    val CardLavenderBg  = Color(0xFFF3ECF8)
    val CardRoseBg      = Color(0xFFFAF0F5)
    val CardPeachBg     = Color(0xFFFAF2ED)
    val CardBlueBg      = Color(0xFFEFF3FA)

    // Gradients for header banners and hero cards
    val HeaderGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFEADDF5), Color(0xFFF9F6FB))
    )
    val HeroCardGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF8879B5), Color(0xFF6E5D9B))
    )
    val AccentGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFFDCCDEB), Color(0xFFE8C9D8))
    )
}

object ThemeManager {
    /**
     * Set to ThemeMode.ORIGINAL_TEAL to instantly restore original styling across all screens!
     */
    var currentTheme: ThemeMode = ThemeMode.DREAMY_LAVENDER

    val isLavender: Boolean
        get() = currentTheme == ThemeMode.DREAMY_LAVENDER

    // App Background
    val appBackground: Color
        get() = if (isLavender) DreamyLavenderPalette.AppBackground else Color(0xFFFAF6EE)

    // Primary Brand Colors
    val primaryColor: Color
        get() = if (isLavender) DreamyLavenderPalette.PrimaryBrand else Color(0xFF2E695F)

    val primaryDark: Color
        get() = if (isLavender) DreamyLavenderPalette.PrimaryDark else Color(0xFF1E463E)

    val primaryLight: Color
        get() = if (isLavender) DreamyLavenderPalette.PrimaryLight else Color(0xFFCBE5DC)

    // Text Colors (Accessible contrast for seniors)
    val textDark: Color
        get() = if (isLavender) DreamyLavenderPalette.TextPrimary else Color.Black

    val textMuted: Color
        get() = if (isLavender) DreamyLavenderPalette.TextSecondary else Color(0xFF4A4A4A)

    // Surface & Borders
    val surfaceWhite: Color
        get() = Color(0xFFFFFFFF)

    val borderColor: Color
        get() = if (isLavender) DreamyLavenderPalette.BorderSubtle else Color(0xFFD8E2DC)

    // Card Colors
    val cardBlueBg: Color
        get() = if (isLavender) DreamyLavenderPalette.CardBlueBg else Color(0xFFE4EFF5)

    val cardMintBg: Color
        get() = if (isLavender) DreamyLavenderPalette.CardLavenderBg else Color(0xFFCBE5DC)

    val cardYellowBg: Color
        get() = if (isLavender) DreamyLavenderPalette.CardPeachBg else Color(0xFFFFF5E4)

    val cardRoseBg: Color
        get() = if (isLavender) DreamyLavenderPalette.CardRoseBg else Color(0xFFFFECEF)

    val cardWarnBg: Color
        get() = if (isLavender) Color(0xFFFDF4E5) else Color(0xFFFFF3CD)

    val cardInfoBg: Color
        get() = if (isLavender) DreamyLavenderPalette.CardBlueBg else Color(0xFFE4EFF5)

    // Interaction Chips & Badges
    val chipSelectedBg: Color
        get() = if (isLavender) DreamyLavenderPalette.PrimaryBrand else Color(0xFF2E695F)

    val chipUnselectedBg: Color
        get() = if (isLavender) DreamyLavenderPalette.CardLavenderBg else Color(0xFFE4EFF5)

    val successGreen: Color
        get() = Color(0xFF2E7D32)

    val warningAmber: Color
        get() = Color(0xFFE65100)

    val errorRed: Color
        get() = Color(0xFFC62828)
}
