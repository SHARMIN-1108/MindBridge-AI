package com.example.mindbridge.ui.addmemory

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val AddMemoryBackground get() = ThemeManager.appBackground
val AddMemoryTealPrimary get() = ThemeManager.primaryColor
val AddMemoryTextDark get() = ThemeManager.textDark
val AddMemoryTextGray get() = ThemeManager.textMuted
val AddMemoryMintBg get() = ThemeManager.cardMintBg
val AddMemoryCardBlueBg get() = ThemeManager.cardBlueBg

@Composable
fun AddMemoryScreen(
    viewModel: AddMemoryViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onSaveSuccess: () -> Unit = {},
    onTabClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val selectedBitmap = remember(state.selectedPhotoUri) {
        if (!state.selectedPhotoUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(state.selectedPhotoUri)
                val inputStream = context.contentResolver.openInputStream(uri)
                BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        } else null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onPhotoSelected(uri.toString())
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            viewModel.startRecordingVoice()
        }
    }

    if (state.isSavedSuccess) {
        onSaveSuccess()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AddMemoryBackground,
        bottomBar = {
            AddMemoryBottomBar(selectedTab = state.selectedTab)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Top Bar: Back arrow and "Add a New Memory" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = AddMemoryTextDark, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Add a New Memory",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AddMemoryTextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtitle
            Text(
                text = "A photo, a few words, or a familiar voice. Start with what you remember.",
                fontSize = 13.sp,
                color = AddMemoryTextGray,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Memory title field
            Text(text = "Memory title", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AddMemoryTextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.title,
                onValueChange = { viewModel.onTitleChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AddMemoryTealPrimary,
                    unfocusedBorderColor = Color(0xFFD8E2DC),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    cursorColor = Color.Black
                ),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Title added. You're all set.", fontSize = 11.sp, color = AddMemoryTextGray)

            Spacer(modifier = Modifier.height(14.dp))

            // Date field
            Text(text = "Date", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AddMemoryTextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.date,
                onValueChange = { viewModel.onDateChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AddMemoryTealPrimary,
                    unfocusedBorderColor = Color(0xFFD8E2DC),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    cursorColor = Color.Black
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Short description field
            Text(text = "Short description", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AddMemoryTextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.description,
                onValueChange = { viewModel.onDescriptionChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AddMemoryTealPrimary,
                    unfocusedBorderColor = Color(0xFFD8E2DC),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    cursorColor = Color.Black
                ),
                minLines = 3
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Associated people field
            Text(text = "Associated people", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AddMemoryTextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.associatedPeople,
                onValueChange = { viewModel.onPeopleChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AddMemoryTealPrimary,
                    unfocusedBorderColor = Color(0xFFD8E2DC),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    cursorColor = Color.Black
                ),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Use names familiar to you.", fontSize = 11.sp, color = AddMemoryTextGray)

            Spacer(modifier = Modifier.height(16.dp))

            // Photo Section
            if (state.selectedPhotoUri == null) {
                OutlinedButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🖼️", fontSize = 16.sp)
                        Text(
                            text = "Select Photo from Gallery",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AddMemoryTealPrimary
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        if (selectedBitmap != null) {
                            Image(
                                bitmap = selectedBitmap,
                                contentDescription = "Selected Photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .background(AddMemoryCardBlueBg, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "📸 Photo Selected",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AddMemoryTextDark
                                )
                            }
                        }

                        if (state.isPhotoSaved) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AddMemoryMintBg
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(text = "✓", fontSize = 13.sp, color = AddMemoryTealPrimary, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Photo saved to Album",
                                        fontSize = 12.sp,
                                        color = AddMemoryTealPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Full-width prominent Save Photo button
                        Button(
                            onClick = { viewModel.savePhoto() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isPhotoSaved) AddMemoryMintBg else AddMemoryTealPrimary
                            ),
                            enabled = !state.isPhotoSaved
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = if (state.isPhotoSaved) "✓" else "💾", fontSize = 16.sp)
                                Text(
                                    text = if (state.isPhotoSaved) "Photo Saved to Album" else "Save Photo",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.isPhotoSaved) AddMemoryTealPrimary else Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Change and Delete options side by side with plenty of room
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AddMemoryTealPrimary),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🔄", fontSize = 14.sp)
                                    Text(
                                        text = "Change Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AddMemoryTealPrimary
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { viewModel.removePhoto() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFE57373)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFFEBEE)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🗑️", fontSize = 14.sp)
                                    Text(
                                        text = "Delete Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFC62828)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Voice Note Section
            if (state.isRecording) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    border = BorderStroke(1.dp, Color.Red)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🔴 Recording in progress... speak now",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.stopRecordingVoice() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text(
                                text = "⏹️ Stop Recording",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (state.recordedAudioPath != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        // Playback Header Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.togglePlayVoice() },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = AddMemoryMintBg)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (state.isPlayingVoice) "⏸️" else "▶",
                                    fontSize = 16.sp,
                                    color = AddMemoryTealPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (state.isPlayingVoice) "Playing recorded voice... (tap to pause)" else "Voice Note Recorded · ${state.recordedVoiceDuration ?: "0:15"} (tap to listen)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AddMemoryTextDark
                                )
                            }
                        }

                        if (state.isVoiceSaved) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AddMemoryMintBg
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(text = "✓", fontSize = 13.sp, color = AddMemoryTealPrimary, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Voice note saved to Voice Memos",
                                        fontSize = 12.sp,
                                        color = AddMemoryTealPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Full-width prominent Save Voice button
                        Button(
                            onClick = { viewModel.saveVoiceRecording() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isVoiceSaved) AddMemoryMintBg else AddMemoryTealPrimary
                            ),
                            enabled = !state.isVoiceSaved
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = if (state.isVoiceSaved) "✓" else "💾", fontSize = 16.sp)
                                Text(
                                    text = if (state.isVoiceSaved) "Voice Saved to Voice Memos" else "Save Voice Recording",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.isVoiceSaved) AddMemoryTealPrimary else Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Retake and Delete options side by side with plenty of room
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                    viewModel.retakeVoiceRecording()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AddMemoryTealPrimary),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🔄", fontSize = 14.sp)
                                    Text(
                                        text = "Retake Voice",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AddMemoryTealPrimary
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { viewModel.deleteVoiceRecording() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFE57373)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFFEBEE)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "🗑️", fontSize = 14.sp)
                                    Text(
                                        text = "Delete Voice",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFC62828)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🎙️", fontSize = 16.sp)
                        Text(
                            text = "Record Voice Note",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AddMemoryTealPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(text = state.mediaStatusText, fontSize = 11.sp, color = AddMemoryTextGray)

            Spacer(modifier = Modifier.height(20.dp))

            // Bottom Action Buttons Row (Cancel & Save Memory)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Text(text = "Cancel", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AddMemoryTextDark)
                }

                Button(
                    onClick = {
                        viewModel.saveMemory()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AddMemoryTealPrimary)
                ) {
                    Text(text = "Save Memory", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun AddMemoryBottomBar(selectedTab: Int) {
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
            AddMemoryBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0)
            AddMemoryBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1)
            AddMemoryBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2)
            AddMemoryBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3)
        }
    }
}

@Composable
fun AddMemoryBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) AddMemoryMintBg.copy(alpha = 0.6f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) AddMemoryTealPrimary else AddMemoryTextGray
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AddMemoryScreenPreview() {
    MindbridgeTheme {
        AddMemoryScreen()
    }
}
