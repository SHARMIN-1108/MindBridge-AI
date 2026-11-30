package com.example.mindbridge.ui.companion

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.ThemeManager

// Design Tokens for Deep Teal • Aqua Glow • Mint Surface
private val DeepTealBg = Color(0xFF003D42)
private val DeepTealCard = Color(0xFF002F31)
private val TealGlow = Color(0xFF008B83)
private val AquaMint = Color(0xFF72D8CB)
private val MintHighlight = Color(0xFFB8F0E5)
private val SoftMintCard = Color(0xFFD1ECE6)
private val PaleMintCard = Color(0xFFE7F5F1)
private val DarkTealText = Color(0xFF244A46)
private val TextWhite = Color(0xFFFFFFFF)

@Composable
fun CompanionScreen(
    viewModel: CompanionViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onConversationsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showChatDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Navigation & Greeting
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Text(
                        text = "←",
                        fontSize = 22.sp,
                        color = TextWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onConversationsClick,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = TealGlow.copy(alpha = 0.35f),
                        contentColor = MintHighlight
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "History 💬",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Greeting Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "MindBridge AI",
                    fontSize = 13.sp,
                    color = AquaMint,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Good morning, ${state.userName} 🌷",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "I'm happy to spend some time with you today.",
                    fontSize = 14.sp,
                    color = MintHighlight.copy(alpha = 0.90f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Center Glowing Avatar Card
            CompanionAvatarHeroCard(
                visualState = state.visualState,
                isSpeaking = state.isSpeaking,
                isListening = state.isListening,
                onAvatarClick = { viewModel.toggleListening() }
            )

            // Spoken Response Banner (with Stop button)
            if (state.isSpeaking) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = TealGlow.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🔊", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Speaking...",
                                fontSize = 13.sp,
                                color = TextWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = { viewModel.stopSpeaking() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(text = "Stop ⏹️", fontSize = 12.sp, color = AquaMint, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Emotional Check-in: "Let's talk 💬 / How are you feeling today?"
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Let's talk 💬",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkTealText
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "How are you feeling today?",
                        fontSize = 13.sp,
                        color = DarkTealText.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.emotionalOptions) { option ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.sendPrompt(option.prompt)
                                        showChatDialog = true
                                    },
                                color = PaleMintCard,
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = option.emoji, fontSize = 16.sp)
                                    Text(
                                        text = option.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DarkTealText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Two Prominent Action Buttons: "Talk to me" and "Chat with me"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Talk to me (Voice Mode)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.toggleListening() },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.isListening) TealGlow else PaleMintCard
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = if (state.isListening) "🎙️" else "🎙️", fontSize = 26.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.isListening) "Listening..." else "Talk to me",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isListening) TextWhite else DarkTealText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (state.isListening) "Tap to pause" else "Voice conversation",
                            fontSize = 11.sp,
                            color = if (state.isListening) MintHighlight else DarkTealText.copy(alpha = 0.75f)
                        )
                    }
                }

                // Chat with me (Type a message)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showChatDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PaleMintCard),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "💬", fontSize = 26.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Chat with me",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkTealText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Type a message",
                            fontSize = 11.sp,
                            color = DarkTealText.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // "What would you like to do?" Section
            Text(
                text = "What would you like to do?",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4 Friendly Action Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompanionOptionCard(
                        icon = "🌻",
                        title = "Talk about my day",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.sendPrompt("Let's talk about how my day is going!")
                            showChatDialog = true
                        }
                    )
                    CompanionOptionCard(
                        icon = "🧠",
                        title = "Help me remember",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.sendPrompt("Can you share one of my favorite memories or help me remember?")
                            showChatDialog = true
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompanionOptionCard(
                        icon = "🤗",
                        title = "I feel lonely",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.sendPrompt("I am feeling a little lonely right now.")
                            showChatDialog = true
                        }
                    )
                    CompanionOptionCard(
                        icon = "✨",
                        title = "Tell me something fun",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.sendPrompt("Can you tell me a peaceful story or fun trivia?")
                            showChatDialog = true
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Dedicated Interactive Chat Thread Dialog
        if (showChatDialog) {
            CompanionChatDialog(
                messages = state.messages,
                input = state.messageInput,
                onInputChange = { viewModel.onMessageChanged(it) },
                onSend = { viewModel.sendMessage() },
                onDismiss = { showChatDialog = false }
            )
        }
    }
}

/**
 * Avatar Hero Card:
 * Renders the deep teal container with aqua glowing border, centered glowing avatar, and companion state.
 */
