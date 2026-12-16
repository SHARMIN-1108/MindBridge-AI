package com.example.mindbridge.ui.companion

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.data.local.LocalModelManager
import com.example.mindbridge.data.local.ModelStatus
import com.example.mindbridge.ui.theme.MidnightBluePalette
import com.example.mindbridge.ui.theme.ThemeManager

// Theme-aware tokens for AI Companion screen (Midnight Blue / Original Mint)
private val DeepTealBg get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.Background else Color(0xFF003D42)
private val DeepTealCard get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.CardSurface else Color(0xFF002F31)
private val TealGlow get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElectricBlue else Color(0xFF008B83)
private val AquaMint get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.Cyan else Color(0xFF72D8CB)
private val MintHighlight get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.SoftAqua else Color(0xFFB8F0E5)
private val SoftMintCard get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElevatedSurface else Color(0xFFD8EFE9)
private val PaleMintCard get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.CardSurface else Color(0xFFEAF6F3)
private val DarkTealText get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.PrimaryText else Color(0xFF174A45)
private val DarkTealMuted get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.SecondaryText else Color(0xFF2E5E58)
private val TextWhite get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.PrimaryText else Color(0xFFFFFFFF)
private val AvatarOriginalAqua = Color(0xFF72D8CB)

@Composable
fun CompanionScreen(
    viewModel: CompanionViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onConversationsClick: () -> Unit = {},
    onNavigateToSchedule: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    onNavigateToMedications: () -> Unit = {},
    onNavigateToMemory: () -> Unit = {},
    onNavigateToAlbum: () -> Unit = {},
    onNavigateToSupport: () -> Unit = {},
    onNavigateToGames: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showChatDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLiveRemindersOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val handleSuggestedAction: (CompanionFeatureAction) -> Unit = { action ->
        when (action.type) {
            CompanionActionType.COMPLETE_ROUTINE ->
                action.targetId?.let { viewModel.completeRoutine(it) } ?: onNavigateToSchedule()
            CompanionActionType.OPEN_SCHEDULE -> onNavigateToSchedule()
            CompanionActionType.ACKNOWLEDGE_REMINDER ->
                action.targetId?.let { viewModel.acknowledgeReminder(it) } ?: onNavigateToReminders()
            CompanionActionType.COMPLETE_REMINDER ->
                viewModel.requestReminderCompletion(action.targetId)
            CompanionActionType.OPEN_REMINDERS -> onNavigateToReminders()
            CompanionActionType.OPEN_MEDICATIONS -> onNavigateToMedications()
            CompanionActionType.OPEN_MEMORY -> onNavigateToMemory()
            CompanionActionType.OPEN_ALBUM -> onNavigateToAlbum()
            CompanionActionType.OPEN_SUPPORT -> onNavigateToSupport()
            CompanionActionType.OPEN_GAMES -> onNavigateToGames()
            CompanionActionType.CALL_CAREGIVER -> {
                val phone = state.caregiverPhone.trim()
                if (phone.isNotEmpty()) {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                } else {
                    viewModel.notifyCaregiver()
                }
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        }
    }

    val onTalkToMeClick: () -> Unit = {
        if (state.isListening) {
            viewModel.stopListening()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                viewModel.startListening()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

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
                    text = "${com.example.mindbridge.utils.GreetingUtils.getTimeBasedGreeting()}, ${state.userName} 🌷",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Would you like to talk, hear something cheerful, or look at what you have planned for today?",
                    fontSize = 14.sp,
                    color = MintHighlight.copy(alpha = 0.92f),
                    lineHeight = 19.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Center Glowing Avatar Card
            CompanionAvatarHeroCard(
                visualState = state.visualState,
                isSpeaking = state.isSpeaking,
                isListening = state.isListening,
                rmsLevel = state.rmsLevel,
                onAvatarClick = onTalkToMeClick
            )

            // Clear Listening Feedback Card
            if (state.isListening) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = TealGlow.copy(alpha = 0.50f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AquaMint.copy(alpha = 0.85f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🎤", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.listeningStatus,
                                    fontSize = 14.sp,
                                    color = TextWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = { viewModel.stopListening() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Stop",
                                    fontSize = 13.sp,
                                    color = AquaMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (state.liveTranscript.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "\"${state.liveTranscript}\"",
                                fontSize = 15.sp,
                                color = MintHighlight,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Error State Banner with Retry Button
            if (state.visualState == CompanionVisualState.ERROR && !state.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4A2535)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF3C0DD).copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.errorMessage!!,
                            fontSize = 14.sp,
                            color = TextWhite,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onTalkToMeClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AquaMint,
                                contentColor = DarkTealText
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("Retry 🎤", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Spoken Response Card (with easy Stop Speaking / Replay controls)
            if (state.isSpeaking || state.latestReplyText.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.isSpeaking) TealGlow.copy(alpha = 0.55f) else DeepTealCard.copy(alpha = 0.85f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (state.isSpeaking) Color(0xFFF3C0DD).copy(alpha = 0.85f) else AquaMint.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = if (state.isSpeaking) "🔊" else "💬", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.isSpeaking) "Speaking to you..." else "Companion said",
                                    fontSize = 13.sp,
                                    color = MintHighlight,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (state.isSpeaking) {
                                Button(
                                    onClick = { viewModel.stopSpeaking() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFE4EC),
                                        contentColor = DarkTealText
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Stop Speaking ⏹️",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                TextButton(
                                    onClick = { viewModel.replayLatestReply() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Replay 🔊",
                                        fontSize = 12.sp,
                                        color = AquaMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (state.latestReplyText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val formattedLatest = remember(state.latestReplyText) {
                                CompanionMarkdownFormatter.toAnnotatedString(state.latestReplyText)
                            }
                            Text(
                                text = formattedLatest,
                                fontSize = 14.sp,
                                color = TextWhite,
                                lineHeight = 20.sp
                            )
                        }
                        state.suggestedAction?.let { action ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { handleSuggestedAction(action) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AquaMint,
                                    contentColor = DarkTealText
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = action.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (state.secondaryActions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.secondaryActions) { secAction ->
                                    OutlinedButton(
                                        onClick = { handleSuggestedAction(secAction) },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, AquaMint.copy(alpha = 0.85f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = secAction.label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Conversation Controls Bar: Repeat, Pause Voice, Stop, Clear Chat, Exit
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ConversationControlPill(
                        label = "🔁 Repeat",
                        onClick = { viewModel.replayLatestReply() }
                    )
                }
                item {
                    ConversationControlPill(
                        label = if (state.isVoicePaused) "🔊 Resume Voice" else "⏸️ Pause Voice",
                        isActive = state.isVoicePaused,
                        onClick = { viewModel.toggleVoicePaused() }
                    )
                }
                item {
                    ConversationControlPill(
                        label = "⏹️ Stop",
                        isActive = state.isSpeaking || state.isListening || state.isGenerating,
                        onClick = {
                            viewModel.stopSpeaking()
                            viewModel.stopListening()
                        }
                    )
                }
                item {
                    ConversationControlPill(
                        label = "🗑️ Clear Chat",
                        onClick = { viewModel.clearChat() }
                    )
                }
                if (state.modelState.status == ModelStatus.READY) {
                    item {
                        ConversationControlPill(
                            label = "🧠 Delete AI Model",
                            onClick = { viewModel.deleteLocalModel() }
                        )
                    }
                }
                item {
                    ConversationControlPill(
                        label = "🚪 Exit",
                        onClick = {
                            viewModel.stopSpeaking()
                            viewModel.stopListening()
                            onBackClick()
                        }
                    )
                }
            }

            // Mobile Data Warning Dialog before large ~1.49 GB model download
            if (state.modelState.needsMobileDataConfirmation) {
                AlertDialog(
                    onDismissRequest = { viewModel.dismissMobileDataWarning() },
                    title = {
                        Text(
                            text = "Large Download on Mobile Data",
                            fontWeight = FontWeight.Bold,
                            color = DarkTealText
                        )
                    },
                    text = {
                        Text(
                            text = "The offline AI model (${LocalModelManager.MODEL_NAME}) is ~1.49 GB. Wi-Fi is recommended to avoid mobile data charges. Would you like to download now anyway?",
                            color = DarkTealMuted
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.downloadLocalModel(allowMobileData = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = TealGlow)
                        ) {
                            Text("Download Anyway", color = TextWhite)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.dismissMobileDataWarning() }) {
                            Text("Wait for Wi-Fi", color = DarkTealText)
                        }
                    },
                    containerColor = SoftMintCard
                )
            }

            // Offline AI Model Setup Card (shown only until model is downloaded & verified)
            if (state.modelState.status != ModelStatus.READY) {
                Spacer(modifier = Modifier.height(12.dp))
                val mState = state.modelState
                val availGb = String.format("%.2f", mState.availableStorageBytes / (1024.0 * 1024.0 * 1024.0))
                val downloadedMb = mState.downloadedBytes / (1024L * 1024L)
                val totalMb = mState.totalBytes / (1024L * 1024L)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepTealCard.copy(alpha = 0.92f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AquaMint.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "🧠 Offline AI Setup (${LocalModelManager.MODEL_NAME})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (mState.status) {
                                ModelStatus.DOWNLOADING -> "Downloading model ($downloadedMb MB / $totalMb MB) • ${(mState.progress * 100).toInt()}%"
                                ModelStatus.VERIFYING -> "Verifying model integrity (SHA-256)..."
                                ModelStatus.ERROR -> mState.errorMessage ?: "Download failed. Please retry."
                                else -> "Download the ~1.49 GB model once (no login or API key needed) to enable genuine offline AI chat. Free space: $availGb GB."
                            },
                            fontSize = 12.sp,
                            color = if (mState.status == ModelStatus.ERROR) Color(0xFFF3C0DD) else MintHighlight,
                            lineHeight = 17.sp
                        )
                        if (mState.status == ModelStatus.DOWNLOADING || mState.status == ModelStatus.VERIFYING) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { mState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = AquaMint,
                                trackColor = DeepTealBg
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            when (mState.status) {
                                ModelStatus.DOWNLOADING -> {
                                    OutlinedButton(
                                        onClick = { viewModel.cancelModelDownload() },
                                        shape = RoundedCornerShape(12.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, AquaMint),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                                    ) {
                                        Text("Pause / Cancel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                ModelStatus.VERIFYING -> {
                                    Text("Please wait...", fontSize = 12.sp, color = AquaMint)
                                }
                                else -> {
                                    Button(
                                        onClick = { viewModel.downloadLocalModel(allowMobileData = false) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AquaMint,
                                            contentColor = DarkTealText
                                        )
                                    ) {
                                        Text(
                                            text = if (mState.status == ModelStatus.ERROR) "Retry Download" else "Download AI Model (~1.49 GB)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Gentle Calming & Caregiver Support Banner (appears when patient feels sad, lonely, worried, or confused)
            if (state.showCaregiverHelpBanner) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TealGlow.copy(alpha = 0.58f)),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFF3C0DD).copy(alpha = 0.85f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "💛 Gentle Support",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You're safe, and there's no rush. Take a slow breath or reach ${state.caregiverName} anytime.",
                            fontSize = 13.sp,
                            color = MintHighlight,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.sendPrompt("Can you guide me through a slow calm breath?") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AquaMint),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                            ) {
                                Text("🌿 Calm Breath", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    val phone = state.caregiverPhone.trim()
                                    if (phone.isNotEmpty()) {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                        context.startActivity(dialIntent)
                                    } else {
                                        viewModel.sendPrompt("I would like to reach my caregiver.")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AquaMint,
                                    contentColor = DarkTealText
                                )
                            ) {
                                Text("📞 Call ${state.caregiverName}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Interactive Trivia Card (when active)
            state.activeTrivia?.let { trivia ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, AquaMint)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🧩 Trivia Question",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkTealText
                            )
                            TextButton(onClick = { viewModel.dismissTrivia() }) {
                                Text("Close", fontSize = 12.sp, color = DarkTealMuted)
                            }
                        }
                        Text(
                            text = trivia.question,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkTealText,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Hint: ${trivia.hint}",
                            fontSize = 13.sp,
                            color = DarkTealMuted
                        )
                        if (state.isTriviaAnswerRevealed) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Answer: ${trivia.answer}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealGlow
                            )
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.revealTriviaAnswer() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealGlow)
                            ) {
                                Text("Show Answer", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Emotional Check-in: "Let's talk 💭 / How are you feeling today?" with large, easy-to-tap choices or voice
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Let's talk 💭",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkTealText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "How are you feeling today?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DarkTealMuted
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Large, easy-to-tap 2-column emotional choices
                    val rows = state.emotionalOptions.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowOptions.forEach { option ->
                                    val isSelected = state.selectedEmotion == option.label
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 58.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { viewModel.selectEmotion(option) },
                                        color = if (isSelected) TealGlow else PaleMintCard,
                                        shadowElevation = 2.dp,
                                        border = androidx.compose.foundation.BorderStroke(
                                            if (isSelected) 2.dp else 1.dp,
                                            if (isSelected) AquaMint else MintHighlight.copy(alpha = 0.65f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(text = option.emoji, fontSize = 22.sp)
                                            Text(
                                                text = option.label,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) TextWhite else DarkTealText,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                                if (rowOptions.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Easy voice answer button for the check-in
                    Button(
                        onClick = onTalkToMeClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isListening) TealGlow else DeepTealBg,
                            contentColor = TextWhite
                        )
                    ) {
                        Text(
                            text = if (state.isListening) "🎤 Listening... Tap to stop" else "🎤 Answer with your voice",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Two Prominent Action Buttons: "Talk to me" and "Chat with me" matching Image 2
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Talk to me (Voice Mode) with pulsing microphone when listening
                val micPulseTransition = rememberInfiniteTransition(label = "mic_pulse")
                val micScale by micPulseTransition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = if (state.isListening) 1.24f else 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "mic_scale"
                )
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onTalkToMeClick() },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.isListening) TealGlow else SoftMintCard
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (state.isListening) AquaMint else MintHighlight.copy(alpha = 0.70f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🎤",
                            fontSize = 26.sp,
                            modifier = Modifier.graphicsLayer(
                                scaleX = micScale,
                                scaleY = micScale
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.isListening) "I'm listening…" else "Talk to me",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isListening) TextWhite else DarkTealText
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = when {
                                state.isListening -> "Tap to pause"
                                state.visualState == CompanionVisualState.FINISHED -> "Talk more"
                                else -> "Tap to talk"
                            },
                            fontSize = 12.sp,
                            color = if (state.isListening) MintHighlight else DarkTealMuted
                        )
                    }
                }

                // Chat with me (Type a message)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showChatDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.70f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "💭", fontSize = 26.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Chat with me",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkTealText
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Type a message",
                            fontSize = 12.sp,
                            color = DarkTealMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // On-Device TFLite Mood Support Cue (separate from manual mood check-in buttons)
            val moodTip = state.detectedEmotionTip
            val moodLabel = state.detectedEmotionLabel
            var moodCueCaregiverDialog by remember {
                mutableStateOf<com.example.mindbridge.data.local.ReachCaregiverResolution?>(null)
            }
            if (com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier.shouldShowMoodCueReachCaregiver(moodLabel)) {
                val pct = (state.detectedEmotionConfidence * 100).toInt().coerceIn(0, 100)
                val displayTip = moodTip?.takeIf { it.isNotBlank() }
                    ?: "MindBridge is here to listen and support you at your own pace."
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.70f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "On-Device Mood Cue (Auto-Detected) • ${moodLabel!!.replaceFirstChar { it.uppercase() }} ($pct%)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkTealText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = displayTip,
                            fontSize = 14.sp,
                            color = DarkTealMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                moodCueCaregiverDialog = com.example.mindbridge.data.local.OnDeviceEmotionTfliteClassifier
                                    .resolveReachCaregiverAction(
                                        caregiverName = state.caregiverName,
                                        caregiverPhone = state.caregiverPhone,
                                        isCaregiverRole = com.example.mindbridge.data.local.MindBridgePrefs.isCaregiverRole()
                                    )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealGlow,
                                contentColor = TextWhite
                            )
                        ) {
                            Text(
                                text = "📞 Reach Caregiver",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            moodCueCaregiverDialog?.let { resolution ->
                when (resolution) {
                    is com.example.mindbridge.data.local.ReachCaregiverResolution.ReadyToCall -> {
                        AlertDialog(
                            onDismissRequest = { moodCueCaregiverDialog = null },
                            containerColor = DeepTealCard,
                            titleContentColor = TextWhite,
                            textContentColor = MintHighlight,
                            title = { Text("Call ${resolution.caregiverName}?", fontWeight = FontWeight.Bold) },
                            text = {
                                Text("Open your phone dialer to call ${resolution.caregiverName} (${resolution.phoneNumber})?")
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        moodCueCaregiverDialog = null
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${resolution.phoneNumber}"))
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AquaMint,
                                        contentColor = DarkTealText
                                    )
                                ) {
                                    Text("Call ${resolution.caregiverName}", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (!com.example.mindbridge.data.local.MindBridgePrefs.isCaregiverRole()) {
                                        TextButton(
                                            onClick = {
                                                moodCueCaregiverDialog = null
                                                viewModel.notifyCaregiver()
                                            }
                                        ) {
                                            Text("Notify", color = AquaMint)
                                        }
                                    }
                                    TextButton(onClick = { moodCueCaregiverDialog = null }) {
                                        Text("Cancel", color = TextWhite)
                                    }
                                }
                            }
                        )
                    }
                    is com.example.mindbridge.data.local.ReachCaregiverResolution.MissingContact -> {
                        AlertDialog(
                            onDismissRequest = { moodCueCaregiverDialog = null },
                            containerColor = DeepTealCard,
                            titleContentColor = TextWhite,
                            textContentColor = MintHighlight,
                            title = { Text(resolution.title, fontWeight = FontWeight.Bold) },
                            text = { Text(resolution.guidanceMessage) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        moodCueCaregiverDialog = null
                                        onNavigateToSupport()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AquaMint,
                                        contentColor = DarkTealText
                                    )
                                ) {
                                    Text("Open Help & Support", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (resolution.canNotifyCaregiver) {
                                        TextButton(
                                            onClick = {
                                                moodCueCaregiverDialog = null
                                                viewModel.notifyCaregiver()
                                            }
                                        ) {
                                            Text("Notify Caregiver", color = AquaMint)
                                        }
                                    }
                                    TextButton(onClick = { moodCueCaregiverDialog = null }) {
                                        Text("Close", color = TextWhite)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Backend Python AI Recommendations Section (synced via PHP without altering local Qwen/reminder logic)
            if (state.aiRecommendations.isNotEmpty()) {
                Text(
                    text = "AI Suggestions 💡",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.aiRecommendations, key = { it.id.ifBlank { it.title } }) { rec ->
                        Card(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { viewModel.sendPrompt(rec.prompt) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.70f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = rec.icon.ifBlank { "💡" }, fontSize = 20.sp)
                                    if (rec.category.isNotBlank()) {
                                        Text(
                                            text = rec.category,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DarkTealMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = rec.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTealText,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = rec.subtitle,
                                    fontSize = 12.sp,
                                    color = DarkTealMuted,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Personalized Conversations Section (based on shared family, memories, music, hobbies, daily activities)
            if (state.personalizedTopics.isNotEmpty()) {
                Text(
                    text = "Suggested for you ✨",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.personalizedTopics) { topic ->
                        Card(
                            modifier = Modifier
                                .width(205.dp)
                                .clickable { viewModel.sendPrompt(topic.prompt) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SoftMintCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.70f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Text(text = topic.icon, fontSize = 22.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = topic.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTealText,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = topic.subtitle,
                                    fontSize = 12.sp,
                                    color = DarkTealMuted,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // "What would you like to do?" Section matching Image 2
            Text(
                text = "What would you like to do?",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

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
                        icon = "😊",
                        title = "I feel lonely",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.sendPrompt("I am feeling a little lonely right now.") }
                    )
                    CompanionOptionCard(
                        icon = "📅",
                        title = "Today's schedule",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.sendPrompt("What is my daily routine and schedule today?") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompanionOptionCard(
                        icon = "💊",
                        title = "My medications",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.sendPrompt("What medications do I have scheduled?") }
                    )
                    CompanionOptionCard(
                        icon = "🗓️",
                        title = "Appointments",
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.sendPrompt("Do I have any upcoming appointments or reminders?") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Fun Activities: Trivia, Word Games, Stories, Conversation Topics
            Text(
                text = "Fun activities ✨",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.funActivityPrompts) { activity ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.sendPrompt(activity.prompt) },
                        color = SoftMintCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.70f)),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = activity.icon, fontSize = 18.sp)
                            Text(
                                text = activity.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkTealText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Caregiver Connection Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (state.showCaregiverHelpBanner) TealGlow.copy(alpha = 0.60f) else DeepTealCard.copy(alpha = 0.90f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    if (state.showCaregiverHelpBanner) 1.5.dp else 1.dp,
                    if (state.showCaregiverHelpBanner) Color(0xFFF3C0DD) else AquaMint.copy(alpha = 0.40f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Caregiver Connection",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.caregiverAlertStatus ?: "Need assistance? Reach ${state.caregiverName} anytime.",
                        fontSize = 13.sp,
                        color = MintHighlight
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val phone = state.caregiverPhone.trim()
                                if (phone.isNotEmpty()) {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                    context.startActivity(dialIntent)
                                } else {
                                    viewModel.sendPrompt("I would like to reach my caregiver.")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AquaMint,
                                contentColor = DarkTealText
                            )
                        ) {
                            Text(
                                text = "📞 Call ${state.caregiverName}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.notifyCaregiver() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AquaMint),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                        ) {
                            Text(
                                text = "🔔 Notify",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Explicit Reminder Selection & Confirmation Dialog (never auto-completes first reminder)
        state.reminderCompletionPrompt?.let { prompt ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissReminderCompletionPrompt() },
                containerColor = DeepTealCard,
                titleContentColor = TextWhite,
                textContentColor = MintHighlight,
                title = {
                    val titleText = when {
                        prompt.showNoPendingMessage -> "All Reminders Completed"
                        prompt.selectedReminder != null -> "Confirm Completion"
                        else -> "Which reminder have you completed?"
                    }
                    Text(titleText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                },
                text = {
                    when {
                        prompt.showNoPendingMessage -> {
                            Text(
                                text = "All of your reminders are already completed. Great job!",
                                fontSize = 15.sp,
                                color = MintHighlight
                            )
                        }
                        prompt.selectedReminder != null -> {
                            val rem = prompt.selectedReminder
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Have you completed ${rem.title}?",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextWhite
                                )
                                if (rem.timeOrDate.isNotBlank()) {
                                    Text(
                                        text = "Scheduled: ${rem.timeOrDate}",
                                        fontSize = 14.sp,
                                        color = MintHighlight
                                    )
                                }
                            }
                        }
                        else -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                prompt.pendingReminders.forEach { rem ->
                                    Button(
                                        onClick = { viewModel.selectReminderToConfirm(rem) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SoftMintCard,
                                            contentColor = DarkTealText
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = rem.title,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = DarkTealText
                                            )
                                            if (rem.timeOrDate.isNotBlank()) {
                                                Text(
                                                    text = rem.timeOrDate,
                                                    fontSize = 13.sp,
                                                    color = DarkTealMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    when {
                        prompt.showNoPendingMessage -> {
                            Button(
                                onClick = { viewModel.dismissReminderCompletionPrompt() },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AquaMint,
                                    contentColor = DarkTealText
                                )
                            ) {
                                Text("OK", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        prompt.selectedReminder != null -> {
                            Button(
                                onClick = { viewModel.confirmSelectedReminderCompletion() },
                                modifier = Modifier.heightIn(min = 50.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AquaMint,
                                    contentColor = DarkTealText
                                )
                            ) {
                                Text("✓ Yes, Completed", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {}
                    }
                },
                dismissButton = {
                    if (!prompt.showNoPendingMessage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (prompt.selectedReminder != null && prompt.pendingReminders.size > 1) {
                                TextButton(onClick = { viewModel.clearSelectedReminderForConfirmation() }) {
                                    Text("Choose Different", color = AquaMint, fontSize = 14.sp)
                                }
                            }
                            TextButton(onClick = { viewModel.dismissReminderCompletionPrompt() }) {
                                Text("Cancel", color = TextWhite, fontSize = 14.sp)
                            }
                        }
                    }
                }
            )
        }

        // Dedicated Interactive Chat Thread Dialog
        if (showChatDialog) {
            CompanionChatDialog(
                messages = state.messages,
                input = state.messageInput,
                emotionalOptions = state.emotionalOptions,
                selectedEmotion = state.selectedEmotion,
                isListening = state.isListening,
                isSpeaking = state.isSpeaking,
                listeningStatus = state.listeningStatus,
                liveTranscript = state.liveTranscript,
                onInputChange = { viewModel.onMessageChanged(it) },
                onSend = { viewModel.sendMessage() },
                onEmotionClick = { viewModel.selectEmotion(it) },
                onVoiceClick = onTalkToMeClick,
                onStopSpeaking = { viewModel.stopSpeaking() },
                onClearChat = { viewModel.clearChat() },
                pendingRemindersCount = state.pendingRemindersCount,
                onCompleteReminderClick = {
                    showChatDialog = false
                    viewModel.requestReminderCompletion()
                },
                onSuggestedActionClick = { action ->
                    showChatDialog = false
                    handleSuggestedAction(action)
                },
                onDismiss = { showChatDialog = false }
            )
        }
    }
}

/**
 * Avatar Hero Card:
 * Renders the centered rounded avatar box matching Image 1 & 3,
 * with companion title and empathetic status directly below.
 */
@Composable
fun CompanionAvatarHeroCard(
    visualState: CompanionVisualState,
    isSpeaking: Boolean,
    isListening: Boolean,
    rmsLevel: Float = 0f,
    onAvatarClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_border_anim")
    val borderPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_pulse"
    )

    val borderColor = when {
        isListening || visualState == CompanionVisualState.LISTENING -> AquaMint.copy(alpha = 0.90f)
        isSpeaking || visualState == CompanionVisualState.SPEAKING -> Color(0xFFF3C0DD).copy(alpha = 0.85f)
        visualState == CompanionVisualState.THINKING -> Color(0xFFC7B1E6).copy(alpha = 0.80f)
        else -> AquaMint.copy(alpha = borderPulse)
    }

    val glowColor = when {
        isSpeaking || visualState == CompanionVisualState.SPEAKING -> Color(0xFFF3C0DD)
        visualState == CompanionVisualState.THINKING -> Color(0xFFC7B1E6)
        else -> AquaMint
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Avatar Box: Rounded dark container with gentle animated border and glowing avatar
        Box(
            modifier = Modifier
                .size(164.dp)
                .shadow(
                    elevation = if (isListening || isSpeaking) 14.dp else 8.dp,
                    shape = RoundedCornerShape(30.dp),
                    spotColor = glowColor
                )
                .clip(RoundedCornerShape(30.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0A1B20), Color(0xFF030D11))
                    )
                )
                .border(1.75.dp, borderColor, RoundedCornerShape(30.dp))
                .clickable(onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            CuteCompanionAvatar(
                visualState = visualState,
                isSpeaking = isSpeaking,
                isListening = isListening,
                rmsLevel = rmsLevel,
                modifier = Modifier.size(144.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Your companion",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextWhite
        )

        Spacer(modifier = Modifier.height(4.dp))

        val statusText = when {
            isListening || visualState == CompanionVisualState.LISTENING -> "I'm listening…"
            isSpeaking || visualState == CompanionVisualState.SPEAKING -> "Speaking to you…"
            visualState == CompanionVisualState.THINKING -> "Let me think…"
            visualState == CompanionVisualState.ERROR -> "Couldn't hear clearly — tap to retry"
            visualState == CompanionVisualState.FINISHED -> "Would you like to talk more?"
            else -> "Tap to talk"
        }

        Text(
            text = statusText,
            fontSize = 14.sp,
            color = MintHighlight.copy(alpha = 0.90f),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Custom Jetpack Compose Canvas implementation of the adorable glowing companion avatar.
 * Gently glows in idle, ripples & perks up while listening, ponders while thinking,
 * and animates its expression & mouth while speaking/responding.
 */
@Composable
fun CuteCompanionAvatar(
    visualState: CompanionVisualState,
    isSpeaking: Boolean,
    isListening: Boolean,
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val activeListening = isListening || visualState == CompanionVisualState.LISTENING
    val activeSpeaking = isSpeaking || visualState == CompanionVisualState.SPEAKING
    val activeThinking = visualState == CompanionVisualState.THINKING

    val infiniteTransition = rememberInfiniteTransition(label = "avatar_anim")

    // Gentle breathing pulse (slightly livelier when speaking/listening)
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (activeSpeaking) 1.055f else 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (activeSpeaking) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // Gentle floating bob
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    // Ambient halo glow pulse
    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo"
    )

    // Twinkling star sparkles
    val twinkle by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkle"
    )

    // Staggered concentric soundwave ripples for listening / speaking
    val ripple1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple1"
    )
    val ripple2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, delayMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple2"
    )

    // Speaking mouth openness (0f closed -> 1f open)
    val speakMouthOpen by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(210, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speak_mouth"
    )

    // Thinking sparkle orbit phase
    val thinkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "think_phase"
    )

    // Natural periodic eye blink
    val eyeOpenness = remember { Animatable(1f) }
    LaunchedEffect(activeSpeaking, activeThinking) {
        while (true) {
            kotlinx.coroutines.delay(3600L)
            eyeOpenness.animateTo(0.08f, animationSpec = tween(90))
            eyeOpenness.animateTo(1f, animationSpec = tween(120))
        }
    }

    val rmsBoost = (rmsLevel / 10f).coerceIn(0f, 0.25f)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f + floatOffset)
        val baseRadius = size.minDimension / 2f - 18f
        val radius = baseRadius * (breathScale + if (activeListening) rmsBoost * 0.12f else 0f)

        // 1. Exterior Ambient Glow (gently pulses in all states, intensifies when active)
        val primaryGlow = when {
            activeSpeaking -> Color(0xFFF3C0DD).copy(alpha = (haloAlpha + 0.12f).coerceAtMost(0.92f))
            activeThinking -> Color(0xFFC7B1E6).copy(alpha = haloAlpha)
            activeListening -> AvatarOriginalAqua.copy(alpha = (haloAlpha + 0.15f + rmsBoost).coerceAtMost(0.95f))
            else -> AvatarOriginalAqua.copy(alpha = haloAlpha * 0.72f)
        }
        val secondaryGlow = when {
            activeSpeaking -> AvatarOriginalAqua.copy(alpha = 0.28f)
            else -> Color(0xFFE8B7DC).copy(alpha = 0.24f)
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow, secondaryGlow, Color.Transparent),
                center = center,
                radius = radius * 1.48f
            ),
            radius = radius * 1.48f,
            center = center
        )

        // 1b. Reactive Soundwave / Voice Ripples while Listening or Speaking
        if (activeListening || activeSpeaking) {
            val rippleColor = if (activeListening) AvatarOriginalAqua else Color(0xFFF3C0DD)
            listOf(ripple1, ripple2).forEach { progress ->
                val rRadius = radius * (1.02f + progress * (0.42f + rmsBoost * 0.4f))
                val rAlpha = (1f - progress) * (0.55f + rmsBoost * 0.4f)
                drawCircle(
                    color = rippleColor.copy(alpha = rAlpha.coerceIn(0f, 0.85f)),
                    radius = rRadius,
                    center = center,
                    style = Stroke(width = 2.6f * (1f - progress * 0.5f))
                )
            }
        }

        // 2. Iridescent Bubble Body (Dreamy pink, cyan, sky blue, warm peach)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),                     // Bright luminous highlight
                    Color(0xFFE3F5F9),                     // Translucent white/mint
                    AvatarOriginalAqua.copy(alpha = 0.85f),          // Ethereal aqua core
                    Color(0xFF8DC0F0).copy(alpha = 0.85f), // Sky periwinkle blue
                    Color(0xFFF3C0DD).copy(alpha = 0.90f), // Soft pink/rose outer rim
                    Color(0xFFC7B1E6).copy(alpha = 0.65f)  // Dreamy lavender edge
                ),
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                radius = radius * 1.15f
            ),
            radius = radius,
            center = center
        )

        // 3. Delicate Luminous Swirling Ring Accents
        val swirl1 = Path().apply {
            moveTo(center.x - radius * 0.72f, center.y + radius * 0.15f)
            cubicTo(
                center.x - radius * 0.45f, center.y + radius * 0.75f,
                center.x + radius * 0.45f, center.y + radius * 0.70f,
                center.x + radius * 0.75f, center.y + radius * 0.20f
            )
        }
        drawPath(
            path = swirl1,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.15f),
                    Color(0xFFEAFBFF).copy(alpha = 0.60f),
                    Color.White.copy(alpha = 0.20f)
                )
            ),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round)
        )

        // 4. Glowing Glass Rim Highlight
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.65f),
                    Color(0xFF72D8CB).copy(alpha = 0.35f),
                    Color(0xFFF3C0DD).copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.65f)
                ),
                center = center
            ),
            radius = radius - 1.5f,
            center = center,
            style = Stroke(width = 2.5f)
        )

        // 5. Specular White Top-Left Shine
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = radius * 0.16f,
            center = Offset(center.x - radius * 0.38f, center.y - radius * 0.38f)
        )

        // 6. Twinkling Star Sparkles
        fun drawTinyStar(cx: Float, cy: Float, starSize: Float, alpha: Float) {
            val starPath = Path().apply {
                moveTo(cx, cy - starSize)
                quadraticTo(cx, cy, cx + starSize, cy)
                quadraticTo(cx, cy, cx, cy + starSize)
                quadraticTo(cx, cy, cx - starSize, cy)
                quadraticTo(cx, cy, cx, cy - starSize)
            }
            drawPath(path = starPath, color = Color.White.copy(alpha = alpha))
        }

        drawTinyStar(center.x - radius * 0.68f, center.y - radius * 0.66f, 4.2f, twinkle * 0.9f)
        drawTinyStar(center.x + radius * 0.70f, center.y - radius * 0.58f, 4.8f, (1.35f - twinkle).coerceIn(0.35f, 0.95f))
        drawTinyStar(center.x - radius * 0.76f, center.y + radius * 0.44f, 3.4f, twinkle * 0.8f)

        // 6b. Thinking Indicator Dots (pulsing gently above right when THINKING)
        if (activeThinking) {
            for (i in 0..2) {
                val dotPhase = (thinkPhase + i * 0.28f) % 1f
                val dotAlpha = kotlin.math.sin(dotPhase * Math.PI).toFloat().coerceIn(0.25f, 1f)
                drawCircle(
                    color = Color.White.copy(alpha = dotAlpha),
                    radius = 3.2f + i * 0.8f,
                    center = Offset(
                        center.x + radius * (0.45f + i * 0.18f),
                        center.y - radius * (0.78f + i * 0.12f)
                    )
                )
            }
        }

        // 7. Cute Blushing Cheeks (warmer when speaking)
        val cheekRadius = radius * (if (activeSpeaking) 0.19f else 0.17f)
        val cheekAlpha = if (activeSpeaking) 0.80f else 0.62f
        val cheekY = center.y + radius * 0.15f
        val cheekOffset = radius * 0.48f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF7299).copy(alpha = cheekAlpha), Color.Transparent),
                center = Offset(center.x - cheekOffset, cheekY),
                radius = cheekRadius
            ),
            radius = cheekRadius,
            center = Offset(center.x - cheekOffset, cheekY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF7299).copy(alpha = cheekAlpha), Color.Transparent),
                center = Offset(center.x + cheekOffset, cheekY),
                radius = cheekRadius
            ),
            radius = cheekRadius,
            center = Offset(center.x + cheekOffset, cheekY)
        )

        // 8. Expressive Eyes
        val eyeScale = if (activeListening) 1.10f else 1.0f
        val eyeRadius = radius * 0.125f * eyeScale
        val eyeY = center.y + radius * (if (activeThinking) -0.01f else 0.04f)
        val eyeOffset = radius * 0.32f
        val lookShiftX = if (activeThinking) eyeRadius * 0.25f else 0f
        val lookShiftY = if (activeThinking) -eyeRadius * 0.22f else 0f

        if (activeSpeaking) {
            // Warm joyful curved eyes (^ ◡ ^) while responding
            listOf(-eyeOffset, eyeOffset).forEach { dx ->
                val ex = center.x + dx
                val eyeArc = Path().apply {
                    moveTo(ex - eyeRadius * 1.05f, eyeY + eyeRadius * 0.15f)
                    quadraticTo(
                        ex,
                        eyeY - eyeRadius * 1.15f,
                        ex + eyeRadius * 1.05f,
                        eyeY + eyeRadius * 0.15f
                    )
                }
                drawPath(
                    path = eyeArc,
                    color = Color(0xFF0C192E),
                    style = Stroke(width = 4.0f, cap = StrokeCap.Round)
                )
            }
        } else {
            // Sparkling eyes with natural blink (and attentive eyebrows when listening)
            listOf(-eyeOffset, eyeOffset).forEach { dx ->
                val ex = center.x + dx + lookShiftX
                val ey = eyeY + lookShiftY
                val currentOpen = eyeOpenness.value

                if (currentOpen < 0.25f) {
                    // Closed blink line
                    drawLine(
                        color = Color(0xFF0C192E),
                        start = Offset(ex - eyeRadius, ey),
                        end = Offset(ex + eyeRadius, ey),
                        strokeWidth = 3.4f,
                        cap = StrokeCap.Round
                    )
                } else {
                    drawOval(
                        color = Color(0xFF0C192E),
                        topLeft = Offset(ex - eyeRadius, ey - eyeRadius * currentOpen),
                        size = Size(eyeRadius * 2f, eyeRadius * 2f * currentOpen)
                    )
                    // Upper-right white glint
                    drawCircle(
                        color = Color.White,
                        radius = eyeRadius * 0.40f,
                        center = Offset(ex + eyeRadius * 0.20f, ey - eyeRadius * 0.24f * currentOpen)
                    )
                    // Lower-left tiny glint
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f),
                        radius = eyeRadius * 0.18f,
                        center = Offset(ex - eyeRadius * 0.24f, ey + eyeRadius * 0.24f * currentOpen)
                    )
                }

                // Attentive raised brow arc while listening
                if (activeListening) {
                    val browArc = Path().apply {
                        moveTo(ex - eyeRadius * 0.9f, ey - eyeRadius * 1.45f)
                        quadraticTo(
                            ex,
                            ey - eyeRadius * 1.85f,
                            ex + eyeRadius * 0.9f,
                            ey - eyeRadius * 1.45f
                        )
                    }
                    drawPath(
                        path = browArc,
                        color = Color(0xFF0C192E).copy(alpha = 0.65f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // 9. Expression-Reactive Mouth
        val mouthY = center.y + radius * 0.19f
        when {
            activeSpeaking -> {
                // Animated talking mouth (opens & closes smoothly while speaking)
                val openW = radius * 0.14f
                val openH = radius * (0.06f + 0.13f * speakMouthOpen)
                drawOval(
                    color = Color(0xFF0C192E),
                    topLeft = Offset(center.x - openW, mouthY - openH * 0.35f),
                    size = Size(openW * 2f, openH * 1.6f)
                )
                // Little warm tongue/inner highlight when open
                if (speakMouthOpen > 0.45f) {
                    drawOval(
                        color = Color(0xFFFF7299).copy(alpha = 0.85f),
                        topLeft = Offset(center.x - openW * 0.55f, mouthY + openH * 0.45f),
                        size = Size(openW * 1.1f, openH * 0.65f)
                    )
                }
            }
            activeListening -> {
                // Soft attentive "o" / gentle open smile while listening
                val listenR = radius * 0.075f
                drawCircle(
                    color = Color(0xFF0C192E),
                    radius = listenR,
                    center = Offset(center.x, mouthY + listenR * 0.3f),
                    style = Stroke(width = 3.2f)
                )
            }
            activeThinking -> {
                // Cute thoughtful little wave/pondering mouth
                val thinkW = radius * 0.11f
                val thinkPath = Path().apply {
                    moveTo(center.x - thinkW, mouthY + 2f)
                    quadraticTo(center.x - thinkW * 0.3f, mouthY - 3f, center.x, mouthY + 2f)
                    quadraticTo(center.x + thinkW * 0.3f, mouthY + 7f, center.x + thinkW, mouthY + 2f)
                }
                drawPath(
                    path = thinkPath,
                    color = Color(0xFF0C192E),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }
            else -> {
                // Happy Curved Smile (• ‿ •) in Idle
                val mouthWidth = radius * 0.14f
                val mouthPath = Path().apply {
                    moveTo(center.x - mouthWidth, mouthY)
                    quadraticTo(
                        center.x,
                        mouthY + 6f,
                        center.x + mouthWidth,
                        mouthY
                    )
                }
                drawPath(
                    path = mouthPath,
                    color = Color(0xFF0C192E),
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun ConversationControlPill(
    label: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (isActive) TealGlow else DeepTealCard.copy(alpha = 0.85f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isActive) AquaMint else AquaMint.copy(alpha = 0.35f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextWhite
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
        border = androidx.compose.foundation.BorderStroke(1.dp, MintHighlight.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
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
    emotionalOptions: List<com.example.mindbridge.data.network.model.EmotionOption> = emptyList(),
    selectedEmotion: String? = null,
    isListening: Boolean = false,
    isSpeaking: Boolean = false,
    listeningStatus: String = "",
    liveTranscript: String = "",
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onEmotionClick: (com.example.mindbridge.data.network.model.EmotionOption) -> Unit = {},
    onVoiceClick: () -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    onClearChat: () -> Unit = {},
    pendingRemindersCount: Int = 0,
    onCompleteReminderClick: () -> Unit = {},
    onSuggestedActionClick: (CompanionFeatureAction) -> Unit = {},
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
                .fillMaxHeight(0.88f),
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
                            text = "Chat with Me",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isSpeaking) {
                            TextButton(onClick = onStopSpeaking) {
                                Text(
                                    text = "Stop ⏹️",
                                    fontSize = 13.sp,
                                    color = Color(0xFFF3C0DD),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        TextButton(onClick = onClearChat) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                color = MintHighlight,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Text(text = "✕", fontSize = 18.sp, color = AquaMint, fontWeight = FontWeight.Bold)
                        }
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
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (msg.isUser) TealGlow else SoftMintCard)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .widthIn(max = 260.dp)
                            ) {
                                val formattedText = remember(msg.text, msg.isUser) {
                                    if (msg.isUser) {
                                        androidx.compose.ui.text.AnnotatedString(msg.text)
                                    } else {
                                        CompanionMarkdownFormatter.toAnnotatedString(msg.text)
                                    }
                                }
                                Text(
                                    text = formattedText,
                                    fontSize = 15.sp,
                                    color = if (msg.isUser) TextWhite else DarkTealText,
                                    lineHeight = 20.sp
                                )
                            }
                            if (!msg.isUser && (msg.suggestedAction != null || msg.secondaryActions.isNotEmpty())) {
                                msg.suggestedAction?.let { action ->
                                    val isEmergency = action.type == CompanionActionType.OPEN_SUPPORT
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = { onSuggestedActionClick(action) },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isEmergency) Color(0xFFD32F2F) else AquaMint,
                                            contentColor = if (isEmergency) Color.White else DarkTealText
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = action.label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (msg.secondaryActions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(msg.secondaryActions) { secAction ->
                                            OutlinedButton(
                                                onClick = { onSuggestedActionClick(secAction) },
                                                modifier = Modifier.heightIn(min = 44.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.5.dp, TealGlow),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkTealText),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = secAction.label,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isListening) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = TealGlow.copy(alpha = 0.55f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AquaMint)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = "🎤 $listeningStatus",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextWhite
                            )
                            if (liveTranscript.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "\"$liveTranscript\"",
                                    fontSize = 14.sp,
                                    color = MintHighlight
                                )
                            }
                        }
                    }
                }

                // Quick Easy-to-Tap Emotional Check-in Chips inside Chat
                if (emotionalOptions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(emotionalOptions) { option ->
                            val isSelected = selectedEmotion == option.label
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onEmotionClick(option) },
                                color = if (isSelected) TealGlow else PaleMintCard,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) AquaMint else MintHighlight.copy(alpha = 0.6f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = option.emoji, fontSize = 18.sp)
                                    Text(
                                        text = option.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) TextWhite else DarkTealText
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Message Input Row with Voice Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledIconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isListening) Color(0xFFF3C0DD) else TealGlow,
                            contentColor = if (isListening) DarkTealText else TextWhite
                        )
                    ) {
                        Text(text = if (isListening) "⏹️" else "🎤", fontSize = 18.sp)
                    }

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
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = {
                            Text(text = "Type or tap 🎤...", fontSize = 13.sp, color = Color.Gray)
                        },
                        singleLine = true
                    )

                    Button(
                        onClick = onSend,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealGlow),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(text = "Send", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                    }
                }
            }
        }
    }
}
