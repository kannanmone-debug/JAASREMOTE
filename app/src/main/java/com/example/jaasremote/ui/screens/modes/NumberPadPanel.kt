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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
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
 * Dedicated Number Pad (0–9, Clear, Delete, Back, Enter) for channel entry and numeric fields.
 * Honestly notes that channel switching depends on the active TV application.
 */
@Composable
fun NumberPadPanel(
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    var recentDigits by rememberSaveable { mutableStateOf("") }

    val digitRows = listOf(
        listOf(RemoteCommand.NUM_1, RemoteCommand.NUM_2, RemoteCommand.NUM_3),
        listOf(RemoteCommand.NUM_4, RemoteCommand.NUM_5, RemoteCommand.NUM_6),
        listOf(RemoteCommand.NUM_7, RemoteCommand.NUM_8, RemoteCommand.NUM_9),
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Subtle display readout for recent digit taps
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = recentDigits.ifEmpty { "— — —" },
                style = MaterialTheme.typography.headlineSmall,
                color = if (recentDigits.isNotEmpty()) colors.accent else colors.textSecondary.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // 1-9 grid
        digitRows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { cmd ->
                    DigitKeyButton(
                        label = cmd.label,
                        surfaceStyle = surfaceStyle,
                        vibrationEnabled = vibrationEnabled,
                        onTap = {
                            recentDigits = (recentDigits + cmd.label).takeLast(12)
                            onCommand(cmd, KeyAction.TAP)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .testTag("numpad_key_${cmd.label}"),
                    )
                }
            }
        }

        // Bottom row: Clear · 0 · Delete
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RemoteTouchSurface(
                contentDescription = stringResource(R.string.p2_numpad_clear),
                vibrationEnabled = vibrationEnabled,
                onTap = {
                    val count = recentDigits.length.coerceAtLeast(1)
                    recentDigits = ""
                    repeat(count.coerceAtMost(4)) {
                        onCommand(RemoteCommand.DEL, KeyAction.TAP)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("numpad_key_clear"),
            ) { pressed ->
                AdaptiveSurfaceBox(
                    surfaceStyle = surfaceStyle,
                    shape = RoundedCornerShape(22.dp),
                    pressed = pressed,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text(
                        text = stringResource(R.string.p2_numpad_clear),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (pressed) colors.accent else colors.textSecondary,
                    )
                }
            }

            DigitKeyButton(
                label = RemoteCommand.NUM_0.label,
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = {
                    recentDigits = (recentDigits + RemoteCommand.NUM_0.label).takeLast(12)
                    onCommand(RemoteCommand.NUM_0, KeyAction.TAP)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("numpad_key_0"),
            )

            RemoteTouchSurface(
                contentDescription = stringResource(R.string.p2_numpad_delete),
                vibrationEnabled = vibrationEnabled,
                supportsRepeat = true,
                onTap = {
                    if (recentDigits.isNotEmpty()) recentDigits = recentDigits.dropLast(1)
                    onCommand(RemoteCommand.DEL, KeyAction.TAP)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .testTag("numpad_key_delete"),
            ) { pressed ->
                AdaptiveSurfaceBox(
                    surfaceStyle = surfaceStyle,
                    shape = RoundedCornerShape(22.dp),
                    pressed = pressed,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = null,
                        tint = if (pressed) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // Back & Enter row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RemoteTouchSurface(
                contentDescription = stringResource(R.string.p2_numpad_back),
                vibrationEnabled = vibrationEnabled,
                onTap = { onCommand(RemoteCommand.BACK, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("numpad_key_back"),
            ) { pressed ->
                AdaptiveSurfaceBox(
                    surfaceStyle = surfaceStyle,
                    shape = RoundedCornerShape(24.dp),
                    pressed = pressed,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = if (pressed) colors.accent else colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.p2_numpad_back),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            RemoteTouchSurface(
                contentDescription = stringResource(R.string.p2_numpad_enter),
                vibrationEnabled = vibrationEnabled,
                onTap = {
                    recentDigits = ""
                    onCommand(RemoteCommand.ENTER, KeyAction.TAP)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("numpad_key_enter"),
            ) { pressed ->
                AdaptiveSurfaceBox(
                    surfaceStyle = surfaceStyle,
                    shape = RoundedCornerShape(24.dp),
                    pressed = pressed,
                    accentHighlight = colors.accent,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val enterFg = remember(colors.accent, colors.isDark) {
                        if (!colors.isDark && colors.accent.luminance() > 0.35f) {
                            lerp(colors.accent, Color(0xFF0F172A), 0.50f)
                        } else colors.accent
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = null,
                            tint = enterFg,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.p2_numpad_enter),
                            style = MaterialTheme.typography.titleSmall,
                            color = enterFg,
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.p2_numpad_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun DigitKeyButton(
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
        modifier = modifier.clip(RoundedCornerShape(22.dp)),
    ) { pressed ->
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(22.dp),
            pressed = pressed,
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                color = if (pressed) colors.accent else colors.textPrimary,
            )
        }
    }
}
