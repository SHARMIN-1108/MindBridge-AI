package com.example.mindbridge.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.mindbridge.ui.theme.MidnightBluePalette
import com.example.mindbridge.ui.theme.RichMintTealPalette
import com.example.mindbridge.ui.theme.ThemeManager

@Composable
fun MindBridgeBackground(
    modifier: Modifier = Modifier,
    showWaves: Boolean = true,
    showGlow: Boolean = true,
    showBotanicals: Boolean = true,
    forceMintTeal: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    if (!forceMintTeal && ThemeManager.isMidnightBlue) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MidnightBluePalette.Background,
                            MidnightBluePalette.SecondaryBg,
                            MidnightBluePalette.DeepBlue.copy(alpha = 0.72f),
                            MidnightBluePalette.Background
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                if (showGlow) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                MidnightBluePalette.ElectricBlue.copy(alpha = 0.20f),
                                MidnightBluePalette.Cyan.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.12f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(w * 0.88f, h * 0.12f)
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                MidnightBluePalette.Cyan.copy(alpha = 0.14f),
                                MidnightBluePalette.BlueGlow.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.12f, h * 0.86f),
                            radius = w * 0.65f
                        ),
                        radius = w * 0.65f,
                        center = Offset(w * 0.12f, h * 0.86f)
                    )
                }

                if (showWaves) {
                    val wave1 = Path().apply {
                        moveTo(0f, h * 0.77f)
                        cubicTo(w * 0.25f, h * 0.71f, w * 0.65f, h * 0.83f, w, h * 0.75f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = wave1, color = MidnightBluePalette.DeepBlue.copy(alpha = 0.32f))

                    val wave2 = Path().apply {
                        moveTo(0f, h * 0.84f)
                        cubicTo(w * 0.35f, h * 0.90f, w * 0.70f, h * 0.79f, w, h * 0.85f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = wave2, color = MidnightBluePalette.ElectricBlue.copy(alpha = 0.14f))

                    val wave3 = Path().apply {
                        moveTo(0f, h * 0.90f)
                        cubicTo(w * 0.30f, h * 0.86f, w * 0.62f, h * 0.94f, w, h * 0.89f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = wave3, color = MidnightBluePalette.Cyan.copy(alpha = 0.08f))
                }
            }
            content()
        }
        return
    }

    if (!forceMintTeal && !ThemeManager.isRichDarkTeal) {
        // Fallback to original plain background when original warm theme is selected
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ThemeManager.appBackground),
            content = content
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        RichMintTealPalette.DarkTeal,   // #003D42
                        RichMintTealPalette.DeepTeal,   // #004C4C
                        Color(0xFF002F31)               // Deepest base tone
                    )
                )
            )
    ) {
        // Canvas rendering organic flowing waves, aqua glows, and subtle botanical accents
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Subtle Aqua Glows
            if (showGlow) {
                // Top-right soft aqua aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RichMintTealPalette.Aqua.copy(alpha = 0.16f),
                            RichMintTealPalette.Teal.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.12f),
                        radius = w * 0.70f
                    ),
                    radius = w * 0.70f,
                    center = Offset(w * 0.90f, h * 0.12f)
                )

                // Bottom-left subtle mint glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RichMintTealPalette.MintHighlight.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.10f, h * 0.88f),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(w * 0.10f, h * 0.88f)
                )
            }

            // 2. Subtle Botanical Silhouettes
            if (showBotanicals) {
                drawBotanicalAccents(w, h)
            }

            // 3. Flowing Organic Wave Shapes along the Bottom/Edges
            if (showWaves) {
                drawFlowingWaves(w, h)
            }
        }

        // Render Screen Content on top of the atmosphere
        content()
    }
}

private fun DrawScope.drawFlowingWaves(w: Float, h: Float) {
    // Wave Layer 1: Deep Teal-Cyan Base Wave
    val wave1 = Path().apply {
        moveTo(0f, h * 0.76f)
        cubicTo(
            w * 0.25f, h * 0.70f,
            w * 0.65f, h * 0.82f,
            w, h * 0.74f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = wave1,
        color = RichMintTealPalette.Teal.copy(alpha = 0.30f)
    )

    // Wave Layer 2: Aqua Mid Wave
    val wave2 = Path().apply {
        moveTo(0f, h * 0.82f)
        cubicTo(
            w * 0.35f, h * 0.88f,
            w * 0.70f, h * 0.78f,
            w, h * 0.84f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = wave2,
        color = RichMintTealPalette.Aqua.copy(alpha = 0.20f)
    )

    // Wave Layer 3: Soft Mint Crest Wave
    val wave3 = Path().apply {
        moveTo(0f, h * 0.89f)
        cubicTo(
            w * 0.30f, h * 0.84f,
            w * 0.60f, h * 0.93f,
            w, h * 0.88f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = wave3,
        color = RichMintTealPalette.MintHighlight.copy(alpha = 0.14f)
    )
}

private fun DrawScope.drawBotanicalAccents(w: Float, h: Float) {
    val leafColor = RichMintTealPalette.Aqua.copy(alpha = 0.10f)

    // Elegant curved stem and leaves at top-left
    val leaf1 = Path().apply {
        moveTo(w * 0.05f, h * 0.03f)
        cubicTo(w * 0.14f, h * 0.02f, w * 0.18f, h * 0.06f, w * 0.12f, h * 0.09f)
        cubicTo(w * 0.06f, h * 0.08f, w * 0.03f, h * 0.05f, w * 0.05f, h * 0.03f)
        close()
    }
    drawPath(path = leaf1, color = leafColor)

    val leaf2 = Path().apply {
        moveTo(w * 0.10f, h * 0.08f)
        cubicTo(w * 0.20f, h * 0.07f, w * 0.22f, h * 0.12f, w * 0.15f, h * 0.14f)
        cubicTo(w * 0.09f, h * 0.13f, w * 0.08f, h * 0.10f, w * 0.10f, h * 0.08f)
        close()
    }
    drawPath(path = leaf2, color = leafColor)
}
