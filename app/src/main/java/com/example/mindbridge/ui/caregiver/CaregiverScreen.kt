package com.example.mindbridge.ui.caregiver

import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager
import kotlinx.coroutines.launch

val CaregiverBackground get() = ThemeManager.appBackground
val CaregiverTealPrimary get() = ThemeManager.primaryColor
val CaregiverTextDark get() = ThemeManager.textDark
val CaregiverTextGray get() = ThemeManager.textMuted
val CaregiverCardBlueBg get() = ThemeManager.cardBlueBg
val CaregiverMintBg get() = ThemeManager.cardMintBg
val CaregiverWarnBg get() = ThemeManager.cardWarnBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaregiverScreen(
    viewModel: CaregiverViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onViewMemoriesClick: () -> Unit = {},
    onAlbumClick: () -> Unit = {},
    onManageRemindersClick: () -> Unit = {},
    onProgressClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onSupportClick: () -> Unit = {},
    onContactsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onPatientProfileClick: (Int) -> Unit = {},
    onGamesClick: () -> Unit = {},
    onScheduleClick: () -> Unit = {},
    onLinkedPatientsClick: () -> Unit = {},
    onPreferencesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.loadOverviewData()
    }

    if (state.navigateToSupport) {
        onSupportClick()
        viewModel.resetNavigation()
    }
    if (state.navigateToMemories) {
        onViewMemoriesClick()
        viewModel.resetNavigation()
    }
    if (state.navigateToReminders) {
        onManageRemindersClick()
        viewModel.resetNavigation()
    }
    if (state.navigateToSchedule) {
        onScheduleClick()
        viewModel.resetNavigation()
    }

    // Patient Selection Dialog
    if (state.showPatientSelectDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closePatientSelectDialog() },
            title = { Text(text = "Select Connected Patient", fontWeight = FontWeight.Bold, color = CaregiverTextDark) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.approvedPatients.forEach { patient ->
                        val isSelected = patient.patientId == state.activePatientId
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectPatient(patient.patientId) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) CaregiverMintBg else CaregiverCardBlueBg
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = patient.patientName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = CaregiverTextDark)
                                    Text(text = "Patient · ${patient.patientEmail}", fontSize = 12.sp, color = CaregiverTextGray)
                                }
                                if (isSelected) {
                                    Text(text = "✓ Active", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CaregiverTealPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closePatientSelectDialog() }) {
                    Text(text = "Close", color = CaregiverTealPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Medication Schedule Dialog
    if (state.showMedicationDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeMedicationDialog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "💊", fontSize = 20.sp)
                    Text(text = "Medication Schedule", fontWeight = FontWeight.Bold, color = CaregiverTextDark)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Prescription & Schedule Action Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = CaregiverMintBg)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "💊 Manage prescriptions, dosages, and daily medication schedules for patient care.",
                                fontSize = 11.sp,
                                color = CaregiverTealPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (state.medications.isEmpty()) {
                        Text(
                            text = "No medications scheduled yet.\nTap '+ Add Prescription' below to add a prescription and dosage.",
                            fontSize = 13.sp,
                            color = CaregiverTextGray,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        state.medications.forEach { med ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CaregiverCardBlueBg)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = med.name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val doseLabel = when {
                                            med.isTakenToday || med.doseStatus?.equals("taken", ignoreCase = true) == true || med.status.equals("taken", ignoreCase = true) -> "✓ Taken"
                                            med.isOverdue || med.doseStatus?.equals("missed", ignoreCase = true) == true || med.status.equals("missed", ignoreCase = true) -> "⚠️ Missed"
                                            else -> "🕒 Scheduled"
                                        }
                                        val doseColor = when {
                                            med.isTakenToday || med.doseStatus?.equals("taken", ignoreCase = true) == true || med.status.equals("taken", ignoreCase = true) -> CaregiverTealPrimary
                                            med.isOverdue || med.doseStatus?.equals("missed", ignoreCase = true) == true || med.status.equals("missed", ignoreCase = true) -> Color(0xFFC53030)
                                            else -> CaregiverTealPrimary
                                        }
                                        Text(
                                            text = doseLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = doseColor
                                        )
                                    }
                                    if (!med.dosage.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = "💊 Dosage: ${med.dosage}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                                    }
                                    if (!med.instructions.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = "📝 Instructions: ${med.instructions}", fontSize = 12.sp, color = Color(0xFF2C3E50))
                                    }
                                    if (!med.scheduleTime.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = "⏰ Scheduled: ${med.scheduleTime}", fontSize = 12.sp, color = CaregiverTealPrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (!med.lastTakenAt.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = "Recorded at: ${med.lastTakenAt}", fontSize = 11.sp, color = CaregiverTealPrimary)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.promptDeleteMedication(med) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = Color(0xFFFFEBEE),
                                                contentColor = Color(0xFFC62828)
                                            ),
                                            border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text(text = "🗑️ Delete", color = Color(0xFFC62828), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.openAddMedicationDialog() },
                        colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "+ Add Prescription", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.closeMedicationDialog() },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "Close", color = CaregiverTextDark, fontSize = 12.sp)
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Delete Medication Confirmation Dialog
    if (state.medicationToDelete != null) {
        val med = state.medicationToDelete!!
        AlertDialog(
            onDismissRequest = { viewModel.cancelDeleteMedication() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "🗑️", fontSize = 20.sp)
                    Text(text = "Delete Medication?", fontWeight = FontWeight.Bold, color = CaregiverTextDark)
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${med.name}'? This will remove it from the patient's schedule and cancel scheduled medication alarms.",
                    fontSize = 13.sp,
                    color = CaregiverTextDark
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteMedication() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Delete", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelDeleteMedication() }) {
                    Text(text = "Cancel", color = CaregiverTextDark)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Add Prescription & Dosage Dialog
    if (state.showAddMedicationDialog) {
        val frequencies = listOf("Once a Day", "Twice a Day", "Three Times a Day", "As Needed")
        AlertDialog(
            onDismissRequest = { viewModel.closeAddMedicationDialog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "💊", fontSize = 20.sp)
                    Text(text = "Add Prescription & Dosage", fontWeight = FontWeight.Bold, color = CaregiverTextDark)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.medicationSaveError != null) {
                        Text(
                            text = state.medicationSaveError ?: "",
                            fontSize = 12.sp,
                            color = Color(0xFFC53030),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(text = "Medication Name *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newMedicineName,
                        onValueChange = { viewModel.onMedicineNameChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. Donepezil, Aspirin") },
                        singleLine = true
                    )

                    Text(text = "Dosage *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newDosage,
                        onValueChange = { viewModel.onDosageChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. 5mg, 1 tablet, 2 puffs") },
                        singleLine = true
                    )

                    Text(text = "Scheduled Time", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newMedicineTime,
                        onValueChange = { viewModel.onMedicineTimeChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. 08:00 AM") },
                        singleLine = true
                    )

                    Text(text = "Frequency", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        frequencies.take(2).forEach { freq ->
                            val isSelected = state.newFrequency == freq
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onFrequencyChanged(freq) },
                                label = { Text(text = freq, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CaregiverTealPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        frequencies.drop(2).forEach { freq ->
                            val isSelected = state.newFrequency == freq
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onFrequencyChanged(freq) },
                                label = { Text(text = freq, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CaregiverTealPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text(text = "Prescription Notes / Instructions", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newInstructions,
                        onValueChange = { viewModel.onInstructionsChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. Take with food, drink full glass of water") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveNewMedication() },
                    enabled = !state.isSavingMedication,
                    colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (state.isSavingMedication) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(text = "Save Prescription", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeAddMedicationDialog() }) {
                    Text(text = "Cancel", color = CaregiverTextDark)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Care Appointments Dialog
    if (state.showAppointmentDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeAppointmentDialog() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "🩺", fontSize = 20.sp)
                    Text(text = "Care Appointments", fontWeight = FontWeight.Bold, color = CaregiverTextDark)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = CaregiverMintBg)
                    ) {
                        Text(
                            text = "🩺 Showing all clinic visits, therapy, and doctor appointments scheduled via patient reminders & daily routines.",
                            fontSize = 11.sp,
                            color = CaregiverTealPrimary,
                            modifier = Modifier.padding(10.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (state.appointments.isEmpty()) {
                        Text(
                            text = "No upcoming care appointments scheduled.",
                            fontSize = 13.sp,
                            color = CaregiverTextGray,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        state.appointments.forEach { appt ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CaregiverCardBlueBg)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = appt.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CaregiverTextDark, modifier = Modifier.weight(1f))
                                        val apptStatus = when {
                                            appt.isCompleted || appt.status.equals("completed", ignoreCase = true) -> "✓ Completed"
                                            appt.status.equals("cancelled", ignoreCase = true) -> "❌ Cancelled"
                                            appt.status.equals("pending confirmation", ignoreCase = true) -> "⚠️ Pending Confirmation"
                                            else -> "📅 Upcoming"
                                        }
                                        val apptColor = when {
                                            appt.isCompleted || appt.status.equals("completed", ignoreCase = true) -> CaregiverTealPrimary
                                            appt.status.equals("cancelled", ignoreCase = true) -> Color(0xFFC53030)
                                            appt.status.equals("pending confirmation", ignoreCase = true) -> Color(0xFFD97706)
                                            else -> CaregiverTealPrimary
                                        }
                                        Text(
                                            text = apptStatus,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = apptColor
                                        )
                                    }
                                    if (!appt.description.isNullOrBlank()) {
                                        Text(text = appt.description, fontSize = 12.sp, color = CaregiverTextGray)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "📅 ${appt.timeOrDate ?: appt.appointmentDate ?: "Scheduled"}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CaregiverTealPrimary
                                    )
                                    if (!appt.completedAt.isNullOrBlank()) {
                                        Text(text = "Attended at: ${appt.completedAt}", fontSize = 11.sp, color = CaregiverTealPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.closeAppointmentDialog()
                            onManageRemindersClick()
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "Manage in Reminders", color = CaregiverTealPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { viewModel.closeAppointmentDialog() },
                        colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = "Close", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Contact & Dialer Dialog
    if (state.showContactDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeContactDialog() },
            title = { Text(text = "Family Contacts & Dialer", fontWeight = FontWeight.Bold, color = CaregiverTextDark) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.contacts.isEmpty()) {
                        Text(
                            text = "No family contacts listed for this patient yet.",
                            fontSize = 13.sp,
                            color = CaregiverTextGray,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Text(text = "Tap any contact to dial directly:", fontSize = 12.sp, color = CaregiverTextGray)
                        Spacer(modifier = Modifier.height(4.dp))
                        state.contacts.forEach { contact ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CaregiverCardBlueBg)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = contact.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CaregiverTextDark)
                                        Text(text = "${contact.relation} · ${contact.phoneNumber}", fontSize = 12.sp, color = CaregiverTextGray)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = {
                                                try {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phoneNumber}"))
                                                    context.startActivity(intent)
                                                } catch (_: Throwable) {}
                                            },
                                            modifier = Modifier.height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                        ) {
                                            Text(text = "📞 Call", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        }
                                        TextButton(
                                            onClick = { viewModel.deleteContact(contact.id) },
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text(text = "Delete", fontSize = 12.sp, color = Color.Red, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.openAddContactDialog() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary)
                    ) {
                        Text(text = "+ Add New Family Contact", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.closeContactDialog()
                            onContactsClick()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFD8E2DC))
                    ) {
                        Text(text = "👥 View Full Family Directory", color = CaregiverTealPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.closeContactDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Close", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Add Contact Dialog
    if (state.showAddContactDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeAddContactDialog() },
            title = { Text(text = "Add Family Contact", fontWeight = FontWeight.Bold, color = CaregiverTextDark) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Name", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newContactName,
                        onValueChange = { viewModel.onNameChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. Sarah Wilson") },
                        singleLine = true
                    )

                    Text(text = "Relationship", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newContactRelation,
                        onValueChange = { viewModel.onRelationChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. Sister · Caregiver") },
                        singleLine = true
                    )

                    Text(text = "Phone Number", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CaregiverTextDark)
                    OutlinedTextField(
                        value = state.newContactPhone,
                        onValueChange = { viewModel.onPhoneChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CaregiverTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. +1 555-0199") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveContact() },
                    colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Save Contact", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeAddContactDialog() }) {
                    Text(text = "Cancel", color = CaregiverTextDark)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            CaregiverBottomBar(
                selectedTab = state.selectedTab,
                onHomeClick = {
                    coroutineScope.launch {
                        scrollState.animateScrollTo(0)
                    }
                    viewModel.loadOverviewData()
                    onHomeClick()
                },
                onMemoriesClick = onViewMemoriesClick,
                onActivitiesClick = onProgressClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.loadOverviewData() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(20.dp)
            ) {
                // Top Bar: Back arrow, "Caregiver Overview", Patient Switcher, Refresh, Bell
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                        Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Caregiver Overview",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.weight(1f))

                    // Patient Switcher Chip if multiple approved patients exist
                    if (state.approvedPatients.size > 1) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, ThemeManager.glassyTileBorder),
                            modifier = Modifier.clickable { viewModel.openPatientSelectDialog() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(ThemeManager.glassyTileBackground)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(text = "🔄 Switch", fontSize = 11.sp, color = ThemeManager.glassyTextDark, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    // Notification Bell Icon
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onNotificationsClick),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, ThemeManager.glassyTileBorder)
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

            // Profile Banner Card (Glassy frosted container)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val activePid = state.activePatientId
                        if (activePid != null && activePid > 0) {
                            onPatientProfileClick(activePid)
                        } else {
                            onProfileClick()
                        }
                    },
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(ThemeManager.glassyTileBackground, CircleShape)
                            .border(1.dp, ThemeManager.glassyTileBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "👤", fontSize = 20.sp)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val displayName = if (state.memberName.isNotBlank() && !state.memberName.equals("Patient", ignoreCase = true)) {
                            state.memberName
                        } else {
                            MindBridgePrefs.getActivePatientName() ?: state.memberName
                        }
                        val displayRole = if (state.memberRole.isNotBlank() && !state.memberRole.equals("caregiver", ignoreCase = true)) {
                            state.memberRole
                        } else {
                            MindBridgePrefs.getActivePatientRole() ?: "Patient"
                        }
                        Text(
                            text = displayName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayRole,
                            fontSize = 12.sp,
                            color = CaregiverTealPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.hasApprovedPatient) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, ThemeManager.glassyTileBorder)
                        ) {
                            Text(
                                text = "Active Care",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemeManager.glassyTextDark,
                                modifier = Modifier
                                    .background(ThemeManager.glassyTileBackground)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Empty State when NO approved patient is connected
            if (!state.hasApprovedPatient) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ThemeManager.glassyCardBackground)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🤝", fontSize = 36.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Approved Patient Linked",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "To monitor daily routines, reminders, medications and care progress, connect with a patient account and await connection approval.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ThemeManager.glassyTextMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onLinkedPatientsClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary)
                        ) {
                            Text(text = "View Link Requests & Connections", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            } else {
                // Metric Quick Cards Grid (2x2) (Glassy frosted containers)
                val m = state.metrics
                val rDone = m?.routinesCompleted ?: 0
                val rTotal = m?.routinesTotal ?: 0
                val remDone = m?.remindersCompleted ?: 0
                val remTotal = m?.remindersTotal ?: 0
                val medCount = if (state.medications.isNotEmpty()) state.medications.size else (m?.medicationsCount ?: 0)
                val medTaken = if (state.medications.isNotEmpty()) {
                    state.medications.count { it.isTakenToday || it.status.equals("taken", ignoreCase = true) || it.doseStatus?.equals("taken", ignoreCase = true) == true }
                } else {
                    m?.medicationsTaken ?: 0
                }
                val apptCount = m?.appointmentsCount ?: state.appointments.size

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Daily Routines Metric Card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onScheduleClick() },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ThemeManager.glassyCardBackground)
                                .padding(14.dp)
                        ) {
                            Text(text = "🌅 Routines", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "$rDone of $rTotal done", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                            if (m != null && m.routinesOverdue > 0) {
                                Text(text = "⚠️ ${m.routinesOverdue} overdue", fontSize = 11.sp, color = Color(0xFFC53030), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Care Reminders Metric Card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onManageRemindersClick() },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ThemeManager.glassyCardBackground)
                                .padding(14.dp)
                        ) {
                            Text(text = "⏰ Reminders", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "$remDone of $remTotal done", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                            if (m != null && m.remindersOverdue > 0) {
                                Text(text = "⚠️ ${m.remindersOverdue} overdue", fontSize = 11.sp, color = Color(0xFFC53030), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Medication Metric Card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.openMedicationDialog() },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ThemeManager.glassyCardBackground)
                                .padding(14.dp)
                        ) {
                            Text(text = "💊 Medications", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "$medTaken of $medCount taken", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                            if (m != null && m.medicationsMissed > 0) {
                                Text(text = "⚠️ ${m.medicationsMissed} missed", fontSize = 11.sp, color = Color(0xFFC53030), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Appointments Metric Card
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.openAppointmentDialog() },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ThemeManager.glassyCardBackground)
                                .padding(14.dp)
                        ) {
                            Text(text = "🩺 Appointments", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            val apptUpcoming = m?.appointmentsUpcoming ?: apptCount
                            Text(text = "$apptUpcoming upcoming", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                            if (m != null && m.appointmentsCompleted > 0) {
                                Text(text = "✓ ${m.appointmentsCompleted} completed", fontSize = 11.sp, color = CaregiverTealPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Daily Mood Check-In Status Card (Glassy frosted container)
                val checkinStatus = m?.checkinStatus ?: "Pending"
                val checkinTime = m?.checkinTime
                val isCheckinDone = checkinStatus.equals("completed", ignoreCase = true)
                val isCheckinMissed = checkinStatus.equals("missed", ignoreCase = true)

                val checkinText = when {
                    isCheckinDone -> "Patient completed daily check-in${if (!checkinTime.isNullOrBlank()) " at $checkinTime" else ""}."
                    isCheckinMissed -> "Daily check-in missed for today (past 12:00 PM cutoff)."
                    else -> "Daily check-in pending for today."
                }
                val checkinBadge = when {
                    isCheckinDone -> "✓ Completed"
                    isCheckinMissed -> "⚠️ Missed"
                    else -> "🕒 Pending"
                }
                val checkinBadgeColor = when {
                    isCheckinDone -> CaregiverTealPrimary
                    isCheckinMissed -> Color(0xFFC53030)
                    else -> ThemeManager.glassyTextMedium
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                    shadowElevation = 3.dp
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
                            Text(text = "🧘", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(text = "Daily Check-In", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = checkinText, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ThemeManager.glassyTextMedium)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, ThemeManager.glassyTileBorder)
                        ) {
                            Text(
                                text = checkinBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = checkinBadgeColor,
                                modifier = Modifier
                                    .background(ThemeManager.glassyTileBackground)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Cognitive Activity Progress (read-only monitoring for Caregiver; no playable games)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onProgressClick),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ThemeManager.glassyCardBackground)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🧩", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Cognitive Activity Progress",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ThemeManager.glassyTextDark
                                )
                            }
                            if (state.hasCognitiveActivity) {
                                Text(
                                    text = "View →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CaregiverTealPrimary
                                )
                            }
                        }

                        if (state.hasCognitiveActivity) {
                            Text(
                                text = "${state.cognitiveGamesPlayed} game(s) completed · ${state.cognitiveTotalScore} pts · Level ${state.cognitiveHighestLevel}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ThemeManager.glassyTextDark
                            )
                            if (!state.cognitiveLastActivityDate.isNullOrBlank()) {
                                Text(
                                    text = "Activity window: ${state.cognitiveLastActivityDate}",
                                    fontSize = 12.sp,
                                    color = ThemeManager.glassyTextMedium
                                )
                            }
                            LinearProgressIndicator(
                                progress = { state.cognitiveProgressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = CaregiverTealPrimary,
                                trackColor = Color.White.copy(alpha = 0.6f)
                            )
                        } else {
                            Text(
                                text = "No cognitive activities recorded yet. Encourage your loved one to try a brain game.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ThemeManager.glassyTextMedium,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Section Header: Patient Care Features
            Text(
                text = "Patient Care & Features",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Daily Routines
            Button(
                onClick = onScheduleClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CaregiverTealPrimary)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "🌅", fontSize = 16.sp)
                    Text(text = "Daily Routines", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Reminders Management (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onManageRemindersClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "⏰", fontSize = 16.sp)
                    Text(text = "Care Reminders (View, Add, Edit)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3. Medication Schedule (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { viewModel.openMedicationDialog() },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "💊", fontSize = 16.sp)
                    Text(text = "Medication Schedule & Status", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4. Activity & Progress (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onProgressClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📊", fontSize = 16.sp)
                    Text(text = "Patient Activity & Progress", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5. Family Album (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onAlbumClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📸", fontSize = 16.sp)
                    Text(text = "Family Album & Permitted Photos", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 6. Memory Journey (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onViewMemoriesClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🖼️", fontSize = 16.sp)
                    Text(text = "Memory Journey & Stories", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 7. Upcoming Appointments (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { viewModel.openAppointmentDialog() },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🩺", fontSize = 16.sp)
                    Text(text = "Care Appointments", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 8. Emergency Support (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onSupportClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🆘", fontSize = 16.sp)
                    Text(text = "Emergency Support & Contacts", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 9. Family Contacts & Dialer (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { viewModel.openContactDialog() },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "📞", fontSize = 16.sp)
                    Text(text = "Contact Family Members", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 10. Authorized Linked Patients (Glassy action button)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(onClick = onLinkedPatientsClick),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🤝", fontSize = 16.sp)
                    Text(text = "Authorized Linked Patients", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ThemeManager.glassyTextDark)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section Header: Recent app moments
            Text(
                text = "Recent app moments",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (state.recentMoments.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                    shadowElevation = 2.dp
                ) {
                    Text(
                        text = "No recent activity today. Take things one moment at a time.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ThemeManager.glassyTextMedium,
                        modifier = Modifier
                            .background(ThemeManager.glassyCardBackground)
                            .padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                state.recentMoments.forEach { moment ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = moment,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark,
                            modifier = Modifier
                                .background(ThemeManager.glassyCardBackground)
                                .padding(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Footer note
            Text(
                text = state.footerText,
                fontSize = 11.sp,
                color = Color(0xFFB8F0E5),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}

@Composable
fun CaregiverBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit,
    onMemoriesClick: () -> Unit,
    onActivitiesClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    com.example.mindbridge.ui.common.GlassyBottomNavigationBar(
        selectedTab = 0,
        onHomeClick = onHomeClick,
        onMemoriesClick = onMemoriesClick,
        onActivitiesClick = onActivitiesClick,
        onProfileClick = onProfileClick
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CaregiverScreenPreview() {
    MindbridgeTheme {
        CaregiverScreen()
    }
}
