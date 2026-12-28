package com.example.jaasremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TouchApp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.RemoteMode
import com.example.ui.theme.JaasTheme

/**
 * Compact 5-mode segmented selector shared by Classic (Light/Dark/AMOLED) and Liquid Glass themes.
 * Every tab enforces a minimum 48.dp touch target and concise single-line label.
 */
@Composable
fun ModeSelectorBar(
    activeMode: RemoteMode,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSelectMode: (RemoteMode) -> Unit,
    modifier: Modifier = Modifier,
    showMediaTab: Boolean = false,
    showNumpadTab: Boolean = false,
) {
    val visibleModes = remember(showMediaTab, showNumpadTab) {
        RemoteMode.visibleModes(showMediaTab = showMediaTab, showNumpadTab = showNumpadTab)
    }
    val view = LocalView.current
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(26.dp)

    AdaptiveSurfaceBox(
        surfaceStyle = surfaceStyle,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mode_selector_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            visibleModes.forEach { mode ->
                val isSelected = mode == activeMode
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        if (colors.isDark) colors.accent.copy(alpha = 0.20f) else colors.accentContainer
                    } else {
                        Color.Transparent
                    },
                    label = "mode_pill_bg_${mode.name}",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.textSecondary,
                    label = "mode_pill_fg_${mode.name}",
                )
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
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
                                onSelectMode(mode)
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("mode_tab_${mode.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = modeIcon(mode),
                        contentDescription = mode.label,
                        tint = if (isSelected) colors.accent else colors.textPrimary.copy(alpha = 0.78f),
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun modeIcon(mode: RemoteMode): ImageVector = when (mode) {
    RemoteMode.REMOTE -> Icons.Rounded.Gamepad
    RemoteMode.KEYBOARD -> Icons.Rounded.Keyboard
    RemoteMode.TOUCHPAD -> Icons.Rounded.TouchApp
    RemoteMode.MEDIA -> Icons.Rounded.PlayCircle
    RemoteMode.NUMPAD -> Icons.Rounded.Dialpad
}
