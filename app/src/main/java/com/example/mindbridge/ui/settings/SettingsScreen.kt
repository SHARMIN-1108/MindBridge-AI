package com.example.mindbridge.ui.settings

import androidx.compose.foundation.BorderStroke
import com.example.mindbridge.data.local.MindBridgePrefs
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MidnightBluePalette
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.RichMintTealPalette
import com.example.mindbridge.ui.theme.ThemeManager
import com.example.mindbridge.ui.theme.ThemePreset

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
    onSwitchAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activeThemePreset by MindBridgePrefs.themePresetFlow.collectAsStateWithLifecycle()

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
            containerColor = ThemeManager.surfaceWhite,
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
            containerColor = ThemeManager.surfaceWhite,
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
            containerColor = ThemeManager.surfaceWhite,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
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
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Theme Appearance Selector (Midnight Blue vs Original Mint)
            Text(
                text = "Theme Appearance",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ThemeManager.headerTextOnDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Switch between Midnight Blue and Original Mint anytime",
                fontSize = 12.sp,
                color = ThemeManager.subtitleOnDark
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemePreviewCard(
                    title = "🌌 Midnight Blue",
                    subtitle = "Navy, electric blue & cyan",
                    swatches = listOf(
                        MidnightBluePalette.Background,
                        MidnightBluePalette.ElectricBlue,
                        MidnightBluePalette.Cyan
                    ),
                    isSelected = activeThemePreset == ThemePreset.MIDNIGHT_BLUE,
                    onClick = { viewModel.selectTheme(ThemePreset.MIDNIGHT_BLUE) },
                    modifier = Modifier.weight(1f)
                )
                ThemePreviewCard(
                    title = "🌿 Original Mint",
                    subtitle = "Classic mint & deep teal",
                    swatches = listOf(
                        RichMintTealPalette.DarkTeal,
                        RichMintTealPalette.Teal,
                        RichMintTealPalette.Aqua
                    ),
                    isSelected = activeThemePreset == ThemePreset.RICH_DARK_TEAL,
                    onClick = { viewModel.selectTheme(ThemePreset.RICH_DARK_TEAL) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Previously Logged In Accounts",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                TextButton(onClick = onSwitchAccountClick) {
                    Text(
                        text = "Switch / Manage →",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB8F0E5)
                    )
                }
            }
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
                        color = Color(0xFFB8F0E5),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    state.savedAccounts.forEach { acc ->
                        val isCurrent = acc.email.isNotBlank() && acc.email.equals(currentEmail, ignoreCase = true)
                        val displayName = acc.name.ifBlank { "User" }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSwitchAccountClick() },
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
                                            text = com.example.mindbridge.data.repository.AuthAccountRepository.maskEmail(acc.email),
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
                                        onClick = onSwitchAccountClick,
                                        modifier = Modifier.height(36.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                                    ) {
                                        Text(text = "Verify & Switch", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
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
                        .size(38.dp)
                        .background(ThemeManager.glassyTileBackground, RoundedCornerShape(10.dp))
                        .border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = setting.icon.ifEmpty { setting.iconEmoji }, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SettingsTealPrimary)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = setting.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeManager.glassyTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = setting.subtitle,
                        fontSize = 12.sp,
                        color = ThemeManager.glassyTextMedium
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onOpenClick,
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ThemeManager.glassyTileBorder),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (ThemeManager.isMidnightBlue) ThemeManager.primaryColor else Color.White.copy(alpha = 0.85f)
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
            ) {
                Text(
                    text = "Open",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ThemeManager.isMidnightBlue) Color.White else ThemeManager.glassyTextDark
                )
            }
        }
    }
}

@Composable
fun ThemePreviewCard(
    title: String,
    subtitle: String,
    swatches: List<Color>,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.2.dp,
            color = if (isSelected) ThemeManager.primaryMedium else ThemeManager.borderColor
        ),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ThemeManager.glassyCardBackground)
                .padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(swatch)
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ThemeManager.glassyTextDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = ThemeManager.glassyTextMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isSelected) "✓ Selected" else "Tap to apply",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) ThemeManager.primaryMedium else ThemeManager.glassyTextMuted
            )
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
    com.example.mindbridge.ui.common.GlassyBottomNavigationBar(
        selectedTab = selectedTab,
        onHomeClick = onHomeClick,
        onMemoriesClick = onMemoriesClick,
        onActivitiesClick = onActivitiesClick,
        onProfileClick = onProfileClick
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    MindbridgeTheme {
        SettingsScreen()
    }
}
