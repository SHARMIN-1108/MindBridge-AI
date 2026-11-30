package com.example.mindbridge.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Deep Teal, Aqua Glow & Mint Surface Theme System
 *
 * Implements the preferred visual identity:
 * - Deep Teal: #004C4C (Atmospheric background & primary branding)
 * - Dark Teal: #003D42 (Deep gradient base & dark container tone)
 * - Teal:      #008B83 (Glow accent, rich action buttons)
 * - Aqua:      #72D8CB (Aqua mint highlights & energetic glow)
 * - Mint:      #B8F0E5 (Soft mint highlights & subtle crests)
 * - Light Mint Cards: #D1ECE6 (Solid high-contrast cards)
 * - Pale Mint: #E7F5F1 (Comfortable, light surface tint)
 * - Dark Text: #244A46 (High contrast on light cards for seniors)
 * - White:     #FFFFFF (Pure white cards & text on dark teal)
 */
enum class ThemePreset {
    ORIGINAL_WARM_TEAL,
    RICH_DARK_TEAL
}

object RichMintTealPalette {
    val DeepTeal          = Color(0xFF004C4C)
    val DarkTeal          = Color(0xFF003D42)
    val Teal              = Color(0xFF008B83)
    val Aqua              = Color(0xFF72D8CB)
    val MintHighlight     = Color(0xFFB8F0E5)
    val LightMintCards    = Color(0xFFD1ECE6)
    val PaleMint          = Color(0xFFE7F5F1)
    val DarkTealText      = Color(0xFF244A46)
    val White             = Color(0xFFFFFFFF)

    val DeepTealGradient = Brush.verticalGradient(
        colors = listOf(DarkTeal, DeepTeal, Color(0xFF002F31))
    )
    val ButtonGradient = Brush.horizontalGradient(
        colors = listOf(Teal, DeepTeal)
    )
    val AquaGlowGradient = Brush.radialGradient(
        colors = listOf(Aqua.copy(alpha = 0.35f), Color.Transparent)
    )
}

object ThemeManager {
    var currentPreset: ThemePreset = ThemePreset.RICH_DARK_TEAL

    val isRichDarkTeal: Boolean
        get() = currentPreset == ThemePreset.RICH_DARK_TEAL

    // Background: #003D42 (Deep Atmospheric Teal) or #FAF6EE (Original)
    val appBackground: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.DarkTeal else Color(0xFFFAF6EE)

    // Primary Brand Teal: #008B83 (Teal - vibrant, visible action buttons)
    val primaryColor: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.Teal else Color(0xFF2E695F)

    val primaryDark: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.DeepTeal else Color(0xFF1E463E)

    val primaryMedium: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.Aqua else Color(0xFF3B8276)

    // Text Colors
    // For text inside light cards: DarkTealText #244A46 (maximum contrast for seniors)
    val textDark: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.DarkTealText else Color.Black

    val textMuted: Color
        get() = if (isRichDarkTeal) Color(0xFF385E5A) else Color(0xFF4A4A4A)

    // Header Text on deep background: Crisp white
    val headerTextOnDark: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.White else Color.Black

    val subtitleOnDark: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.MintHighlight else Color(0xFF4A4A4A)

    // Surfaces & Light Cards: #D1ECE6 & #FFFFFF for readability
    val surfaceWhite: Color
        get() = RichMintTealPalette.White

    val borderColor: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.MintHighlight.copy(alpha = 0.6f) else Color(0xFFD8E2DC)

    // Cards: Light mint (#D1ECE6) and pale mint (#E7F5F1) so content is never dark or washed out
    val cardMintBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.LightMintCards else Color(0xFFCBE5DC)

    val cardBlueBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.PaleMint else Color(0xFFE4EFF5)

    val cardYellowBg: Color
        get() = if (isRichDarkTeal) Color(0xFFF9F1E7) else Color(0xFFFFF5E4)

    val cardRoseBg: Color
        get() = if (isRichDarkTeal) Color(0xFFFDE8E5) else Color(0xFFFFECEF)

    val cardWarnBg: Color
        get() = if (isRichDarkTeal) Color(0xFFFFF3DE) else Color(0xFFFFF3CD)

    val cardInfoBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.LightMintCards else Color(0xFFE4EFF5)

    // Interaction Chips & Badges
    val chipSelectedBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.Teal else Color(0xFF2E695F)

    val chipUnselectedBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.LightMintCards else Color(0xFFE4EFF5)

    // Active Navigation Pill: Solid Aqua/Mint pill with Deep Teal text
    val navPillSelectedBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.LightMintCards else Color(0xFFCBE5DC).copy(alpha = 0.6f)

    val successGreen: Color
        get() = Color(0xFF1E7044)

    val warningAmber: Color
        get() = Color(0xFFC76A00)

    val errorRed: Color
        get() = Color(0xFFB71C1C)
}
