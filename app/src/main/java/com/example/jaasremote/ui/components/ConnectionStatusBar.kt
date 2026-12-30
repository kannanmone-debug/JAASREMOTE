package com.example.jaasremote.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.BarShapeOption
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ModeTabDisplayStyle
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TransportBarSize
import com.example.jaasremote.domain.model.UiStyle
import com.example.ui.theme.JaasTheme

/**
 * Non-blocking connection status pill displayed cleanly below the remote top bar.
 * Never reports "Connected" unless the active transport adapter has verified the session.
 */
@Composable
fun ConnectionStatusBar(
    connectionState: ConnectionState,
    hasSavedDevice: Boolean,
    isWifiOnline: Boolean,
    translucent: Boolean,
    onRetry: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier,
    activeTransport: RemoteTransport = RemoteTransport.BLUETOOTH,
    bluetoothState: BluetoothHidState = BluetoothHidState(),
    onOpenBluetoothSettings: () -> Unit = onOpenSetup,
) {
    val colors = JaasTheme.colors
    val glass = JaasTheme.glass
    val isBluetooth = activeTransport == RemoteTransport.BLUETOOTH

    val dotColor by animateColorAsState(
        targetValue = if (isBluetooth) {
            when (bluetoothState.status) {
                BluetoothHidStatus.CONNECTED -> colors.success
                BluetoothHidStatus.REGISTERED_DISCONNECTED -> colors.accent
                BluetoothHidStatus.REGISTERING,
                BluetoothHidStatus.CONNECTING,
                BluetoothHidStatus.DISCONNECTING,
                BluetoothHidStatus.PERMISSION_REQUIRED,
                BluetoothHidStatus.BLUETOOTH_DISABLED -> colors.warning
                BluetoothHidStatus.UNSUPPORTED_API,
                BluetoothHidStatus.NO_HARDWARE,
                BluetoothHidStatus.UNAVAILABLE_OEM,
                BluetoothHidStatus.ERROR -> colors.error
                BluetoothHidStatus.IDLE -> colors.textMuted
            }
        } else {
            when {
                !hasSavedDevice -> colors.textMuted
                connectionState is ConnectionState.Connected -> colors.success
                connectionState is ConnectionState.Connecting -> colors.accent
                connectionState is ConnectionState.Reconnecting -> colors.warning
                connectionState is ConnectionState.PairingRequired ||
                    connectionState is ConnectionState.PairingInProgress -> colors.warning
                connectionState is ConnectionState.Failed -> colors.error
                else -> colors.textMuted
            }
        },
        label = "status_dot_color",
    )

    val pulsing = if (isBluetooth) {
        bluetoothState.status == BluetoothHidStatus.REGISTERING ||
            bluetoothState.status == BluetoothHidStatus.CONNECTING ||
            bluetoothState.status == BluetoothHidStatus.DISCONNECTING
    } else {
        connectionState is ConnectionState.Connecting ||
            connectionState is ConnectionState.Reconnecting ||
            connectionState is ConnectionState.PairingInProgress
    }
    val pulseTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = if (pulsing) 0.35f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "status_pulse_alpha",
    )

    val titleText = if (isBluetooth) {
        val hostSuffix = bluetoothState.connectedHost?.name?.let { " · $it" }.orEmpty()
        "${bluetoothState.status.displayLabel}$hostSuffix"
    } else {
        when {
            !hasSavedDevice -> stringResource(R.string.msg_no_tv_saved)
            !isWifiOnline && !connectionState.isConnected -> stringResource(R.string.msg_wifi_offline)
            connectionState is ConnectionState.Connected -> {
                val latency = connectionState.latencyMs?.let { " · ${it}ms" }.orEmpty()
                "${stringResource(R.string.status_connected)} · ${connectionState.protocol.shortLabel}$latency"
            }
            connectionState is ConnectionState.Connecting ->
                "${stringResource(R.string.status_connecting)} ${connectionState.protocol.shortLabel}"
            connectionState is ConnectionState.Reconnecting ->
                "${stringResource(R.string.status_reconnecting)} (#${connectionState.attempt})"
            connectionState is ConnectionState.PairingRequired ->
                stringResource(R.string.status_pairing_required)
            connectionState is ConnectionState.PairingInProgress ->
                stringResource(R.string.status_pairing_in_progress)
            connectionState is ConnectionState.Failed ->
                stringResource(R.string.status_failed)
            else -> stringResource(R.string.status_disconnected)
        }
    }

    val detailText: String? = if (isBluetooth) {
        if (bluetoothState.isConnected) null else bluetoothState.statusMessage
    } else {
        when (connectionState) {
            is ConnectionState.Failed -> connectionState.message
            is ConnectionState.Connecting -> connectionState.detail
            is ConnectionState.PairingRequired -> connectionState.reason
            is ConnectionState.Reconnecting -> connectionState.lastError
            else -> null
        }
    }

    val bgColor = if (translucent) glass.statusBarFill else colors.statusBarFill
    val borderColor = if (translucent) glass.statusBarBorder else colors.statusBarBorder
    val shape = RoundedCornerShape(18.dp)

    val barSp = JaasTheme.surfaceParams
    val shadowMod = if (barSp.buttonShadow > 0.01f) {
        Modifier.shadow(
            elevation = ((3f * barSp.buttonShadow / 0.45f).coerceIn(0f, 10f)).dp,
            shape = shape,
            ambientColor = colors.shadow,
            spotColor = colors.shadow,
        )
    } else {
        Modifier
    }

    val wifiActive = connectionState is ConnectionState.Connected
    val btActive = bluetoothState.isConnected
    val wifiShortLabel = when (connectionState) {
        is ConnectionState.Connected -> "Wi-Fi · ${connectionState.protocol.shortLabel}"
        is ConnectionState.Connecting,
        is ConnectionState.Reconnecting -> "Wi-Fi · Connecting"
        is ConnectionState.PairingRequired, is ConnectionState.PairingInProgress -> "Wi-Fi · Pair"
        is ConnectionState.Failed -> "Wi-Fi · Failed"
        ConnectionState.Disconnected -> "Wi-Fi · Off"
    }
    val btShortLabel = when (bluetoothState.status) {
        BluetoothHidStatus.CONNECTED -> "BT HID · Ready"
        BluetoothHidStatus.REGISTERED_DISCONNECTED -> "BT HID · Standby"
        BluetoothHidStatus.CONNECTING, BluetoothHidStatus.REGISTERING -> "BT HID · Connecting"
        BluetoothHidStatus.BLUETOOTH_DISABLED -> "BT HID · BT Off"
        BluetoothHidStatus.PERMISSION_REQUIRED -> "BT HID · Perm"
        BluetoothHidStatus.UNSUPPORTED_API,
        BluetoothHidStatus.NO_HARDWARE,
        BluetoothHidStatus.UNAVAILABLE_OEM -> "BT HID · N/A"
        else -> "BT HID · Idle"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .then(shadowMod)
                .clip(shape)
                .background(bgColor)
                .border(1.dp, borderColor, shape)
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                .testTag("connection_status_bar"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(if (pulsing) pulseAlpha else 1f)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!detailText.isNullOrBlank()) {
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (isBluetooth) {
                if (!bluetoothState.isConnected) {
                    val showReconnect = !bluetoothState.lastHostAddress.isNullOrBlank() &&
                        bluetoothState.hasPermissions &&
                        bluetoothState.isBluetoothEnabled &&
                        bluetoothState.supportsHidApi
                    TextButton(
                        onClick = if (showReconnect) onRetry else onOpenBluetoothSettings,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("status_bluetooth_action_button"),
                    ) {
                        Text(
                            if (showReconnect) stringResource(R.string.action_connect)
                            else stringResource(R.string.cd_settings),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            } else {
                when {
                    !hasSavedDevice -> {
                        TextButton(
                            onClick = onOpenSetup,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("status_setup_button"),
                        ) {
                            Icon(Icons.Rounded.Tv, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_setup_tv), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    connectionState is ConnectionState.PairingRequired -> {
                        TextButton(
                            onClick = onOpenPairing,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.warning),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("status_enter_code_button"),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_enter_code), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    !connectionState.isConnected &&
                        connectionState !is ConnectionState.Connecting &&
                        connectionState !is ConnectionState.PairingInProgress -> {
                        TextButton(
                            onClick = onRetry,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("status_retry_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Dual independent live transport status badges (always visible separately)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .testTag("dual_transport_status_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DualMiniBadge(
                label = wifiShortLabel,
                dotColor = when {
                    wifiActive -> colors.success
                    connectionState is ConnectionState.Failed -> colors.error
                    connectionState is ConnectionState.Connecting || connectionState is ConnectionState.Reconnecting -> colors.warning
                    else -> colors.textMuted
                },
                bgColor = bgColor,
                borderColor = if (wifiActive) colors.success.copy(alpha = 0.45f) else borderColor,
                modifier = Modifier.weight(1f).testTag("dual_badge_wifi"),
            )
            DualMiniBadge(
                label = btShortLabel,
                dotColor = when {
                    btActive -> colors.success
                    bluetoothState.status == BluetoothHidStatus.ERROR ||
                        bluetoothState.status == BluetoothHidStatus.UNAVAILABLE_OEM ||
                        bluetoothState.status == BluetoothHidStatus.UNSUPPORTED_API ||
                        bluetoothState.status == BluetoothHidStatus.NO_HARDWARE -> colors.error
                    bluetoothState.status == BluetoothHidStatus.REGISTERED_DISCONNECTED -> colors.accent
                    bluetoothState.status == BluetoothHidStatus.CONNECTING ||
                        bluetoothState.status == BluetoothHidStatus.REGISTERING ||
                        bluetoothState.status == BluetoothHidStatus.BLUETOOTH_DISABLED ||
                        bluetoothState.status == BluetoothHidStatus.PERMISSION_REQUIRED -> colors.warning
                    else -> colors.textMuted
                },
                bgColor = bgColor,
                borderColor = if (btActive) colors.success.copy(alpha = 0.45f) else borderColor,
                modifier = Modifier.weight(1f).testTag("dual_badge_bluetooth"),
            )
        }
    }
}

@Composable
private fun DualMiniBadge(
    label: String,
    dotColor: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = JaasTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Single compact remote header bar merging the `Wi-Fi | BT` segmented switch,
 * live status dot, and `Connect` / `Retry` / `Code` / `Setup` action into one row.
 */
@Composable
fun CompactRemoteStatusBar(
    activeTransport: RemoteTransport,
    connectionState: ConnectionState,
    bluetoothState: BluetoothHidState,
    hasSavedDevice: Boolean,
    isWifiOnline: Boolean,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSelectTransport: (RemoteTransport) -> Unit,
    onRetry: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    modifier: Modifier = Modifier,
    config: TransportBarConfig = TransportBarConfig(),
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onEditTap: (() -> Unit)? = null,
) {
    if (!config.visible && !isEditMode) return
    val colors = JaasTheme.colors
    val view = LocalView.current
    val shape = when (config.shape) {
        BarShapeOption.PILL -> RoundedCornerShape(24.dp)
        BarShapeOption.ROUNDED -> RoundedCornerShape(14.dp)
        BarShapeOption.SQUARE -> RoundedCornerShape(6.dp)
    }
    val innerSegShape = when (config.shape) {
        BarShapeOption.PILL -> RoundedCornerShape(19.dp)
        BarShapeOption.ROUNDED -> RoundedCornerShape(11.dp)
        BarShapeOption.SQUARE -> RoundedCornerShape(4.dp)
    }
    val isCompactDots = config.size == TransportBarSize.COMPACT_DOTS
    val isSlim = config.size == TransportBarSize.SLIM || isCompactDots
    val itemVisualHeight = if (isSlim) 34.dp else 44.dp
    val effectiveStyle = surfaceStyle.copy(
        isGlass = config.appearance == RemoteCanvasAppearance.LIQUID_GLASS ||
            (config.appearance == RemoteCanvasAppearance.SOLID && surfaceStyle.isGlass),
    )

    val isBluetooth by remember(activeTransport) {
        derivedStateOf { activeTransport == RemoteTransport.BLUETOOTH }
    }
    val wifiLive by remember(connectionState) {
        derivedStateOf { connectionState is ConnectionState.Connected }
    }
    val btLive by remember(bluetoothState.status, bluetoothState.connectedHost) {
        derivedStateOf { bluetoothState.isConnected }
    }
    val isAnyActive by remember(wifiLive, btLive) {
        derivedStateOf { wifiLive || btLive }
    }

    val activeDotColor by animateColorAsState(
        targetValue = if (isBluetooth) {
            when (bluetoothState.status) {
                BluetoothHidStatus.CONNECTED -> colors.success
                BluetoothHidStatus.REGISTERED_DISCONNECTED -> colors.accent
                BluetoothHidStatus.REGISTERING,
                BluetoothHidStatus.CONNECTING,
                BluetoothHidStatus.PERMISSION_REQUIRED,
                BluetoothHidStatus.BLUETOOTH_DISABLED -> colors.warning
                BluetoothHidStatus.UNSUPPORTED_API,
                BluetoothHidStatus.NO_HARDWARE,
                BluetoothHidStatus.UNAVAILABLE_OEM,
                BluetoothHidStatus.ERROR -> colors.error
                else -> colors.textMuted
            }
        } else {
            when {
                !hasSavedDevice -> colors.textMuted
                connectionState is ConnectionState.Connected -> colors.success
                connectionState is ConnectionState.Connecting -> colors.accent
                connectionState is ConnectionState.Reconnecting ||
                    connectionState is ConnectionState.PairingRequired ||
                    connectionState is ConnectionState.PairingInProgress -> colors.warning
                connectionState is ConnectionState.Failed -> colors.error
                else -> colors.textMuted
            }
        },
        label = "compact_status_dot",
    )

    val hasBtTarget = !bluetoothState.lastHostAddress.isNullOrBlank() || bluetoothState.pairedHosts.isNotEmpty()
    val pulsing = if (isBluetooth) {
        bluetoothState.status == BluetoothHidStatus.CONNECTING ||
            (bluetoothState.status == BluetoothHidStatus.REGISTERING && hasBtTarget)
    } else {
        connectionState is ConnectionState.Connecting ||
            connectionState is ConnectionState.Reconnecting ||
            connectionState is ConnectionState.PairingInProgress
    }
    val pulseTransition = rememberInfiniteTransition(label = "compact_status_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = if (pulsing) 0.35f else 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "compact_pulse_alpha",
    )

    val actionLabel = if (isBluetooth) {
        when {
            btLive -> "Connected"
            bluetoothState.status == BluetoothHidStatus.CONNECTING ||
                (bluetoothState.status == BluetoothHidStatus.REGISTERING && hasBtTarget) -> "Connecting…"
            !bluetoothState.lastHostAddress.isNullOrBlank() &&
                bluetoothState.hasPermissions &&
                bluetoothState.isBluetoothEnabled &&
                bluetoothState.supportsHidApi -> "Connect"
            else -> "BT"
        }
    } else {
        when {
            !hasSavedDevice -> "Setup"
            connectionState is ConnectionState.Connected ->
                connectionState.latencyMs?.let { "${it}ms" } ?: "Live"
            connectionState is ConnectionState.Connecting ||
                connectionState is ConnectionState.Reconnecting -> "Connecting…"
            connectionState is ConnectionState.Failed -> "Retry"
            connectionState is ConnectionState.PairingRequired -> "Code"
            connectionState is ConnectionState.PairingInProgress -> "…"
            !isWifiOnline -> "Offline"
            else -> "Connect"
        }
    }

    val actionClick: () -> Unit = if (isBluetooth) {
        val canConnect = bluetoothState.hasPermissions &&
            bluetoothState.isBluetoothEnabled &&
            bluetoothState.supportsHidApi &&
            (!bluetoothState.lastHostAddress.isNullOrBlank() || bluetoothState.pairedHosts.isNotEmpty())
        when {
            btLive -> onOpenBluetoothSettings
            canConnect -> onRetry
            else -> onOpenBluetoothSettings
        }
    } else {
        when {
            !hasSavedDevice -> onOpenSetup
            connectionState is ConnectionState.PairingRequired -> onOpenPairing
            connectionState is ConnectionState.Connected -> onOpenSetup
            else -> onRetry
        }
    }

    if (!config.visible && isEditMode) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .alpha(0.65f)
                .clip(shape)
                .background(colors.buttonSurface.copy(alpha = 0.35f))
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accent else colors.buttonBorder,
                    shape = shape,
                )
                .clickable { onEditTap?.invoke() }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("connection_status_bar"),
        ) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = "Transport bar hidden",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "BT / Wi-Fi Bar (Hidden) — Tap to show",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    if (config.appearance != RemoteCanvasAppearance.OUTLINE && config.appearance != RemoteCanvasAppearance.MINIMAL) {
        val isDarkBar = colors.isDark
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .then(
                    if (isEditMode && onEditTap != null) {
                        Modifier
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.accent else colors.accent.copy(alpha = 0.35f),
                                shape = shape,
                            )
                            .clickable { onEditTap() }
                    } else {
                        Modifier
                    },
                )
                .testTag("connection_status_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("transport_selector_bar"),
            ) {
                listOf(
                    RemoteTransport.BLUETOOTH to "BT",
                    RemoteTransport.WIFI to "Wi-Fi",
                ).forEach { (transport, labelText) ->
                    val selected = transport == activeTransport
                    val icon = if (transport == RemoteTransport.WIFI) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth
                    val spPill = JaasTheme.surfaceParams
                    val pillProj = spPill.buttonProjection.coerceIn(0f, 1f)
                    val pillFrost = spPill.buttonFrost.coerceIn(0f, 1f)
                    val pillShadow = spPill.buttonShadow.coerceIn(0f, 1f)
                    val pillOpacity = spPill.buttonOpacity.coerceIn(0.20f, 1f)
                    val isPlainFlatBar = spPill.isVisuallyFlat || config.appearance == RemoteCanvasAppearance.PLAIN_FLAT
                    val activeCircleFill = when {
                        isPlainFlatBar -> Brush.verticalGradient(listOf(colors.accent.copy(alpha = pillOpacity.coerceAtLeast(0.55f)), colors.accent.copy(alpha = pillOpacity.coerceAtLeast(0.55f))))
                        isDarkBar -> Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = (0.92f * pillOpacity.coerceAtLeast(0.45f)).coerceIn(0.4f, 0.98f)),
                                Color.White.copy(alpha = (0.80f * pillOpacity.coerceAtLeast(0.45f)).coerceIn(0.35f, 0.94f)),
                            ),
                        )
                        else -> Brush.verticalGradient(
                            listOf(
                                colors.buttonElevated.copy(alpha = ((0.55f + 0.35f * pillFrost) * pillOpacity).coerceIn(0.22f, 0.96f)),
                                colors.okSurface.copy(alpha = ((0.42f + 0.30f * pillFrost) * pillOpacity).coerceIn(0.18f, 0.92f)),
                            ),
                        )
                    }
                    val inactiveCircleFill = when {
                        isPlainFlatBar -> Brush.verticalGradient(listOf(colors.buttonSurface.copy(alpha = pillOpacity), colors.buttonSurface.copy(alpha = pillOpacity)))
                        isDarkBar -> Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.24f * pillOpacity),
                                Color.White.copy(alpha = ((0.06f + 0.16f * pillFrost) * pillOpacity).coerceIn(0.04f, 0.48f)),
                            ),
                        )
                        else -> Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = ((0.38f + 0.40f * pillFrost) * pillOpacity).coerceIn(0.14f, 0.95f)),
                                Color.White.copy(alpha = ((0.20f + 0.30f * pillFrost) * pillOpacity).coerceIn(0.10f, 0.88f)),
                            ),
                        )
                    }
                    val circleBorderBrush = when {
                        isPlainFlatBar -> {
                            val c = if (selected) colors.accent else colors.buttonBorder
                            Brush.linearGradient(listOf(c, c))
                        }
                        isDarkBar -> Brush.linearGradient(
                            colors = listOf(
                                lerp(colors.buttonBorder, Color.White.copy(alpha = if (selected) 0.88f else 0.56f), pillProj),
                                lerp(colors.buttonBorder, Color.White.copy(alpha = 0.18f), pillProj),
                                lerp(colors.buttonBorder, Color.White.copy(alpha = if (selected) 0.60f else 0.38f), pillProj),
                            ),
                        )
                        else -> Brush.linearGradient(
                            colors = listOf(
                                lerp(colors.buttonBorder, Color.White.copy(alpha = 0.96f), pillProj),
                                colors.accent.copy(alpha = (if (selected) 0.36f else 0.18f) * (0.35f + 0.65f * pillProj)),
                                lerp(colors.buttonBorder, Color.White.copy(alpha = 0.76f), pillProj),
                            ),
                        )
                    }
                    val iconTint = when {
                        selected && isPlainFlatBar -> colors.onAccent
                        selected && isDarkBar -> Color(0xFF14181F)
                        selected -> colors.accent
                        isPlainFlatBar -> colors.textSecondary
                        isDarkBar -> Color.White.copy(alpha = 0.88f)
                        else -> colors.textSecondary
                    }
                    val btnShape = if (config.displayStyle == ModeTabDisplayStyle.ICON_ONLY && config.shape == BarShapeOption.PILL) {
                        CircleShape
                    } else {
                        shape
                    }
                    val sizeMod = if (config.displayStyle == ModeTabDisplayStyle.ICON_ONLY) {
                        Modifier.size(36.dp)
                    } else {
                        Modifier
                            .heightIn(min = 36.dp)
                            .padding(horizontal = 0.dp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .jaasSpringPress()
                            .then(sizeMod)
                            .then(
                                if (isPlainFlatBar || pillShadow <= 0.01f) Modifier
                                else Modifier.shadow(
                                    elevation = (((if (selected) 7f else 5f) * pillShadow / 0.45f).coerceIn(0f, 14f)).dp,
                                    shape = btnShape,
                                    ambientColor = if (isDarkBar) Color.Black.copy(alpha = 0.36f) else colors.accent.copy(alpha = if (selected) 0.24f else 0.14f),
                                    spotColor = if (isDarkBar) Color.Black.copy(alpha = 0.42f) else colors.shadow,
                                ),
                            )
                            .clip(btnShape)
                            .background(if (selected) activeCircleFill else inactiveCircleFill)
                            .border(
                                width = 1.dp,
                                brush = circleBorderBrush,
                                shape = btnShape,
                            )
                            .clickable {
                                if (isEditMode && onEditTap != null) {
                                    onEditTap()
                                } else if (!selected) {
                                    performSafeHaptic(view, vibrationEnabled, strong = false)
                                    onSelectTransport(transport)
                                }
                            }
                            .then(
                                if (config.displayStyle == ModeTabDisplayStyle.ICON_ONLY) Modifier
                                else Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                            .testTag("transport_tab_${transport.name.lowercase()}"),
                    ) {
                        if (config.displayStyle != ModeTabDisplayStyle.TEXT_ONLY) {
                            Icon(
                                imageVector = icon,
                                contentDescription = labelText,
                                tint = iconTint,
                                modifier = Modifier.size(if (config.displayStyle == ModeTabDisplayStyle.ICON_ONLY) 18.dp else 16.dp),
                            )
                        }
                        if (config.displayStyle == ModeTabDisplayStyle.ICON_AND_TEXT) {
                            Spacer(Modifier.width(5.dp))
                        }
                        if (config.displayStyle != ModeTabDisplayStyle.ICON_ONLY) {
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = iconTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (config.showLatencyBadge) {
                val pillLive = if (isBluetooth) btLive else wifiLive
                val pillText = if (isBluetooth && btLive) "BT" else actionLabel
                val isPlainFlatBadge = JaasTheme.isPlainFlat || config.appearance == RemoteCanvasAppearance.PLAIN_FLAT
                val pillFill = when {
                    isPlainFlatBadge -> Brush.verticalGradient(listOf(colors.buttonSurface, colors.buttonSurface))
                    isDarkBar -> Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.12f),
                        ),
                    )
                    else -> Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.60f),
                            Color.White.copy(alpha = 0.38f),
                        ),
                    )
                }
                val pillBorder = when {
                    isPlainFlatBadge -> Brush.linearGradient(listOf(colors.buttonBorder, colors.buttonBorder))
                    isDarkBar -> Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.56f),
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.40f),
                        ),
                    )
                    else -> Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.96f),
                            colors.accent.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.76f),
                        ),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .jaasSpringPress()
                        .heightIn(min = 34.dp)
                        .then(
                            if (isPlainFlatBadge) Modifier
                            else Modifier.shadow(
                                5.dp,
                                RoundedCornerShape(18.dp),
                                ambientColor = if (isDarkBar) Color.Black.copy(alpha = 0.32f) else colors.accent.copy(alpha = 0.14f),
                                spotColor = if (isDarkBar) Color.Black.copy(alpha = 0.38f) else colors.shadow,
                            ),
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(pillFill)
                        .border(1.dp, pillBorder, RoundedCornerShape(18.dp))
                        .clickable {
                            if (isEditMode && onEditTap != null) onEditTap() else actionClick()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag(
                            when {
                                isBluetooth -> "status_bluetooth_action_button"
                                !hasSavedDevice -> "status_setup_button"
                                connectionState is ConnectionState.PairingRequired -> "status_enter_code_button"
                                else -> "status_retry_button"
                            },
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(if (pulsing) pulseAlpha else 1f)
                            .clip(CircleShape)
                            .background(if (pillLive) colors.success else activeDotColor),
                    )
                    if (!isCompactDots) {
                        AnimatedContent(
                            targetState = pillText,
                            transitionSpec = {
                                (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 }) togetherWith
                                    (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 3 })
                            },
                            label = "status_pill_text_anim",
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    pillLive -> colors.success
                                    connectionState is ConnectionState.PairingRequired -> colors.warning
                                    isDarkBar -> Color.White.copy(alpha = 0.90f)
                                    else -> colors.textSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val barContainerMod = modifier
        .fillMaxWidth()
        .then(
            if (isEditMode && onEditTap != null) {
                Modifier.border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accent else colors.accent.copy(alpha = 0.35f),
                    shape = shape,
                )
            } else {
                Modifier
            },
        )
        .testTag("connection_status_bar")

    @Composable
    fun BarBody() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = if (isSlim) 2.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // BT | Wi-Fi segmented toggle
            Row(
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("transport_selector_bar"),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    RemoteTransport.BLUETOOTH to "BT",
                    RemoteTransport.WIFI to "Wi-Fi",
                ).forEach { (transport, shortText) ->
                    val selected = transport == activeTransport
                    val live = if (transport == RemoteTransport.WIFI) wifiLive else btLive
                    val segBg by animateColorAsState(
                        targetValue = if (selected) {
                            if (colors.isDark) colors.accent.copy(alpha = 0.24f) else colors.accentContainer
                        } else {
                            Color.Transparent
                        },
                        label = "seg_bg_${transport.name}",
                    )
                    val segFg by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.textSecondary,
                        label = "seg_fg_${transport.name}",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = itemVisualHeight)
                            .clip(innerSegShape)
                            .background(segBg)
                            .clickable {
                                if (isEditMode && onEditTap != null) {
                                    onEditTap()
                                } else if (!selected) {
                                    performSafeHaptic(view, vibrationEnabled, strong = false)
                                    onSelectTransport(transport)
                                }
                            }
                            .padding(horizontal = if (isCompactDots) 6.dp else 8.dp, vertical = if (isSlim) 4.dp else 6.dp)
                            .testTag("transport_tab_${transport.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isCompactDots) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        live -> colors.success
                                        selected -> activeDotColor
                                        else -> colors.textMuted.copy(alpha = 0.45f)
                                    },
                                ),
                        )
                        val showIcon = isCompactDots || config.displayStyle != ModeTabDisplayStyle.TEXT_ONLY
                        val showText = !isCompactDots && config.displayStyle != ModeTabDisplayStyle.ICON_ONLY
                        if (showIcon) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = if (transport == RemoteTransport.WIFI) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth,
                                contentDescription = shortText,
                                tint = segFg,
                                modifier = Modifier.size(if (showText) 14.dp else 16.dp),
                            )
                        }
                        if (showText) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = shortText,
                                style = MaterialTheme.typography.labelMedium,
                                color = segFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (config.showLatencyBadge) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(if (isSlim) 18.dp else 22.dp)
                        .background(colors.divider),
                )

                // Status dot + Connect action pill
                TextButton(
                    onClick = {
                        if (isEditMode && onEditTap != null) onEditTap() else actionClick()
                    },
                    contentPadding = PaddingValues(horizontal = if (isSlim) 8.dp else 10.dp, vertical = 2.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (isAnyActive && (if (isBluetooth) btLive else wifiLive)) {
                            colors.success
                        } else if (connectionState is ConnectionState.PairingRequired) {
                            colors.warning
                        } else {
                            colors.accent
                        },
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 56.dp, minHeight = itemVisualHeight)
                        .testTag(
                            when {
                                isBluetooth -> "status_bluetooth_action_button"
                                !hasSavedDevice -> "status_setup_button"
                                connectionState is ConnectionState.PairingRequired -> "status_enter_code_button"
                                else -> "status_retry_button"
                            },
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(if (pulsing) pulseAlpha else 1f)
                            .clip(CircleShape)
                            .background(activeDotColor),
                    )
                    if (!isCompactDots) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    when (config.appearance) {
        RemoteCanvasAppearance.OUTLINE -> {
            Box(
                modifier = barContainerMod
                    .clip(shape)
                    .background(Color.Transparent)
                    .border(1.2.dp, colors.accent.copy(alpha = 0.65f), shape)
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                BarBody()
            }
        }
        RemoteCanvasAppearance.MINIMAL -> {
            Box(
                modifier = barContainerMod
                    .clip(shape)
                    .background(Color.Transparent)
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                BarBody()
            }
        }
        RemoteCanvasAppearance.PLAIN_FLAT -> {
            Box(
                modifier = barContainerMod
                    .clip(shape)
                    .background(colors.buttonSurface)
                    .border(
                        1.dp,
                        if (isEditMode && isSelected) colors.accent else colors.buttonBorder,
                        shape,
                    )
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                BarBody()
            }
        }
        RemoteCanvasAppearance.SOLID,
        RemoteCanvasAppearance.LIQUID_GLASS -> {
            AdaptiveSurfaceBox(
                surfaceStyle = effectiveStyle,
                shape = shape,
                borderColorOverride = if (isEditMode && isSelected) colors.accent else null,
                modifier = barContainerMod.then(
                    if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier,
                ),
            ) {
                BarBody()
            }
        }
        RemoteCanvasAppearance.NEUMORPHIC,
        RemoteCanvasAppearance.BRUSHED_METAL,
        RemoteCanvasAppearance.NEON_CYBER,
        RemoteCanvasAppearance.CERAMIC_GLOSS,
        RemoteCanvasAppearance.CARBON_MATTE,
        RemoteCanvasAppearance.RETRO_RUBBER -> {
            Box(
                modifier = barContainerMod
                    .remoteAppearanceSurface(
                        appearance = config.appearance,
                        shape = shape,
                        uiStyle = if (surfaceStyle.isGlass) UiStyle.LIQUID_GLASS else UiStyle.CLASSIC,
                        customization = RemoteCustomizationConfig(),
                        accentColor = colors.accent,
                        isSelected = isEditMode && isSelected,
                    )
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                BarBody()
            }
        }
    }
}


