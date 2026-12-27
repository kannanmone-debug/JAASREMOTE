package com.example.jaasremote.ui.screens.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidReports
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.ui.theme.JaasTheme

/**
 * Full Phone Keyboard panel backed by real Android TV Remote Protocol v2 IME messages
 * (RemoteImeBatchEdit / RemoteImeKeyInject / RemoteImeShowRequest).
 * Honestly reports when MiLink is active (discrete keys still work).
 */
@Composable
fun KeyboardModePanel(
    connectionState: ConnectionState,
    imeState: ImeSessionState,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSendText: (text: String, replaceAll: Boolean) -> Unit,
    onClearTvField: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isBluetoothHid: Boolean = false,
    btConnected: Boolean = false,
    onBluetoothKey: (usage: Int) -> Unit = {},
) {
    val colors = JaasTheme.colors
    var draft by rememberSaveable { mutableStateOf("") }
    var replaceAll by rememberSaveable { mutableStateOf(true) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val activeProtocol = (connectionState as? ConnectionState.Connected)?.protocol
    val isMiLink = !isBluetoothHid && activeProtocol == ActiveProtocol.MILINK
    val statusDotColor = when {
        isBluetoothHid -> if (btConnected) colors.success else colors.warning
        imeState.isActive -> colors.success
        else -> colors.warning
    }

    LaunchedEffect(isMiLink, isBluetoothHid) {
        if (!isMiLink) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    val dispatchSend = {
        if (draft.isNotEmpty() || replaceAll) {
            onSendText(draft, replaceAll)
            if (!replaceAll) {
                draft = ""
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // IME lifecycle status card
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(20.dp),
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("keyboard_status_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(statusDotColor),
                    )
                    Text(
                        text = when {
                            isBluetoothHid && btConnected -> "Bluetooth HID keyboard ready"
                            isBluetoothHid -> "Bluetooth HID not connected"
                            imeState.isActive -> stringResource(R.string.p2_keyboard_status_active)
                            else -> stringResource(R.string.p2_keyboard_status_idle)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (imeState.fieldLabel.isNotBlank()) {
                        Text(
                            text = imeState.fieldLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val note = imeState.statusNote
                    ?: imeState.packageName?.let { "Focused app: $it" }
                if (!note.isNullOrBlank()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Honest MiLink limitation banner
        if (isMiLink) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.warning.copy(alpha = 0.14f))
                    .padding(12.dp)
                    .testTag("keyboard_milink_notice"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colors.warning,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.p2_keyboard_milink_unsupported),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                )
            }
        }

        // Compact Mini D-Pad row for picking TV search suggestions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("keyboard_mode_mini_dpad"),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            QuickKeyButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", surfaceStyle, vibrationEnabled, { onCommand(RemoteCommand.BACK, KeyAction.TAP) }, Modifier.weight(1f))
            QuickKeyButton(Icons.Rounded.KeyboardArrowLeft, "Left", surfaceStyle, vibrationEnabled, { onCommand(RemoteCommand.LEFT, KeyAction.TAP) }, Modifier.weight(1f))
            QuickKeyButton(Icons.Rounded.KeyboardArrowUp, "Up", surfaceStyle, vibrationEnabled, { onCommand(RemoteCommand.UP, KeyAction.TAP) }, Modifier.weight(1f))
            QuickKeyButton(Icons.Rounded.Search, "OK", surfaceStyle, vibrationEnabled, { onCommand(RemoteCommand.OK, KeyAction.TAP) }, Modifier.weight(1f), accentHighlight = colors.accent)
            QuickKeyButton(Icons.Rounded.KeyboardArrowDown, "Down", surfaceStyle, vibrationEnabled, { onCommand(RemoteCommand.DOWN, KeyAction.TAP) }, Modifier.weight(1f))
            QuickKeyButton(Icons.Rounded.KeyboardArrowRight, "Right", surfaceStyle, vibrationEnabled, { onCommand(RemoteCommand.RIGHT, KeyAction.TAP) }, Modifier.weight(1f))
        }

        // Input box
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.p2_keyboard_field_hint),
                    color = colors.textSecondary,
                )
            },
            enabled = !isMiLink,
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(
                onSend = { dispatchSend() },
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.buttonBorder,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                cursorColor = colors.accent,
                focusedContainerColor = if (colors.isDark) colors.surface.copy(alpha = 0.65f) else colors.surface,
                unfocusedContainerColor = if (colors.isDark) colors.surface.copy(alpha = 0.45f) else colors.surface.copy(alpha = 0.90f),
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag("keyboard_text_input"),
        )

        // Replace vs Append mode toggle + Send button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AdaptiveSurfaceBox(
                surfaceStyle = surfaceStyle,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                ) {
                    KeyboardModeChip(
                        label = stringResource(R.string.p2_keyboard_replace),
                        selected = replaceAll,
                        onClick = { replaceAll = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("keyboard_toggle_replace"),
                    )
                    KeyboardModeChip(
                        label = stringResource(R.string.p2_keyboard_append),
                        selected = !replaceAll,
                        onClick = { replaceAll = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("keyboard_toggle_append"),
                    )
                }
            }

            Button(
                onClick = dispatchSend,
                enabled = !isMiLink && (draft.isNotEmpty() || replaceAll),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("keyboard_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.p2_keyboard_send),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Quick discrete editing row: Space · Backspace · Clear · Enter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickKeyButton(
                icon = Icons.Rounded.SpaceBar,
                label = stringResource(R.string.p2_keyboard_space),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = {
                    if (!isMiLink && replaceAll) draft += " "
                    onCommand(RemoteCommand.SPACE, KeyAction.TAP)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("keyboard_key_space"),
            )
            QuickKeyButton(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                label = stringResource(R.string.p2_keyboard_backspace),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                supportsRepeat = true,
                onTap = {
                    if (draft.isNotEmpty()) draft = draft.dropLast(1)
                    onCommand(RemoteCommand.DEL, KeyAction.TAP)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("keyboard_key_backspace"),
            )
            QuickKeyButton(
                icon = Icons.Rounded.DeleteSweep,
                label = stringResource(R.string.p2_keyboard_clear),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                onTap = {
                    draft = ""
                    onClearTvField()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("keyboard_key_clear"),
            )
            QuickKeyButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                label = stringResource(R.string.p2_keyboard_enter),
                surfaceStyle = surfaceStyle,
                vibrationEnabled = vibrationEnabled,
                accentHighlight = colors.accent,
                onTap = { onCommand(RemoteCommand.ENTER, KeyAction.TAP) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("keyboard_key_enter"),
            )
        }

        if (isBluetoothHid) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickKeyButton(
                    icon = Icons.Rounded.Close,
                    label = "Esc",
                    surfaceStyle = surfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    onTap = { onBluetoothKey(BluetoothHidReports.KEY_ESCAPE) },
                    modifier = Modifier.weight(1f).testTag("bt_key_esc"),
                )
                QuickKeyButton(
                    icon = Icons.AutoMirrored.Rounded.Send,
                    label = "Tab",
                    surfaceStyle = surfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    onTap = { onBluetoothKey(BluetoothHidReports.KEY_TAB) },
                    modifier = Modifier.weight(1f).testTag("bt_key_tab"),
                )
                QuickKeyButton(
                    icon = Icons.Rounded.SpaceBar,
                    label = "Del",
                    surfaceStyle = surfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    onTap = { onBluetoothKey(BluetoothHidReports.KEY_DELETE) },
                    modifier = Modifier.weight(1f).testTag("bt_key_del"),
                )
            }
        }

        // Concise mode indicator only (no verbose paragraph)

        Spacer(Modifier.height(2.dp))

        // Clean close button
        RemoteTouchSurface(
            contentDescription = stringResource(R.string.p2_keyboard_close),
            vibrationEnabled = vibrationEnabled,
            onTap = {
                keyboardController?.hide()
                onClose()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .testTag("keyboard_close_button"),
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
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.p2_keyboard_close),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    if (colors.isDark) colors.accent.copy(alpha = 0.22f) else colors.accentContainer
                } else {
                    Color.Transparent
                },
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickKeyButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    supportsRepeat: Boolean = false,
    accentHighlight: Color? = null,
) {
    val colors = JaasTheme.colors
    RemoteTouchSurface(
        contentDescription = label,
        vibrationEnabled = vibrationEnabled,
        supportsRepeat = supportsRepeat,
        onTap = onTap,
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp)),
    ) { pressed ->
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(16.dp),
            pressed = pressed,
            accentHighlight = accentHighlight,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (pressed || accentHighlight != null) colors.accent else colors.textPrimary,
                    modifier = Modifier.size(18.dp),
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
