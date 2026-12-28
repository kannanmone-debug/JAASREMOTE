package com.example.jaasremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.ui.theme.JaasTheme

/**
 * Compact dual-transport selector allowing instant switching between Wi-Fi Remote
 * and Bluetooth Remote without disconnecting a healthy Wi-Fi session.
 * Shows independent live status dots for both transports.
 */
@Composable
fun TransportSelectorBar(
    activeTransport: RemoteTransport,
    wifiConnected: Boolean,
    bluetoothConnected: Boolean,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSelectTransport: (RemoteTransport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(22.dp)

    AdaptiveSurfaceBox(
        surfaceStyle = surfaceStyle,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .testTag("transport_selector_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(RemoteTransport.BLUETOOTH, RemoteTransport.WIFI).forEach { transport ->
                val isSelected = transport == activeTransport
                val isLive = when (transport) {
                    RemoteTransport.WIFI -> wifiConnected
                    RemoteTransport.BLUETOOTH -> bluetoothConnected
                }
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (colors.isDark) colors.accent.copy(alpha = 0.22f) else colors.accentContainer
                    } else {
                        Color.Transparent
                    },
                    label = "transport_bg_${transport.name}",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.textSecondary,
                    label = "transport_fg_${transport.name}",
                )
                val interactionSource = remember { MutableInteractionSource() }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgColor)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = colors.accent),
                            role = Role.Tab,
                        ) {
                            if (!isSelected) {
                                performSafeHaptic(view, vibrationEnabled, strong = false)
                                onSelectTransport(transport)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("transport_tab_${transport.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isLive) colors.success else colors.textMuted.copy(alpha = 0.45f)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = if (transport == RemoteTransport.WIFI) {
                            Icons.Rounded.Wifi
                        } else {
                            Icons.Rounded.Bluetooth
                        },
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = transport.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
