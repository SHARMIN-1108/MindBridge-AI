package com.example.mindbridge.ui.support

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val SupportBackground get() = ThemeManager.appBackground
val SupportTealPrimary get() = ThemeManager.primaryColor
val SupportTextDark get() = ThemeManager.textDark
val SupportTextGray get() = ThemeManager.textMuted
val SupportMintBg get() = ThemeManager.cardMintBg
val SupportYellowBg get() = ThemeManager.cardYellowBg

@Composable
fun SupportScreen(
    viewModel: SupportViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onViewContactsClick: () -> Unit = {},
    onHelpfulInfoClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            SupportBottomBar(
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
            // Top Bar: Back arrow and "Help and Support" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Help and Support",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Header Icon
            Text(text = "🤝", fontSize = 28.sp)

            Spacer(modifier = Modifier.height(8.dp))

            // Main Header & Subtitle
            Text(
                text = state.headerTitle,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                lineHeight = 30.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.subtitle,
                fontSize = 14.sp,
                color = Color(0xFFB8F0E5),
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Action Buttons
            Button(
                onClick = {
                    viewModel.callCaregiver()
                    val phoneToCall = state.emergencyContact.phone.trim().ifEmpty { "+8801712345678" }
                    if (phoneToCall.isNotEmpty()) {
                        try {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneToCall"))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Could not open dialer: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "No caregiver phone number available", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SupportTealPrimary)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📞", fontSize = 16.sp)
                    Text(text = "Call My Caregiver", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    viewModel.viewContacts()
                    onViewContactsClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, Color(0xFF72D8CB)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = ThemeManager.glassyInputContainerFocused)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📖", fontSize = 16.sp, color = SupportTealPrimary)
                    Text(text = "View Important Contacts", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onHelpfulInfoClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, Color(0xFF72D8CB)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = ThemeManager.glassyInputContainerFocused)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "ℹ️", fontSize = 16.sp, color = SupportTealPrimary)
                    Text(text = "Helpful Information & Guides", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Emergency Contact Card (white bg)
            Card(
                onClick = {
                    val phoneToCall = state.emergencyContact.phone.trim().ifEmpty { "+8801712345678" }
                    if (phoneToCall.isNotEmpty()) {
                        try {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneToCall"))
                            context.startActivity(intent)
                        } catch (_: Exception) {}
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Designated Caregiver / Primary Contact",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = ThemeManager.glassyTextMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.emergencyContact.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeManager.glassyTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.emergencyContact.phone,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SupportTealPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.emergencyContact.note,
                        fontSize = 12.sp,
                        color = ThemeManager.glassyTextMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Notice Card (yellow bg)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SupportYellowBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = state.noticeTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = SupportTextDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.noticeText,
                        fontSize = 12.sp,
                        color = SupportTextGray,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SupportBottomBar(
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
            SupportBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
            SupportBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
            SupportBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
            SupportBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
        }
    }
}

@Composable
fun SupportBottomBarItem(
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
fun SupportScreenPreview() {
    MindbridgeTheme {
        SupportScreen()
    }
}
