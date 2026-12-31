package com.example.jaasremote.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NetworkCheck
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.jaasremote.domain.connection.TransportFailoverPolicy
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.GradientDirection
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.JaasHapticType
import com.example.jaasremote.ui.components.RemoteBackgroundPhotoLayer
import com.example.jaasremote.ui.components.ThemeAndBackgroundPicker
import com.example.jaasremote.ui.components.iosLiquidGlassSurface
import com.example.jaasremote.ui.components.jaasSpringPress
import com.example.jaasremote.ui.components.performJaasHaptic
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.LocalJaasButtonFinish
import com.example.ui.theme.LocalJaasColors
import com.example.ui.theme.LocalJaasSurfaceParams
import com.example.ui.theme.rememberResolvedRemotePalette
import java.io.File

@Composable
internal fun SettingsPageScaffold(
    title: String,
    onBack: () -> Unit,
    backTag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = JaasTheme.colors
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                        .testTag(backTag),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_nav),
                        tint = colors.textPrimary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            content()
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = JaasTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun TvConnectionSettingsScreen(
    onBack: () -> Unit,
    onOpenSetup: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showForgetConfirm by remember { mutableStateOf(false) }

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
    val statusColor = when (uiState.connectionState) {
        is ConnectionState.Connected -> colors.success
        is ConnectionState.Connecting -> colors.accent
        is ConnectionState.Reconnecting,
        is ConnectionState.PairingRequired,
        is ConnectionState.PairingInProgress -> colors.warning
        is ConnectionState.Failed -> colors.error
        ConnectionState.Disconnected -> colors.textSecondary
    }

    SettingsPageScaffold(
        title = SettingsDestination.TV_CONNECTION.title,
        onBack = onBack,
        backTag = "tv_connection_back_button",
    ) {
        SettingsGroupCard {
            InfoRow(
                label = stringResource(R.string.settings_selected_tv),
                value = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv),
            )
            HorizontalDivider(color = colors.divider)
            InfoRow(
                label = stringResource(R.string.settings_ip_address),
                value = uiState.selectedDevice?.host ?: "—",
            )
            HorizontalDivider(color = colors.divider)
            InfoRow(
                label = stringResource(R.string.settings_connection_status),
                value = statusText,
                valueColor = statusColor,
            )
            HorizontalDivider(color = colors.divider)

            val activePref = uiState.selectedDevice?.preferredProtocol ?: ProtocolType.AUTO
            Text(
                text = "Protocol Preference",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary,
            )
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
                    maxLines = 2,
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
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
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
        }

        SettingsGroupCard {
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
            HorizontalDivider(color = colors.divider)
            SettingToggleRow(
                title = "Auto-switch BT ↔ Wi-Fi",
                subtitle = "Automatically fall back to the other connection when one disconnects",
                checked = uiState.settings.autoSwitchTransport,
                onCheckedChange = viewModel::setAutoSwitchTransport,
                testTag = "toggle_auto_switch_transport",
            )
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
fun BluetoothRemoteSettingsScreen(
    onBack: () -> Unit,
    onOpenTvConnection: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val btState = uiState.bluetoothState
    val autoSwitch = uiState.settings.autoSwitchTransport
    var lastNotifiedError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(btState.status, btState.errorDetail, autoSwitch) {
        if (btState.status == BluetoothHidStatus.UNAVAILABLE_OEM && autoSwitch) {
            val key = btState.errorDetail ?: btState.statusMessage
            if (lastNotifiedError != key) {
                lastNotifiedError = key
                val hint = if (uiState.selectedDevice != null) {
                    TransportFailoverPolicy.MSG_BT_TO_WIFI
                } else {
                    "BT HID unavailable — tap Use Wi-Fi to connect over Wi-Fi"
                }
                snackbarHostState.showSnackbar(
                    message = hint,
                    duration = SnackbarDuration.Short,
                )
            }
        } else if (btState.status != BluetoothHidStatus.UNAVAILABLE_OEM) {
            lastNotifiedError = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsPageScaffold(
            title = SettingsDestination.BLUETOOTH_REMOTE.title,
            onBack = onBack,
            backTag = "bt_settings_back_button",
        ) {
            SettingsGroupCard {
                BluetoothRemoteSettingsSection(
                    btState = btState,
                    requiredPermissions = viewModel.bluetoothRequiredPermissions(),
                    onRefreshCapability = viewModel::refreshBluetoothCapability,
                    onRegister = viewModel::registerBluetoothHid,
                    onRetryRegister = viewModel::retryRegisterBluetoothHid,
                    onUnregister = viewModel::unregisterBluetoothHid,
                    onRequestDiscoverable = { viewModel.buildBluetoothDiscoverableIntent(120) },
                    onDiscoverableResult = viewModel::onBluetoothDiscoverableResult,
                    onConnectHost = viewModel::connectBluetoothHost,
                    onDisconnectHost = viewModel::disconnectBluetoothHost,
                    onReconnectLast = viewModel::reconnectLastBluetoothHost,
                    onRefreshHosts = viewModel::refreshBluetoothBondedHosts,
                    onUseWifi = {
                        viewModel.setPreferredTransport(RemoteTransport.WIFI)
                        onOpenTvConnection()
                    },
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("bt_settings_snackbar"),
        )
    }
}

@Composable
fun ThemesAndBackgroundSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val customBg = uiState.settings.customBackground
    val previewPalette = rememberResolvedRemotePalette(
        surfaceTheme = uiState.settings.remoteSurfaceTheme,
        customBackground = customBg,
        baseColors = colors,
    )
    val previewBrush = if (previewPalette.gradientStops.size >= 2) {
        if (previewPalette.gradientDirection == GradientDirection.DIAGONAL) {
            Brush.linearGradient(previewPalette.gradientStops)
        } else {
            Brush.verticalGradient(previewPalette.gradientStops)
        }
    } else {
        Brush.verticalGradient(
            listOf(previewPalette.extendedColors.background, previewPalette.extendedColors.surface),
        )
    }
    val previewAccent = previewPalette.extendedColors.accent
    val previewDark = previewPalette.extendedColors.isDark
    val previewParams = previewPalette.surfaceParams
    val previewIsFlat = previewParams.isVisuallyFlat
    val previewPhotoFile = remember(previewPalette.customPhotoPath) {
        previewPalette.customPhotoPath?.let { path -> File(path).takeIf { it.exists() } }
    }
    val bgBlur = previewParams.bgBlurPercent.coerceIn(0f, 1f)
    val orbSpread = 1f + bgBlur * 0.55f
    val orbSoften = 1f - bgBlur * 0.30f

    SettingsPageScaffold(
        title = SettingsDestination.THEMES_BACKGROUND.title,
        onBack = onBack,
        backTag = "themes_bg_back_button",
    ) {
        // Live Interactive Surface Preview Card reflecting exact BG Blur, Opacity, Frost, Projection & Shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(previewBrush)
                .border(
                    1.dp,
                    when {
                        previewIsFlat -> previewPalette.extendedColors.buttonBorder
                        previewDark -> Color.White.copy(alpha = 0.24f)
                        else -> previewAccent.copy(alpha = 0.28f)
                    },
                    RoundedCornerShape(22.dp),
                )
                .testTag("themes_live_preview_card"),
        ) {
            if (customBg.mode == RemoteBackgroundMode.CUSTOM_PHOTO && previewPhotoFile != null) {
                RemoteBackgroundPhotoLayer(
                    photoFile = previewPhotoFile,
                    config = customBg,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (!previewIsFlat || bgBlur > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val primaryAlpha = (if (previewDark) 0.28f else 0.24f) * orbSoften
                    val secondaryAlpha = (if (previewDark) 0.22f else 0.18f) * orbSoften
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(previewAccent.copy(alpha = primaryAlpha), Color.Transparent),
                            center = Offset(size.width * 0.18f, size.height * 0.22f),
                            radius = size.maxDimension * 0.52f * orbSpread,
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.22f),
                        radius = size.maxDimension * 0.52f * orbSpread,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (previewDark) Color(0xFF6366F1) else Color(0xFFFFFFFF)).copy(alpha = secondaryAlpha),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.80f),
                            radius = size.maxDimension * 0.56f * orbSpread,
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.80f),
                        radius = size.maxDimension * 0.56f * orbSpread,
                    )
                }
            }
            if (previewPalette.overlayScrimColor.alpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(previewPalette.overlayScrimColor),
                )
            }

            CompositionLocalProvider(
                LocalJaasColors provides previewPalette.extendedColors,
                LocalJaasButtonFinish provides previewPalette.buttonFinish,
                LocalJaasSurfaceParams provides previewParams,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = uiState.settings.remoteSurfaceTheme.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = previewPalette.extendedColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${if (previewIsFlat) "Plain Flat" else "Glass Projection"} · ${customBg.mode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = previewPalette.extendedColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(previewAccent),
                            )
                            Text(
                                text = "Opacity ${(previewParams.buttonOpacity * 100f).toInt()}% · Frost ${(previewParams.buttonFrost * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewPalette.extendedColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Live mini remote buttons reflecting every surface slider in real time
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .iosLiquidGlassSurface(
                                        shape = CircleShape,
                                        transparency = previewParams.buttonOpacity,
                                        tintOverride = previewPalette.extendedColors.error,
                                        accentColor = previewAccent,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = "Preview power button",
                                    tint = previewPalette.extendedColors.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .iosLiquidGlassSurface(
                                        shape = CircleShape,
                                        transparency = previewParams.buttonOpacity,
                                        accentColor = previewAccent,
                                        isActive = false,
                                    ),
                            ) {
                                Text(
                                    text = "OK",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = previewPalette.extendedColors.textPrimary,
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .iosLiquidGlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    transparency = previewParams.buttonOpacity,
                                    accentColor = previewAccent,
                                )
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "Remote",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = previewPalette.extendedColors.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        SettingsGroupCard {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleSmall,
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
                text = "Surface Finish",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactSegmentChip(
                    label = "Liquid Glass",
                    selected = uiState.settings.uiStyle == UiStyle.LIQUID_GLASS,
                    enabled = true,
                    onClick = { viewModel.setUiStyle(UiStyle.LIQUID_GLASS) },
                    modifier = Modifier.weight(1f).testTag("settings_style_glass"),
                )
                CompactSegmentChip(
                    label = "Classic",
                    selected = uiState.settings.uiStyle == UiStyle.CLASSIC,
                    enabled = true,
                    onClick = { viewModel.setUiStyle(UiStyle.CLASSIC) },
                    modifier = Modifier.weight(1f).testTag("settings_style_classic"),
                )
            }
        }

        SettingsGroupCard {
            ThemeAndBackgroundPicker(
                selectedTheme = uiState.settings.remoteSurfaceTheme,
                onSelectTheme = viewModel::setRemoteSurfaceTheme,
                customBackground = uiState.settings.customBackground,
                onCustomBackgroundChange = viewModel::setCustomBackground,
                onClearCustomBackground = viewModel::clearCustomBackground,
            )
        }
    }
}

@Composable
fun ControlsAndHapticsSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current

    SettingsPageScaffold(
        title = SettingsDestination.CONTROLS_HAPTICS.title,
        onBack = onBack,
        backTag = "controls_haptics_back_button",
    ) {
        SettingsGroupCard {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                performJaasHaptic(
                                    view = view,
                                    vibrationEnabled = true,
                                    type = JaasHapticType.DETENT_TICK,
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
        }

        SettingsGroupCard {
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
    }
}

@Composable
internal fun InfoRow(
    label: String,
    value: String,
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
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CompactSegmentChip(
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
            .jaasSpringPress(enabled = enabled)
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
            .padding(horizontal = 8.dp),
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
internal fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    subtitle: String? = null,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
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
