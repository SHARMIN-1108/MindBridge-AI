package com.example.mindbridge.ui.profile

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

// Glassy Surface Design Tokens (Frosted Mint Glass over Deep Teal)
private val GlassyCardBackgroundBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF).copy(alpha = 0.85f),
        Color(0xFFDCF1EB).copy(alpha = 0.68f)
    )
)
private val GlassyCardBorderBrush = androidx.compose.ui.graphics.Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.95f),
        Color(0xFF72D8CB).copy(alpha = 0.70f),
        Color.White.copy(alpha = 0.45f)
    )
)
private val GlassyTileBackgroundBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.92f),
        Color(0xFFE8F6F2).copy(alpha = 0.80f)
    )
)
private val GlassyTileBorder = Color(0xFF72D8CB).copy(alpha = 0.60f)

// Consistent readable dark teal typography inside cards
private val GlassyTextDark = Color(0xFF0F3B36)       // Rich Deep Teal (High Contrast)
private val GlassyTextMedium = Color(0xFF1E524B)     // Legible Dark Teal
private val GlassyTextMuted = Color(0xFF336860)      // Legible Muted Teal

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

    var profileBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(state.profilePicture) {
        val raw = state.profilePicture
        profileBitmap = if (raw.isNullOrBlank()) {
            null
        } else {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    if (raw.startsWith("content://") || raw.startsWith("file://")) {
                        context.contentResolver.openInputStream(Uri.parse(raw))?.use {
                            BitmapFactory.decodeStream(it)?.asImageBitmap()
                        }
                    } else {
                        val cleanRel = raw.trimStart('/')
                        val candidates = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                            listOf(raw)
                        } else {
                            val activeHost = com.example.mindbridge.data.local.MindBridgePrefs.getActiveBaseUrl()
                                ?.takeIf { it.isNotBlank() }
                            listOfNotNull(
                                activeHost?.let { "http://$it/MindBridge_backend/$cleanRel" },
                                "http://127.0.0.1/MindBridge_backend/$cleanRel",
                                "http://172.23.53.198/MindBridge_backend/$cleanRel"
                            ).distinct()
                        }
                        var decoded: androidx.compose.ui.graphics.ImageBitmap? = null
                        for (urlStr in candidates) {
                            try {
                                val conn = java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection
                                conn.connectTimeout = 2500
                                conn.readTimeout = 4000
                                conn.inputStream.use { stream ->
                                    decoded = BitmapFactory.decodeStream(stream)?.asImageBitmap()
                                }
                                conn.disconnect()
                                if (decoded != null) break
                            } catch (_: Throwable) {}
                        }
                        decoded
                    }
                } catch (_: Throwable) {
                    null
                }
            }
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
        containerColor = Color.Transparent,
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
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = state.screenTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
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
                        color = Color(0xFFB8F0E5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Profile Avatar (Only opens gallery when editing own profile is unlocked)
            val canEditOwnProfile = state.patientId == null
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(GlassyCardBackgroundBrush)
                    .border(2.dp, GlassyCardBorderBrush, CircleShape)
                    .clickable(enabled = canEditOwnProfile && state.isEditingProfile) {
                        galleryLauncher.launch("image/*")
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = profileBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Profile Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(text = "👤", fontSize = 40.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (canEditOwnProfile) {
                Text(
                    text = when {
                        state.isEditingProfile && profileBitmap != null -> "Tap photo to change · [Delete Photo below]"
                        state.isEditingProfile -> "Tap icon to upload photo from gallery"
                        else -> "Tap 'Edit Profile' below to unlock editing & photo upload"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB8F0E5),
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
                color = Color.White
            )

            if (state.isCaregiverAccount) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .background(GlassyCardBackgroundBrush)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Caregiver Account · " + state.userRole.ifBlank { "Primary Caregiver" },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                    }
                }
            } else if (state.isPatientProfile) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .background(GlassyCardBackgroundBrush)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Approved Connection · " + (state.relationshipTitle ?: "Care Recipient"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (state.isCaregiverAccount) {
                // Caregiver Account Details Card (Glassy frosted container)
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
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Account Details",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Email", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = GlassyTextMedium)
                            Text(
                                text = state.email.ifBlank { "varshni2985@gmail.com" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GlassyTextDark
                            )
                        }
                        HorizontalDivider(color = Color(0xFF72D8CB).copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Phone Number", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = GlassyTextMedium)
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

                // Assigned Patient Card (Glassy frosted container)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassyCardBackgroundBrush)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(GlassyTileBackgroundBrush, CircleShape)
                                .border(1.dp, GlassyTileBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🩺", fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Assigned Care Recipient",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ProfileTealPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.assignedPatientName.ifBlank { "Not assigned yet" },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlassyTextDark
                            )
                            Text(
                                text = "Approved • Active Oversight",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlassyTextMedium
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Preferred Name & Age Card Container (Glassy frosted container)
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
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Name Field
                    Column {
                        Text(
                            text = if (state.isCaregiverAccount) "Caregiver Name" else "Preferred name · Used in greetings",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.preferredName,
                            onValueChange = { viewModel.onPreferredNameChanged(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter name", fontSize = 14.sp, color = GlassyTextMuted) },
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
                                unfocusedBorderColor = GlassyTileBorder,
                                focusedContainerColor = Color.White.copy(alpha = 0.90f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.72f),
                                focusedTextColor = GlassyTextDark,
                                unfocusedTextColor = GlassyTextDark,
                                cursorColor = ProfileTealPrimary
                            ),
                            singleLine = true
                        )
                    }

                    // Age Field
                    Column {
                        Text(
                            text = "Age",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = state.age,
                            onValueChange = { viewModel.onAgeChanged(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Enter age", fontSize = 14.sp, color = GlassyTextMuted) },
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
                                unfocusedBorderColor = GlassyTileBorder,
                                focusedContainerColor = Color.White.copy(alpha = 0.90f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.72f),
                                focusedTextColor = GlassyTextDark,
                                unfocusedTextColor = GlassyTextDark,
                                cursorColor = ProfileTealPrimary
                            ),
                            singleLine = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section Header: App preferences (Luminous white on deep teal background)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "App preferences",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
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
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable(onClick = onPreferencesClick),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GlassyCardBackgroundBrush)
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⭐ Things I Like (Personal Preferences)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                        Text(text = "→", fontSize = 16.sp, color = ProfileTealPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Option: People in My Life (Important People) - Patient Only
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable(onClick = onImportantPeopleClick),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GlassyCardBackgroundBrush)
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👥 People in My Life (Important People)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlassyTextDark
                        )
                        Text(text = "→", fontSize = 16.sp, color = ProfileTealPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Family connection option
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clickable(onClick = onFamilyConnectionClick),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GlassyCardBackgroundBrush)
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.isCaregiverAccount) "🤝 Connected Patients & Family" else "🤝 Manage Family Connection",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassyTextDark
                    )
                    Text(text = "→", fontSize = 16.sp, color = ProfileTealPrimary, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Open Full Settings Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clickable(onClick = onSettingsClick),
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, GlassyCardBorderBrush),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GlassyCardBackgroundBrush)
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open Full Settings",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileTealPrimary
                    )
                    Text(text = "⚙️", fontSize = 16.sp)
                }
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

            if (state.patientId == null) {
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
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
                    Text(text = icon, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ProfileTealPrimary)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlassyTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GlassyTextMedium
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
fun ProfileBottomBar(
    selectedTab: Int,
    onTabClick: (Int) -> Unit = {}
) {
    com.example.mindbridge.ui.common.GlassyBottomNavigationBar(
        selectedTab = 3,
        onHomeClick = { onTabClick(0) },
        onMemoriesClick = { onTabClick(1) },
        onActivitiesClick = { onTabClick(2) },
        onProfileClick = { onTabClick(3) }
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ProfileScreenPreview() {
    MindbridgeTheme {
        ProfileScreen()
    }
}
