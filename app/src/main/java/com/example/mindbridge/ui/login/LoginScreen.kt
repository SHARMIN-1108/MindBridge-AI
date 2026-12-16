package com.example.mindbridge.ui.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.common.BackendServerDialog
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val LoginBackground get() = ThemeManager.appBackground
val LoginTealPrimary get() = ThemeManager.primaryColor
val LoginTextDark get() = ThemeManager.textDark
val LoginTextGray get() = ThemeManager.textMuted
val LoginBorderColor get() = ThemeManager.borderColor
val LoginInfoBoxBg get() = ThemeManager.cardInfoBg

@Composable
fun LoginScreen(
    viewModel: LoginViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onLoginSuccess: () -> Unit = {},
    onCreateAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showServerDialog by remember { mutableStateOf(false) }

    if (showServerDialog) {
        BackendServerDialog(onDismiss = { showServerDialog = false })
    }

    if (state.isLoginSuccess) {
        onLoginSuccess()
    }
    if (state.navigateToRegister) {
        onCreateAccountClick()
    }

    // Forgot / Reset Password Dialog
    if (state.showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeForgotPasswordDialog() },
            title = { Text(text = "Reset / Update Password", fontWeight = FontWeight.Bold, color = LoginTextDark) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Enter your email address:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoginTextDark)
                    OutlinedTextField(
                        value = state.forgotEmail,
                        onValueChange = { viewModel.onForgotEmailChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LoginTealPrimary,
                            unfocusedBorderColor = LoginBorderColor,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        singleLine = true
                    )

                    Text(text = "Enter new password (min 8 chars):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoginTextDark)
                    OutlinedTextField(
                        value = state.newPassword,
                        onValueChange = { viewModel.onNewPasswordChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LoginTealPrimary,
                            unfocusedBorderColor = LoginBorderColor,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = Color.Black
                        ),
                        visualTransformation = if (state.newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        trailingIcon = {
                            TextButton(onClick = { viewModel.toggleNewPasswordVisibility() }) {
                                Text(text = if (state.newPasswordVisible) "👁" else "👁‍🗨", fontSize = 16.sp)
                            }
                        }
                    )

                    if (!state.forgotMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.forgotMessage!!,
                            fontSize = 12.sp,
                            color = if (state.forgotMessage!!.contains("success", true)) LoginTealPrimary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.resetPassword() },
                    colors = ButtonDefaults.buttonColors(containerColor = LoginTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(text = "Update Password", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeForgotPasswordDialog() }) {
                    Text(text = "Cancel", color = LoginTextDark)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Bar: Back Arrow & "Log in" title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Log in",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showServerDialog = true }) {
                    Text(text = "⚙", fontSize = 18.sp, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Logo & Brand
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(8.dp),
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
                        LoginMiniLogo(modifier = Modifier.size(18.dp))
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

            Spacer(modifier = Modifier.height(20.dp))

            // Heading & Subtitle
            Text(
                text = "Welcome back",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Let's reconnect with your day.",
                fontSize = 14.sp,
                color = Color(0xFFB8F0E5)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Email Field Label
            Text(
                text = "Email",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.email,
                onValueChange = { viewModel.onEmailChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoginTealPrimary,
                    unfocusedBorderColor = ThemeManager.glassyTileBorder,
                    focusedContainerColor = ThemeManager.glassyInputContainerFocused,
                    unfocusedContainerColor = ThemeManager.glassyInputContainerUnfocused,
                    focusedTextColor = ThemeManager.glassyTextDark,
                    unfocusedTextColor = ThemeManager.glassyTextDark,
                    cursorColor = LoginTealPrimary
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Password Field Label
            Text(
                text = "Password",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.password,
                onValueChange = { viewModel.onPasswordChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LoginTealPrimary,
                    unfocusedBorderColor = ThemeManager.glassyTileBorder,
                    focusedContainerColor = ThemeManager.glassyInputContainerFocused,
                    unfocusedContainerColor = ThemeManager.glassyInputContainerUnfocused,
                    focusedTextColor = ThemeManager.glassyTextDark,
                    unfocusedTextColor = ThemeManager.glassyTextDark,
                    cursorColor = LoginTealPrimary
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

            Spacer(modifier = Modifier.height(8.dp))

            // Forgot password?
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Text(
                    text = "Forgot password?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB8F0E5),
                    modifier = Modifier.clickable { viewModel.openForgotPasswordDialog() }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Info Card Box (Glassy frosted container)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ThemeManager.glassyCardBackground)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "ⓘ", fontSize = 18.sp, color = LoginTealPrimary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Enter your email and password. We'll help if you need it.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = ThemeManager.glassyTextDark,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!state.errorMessage.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFEBEE))
                        .padding(10.dp)
                ) {
                    Text(
                        text = state.errorMessage!!,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "⚙ Tap here to check or change Server URL",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoginTealPrimary,
                        modifier = Modifier.clickable { showServerDialog = true }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (!state.forgotMessage.isNullOrBlank() && !state.showForgotPasswordDialog) {
                Text(
                    text = state.forgotMessage!!,
                    fontSize = 13.sp,
                    color = LoginTealPrimary,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }

            // Log In Button
            Button(
                onClick = { viewModel.login() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LoginTealPrimary),
                enabled = !state.isLoading
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(text = "Log In", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bottom Section: New to MindBridge AI? Create account
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "New to MindBridge AI?",
                    fontSize = 13.sp,
                    color = Color(0xFFB8F0E5)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clickable { viewModel.navigateToRegister() },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ThemeManager.glassyCardBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Create account",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeManager.glassyTextDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer Privacy Notice
                Text(
                    text = "Your memories are personal. We keep them private.",
                    fontSize = 11.sp,
                    color = Color(0xFFB8F0E5),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun LoginMiniLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leafPath = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            cubicTo(w * 0.88f, h * 0.12f, w * 0.95f, h * 0.58f, w * 0.50f, h * 0.90f)
            cubicTo(w * 0.05f, h * 0.58f, w * 0.12f, h * 0.12f, w * 0.50f, h * 0.12f)
            close()
        }
        drawPath(path = leafPath, color = LoginTealPrimary)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun LoginScreenPreview() {
    MindbridgeTheme {
        LoginScreen()
    }
}
