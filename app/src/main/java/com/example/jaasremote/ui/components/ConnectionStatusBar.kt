package com.example.jaasremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.RemoteTransport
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
    activeTransport: RemoteTransport = RemoteTransport.WIFI,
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

    val shadowMod = if (!colors.isDark) {
        Modifier.shadow(
            elevation = 3.dp,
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
        is ConnectionState.Connecting -> "Wi-Fi · Connecting"
        is ConnectionState.Reconnecting -> "Wi-Fi · Retry"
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


