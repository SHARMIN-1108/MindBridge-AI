package com.example.mindbridge.ui.reminders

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MidnightBluePalette
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val RemindersBackground get() = ThemeManager.appBackground
val RemindersTealPrimary get() = ThemeManager.primaryColor
val RemindersTextDark get() = ThemeManager.textDark
val RemindersTextGray get() = ThemeManager.textMuted
val RemindersMintBg get() = ThemeManager.cardMintBg
val RemindersCardBg = Color.White
val RemindersMissedBg = Color(0xFFFFEBEE)
val RemindersMissedText = Color(0xFFC62828)
private val DialogContainerColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.CardSurface else Color.White
private val DialogFieldContainerColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElevatedSurface else Color.White
private val DialogFieldBorderColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElectricBlue.copy(alpha = 0.45f) else Color(0xFFD8E2DC)
private val DialogChipUnselectedColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElevatedSurface else Color(0xFFECEFF1)
private val DialogTextDark
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.PrimaryText else Color(0xFF1A252C)
private val DialogPlaceholderColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.SecondaryText else Color(0xFF6B7C85)
private val EditButtonContainerColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElevatedSurface else Color.White.copy(alpha = 0.92f)
private val EditButtonBorderColor
    get() = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElectricBlue.copy(alpha = 0.55f) else Color(0xFF72D8CB).copy(alpha = 0.6f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    val showTimePicker: (String, (String) -> Unit) -> Unit = { initialTimeStr, onTimeSelected ->
        val cal = java.util.Calendar.getInstance()
        val regex = Regex("""(\d{1,2})[:.](\d{2})\s*(AM|PM)?""", RegexOption.IGNORE_CASE)
        val match = regex.find(initialTimeStr)
        var initHour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        var initMin = cal.get(java.util.Calendar.MINUTE)
        if (match != null) {
            val h = match.groupValues[1].toIntOrNull() ?: initHour
            val m = match.groupValues[2].toIntOrNull() ?: initMin
            val ampm = match.groupValues[3].uppercase()
            initHour = if (ampm == "PM" && h < 12) h + 12 else if (ampm == "AM" && h == 12) 0 else h
            initMin = m
        }
        android.app.TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val ampm = if (hourOfDay >= 12) "PM" else "AM"
                val displayHour = when {
                    hourOfDay > 12 -> hourOfDay - 12
                    hourOfDay == 0 -> 12
                    else -> hourOfDay
                }
                val formatted = String.format(java.util.Locale.getDefault(), "%d:%02d %s", displayHour, minute, ampm)
                onTimeSelected(formatted)
            },
            initHour,
            initMin,
            false
        ).show()
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshReminders()
    }

    // Add Reminder Dialog
    if (state.showAddDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeAddDialog() },
            title = { Text(text = "Add New Reminder", fontWeight = FontWeight.Bold, color = DialogTextDark) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Reminder Title", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                    OutlinedTextField(
                        value = state.newTitle,
                        onValueChange = { viewModel.onNewTitleChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RemindersTealPrimary,
                            unfocusedBorderColor = DialogFieldBorderColor,
                            focusedContainerColor = DialogFieldContainerColor,
                            unfocusedContainerColor = DialogFieldContainerColor,
                            focusedTextColor = DialogTextDark,
                            unfocusedTextColor = DialogTextDark,
                            cursorColor = DialogTextDark
                        ),
                        placeholder = { Text("e.g. Morning walk, Doctor visit", color = DialogPlaceholderColor) },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Time", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                        Text(
                            text = "🕒 Pick with Clock",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RemindersTealPrimary,
                            modifier = Modifier
                                .clickable { showTimePicker(state.newTime) { viewModel.onNewTimeChanged(it) } }
                                .padding(vertical = 2.dp, horizontal = 4.dp)
                        )
                    }

                    OutlinedTextField(
                        value = state.newTime,
                        onValueChange = { viewModel.onNewTimeChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RemindersTealPrimary,
                            unfocusedBorderColor = DialogFieldBorderColor,
                            focusedContainerColor = DialogFieldContainerColor,
                            unfocusedContainerColor = DialogFieldContainerColor,
                            focusedTextColor = DialogTextDark,
                            unfocusedTextColor = DialogTextDark,
                            cursorColor = DialogTextDark
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showTimePicker(state.newTime) { viewModel.onNewTimeChanged(it) } }) {
                                Text("🕒", fontSize = 16.sp)
                            }
                        },
                        placeholder = { Text("e.g. 10:00 AM or 1:30 PM", color = DialogPlaceholderColor) },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val isAm = state.newTime.contains("AM", ignoreCase = true)
                            val isPm = state.newTime.contains("PM", ignoreCase = true) || (!isAm && state.newTime.isNotBlank())
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setNewTimeAmPm("AM") },
                                color = if (isAm) RemindersTealPrimary else DialogChipUnselectedColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "AM",
                                    fontSize = 12.sp,
                                    fontWeight = if (isAm) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isAm) Color.White else DialogTextDark,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setNewTimeAmPm("PM") },
                                color = if (isPm) RemindersTealPrimary else DialogChipUnselectedColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "PM",
                                    fontSize = 12.sp,
                                    fontWeight = if (isPm) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isPm) Color.White else DialogTextDark,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = "⏰ ${RemindersViewModel.normalizeUserTimeInput(state.newTime)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RemindersTealPrimary
                        )
                    }

                    Text(text = "Reminder Type / Repeat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val repeatOptions = listOf("None" to "One-time", "Daily" to "Daily", "Weekly" to "Weekly")
                        repeatOptions.forEach { (typeKey, label) ->
                            val isSelected = state.newRepeatType.equals(typeKey, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.onNewRepeatTypeChanged(typeKey) },
                                color = if (isSelected) RemindersTealPrimary else DialogChipUnselectedColor,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else DialogTextDark,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (state.newRepeatType.equals("None", ignoreCase = true)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Schedule for Today?", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = DialogTextDark)
                            Switch(
                                checked = state.newIsToday,
                                onCheckedChange = { viewModel.onNewIsTodayChanged(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = RemindersTealPrimary,
                                    uncheckedThumbColor = Color(0xFF546E7A),
                                    uncheckedTrackColor = Color(0xFFCFD8DC)
                                )
                            )
                        }

                        if (!state.newIsToday) {
                            Text(text = "Date (e.g. Tomorrow, 28 Nov 2026)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                            OutlinedTextField(
                                value = state.newDateNote,
                                onValueChange = { viewModel.onNewDateNoteChanged(it) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RemindersTealPrimary,
                                    unfocusedBorderColor = DialogFieldBorderColor,
                                    focusedContainerColor = DialogFieldContainerColor,
                                    unfocusedContainerColor = DialogFieldContainerColor,
                                    focusedTextColor = DialogTextDark,
                                    unfocusedTextColor = DialogTextDark,
                                    cursorColor = DialogTextDark
                                ),
                                singleLine = true
                            )
                        }
                    } else if (state.newRepeatType.equals("Daily", ignoreCase = true)) {
                        Text(
                            text = "💡 Will appear every day at ${state.newTime} automatically.",
                            fontSize = 12.sp,
                            color = RemindersTealPrimary
                        )
                    } else if (state.newRepeatType.equals("Weekly", ignoreCase = true)) {
                        Text(
                            text = "💡 Will repeat weekly on its scheduled day at ${state.newTime}.",
                            fontSize = 12.sp,
                            color = RemindersTealPrimary
                        )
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
                    onClick = { viewModel.saveNewReminder() },
                    colors = ButtonDefaults.buttonColors(containerColor = RemindersTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Add Reminder", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeAddDialog() }) {
                    Text(text = "Cancel", color = DialogTextDark, fontWeight = FontWeight.Medium)
                }
            },
            containerColor = DialogContainerColor,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Advanced Edit Dialog
    if (state.editingReminderId != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelEditing() },
            title = { Text(text = "Edit Reminder Details", fontWeight = FontWeight.Bold, color = DialogTextDark) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Reminder Title", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                    OutlinedTextField(
                        value = state.editingReminderTitle,
                        onValueChange = { viewModel.onEditingTitleChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RemindersTealPrimary,
                            unfocusedBorderColor = DialogFieldBorderColor,
                            focusedContainerColor = DialogFieldContainerColor,
                            unfocusedContainerColor = DialogFieldContainerColor,
                            focusedTextColor = DialogTextDark,
                            unfocusedTextColor = DialogTextDark,
                            cursorColor = DialogTextDark
                        ),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Time", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                        Text(
                            text = "🕒 Pick with Clock",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RemindersTealPrimary,
                            modifier = Modifier
                                .clickable { showTimePicker(state.editingReminderTime) { viewModel.onEditingTimeChanged(it) } }
                                .padding(vertical = 2.dp, horizontal = 4.dp)
                        )
                    }

                    OutlinedTextField(
                        value = state.editingReminderTime,
                        onValueChange = { viewModel.onEditingTimeChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RemindersTealPrimary,
                            unfocusedBorderColor = DialogFieldBorderColor,
                            focusedContainerColor = DialogFieldContainerColor,
                            unfocusedContainerColor = DialogFieldContainerColor,
                            focusedTextColor = DialogTextDark,
                            unfocusedTextColor = DialogTextDark,
                            cursorColor = DialogTextDark
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showTimePicker(state.editingReminderTime) { viewModel.onEditingTimeChanged(it) } }) {
                                Text("🕒", fontSize = 16.sp)
                            }
                        },
                        placeholder = { Text("e.g. 10:00 AM or 1:30 PM", color = DialogPlaceholderColor) },
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val isAm = state.editingReminderTime.contains("AM", ignoreCase = true)
                            val isPm = state.editingReminderTime.contains("PM", ignoreCase = true) || (!isAm && state.editingReminderTime.isNotBlank())
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setEditingTimeAmPm("AM") },
                                color = if (isAm) RemindersTealPrimary else DialogChipUnselectedColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "AM",
                                    fontSize = 12.sp,
                                    fontWeight = if (isAm) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isAm) Color.White else DialogTextDark,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.setEditingTimeAmPm("PM") },
                                color = if (isPm) RemindersTealPrimary else DialogChipUnselectedColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "PM",
                                    fontSize = 12.sp,
                                    fontWeight = if (isPm) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isPm) Color.White else DialogTextDark,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = "⏰ ${RemindersViewModel.normalizeUserTimeInput(state.editingReminderTime)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RemindersTealPrimary
                        )
                    }

                    Text(text = "Repeat Type", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val repeatOptions = listOf("None" to "One-time", "Daily" to "Daily", "Weekly" to "Weekly")
                        repeatOptions.forEach { (typeKey, label) ->
                            val isSelected = state.editingReminderRepeatType.equals(typeKey, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.onEditingRepeatTypeChanged(typeKey) },
                                color = if (isSelected) RemindersTealPrimary else DialogChipUnselectedColor,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else DialogTextDark,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Mark as Completed?", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = DialogTextDark)
                        Switch(
                            checked = state.editingReminderIsCompleted,
                            onCheckedChange = { viewModel.onEditingCompletedChanged(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RemindersTealPrimary,
                                uncheckedThumbColor = Color(0xFF546E7A),
                                uncheckedTrackColor = Color(0xFFCFD8DC)
                            )
                        )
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
                    onClick = { viewModel.saveEditedReminder() },
                    colors = ButtonDefaults.buttonColors(containerColor = RemindersTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Save Changes", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewModel.deleteReminder(state.editingReminderId!!) }) {
                        Text(text = "Delete", color = Color.Red, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { viewModel.cancelEditing() }) {
                        Text(text = "Cancel", color = DialogTextDark, fontWeight = FontWeight.Medium)
                    }
                }
            },
            containerColor = DialogContainerColor,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            RemindersBottomBar(
                selectedTab = 0,
                onHomeClick = onHomeClick,
                onMemoriesClick = onMemoriesClick,
                onActivitiesClick = onActivitiesClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.refreshReminders() },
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
                // Top Bar: Back arrow and "My Reminders" title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                        Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "My Reminders",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

            Spacer(modifier = Modifier.height(14.dp))

            // Date & Subtitle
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

            state.errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Text(
                        text = err,
                        color = Color(0xFFC62828),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Optional Medication Filter Banner (when opened from AI Companion Medication button)
            if (state.medicationOnlyFilter) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = RemindersMintBg,
                    border = BorderStroke(1.dp, RemindersTealPrimary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💊 Showing Medication Reminders",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RemindersTealPrimary
                        )
                        TextButton(onClick = { viewModel.setMedicationFilter(false) }) {
                            Text("Show All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RemindersTealPrimary)
                        }
                    }
                }
            }

            // Filter Tabs: Today, Upcoming, History
            val baseList = if (state.medicationOnlyFilter) {
                state.reminders.filter { r ->
                    val t = r.title.lowercase()
                    t.contains("med") || t.contains("pill") || t.contains("tablet") ||
                        t.contains("dose") || t.contains("capsule") || t.contains("💊") ||
                        t.contains("prescription") || r.detailedStatus.contains("medication", ignoreCase = true)
                }
            } else {
                state.reminders
            }
            val todayReminders = baseList.filter { it.isToday && it.category != "history" }
            val upcomingReminders = baseList.filter { it.category == "upcoming" || (!it.isToday && it.category != "history") }
            val historyReminders = baseList.filter { it.category == "history" }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThemeManager.glassyTileBackground)
                    .border(1.dp, ThemeManager.glassyTileBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val tabs = listOf(
                    0 to "Today (${todayReminders.size})",
                    1 to "Upcoming (${upcomingReminders.size})",
                    2 to "History (${historyReminders.size})"
                )
                tabs.forEach { (index, title) ->
                    val isTabActive = state.selectedTab == index
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.selectTab(index) },
                        color = if (isTabActive) RemindersTealPrimary else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (isTabActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTabActive) Color.White else ThemeManager.glassyTextDark,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Content based on Selected Tab
            when (state.selectedTab) {
                0 -> {
                    // Today Tab
                    if (todayReminders.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ThemeManager.glassyCardBackground)
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = "No reminders scheduled for today.\nTap '+ Add Reminder' below to schedule one.",
                                    fontSize = 13.sp,
                                    color = ThemeManager.glassyTextMedium,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            todayReminders.forEach { reminder ->
                                ReminderCard(
                                    reminder = reminder,
                                    onToggleClick = { viewModel.toggleReminder(reminder.id) },
                                    onEditClick = { viewModel.startEditing(reminder.id) }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    // Upcoming Tab
                    if (upcomingReminders.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Text(
                                text = "No upcoming reminders scheduled.\nFuture one-time and weekly reminders will appear here.",
                                fontSize = 13.sp,
                                color = RemindersTextGray,
                                modifier = Modifier.padding(24.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            upcomingReminders.forEach { reminder ->
                                ReminderCard(
                                    reminder = reminder,
                                    onToggleClick = { viewModel.toggleReminder(reminder.id) },
                                    onEditClick = { viewModel.startEditing(reminder.id) }
                                )
                            }
                        }
                    }
                }
                2 -> {
                    // History Tab (Past Completed & Missed reminders from yesterday)
                    if (historyReminders.isEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Text(
                                text = "No past reminders in history.\nYesterday's completed and missed reminders will be kept here.",
                                fontSize = 13.sp,
                                color = RemindersTextGray,
                                modifier = Modifier.padding(24.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            historyReminders.forEach { reminder ->
                                ReminderHistoryCard(
                                    reminder = reminder,
                                    onEditClick = { viewModel.startEditing(reminder.id) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Add Reminder Button
            Button(
                onClick = { viewModel.openAddDialog() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RemindersTealPrimary)
            ) {
                Text(
                    text = "+ Add Reminder",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
}

@Composable
fun ReminderCard(
    reminder: ReminderItem,
    onToggleClick: () -> Unit = {},
    onEditClick: () -> Unit = {}
) {
    val isOverdue = com.example.mindbridge.utils.ReminderTimeUtils.isReminderOverdue(reminder)
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ThemeManager.glassyCardBackground)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Checkbox toggle
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (reminder.isCompleted) RemindersTealPrimary else Color.White.copy(alpha = 0.8f))
                        .border(
                            width = 1.5.dp,
                            color = if (reminder.isCompleted) RemindersTealPrimary else Color(0xFF72D8CB),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable(onClick = onToggleClick),
                    contentAlignment = Alignment.Center
                ) {
                    if (reminder.isCompleted) {
                        Text(text = "✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = reminder.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark
                        )
                        if (reminder.repeatType.equals("Daily", ignoreCase = true)) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Daily",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF2E7D32),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        } else if (reminder.repeatType.equals("Weekly", ignoreCase = true)) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Color(0xFFE3F2FD),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Weekly",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF1565C0),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!reminder.isCompleted && !reminder.acknowledgedAt.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Color(0xFFE0F2F1),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Seen",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF00695C),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isOverdue) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = RemindersMissedBg,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Overdue",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RemindersMissedText,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reminder.timeOrDate,
                        fontSize = 12.sp,
                        color = ThemeManager.glassyTextMedium
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onEditClick,
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EditButtonBorderColor),
                colors = ButtonDefaults.buttonColors(containerColor = EditButtonContainerColor),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Text(text = "Edit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DialogTextDark)
            }
        }
    }
}

@Composable
fun ReminderHistoryCard(
    reminder: ReminderItem,
    onEditClick: () -> Unit = {}
) {
    val isDone = reminder.isCompleted || reminder.detailedStatus.equals("Completed", ignoreCase = true)
    val cardBg = if (isDone) RemindersMintBg.copy(alpha = 0.5f) else RemindersMissedBg.copy(alpha = 0.7f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Status icon badge
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(if (isDone) RemindersTealPrimary else RemindersMissedText, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDone) "✓" else "✕",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = reminder.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = RemindersTextDark
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = if (isDone) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (isDone) "Completed" else "Missed",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) Color(0xFF2E7D32) else RemindersMissedText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reminder.timeOrDate,
                        fontSize = 12.sp,
                        color = RemindersTextGray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onEditClick,
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.9f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Text(text = "View", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RemindersTextDark)
            }
        }
    }
}

@Composable
fun RemindersBottomBar(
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
            RemindersBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
            RemindersBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
            RemindersBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
            RemindersBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
        }
    }
}

@Composable
fun RemindersBottomBarItem(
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
fun RemindersScreenPreview() {
    MindbridgeTheme {
        RemindersScreen()
    }
}
