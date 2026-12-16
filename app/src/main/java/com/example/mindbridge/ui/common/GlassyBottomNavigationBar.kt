package com.example.mindbridge.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindbridge.ui.theme.ThemeManager

/**
 * Shared floating glassy bottom navigation bar for all 4 main dashboard tabs:
 * 0 = Home, 1 = Memories, 2 = Activities, 3 = Profile.
 */
@Composable
fun GlassyBottomNavigationBar(
    selectedTab: Int,
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.2.dp, ThemeManager.glassyNavBarBorder, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ThemeManager.glassyNavBarBackground)
                    .padding(vertical = 8.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassyNavItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
                GlassyNavItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
                GlassyNavItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
                GlassyNavItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
            }
        }
    }
}

@Composable
private fun GlassyNavItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) ThemeManager.navPillSelectedBg.copy(alpha = 0.85f) else Color.Transparent)
            .then(
                if (isSelected) Modifier.border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(16.dp))
                else Modifier
            )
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
