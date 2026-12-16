package com.example.mindbridge.ui.family

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.data.network.model.CaregiverConnectionDto
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val FamilyBackground get() = ThemeManager.appBackground
val FamilyTealPrimary get() = ThemeManager.primaryColor
val FamilyTextDark get() = ThemeManager.textDark
val FamilyTextGray get() = ThemeManager.textMuted
val FamilyMintBg get() = ThemeManager.cardMintBg
val FamilyCardBlueBg get() = ThemeManager.cardBlueBg
val FamilyWarmYellowBg get() = ThemeManager.cardYellowBg

@Composable
fun FamilyConnectionScreen(
    viewModel: FamilyConnectionViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onPatientProfileClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Connection Dialog (Role-aware for Caregiver vs Patient)
    if (state.showConnectDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeConnectDialog() },
            title = {
                Text(
                    text = if (state.isCaregiverRole) "Connect to Patient" else "Add Family Caregiver",
                    fontWeight = FontWeight.Bold,
                    color = FamilyTextDark
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (state.isCaregiverRole) "Patient's Registered Email" else "Caregiver's Email",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FamilyTextDark
                    )
                    OutlinedTextField(
                        value = state.targetEmailInput,
                        onValueChange = { viewModel.onTargetEmailChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FamilyTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = {
                            Text(if (state.isCaregiverRole) "e.g. patient@example.com" else "e.g. caregiver@example.com")
                        },
                        singleLine = true
                    )

                    Text(
                        text = "Relationship",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FamilyTextDark
                    )
                    OutlinedTextField(
                        value = state.relationshipInput,
                        onValueChange = { viewModel.onRelationshipChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FamilyTealPrimary,
                            unfocusedBorderColor = Color(0xFFD8E2DC),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        placeholder = { Text("e.g. Family Caregiver, Daughter, Nurse") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.sendConnectionRequest() },
                    colors = ButtonDefaults.buttonColors(containerColor = FamilyTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (state.isCaregiverRole) "Send Request" else "Send Invite",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeConnectDialog() }) {
                    Text(text = "Cancel", color = FamilyTextDark)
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
            FamilyBottomBar(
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top Bar: Back arrow and Role-specific Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = if (state.isCaregiverRole) "Patient Connections & Requests" else "Manage Family Connection",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Status feedback banner
            if (state.statusMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.isStatusSuccess) FamilyMintBg else Color(0xFFFFEAEA)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.statusMessage ?: "",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.isStatusSuccess) FamilyTealPrimary else Color(0xFFC53030),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.dismissStatusBanner() },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Text(text = "✕", fontSize = 12.sp, color = FamilyTextDark)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Description Header
            Text(
                text = if (state.isCaregiverRole) {
                    "Connect with patients using their registered email to view and support their care routines, medications, and progress."
                } else {
                    "Connected family members and caregivers help support your daily routines and memories."
                },
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5),
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button (+ Connect Patient or + Add Family Caregiver)
            Button(
                onClick = { viewModel.openConnectDialog() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FamilyTealPrimary)
            ) {
                Text(
                    text = if (state.isCaregiverRole) "+ Connect a Patient" else "+ Add Family Caregiver",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ================= CAREGIVER-SPECIFIC CONTENT =================
            if (state.isCaregiverRole) {
                CaregiverConnectionsContent(
                    approvedList = state.approvedConnections,
                    pendingList = state.pendingConnections,
                    otherList = state.otherConnections,
                    activePatientId = state.activePatientId,
                    onSelectActive = { viewModel.selectActivePatient(it) },
                    onPatientProfileClick = onPatientProfileClick,
                    onRevoke = { id -> viewModel.revokeConnection(id) }
                )
            } else {
                // ================= PATIENT-SPECIFIC CONTENT =================
                PatientConnectionsContent(
                    pendingList = state.pendingConnections,
                    approvedList = state.approvedConnections,
                    fallbackList = state.familyMembers,
                    onApprove = { id, cid -> viewModel.approveConnection(id, cid) },
                    onDecline = { id, cid -> viewModel.rejectConnection(id, cid) },
                    onRevoke = { id, cid -> viewModel.revokeConnection(id, cid) },
                    onTogglePhotos = { viewModel.togglePhotoSharing(it) },
                    onToggleReminders = { viewModel.toggleReminderSharing(it) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Caregiver UI displaying Approved Patients, Pending Requests, and Past Connections.
 */
@Composable
fun CaregiverConnectionsContent(
    approvedList: List<CaregiverConnectionDto>,
    pendingList: List<CaregiverConnectionDto>,
    otherList: List<CaregiverConnectionDto>,
    activePatientId: Int?,
    onSelectActive: (Int) -> Unit,
    onPatientProfileClick: (Int) -> Unit = {},
    onRevoke: (String) -> Unit
) {
    if (approvedList.isEmpty() && pendingList.isEmpty() && otherList.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "👥", fontSize = 32.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No patient connections yet.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = FamilyTextDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap '+ Connect a Patient' above to send a connection request using a patient's registered email address.",
                    fontSize = 13.sp,
                    color = FamilyTextGray,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // 1. Approved Patients Section
            if (approvedList.isNotEmpty()) {
                Text(
                    text = "Approved Patients (${approvedList.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                approvedList.forEach { conn ->
                    val isCurrentActive = (conn.patientId != null && conn.patientId == activePatientId)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                conn.patientId?.let { pid ->
                                    if (pid > 0) onPatientProfileClick(pid)
                                }
                            },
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(FamilyMintBg, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "👤", fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conn.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FamilyTextDark
                                    )
                                    Text(
                                        text = conn.email,
                                        fontSize = 12.sp,
                                        color = FamilyTextGray
                                    )
                                    Text(
                                        text = conn.relationship,
                                        fontSize = 12.sp,
                                        color = FamilyTealPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (isCurrentActive) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = FamilyTealPrimary
                                    ) {
                                        Text(
                                            text = "Active Patient",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                } else if (conn.patientId != null && conn.patientId > 0) {
                                    OutlinedButton(
                                        onClick = { onSelectActive(conn.patientId) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, FamilyTealPrimary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Switch Active",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FamilyTealPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Pending Connection Requests Section
            if (pendingList.isNotEmpty()) {
                Text(
                    text = "Pending Requests (${pendingList.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                pendingList.forEach { conn ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                conn.patientId?.let { pid ->
                                    if (pid > 0) onPatientProfileClick(pid)
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = FamilyWarmYellowBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "⏳", fontSize = 18.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conn.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FamilyTextDark
                                    )
                                    Text(
                                        text = conn.email,
                                        fontSize = 12.sp,
                                        color = FamilyTextGray
                                    )
                                    Text(
                                        text = "Requested as ${conn.relationship}",
                                        fontSize = 12.sp,
                                        color = FamilyTealPrimary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFE0B2)
                                ) {
                                    Text(
                                        text = "Pending",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE65100),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Awaiting patient approval. Patient data remains protected until approved.",
                                fontSize = 11.sp,
                                color = FamilyTextGray
                            )
                        }
                    }
                }
            }

            // 3. Past or Revoked Connections Section
            if (otherList.isNotEmpty()) {
                Text(
                    text = "Other Requests (${otherList.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                otherList.forEach { conn ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = conn.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FamilyTextDark)
                                Text(text = conn.email, fontSize = 11.sp, color = FamilyTextGray)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFECEFF1)
                            ) {
                                Text(
                                    text = conn.status,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF546E7A),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Patient UI displaying Pending Incoming Requests (with Approve/Decline) and Connected Caregivers.
 */
@Composable
fun PatientConnectionsContent(
    pendingList: List<CaregiverConnectionDto>,
    approvedList: List<CaregiverConnectionDto>,
    fallbackList: List<FamilyMemberItem>,
    onApprove: (String, Int?) -> Unit,
    onDecline: (String, Int?) -> Unit,
    onRevoke: (String, Int?) -> Unit,
    onTogglePhotos: (String) -> Unit,
    onToggleReminders: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // 1. Pending Caregiver Requests (Incoming requests awaiting patient approval)
        if (pendingList.isNotEmpty()) {
            Text(
                text = "Incoming Connection Requests (${pendingList.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            pendingList.forEach { conn ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = FamilyWarmYellowBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🔔", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conn.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FamilyTextDark
                                )
                                Text(
                                    text = conn.email,
                                    fontSize = 12.sp,
                                    color = FamilyTextGray
                                )
                                Text(
                                    text = "Requested as ${conn.relationship}",
                                    fontSize = 12.sp,
                                    color = FamilyTealPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Approving allows this caregiver to view your care overview, daily routines, medications, and family album.",
                            fontSize = 12.sp,
                            color = FamilyTextGray
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Approve and Decline Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onDecline(conn.id, conn.caregiverId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                            ) {
                                Text(text = "Decline", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = FamilyTextDark)
                            }

                            Button(
                                onClick = { onApprove(conn.id, conn.caregiverId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FamilyTealPrimary)
                            ) {
                                Text(text = "Approve", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // 2. Connected Caregivers Section
        val hasApproved = approvedList.isNotEmpty()
        val hasFallback = fallbackList.isNotEmpty()

        if (!hasApproved && !hasFallback && pendingList.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "♡", fontSize = 32.sp, color = FamilyTealPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No family caregivers connected yet.",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FamilyTextDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Caregivers can connect by sending you a request using your registered email address.",
                        fontSize = 13.sp,
                        color = FamilyTextGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else if (hasApproved) {
            Text(
                text = "Connected Family Caregivers (${approvedList.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            approvedList.forEach { conn ->
                Card(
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(FamilyCardBlueBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "👤", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conn.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FamilyTextDark
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = conn.relationship,
                                    fontSize = 12.sp,
                                    color = FamilyTealPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FamilyMintBg
                            ) {
                                Text(
                                    text = "Connected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FamilyTealPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color(0xFFF0F4F1))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Sharing Controls & Revoke option
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Share Photo Updates", fontSize = 13.sp, color = FamilyTextDark)
                            Switch(
                                checked = true,
                                onCheckedChange = { /* Persistent default */ },
                                colors = SwitchDefaults.colors(checkedThumbColor = FamilyTealPrimary)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Share Reminder Updates", fontSize = 13.sp, color = FamilyTextDark)
                            Switch(
                                checked = true,
                                onCheckedChange = { /* Persistent default */ },
                                colors = SwitchDefaults.colors(checkedThumbColor = FamilyTealPrimary)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onRevoke(conn.id, conn.caregiverId) }) {
                                Text(text = "Revoke Access", color = Color(0xFFC53030), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        } else if (hasFallback) {
            Text(
                text = "Connected Family Caregivers",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = FamilyTextDark
            )
            fallbackList.forEach { member ->
                FamilyMemberCard(
                    member = member,
                    onTogglePhotos = { onTogglePhotos(member.id) },
                    onToggleReminders = { onToggleReminders(member.id) }
                )
            }
        }
    }
}

@Composable
fun FamilyMemberCard(
    member: FamilyMemberItem,
    onTogglePhotos: () -> Unit,
    onToggleReminders: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(FamilyCardBlueBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "👤", fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = FamilyTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = member.relation,
                        fontSize = 12.sp,
                        color = FamilyTealPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = FamilyMintBg)
                ) {
                    Text(
                        text = member.status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = FamilyTealPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFFF0F4F1))
            Spacer(modifier = Modifier.height(10.dp))

            // Sharing Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Share Photo Updates", fontSize = 13.sp, color = FamilyTextDark)
                Switch(
                    checked = member.sharePhotos,
                    onCheckedChange = { onTogglePhotos() },
                    colors = SwitchDefaults.colors(checkedThumbColor = FamilyTealPrimary)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Share Reminder Updates", fontSize = 13.sp, color = FamilyTextDark)
                Switch(
                    checked = member.shareReminders,
                    onCheckedChange = { onToggleReminders() },
                    colors = SwitchDefaults.colors(checkedThumbColor = FamilyTealPrimary)
                )
            }
        }
    }
}

@Composable
fun FamilyBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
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
            FamilyBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
            FamilyBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
            FamilyBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
            FamilyBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
        }
    }
}

@Composable
fun FamilyBottomBarItem(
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
            color = if (isSelected) FamilyTealPrimary else FamilyTextGray
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun FamilyConnectionScreenPreview() {
    MindbridgeTheme {
        FamilyConnectionScreen()
    }
}
