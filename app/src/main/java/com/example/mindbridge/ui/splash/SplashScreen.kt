package com.example.mindbridge.ui.splash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.RichMintTealPalette
import com.example.mindbridge.ui.welcome.MindBridgeMiniLogo

/**
 * Splash Screen composable displaying the centered glowing MindBridge AI logo
 * seamlessly integrated with the Deep Teal, Aqua Glow & Wave atmosphere.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(24.dp)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Centered glowing Logo Box matching theme aesthetic
            Surface(
                modifier = Modifier
                    .size(92.dp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(26.dp), spotColor = RichMintTealPalette.Aqua),
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, RichMintTealPalette.Aqua.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF003D42), Color(0xFF002224))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    MindBridgeMiniLogo(modifier = Modifier.size(46.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // App Name Title
            Text(
                text = "MindBridge AI",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle
            Text(
                text = "Helping memories stay connected.",
                color = RichMintTealPalette.MintHighlight,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        // Footer Support Text pinned to the bottom
        Text(
            text = "♡ A little support. Every day.",
            color = RichMintTealPalette.MintHighlight.copy(alpha = 0.85f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SplashScreenPreview() {
    MindbridgeTheme {
        SplashScreen()
    }
}
