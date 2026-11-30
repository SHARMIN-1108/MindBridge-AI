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
        containerColor = PrefBackground,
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
                    Text(text = "←", fontSize = 24.sp, color = PrefTextDark, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Things I Like",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrefTextDark
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Info Card (Blue bg)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PrefCardBlueBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "A little more like you",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrefTextDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your choices help personalize suggestions and conversation topics. Tap any item to edit it anytime.",
                        fontSize = 12.sp,
                        color = PrefTextGray,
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
                text = "You can change your favorites anytime.",
                fontSize = 12.sp,
                color = PrefTextGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Edit Preference Dialog
    if (state.showEditDialog && state.editingItem != null) {
        val editing = state.editingItem!!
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
                        color = PrefTextDark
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
                        color = PrefTextGray,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.editingText,
                        onValueChange = { viewModel.onEditingTextChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g. Walking · Reading", color = Color(0xFF757575)) },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontSize = 15.sp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = PrefTealPrimary,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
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
                            color = Color.Black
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
                                    color = if (isSelected) Color(0xFFCBE5DC) else Color(0xFFF0F4F8),
                                    border = if (isSelected) BorderStroke(1.5.dp, PrefTealPrimary) else BorderStroke(1.dp, Color(0xFFD0DCE5)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { viewModel.toggleSuggestion(suggestion) }
                                ) {
                                    Text(
                                        text = if (isSelected) "✓ $suggestion" else "+ $suggestion",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.Black,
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
                    Text("Cancel", color = PrefTextGray, fontWeight = FontWeight.Medium)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun PreferenceCard(
    preference: PreferenceItem,
    onEditClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick),
        shape = RoundedCornerShape(14.dp),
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
                        .size(40.dp)
                        .background(PrefCardBlueBg, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = preference.icon, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preference.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = preference.subtitle,
                        fontSize = 13.sp,
                        color = Color(0xFF2C3E50),
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PrefMintBg.copy(alpha = 0.5f),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onEditClick)
            ) {
                Text(
                    text = "Edit ✏️",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrefTealPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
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
            color = if (isSelected) PrefTealPrimary else PrefTextGray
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
