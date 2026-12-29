package com.example.jaasremote.ui.screens.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidReports
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.HidKeyModifier
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyboardCustomizationConfig
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.components.iosLiquidGlassSurface
import com.example.ui.theme.JaasTheme

private data class KeyboardKeyStyle(
    val transparency: Float,
    val keyFillColor: Color?,
    val iconSize: Dp,
    val rowWidthFraction: Float,
    val surfaceStyle: RemoteSurfaceStyle,
)

/**
 * Advanced Keyboard Studio supporting all 8 requested layouts (A–H):
 *  A. Full QWERTY (number row, Shift, Caps, Ctrl, Alt, Fn, Esc, Tab, Arrows, Del, Home/End/PgUp/PgDn)
 *  B. Large Button Keyboard (oversized high-contrast keys, wide Space, big Enter & Backspace)
 *  C. Numeric Keyboard (0–9, decimal, arithmetic symbols, Enter, Backspace, Clear)
 *  D. Symbols Keyboard (punctuation, brackets, currency, special chars)
 *  E. Function Keyboard (F1–F12, Esc, Insert, Delete, Home, End, PgUp, PgDn, PrtSc)
 *  F. Navigation Keyboard (Arrows, Tab, Enter, Esc, Back, Home, Menu)
 *  G. Media Keyboard (Play/Pause, Stop, Prev, Next, Rewind, FF, Volume, Mute)
 *  H. Malayalam & Multilingual Typing (Unicode IME text entry via Wi-Fi ATV v2 + quick vowel bar)
 */
