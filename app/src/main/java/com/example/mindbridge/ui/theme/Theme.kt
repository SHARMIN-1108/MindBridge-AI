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
    primary = RichMintTealPalette.MintCardSurface,
    secondary = RichMintTealPalette.RichTeal,
    tertiary = RichMintTealPalette.SoftPeach,
    background = Color(0xFF142422),
    surface = Color(0xFF1E3330),
    onPrimary = Color.Black,
    onBackground = RichMintTealPalette.LightMintBg,
    onSurface = RichMintTealPalette.LightMintBg
)

private val RichDarkTealColorScheme = lightColorScheme(
    primary = RichMintTealPalette.DeepTeal,               // #176B65 - Darker, richer teal buttons
    onPrimary = Color.White,
    primaryContainer = RichMintTealPalette.MintCardSurface, // #BFDCD5
    onPrimaryContainer = RichMintTealPalette.DarkTealText, // #244A46
    secondary = RichMintTealPalette.RichTeal,             // #27847B - Secondary actions
    onSecondary = Color.White,
    secondaryContainer = RichMintTealPalette.SoftMint,     // #DDECE8
    onSecondaryContainer = RichMintTealPalette.DarkTealText,
    tertiary = RichMintTealPalette.SoftPeach,
    onTertiary = RichMintTealPalette.DarkTealText,
    background = RichMintTealPalette.LightMintBg,         // #EAF3F0 - Deeper, noticeable light mint background
    onBackground = RichMintTealPalette.DarkTealText,      // #244A46 - High contrast dark teal text
    surface = Color.White,
    onSurface = RichMintTealPalette.DarkTealText,
    surfaceVariant = RichMintTealPalette.SoftMint,
    onSurfaceVariant = RichMintTealPalette.DarkTealText,
    outline = RichMintTealPalette.MutedMintAccent         // #A9CFC5 - Muted mint accent border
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
