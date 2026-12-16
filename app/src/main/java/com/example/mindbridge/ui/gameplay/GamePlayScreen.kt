package com.example.mindbridge.ui.gameplay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val GamePlayBackground get() = ThemeManager.appBackground
val GamePlayTealPrimary get() = ThemeManager.primaryColor
val GamePlayTextDark get() = ThemeManager.textDark
val GamePlayTextGray get() = ThemeManager.textMuted
val GamePlayMintBg get() = ThemeManager.cardMintBg
val GamePlayCardBlueBg get() = ThemeManager.cardBlueBg

@Composable
fun GamePlayScreen(
    viewModel: GamePlayViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            GamePlayBottomBar(selectedTab = 2)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back arrow and game title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                        Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = state.gameTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Score pill
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = GamePlayMintBg)
                ) {
                    Text(
                        text = "Score: ${state.score}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GamePlayTealPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Feedback Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.feedbackMessage,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeManager.glassyTextDark,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ==========================================
            // GAME 1: Match the Pictures
            // ==========================================
            if (state.gameId == "1") {
                val rows = state.cards.indices.chunked(2)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { rowIndices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowIndices.forEach { index ->
                                val isMatched = state.matchedPairs.contains(index)
                                val isSelected = state.selectedCardIndex == index
                                val cardContent = if (isMatched || isSelected || state.isGameOver) {
                                    state.cards[index]
                                } else {
                                    "❓"
                                }
                                val cardBg = when {
                                    isMatched -> GamePlayMintBg
                                    isSelected -> GamePlayCardBlueBg
                                    else -> Color.White
                                }

                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(100.dp)
                                        .clickable { viewModel.onCardClicked(index) },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = cardBg),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = cardContent, fontSize = 36.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // GAME 2: Remember the Objects
            // ==========================================
            else if (state.gameId == "2") {
                if (state.phase == RecallPhase.MEMORIZE) {
                    Card(
                        modifier = Modifier
                            .size(160.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ThemeManager.glassyCardBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = state.targetObjects.joinToString(" "), fontSize = 48.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Memorize this object...",
                        fontSize = 14.sp,
                        color = Color(0xFFB8F0E5)
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        state.objectOptions.forEach { option ->
                            Button(
                                onClick = { viewModel.onObjectSelected(option) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                            ) {
                                Text(text = option, fontSize = 32.sp)
                            }
                        }
                        if (state.recallResult != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.recallResult!!,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GamePlayTealPrimary
                            )
                        }
                    }
                }
            }

            // ==========================================
            // GAME 3: Complete the Pattern
            // ==========================================
            else if (state.gameId == "3") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground, RoundedCornerShape(16.dp))
                        .border(BorderStroke(1.2.dp, ThemeManager.glassyCardBorder), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.patternSequence.forEach { shape ->
                        Text(text = shape, fontSize = 32.sp, modifier = Modifier.padding(horizontal = 8.dp))
                    }
                    Text(text = " ➡️ ❓", fontSize = 28.sp, modifier = Modifier.padding(horizontal = 8.dp))
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.patternOptions.forEach { option ->
                        Button(
                            onClick = { viewModel.onPatternSelected(option) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text(text = option, fontSize = 28.sp)
                        }
                    }
                    if (state.patternResult != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.patternResult!!,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GamePlayTealPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            if (state.isGameOver) {
                Button(
                    onClick = { viewModel.restartGame() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GamePlayTealPrimary)
                ) {
                    Text(text = "Play Again", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            } else if (state.gameId == "1") {
                OutlinedButton(
                    onClick = { viewModel.restartGame() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, Color(0xFF72D8CB)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = ThemeManager.glassyInputContainerFocused)
                ) {
                    Text(text = "Restart Game", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun GamePlayBottomBar(selectedTab: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GamePlayBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0)
            GamePlayBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1)
            GamePlayBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2)
            GamePlayBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3)
        }
    }
}

@Composable
fun GamePlayBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) ThemeManager.navPillSelectedBg else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) GamePlayTealPrimary else GamePlayTextGray
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun GamePlayScreenPreview() {
    MindbridgeTheme {
        GamePlayScreen()
    }
}
