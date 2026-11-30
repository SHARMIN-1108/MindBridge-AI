package com.example.mindbridge.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindbridge.data.local.MindBridgePrefs
import com.example.mindbridge.data.network.ApiClient
import com.example.mindbridge.ui.theme.ThemeManager

@Composable
fun BackendServerDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit = {}
) {
    val currentCustom = MindBridgePrefs.getCustomBaseUrl() ?: ""
    val activeHost = MindBridgePrefs.getActiveBaseUrl() ?: "None (will auto-detect)"
    var urlText by remember { mutableStateOf(currentCustom) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Backend Server Settings",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Current Active Endpoint: $activeHost",
                    fontSize = 12.sp,
                    color = ThemeManager.primaryColor,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Custom Server URL or IP:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    placeholder = { Text("https://...devtunnels.ms or 192.168.x.x") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Quick Presets:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { urlText = "http://127.0.0.1" },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("USB (127.0.0.1)", fontSize = 10.sp)
                    }

                    OutlinedButton(
                        onClick = { urlText = "http://172.23.53.72" },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text("Wi-Fi (172.23.53.72)", fontSize = 10.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { urlText = "" },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text("Auto-Detect / DevTunnel Default", fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tip: When on USB, keep cable connected and run 'adb reverse tcp:80 tcp:80'. For wireless, use phone hotspot or VS Code Dev Tunnel.",
                    fontSize = 11.sp,
                    color = Color.DarkGray,
                    lineHeight = 14.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = urlText.trim()
                    if (clean.isEmpty()) {
                        MindBridgePrefs.saveCustomBaseUrl(null)
                    } else {
                        MindBridgePrefs.saveCustomBaseUrl(clean)
                    }
                    MindBridgePrefs.saveActiveBaseUrl("")
                    onSaved()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E695F))
            ) {
                Text("Save & Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

