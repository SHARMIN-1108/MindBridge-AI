package com.example.mindbridge.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    RICH_DARK_TEAL,
    MIDNIGHT_BLUE
}

object MidnightBluePalette {
    val Background         = Color(0xFF050817)
    val SecondaryBg        = Color(0xFF0A1022)
    val CardSurface        = Color(0xFF0D1730)
    val ElevatedSurface    = Color(0xFF111F3D)
    val DeepBlue           = Color(0xFF102B61)
    val ElectricBlue       = Color(0xFF147BFF)
    val BlueGlow           = Color(0xFF258BFF)
    val Cyan               = Color(0xFF38BFFF)
    val SoftAqua           = Color(0xFFA5EFFF)
    val PrimaryText        = Color(0xFFF1F5FF)
    val SecondaryText      = Color(0xFFB6C5E0)
    val MutedText          = Color(0xFF8EA3C7)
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
    var currentPreset by mutableStateOf(ThemePreset.MIDNIGHT_BLUE)

    val isRichDarkTeal: Boolean
        get() = currentPreset == ThemePreset.RICH_DARK_TEAL

    val isMidnightBlue: Boolean
        get() = currentPreset == ThemePreset.MIDNIGHT_BLUE

    // Background: Color.Transparent (allowing MindBridgeBackground waves & glow to shine through) or #FAF6EE (Original)
    val appBackground: Color
        get() = when {
            isMidnightBlue -> Color.Transparent
            isRichDarkTeal -> Color.Transparent
            else -> Color(0xFFFAF6EE)
        }