@Composable
fun KeyboardStudioPanel(
    activeLayout: KeyboardLayoutType,
    config: KeyboardCustomizationConfig,
    connectionState: ConnectionState,
    bluetoothState: BluetoothHidState,
    imeState: ImeSessionState,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSelectLayout: (KeyboardLayoutType) -> Unit,
    onBluetoothKey: (usage: Int, modifiers: Int) -> Unit,
    onSendText: (text: String, replaceAll: Boolean) -> Unit,
    onClearTvField: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onOpenStudioSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    var shiftOn by remember { mutableStateOf(false) }
    var capsOn by remember { mutableStateOf(false) }
    var showMiniDpad by rememberSaveable { mutableStateOf(true) }
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var showManualSend by rememberSaveable { mutableStateOf(!imeState.isActive) }
    var manualDraft by rememberSaveable { mutableStateOf("") }

    val activeModifiers = if (shiftOn || capsOn) HidKeyModifier.LEFT_SHIFT else 0

    val sendHidChar: (Char) -> Unit = { rawChar ->
        val effective = if (rawChar.isLetter() && (shiftOn xor capsOn)) rawChar.uppercaseChar() else rawChar
        val stroke = BluetoothHidReports.charToHidKey(effective)
        if (stroke != null) {
            onBluetoothKey(stroke.keyUsage, stroke.modifiers)
            if (shiftOn) shiftOn = false
        } else {
            // Non-ASCII character routes via Wi-Fi ATV v2 IME
            onSendText(effective.toString(), false)
        }
    }

    val sendHidUsage: (Int) -> Unit = { usage ->
        onBluetoothKey(usage, activeModifiers)
        if (shiftOn) shiftOn = false
    }

    val cfg = config.sanitized()
    val heightScale = (0.76f + 0.24f * (cfg.keyboardHeightDp / 310f)).coerceIn(0.82f, 1.35f)
    val effectiveHeight = ((cfg.keyHeightDp * heightScale) + if (isFullscreen) 6f else 0f)
        .coerceIn(34f, 82f).dp
    val spacingScale = if (cfg.keyWidthScale > 1.0f) {
        (1.0f - (cfg.keyWidthScale - 1.0f) * 1.15f).coerceIn(0.45f, 1.0f)
    } else {
        1.0f
    }
    val spacing = (cfg.keySpacingDp * spacingScale).coerceIn(1.5f, 14f).dp
    val radius = cfg.cornerRadiusDp.dp
    val fontSize = cfg.fontSizeSp.sp
    val customKeyFill = if (!colors.isDark && cfg.keyColorHex.equals("#1F2430", ignoreCase = true)) {
        null
    } else {
        parseAccentColor(cfg.keyColorHex, colors.buttonSurface)
    }
    val keyStyle = KeyboardKeyStyle(
        transparency = cfg.transparency,
        keyFillColor = customKeyFill,
        iconSize = (22f * cfg.iconSizeScale).coerceIn(16f, 32f).dp,
        rowWidthFraction = cfg.keyWidthScale.coerceIn(0.82f, 1.0f),
        surfaceStyle = surfaceStyle,
    )

    val tvLayouts = remember {
        listOf(
            KeyboardLayoutType.FULL_QWERTY,
            KeyboardLayoutType.NUMERIC,
            KeyboardLayoutType.SYMBOLS,
            KeyboardLayoutType.MALAYALAM,
            KeyboardLayoutType.LARGE_BUTTON,
        )
    }

    val activePillBg = colors.accent
    val activePillFg = remember(activePillBg) {
        if (activePillBg.luminance() > 0.42f) Color(0xFF0F172A) else Color.White
    }
    val highContrastAccentIcon = remember(colors.accent, colors.isDark) {
        if (!colors.isDark && colors.accent.luminance() > 0.35f) {
            lerp(colors.accent, Color(0xFF0F172A), 0.50f)
        } else colors.accent
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Balanced single-line toolbar: TV Search / Keyboard label pill on left, 3 frosted icon pills on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (imeState.isActive) {
                StatusDotPill(
                    label = "TV Search",
                    active = connectionState.isConnected,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .iosLiquidGlassSurface(
                            shape = RoundedCornerShape(50),
                            transparency = if (colors.isDark) 0.52f else 0.72f,
                        )
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        tint = highContrastAccentIcon,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "TV Keyboard",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .iosLiquidGlassSurface(
                            shape = CircleShape,
                            transparency = if (colors.isDark) 0.54f else 0.74f,
                            tintOverride = if (showMiniDpad) colors.accent.copy(alpha = 0.22f) else null,
                            borderOverride = if (showMiniDpad) colors.accent.copy(alpha = 0.55f) else null,
                        )
                        .clickable { showMiniDpad = !showMiniDpad }
                        .testTag("keyboard_toggle_mini_dpad"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gamepad,
                        contentDescription = "Toggle mini D-Pad",
                        tint = if (showMiniDpad) highContrastAccentIcon else colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .iosLiquidGlassSurface(
                            shape = CircleShape,
                            transparency = if (colors.isDark) 0.54f else 0.74f,
                            tintOverride = if (isFullscreen) colors.accent.copy(alpha = 0.22f) else null,
                            borderOverride = if (isFullscreen) colors.accent.copy(alpha = 0.55f) else null,
                        )
                        .clickable { isFullscreen = !isFullscreen }
                        .testTag("keyboard_toggle_fullscreen"),
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = if (isFullscreen) "Split view" else "Fullscreen keyboard",
                        tint = if (isFullscreen) highContrastAccentIcon else colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .iosLiquidGlassSurface(
                            shape = CircleShape,
                            transparency = if (colors.isDark) 0.54f else 0.74f,
                        )
                        .clickable(onClick = onOpenStudioSettings)
                        .testTag("keyboard_open_studio_settings"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Customize keyboard",
                        tint = highContrastAccentIcon,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Compact TV Mini D-Pad (pick search suggestions without switching tabs)
        if (showMiniDpad && !isFullscreen) {
            CompactMiniDpadBar(
                radius = radius,
                keyStyle = keyStyle,
                vibrationEnabled = vibrationEnabled,
                onCommand = onCommand,
            )
        }

        // Manual Send fallback row (auto-shown when live TV focus isn't reported)
        if (showManualSend || !imeState.isActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = manualDraft,
                    onValueChange = { manualDraft = it },
                    placeholder = { Text("Type & send to TV…", color = colors.textSecondary, maxLines = 1) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (manualDraft.isNotEmpty()) {
                                onSendText(manualDraft, true)
                                manualDraft = ""
                            }
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.buttonBorder,
                        focusedContainerColor = colors.buttonSurface.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
                        unfocusedContainerColor = colors.buttonSurface.copy(alpha = if (colors.isDark) 0.56f else 0.76f),
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("keyboard_manual_input"),
                )
                Button(
                    onClick = {
                        if (manualDraft.isNotEmpty()) {
                            onSendText(manualDraft, true)
                            manualDraft = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activePillBg,
                        contentColor = activePillFg,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(52.dp).testTag("keyboard_manual_send"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
                }
            }
        }

        // TV-Only Frosted Layout Selector Strip (matches Touch tab chip rhythm)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp)
                .testTag("keyboard_layout_selector"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tvLayouts.forEach { layout ->
                val selected = layout == activeLayout
                val chipShape = RoundedCornerShape(14.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .then(
                            if (selected) {
                                Modifier
                                    .clip(chipShape)
                                    .background(activePillBg, chipShape)
                                    .border(1.dp, activePillBg, chipShape)
                            } else {
                                Modifier.iosLiquidGlassSurface(
                                    shape = chipShape,
                                    transparency = if (colors.isDark) 0.50f else 0.72f,
                                )
                            },
                        )
                        .clickable { onSelectLayout(layout) }
                        .padding(horizontal = 13.dp)
                        .testTag("kb_layout_chip_${layout.name.lowercase()}"),
                ) {
                    Text(
                        text = if (layout == KeyboardLayoutType.FULL_QWERTY) "QWERTY" else layout.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) activePillFg else colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Active Keyboard Layout Body (TV-only, PC clutter removed)
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth(keyStyle.rowWidthFraction)) {
                when (activeLayout) {
                    KeyboardLayoutType.FULL_QWERTY -> FullQwertyLayout(
                        keyHeight = effectiveHeight,
                        spacing = spacing,
                        radius = radius,
                        fontSize = fontSize,
                        keyStyle = keyStyle,
                        shiftOn = shiftOn,
                        capsOn = capsOn,
                        vibrationEnabled = vibrationEnabled,
                        onToggleShift = { shiftOn = !shiftOn },
                        onToggleCaps = { capsOn = !capsOn },
                        onChar = sendHidChar,
                        onUsage = sendHidUsage,
                        onClear = onClearTvField,
                        onCommand = onCommand,
                    )

                    KeyboardLayoutType.LARGE_BUTTON -> LargeButtonLayout(
                        keyHeight = (effectiveHeight.value.coerceAtLeast(52f)).dp,
                        spacing = spacing,
                        radius = radius,
                        fontSize = (cfg.fontSizeSp.coerceAtLeast(18)).sp,
                        keyStyle = keyStyle,
                        shiftOn = shiftOn,
                        vibrationEnabled = vibrationEnabled,
                        onToggleShift = { shiftOn = !shiftOn },
                        onChar = sendHidChar,
                        onUsage = sendHidUsage,
                    )

                    KeyboardLayoutType.NUMERIC -> NumericKeyboardLayout(
                        keyHeight = effectiveHeight + 6.dp,
                        spacing = spacing,
                        radius = radius,
                        fontSize = (cfg.fontSizeSp + 4).sp,
                        keyStyle = keyStyle,
                        vibrationEnabled = vibrationEnabled,
                        onChar = sendHidChar,
                        onUsage = sendHidUsage,
                        onClear = onClearTvField,
                    )

                    KeyboardLayoutType.SYMBOLS -> SymbolsKeyboardLayout(
                        keyHeight = effectiveHeight,
                        spacing = spacing,
                        radius = radius,
                        fontSize = fontSize,
                        keyStyle = keyStyle,
                        vibrationEnabled = vibrationEnabled,
                        onChar = sendHidChar,
                    )

                    KeyboardLayoutType.FUNCTION -> FunctionKeyboardLayout(
                        keyHeight = effectiveHeight,
                        spacing = spacing,
                        radius = radius,
                        fontSize = fontSize,
                        keyStyle = keyStyle,
                        vibrationEnabled = vibrationEnabled,
                        onUsage = sendHidUsage,
                    )

                    KeyboardLayoutType.NAVIGATION -> NavigationKeyboardLayout(
                        keyHeight = effectiveHeight + 6.dp,
                        spacing = spacing,
                        radius = radius,
                        fontSize = fontSize,
                        keyStyle = keyStyle,
                        vibrationEnabled = vibrationEnabled,
                        onUsage = sendHidUsage,
                        onCommand = onCommand,
                    )

                    KeyboardLayoutType.MEDIA -> MediaKeyboardLayout(
                        keyHeight = effectiveHeight + 8.dp,
                        spacing = spacing,
                        radius = radius,
                        keyStyle = keyStyle,
                        vibrationEnabled = vibrationEnabled,
                        onCommand = onCommand,
                    )

                    KeyboardLayoutType.MALAYALAM -> MalayalamImeLayout(
                        connectionState = connectionState,
                        imeState = imeState,
                        surfaceStyle = surfaceStyle,
                        keyStyle = keyStyle,
                        vibrationEnabled = vibrationEnabled,
                        onSendText = onSendText,
                        onClearTvField = onClearTvField,
                        onCommand = onCommand,
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))
        // Clean exit button
        RemoteTouchSurface(
            contentDescription = "Close keyboard",
            vibrationEnabled = vibrationEnabled,
            onTap = onClose,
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
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Text("Close Keyboard", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun CompactMiniDpadBar(
    radius: Dp,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("keyboard_mini_dpad"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StudioIconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.weight(1f), 48.dp, radius, keyStyle, vibrationEnabled) {
            onCommand(RemoteCommand.BACK, KeyAction.TAP)
        }
        StudioIconKey(Icons.Rounded.KeyboardArrowLeft, "Left", Modifier.weight(1f), 48.dp, radius, keyStyle, vibrationEnabled) {
            onCommand(RemoteCommand.LEFT, KeyAction.TAP)
        }
        StudioIconKey(Icons.Rounded.KeyboardArrowUp, "Up", Modifier.weight(1f), 48.dp, radius, keyStyle, vibrationEnabled) {
            onCommand(RemoteCommand.UP, KeyAction.TAP)
        }
        StudioKey("OK", Modifier.weight(1.1f), 48.dp, radius, 13.sp, keyStyle, accent = true, vibrationEnabled = vibrationEnabled) {
            onCommand(RemoteCommand.OK, KeyAction.TAP)
        }
        StudioIconKey(Icons.Rounded.KeyboardArrowDown, "Down", Modifier.weight(1f), 48.dp, radius, keyStyle, vibrationEnabled) {
            onCommand(RemoteCommand.DOWN, KeyAction.TAP)
        }
        StudioIconKey(Icons.Rounded.KeyboardArrowRight, "Right", Modifier.weight(1f), 48.dp, radius, keyStyle, vibrationEnabled) {
            onCommand(RemoteCommand.RIGHT, KeyAction.TAP)
        }
        StudioIconKey(Icons.Rounded.Search, "Search", Modifier.weight(1f), 48.dp, radius, keyStyle, vibrationEnabled) {
            onCommand(RemoteCommand.ENTER, KeyAction.TAP)
        }
    }
}

@Composable
private fun FullQwertyLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyStyle: KeyboardKeyStyle,
    shiftOn: Boolean,
    capsOn: Boolean,
    vibrationEnabled: Boolean,
    onToggleShift: () -> Unit,
    onToggleCaps: () -> Unit,
    onChar: (Char) -> Unit,
    onUsage: (Int) -> Unit,
    onClear: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        // TV QWERTY rows (clean, no PC clutter)
        listOf("qwertyuiop", "asdfghjkl").forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { ch ->
                    val label = if (shiftOn xor capsOn) ch.uppercase() else ch.toString()
                    StudioKey(label, Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                        onChar(ch)
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(
                icon = Icons.Rounded.KeyboardCapslock,
                contentDescription = "Shift",
                modifier = Modifier.weight(1.3f),
                height = keyHeight,
                radius = radius,
                keyStyle = keyStyle,
                vibrationEnabled = vibrationEnabled,
                active = shiftOn || capsOn,
                onClick = onToggleShift,
            )
            "zxcvbnm".forEach { ch ->
                val label = if (shiftOn xor capsOn) ch.uppercase() else ch.toString()
                StudioKey(label, Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                    onChar(ch)
                }
            }
            StudioKey("⌫", Modifier.weight(1.3f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_BACKSPACE)
            }
        }
        // TV Action Row: Search · Clear · Voice · Space · Backspace
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(Icons.Rounded.Search, "Search", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled, accent = true) {
                onCommand(RemoteCommand.ENTER, KeyAction.TAP)
            }
            StudioIconKey(Icons.Rounded.DeleteSweep, "Clear", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) {
                onClear()
            }
            StudioIconKey(Icons.Rounded.Mic, "Voice", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) {
                onCommand(RemoteCommand.VOICE, KeyAction.TAP)
            }
            StudioKey("Space", Modifier.weight(2.2f), keyHeight, radius, fontSize * 0.85f, keyStyle, vibrationEnabled = vibrationEnabled) {
                onChar(' ')
            }
            StudioIconKey(Icons.AutoMirrored.Rounded.Backspace, "Backspace", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) {
                onCommand(RemoteCommand.DEL, KeyAction.TAP)
            }
        }
    }
}

@Composable
private fun LargeButtonLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyStyle: KeyboardKeyStyle,
    shiftOn: Boolean,
    vibrationEnabled: Boolean,
    onToggleShift: () -> Unit,
    onChar: (Char) -> Unit,
    onUsage: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        listOf("abcdefg", "hijklmn", "opqrstu", "vwxyz").forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { ch ->
                    val label = if (shiftOn) ch.uppercase() else ch.toString()
                    StudioKey(label, Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                        onChar(ch)
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioKey("SHIFT", Modifier.weight(1.2f), keyHeight, radius, fontSize * 0.72f, keyStyle, active = shiftOn, vibrationEnabled = vibrationEnabled, onClick = onToggleShift)
            StudioKey("⌫ DEL", Modifier.weight(1.3f), keyHeight, radius, fontSize * 0.72f, keyStyle, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_BACKSPACE)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioKey("SPACE", Modifier.weight(2.2f), keyHeight + 4.dp, radius, fontSize * 0.85f, keyStyle, vibrationEnabled = vibrationEnabled) {
                onChar(' ')
            }
            StudioKey("ENTER ↵", Modifier.weight(1.4f), keyHeight + 4.dp, radius, fontSize * 0.8f, keyStyle, accent = true, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_ENTER)
            }
        }
    }
}

@Composable
private fun NumericKeyboardLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onChar: (Char) -> Unit,
    onUsage: (Int) -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        listOf(listOf("7", "8", "9", "+"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "*")).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { label ->
                    StudioKey(label, Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                        onChar(label.first())
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioKey(".", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) { onChar('.') }
            StudioKey("0", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) { onChar('0') }
            StudioKey("=", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) { onChar('=') }
            StudioKey("/", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) { onChar('/') }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioKey("Clear", Modifier.weight(1f), keyHeight, radius, fontSize * 0.75f, keyStyle, vibrationEnabled = vibrationEnabled, onClick = onClear)
            StudioKey("⌫", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_BACKSPACE)
            }
            StudioKey("Enter ↵", Modifier.weight(1.5f), keyHeight, radius, fontSize * 0.75f, keyStyle, accent = true, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_ENTER)
            }
        }
    }
}

@Composable
private fun SymbolsKeyboardLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onChar: (Char) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        listOf("!@#$%^&*()", "[]{}_-+=|\\", ":;\"'<>,.?/", "`~₹€£¥").forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { ch ->
                    StudioKey(ch.toString(), Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                        onChar(ch)
                    }
                }
            }
        }
        Text(
            text = "Non-ASCII currency symbols (₹ € £ ¥) automatically route via Wi-Fi ATV v2 IME.",
            style = MaterialTheme.typography.bodySmall,
            color = JaasTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun FunctionKeyboardLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onUsage: (Int) -> Unit,
) {
    val rows = listOf(
        listOf("F1" to BluetoothHidReports.KEY_F1, "F2" to BluetoothHidReports.KEY_F2, "F3" to BluetoothHidReports.KEY_F3, "F4" to BluetoothHidReports.KEY_F4),
        listOf("F5" to BluetoothHidReports.KEY_F5, "F6" to BluetoothHidReports.KEY_F6, "F7" to BluetoothHidReports.KEY_F7, "F8" to BluetoothHidReports.KEY_F8),
        listOf("F9" to BluetoothHidReports.KEY_F9, "F10" to BluetoothHidReports.KEY_F10, "F11" to BluetoothHidReports.KEY_F11, "F12" to BluetoothHidReports.KEY_F12),
        listOf("Esc" to BluetoothHidReports.KEY_ESCAPE, "Ins" to BluetoothHidReports.KEY_INSERT, "Del" to BluetoothHidReports.KEY_DELETE, "PrtSc" to BluetoothHidReports.KEY_PRINT_SCREEN),
        listOf("Home" to BluetoothHidReports.KEY_HOME, "End" to BluetoothHidReports.KEY_END, "PgUp" to BluetoothHidReports.KEY_PAGE_UP, "PgDn" to BluetoothHidReports.KEY_PAGE_DOWN),
    )
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { (label, usage) ->
                    StudioKey(label, Modifier.weight(1f), keyHeight, radius, fontSize * 0.9f, keyStyle, vibrationEnabled = vibrationEnabled) {
                        onUsage(usage)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigationKeyboardLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onUsage: (Int) -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioKey("Esc", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_ESCAPE)
            }
            StudioKey("Tab", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_TAB)
            }
            StudioKey("Enter", Modifier.weight(1f), keyHeight, radius, fontSize, keyStyle, accent = true, vibrationEnabled = vibrationEnabled) {
                onUsage(BluetoothHidReports.KEY_ENTER)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            Spacer(Modifier.weight(1f))
            StudioIconKey(Icons.Rounded.KeyboardArrowUp, "Up", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.UP, KeyAction.TAP) }
            Spacer(Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(Icons.Rounded.KeyboardArrowLeft, "Left", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.LEFT, KeyAction.TAP) }
            StudioKey("OK", Modifier.weight(1f), keyHeight, radius, fontSize * 1.1f, keyStyle, accent = true, vibrationEnabled = vibrationEnabled) { onCommand(RemoteCommand.OK, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.KeyboardArrowRight, "Right", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.RIGHT, KeyAction.TAP) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            Spacer(Modifier.weight(1f))
            StudioIconKey(Icons.Rounded.KeyboardArrowDown, "Down", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.DOWN, KeyAction.TAP) }
            Spacer(Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.BACK, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.Home, "Home", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.HOME, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.Menu, "Menu", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MENU, KeyAction.TAP) }
        }
    }
}

