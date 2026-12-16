package com.example.mindbridge.ui.schedule

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val ScheduleBackground get() = ThemeManager.appBackground
val ScheduleTealPrimary get() = ThemeManager.primaryColor
val ScheduleTextDark get() = ThemeManager.textDark
val ScheduleTextGray get() = ThemeManager.textMuted
val ScheduleMintBg get() = ThemeManager.cardMintBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onRemindersClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshDateAndRoutines()
    }

    if (state.navigateToReminders) {
        onRemindersClick()
        viewModel.resetNavigation()
    }

    // Calendar Info Dialog
    if (state.showCalendarDialog) {
        val currentMonthYear = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
        AlertDialog(
            onDismissRequest = { viewModel.closeCalendarDialog() },
            title = { Text(text = "Calendar & Schedule", fontWeight = FontWeight.Bold, color = ScheduleTextDark) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "Current Month: $currentMonthYear", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ScheduleTealPrimary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "Today's Date:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ScheduleTextGray)
                    Text(text = state.dateText, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ScheduleTextDark)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "You have ${state.items.size} routine items scheduled for today. Tap '+ Add Custom Routine' to add more.", fontSize = 13.sp, color = ScheduleTextDark)
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.closeCalendarDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = ScheduleTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Got it", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Add Custom Routine Dialog
    if (state.showAddRoutineDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeAddRoutineDialog() },
            title = { Text(text = "Add Custom Routine", fontWeight = FontWeight.Bold, color = ScheduleTextDark) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Routine Title", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ScheduleTextDark)
                    OutlinedTextField(
                        value = state.newRoutineTitle,
                        onValueChange = { viewModel.onNewTitleChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ScheduleTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. Garden watering") },
                        singleLine = true
                    )

                    Text(text = "Time (e.g. 9:00 AM)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ScheduleTextDark)
                    OutlinedTextField(
                        value = state.newRoutineTime,
                        onValueChange = { viewModel.onNewTimeChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ScheduleTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        singleLine = true
                    )

                    Text(text = "Time of Day", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ScheduleTextDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutinePeriod.values().forEach { period ->
                            val isSelected = state.newRoutinePeriod == period
                            Button(
                                onClick = { viewModel.onNewPeriodSelected(period) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) ScheduleTealPrimary else Color(0xFFE4EFF5))
                            ) {
                                Text(
                                    text = period.name.lowercase().replaceFirstChar { it.uppercase() },
                                    fontSize = 11.sp,
                                    color = if (isSelected) Color.White else ScheduleTextDark
                                )
                            }
                        }
                    }
                    state.errorMessage?.let { err ->
                        Text(
                            text = err,
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        android.util.Log.d("ScheduleDiag", "ScheduleScreen: Save button clicked for routine '${state.newRoutineTitle}'")
                        viewModel.saveNewRoutine()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ScheduleTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Add", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeAddRoutineDialog() }) {
                    Text(text = "Cancel", color = ScheduleTextDark)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            ScheduleBottomBar(
                onHomeClick = onHomeClick,
                onMemoriesClick = onMemoriesClick,
                onActivitiesClick = onActivitiesClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.refreshDateAndRoutines() },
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
                // Top Bar: Back arrow, "My Daily Routine", Refresh button, Calendar icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                            Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "My Daily Routine",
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
                            .clickable { viewModel.openCalendarDialog() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "📅", fontSize = 16.sp)
                    }
                }

            Spacer(modifier = Modifier.height(16.dp))

            // Date & Subtitle (Real-time live current date)
            Text(
                text = state.dateText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB8F0E5)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = state.subtitleText,
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5).copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (state.items.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ThemeManager.glassyCardBackground)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "📌", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No routines added yet.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap '+ Add Custom Routine' below to create your own schedule at your own pace.",
                            fontSize = 13.sp,
                            color = ThemeManager.glassyTextMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Routine Sections grouped by period
                val periods = listOf(
                    RoutinePeriod.MORNING to "Morning",
                    RoutinePeriod.AFTERNOON to "Afternoon",
                    RoutinePeriod.EVENING to "Evening"
                )

                periods.forEach { (period, periodTitle) ->
                    val periodItems = state.items.filter { it.period == period }
                    if (periodItems.isNotEmpty()) {
                        RoutineSection(
                            title = periodTitle,
                            items = periodItems,
                            onItemClick = { viewModel.toggleItem(it) },
                            onDeleteClick = { viewModel.deleteRoutine(it) }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Add Custom Routine Button
            Button(
                onClick = { viewModel.openAddRoutineDialog() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ScheduleTealPrimary)
            ) {
                Text(
                    text = "+ Add Custom Routine",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Add Reminder Button
            OutlinedButton(
                onClick = { viewModel.addReminder() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, Color(0xFF72D8CB)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = ThemeManager.glassyInputContainerFocused)
            ) {
                Text(
                    text = "+ Add Reminder",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ThemeManager.glassyTextDark
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
}

@Composable
fun RoutineSection(
    title: String,
    items: List<RoutineItem>,
    onItemClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit
) {
    Column {
        // Section Header with timeline icon/dot
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(ScheduleTealPrimary, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        // Items list
        Column(
            modifier = Modifier.padding(start = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                RoutineCard(
                    item = item,
                    onClick = { onItemClick(item.id) },
                    onDelete = { onDeleteClick(item.id) }
                )
            }
        }
    }
}

@Composable
fun RoutineCard(
    item: RoutineItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ThemeManager.glassyCardBackground)
            .border(
                BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Icon for routine item
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(ThemeManager.glassyTileBackground, RoundedCornerShape(10.dp))
                        .border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "📌", fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.time,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = ThemeManager.glassyTextMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeManager.glassyTextDark
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDelete) {
                    Text(text = "Delete", fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.width(4.dp))
                // Checkbox indicator
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (item.isCompleted) ScheduleTealPrimary else Color.Transparent)
                        .border(
                            width = 1.5.dp,
                            color = if (item.isCompleted) ScheduleTealPrimary else Color(0xFF72D8CB),
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isCompleted) {
                        Text(text = "✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleBottomBar(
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
            ScheduleBottomBarItem(icon = "🏠", label = "Home", isSelected = true, onClick = onHomeClick)
            ScheduleBottomBarItem(icon = "🖼️", label = "Memories", isSelected = false, onClick = onMemoriesClick)
            ScheduleBottomBarItem(icon = "🧩", label = "Activities", isSelected = false, onClick = onActivitiesClick)
            ScheduleBottomBarItem(icon = "👤", label = "Profile", isSelected = false, onClick = onProfileClick)
        }
    }
}

@Composable
fun ScheduleBottomBarItem(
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
fun ScheduleScreenPreview() {
    MindbridgeTheme {
        ScheduleScreen()
    }
}
