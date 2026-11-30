package com.example.mindbridge.ui.settings

import androidx.compose.foundation.BorderStroke
import com.example.mindbridge.data.local.MindBridgePrefs
import androidx.compose.foundation.background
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val SettingsBackground get() = ThemeManager.appBackground
val SettingsTealPrimary get() = ThemeManager.primaryColor
val SettingsTextDark get() = ThemeManager.textDark
val SettingsTextGray get() = ThemeManager.textMuted
val SettingsCardBlueBg get() = ThemeManager.cardBlueBg
val SettingsMintBg get() = ThemeManager.cardMintBg
val SettingsYellowBg get() = ThemeManager.cardYellowBg

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onAboutClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.navigateToNotifications) {
        onNotificationsClick()
        viewModel.resetNavigation()
    }
    if (state.navigateToPrivacy) {
        onPrivacyClick()
        viewModel.resetNavigation()
    }
    if (state.navigateToAbout) {
        onAboutClick()
        viewModel.resetNavigation()
    }
    if (state.isSwitchSuccess) {
        onHomeClick()
        viewModel.resetNavigation()
    }

    // Text Size Dialog
    if (state.showTextSizeDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeDialogs() },
            title = { Text(text = "Choose Text Size", fontWeight = FontWeight.Bold, color = SettingsTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val currentTextSize = MindBridgePrefs.getTextSizePreference()
                    listOf("Small", "Normal", "Large", "Extra Large").forEach { size ->
                        val isSelected = currentTextSize.equals(size, ignoreCase = true)
                        Button(
                            onClick = { viewModel.setTextSize(size) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) SettingsTealPrimary else SettingsCardBlueBg
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isSelected) "✓ $size" else size,
                                color = if (isSelected) Color.White else SettingsTextDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.closeDialogs() }) { Text("Cancel", color = SettingsTextDark) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Sound & Voice Dialog
    if (state.showSoundDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeDialogs() },
            title = { Text(text = "Sound and Voice", fontWeight = FontWeight.Bold, color = SettingsTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val currentSound = MindBridgePrefs.getSoundPreference()
                    listOf("Voice on • Gentle volume", "Voice on • High volume", "Voice off").forEach { sound ->
                        val isSelected = currentSound.equals(sound, ignoreCase = true)
                        Button(
                            onClick = { viewModel.setSoundPreference(sound) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) SettingsTealPrimary else SettingsCardBlueBg
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isSelected) "✓ $sound" else sound,
                                color = if (isSelected) Color.White else SettingsTextDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.closeDialogs() }) { Text("Cancel", color = SettingsTextDark) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Language Dialog (English only)
    if (state.showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeDialogs() },
            title = { Text(text = "Choose Language", fontWeight = FontWeight.Bold, color = SettingsTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("English").forEach { lang ->
                        Button(
                            onClick = { viewModel.setLanguage(lang) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = SettingsCardBlueBg),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(text = lang, color = SettingsTextDark, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.closeDialogs() }) { Text("Cancel", color = SettingsTextDark) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SettingsBackground,
        bottomBar = {
            SettingsBottomBar(
                selectedTab = state.selectedTab,
                onHomeClick = onHomeClick,
                onMemoriesClick = onMemoriesClick,
                onActivitiesClick = onActivitiesClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Top Bar: Back arrow and "Settings" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = SettingsTextDark, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SettingsTextDark
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Settings Items List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.settings.forEach { setting ->
                    SettingCard(
                        setting = setting,
                        onOpenClick = {
                            viewModel.onSettingClick(setting.id)
                            if (setting.id == "3") {
                                onNotificationsClick()
                            } else if (setting.id == "4") {
                                onPrivacyClick()
                            } else if (setting.id == "6") {
                                onAboutClick()
                            }
                        }
                    )
                }
            }

            if (state.errorMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Text(
                        text = state.errorMessage ?: "",
                        fontSize = 13.sp,
                        color = Color(0xFFC62828),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (state.isLoading) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = SettingsTealPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Please wait...", fontSize = 13.sp, color = SettingsTextGray)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Previously Logged In / Saved Accounts Section
            Text(
                text = "Previously Logged In Accounts",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SettingsTextDark
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val currentEmail = com.example.mindbridge.data.local.MindBridgePrefs.getUserEmail()
                if (state.savedAccounts.isEmpty()) {
                    Text(
                        text = "No saved accounts",
                        fontSize = 13.sp,
                        color = SettingsTextGray,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    state.savedAccounts.forEach { acc ->
                        val isCurrent = acc.email.isNotBlank() && acc.email.equals(currentEmail, ignoreCase = true)
                        val displayName = acc.name.ifBlank { "User" }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isCurrent) { viewModel.switchToAccount(acc.email) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (isCurrent) SettingsMintBg.copy(alpha = 0.5f) else Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                            .size(36.dp)
                                            .background(SettingsCardBlueBg, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = "👤", fontSize = 16.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = displayName + if (isCurrent) " (Active)" else "",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SettingsTextDark
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = acc.email,
                                            fontSize = 12.sp,
                                            color = SettingsTextGray
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (isCurrent) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SettingsTealPrimary
                                    ) {
                                        Text(
                                            text = "✓ Active",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.switchToAccount(acc.email) },
                                        modifier = Modifier.height(36.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                                    ) {
                                        Text(text = "Switch", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Logout Section
            if (state.showLogoutConfirmation) {
                Spacer(modifier = Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SettingsYellowBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Confirmation example",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SettingsTextGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Log out of MindBridge AI?",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SettingsTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "You can log in again when you're ready.",
                            fontSize = 13.sp,
                            color = SettingsTextGray
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.stayHere() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                            ) {
                                Text(text = "Stay here", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SettingsTextDark)
                            }

                            Button(
                                onClick = {
                                    viewModel.logout()
                                    onLogoutClick()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary)
                            ) {
                                Text(text = "Log Out", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(20.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.showLogoutConfirmation() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SettingsYellowBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Log Out of MindBridge AI",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = SettingsTextDark
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap to open logout options",
                                fontSize = 12.sp,
                                color = SettingsTextGray
                            )
                        }
                        Text(
                            text = "Log Out →",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SettingsTealPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SettingCard(
    setting: SettingItem,
    onOpenClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
                        .size(36.dp)
                        .background(SettingsCardBlueBg, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = setting.icon.ifEmpty { setting.iconEmoji }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SettingsTealPrimary)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = setting.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = SettingsTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = setting.subtitle,
                        fontSize = 12.sp,
                        color = SettingsTextGray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onOpenClick,
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SettingsCardBlueBg),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
            ) {
                Text(text = "Open", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SettingsTextDark)
            }
        }
    }
}

@Composable
fun SettingsBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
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
            SettingsBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
            SettingsBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
            SettingsBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
            SettingsBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
        }
    }
}

@Composable
fun SettingsBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) SettingsMintBg.copy(alpha = 0.6f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) SettingsTealPrimary else SettingsTextGray
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    MindbridgeTheme {
        SettingsScreen()
    }
}
