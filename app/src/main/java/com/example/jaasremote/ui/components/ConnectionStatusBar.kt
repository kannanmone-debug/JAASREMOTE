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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.ConnectionState
import com.example.ui.theme.ConnectedEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PairingAmber
import com.example.ui.theme.PowerCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

/**
 * Non-blocking connection status pill displayed cleanly below the remote top bar.
 * Never reports "Connected" unless the active adapter has verified the session.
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
) {
    val dotColor by animateColorAsState(
        targetValue = when {
            !hasSavedDevice -> TextMuted
            connectionState is ConnectionState.Connected -> ConnectedEmerald
            connectionState is ConnectionState.Connecting -> ElectricCyan
            connectionState is ConnectionState.Reconnecting -> PairingAmber
            connectionState is ConnectionState.PairingRequired ||
                connectionState is ConnectionState.PairingInProgress -> PairingAmber
            connectionState is ConnectionState.Failed -> PowerCoral
            else -> TextMuted
        },
        label = "status_dot_color",
    )

    val pulsing = connectionState is ConnectionState.Connecting ||
        connectionState is ConnectionState.Reconnecting ||
        connectionState is ConnectionState.PairingInProgress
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

    val titleText = when {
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

    val detailText: String? = when (connectionState) {
        is ConnectionState.Failed -> connectionState.message
        is ConnectionState.Connecting -> connectionState.detail
        is ConnectionState.PairingRequired -> connectionState.reason
        is ConnectionState.Reconnecting -> connectionState.lastError
        else -> null
    }

    val bgColor = if (translucent) Color(0x45121826) else Color(0xFF111217)
    val borderColor = if (translucent) Color(0x28FFFFFF) else Color(0xFF23252E)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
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
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!detailText.isNullOrBlank()) {
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        when {
            !hasSavedDevice -> {
                TextButton(
                    onClick = onOpenSetup,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = ElectricCyan),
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
                    colors = ButtonDefaults.textButtonColors(contentColor = PairingAmber),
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
                    colors = ButtonDefaults.textButtonColors(contentColor = ElectricCyan),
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
