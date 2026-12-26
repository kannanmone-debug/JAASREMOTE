package com.example.jaasremote.ui.screens.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.data.companion.CompanionProtocolCodec
import com.example.jaasremote.domain.model.CompanionState
import com.example.jaasremote.domain.model.DiscoveredCompanion
import com.example.ui.theme.ClassicButtonBorder
import com.example.ui.theme.ClassicButtonSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PowerCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CompanionPairingDialog(
    defaultHost: String,
    companionState: CompanionState,
    discovered: List<DiscoveredCompanion>,
    isScanning: Boolean,
    isPairing: Boolean,
    errorMessage: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onPair: (host: String, port: Int, code: String) -> Unit,
    onDisconnect: () -> Unit,
    onForget: () -> Unit,
    onDismiss: () -> Unit,
) {
    var host by rememberSaveable { mutableStateOf(companionState.host ?: defaultHost) }
    var code by rememberSaveable { mutableStateOf("") }

    DisposableEffect(Unit) {
        onStartScan()
        onDispose { onStopScan() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(stringResource(R.string.p3_pair_companion), color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Start JAAS Remote TV Companion on your Xiaomi Mi Box 4K and enter the 6-digit code shown on screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                // Discovered via NSD/mDNS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isScanning) "Scanning local Wi-Fi…" else "Discovered companions",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                    )
                    TextButton(onClick = onStartScan) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rescan")
                    }
                }

                discovered.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ClassicButtonSurface)
                            .border(
                                1.dp,
                                if (host == item.host) ElectricCyan else ClassicButtonBorder,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { host = item.host }
                            .padding(10.dp),
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.deviceName, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(
                                "${item.host}:${item.port}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextSecondary,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it.trim() },
                    label = { Text("TV Companion IP") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ClassicButtonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_host_input"),
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { next ->
                        code = next.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("6-digit pairing code") },
                    placeholder = { Text("123456") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ClassicButtonBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_code_input"),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerCoral,
                    )
                }

                if (companionState.isPaired) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDisconnect()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Disconnect", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onForget()
                                onDismiss()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PowerCoral),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Forget", maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPair(host, CompanionProtocolCodec.DEFAULT_PORT, code) },
                enabled = !isPairing && host.isNotBlank() && code.length == 6,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF041016),
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("companion_pair_submit_button"),
            ) {
                if (isPairing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF041016),
                    )
                } else {
                    Text("Pair & Sync")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
