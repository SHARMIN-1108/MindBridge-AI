package com.example.mindbridge.ui.companion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val CompanionBackground get() = ThemeManager.appBackground
val CompanionTealPrimary get() = ThemeManager.primaryColor
val CompanionTextDark get() = ThemeManager.textDark
val CompanionTextGray get() = ThemeManager.textMuted
val CompanionBubbleBg get() = ThemeManager.surfaceWhite
val CompanionAvatarBg get() = ThemeManager.cardMintBg

@Composable
fun CompanionScreen(
    viewModel: CompanionViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onConversationsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CompanionBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding() // Automatically adjusts layout when keyboard opens
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back arrow and "Your Companion" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                        Text(text = "←", fontSize = 20.sp, color = CompanionTextDark, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Your Companion",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CompanionTextDark
                    )
                }
                TextButton(onClick = onConversationsClick) {
                    Text(
                        text = "History 💬",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CompanionTealPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Center Avatar Profile
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(CompanionAvatarBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CompanionAvatarFace(modifier = Modifier.size(32.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Conversation Thread (LazyColumn with auto-scroll)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CompanionBubbleBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (msg.isUser) CompanionTealPrimary else CompanionAvatarBg)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    fontSize = 14.sp,
                                    color = if (msg.isUser) Color.White else CompanionTextDark
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Suggestion Prompt Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PromptCard(
                    title = "Tell me a memory",
                    icon = "🖼️",
                    onClick = { viewModel.sendPrompt("Tell me a memory") }
                )
                PromptCard(
                    title = "Help me with today",
                    icon = "📅",
                    onClick = { viewModel.sendPrompt("Help me with today") }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Chat Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.messageInput,
                    onValueChange = { viewModel.onMessageChanged(it) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CompanionTealPrimary,
                        unfocusedBorderColor = Color(0xFFD8E2DC),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    placeholder = {
                        Text(text = "Type a message...", fontSize = 14.sp, color = CompanionTextGray)
                    },
                    singleLine = true
                )

                Button(
                    onClick = { viewModel.sendMessage() },
                    modifier = Modifier
                        .height(52.dp)
                        .width(80.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CompanionTealPrimary)
                ) {
                    Text(
                        text = "Send",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Footer Note
            Text(
                text = "Your AI companion for everyday support.",
                fontSize = 11.sp,
                color = CompanionTextGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PromptCard(
    title: String,
    icon: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CompanionBubbleBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = icon, fontSize = 16.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CompanionTextDark
                )
            }
            Text(text = "›", fontSize = 16.sp, color = CompanionTextGray)
        }
    }
}

@Composable
fun CompanionAvatarFace(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leafPath = Path().apply {
            moveTo(w * 0.5f, h * 0.05f)
            cubicTo(w * 0.9f, h * 0.05f, w * 0.95f, h * 0.5f, w * 0.5f, h * 0.9f)
            cubicTo(w * 0.05f, h * 0.5f, w * 0.1f, h * 0.05f, w * 0.5f, h * 0.05f)
            close()
        }
        drawPath(path = leafPath, color = CompanionTealPrimary)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CompanionScreenPreview() {
    MindbridgeTheme {
        CompanionScreen()
    }
}
