package com.example.mindbridge.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val VoiceBackground get() = ThemeManager.appBackground
val VoiceTealPrimary get() = ThemeManager.primaryColor
val VoiceTextDark get() = ThemeManager.textDark
val VoiceTextGray get() = ThemeManager.textMuted
val VoiceMintBg get() = ThemeManager.cardMintBg
val VoiceCardBlueBg get() = ThemeManager.cardBlueBg
val VoiceYellowBg get() = ThemeManager.cardYellowBg

@Composable
fun VoiceScreen(
    viewModel: VoiceViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleRecording()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            VoiceBottomBar(selectedTab = state.selectedTab)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Top Bar: Back arrow and "Memories in Their Voice" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Memories in Their Voice",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtitle
            Text(
                text = state.subtitle,
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Top Banner Card: Record a Memory (Interactive Recording Toggle)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val permCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                        if (permCheck == PackageManager.PERMISSION_GRANTED) {
                            viewModel.toggleRecording()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (state.isRecording) VoiceYellowBg else VoiceCardBlueBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = if (state.isRecording) "⏹️" else "🎙️", fontSize = 20.sp)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = if (state.isRecording) "Recording... Tap to Stop & Save" else "Record a Memory",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoiceTextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (state.isRecording) "Duration: ${state.recordingDuration}" else "Tap to record a new voice note",
                            fontSize = 12.sp,
                            color = VoiceTextGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Voice Memos List Section Header
            Text(
                text = "Saved Voice Memos",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Voice Memo Items List or Empty State
            if (state.voiceMemos.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🎙️", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No voice memos recorded yet.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = VoiceTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Record a Memory' above to record and save your first voice note.",
                            fontSize = 13.sp,
                            color = VoiceTextGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.voiceMemos.forEach { memo ->
                        VoiceMemoCard(
                            memo = memo,
                            onPlayClick = { viewModel.togglePlay(memo.id) },
                            onDeleteClick = { viewModel.deleteMemo(memo.id) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Prominent Record Button at the bottom
            Button(
                onClick = {
                    val permCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                    if (permCheck == PackageManager.PERMISSION_GRANTED) {
                        viewModel.toggleRecording()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VoiceTealPrimary)
            ) {
                Text(
                    text = if (state.isRecording) "Stop & Save Voice Note" else "🎙️ Record New Voice Note",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun VoiceMemoCard(
    memo: VoiceMemoItem,
    onPlayClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ThemeManager.glassyCardBackground)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(ThemeManager.glassyTileBackground, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = if (memo.isPlaying) "⏸️" else "▶", fontSize = 16.sp, color = VoiceTealPrimary)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = memo.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeManager.glassyTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${memo.date} · ${memo.duration}",
                        fontSize = 12.sp,
                        color = ThemeManager.glassyTextMedium
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onPlayClick,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF72D8CB).copy(alpha = 0.6f)),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.85f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(text = if (memo.isPlaying) "Pause" else "Replay", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ThemeManager.glassyTextDark)
                }

                TextButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(text = "Delete", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFC62828))
                }
            }
        }
    }
}

@Composable
fun VoiceBottomBar(selectedTab: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ThemeManager.navBarBackground,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VoiceBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0)
            VoiceBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1)
            VoiceBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2)
            VoiceBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3)
        }
    }
}

@Composable
fun VoiceBottomBarItem(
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
            color = if (isSelected) ThemeManager.navItemSelectedColor else ThemeManager.navItemUnselectedColor
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun VoiceScreenPreview() {
    MindbridgeTheme {
        VoiceScreen()
    }
}
