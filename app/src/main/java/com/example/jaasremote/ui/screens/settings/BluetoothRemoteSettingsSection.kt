package com.example.jaasremote.ui.screens.settings

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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

/**
 * Dedicated Settings section for native Android Bluetooth HID Remote Mode.
 * Never requests Bluetooth permissions when hardware/API 28+ is unavailable.
 */
@Composable
fun BluetoothRemoteSettingsSection(
    btState: BluetoothHidState,
    requiredPermissions: Array<String>,
    onRefreshCapability: () -> Unit,
    onRegister: () -> Unit,
    onUnregister: () -> Unit,
    onRequestDiscoverable: () -> Intent,
    onDiscoverableResult: (Boolean) -> Unit,
    onConnectHost: (String) -> Unit,
    onDisconnectHost: () -> Unit,
    onReconnectLast: () -> Unit,
    onRefreshHosts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    var permissionDeniedNote by remember { mutableStateOf(false) }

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
        val allGranted = results.values.all { it }
        permissionDeniedNote = !allGranted
        onRefreshCapability()
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshCapability()
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        onDiscoverableResult(result.resultCode > 0)
    }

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
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(22.dp))
            .padding(16.dp)
            .testTag("settings_bluetooth_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Status headline row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = btState.status.displayLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = statusColor,
                )
                Text(
                    text = btState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            OutlinedButton(
                onClick = onRefreshCapability,
                modifier = Modifier.height(40.dp).testTag("bt_refresh_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.cd_bt_refresh), modifier = Modifier.size(16.dp))
            }
        }

        // Connected host / last paired info
        if (btState.connectedHost != null) {
            HorizontalDivider(color = colors.divider)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bt_connected_host),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = btState.connectedHost.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.success,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onDisconnectHost,
                    modifier = Modifier.height(48.dp).testTag("bt_disconnect_button"),
                ) {
                    Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_disconnect))
                }
            }
        }

        // Permission rationale card (NEVER shown when feature is unsupported)
        if (btState.status == BluetoothHidStatus.PERMISSION_REQUIRED &&
            btState.hasBluetoothHardware &&
            btState.supportsHidApi &&
            requiredPermissions.isNotEmpty()
        ) {
            HorizontalDivider(color = colors.divider)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.warning.copy(alpha = 0.12f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.bt_perm_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = if (permissionDeniedNote) {
                        stringResource(R.string.bt_perm_denied_note)
                    } else {
                        stringResource(R.string.bt_perm_explanation)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Button(
                    onClick = { permissionsLauncher.launch(requiredPermissions) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_grant_permissions_button"),
                ) {
                    Text(stringResource(R.string.bt_grant_permissions))
                }
            }
        }

        // Enable Bluetooth action when turned off
        if (btState.status == BluetoothHidStatus.BLUETOOTH_DISABLED) {
            Button(
                onClick = { enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_enable_button"),
            ) {
                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.bt_enable_action))
            }
        }

        // Primary controls when supported, permitted, and Bluetooth is enabled
        if (btState.hasBluetoothHardware && btState.supportsHidApi && btState.hasPermissions && btState.isBluetoothEnabled && btState.oemHidSupported != false) {
            HorizontalDivider(color = colors.divider)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { if (btState.isRegistered) onUnregister() else onRegister() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (btState.isRegistered) colors.surfaceElevated else colors.accent,
                        contentColor = if (btState.isRegistered) colors.textPrimary else colors.onAccent,
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("bt_register_button"),
                ) {
                    Icon(
                        imageVector = if (btState.isRegistered) Icons.Rounded.CheckCircle else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (btState.isRegistered) {
                            stringResource(R.string.bt_unregister_action)
                        } else {
                            stringResource(R.string.bt_register_action)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = { discoverableLauncher.launch(onRequestDiscoverable()) },
                    enabled = btState.isRegistered,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("bt_discoverable_button"),
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.bt_discoverable_action),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Reconnect last paired host shortcut
            if (!btState.isConnected && !btState.lastHostAddress.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onReconnectLast,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bt_reconnect_last_button"),
                ) {
                    Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.bt_reconnect_last,
                            btState.lastHostName ?: btState.lastHostAddress,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Bonded host list
            if (btState.pairedHosts.isNotEmpty()) {
                HorizontalDivider(color = colors.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.bt_paired_devices),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${btState.pairedHosts.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                btState.pairedHosts.forEach { host ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                            enabled = btState.isRegistered || host.isConnected,
                            modifier = Modifier.height(40.dp).testTag("bt_host_action_${host.address}"),
                        ) {
                            Text(
                                if (host.isConnected) stringResource(R.string.action_disconnect)
                                else stringResource(R.string.action_connect),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            // Pairing instructions for Xiaomi Mi Box 4K
            HorizontalDivider(color = colors.divider)
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accent.copy(alpha = 0.08f))
                    .padding(12.dp),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.bt_pairing_instructions),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                )
            }
        }

        // Honest unsupported hardware / API 24-27 / OEM error footer
        if (!btState.supportsHidApi || !btState.hasBluetoothHardware || btState.oemHidSupported == false) {
            Text(
                text = "Wi-Fi Remote (ATV v2 / MiLink) remains fully available and uninterrupted.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}