    // Primary Brand Accent
    val primaryColor: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.ElectricBlue
            isRichDarkTeal -> RichMintTealPalette.Teal
            else -> Color(0xFF2E695F)
        }

    val primaryDark: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.DeepBlue
            isRichDarkTeal -> RichMintTealPalette.DeepTeal
            else -> Color(0xFF1E463E)
        }

    val primaryMedium: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.Cyan
            isRichDarkTeal -> RichMintTealPalette.Aqua
            else -> Color(0xFF3B8276)
        }

    // Text Colors for inside cards: Soft white in Midnight Blue, Crisp Rich Dark Teal in Original Mint
    val textDark: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.PrimaryText
            isRichDarkTeal -> Color(0xFF0F3B36)
            else -> Color.Black
        }

    val textMuted: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.SecondaryText
            isRichDarkTeal -> Color(0xFF1E524B)
            else -> Color(0xFF4A4A4A)
        }

    val textSecondary: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.MutedText
            isRichDarkTeal -> Color(0xFF336860)
            else -> Color(0xFF666666)
        }

    // Text Colors on deep background
    val headerTextOnDark: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.PrimaryText
            isRichDarkTeal -> RichMintTealPalette.White
            else -> Color.Black
        }

    val subtitleOnDark: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.SoftAqua
            isRichDarkTeal -> RichMintTealPalette.MintHighlight
            else -> Color(0xFF4A4A4A)
        }

    val bodyOnDark: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.SecondaryText
            isRichDarkTeal -> Color(0xFFE7F5F1)
            else -> Color(0xFF2B2B2B)
        }

    // Surfaces & Cards
    val surfaceWhite: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.CardSurface.copy(alpha = 0.92f)
            isRichDarkTeal -> Color(0xFFFFFFFF).copy(alpha = 0.85f)
            else -> RichMintTealPalette.White
        }

    val borderColor: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.Cyan.copy(alpha = 0.48f)
            isRichDarkTeal -> Color(0xFF72D8CB).copy(alpha = 0.65f)
            else -> Color(0xFFD8E2DC)
        }

    // Cards
    val cardMintBg: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.CardSurface.copy(alpha = 0.88f)
            isRichDarkTeal -> Color(0xFFDCF1EB).copy(alpha = 0.72f)
            else -> Color(0xFFCBE5DC)
        }

    val cardBlueBg: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.ElevatedSurface.copy(alpha = 0.90f)
            isRichDarkTeal -> Color(0xFFE8F6F2).copy(alpha = 0.72f)
            else -> Color(0xFFE4EFF5)
        }

    val cardYellowBg: Color
        get() = when {
            isMidnightBlue -> Color(0xFF142244).copy(alpha = 0.90f)
            isRichDarkTeal -> Color(0xFFFAF4E8).copy(alpha = 0.75f)
            else -> Color(0xFFFFF5E4)
        }

    val cardRoseBg: Color
        get() = when {
            isMidnightBlue -> Color(0xFF1E1B3B).copy(alpha = 0.90f)
            isRichDarkTeal -> Color(0xFFFDECE9).copy(alpha = 0.75f)
            else -> Color(0xFFFFECEF)
        }

    val cardWarnBg: Color
        get() = when {
            isMidnightBlue -> Color(0xFF1E2642).copy(alpha = 0.92f)
            isRichDarkTeal -> Color(0xFFFFF5E6).copy(alpha = 0.75f)
            else -> Color(0xFFFFF3CD)
        }

    val cardInfoBg: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.ElevatedSurface.copy(alpha = 0.90f)
            isRichDarkTeal -> Color(0xFFDCF1EB).copy(alpha = 0.72f)
            else -> Color(0xFFE4EFF5)
        }

    // Interaction Chips & Badges
    val chipSelectedBg: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.ElectricBlue
            isRichDarkTeal -> RichMintTealPalette.Teal
            else -> Color(0xFF2E695F)
        }

    val chipUnselectedBg: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.ElevatedSurface
            isRichDarkTeal -> RichMintTealPalette.LightMintCards
            else -> Color(0xFFE4EFF5)
        }

    // Bottom Navigation Bar Colors
    val navBarBackground: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.SecondaryBg
            isRichDarkTeal -> Color(0xFF00383C)
            else -> Color.White
        }

    val navPillSelectedBg: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.DeepBlue
            isRichDarkTeal -> RichMintTealPalette.LightMintCards
            else -> Color(0xFFCBE5DC).copy(alpha = 0.6f)
        }

    val navItemSelectedColor: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.SoftAqua
            isRichDarkTeal -> RichMintTealPalette.DeepTeal
            else -> Color(0xFF2E695F)
        }

    val navItemUnselectedColor: Color
        get() = when {
            isMidnightBlue -> MidnightBluePalette.SecondaryText
            isRichDarkTeal -> RichMintTealPalette.MintHighlight
            else -> Color(0xFF757575)
        }

    val successGreen: Color
        get() = if (isMidnightBlue) Color(0xFF34D399) else Color(0xFF1E7044)

    val warningAmber: Color
        get() = if (isMidnightBlue) Color(0xFFFBBF24) else Color(0xFFC76A00)

    val errorRed: Color
        get() = if (isMidnightBlue) Color(0xFFF87171) else Color(0xFFB71C1C)

    // Glassy Surface Design Tokens
    val glassyCardBackground: Brush
        get() = if (isMidnightBlue) {
            Brush.verticalGradient(
                colors = listOf(
                    MidnightBluePalette.ElevatedSurface.copy(alpha = 0.88f),
                    MidnightBluePalette.CardSurface.copy(alpha = 0.78f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.85f),
                    Color(0xFFDCF1EB).copy(alpha = 0.68f)
                )
            )
        }

    val glassyCardBorder: Brush
        get() = if (isMidnightBlue) {
            Brush.linearGradient(
                colors = listOf(
                    MidnightBluePalette.Cyan.copy(alpha = 0.65f),
                    MidnightBluePalette.ElectricBlue.copy(alpha = 0.45f),
                    MidnightBluePalette.SoftAqua.copy(alpha = 0.25f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    Color(0xFF72D8CB).copy(alpha = 0.70f),
                    Color.White.copy(alpha = 0.45f)
                )
            )
        }

    val glassyTileBackground: Brush
        get() = if (isMidnightBlue) {
            Brush.verticalGradient(
                colors = listOf(
                    MidnightBluePalette.ElevatedSurface.copy(alpha = 0.92f),
                    MidnightBluePalette.DeepBlue.copy(alpha = 0.78f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFFE8F6F2).copy(alpha = 0.80f)
                )
            )
        }

    val glassyTileBorder: Color
        get() = if (isMidnightBlue) MidnightBluePalette.Cyan.copy(alpha = 0.50f) else Color(0xFF72D8CB).copy(alpha = 0.60f)

    val glassyTextDark: Color
        get() = if (isMidnightBlue) MidnightBluePalette.PrimaryText else Color(0xFF0F3B36)

    val glassyTextMedium: Color
        get() = if (isMidnightBlue) MidnightBluePalette.SecondaryText else Color(0xFF1E524B)

    val glassyTextMuted: Color
        get() = if (isMidnightBlue) MidnightBluePalette.MutedText else Color(0xFF336860)

    val glassyInputContainerFocused: Color
        get() = if (isMidnightBlue) MidnightBluePalette.ElevatedSurface.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.90f)

    val glassyInputContainerUnfocused: Color
        get() = if (isMidnightBlue) MidnightBluePalette.CardSurface.copy(alpha = 0.86f) else Color.White.copy(alpha = 0.72f)

    val glassyCardSurfaceColor: Color
        get() = if (isMidnightBlue) MidnightBluePalette.CardSurface.copy(alpha = 0.86f) else Color(0xFFDCF1EB).copy(alpha = 0.72f)

    // Glassy Bottom Navigation Bar Tokens
    val glassyNavBarBackground: Brush
        get() = when {
            isMidnightBlue -> Brush.verticalGradient(
                colors = listOf(
                    MidnightBluePalette.ElevatedSurface.copy(alpha = 0.76f),
                    MidnightBluePalette.SecondaryBg.copy(alpha = 0.88f)
                )
            )
            isRichDarkTeal -> Brush.verticalGradient(
                colors = listOf(
                    RichMintTealPalette.DeepTeal.copy(alpha = 0.76f),
                    Color(0xFF002E32).copy(alpha = 0.88f)
                )
            )
            else -> Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.88f),
                    Color(0xFFF3F8F6).copy(alpha = 0.92f)
                )
            )
        }

    val glassyNavBarBorder: Brush
        get() = when {
            isMidnightBlue -> Brush.linearGradient(
                colors = listOf(
                    MidnightBluePalette.Cyan.copy(alpha = 0.60f),
                    MidnightBluePalette.ElectricBlue.copy(alpha = 0.35f),
                    MidnightBluePalette.SoftAqua.copy(alpha = 0.22f)
                )
            )
            isRichDarkTeal -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f),
                    RichMintTealPalette.Aqua.copy(alpha = 0.60f),
                    Color.White.copy(alpha = 0.25f)
                )
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color(0xFFD8E2DC),
                    Color(0xFFA9CFC5)
                )
            )
        }
}
