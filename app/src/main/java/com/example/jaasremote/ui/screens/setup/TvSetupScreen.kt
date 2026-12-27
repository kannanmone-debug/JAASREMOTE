package com.example.jaasremote.ui.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.jaasremote.domain.model.DiscoveredDevice
import com.example.jaasremote.domain.model.ProtocolType
import com.example.ui.theme.JaasTheme

@Composable
fun TvSetupScreen(
    onBack: () -> Unit,
    onDeviceSaved: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                        .background(colors.buttonSurface)
                        .border(1.dp, colors.buttonBorder, CircleShape)
                        .testTag("setup_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_nav),
                        tint = colors.textPrimary,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // DISCOVERY SECTION
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.setup_discovered_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Button(
                    onClick = { if (uiState.isScanning) viewModel.stopScan() else viewModel.startScan() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isScanning) colors.surfaceElevated else colors.accent,
                        contentColor = if (uiState.isScanning) colors.textPrimary else colors.onAccent,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("setup_scan_button"),
                ) {
                    Icon(
                        imageVector = if (uiState.isScanning) Icons.Rounded.Stop else Icons.Rounded.Radar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isScanning) stringResource(R.string.action_stop_scan)
                        else stringResource(R.string.action_scan_network),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (uiState.isScanning && uiState.discoveredDevices.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
                        .padding(20.dp),
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.setup_scanning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            } else if (uiState.discoveredDevices.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
                        .padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiFind,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.setup_empty_discovery),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.discoveredDevices.forEach { device ->
                        DiscoveredDeviceCard(
                            device = device,
                            selected = uiState.ipAddress == device.host,
                            onClick = { viewModel.pickDiscoveredDevice(device) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // MANUAL ENTRY SECTION
            Text(
                text = stringResource(R.string.setup_manual_heading),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.buttonBorder, RoundedCornerShape(24.dp))
                    .padding(18.dp),
            ) {
                OutlinedTextField(
                    value = uiState.deviceName,
                    onValueChange = viewModel::onNameChanged,
                    label = { Text(stringResource(R.string.setup_field_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_name_input"),
                )

                OutlinedTextField(
                    value = uiState.ipAddress,
                    onValueChange = viewModel::onIpChanged,
                    label = { Text(stringResource(R.string.setup_field_ip)) },
                    placeholder = { Text(stringResource(R.string.setup_field_ip_hint)) },
                    singleLine = true,
                    isError = uiState.ipError != null,
                    supportingText = uiState.ipError?.let { msg -> { Text(msg, color = colors.error) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_ip_input"),
                )

                Text(
                    text = stringResource(R.string.setup_protocol_heading),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textSecondary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProtocolOptionRow(
                        label = stringResource(R.string.protocol_auto),
                        selected = uiState.selectedProtocol == ProtocolType.AUTO,
                        onClick = { viewModel.onProtocolSelected(ProtocolType.AUTO) },
                    )
                    ProtocolOptionRow(
                        label = stringResource(R.string.protocol_milink),
                        selected = uiState.selectedProtocol == ProtocolType.MILINK,
                        onClick = { viewModel.onProtocolSelected(ProtocolType.MILINK) },
                    )
                    ProtocolOptionRow(
                        label = stringResource(R.string.protocol_atv_v2),
                        selected = uiState.selectedProtocol == ProtocolType.ANDROID_TV_REMOTE_V2,
                        onClick = { viewModel.onProtocolSelected(ProtocolType.ANDROID_TV_REMOTE_V2) },
                    )
                }

                if (!uiState.testResultMessage.isNullOrBlank()) {
                    val isOk = uiState.testSuccess == true
                    val tone = if (isOk) colors.success else colors.error
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tone.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = tone,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = uiState.testResultMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::testConnection,
                        enabled = !uiState.isTesting,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("setup_test_button"),
                    ) {
                        if (uiState.isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.action_test_connection))
                        }
                    }

                    Button(
                        onClick = { viewModel.saveAndSelect(onDeviceSaved) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("setup_save_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_save_and_use),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DiscoveredDeviceCard(
    device: DiscoveredDevice,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) {
                    if (colors.isDark) colors.accent.copy(alpha = 0.12f) else colors.accentContainer
                } else {
                    colors.surface
                },
            )
            .border(
                1.dp,
                if (selected) colors.accent else colors.buttonBorder,
                RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("discovered_${device.host}"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (selected) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.textPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${device.host} · ${device.source}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (device.supportsMiLink) {
                    ProtocolBadge("MiLink :6091")
                }
                if (device.supportsAndroidTvRemoteV2) {
                    ProtocolBadge("ATV v2")
                }
            }
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accent)
        }
    }
}

@Composable
private fun ProtocolBadge(text: String) {
    val colors = JaasTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (colors.isDark) colors.buttonSurface else colors.accentContainer)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.accent,
        )
    }
}

@Composable
private fun ProtocolOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    if (colors.isDark) colors.accent.copy(alpha = 0.12f) else colors.accentContainer
                } else {
                    colors.surfaceElevated
                },
            )
            .border(
                1.dp,
                if (selected) colors.accent.copy(alpha = 0.65f) else colors.buttonBorder,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) colors.accent else colors.textSecondary, CircleShape)
                .padding(3.dp),
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(colors.accent),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
    }
}
