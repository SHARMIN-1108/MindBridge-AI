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
                selectedTab = HomeTab.HOME,
                onTabSelected = {},
                onHomeClick = { viewModel.loadDashboardData() },
                onMemoryClick = onMemoryClick,
                onActivitiesClick = onGamesClick,
                onProfileClick = onProfileClick
            )
        },
        containerColor = Color.Transparent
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
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, ThemeManager.glassyTileBorder),
                            shadowElevation = 2.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ThemeManager.glassyTileBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                HomeMiniLogo(modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "MindBridge AI",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Notification Bell Icon Button
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(onClick = onRemindersClick),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, ThemeManager.glassyTileBorder),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ThemeManager.glassyTileBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🔔", fontSize = 16.sp)
                        }
                    }
                }

            Spacer(modifier = Modifier.height(16.dp))

            // Date Header
            Text(
                text = state.dateText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ThemeManager.subtitleOnDark
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Greeting
            Text(
                text = "${state.greeting}, ${state.userName}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = ThemeManager.headerTextOnDark
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Subtitle
            Text(
                text = "Let's take today one moment at a time.",
                fontSize = 14.sp,
                color = ThemeManager.subtitleOnDark
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Check-in Card (Glassy frosted container)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDailyCheckInClick),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(ThemeManager.glassyTileBackground, RoundedCornerShape(12.dp))
                                .border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🌤️", fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = "Daily Check-in", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                            Text(text = "How are you feeling today?", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ThemeManager.glassyTextMedium)
                        }
                    }
                    Text(text = "Check in →", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HomeTealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2x2 Grid of Feature Cards (Glassy frosted containers)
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
                color = Color.White
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Reminders Container Card (Glassy frosted container)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRemindersClick),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.reminders.isEmpty()) {
                        Text(
                            text = "No reminders scheduled for today.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ThemeManager.glassyTextMedium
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
                                                color = if (reminder.isCompleted) HomeTealPrimary else ThemeManager.glassyTileBorder,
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
                                        fontWeight = FontWeight.Bold,
                                        color = ThemeManager.glassyTextDark
                                    )
                                }
                                Text(
                                    text = reminder.time,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ThemeManager.glassyTextMedium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Family Updates Card (Glassy frosted container)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onFamilyUpdatesClick),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(ThemeManager.glassyTileBackground, RoundedCornerShape(12.dp))
                                .border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "💌", fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = "Family Updates", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                            Text(text = "Recent moments and messages from loved ones", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ThemeManager.glassyTextMedium)
                        }
                    }
                    Text(text = "View →", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = HomeTealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Motivation / Progress Card (Glassy frosted container)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onGamesClick),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "A lovely start to your day",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark
                        )
                        Text(
                            text = "${state.completedCount} of ${state.totalCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    // Progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFB8F0E5).copy(alpha = 0.40f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (state.totalCount > 0) state.completedCount.toFloat() / state.totalCount.toFloat() else 0f)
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
    Surface(
        modifier = modifier
            .height(112.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ThemeManager.glassyCardBackground)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(ThemeManager.glassyTileBackground, RoundedCornerShape(12.dp))
                    .border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 20.sp)
            }
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ThemeManager.glassyTextDark,
                lineHeight = 18.sp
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
    com.example.mindbridge.ui.common.GlassyBottomNavigationBar(
        selectedTab = 0,
        onHomeClick = {
            onTabSelected(HomeTab.HOME)
            onHomeClick()
        },
        onMemoriesClick = onMemoryClick,
        onActivitiesClick = onActivitiesClick,
        onProfileClick = onProfileClick
    )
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
