package com.example.mindbridge.ui.privacy

import androidx.compose.foundation.BorderStroke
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

val PrivacyBackground get() = ThemeManager.appBackground
val PrivacyTealPrimary get() = ThemeManager.primaryColor
val PrivacyTextDark get() = ThemeManager.textDark
val PrivacyTextGray get() = ThemeManager.textMuted
val PrivacyCardBlueBg get() = ThemeManager.cardBlueBg
val PrivacyMintBg get() = ThemeManager.cardMintBg
val PrivacyYellowBg get() = ThemeManager.cardYellowBg

@Composable
fun PrivacyScreen(
    viewModel: PrivacyViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Review Permissions Dialog
    if (state.showPermissionsDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closePermissionsDialog() },
            title = { Text(text = "Review Permissions", fontWeight = FontWeight.Bold, color = PrivacyTextDark) },
            text = {
                Text(text = state.permissionsDialogText, fontSize = 13.sp, color = PrivacyTextDark, lineHeight = 18.sp)
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.closePermissionsDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = PrivacyTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Got it", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                if (state.isApproved) {
                    TextButton(onClick = {
                        viewModel.closePermissionsDialog()
                        viewModel.requestDisconnectConfirmation()
                    }) {
                        Text(text = "Disconnect Caregiver", color = Color.Red, fontSize = 12.sp)
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Access Item Details Dialog (Shows clear explanation of each privacy option)
    if (state.selectedAccessItem != null) {
        val item = state.selectedAccessItem!!
        AlertDialog(
            onDismissRequest = { viewModel.closeAccessItemDialog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = item.iconEmoji, fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = item.title, fontWeight = FontWeight.Bold, color = PrivacyTextDark, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = item.description,
                        fontSize = 13.sp,
                        color = PrivacyTextDark,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (item.title.contains("AI Companion", ignoreCase = true)) {
                            "🔒 Privacy Guarantee: Your AI conversations are strictly private. Neither caregivers nor administrators can read your AI chat history."
                        } else {
                            "ℹ️ Shared with Care Partner: This information helps your care partner provide daily support and coordinate care smoothly."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (item.title.contains("AI Companion", ignoreCase = true)) PrivacyTealPrimary else PrivacyTextGray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.closeAccessItemDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = PrivacyTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Close", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            PrivacyBottomBar(selectedTab = state.selectedTab)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Top Bar: Back arrow and "Privacy and Sharing" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Privacy and Sharing",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Header & Subtitle
            Text(
                text = state.headerTitle,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = state.subtitle,
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5),
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Caregiver Connection Card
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
                                .size(36.dp)
                                .background(ThemeManager.glassyTileBackground, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "👥", fontSize = 16.sp)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Caregiver connection",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemeManager.glassyTextDark
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.caregiverName} · ${state.caregiverStatus}",
                                fontSize = 12.sp,
                                color = ThemeManager.glassyTextMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = { viewModel.reviewCaregiver() },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFF72D8CB).copy(alpha = 0.6f)),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.85f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text(text = "Review", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ThemeManager.glassyTextDark)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Fixed Care Partner Access Information
            Text(
                text = "Care Partner Access",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "When approved, your care partner receives fixed access to support daily care. You don't have to manage complicated individual sharing settings.",
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5),
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.fixedAccessItems.forEach { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.onAccessItemClicked(item) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ThemeManager.glassyCardBackground)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = item.iconEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ThemeManager.glassyTextDark
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.description,
                                    fontSize = 12.sp,
                                    color = ThemeManager.glassyTextMedium,
                                    lineHeight = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "→", fontSize = 16.sp, color = PrivacyTealPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Descriptive text below cards
            Text(
                text = "You and your authorized caregiver can review which information is shared.",
                fontSize = 12.sp,
                color = PrivacyTextGray,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Review Permissions Button
            Button(
                onClick = { viewModel.reviewPermissions() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrivacyTealPrimary)
            ) {
                Text(text = "Review Permissions", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }

            // Disconnect Caregiver Confirmation Card (yellow bg) if shown
            if (state.showDisconnectConfirmation) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PrivacyYellowBg),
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
                            color = PrivacyTextGray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Disconnect caregiver?",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrivacyTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your connected caregiver would no longer receive shared updates. Confirm before changing this connection.",
                            fontSize = 13.sp,
                            color = PrivacyTextGray,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.keepConnected() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                            ) {
                                Text(text = "Keep connected", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PrivacyTextDark)
                            }

                            Button(
                                onClick = { viewModel.disconnectCaregiver() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrivacyTealPrimary)
                            ) {
                                Text(text = "Disconnect", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PrivacyBottomBar(selectedTab: Int) {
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
            PrivacyBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0)
            PrivacyBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1)
            PrivacyBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2)
            PrivacyBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3)
        }
    }
}

@Composable
fun PrivacyBottomBarItem(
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
fun PrivacyScreenPreview() {
    MindbridgeTheme {
        PrivacyScreen()
    }
}
