package com.example.mindbridge.ui.memory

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val MemoryBackground get() = ThemeManager.appBackground
val MemoryTealPrimary get() = ThemeManager.primaryColor
val MemoryTextDark get() = ThemeManager.textDark
val MemoryTextGray get() = ThemeManager.textMuted
val MemoryMintBg get() = ThemeManager.cardMintBg
val MemoryCardBlueBg get() = ThemeManager.cardBlueBg

@Composable
fun MemoryScreen(
    viewModel: MemoryViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onAlbumClick: () -> Unit = {},
    onAddMemoryClick: () -> Unit = {},
    onMemoryDetailsClick: (String) -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.navigateToAlbum) {
        onAlbumClick()
        viewModel.resetNavigation()
    }
    if (state.navigateToAddMemory) {
        onAddMemoryClick()
        viewModel.resetNavigation()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MemoryBackground,
        bottomBar = {
            MemoryBottomBar(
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
            // Top Bar: Back arrow, "My Memory Journey", album icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                        Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "My Memory Journey",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White, CircleShape)
                        .shadow(1.dp, CircleShape)
                        .clickable { viewModel.openAlbum() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🖼️", fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtitle
            Text(
                text = state.subtitle,
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Timeline Items List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                state.memories.forEach { memory ->
                    TimelineMemoryItem(
                        memory = memory,
                        onDeleteClick = { viewModel.deleteMemory(memory.id) },
                        onMemoryClick = { onMemoryDetailsClick(memory.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Add a Memory Button
            Button(
                onClick = { viewModel.addMemory() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MemoryTealPrimary)
            ) {
                Text(
                    text = "+ Add a Memory",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun TimelineMemoryItem(
    memory: MemoryItem,
    onDeleteClick: () -> Unit,
    onMemoryClick: () -> Unit = {}
) {
    Column {
        // Date Header with timeline dot & Delete option
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(MemoryTealPrimary, CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = memory.date,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MemoryTextDark
                )
            }
            Text(
                text = "Delete",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MemoryTealPrimary,
                modifier = Modifier
                    .clickable(onClick = onDeleteClick)
                    .padding(bottom = 8.dp)
            )
        }

        // Memory Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp)
                .clickable(onClick = onMemoryClick),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Photo Thumbnail Box
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MemoryCardBlueBg),
                    contentAlignment = Alignment.Center
                ) {
                    val thumbEmoji = when (memory.id) {
                        "1" -> "🌳"
                        "2" -> "🎂"
                        "3" -> "🌊"
                        else -> "📸"
                    }
                    Text(text = thumbEmoji, fontSize = 32.sp)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = memory.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MemoryTextDark
                    )
                    Text(
                        text = memory.description,
                        fontSize = 12.sp,
                        color = MemoryTextGray,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "🖼️", fontSize = 12.sp)
                        Text(text = "🎙️", fontSize = 12.sp)
                        Text(
                            text = "0:24",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MemoryTextGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MemoryBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF00383C),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemoryBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
            MemoryBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
            MemoryBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
            MemoryBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
        }
    }
}

@Composable
fun MemoryBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) Color(0xFFD1ECE6) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color(0xFF004C4C) else Color(0xFFB8F0E5).copy(alpha = 0.75f)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MemoryScreenPreview() {
    MindbridgeTheme {
        MemoryScreen()
    }
}
