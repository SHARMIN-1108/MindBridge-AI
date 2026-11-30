package com.example.mindbridge.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Rich Darker Mint/Teal Theme System
 *
 * Provides a richer, darker, more premium mint-and-teal palette
 * while remaining 100% reversible back to the original Warm Cream / Teal palette.
 */
enum class ThemePreset {
    ORIGINAL_WARM_TEAL,
    RICH_DARK_TEAL
}

object RichMintTealPalette {
    // Official Updated Palette Direction
    val DeepTeal          = Color(0xFF176B65) // Primary buttons, active navigation, key accents
    val RichTeal          = Color(0xFF27847B) // Secondary actions, active states
    val MediumTeal        = Color(0xFF42958B) // Medium accents, borders
    val MintCardSurface   = Color(0xFFBFDCD5) // Richer mint card surface, active nav pill
    val SoftMint          = Color(0xFFDDECE8) // Secondary soft mint card surfaces
    val LightMintBg       = Color(0xFFEAF3F0) // Background: deeper, noticeable light mint (not washed out)
    val DarkTealText      = Color(0xFF244A46) // Headings and main text (>8:1 high contrast for elderly)
    val MutedMintAccent   = Color(0xFFA9CFC5) // Outlines, borders, subtle badges
    val SoftPeach         = Color(0xFFF7EBE4) // Warm accent cards (activities/tips)
    val SoftBlue          = Color(0xFFE2EDF2) // Soft blue-tinted secondary cards
    val White             = Color(0xFFFFFFFF)
}

object ThemeManager {
    /**
     * Set to ThemePreset.ORIGINAL_WARM_TEAL to instantly restore original colors across all screens!
     */
    var currentPreset: ThemePreset = ThemePreset.RICH_DARK_TEAL

    val isRichDarkTeal: Boolean
        get() = currentPreset == ThemePreset.RICH_DARK_TEAL

    // Background: #EAF3F0 (Light Mint Background, noticeable and soothing)
    val appBackground: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.LightMintBg else Color(0xFFFAF6EE)

    // Primary Brand Teal: #176B65 (Deep Teal - darker, richer buttons and accents)
    val primaryColor: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.DeepTeal else Color(0xFF2E695F)

    val primaryRich: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.RichTeal else Color(0xFF2E695F)

    val primaryMedium: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.MediumTeal else Color(0xFF3B8276)

    // Text Colors: #244A46 (Dark Teal Text - clear, bold, high-contrast)
    val textDark: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.DarkTealText else Color.Black

    val textMuted: Color
        get() = if (isRichDarkTeal) Color(0xFF385E5A) else Color(0xFF4A4A4A)

    // Surface & Borders
    val surfaceWhite: Color
        get() = RichMintTealPalette.White

    val borderColor: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.MutedMintAccent else Color(0xFFD8E2DC)

    // Card Colors: #BFDCD5 (Mint Card Surface), #E2EDF2 (Soft Blue), #F7EBE4 (Soft Peach)
    val cardMintBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.MintCardSurface else Color(0xFFCBE5DC)

    val cardBlueBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.SoftBlue else Color(0xFFE4EFF5)

    val cardYellowBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.SoftPeach else Color(0xFFFFF5E4)

    val cardRoseBg: Color
        get() = if (isRichDarkTeal) Color(0xFFFCEAE8) else Color(0xFFFFECEF)

    val cardWarnBg: Color
        get() = if (isRichDarkTeal) Color(0xFFFFF1DA) else Color(0xFFFFF3CD)

    val cardInfoBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.SoftBlue else Color(0xFFE4EFF5)

    // Interaction Chips & Badges
    val chipSelectedBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.DeepTeal else Color(0xFF2E695F)

    val chipUnselectedBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.SoftMint else Color(0xFFE4EFF5)

    // Active Navigation Pill: #BFDCD5 (Mint Card Surface, solid and distinct)
    val navPillSelectedBg: Color
        get() = if (isRichDarkTeal) RichMintTealPalette.MintCardSurface else Color(0xFFCBE5DC).copy(alpha = 0.6f)

    val successGreen: Color
        get() = Color(0xFF1E7044)

    val warningAmber: Color
        get() = Color(0xFFC76A00)

    val errorRed: Color
        get() = Color(0xFFB71C1C)
}
