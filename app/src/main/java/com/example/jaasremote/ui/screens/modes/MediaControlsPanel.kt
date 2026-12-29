package com.example.jaasremote.ui.screens.modes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.ui.theme.JaasTheme

/**
 * Dedicated Advanced Media Controls panel supporting Play, Pause, Play/Pause, Stop,
 * Previous, Next, and long-press-capable Rewind / Fast Forward.
 */
@Composable
fun MediaControlsPanel(
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(
            text = stringResource(R.string.p2_media_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textSecondary,
        )

        // Hero Play / Pause button flanked by Rewind & Fast Forward (long-press enabled)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaRoundButton(
                icon = Icons.Rounded.FastRewind,
                label = stringResource(R.string.p2_media_rewind),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                sizeDp = 72,
                iconSizeDp = 30,
                supportsLongPress = true,
                onTap = { onCommand(RemoteCommand.MEDIA_REWIND, KeyAction.TAP) },
                onLongPressStart = { onCommand(RemoteCommand.MEDIA_REWIND, KeyAction.LONG_PRESS_START) },
                onLongPressEnd = { onCommand(RemoteCommand.MEDIA_REWIND, KeyAction.LONG_PRESS_END) },
                modifier = Modifier.testTag("media_rewind_button"),
            )

            MediaRoundButton(
                icon = Icons.Rounded.PlayArrow,
                label = stringResource(R.string.p2_media_play_pause),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                sizeDp = 96,
                iconSizeDp = 42,
                accentHighlight = colors.accent,
                onTap = { onCommand(RemoteCommand.PLAY_PAUSE, KeyAction.TAP) },
                modifier = Modifier.testTag("media_play_pause_button"),
            )

            MediaRoundButton(
                icon = Icons.Rounded.FastForward,
                label = stringResource(R.string.p2_media_fast_forward),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                sizeDp = 72,
                iconSizeDp = 30,
                supportsLongPress = true,
                onTap = { onCommand(RemoteCommand.MEDIA_FAST_FORWARD, KeyAction.TAP) },
                onLongPressStart = { onCommand(RemoteCommand.MEDIA_FAST_FORWARD, KeyAction.LONG_PRESS_START) },
                onLongPressEnd = { onCommand(RemoteCommand.MEDIA_FAST_FORWARD, KeyAction.LONG_PRESS_END) },
                modifier = Modifier.testTag("media_fast_forward_button"),
            )
        }

        // Dedicated Play & Pause row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaPillButton(
                icon = Icons.Rounded.PlayArrow,
                label = stringResource(R.string.p2_media_play),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = { onCommand(RemoteCommand.MEDIA_PLAY, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_play_button"),
            )
            MediaPillButton(
                icon = Icons.Rounded.Pause,
                label = stringResource(R.string.p2_media_pause),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = { onCommand(RemoteCommand.MEDIA_PAUSE, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_pause_button"),
            )
        }

        // Previous · Stop · Next row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MediaPillButton(
                icon = Icons.Rounded.SkipPrevious,
                label = stringResource(R.string.p2_media_previous),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = { onCommand(RemoteCommand.MEDIA_PREVIOUS, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_previous_button"),
            )
            MediaPillButton(
                icon = Icons.Rounded.Stop,
                label = stringResource(R.string.p2_media_stop),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = { onCommand(RemoteCommand.MEDIA_STOP, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_stop_button"),
            )
            MediaPillButton(
                icon = Icons.Rounded.SkipNext,
                label = stringResource(R.string.p2_media_next),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = { onCommand(RemoteCommand.MEDIA_NEXT, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("media_next_button"),
            )
        }

        Text(
            text = stringResource(R.string.p2_media_hold_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun MediaRoundButton(
    icon: ImageVector,
    label: String,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    sizeDp: Int,
    iconSizeDp: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    accentHighlight: Color? = null,
    supportsLongPress: Boolean = false,
    onLongPressStart: (() -> Unit)? = null,
    onLongPressEnd: (() -> Unit)? = null,
) {
    val colors = JaasTheme.colors
    val accentFg = remember(colors.accent, colors.isDark) {
        if (!colors.isDark && colors.accent.luminance() > 0.35f) {
            lerp(colors.accent, Color(0xFF0F172A), 0.50f)
        } else colors.accent
    }
    RemoteTouchSurface(
        contentDescription = label,
        vibrationEnabled = vibrationEnabled,
        supportsLongPress = supportsLongPress,
        onTap = onTap,
        onLongPressStart = onLongPressStart,
        onLongPressEnd = onLongPressEnd,
        pressedScale = 0.91f,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape),
    ) { pressed ->
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = CircleShape,
            pressed = pressed,
            accentHighlight = accentHighlight,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (pressed || accentHighlight != null) accentFg else colors.textPrimary,
                modifier = Modifier.size(iconSizeDp.dp),
            )
        }
    }
}

@Composable
private fun MediaPillButton(
    icon: ImageVector,
    label: String,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    RemoteTouchSurface(
        contentDescription = label,
        vibrationEnabled = vibrationEnabled,
        onTap = onTap,
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(22.dp)),
    ) { pressed ->
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(22.dp),
            pressed = pressed,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (pressed) colors.accent else colors.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
