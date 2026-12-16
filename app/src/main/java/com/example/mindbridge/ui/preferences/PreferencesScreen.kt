package com.example.mindbridge.ui.preferences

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

val PrefBackground get() = ThemeManager.appBackground
val PrefTealPrimary get() = ThemeManager.primaryColor
val PrefTextDark get() = ThemeManager.textDark
val PrefTextGray get() = ThemeManager.textMuted
val PrefCardBlueBg get() = ThemeManager.cardBlueBg
val PrefMintBg get() = ThemeManager.cardMintBg

// Glassy Surface Design Tokens (Theme-aware via ThemeManager)
private val GlassyCardBackgroundBrush get() = ThemeManager.glassyCardBackground
private val GlassyCardBorderBrush get() = ThemeManager.glassyCardBorder
private val GlassyTileBackgroundBrush get() = ThemeManager.glassyTileBackground
private val GlassyTileBorder get() = ThemeManager.glassyTileBorder

private val GlassyTextDark get() = ThemeManager.glassyTextDark
private val GlassyTextMedium get() = ThemeManager.glassyTextMedium

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreferencesScreen(
    viewModel: PreferencesViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            PrefBottomBar(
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
            // Top Bar: Back arrow and "Things I Like" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(32.dp)) {
                    Text(text = "←", fontSize = 24.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Things I Like",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Info Card (Glassy frosted container)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassyCardBackgroundBrush)
                        .padding(18.dp)
                ) {
                    val isCaregiver = com.example.mindbridge.data.local.MindBridgePrefs.isCaregiverRole()
                    Text(
                        text = if (isCaregiver) "Optional patient preferences" else "A little more like you",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassyTextDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isCaregiver) {
                            "Optional: Add only the preferences you know for your loved one. Leave any category blank if you're unsure."
                        } else {
                            "Your choices help personalize suggestions and conversation topics. All categories are optional—tap any item to edit anytime."
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = GlassyTextMedium,
                        lineHeight = 18.sp
                    )
                }
            }

            // Success feedback banner
            if (state.successMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.clearSuccessMessage() },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PrefMintBg)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "✓", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrefTealPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = state.successMessage ?: "",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrefTealPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "✕",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrefTealPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Preferences Items List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.preferences.forEach { preference ->
                    PreferenceCard(
                        preference = preference,
                        onEditClick = { viewModel.editPreference(preference.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Save My Preferences Button
            Button(
                onClick = { viewModel.savePreferences() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrefTealPrimary)
            ) {
                Text(
                    text = "Save My Preferences",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer note
            Text(
                text = "All categories are optional—you can add or change favorites anytime.",
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Edit Preference Dialog
    if (state.showEditDialog && state.editingItem != null) {
        val editing = state.editingItem!!
        val isDark = ThemeManager.isMidnightBlue
        val dialogBg = if (isDark) Color(0xFF0D1730) else Color.White
        val dialogTitleColor = if (isDark) Color(0xFFF1F5FF) else Color(0xFF0F3B36)
        val dialogMutedColor = if (isDark) Color(0xFFB6C5E0) else Color(0xFF336860)
        val inputTextColor = if (isDark) Color(0xFFF1F5FF) else Color.Black
        val inputBgColor = if (isDark) Color(0xFF111F3D) else Color(0xFFF7FAFC)
        val inputUnfocusedBorder = if (isDark) Color(0xFF274A8A) else Color(0xFFB0BEC5)
        val placeholderColor = if (isDark) Color(0xFF8CA3C7) else Color(0xFF757575)
        val chipSelectedBg = if (isDark) Color(0xFF183160) else Color(0xFFCBE5DC)
        val chipUnselectedBg = if (isDark) Color(0xFF122347) else Color(0xFFF0F4F8)
        val chipUnselectedBorder = if (isDark) Color(0xFF274A8A) else Color(0xFFD0DCE5)

        AlertDialog(
            onDismissRequest = { viewModel.closeEditDialog() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = editing.icon, fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Edit ${editing.title}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = dialogTitleColor
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Type your favorites below, or tap any suggestion to quickly add or remove it:",
                        fontSize = 13.sp,
                        color = dialogMutedColor,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.editingText,
                        onValueChange = { viewModel.onEditingTextChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g. Walking · Reading", color = placeholderColor) },
                        textStyle = LocalTextStyle.current.copy(color = inputTextColor, fontSize = 15.sp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = inputTextColor,
                            unfocusedTextColor = inputTextColor,
                            focusedContainerColor = inputBgColor,
                            unfocusedContainerColor = inputBgColor,
                            focusedBorderColor = PrefTealPrimary,
                            unfocusedBorderColor = inputUnfocusedBorder,
                            focusedLabelColor = PrefTealPrimary,
                            cursorColor = PrefTealPrimary
                        ),
                        singleLine = false,
                        maxLines = 3
                    )

                    if (editing.suggestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Suggestions (tap to select):",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = dialogTitleColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val currentTextLower = state.editingText.lowercase()
                            editing.suggestions.forEach { suggestion ->
                                val isSelected = currentTextLower.contains(suggestion.lowercase())
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) chipSelectedBg else chipUnselectedBg,
                                    border = if (isSelected) BorderStroke(1.5.dp, PrefTealPrimary) else BorderStroke(1.dp, chipUnselectedBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { viewModel.toggleSuggestion(suggestion) }
                                ) {
                                    Text(
                                        text = if (isSelected) "✓ $suggestion" else "+ $suggestion",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = dialogTitleColor,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveEditingItem() },
                    colors = ButtonDefaults.buttonColors(containerColor = PrefTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeEditDialog() }) {
                    Text("Cancel", color = dialogMutedColor, fontWeight = FontWeight.Medium)
                }
            },
            containerColor = dialogBg,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun PreferenceCard(
    preference: PreferenceItem,
    onEditClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlassyCardBackgroundBrush)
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
                        .size(42.dp)
                        .background(GlassyTileBackgroundBrush, RoundedCornerShape(12.dp))
                        .border(1.dp, GlassyTileBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = preference.icon, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preference.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassyTextDark
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = preference.subtitle.ifBlank { "Not added yet — tap Edit to add (optional)" },
                        fontSize = 13.sp,
                        fontWeight = if (preference.subtitle.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                        color = GlassyTextMedium,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, GlassyTileBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onEditClick)
            ) {
                Box(
                    modifier = Modifier
                        .background(GlassyTileBackgroundBrush)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Edit ✏️",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassyTextDark
                    )
                }
            }
        }
    }
}

@Composable
fun PrefBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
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
            PrefBottomBarItem(
                icon = "🏠",
                label = "Home",
                isSelected = selectedTab == 0,
                onClick = onHomeClick
            )
            PrefBottomBarItem(
                icon = "🖼️",
                label = "Memories",
                isSelected = selectedTab == 1,
                onClick = onMemoriesClick
            )
            PrefBottomBarItem(
                icon = "🧩",
                label = "Activities",
                isSelected = selectedTab == 2,
                onClick = onActivitiesClick
            )
            PrefBottomBarItem(
                icon = "👤",
                label = "Profile",
                isSelected = selectedTab == 3,
                onClick = onProfileClick
            )
        }
    }
}

@Composable
fun PrefBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) ThemeManager.navPillSelectedBg else Color.Transparent)
            .clickable(onClick = onClick)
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
fun PreferencesScreenPreview() {
    MindbridgeTheme {
        PreferencesScreen()
    }
}
