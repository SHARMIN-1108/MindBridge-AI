package com.example.mindbridge.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val HomeBackground get() = ThemeManager.appBackground
val HomeTealPrimary get() = ThemeManager.primaryColor
val HomeTextDark get() = ThemeManager.textDark
val HomeTextGray get() = ThemeManager.textMuted
val CardBlueBg = Color(0xFFE4EFF5)
val CardMintBg get() = ThemeManager.cardMintBg
val CardYellowBg get() = ThemeManager.cardYellowBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onScheduleClick: () -> Unit = {},
    onCompanionClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onMemoryClick: () -> Unit = {},
    onRemindersClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onDailyCheckInClick: () -> Unit = {},
    onFamilyUpdatesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            HomeBottomBar(
                selectedTab = state.selectedTab,
                onTabSelected = { viewModel.selectTab(it) },
                onHomeClick = {},
                onMemoryClick = onMemoryClick,
                onActivitiesClick = onGamesClick,
                onProfileClick = onProfileClick
            )
        },
        containerColor = HomeBackground
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.loadDashboardData() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Top Bar: MindBridge AI logo + Refresh button + notification bell
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .shadow(1.dp, RoundedCornerShape(8.dp))
                                .background(Color.White, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            HomeMiniLogo(modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MindBridge AI",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (ThemeManager.isRichDarkTeal) Color.White else HomeTextDark
                        )
                    }

                    // Notification Bell Icon Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, CircleShape)
                            .shadow(1.dp, CircleShape)
                            .clickable(onClick = onRemindersClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🔔", fontSize = 16.sp)
                    }
                }

            Spacer(modifier = Modifier.height(16.dp))

            // Date Header
            Text(
                text = state.dateText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (ThemeManager.isRichDarkTeal) ThemeManager.subtitleOnDark else HomeTextGray
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Greeting
            Text(
                text = "${state.greeting}, ${state.userName}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (ThemeManager.isRichDarkTeal) Color.White else HomeTextDark
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Subtitle
            Text(
                text = "Let's take today one moment at a time.",
                fontSize = 14.sp,
                color = if (ThemeManager.isRichDarkTeal) ThemeManager.subtitleOnDark else HomeTextGray
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Check-in Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDailyCheckInClick),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBlueBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌤️", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = "Daily Check-in", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HomeTextDark)
                            Text(text = "How are you feeling today?", fontSize = 12.sp, color = HomeTextGray)
                        }
                    }
                    Text(text = "Check in →", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = HomeTealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2x2 Grid of Feature Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureCard(
                        title = "AI Companion",
                        icon = "💬",
                        backgroundColor = CardBlueBg,
                        modifier = Modifier.weight(1f),
                        onClick = onCompanionClick
                    )
                    FeatureCard(
                        title = "Memory Journey",
                        icon = "🖼️",
                        backgroundColor = CardMintBg,
                        modifier = Modifier.weight(1f),
                        onClick = onMemoryClick
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureCard(
                        title = "Brain Games",
                        icon = "🧩",
                        backgroundColor = CardYellowBg,
                        modifier = Modifier.weight(1f),
                        onClick = onGamesClick
                    )
                    FeatureCard(
                        title = "Daily Schedule",
                        icon = "📅",
                        backgroundColor = CardBlueBg,
                        modifier = Modifier.weight(1f),
                        onClick = onScheduleClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Today's Reminders Section Header
            Text(
                text = "Today's Reminders",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (ThemeManager.isRichDarkTeal) Color.White else HomeTextDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Reminders Container Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRemindersClick),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.reminders.isEmpty()) {
                        Text(
                            text = "No reminders scheduled for today.",
                            fontSize = 13.sp,
                            color = HomeTextGray
                        )
                    } else {
                        state.reminders.forEach { reminder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleReminder(reminder.id) },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Checkbox icon box
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (reminder.isCompleted) HomeTealPrimary else Color.Transparent)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (reminder.isCompleted) HomeTealPrimary else HomeTextGray,
                                                shape = RoundedCornerShape(6.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (reminder.isCompleted) {
                                            Text(text = "✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = reminder.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = HomeTextDark
                                    )
                                }
                                Text(
                                    text = reminder.time,
                                    fontSize = 12.sp,
                                    color = HomeTextGray
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Family Updates Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onFamilyUpdatesClick),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardYellowBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "💌", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = "Family Updates", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HomeTextDark)
                            Text(text = "Recent moments and messages from loved ones", fontSize = 12.sp, color = HomeTextGray)
                        }
                    }
                    Text(text = "View →", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = HomeTealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Motivation / Progress Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardMintBg)
                    .clickable(onClick = onGamesClick)
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "A lovely start to your day",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HomeTextDark
                        )
                        Text(
                            text = "${state.completedCount} of ${state.totalCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = HomeTextGray
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    // Progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.6f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(state.completedCount.toFloat() / state.totalCount.toFloat())
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(HomeTealPrimary)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
        }
    }
}

@Composable
fun FeatureCard(
    title: String,
    icon: String,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(100.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = icon, fontSize = 20.sp)
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = HomeTextDark
            )
        }
    }
}

@Composable
fun HomeBottomBar(
    selectedTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit,
    onHomeClick: () -> Unit,
    onMemoryClick: () -> Unit,
    onActivitiesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (ThemeManager.isRichDarkTeal) Color(0xFF00383C) else Color.White,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarItem(
                icon = "🏠",
                label = "Home",
                isSelected = selectedTab == HomeTab.HOME,
                onClick = {
                    onTabSelected(HomeTab.HOME)
                    onHomeClick()
                }
            )
            BottomBarItem(
                icon = "🖼️",
                label = "Memories",
                isSelected = selectedTab == HomeTab.MEMORIES,
                onClick = {
                    onTabSelected(HomeTab.MEMORIES)
                    onMemoryClick()
                }
            )
            BottomBarItem(
                icon = "🧩",
                label = "Activities",
                isSelected = selectedTab == HomeTab.ACTIVITIES,
                onClick = {
                    onTabSelected(HomeTab.ACTIVITIES)
                    onActivitiesClick()
                }
            )
            BottomBarItem(
                icon = "👤",
                label = "Profile",
                isSelected = selectedTab == HomeTab.PROFILE,
                onClick = {
                    onTabSelected(HomeTab.PROFILE)
                    onProfileClick()
                }
            )
        }
    }
}

@Composable
fun BottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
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
            color = if (isSelected) {
                if (ThemeManager.isRichDarkTeal) Color(0xFF004C4C) else HomeTealPrimary
            } else {
                if (ThemeManager.isRichDarkTeal) Color(0xFFD1ECE6) else HomeTextGray
            }
        )
    }
}

@Composable
fun HomeMiniLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leafPath = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.88f, h * 0.12f, w * 0.95f, h * 0.58f, w * 0.50f, h * 0.90f)
            cubicTo(w * 0.05f, h * 0.58f, w * 0.12f, h * 0.12f, w * 0.50f, h * 0.12f)
            close()
        }
        drawPath(path = leafPath, color = HomeTealPrimary)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    MindbridgeTheme {
        HomeScreen()
    }
}
