package com.example.jaasremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.CustomButtonIcon
import com.example.jaasremote.domain.model.CustomButtonShape
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary

fun resolveCustomButtonIcon(icon: CustomButtonIcon): ImageVector = when (icon) {
    CustomButtonIcon.BOLT -> Icons.Rounded.Bolt
    CustomButtonIcon.PLAY -> Icons.Rounded.PlayArrow
    CustomButtonIcon.PAUSE -> Icons.Rounded.Pause
    CustomButtonIcon.STOP -> Icons.Rounded.Stop
    CustomButtonIcon.SKIP_NEXT -> Icons.Rounded.SkipNext
    CustomButtonIcon.SKIP_PREV -> Icons.Rounded.SkipPrevious
    CustomButtonIcon.REWIND -> Icons.Rounded.FastRewind
    CustomButtonIcon.FAST_FORWARD -> Icons.Rounded.FastForward
    CustomButtonIcon.HOME -> Icons.Rounded.Home
    CustomButtonIcon.BACK -> Icons.AutoMirrored.Rounded.ArrowBack
    CustomButtonIcon.MENU -> Icons.Rounded.Menu
    CustomButtonIcon.POWER -> Icons.Rounded.PowerSettingsNew
    CustomButtonIcon.VOLUME_UP -> Icons.AutoMirrored.Rounded.VolumeUp
    CustomButtonIcon.VOLUME_DOWN -> Icons.Rounded.VolumeDown
    CustomButtonIcon.MUTE -> Icons.AutoMirrored.Rounded.VolumeMute
    CustomButtonIcon.ARROW_UP -> Icons.Rounded.KeyboardArrowUp
    CustomButtonIcon.ARROW_DOWN -> Icons.Rounded.KeyboardArrowDown
    CustomButtonIcon.ARROW_LEFT -> Icons.Rounded.KeyboardArrowLeft
    CustomButtonIcon.ARROW_RIGHT -> Icons.Rounded.KeyboardArrowRight
    CustomButtonIcon.CHECK -> Icons.Rounded.Check
    CustomButtonIcon.KEYBOARD -> Icons.Rounded.Keyboard
    CustomButtonIcon.BACKSPACE -> Icons.AutoMirrored.Rounded.Backspace
    CustomButtonIcon.STAR -> Icons.Rounded.Star
    CustomButtonIcon.APPS -> Icons.Rounded.Apps
    CustomButtonIcon.TV -> Icons.Rounded.Tv
    CustomButtonIcon.MOVIE -> Icons.Rounded.Movie
    CustomButtonIcon.MUSIC -> Icons.Rounded.MusicNote
}

fun resolveCustomButtonShape(shape: CustomButtonShape, cornerRadiusDp: Int): Shape = when (shape) {
    CustomButtonShape.CIRCLE -> CircleShape
    CustomButtonShape.PILL -> RoundedCornerShape(999.dp)
    CustomButtonShape.ROUNDED -> RoundedCornerShape(cornerRadiusDp.dp)
}

@Composable
fun CustomButtonsStrip(
    buttons: List<CustomButtonDefinition>,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    showLabels: Boolean,
    iconSizeScale: Float,
    cornerRadiusDp: Int,
    glowIntensity: Float,
    onTap: (CustomButtonDefinition) -> Unit,
    onLongPress: (CustomButtonDefinition) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (buttons.isEmpty()) return
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("custom_buttons_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(buttons, key = { it.id }) { btn ->
            val accent = parseAccentColor(btn.colorHex, ElectricCyan)
            val shape = resolveCustomButtonShape(btn.shape, cornerRadiusDp.coerceIn(10, 26))
            val baseHeight = (48f * btn.sizeScale).coerceIn(48f, 64f).dp
            val iconSize: Dp = (20f * iconSizeScale).coerceIn(16f, 28f).dp
            val isCircle = btn.shape == CustomButtonShape.CIRCLE
            val displayLabel = btn.label.ifBlank { btn.name }

            RemoteTouchSurface(
                contentDescription = btn.name,
                vibrationEnabled = vibrationEnabled,
                supportsLongPress = btn.longPressAction.remoteCommand != null || btn.longPressAction.isLaunchApp,
                onTap = { onTap(btn) },
                onLongPressStart = { onLongPress(btn) },
                modifier = Modifier
                    .then(
                        if (isCircle) Modifier.size(baseHeight)
                        else Modifier.height(baseHeight),
                    )
                    .clip(shape)
                    .testTag("custom_btn_${btn.id}"),
            ) { pressed ->
                AdaptiveSurfaceBox(
                    surfaceStyle = surfaceStyle,
                    shape = shape,
                    pressed = pressed,
                    accentHighlight = if (glowIntensity > 0.05f) accent.copy(alpha = (0.35f + 0.65f * glowIntensity).coerceIn(0f, 1f)) else null,
                    borderColorOverride = accent.copy(alpha = if (pressed) 0.9f else (0.28f + 0.45f * glowIntensity).coerceIn(0.25f, 0.85f)),
                    modifier = if (isCircle) Modifier.size(baseHeight) else Modifier.height(baseHeight),
                ) {
                    if (isCircle) {
                        Icon(
                            imageVector = resolveCustomButtonIcon(btn.icon),
                            contentDescription = null,
                            tint = if (pressed) Color.White else accent,
                            modifier = Modifier.size(iconSize),
                        )
                    } else if (showLabels && displayLabel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Icon(
                                imageVector = resolveCustomButtonIcon(btn.icon),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(iconSize),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Icon(
                                imageVector = resolveCustomButtonIcon(btn.icon),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(iconSize),
                            )
                        }
                    }
                }
            }
        }
    }
}
