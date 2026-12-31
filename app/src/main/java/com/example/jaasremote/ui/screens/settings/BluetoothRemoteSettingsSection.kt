package com.example.jaasremote.ui.screens.settings

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.ui.theme.JaasTheme

internal fun shouldShowBtErrorBanner(btState: BluetoothHidState): Boolean =
    btState.status == BluetoothHidStatus.UNAVAILABLE_OEM || !btState.errorDetail.isNullOrBlank()

/**
 * Compact Bluetooth HID Remote panel placed inside the collapsible Bluetooth Remote accordion.
 */
@Composable
fun BluetoothRemoteSettingsSection(
    btState: BluetoothHidState,
    requiredPermissions: Array<String>,
    onRefreshCapability: () -> Unit,
    onRegister: () -> Unit,
    onRetryRegister: () -> Unit = onRegister,
    onUnregister: () -> Unit,
    onRequestDiscoverable: () -> Intent,
    onDiscoverableResult: (Boolean) -> Unit,
    onConnectHost: (String) -> Unit,
    onDisconnectHost: () -> Unit,
    onReconnectLast: () -> Unit,
    onRefreshHosts: () -> Unit,
    onUseWifi: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    var permissionDeniedNote by remember { mutableStateOf(false) }
    var hostsExpanded by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshCapability()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        permissionDeniedNote = results.values.any { !it }
        onRefreshCapability()
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { onRefreshCapability() }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result -> onDiscoverableResult(result.resultCode > 0) }

    val statusColor = when (btState.status) {
        BluetoothHidStatus.CONNECTED -> colors.success
        BluetoothHidStatus.REGISTERED_DISCONNECTED,
        BluetoothHidStatus.IDLE -> colors.accent
        BluetoothHidStatus.REGISTERING,
        BluetoothHidStatus.CONNECTING,
        BluetoothHidStatus.DISCONNECTING,
        BluetoothHidStatus.PERMISSION_REQUIRED,
        BluetoothHidStatus.BLUETOOTH_DISABLED -> colors.warning
        BluetoothHidStatus.UNSUPPORTED_API,
        BluetoothHidStatus.NO_HARDWARE,
        BluetoothHidStatus.UNAVAILABLE_OEM,
        BluetoothHidStatus.ERROR -> colors.error
    }

    val statusIcon = when (btState.status) {
        BluetoothHidStatus.CONNECTED -> Icons.Rounded.BluetoothConnected
        BluetoothHidStatus.REGISTERED_DISCONNECTED,
        BluetoothHidStatus.REGISTERING,
        BluetoothHidStatus.CONNECTING -> Icons.Rounded.BluetoothSearching
        BluetoothHidStatus.BLUETOOTH_DISABLED,
        BluetoothHidStatus.NO_HARDWARE,
        BluetoothHidStatus.UNSUPPORTED_API,
        BluetoothHidStatus.UNAVAILABLE_OEM -> Icons.Rounded.BluetoothDisabled
        else -> Icons.Rounded.Bluetooth
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_bluetooth_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Status row + refresh icon
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = when {
                    btState.connectedHost?.name != null -> "${btState.status.displayLabel} · ${btState.connectedHost.name}"
                    shouldShowBtErrorBanner(btState) && btState.statusMessage.isNotBlank() && btState.statusMessage != "HID ready" ->
                        btState.statusMessage
                    else -> btState.status.displayLabel
                },
                style = MaterialTheme.typography.titleSmall,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    onRefreshCapability()
                    onRefreshHosts()
                },
                modifier = Modifier.size(48.dp).testTag("bt_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_bt_refresh),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Connected host disconnect control
        if (btState.connectedHost != null) {
            OutlinedButton(
                onClick = onDisconnectHost,
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_disconnect_button"),
            ) {
                Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_disconnect), maxLines = 1)
            }
        }

        // Permission prompt when required
        if (btState.status == BluetoothHidStatus.PERMISSION_REQUIRED &&
            btState.hasBluetoothHardware &&
            btState.supportsHidApi &&
            requiredPermissions.isNotEmpty()
        ) {
            Button(
                onClick = { permissionsLauncher.launch(requiredPermissions) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_grant_permissions_button"),
            ) {
                Text(
                    if (permissionDeniedNote) stringResource(R.string.bt_perm_denied_note)
                    else stringResource(R.string.bt_grant_permissions),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Enable Bluetooth action when off
        if (btState.status == BluetoothHidStatus.BLUETOOTH_DISABLED) {
            Button(
                onClick = { enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = Color.White,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_enable_button"),
            ) {
                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.bt_enable_action), maxLines = 1)
            }
        }

        // Compact warning banner for ANY failure (UNAVAILABLE_OEM, timeout, or Step 1-4 stall)
        if (shouldShowBtErrorBanner(btState)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.error.copy(alpha = 0.10f))
                    .border(1.dp, colors.error.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("bt_unavailable_banner"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(18.dp).padding(top = 1.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = btState.statusMessage.ifBlank { "HID unavailable" },
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = btState.errorDetail
                                ?: "OEM Bluetooth stack refused the HID profile. Try Retry or switch to Wi-Fi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("bt_unavailable_reason"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onRetryRegister,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bt_unavailable_retry_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Retry", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    if (onUseWifi != null) {
                        OutlinedButton(
                            onClick = onUseWifi,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("bt_unavailable_use_wifi_button"),
                        ) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Use Wi-Fi", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Primary controls remain visible even when status == UNAVAILABLE_OEM
        if (btState.hasBluetoothHardware &&
            btState.supportsHidApi &&
            btState.hasPermissions &&
            btState.isBluetoothEnabled
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { if (btState.isRegistered) onUnregister() else onRegister() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (btState.isRegistered) colors.surfaceElevated else colors.accent,
                        contentColor = if (btState.isRegistered) colors.textPrimary else Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("bt_register_button"),
                ) {
                    Icon(
                        imageVector = if (btState.isRegistered) Icons.Rounded.CheckCircle else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (btState.isRegistered) "Unregister" else "Register HID",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = { discoverableLauncher.launch(onRequestDiscoverable()) },
                    enabled = btState.isRegistered,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("bt_discoverable_button"),
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Discoverable",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!btState.isConnected && !btState.lastHostAddress.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onReconnectLast,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_reconnect_last_button"),
                ) {
                    Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Reconnect ${btState.lastHostName ?: btState.lastHostAddress}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Nested collapsible Paired Hosts list
            if (btState.pairedHosts.isNotEmpty()) {
                HorizontalDivider(color = colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { hostsExpanded = !hostsExpanded }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Paired Hosts (${btState.pairedHosts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    Icon(
                        imageVector = if (hostsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.textSecondary,
                    )
                }

                AnimatedVisibility(visible = hostsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        btState.pairedHosts.forEach { host ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.buttonBorder, RoundedCornerShape(12.dp))
                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = host.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (host.isConnected) "Connected" else host.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (host.isConnected) colors.success else colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (host.isConnected) onDisconnectHost()
                                        else onConnectHost(host.address)
                                    },
                                    enabled = btState.hasPermissions && btState.isBluetoothEnabled,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("bt_host_action_${host.address}"),
                                ) {
                                    Text(
                                        if (host.isConnected) "Disconnect" else "Connect",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
