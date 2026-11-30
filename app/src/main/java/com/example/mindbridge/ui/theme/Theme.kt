package com.example.mindbridge.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.mindbridge.data.local.MindBridgePrefs

private val DarkColorScheme = darkColorScheme(
    primary = RichMintTealPalette.Teal,
    secondary = RichMintTealPalette.Aqua,
    tertiary = RichMintTealPalette.MintHighlight,
    background = RichMintTealPalette.DarkTeal,
    surface = RichMintTealPalette.DeepTeal,
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

private val RichDarkTealColorScheme = lightColorScheme(
    primary = RichMintTealPalette.Teal,                   // #008B83 - Primary action buttons
    onPrimary = Color.White,
    primaryContainer = RichMintTealPalette.LightMintCards, // #D1ECE6
    onPrimaryContainer = RichMintTealPalette.DarkTealText, // #244A46
    secondary = RichMintTealPalette.DeepTeal,             // #004C4C - Secondary actions
    onSecondary = Color.White,
    secondaryContainer = RichMintTealPalette.PaleMint,    // #E7F5F1
    onSecondaryContainer = RichMintTealPalette.DarkTealText,
    tertiary = RichMintTealPalette.Aqua,                  // #72D8CB
    onTertiary = RichMintTealPalette.DarkTealText,
    background = RichMintTealPalette.DarkTeal,            // #003D42 - Deep teal background
    onBackground = Color.White,                           // High contrast on dark background
    surface = RichMintTealPalette.LightMintCards,         // #D1ECE6 - Mint card surface
    onSurface = RichMintTealPalette.DarkTealText,         // #244A46 - High contrast dark teal text
    surfaceVariant = RichMintTealPalette.PaleMint,
    onSurfaceVariant = RichMintTealPalette.DarkTealText,
    outline = RichMintTealPalette.Aqua                    // #72D8CB - Aqua accent border
)

private val OriginalWarmTealColorScheme = lightColorScheme(
    primary = Color(0xFF2E695F),
    secondary = Color(0xFFCBE5DC),
    tertiary = Color(0xFFFFF5E4),
    background = Color(0xFFFAF6EE),
    surface = Color.White,
    onPrimary = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black
)

@Composable
fun MindbridgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        ThemeManager.isRichDarkTeal -> RichDarkTealColorScheme
        else -> OriginalWarmTealColorScheme
    }

    val textSizePref by MindBridgePrefs.textSizePreferenceFlow.collectAsState()

    val fontScale = when (textSizePref) {
        "Small" -> 0.85f
        "Normal" -> 1.0f
        "Large" -> 1.25f
        "Extra Large" -> 1.45f
        else -> 1.0f
    }

    val currentDensity = LocalDensity.current
    val customDensity = remember(currentDensity.density, fontScale) {
        Density(
            density = currentDensity.density,
            fontScale = fontScale
        )
    }

    CompositionLocalProvider(LocalDensity provides customDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
