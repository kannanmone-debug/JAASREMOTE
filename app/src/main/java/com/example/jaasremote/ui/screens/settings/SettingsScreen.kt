package com.example.jaasremote.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.jaasremote.domain.connection.BluetoothCapabilityInspector
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.UiStyle
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ClassicButtonBorder
import com.example.ui.theme.ClassicButtonSurface
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PairingAmber
import com.example.ui.theme.PowerCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenCustomize: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val targetModel = uiState.selectedDevice?.model ?: "MIBOX4"
    val bluetoothAssessment = remember(context, targetModel) {
        BluetoothCapabilityInspector(context).assess(targetModel)
    }
    var showForgetConfirm by remember { mutableStateOf(false) }

    val statusText = when (val st = uiState.connectionState) {
        is ConnectionState.Connected ->
            "Connected · ${st.protocol.shortLabel}" + (st.latencyMs?.let { " (${it}ms)" }.orEmpty())
        is ConnectionState.Connecting -> "Connecting · ${st.protocol.shortLabel}"
        is ConnectionState.Reconnecting -> "Reconnecting (#${st.attempt})"
        is ConnectionState.PairingRequired -> "Pairing required"
        is ConnectionState.PairingInProgress -> "Verifying pairing code…"
        is ConnectionState.Failed -> "Failed: ${st.message}"
        ConnectionState.Disconnected -> "Disconnected"
    }

    val statusColor = when (uiState.connectionState) {
        is ConnectionState.Connected -> ConnectedEmerald
        is ConnectionState.Connecting -> ElectricCyan
        is ConnectionState.Reconnecting,
        is ConnectionState.PairingRequired,
        is ConnectionState.PairingInProgress -> PairingAmber
        is ConnectionState.Failed -> PowerCoral
        ConnectionState.Disconnected -> TextSecondary
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ClassicButtonSurface)
                        .testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_nav),
                        tint = TextPrimary,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
            }

            // Active TV section
            SectionHeader(stringResource(R.string.settings_section_device))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ClassicButtonBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InfoRow(
                    label = stringResource(R.string.settings_selected_tv),
                    value = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv),
                )
                HorizontalDivider(color = ClassicButtonBorder)
                InfoRow(
                    label = stringResource(R.string.settings_ip_address),
                    value = uiState.selectedDevice?.host ?: "—",
                    monospace = true,
                )
                HorizontalDivider(color = ClassicButtonBorder)
                InfoRow(
                    label = stringResource(R.string.settings_connection_status),
                    value = statusText,
                    valueColor = statusColor,
                )
                HorizontalDivider(color = ClassicButtonBorder)

                Text(
                    text = stringResource(R.string.settings_connection_method),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                val activePref = uiState.selectedDevice?.preferredProtocol ?: ProtocolType.AUTO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactProtocolChip(
                        label = "Auto",
                        selected = activePref == ProtocolType.AUTO,
                        enabled = uiState.selectedDevice != null,
                        onClick = { viewModel.setProtocolPreference(ProtocolType.AUTO) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactProtocolChip(
                        label = "MiLink",
                        selected = activePref == ProtocolType.MILINK,
                        enabled = uiState.selectedDevice != null,
                        onClick = { viewModel.setProtocolPreference(ProtocolType.MILINK) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactProtocolChip(
                        label = "ATV v2",
                        selected = activePref == ProtocolType.ANDROID_TV_REMOTE_V2,
                        enabled = uiState.selectedDevice != null,
                        onClick = { viewModel.setProtocolPreference(ProtocolType.ANDROID_TV_REMOTE_V2) },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (!uiState.statusNote.isNullOrBlank()) {
                    Text(
                        text = uiState.statusNote.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::testConnection,
                        enabled = uiState.selectedDevice != null && !uiState.isTesting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_test_button"),
                    ) {
                        if (uiState.isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_test_connection), maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onOpenSetup,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClassicButtonSurface,
                            contentColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_setup_button"),
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_add_another), maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (uiState.connectionState.isConnected) viewModel.disconnect()
                            else viewModel.reconnect()
                        },
                        enabled = uiState.selectedDevice != null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_disconnect_button"),
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (uiState.connectionState.isConnected) stringResource(R.string.action_disconnect)
                            else stringResource(R.string.action_connect),
                        )
                    }
                    OutlinedButton(
                        onClick = { showForgetConfirm = true },
                        enabled = uiState.selectedDevice != null,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PowerCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_forget_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_forget_tv))
                    }
                }
            }

            // Interface Style section
            SectionHeader(stringResource(R.string.settings_section_appearance))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UiStyleCard(
                    title = stringResource(R.string.settings_style_classic),
                    subtitle = stringResource(R.string.settings_style_classic_desc),
                    icon = Icons.Rounded.SettingsRemote,
                    selected = uiState.settings.uiStyle == UiStyle.CLASSIC,
                    onClick = { viewModel.setUiStyle(UiStyle.CLASSIC) },
                    testTag = "settings_style_classic",
                )
                UiStyleCard(
                    title = stringResource(R.string.settings_style_glass),
                    subtitle = stringResource(R.string.settings_style_glass_desc),
                    icon = Icons.Rounded.AutoAwesome,
                    selected = uiState.settings.uiStyle == UiStyle.LIQUID_GLASS,
                    onClick = { viewModel.setUiStyle(UiStyle.LIQUID_GLASS) },
                    testTag = "settings_style_glass",
                )
            }

            // P4 Remote Customization Entry
            SectionHeader(stringResource(R.string.p4_customize_title))
            UiStyleCard(
                title = "Customize Layout, Profiles & Buttons",
                subtitle = "Drag-and-drop editor, custom buttons, blur, glow, accent color, and Samsung Quick Panel tile guide.",
                icon = Icons.Rounded.AutoAwesome,
                selected = false,
                onClick = onOpenCustomize,
                testTag = "settings_open_customize",
            )

            // Connection & Behavior Toggles
            SectionHeader(stringResource(R.string.settings_section_connection))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ClassicButtonBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                SettingToggleRow(
                    title = stringResource(R.string.settings_auto_connect),
                    checked = uiState.settings.autoConnect,
                    onCheckedChange = viewModel::setAutoConnect,
                    testTag = "toggle_auto_connect",
                )
                HorizontalDivider(color = ClassicButtonBorder)
                SettingToggleRow(
                    title = stringResource(R.string.settings_auto_reconnect),
                    checked = uiState.settings.autoReconnect,
                    onCheckedChange = viewModel::setAutoReconnect,
                    testTag = "toggle_auto_reconnect",
                )
            }

            SectionHeader(stringResource(R.string.settings_section_behavior))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ClassicButtonBorder, RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                SettingToggleRow(
                    title = stringResource(R.string.settings_vibration),
                    checked = uiState.settings.vibrationEnabled,
                    onCheckedChange = viewModel::setVibration,
                    testTag = "toggle_vibration",
                )
                HorizontalDivider(color = ClassicButtonBorder)
                SettingToggleRow(
                    title = stringResource(R.string.settings_keep_screen_on),
                    checked = uiState.settings.keepScreenOn,
                    onCheckedChange = viewModel::setKeepScreenOn,
                    testTag = "toggle_keep_screen_on",
                )
                HorizontalDivider(color = ClassicButtonBorder)
                SettingToggleRow(
                    title = stringResource(R.string.settings_show_favorites_strip),
                    checked = uiState.settings.showFavoriteAppsStrip,
                    onCheckedChange = viewModel::setShowFavoriteAppsStrip,
                    testTag = "toggle_show_favorites_strip",
                )
            }

            // Diagnostics / Privacy note
            SectionHeader(stringResource(R.string.settings_section_diagnostics))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ClassicButtonBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = ConnectedEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_local_only_note),
                        style = MaterialTheme.typography.titleSmall,
                        color = ConnectedEmerald,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_diagnostics_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                HorizontalDivider(color = ClassicButtonBorder)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_bluetooth_status"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    InfoRow(
                        label = stringResource(R.string.settings_bluetooth_fallback),
                        value = bluetoothAssessment.statusLabel,
                        valueColor = if (bluetoothAssessment.isSupportedForTarget) ConnectedEmerald else PairingAmber,
                    )
                    Text(
                        text = bluetoothAssessment.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showForgetConfirm && uiState.selectedDevice != null) {
        AlertDialog(
            onDismissRequest = { showForgetConfirm = false },
            containerColor = ObsidianSurface,
            title = { Text(stringResource(R.string.settings_forget_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_forget_confirm_body,
                        uiState.selectedDevice?.name.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgetConfirm = false
                        viewModel.forgetSelectedDevice()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PowerCoral,
                        contentColor = AmoledBlack,
                    ),
                    modifier = Modifier.testTag("forget_confirm_button"),
                ) {
                    Text(stringResource(R.string.action_forget_tv))
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (monospace) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompactProtocolChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ElectricCyan.copy(alpha = 0.16f) else ClassicButtonSurface)
            .border(
                1.dp,
                if (selected) ElectricCyan else ClassicButtonBorder,
                RoundedCornerShape(14.dp),
            )
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = when {
                !enabled -> TextSecondary.copy(alpha = 0.4f)
                selected -> ElectricCyan
                else -> TextPrimary
            },
        )
    }
}

@Composable
private fun UiStyleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) ElectricCyan.copy(alpha = 0.10f) else ObsidianSurface)
            .border(
                1.2.dp,
                if (selected) ElectricCyan else ClassicButtonBorder,
                RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (selected) ElectricCyan.copy(alpha = 0.22f) else ClassicButtonSurface),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ElectricCyan else TextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ElectricCyan)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .testTag(testTag),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmoledBlack,
                checkedTrackColor = ElectricCyan,
            ),
        )
    }
}
