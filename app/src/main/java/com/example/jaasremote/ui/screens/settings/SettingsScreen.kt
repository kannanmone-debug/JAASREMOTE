package com.example.jaasremote.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.jaasSpringPress
import com.example.ui.theme.JaasTheme

/**
 * Clean native Material 3 Settings root list. Every option lives in ONE dedicated sub-screen
 * with real single-step back-stack navigation (zero inline accordions or duplicate pickers).
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenTvConnection: () -> Unit,
    onOpenBluetoothRemote: () -> Unit,
    onOpenThemesBackground: () -> Unit,
    onOpenControlsHaptics: () -> Unit,
    onOpenEditRemoteLayout: () -> Unit,
    onOpenInputStudio: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
                "${dev.name} · ${dev.host} · $stateLabel"
            } ?: "Pairing, IP & auto-reconnect"
        }
    }

    val btSubtitle by remember(uiState.bluetoothState.status, uiState.bluetoothState.pairedHosts) {
        derivedStateOf {
            "${uiState.bluetoothState.status.displayLabel} · ${uiState.bluetoothState.pairedHosts.size} paired"
        }
    }

    val themesSubtitle by remember(uiState.settings.themeMode, uiState.settings.uiStyle, uiState.settings.remoteSurfaceTheme) {
        derivedStateOf {
            val modeLabel = uiState.settings.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }
            val styleLabel = if (uiState.settings.uiStyle == UiStyle.LIQUID_GLASS) "Liquid Glass" else "Classic"
            "$modeLabel · $styleLabel · ${uiState.settings.remoteSurfaceTheme.shortName}"
        }
    }

    SettingsPageScaffold(
        title = stringResource(R.string.settings_title),
        onBack = onBack,
        backTag = "settings_back_button",
    ) {
        // Connectivity group
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp)),
        ) {
            SettingsNavRow(
                title = "TV Connection",
                subtitle = tvSubtitle,
                icon = Icons.Rounded.Tv,
                onClick = onOpenTvConnection,
                testTag = "settings_row_tv_connection",
            )
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
            SettingsNavRow(
                title = "Bluetooth Remote",
                subtitle = btSubtitle,
                icon = Icons.Rounded.Bluetooth,
                onClick = onOpenBluetoothRemote,
                testTag = "settings_row_bluetooth_remote",
            )
        }

        // Appearance & Controls group
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp)),
        ) {
            SettingsNavRow(
                title = "Themes & Background",
                subtitle = themesSubtitle,
                icon = Icons.Rounded.Palette,
                onClick = onOpenThemesBackground,
                testTag = "settings_row_themes_background",
            )
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
            SettingsNavRow(
                title = "Controls & Haptics",
                subtitle = "Volume keys, vibration, screen & tabs",
                icon = Icons.Rounded.Tune,
                onClick = onOpenControlsHaptics,
                testTag = "settings_row_controls_haptics",
            )
        }

        // Customization & Input group
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp)),
        ) {
            SettingsNavRow(
                title = "Edit Remote Layout",
                subtitle = "Drag, resize & customize buttons live",
                icon = Icons.Rounded.DashboardCustomize,
                onClick = onOpenEditRemoteLayout,
                testTag = "settings_row_edit_layout",
            )
            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = 16.dp))
            SettingsNavRow(
                title = "Keyboard & Mouse Studio",
                subtitle = "Profiles, sensitivity, gestures & keys",
                icon = Icons.Rounded.Keyboard,
                onClick = onOpenInputStudio,
                testTag = "settings_row_input_studio",
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .jaasSpringPress()
            .defaultMinSize(minHeight = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary,
        )
    }
}