@Composable
private fun MediaKeyboardLayout(
    keyHeight: Dp,
    spacing: Dp,
    radius: Dp,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(Icons.Rounded.SkipPrevious, "Previous", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MEDIA_PREVIOUS, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.PlayArrow, "Play/Pause", Modifier.weight(1.2f), keyHeight, radius, keyStyle, vibrationEnabled, accent = true) { onCommand(RemoteCommand.PLAY_PAUSE, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.SkipNext, "Next", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MEDIA_NEXT, KeyAction.TAP) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(Icons.Rounded.FastRewind, "Rewind", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MEDIA_REWIND, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.Stop, "Stop", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MEDIA_STOP, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.FastForward, "Fast Forward", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MEDIA_FAST_FORWARD, KeyAction.TAP) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StudioIconKey(Icons.Rounded.Remove, "Volume Down", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.VOLUME_DOWN, KeyAction.TAP) }
            StudioIconKey(Icons.AutoMirrored.Rounded.VolumeMute, "Mute", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.MUTE, KeyAction.TAP) }
            StudioIconKey(Icons.Rounded.Add, "Volume Up", Modifier.weight(1f), keyHeight, radius, keyStyle, vibrationEnabled) { onCommand(RemoteCommand.VOLUME_UP, KeyAction.TAP) }
        }
    }
}

