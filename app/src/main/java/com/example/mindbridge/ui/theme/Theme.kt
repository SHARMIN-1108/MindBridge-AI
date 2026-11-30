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
    primary = DreamyLavenderPalette.MistyLavender,
    secondary = DreamyLavenderPalette.DustyViolet,
    tertiary = DreamyLavenderPalette.RoseMist,
    background = Color(0xFF1E1926),
    surface = Color(0xFF282233),
    onPrimary = Color.Black,
    onBackground = Color(0xFFF9F6FB),
    onSurface = Color(0xFFF9F6FB)
)

private val DreamyLavenderColorScheme = lightColorScheme(
    primary = DreamyLavenderPalette.PrimaryBrand,
    onPrimary = Color.White,
    primaryContainer = DreamyLavenderPalette.MistyLavender,
    onPrimaryContainer = DreamyLavenderPalette.DeepPlum,
    secondary = DreamyLavenderPalette.DustyViolet,
    onSecondary = Color.White,
    tertiary = DreamyLavenderPalette.WarmPeach,
    background = DreamyLavenderPalette.AppBackground,
    onBackground = DreamyLavenderPalette.TextPrimary,
    surface = Color.White,
    onSurface = DreamyLavenderPalette.TextPrimary,
    outline = DreamyLavenderPalette.BorderSubtle
)

private val OriginalTealColorScheme = lightColorScheme(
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
        ThemeManager.isLavender -> DreamyLavenderColorScheme
        else -> OriginalTealColorScheme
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
