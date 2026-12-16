package com.example.mindbridge.ui.register

import com.example.mindbridge.ui.theme.ThemeManager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.common.BackendServerDialog

val RegisterBackground get() = ThemeManager.appBackground
val RegisterTealPrimary get() = ThemeManager.primaryColor
val RegisterTextDark get() = ThemeManager.textDark
val RegisterTextGray get() = ThemeManager.textMuted
val RegisterBorderColor get() = ThemeManager.borderColor

@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onRegisterSuccess: () -> Unit = {},
    onLoginClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showServerDialog by remember { mutableStateOf(false) }

    if (showServerDialog) {
        BackendServerDialog(onDismiss = { showServerDialog = false })
    }

    if (state.isRegisterSuccess) {
        onRegisterSuccess()
    }
    if (state.navigateToLogin) {
        onLoginClick()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding() // Automatically scrolls up when keyboard opens so typing is never hidden
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Bar: Back Arrow & "Join MindBridge AI" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Join MindBridge AI",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Heading & Subtitle
            Text(
                text = "Create your account",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "A little everyday support starts here.",
                fontSize = 14.sp,
                color = Color(0xFFB8F0E5)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Full Name Field
            Text(text = "Full Name", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.fullName,
                onValueChange = { viewModel.onFullNameChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegisterTealPrimary,
                    unfocusedBorderColor = ThemeManager.glassyTileBorder,
                    focusedContainerColor = ThemeManager.glassyInputContainerFocused,
                    unfocusedContainerColor = ThemeManager.glassyInputContainerUnfocused,
                    focusedTextColor = ThemeManager.glassyTextDark,
                    unfocusedTextColor = ThemeManager.glassyTextDark,
                    cursorColor = RegisterTealPrimary
                ),
                singleLine = true,
                trailingIcon = {
                    Text(text = "✓", color = RegisterTealPrimary, fontSize = 16.sp, modifier = Modifier.padding(end = 12.dp))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Email Field
            Text(text = "Email", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.email,
                onValueChange = { viewModel.onEmailChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegisterTealPrimary,
                    unfocusedBorderColor = ThemeManager.glassyTileBorder,
                    focusedContainerColor = ThemeManager.glassyInputContainerFocused,
                    unfocusedContainerColor = ThemeManager.glassyInputContainerUnfocused,
                    focusedTextColor = ThemeManager.glassyTextDark,
                    unfocusedTextColor = ThemeManager.glassyTextDark,
                    cursorColor = RegisterTealPrimary
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                trailingIcon = {
                    Text(text = "✓", color = RegisterTealPrimary, fontSize = 16.sp, modifier = Modifier.padding(end = 12.dp))
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Password Field
            Text(text = "Password", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.password,
                onValueChange = { viewModel.onPasswordChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegisterTealPrimary,
                    unfocusedBorderColor = ThemeManager.glassyTileBorder,
                    focusedContainerColor = ThemeManager.glassyInputContainerFocused,
                    unfocusedContainerColor = ThemeManager.glassyInputContainerUnfocused,
                    focusedTextColor = ThemeManager.glassyTextDark,
                    unfocusedTextColor = ThemeManager.glassyTextDark,
                    cursorColor = RegisterTealPrimary
                ),
                singleLine = true,
                visualTransformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    TextButton(onClick = { viewModel.togglePasswordVisibility() }) {
                        Text(text = if (state.passwordVisible) "👁" else "👁‍🗨", fontSize = 16.sp)
                    }
                }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Use at least 8 characters. You're all set.",
                fontSize = 12.sp,
                color = Color(0xFFB8F0E5)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Confirm Password Field
            Text(text = "Confirm Password", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.confirmPassword,
                onValueChange = { viewModel.onConfirmPasswordChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegisterTealPrimary,
                    unfocusedBorderColor = ThemeManager.glassyTileBorder,
                    focusedContainerColor = ThemeManager.glassyInputContainerFocused,
                    unfocusedContainerColor = ThemeManager.glassyInputContainerUnfocused,
                    focusedTextColor = ThemeManager.glassyTextDark,
                    unfocusedTextColor = ThemeManager.glassyTextDark,
                    cursorColor = RegisterTealPrimary
                ),
                singleLine = true,
                visualTransformation = if (state.confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
                        TextButton(onClick = { viewModel.toggleConfirmPasswordVisibility() }) {
                            Text(text = if (state.confirmPasswordVisible) "👁" else "👁‍🗨", fontSize = 16.sp)
                        }
                        Text(text = "✓", color = RegisterTealPrimary, fontSize = 16.sp)
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Role selection: "I'm joining as a..."
            Text(text = "I'm joining as a...", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Option 1: Person using the app (Glassy container)
                val isPerson = state.role == UserRole.PERSON_USING_APP
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.onRoleSelected(UserRole.PERSON_USING_APP) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (isPerson) 2.dp else 1.2.dp,
                        brush = if (isPerson) androidx.compose.ui.graphics.Brush.linearGradient(listOf(RegisterTealPrimary, Color(0xFF72D8CB))) else ThemeManager.glassyCardBorder
                    ),
                    shadowElevation = if (isPerson) 4.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isPerson) ThemeManager.glassyTileBackground else ThemeManager.glassyCardBackground)
                            .padding(14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "👤", fontSize = 18.sp)
                            if (isPerson) {
                                Text(text = "✓", color = RegisterTealPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Person using the app",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Option 2: Family caregiver (Glassy container)
                val isCaregiver = state.role == UserRole.FAMILY_CAREGIVER
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.onRoleSelected(UserRole.FAMILY_CAREGIVER) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (isCaregiver) 2.dp else 1.2.dp,
                        brush = if (isCaregiver) androidx.compose.ui.graphics.Brush.linearGradient(listOf(RegisterTealPrimary, Color(0xFF72D8CB))) else ThemeManager.glassyCardBorder
                    ),
                    shadowElevation = if (isCaregiver) 4.dp else 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isCaregiver) ThemeManager.glassyTileBackground else ThemeManager.glassyCardBackground)
                            .padding(14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "♡", fontSize = 18.sp, color = RegisterTealPrimary)
                            if (isCaregiver) {
                                Text(text = "✓", color = RegisterTealPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Family caregiver",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Terms agreement checkbox row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = state.agreedToTerms,
                    onCheckedChange = { viewModel.onTermsToggled(it) },
                    colors = CheckboxDefaults.colors(
                        checkedColor = RegisterTealPrimary,
                        uncheckedColor = Color(0xFFB8F0E5)
                    )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "I agree to the privacy policy and how my information is used. I can change my choices later.",
                    fontSize = 11.sp,
                    color = Color(0xFFB8F0E5),
                    lineHeight = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!state.errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.errorMessage!!,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                )
            }

            // Create Account Button
            Button(
                onClick = { viewModel.register() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RegisterTealPrimary),
                enabled = !state.isLoading
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(text = "Create Account", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bottom link: "Already have an account? Log in"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Already have an account? ", fontSize = 13.sp, color = Color(0xFFB8F0E5))
                Text(
                    text = "Log in",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.clickable { viewModel.navigateToLogin() }
                )
            }
        }
    }
}