@Composable
private fun MalayalamImeLayout(
    connectionState: ConnectionState,
    imeState: ImeSessionState,
    surfaceStyle: RemoteSurfaceStyle,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean,
    onSendText: (String, Boolean) -> Unit,
    onClearTvField: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    val colors = JaasTheme.colors
    var draft by rememberSaveable { mutableStateOf("") }
    var replaceAll by rememberSaveable { mutableStateOf(true) }
    val quickMalayalam = listOf("മലയാളം", "സിനിമ", "പാട്ട്", "വാർത്ത", "യൂട്യൂബ്")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (imeState.isActive) "TV Search ready" else "Open TV search box",
            style = MaterialTheme.typography.bodySmall,
            color = if (imeState.isActive) colors.success else colors.warning,
        )
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = { Text("മലയാളം അല്ലെങ്കിൽ English ടൈപ്പ് ചെയ്യുക…", color = colors.textSecondary) },
            minLines = 2,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = {
                onSendText(draft, replaceAll)
                if (!replaceAll) draft = ""
            }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.buttonBorder,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("malayalam_text_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            quickMalayalam.forEach { word ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.buttonBorder, RoundedCornerShape(12.dp))
                        .clickable { draft = if (draft.isEmpty()) word else "$draft $word" }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(word, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { replaceAll = !replaceAll },
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceElevated, contentColor = colors.textPrimary),
                modifier = Modifier.height(48.dp),
            ) {
                Text(if (replaceAll) "Replace" else "Append")
            }
            Button(
                onClick = {
                    onSendText(draft, replaceAll)
                    if (!replaceAll) draft = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.weight(1f).height(48.dp).testTag("malayalam_send_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send to TV")
            }
            IconButton(
                onClick = {
                    draft = ""
                    onClearTvField()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = colors.textSecondary)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioIconKey(Icons.AutoMirrored.Rounded.Backspace, "Backspace", Modifier.weight(1f), 46.dp, 12.dp, keyStyle, vibrationEnabled) {
                if (draft.isNotEmpty()) draft = draft.dropLast(1)
                onCommand(RemoteCommand.DEL, KeyAction.TAP)
            }
            StudioIconKey(Icons.AutoMirrored.Rounded.KeyboardReturn, "Enter", Modifier.weight(1f), 46.dp, 12.dp, keyStyle, vibrationEnabled, accent = true) {
                onCommand(RemoteCommand.ENTER, KeyAction.TAP)
            }
        }
    }
}