@Composable
fun CompanionAvatarHeroCard(
    visualState: CompanionVisualState,
    isSpeaking: Boolean,
    isListening: Boolean,
    onAvatarClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.5.dp, AquaMint.copy(alpha = 0.40f), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = DeepTealCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cute Animated Glowing Companion Avatar
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .clickable(onClick = onAvatarClick),
                contentAlignment = Alignment.Center
            ) {
                CuteCompanionAvatar(
                    visualState = visualState,
                    isSpeaking = isSpeaking,
                    isListening = isListening,
                    modifier = Modifier.size(110.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Your companion",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )

            Spacer(modifier = Modifier.height(4.dp))

            val statusText = when {
                isListening -> "Listening to your voice..."
                isSpeaking -> "Speaking to you..."
                visualState == CompanionVisualState.THINKING -> "Thinking warmly..."
                else -> "I'm listening whenever you're ready."
            }

            Text(
                text = statusText,
                fontSize = 13.sp,
                color = MintHighlight.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Custom Jetpack Compose Canvas implementation of the adorable glowing companion avatar.
 * Iridescent sphere with gentle breathing aura, sparkling eyes, sweet curved smile, and rosy blush.
 */
@Composable
fun CuteCompanionAvatar(
    visualState: CompanionVisualState,
    isSpeaking: Boolean,
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_anim")

    // Breathing pulse
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // Halo glow pulse
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo"
    )

    // Speaking mouth reaction
    val mouthHeight by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = if (isSpeaking) 10f else 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(240, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mouth"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f - 10f) * breathScale

        // 1. Exterior Ambient Aqua Glow Aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AquaMint.copy(alpha = if (isListening) haloAlpha else 0.35f),
                    TealGlow.copy(alpha = 0.15f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.35f
            ),
            radius = radius * 1.35f,
            center = center
        )

        // 2. Iridescent Orb Body (Aqua / Mint / Sky / Soft Peach gradient)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE8F8F5), // Bright highlight center
                    AquaMint,          // Aqua core
                    Color(0xFF88C9DF), // Soft sky blue
                    Color(0xFFB39DDB).copy(alpha = 0.40f) // Subtle iridescent edge
                ),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.15f
            ),
            radius = radius,
            center = center
        )

        // 3. Glowing Glass Rim Highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = radius - 1.5f,
            center = center,
            style = Stroke(width = 2.5f)
        )

        // 4. Specular White Highlights (Top-left shine reflection)
        drawCircle(
            color = Color.White.copy(alpha = 0.70f),
            radius = radius * 0.18f,
            center = Offset(center.x - radius * 0.38f, center.y - radius * 0.38f)
        )

        // 5. Cute Blushing Cheeks (Rosy peach / pink glow)
        val cheekRadius = radius * 0.17f
        val cheekY = center.y + radius * 0.14f
        val cheekOffset = radius * 0.46f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF9AA2).copy(alpha = 0.55f), Color.Transparent),
                center = Offset(center.x - cheekOffset, cheekY),
                radius = cheekRadius
            ),
            radius = cheekRadius,
            center = Offset(center.x - cheekOffset, cheekY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF9AA2).copy(alpha = 0.55f), Color.Transparent),
                center = Offset(center.x + cheekOffset, cheekY),
                radius = cheekRadius
            ),
            radius = cheekRadius,
            center = Offset(center.x + cheekOffset, cheekY)
        )

        // 6. Sparkling Cute Eyes with Glint Reflections
        val eyeRadius = radius * 0.12f
        val eyeY = center.y + radius * 0.02f
        val eyeOffset = radius * 0.30f

        // Left Eye
        drawCircle(
            color = Color(0xFF13222B),
            radius = eyeRadius,
            center = Offset(center.x - eyeOffset, eyeY)
        )
        // Left Eye White Glint
        drawCircle(
            color = Color.White,
            radius = eyeRadius * 0.36f,
            center = Offset(center.x - eyeOffset - eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f)
        )

        // Right Eye
        drawCircle(
            color = Color(0xFF13222B),
            radius = eyeRadius,
            center = Offset(center.x + eyeOffset, eyeY)
        )
        // Right Eye White Glint
        drawCircle(
            color = Color.White,
            radius = eyeRadius * 0.36f,
            center = Offset(center.x + eyeOffset - eyeRadius * 0.28f, eyeY - eyeRadius * 0.28f)
        )

        // 7. Happy Curved Smile (• ‿ •)
        val mouthPath = Path().apply {
            moveTo(center.x - radius * 0.16f, center.y + radius * 0.18f)
            quadraticTo(
                center.x,
                center.y + radius * 0.18f + mouthHeight,
                center.x + radius * 0.16f,
                center.y + radius * 0.18f
            )
        }
        drawPath(
            path = mouthPath,
            color = Color(0xFF13222B),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CompanionOptionCard(
    icon: String,
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SoftMintCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = icon, fontSize = 18.sp)
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DarkTealText,
                lineHeight = 16.sp
            )
        }
    }
}

/**
 * Full interactive chat thread dialog:
 * Keeps conversation accessible, scrolls to bottom, and persists all messages to MySQL backend.
 */
@Composable
fun CompanionChatDialog(
    messages: List<ChatMessage>,
    input: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            color = DeepTealCard,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "💬", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AI Companion Chat",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Text(text = "✕", fontSize = 18.sp, color = AquaMint, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = AquaMint.copy(alpha = 0.25f), thickness = 1.dp)

                Spacer(modifier = Modifier.height(10.dp))

                // Chat Messages Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (msg.isUser) TealGlow else SoftMintCard)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .widthIn(max = 260.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    fontSize = 14.sp,
                                    color = if (msg.isUser) TextWhite else DarkTealText,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Message Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = onInputChange,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AquaMint,
                            unfocusedBorderColor = AquaMint.copy(alpha = 0.40f),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = DarkTealText,
                            unfocusedTextColor = DarkTealText
                        ),
                        placeholder = {
                            Text(text = "Type a message...", fontSize = 13.sp, color = Color.Gray)
                        },
                        singleLine = true
                    )

                    Button(
                        onClick = onSend,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealGlow),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(text = "Send", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                    }
                }
            }
        }
    }
}
