package com.example.mindbridge.ui.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val ProfileBackground get() = ThemeManager.appBackground
val ProfileTealPrimary get() = ThemeManager.primaryColor
val ProfileTextDark get() = ThemeManager.textDark
val ProfileTextGray get() = ThemeManager.textMuted
val ProfileCardBlueBg get() = ThemeManager.cardBlueBg
val ProfileMintBg get() = ThemeManager.cardMintBg

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onPreferencesClick: () -> Unit = {},
    onImportantPeopleClick: () -> Unit = {},
    onFamilyConnectionClick: () -> Unit = {},
    onTabClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onProfilePhotoSelected(uri.toString())
        }
    }

    val profileBitmap = remember(state.profilePicture) {
        if (!state.profilePicture.isNullOrBlank()) {
            try {
                val uri = Uri.parse(state.profilePicture)
                val inputStream = context.contentResolver.openInputStream(uri)
                BitmapFactory.decodeStream(inputStream)
                    ?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    if (state.navigateToSettings) {
        onSettingsClick()
        viewModel.resetNavigation()
    }

    // Text Size Dialog
    if (state.showTextSizeDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeTextSizeDialog() },
            title = { Text(text = "Choose Text Size", fontWeight = FontWeight.Bold, color = ProfileTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Small", "Normal", "Large", "Extra Large").forEach { size ->
                        val isSelected = state.textSizePreference.equals(size, ignoreCase = true)
                        Button(
                            onClick = { viewModel.setTextSize(size) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) ProfileTealPrimary else ProfileCardBlueBg
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isSelected) "✓ $size" else size,
                                color = if (isSelected) Color.White else ProfileTextDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.closeTextSizeDialog() }) { Text("Cancel", color = ProfileTextDark) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Sound & Voice Dialog
    if (state.showSoundDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeSoundDialog() },
            title = { Text(text = "Sound and Voice", fontWeight = FontWeight.Bold, color = ProfileTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Voice on • Gentle volume", "Voice on • High volume", "Voice off").forEach { sound ->
                        val isSelected = state.soundPreference.equals(sound, ignoreCase = true)
                        Button(
                            onClick = { viewModel.setSoundPreference(sound) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) ProfileTealPrimary else ProfileCardBlueBg
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isSelected) "✓ $sound" else sound,
                                color = if (isSelected) Color.White else ProfileTextDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.closeSoundDialog() }) { Text("Cancel", color = ProfileTextDark) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ProfileBackground,
        bottomBar = {
            ProfileBottomBar(selectedTab = state.selectedTab, onTabClick = onTabClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back arrow and Profile title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = ProfileTextDark, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = state.screenTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileTextDark
                )
            }

            if (state.errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Text(
                        text = state.errorMessage!!,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC62828),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (state.isLoading) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ProfileTealPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Loading profile...",
                        fontSize = 13.sp,
                        color = ProfileTextGray
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Profile Avatar (Only opens gallery when editing profile is unlocked)
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(ProfileCardBlueBg)
                    .clickable(enabled = !state.isPatientProfile && state.isEditingProfile) {
                        galleryLauncher.launch("image/*")
                    },
                contentAlignment = Alignment.Center
            ) {
                if (profileBitmap != null) {
                    Image(
                        bitmap = profileBitmap,
                        contentDescription = "Profile Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(text = "👤", fontSize = 36.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (!state.isPatientProfile) {
                Text(
                    text = when {
                        state.isEditingProfile && profileBitmap != null -> "Tap photo to change · [Delete Photo below]"
                        state.isEditingProfile -> "Tap icon to upload photo from gallery"
                        else -> "Tap 'Edit Profile' below to unlock editing & photo upload"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ProfileTealPrimary,
                    textAlign = TextAlign.Center
                )

                if (state.isEditingProfile && profileBitmap != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = { viewModel.removeProfilePhoto() }) {
                        Text(text = "Delete Photo", fontSize = 12.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = state.fullName,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ProfileTextDark
            )

            if (state.isCaregiverAccount) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ProfileMintBg
                ) {
                    Text(
                        text = "Caregiver Account · " + state.userRole.ifBlank { "Primary Caregiver" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ProfileTealPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } else if (state.isPatientProfile) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ProfileMintBg
                ) {
                    Text(
                        text = "Approved Connection · " + (state.relationshipTitle ?: "Care Recipient"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ProfileTealPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (state.isCaregiverAccount) {
                // Caregiver Account Details Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Account Details",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProfileTextDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Email", fontSize = 13.sp, color = ProfileTextGray)
                            Text(
                                text = state.email.ifBlank { "varshni2985@gmail.com" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProfileTextDark
                            )
                        }
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Phone Number", fontSize = 13.sp, color = ProfileTextGray)
                            Text(
                                text = state.phoneNumber.ifBlank { "+8801712345678" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProfileTealPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Assigned Patient Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfileCardBlueBg),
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
                                .size(44.dp)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🩺", fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Assigned Care Recipient",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ProfileTealPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.assignedPatientName.ifBlank { "Sharmin" },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProfileTextDark
                            )
                            Text(
                                text = "Approved • Active Oversight",
                                fontSize = 11.sp,
                                color = ProfileTextGray
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Preferred Name & Age Card Container (Available with Keypad Tick & OK button on both Patient & Caregiver)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Name Field with Keypad Tick (Done) action
                    Column {
                        Text(
                            text = if (state.isCaregiverAccount) "Caregiver Name" else "Preferred name · Used in greetings",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ProfileTextGray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.preferredName,
                            onValueChange = { viewModel.onPreferredNameChanged(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter name", fontSize = 14.sp, color = Color.Gray) },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    viewModel.saveName()
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ProfileTealPrimary,
                                unfocusedBorderColor = Color(0xFFD8E2DC),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                cursorColor = Color.Black
                            ),
                            singleLine = true
                        )
                    }

                    // Age Field with Keypad Tick (Done) action
                    Column {
                        Text(
                            text = "Age",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ProfileTextGray
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.age,
                            onValueChange = { viewModel.onAgeChanged(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter age", fontSize = 14.sp, color = Color.Gray) },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    viewModel.saveAge()
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ProfileTealPrimary,
                                unfocusedBorderColor = Color(0xFFD8E2DC),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                cursorColor = Color.Black
                            ),
                            singleLine = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section Header: My app preferences
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "App preferences",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileTextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preference Card 1: Text Size
            PreferenceCard(
                title = "Text Size",
                subtitle = state.textSizePreference,
                icon = "T",
                onEditClick = { viewModel.openTextSizeDialog() }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Preference Card 2: Sound and voice
            PreferenceCard(
                title = "Sound and voice",
                subtitle = state.soundPreference,
                icon = "🔊",
                onEditClick = { viewModel.openSoundDialog() }
            )

            if (!state.isCaregiverAccount) {
                Spacer(modifier = Modifier.height(10.dp))

                // Option: Things I Like (Personal Preferences) - Patient Only
                OutlinedButton(
                    onClick = onPreferencesClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "⭐ Things I Like (Personal Preferences)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ProfileTextDark)
                        Text(text = "→", fontSize = 16.sp, color = ProfileTealPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Option: People in My Life (Important People) - Patient Only
                OutlinedButton(
                    onClick = onImportantPeopleClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "👥 People in My Life (Important People)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ProfileTextDark)
                        Text(text = "→", fontSize = 16.sp, color = ProfileTealPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Family connection option
            OutlinedButton(
                onClick = onFamilyConnectionClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.isCaregiverAccount) "🤝 Connected Patients & Family" else "🤝 Manage Family Connection",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ProfileTextDark
                    )
                    Text(text = "→", fontSize = 16.sp, color = ProfileTealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Open Full Settings Button
            OutlinedButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
            ) {
                Text(
                    text = "Open Full Settings",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ProfileTealPrimary
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (state.successMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = ProfileMintBg)
                ) {
                    Text(
                        text = state.successMessage!!,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileTealPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (!state.isPatientProfile) {
                // Action Button: Edit Profile / Save Profile
                Button(
                    onClick = { viewModel.editProfile() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProfileTealPrimary)
                ) {
                    Text(
                        text = if (state.isEditingProfile) "Save Profile" else "Edit Profile",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PreferenceCard(
    title: String,
    subtitle: String,
    icon: String,
    onEditClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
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
                        .background(ProfileCardBlueBg, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = icon, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ProfileTealPrimary)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = ProfileTextGray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onEditClick,
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ProfileCardBlueBg),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
            ) {
                Text(text = "Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ProfileTextDark)
            }
        }
    }
}

@Composable
fun ProfileBottomBar(
    selectedTab: Int,
    onTabClick: (Int) -> Unit = {}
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
            ProfileBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = { onTabClick(0) })
            ProfileBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = { onTabClick(1) })
            ProfileBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = { onTabClick(2) })
            ProfileBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = { onTabClick(3) })
        }
    }
}

@Composable
fun ProfileBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) ProfileMintBg.copy(alpha = 0.6f) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) ProfileTealPrimary else ProfileTextGray
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ProfileScreenPreview() {
    MindbridgeTheme {
        ProfileScreen()
    }
}