@Composable
private fun StatusDotPill(label: String, active: Boolean) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) colors.success else colors.textMuted.copy(alpha = 0.5f)),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
    }
}

@Composable
private fun StudioKey(
    label: String,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp,
    radius: Dp = 10.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp,
    keyStyle: KeyboardKeyStyle,
    active: Boolean = false,
    accent: Boolean = false,
    vibrationEnabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(radius)
    val customFill = keyStyle.keyFillColor
    val effectiveTransparency = keyStyle.transparency.coerceIn(0.35f, 1.0f)
    RemoteTouchSurface(
        contentDescription = label,
        vibrationEnabled = vibrationEnabled,
        onTap = onClick,
        modifier = modifier.height(height).clip(shape),
    ) { pressed ->
        val bg = when {
            accent -> colors.accent
            active || pressed -> colors.accent.copy(alpha = 0.25f)
            else -> (customFill ?: colors.buttonSurface).copy(alpha = effectiveTransparency)
        }
        val fgColor = when {
            accent -> colors.onAccent
            active -> colors.accent
            customFill != null -> JaasTheme.onColor(customFill)
            else -> colors.textPrimary
        }
        val surfaceModifier = if (keyStyle.surfaceStyle.isGlass && !accent) {
            Modifier
                .fillMaxSize()
                .iosLiquidGlassSurface(
                    shape = shape,
                    transparency = effectiveTransparency.coerceIn(0.20f, 0.90f),
                    glassBlurDp = keyStyle.surfaceStyle.blurRadiusDp,
                    glowIntensity = keyStyle.surfaceStyle.glowIntensity,
                    tintOverride = when {
                        active || pressed -> colors.accent.copy(alpha = 0.26f)
                        customFill != null -> customFill
                        else -> null
                    },
                    borderOverride = if (active) colors.accent else null,
                    pressed = pressed,
                    borderWidth = 1.dp,
                )
        } else {
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(bg)
                .border(1.dp, if (active || accent) colors.accent else colors.buttonBorder, shape)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = surfaceModifier,
        ) {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StudioIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    radius: Dp = 12.dp,
    keyStyle: KeyboardKeyStyle,
    vibrationEnabled: Boolean = true,
    accent: Boolean = false,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(radius)
    val customFill = keyStyle.keyFillColor
    val effectiveTransparency = keyStyle.transparency.coerceIn(0.35f, 1.0f)
    val filledAccent = accent || active
    RemoteTouchSurface(
        contentDescription = contentDescription,
        vibrationEnabled = vibrationEnabled,
        onTap = onClick,
        modifier = modifier.height(height).clip(shape),
    ) { pressed ->
        val fgColor = when {
            filledAccent -> colors.onAccent
            customFill != null -> JaasTheme.onColor(customFill)
            else -> colors.textPrimary
        }
        val surfaceModifier = if (keyStyle.surfaceStyle.isGlass && !filledAccent) {
            Modifier
                .fillMaxSize()
                .iosLiquidGlassSurface(
                    shape = shape,
                    transparency = effectiveTransparency.coerceIn(0.20f, 0.90f),
                    glassBlurDp = keyStyle.surfaceStyle.blurRadiusDp,
                    glowIntensity = keyStyle.surfaceStyle.glowIntensity,
                    tintOverride = when {
                        pressed -> colors.accent.copy(alpha = 0.24f)
                        customFill != null -> customFill
                        else -> null
                    },
                    pressed = pressed,
                    borderWidth = 1.dp,
                )
        } else {
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    when {
                        filledAccent -> colors.accent
                        pressed -> colors.accent.copy(alpha = 0.22f)
                        else -> (customFill ?: colors.buttonSurface).copy(alpha = effectiveTransparency)
                    },
                )
                .border(1.dp, if (filledAccent) colors.accent else colors.buttonBorder, shape)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = surfaceModifier,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(keyStyle.iconSize),
            )
        }
    }
}
