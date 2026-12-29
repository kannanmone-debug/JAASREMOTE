package com.example.jaasremote.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.RemoteModelsAndThemesPicker
import com.example.ui.theme.JaasTheme

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenInputStudio: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showForgetConfirm by remember { mutableStateOf(false) }

    // 4 collapsible accordion groups — all collapsed by default for clean compact scanning
    var tvExpanded by remember { mutableStateOf(false) }
    var btExpanded by remember { mutableStateOf(false) }
    var appearanceExpanded by remember { mutableStateOf(false) }
    var modelsExpanded by remember { mutableStateOf(false) }
    var controlsExpanded by remember { mutableStateOf(false) }

    val statusText by remember(uiState.connectionState) {
        derivedStateOf {
            when (val st = uiState.connectionState) {
                is ConnectionState.Connected ->
                    "Connected · ${st.protocol.shortLabel}" + (st.latencyMs?.let { " (${it}ms)" }.orEmpty())
                is ConnectionState.Connecting -> "Connecting · ${st.protocol.shortLabel}"
                is ConnectionState.Reconnecting -> "Reconnecting (#${st.attempt})"
                is ConnectionState.PairingRequired -> "Pairing required"
                is ConnectionState.PairingInProgress -> "Verifying…"
                is ConnectionState.Failed -> "Failed"
                ConnectionState.Disconnected -> "Disconnected"
            }
        }
    }

    val tvSubtitle by remember(uiState.selectedDevice, uiState.connectionState) {
        derivedStateOf {
            uiState.selectedDevice?.let { dev ->
                val stateLabel = when {
                    uiState.connectionState.isConnected -> "Connected"
                    uiState.connectionState is ConnectionState.Connecting -> "Connecting"
                    uiState.connectionState is ConnectionState.Reconnecting -> "Reconnecting"
                    uiState.connectionState is ConnectionState.PairingRequired -> "Pairing required"
                    else -> "Disconnected"
                }
                "${dev.name} • ${dev.host} • $stateLabel"
            } ?: "No TV • Tap to set up"
        }
    }

    val statusColor = when (uiState.connectionState) {
        is ConnectionState.Connected -> colors.success
        is ConnectionState.Connecting -> colors.accent
        is ConnectionState.Reconnecting,
        is ConnectionState.PairingRequired,
        is ConnectionState.PairingInProgress -> colors.warning
        is ConnectionState.Failed -> colors.error
        ConnectionState.Disconnected -> colors.textSecondary
    }

    val btSubtitle by remember(uiState.bluetoothState.status, uiState.bluetoothState.pairedHosts) {
        derivedStateOf {
            "${uiState.bluetoothState.status.displayLabel} • ${uiState.bluetoothState.pairedHosts.size} Paired"
        }
    }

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        .testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_nav),
                        tint = colors.textPrimary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )
            }

            // 1. TV Connection (collapsed by default)
            AccordionSectionCard(
                title = "TV Connection",
                subtitle = tvSubtitle,
                icon = Icons.Rounded.Tv,
                expanded = tvExpanded,
                onToggle = { tvExpanded = !tvExpanded },
                testTag = "accordion_tv_connection",
            ) {
                InfoRow(
                    label = stringResource(R.string.settings_selected_tv),
                    value = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv),
                )
                HorizontalDivider(color = colors.divider)
                InfoRow(
                    label = stringResource(R.string.settings_ip_address),
                    value = uiState.selectedDevice?.host ?: "—",
                    monospace = true,
                )
                HorizontalDivider(color = colors.divider)
                InfoRow(
                    label = stringResource(R.string.settings_connection_status),
                    value = statusText,
                    valueColor = statusColor,
                )
                HorizontalDivider(color = colors.divider)

                val activePref = uiState.selectedDevice?.preferredProtocol ?: ProtocolType.AUTO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactSegmentChip(
                        label = "Auto",
                        selected = activePref == ProtocolType.AUTO,
                        enabled = uiState.selectedDevice != null,
                        onClick = { viewModel.setProtocolPreference(ProtocolType.AUTO) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactSegmentChip(
                        label = "MiLink",
                        selected = activePref == ProtocolType.MILINK,
                        enabled = uiState.selectedDevice != null,
                        onClick = { viewModel.setProtocolPreference(ProtocolType.MILINK) },
                        modifier = Modifier.weight(1f),
                    )
                    CompactSegmentChip(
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
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::testConnection,
                        enabled = uiState.selectedDevice != null && !uiState.isTesting,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_test_button"),
                    ) {
                        if (uiState.isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Test", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Button(
                        onClick = onOpenSetup,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceElevated,
                            contentColor = colors.textPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_setup_button"),
                    ) {
                        Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Add / Edit", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_disconnect_button"),
                    ) {
                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (uiState.connectionState.isConnected) "Disconnect" else "Connect",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = { showForgetConfirm = true },
                        enabled = uiState.selectedDevice != null,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_forget_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Forget TV", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_auto_connect),
                    checked = uiState.settings.autoConnect,
                    onCheckedChange = viewModel::setAutoConnect,
                    testTag = "toggle_auto_connect",
                )
                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_auto_reconnect),
                    checked = uiState.settings.autoReconnect,
                    onCheckedChange = viewModel::setAutoReconnect,
                    testTag = "toggle_auto_reconnect",
                )
            }

            // 2. Bluetooth Remote (collapsed by default)
            AccordionSectionCard(
                title = "Bluetooth Remote",
                subtitle = btSubtitle,
                icon = Icons.Rounded.Bluetooth,
                expanded = btExpanded,
                onToggle = { btExpanded = !btExpanded },
                testTag = "accordion_bluetooth_remote",
            ) {
                BluetoothRemoteSettingsSection(
                    btState = uiState.bluetoothState,
                    requiredPermissions = viewModel.bluetoothRequiredPermissions(),
                    onRefreshCapability = viewModel::refreshBluetoothCapability,
                    onRegister = viewModel::registerBluetoothHid,
                    onUnregister = viewModel::unregisterBluetoothHid,
                    onRequestDiscoverable = { viewModel.buildBluetoothDiscoverableIntent(120) },
                    onDiscoverableResult = viewModel::onBluetoothDiscoverableResult,
                    onConnectHost = viewModel::connectBluetoothHost,
                    onDisconnectHost = viewModel::disconnectBluetoothHost,
                    onReconnectLast = viewModel::reconnectLastBluetoothHost,
                    onRefreshHosts = viewModel::refreshBluetoothBondedHosts,
                )
            }

            // 3. Appearance & Layout (collapsed by default)
            AccordionSectionCard(
                title = "Appearance & Layout",
                subtitle = "${uiState.settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }} • ${if (uiState.settings.uiStyle == UiStyle.LIQUID_GLASS) "Liquid Glass" else "Classic"}",
                icon = Icons.Rounded.Palette,
                expanded = appearanceExpanded,
                onToggle = { appearanceExpanded = !appearanceExpanded },
                testTag = "accordion_appearance_layout",
            ) {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactSegmentChip(
                        label = "System",
                        selected = uiState.settings.themeMode == AppThemeMode.SYSTEM,
                        enabled = true,
                        onClick = { viewModel.setThemeMode(AppThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f).testTag("theme_mode_system"),
                    )
                    CompactSegmentChip(
                        label = "Light",
                        selected = uiState.settings.themeMode == AppThemeMode.LIGHT,
                        enabled = true,
                        onClick = { viewModel.setThemeMode(AppThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f).testTag("theme_mode_light"),
                    )
                    CompactSegmentChip(
                        label = "Dark",
                        selected = uiState.settings.themeMode == AppThemeMode.DARK,
                        enabled = true,
                        onClick = { viewModel.setThemeMode(AppThemeMode.DARK) },
                        modifier = Modifier.weight(1f).testTag("theme_mode_dark"),
                    )
                }

                Text(
                    text = "Interface Style",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactSegmentChip(
                        label = "Classic",
                        selected = uiState.settings.uiStyle == UiStyle.CLASSIC,
                        enabled = true,
                        onClick = { viewModel.setUiStyle(UiStyle.CLASSIC) },
                        modifier = Modifier.weight(1f).testTag("settings_style_classic"),
                    )
                    CompactSegmentChip(
                        label = "Liquid Glass",
                        selected = uiState.settings.uiStyle == UiStyle.LIQUID_GLASS,
                        enabled = true,
                        onClick = { viewModel.setUiStyle(UiStyle.LIQUID_GLASS) },
                        modifier = Modifier.weight(1f).testTag("settings_style_glass"),
                    )
                }

                HorizontalDivider(color = colors.divider)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { modelsExpanded = !modelsExpanded }
                        .padding(vertical = 6.dp)
                        .testTag("settings_remote_model_row"),
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Remote Model",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${uiState.settings.remoteScreenModel.displayName} • ${uiState.settings.remoteSurfaceTheme.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        if (modelsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }
                AnimatedVisibility(visible = modelsExpanded) {
                    RemoteModelsAndThemesPicker(
                        selectedModel = uiState.settings.remoteScreenModel,
                        selectedTheme = uiState.settings.remoteSurfaceTheme,
                        selectedDPadStyle = uiState.settings.dPadStyle,
                        onSelectModel = viewModel::setRemoteScreenModel,
                        onSelectTheme = viewModel::setRemoteSurfaceTheme,
                        onSelectDPadStyle = viewModel::setDPadStyle,
                        customBackground = uiState.settings.customBackground,
                        onCustomBackgroundChange = viewModel::setCustomBackground,
                        onClearCustomBackground = viewModel::clearCustomBackground,
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                    )
                }
                HorizontalDivider(color = colors.divider)
                NavLinkRow(
                    title = "Customize Layout & Buttons",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onOpenCustomize,
                    testTag = "settings_open_customize",
                )
                HorizontalDivider(color = colors.divider)
                NavLinkRow(
                    title = "Keyboard & Mouse Studio",
                    icon = Icons.Rounded.Keyboard,
                    onClick = onOpenInputStudio,
                    testTag = "settings_open_input_studio",
                )
            }

            // 4. Controls (collapsed by default)
            AccordionSectionCard(
                title = "Controls",
                subtitle = "Volume • Vibration • Screen • Apps",
                icon = Icons.Rounded.Tune,
                expanded = controlsExpanded,
                onToggle = { controlsExpanded = !controlsExpanded },
                testTag = "accordion_controls",
            ) {
                SettingToggleRow(
                    title = stringResource(R.string.settings_use_phone_volume_keys),
                    checked = uiState.settings.usePhoneVolumeKeys,
                    onCheckedChange = viewModel::setUsePhoneVolumeKeys,
                    testTag = "toggle_use_phone_volume_keys",
                )
                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_vibration),
                    checked = uiState.settings.vibrationEnabled,
                    onCheckedChange = viewModel::setVibration,
                    testTag = "toggle_vibration",
                )
                if (uiState.settings.vibrationEnabled) {
                    val view = androidx.compose.ui.platform.LocalView.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Strength",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.weight(1f))
                        HapticIntensity.entries.forEach { level ->
                            val selected = uiState.settings.hapticIntensity == level
                            Surface(
                                onClick = {
                                    viewModel.setHapticIntensity(level)
                                    com.example.jaasremote.ui.components.performJaasHaptic(
                                        view = view,
                                        vibrationEnabled = true,
                                        type = com.example.jaasremote.ui.components.JaasHapticType.DETENT_TICK,
                                        intensity = level,
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.accent else colors.buttonBorder,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .testTag("haptic_intensity_${level.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = level.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_keep_screen_on),
                    checked = uiState.settings.keepScreenOn,
                    onCheckedChange = viewModel::setKeepScreenOn,
                    testTag = "toggle_keep_screen_on",
                )
                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_show_favorites_strip),
                    checked = uiState.settings.showFavoriteAppsStrip,
                    onCheckedChange = viewModel::setShowFavoriteAppsStrip,
                    testTag = "toggle_show_favorites_strip",
                )
                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_show_media_tab),
                    checked = uiState.settings.showMediaTab,
                    onCheckedChange = viewModel::setShowMediaTab,
                    testTag = "toggle_show_media_tab",
                )
                HorizontalDivider(color = colors.divider)
                SettingToggleRow(
                    title = stringResource(R.string.settings_show_numpad_tab),
                    checked = uiState.settings.showNumpadTab,
                    onCheckedChange = viewModel::setShowNumpadTab,
                    testTag = "toggle_show_numpad_tab",
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showForgetConfirm && uiState.selectedDevice != null) {
        AlertDialog(
            onDismissRequest = { showForgetConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textPrimary,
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
                        containerColor = colors.error,
                        contentColor = Color.White,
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
private fun AccordionSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val colors = JaasTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (expanded) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (expanded) colors.accent else colors.textPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!expanded) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.textSecondary,
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(color = colors.divider)
                content()
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    valueColor: Color = JaasTheme.colors.textPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = JaasTheme.colors.textSecondary,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (monospace) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompactSegmentChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    if (colors.isDark) colors.accent.copy(alpha = 0.18f) else colors.accentContainer
                } else {
                    colors.surfaceElevated
                },
            )
            .border(
                1.dp,
                if (selected) colors.accent else colors.buttonBorder,
                RoundedCornerShape(14.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = when {
                !enabled -> colors.textSecondary.copy(alpha = 0.4f)
                selected -> colors.accent
                else -> colors.textPrimary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NavLinkRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
            .testTag(testTag),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                checkedBorderColor = Color.Transparent,
            ),
        )
    }
}
