package com.example.mindbridge.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.repository.AuthAccountRepository
import com.example.mindbridge.ui.theme.MidnightBluePalette
import com.example.mindbridge.ui.theme.ThemeManager
import com.example.mindbridge.utils.BiometricAuthHelper

@Composable
fun SwitchAccountScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onSwitchSuccess: () -> Unit,
    onAddAccountClick: () -> Unit,
    onActiveAccountRemoved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val canBiometric = remember(context) {
        BiometricAuthHelper.isBiometricOrDeviceCredentialAvailable(context)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshState()
    }

    if (state.isSwitchSuccess) {
        LaunchedEffect(state.isSwitchSuccess) {
            viewModel.resetNavigation()
            onSwitchSuccess()
        }
    }

    if (state.activeAccountClearedToWelcome) {
        LaunchedEffect(state.activeAccountClearedToWelcome) {
            viewModel.resetNavigation()
            onActiveAccountRemoved()
        }
    }

    val dialogContainer = if (ThemeManager.isMidnightBlue) MidnightBluePalette.CardSurface else Color.White
    val dialogFieldBg = if (ThemeManager.isMidnightBlue) MidnightBluePalette.ElevatedSurface else Color.White
    val dialogText = if (ThemeManager.isMidnightBlue) MidnightBluePalette.PrimaryText else Color(0xFF1A252C)
    val dialogSubText = if (ThemeManager.isMidnightBlue) MidnightBluePalette.SecondaryText else Color(0xFF455A64)

    // Authentication dialog before switching
    val pendingAcc = state.pendingSwitchAccount
    if (state.showSwitchAuthDialog && pendingAcc != null) {
        val roleLabel = if (pendingAcc.role.equals("caregiver", ignoreCase = true) ||
            pendingAcc.role.equals("family_caregiver", ignoreCase = true)
        ) "Caregiver" else "Patient"

        AlertDialog(
            onDismissRequest = { viewModel.dismissSwitchAuthDialog() },
            containerColor = dialogContainer,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Verify to Switch Account",
                    fontWeight = FontWeight.Bold,
                    color = dialogText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${pendingAcc.name.ifBlank { "User" }} ($roleLabel)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = dialogText
                    )
                    Text(
                        text = AuthAccountRepository.maskEmail(pendingAcc.email),
                        fontSize = 13.sp,
                        color = dialogSubText
                    )

                    if (state.canUseBiometricForSwitch && canBiometric) {
                        Button(
                            onClick = {
                                BiometricAuthHelper.authenticate(
                                    context = context,
                                    title = "Switch to ${pendingAcc.name.ifBlank { "Account" }}",
                                    subtitle = "Confirm with fingerprint, face, or device PIN",
                                    onSuccess = { viewModel.onBiometricSwitchSuccess() },
                                    onCancelled = { viewModel.onBiometricSwitchCancelled() },
                                    onError = { err -> viewModel.onBiometricSwitchError(err) }
                                )
                            },
                            enabled = !state.isAuthenticatingSwitch,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary)
                        ) {
                            Text(
                                text = "Use Biometrics / Device PIN",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.switchAuthPassword,
                        onValueChange = { viewModel.onSwitchPasswordChanged(it) },
                        label = { Text("Account Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !state.isAuthenticatingSwitch,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SettingsTealPrimary,
                            unfocusedBorderColor = dialogSubText.copy(alpha = 0.4f),
                            focusedContainerColor = dialogFieldBg,
                            unfocusedContainerColor = dialogFieldBg,
                            focusedTextColor = dialogText,
                            unfocusedTextColor = dialogText
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.switchAuthRememberDevice,
                            onCheckedChange = { viewModel.onSwitchRememberDeviceChanged(it) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Remember this account on this device (allows faster switching while session is valid)",
                            fontSize = 12.sp,
                            color = dialogSubText
                        )
                    }

                    state.switchAuthError?.let { err ->
                        Text(
                            text = err,
                            color = Color(0xFFE53935),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.authenticateSwitchWithPassword() },
                    enabled = !state.isAuthenticatingSwitch,
                    colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (state.isAuthenticatingSwitch) "Verifying..." else "Verify & Switch",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissSwitchAuthDialog() },
                    enabled = !state.isAuthenticatingSwitch
                ) {
                    Text("Cancel", color = dialogText)
                }
            }
        )
    }

    // Remove saved account confirmation dialog
    val removeAcc = state.pendingRemoveAccount
    if (state.showRemoveAccountDialog && removeAcc != null) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelRemoveAccount() },
            containerColor = dialogContainer,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "Remove from this device?",
                    fontWeight = FontWeight.Bold,
                    color = dialogText
                )
            },
            text = {
                Text(
                    text = "This removes ${removeAcc.name} (${AuthAccountRepository.maskEmail(removeAcc.email)}) and its saved credentials from this device only. Your MindBridge account and records on the server will NOT be deleted.",
                    fontSize = 14.sp,
                    color = dialogSubText
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmRemoveAccount() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Remove from Device", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelRemoveAccount() }) {
                    Text("Cancel", color = dialogText)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ThemeManager.appBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(32.dp)) {
                    Text(text = "←", fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Switch Account",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Only accounts authenticated on this device are shown. Switching requires verification unless remembered.",
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5).copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            state.errorMessage?.let { err ->
                Text(
                    text = err,
                    color = Color(0xFFFF8A80),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            val currentEmail = MindBridgePrefs.getUserEmail()
            if (state.savedAccounts.isEmpty()) {
                Text(
                    text = "No accounts saved on this device.",
                    fontSize = 14.sp,
                    color = Color.White
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.savedAccounts.forEach { acc ->
                        val isCurrent = acc.email.isNotBlank() && acc.email.equals(currentEmail, ignoreCase = true)
                        val roleLabel = if (acc.role.equals("caregiver", ignoreCase = true) ||
                            acc.role.equals("family_caregiver", ignoreCase = true)
                        ) "Caregiver" else "Patient"

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                width = if (isCurrent) 2.dp else 1.2.dp,
                                brush = ThemeManager.glassyCardBorder
                            ),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ThemeManager.glassyCardBackground)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = acc.name.ifBlank { "User" },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ThemeManager.glassyTextDark
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = SettingsTealPrimary.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = roleLabel,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = ThemeManager.glassyTextDark,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = AuthAccountRepository.maskEmail(acc.email),
                                            fontSize = 13.sp,
                                            color = ThemeManager.glassyTextMedium
                                        )
                                    }

                                    if (isCurrent) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SettingsTealPrimary
                                        ) {
                                            Text(
                                                text = "✓ Active",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Remember this account on this device",
                                        fontSize = 12.sp,
                                        color = ThemeManager.glassyTextMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = acc.isTrustedDevice,
                                        onCheckedChange = { checked ->
                                            viewModel.toggleTrustedDevice(acc.email, checked)
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!isCurrent) {
                                        Button(
                                            onClick = { viewModel.requestSwitchToAccount(acc.email) },
                                            modifier = Modifier.weight(1f).height(42.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary)
                                        ) {
                                            Text(
                                                text = if (acc.isTrustedDevice) "Switch" else "Verify & Switch",
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.requestRemoveAccount(acc) },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFFE57373))
                                    ) {
                                        Text(
                                            text = "Remove from Device",
                                            color = Color(0xFFE57373),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onAddAccountClick,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SettingsTealPrimary)
            ) {
                Text(
                    text = "+ Add Another Account",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
