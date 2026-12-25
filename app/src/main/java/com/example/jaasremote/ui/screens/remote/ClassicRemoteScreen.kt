package com.example.jaasremote.ui.screens.remote

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteBackgroundStyle
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.RemoteSectionSlot
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.jaasremote.ui.components.ConnectionStatusBar
import com.example.jaasremote.ui.components.CustomButtonsStrip
import com.example.jaasremote.ui.components.FavoriteAppsStrip
import com.example.jaasremote.ui.components.ModeSelectorBar
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.screens.modes.KeyboardModePanel
import com.example.jaasremote.ui.screens.modes.MediaControlsPanel
import com.example.jaasremote.ui.screens.modes.NumberPadPanel
import com.example.jaasremote.ui.screens.modes.TouchpadModePanel
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ClassicButtonBorder
import com.example.ui.theme.ClassicButtonElevated
import com.example.ui.theme.ClassicButtonSurface
import com.example.ui.theme.ClassicOkSurface
import com.example.ui.theme.ClassicPadBottom
import com.example.ui.theme.ClassicPadTop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PowerCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Classic Android TV Remote UI:
 * Pure AMOLED obsidian background, crisp matte graphite hardware buttons,
 * centered large circular D-Pad, one-hand ergonomic spacing.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClassicRemoteScreen(
    uiState: RemoteUiState,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onKeyboardClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onSelectMode: (RemoteMode) -> Unit,
    onSendImeText: (String, Boolean) -> Unit,
    onClearImeField: () -> Unit,
    onTouchpadSensitivityChange: (Float) -> Unit,
    onLaunchFavoriteApp: (TvAppItem) -> Unit,
    onOpenAppsLibrary: () -> Unit,
    onCustomButtonAction: (CustomButtonDefinition, Boolean) -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSetup: () -> Unit,
    onRetry: () -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vibration = uiState.settings.vibrationEnabled
    val deviceTitle = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv)
    val surfaceStyle = remember { RemoteSurfaceStyle(isGlass = false) }
    val cfg = uiState.activeProfile.customization
    val accent = parseAccentColor(cfg.accentColorHex, ElectricCyan)
    val bgColor = when (cfg.backgroundStyle) {
        RemoteBackgroundStyle.AMOLED_BLACK -> AmoledBlack
        RemoteBackgroundStyle.OBSIDIAN -> Color(0xFF0A0D12)
        RemoteBackgroundStyle.AURORA_GLASS -> Color(0xFF060B16)
        RemoteBackgroundStyle.MIDNIGHT_BLUE -> Color(0xFF050A1B)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            val dpadDiameter = (maxWidth * 0.78f).coerceIn(220.dp, 296.dp)
            val compactHeight = maxHeight < 680.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // TOP BAR + NON-BLOCKING STATUS
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ClassicButtonSurface)
                                .testTag("classic_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_remote),
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 10.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .combinedClickable(
                                    onClick = onOpenSwitcher,
                                    onLongClick = onOpenLayoutEditor,
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("classic_device_dropdown"),
                        ) {
                            Text(
                                text = deviceTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.cd_select_device),
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        if (cfg.isVisible(BuiltInButtonId.POWER)) {
                        RemoteTouchSurface(
                            contentDescription = stringResource(R.string.cd_power),
                            vibrationEnabled = vibration,
                            supportsLongPress = true,
                            onTap = { onCommand(RemoteCommand.POWER, KeyAction.TAP) },
                            onLongPressStart = { onCommand(RemoteCommand.POWER, KeyAction.LONG_PRESS_START) },
                            onLongPressEnd = { onCommand(RemoteCommand.POWER, KeyAction.LONG_PRESS_END) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .testTag("classic_power_button"),
                        ) { pressed ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(if (pressed) PowerCoral.copy(alpha = 0.24f) else ClassicButtonSurface)
                                    .border(
                                        1.dp,
                                        if (pressed) PowerCoral.copy(alpha = 0.7f) else ClassicButtonBorder,
                                        CircleShape,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = PowerCoral,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        } else {
                            Spacer(Modifier.size(48.dp))
                        }
                    }

                    Spacer(Modifier.height(if (compactHeight) 10.dp else 14.dp))

                    ConnectionStatusBar(
                        connectionState = uiState.connectionState,
                        hasSavedDevice = uiState.selectedDevice != null,
                        isWifiOnline = uiState.isWifiOnline,
                        translucent = false,
                        onRetry = onRetry,
                        onOpenSetup = onOpenSetup,
                        onOpenPairing = onOpenPairing,
                    )

                    Spacer(Modifier.height(if (compactHeight) 8.dp else 12.dp))

                    ModeSelectorBar(
                        activeMode = uiState.activeMode,
                        surfaceStyle = surfaceStyle,
                        vibrationEnabled = vibration,
                        onSelectMode = onSelectMode,
                    )

                    Spacer(Modifier.height(if (compactHeight) 10.dp else 14.dp))
                }

                // ACTIVE MODE BODY (P1 D-Pad preserved cleanly under RemoteMode.REMOTE)
                Crossfade(
                    targetState = uiState.activeMode,
                    animationSpec = tween(200),
                    label = "classic_mode_crossfade",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { mode ->
                    when (mode) {
                        RemoteMode.REMOTE -> Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val orderedSlots = remember(uiState.activeProfile.slotOrder) {
                                RemoteSectionSlot.sanitizeOrder(uiState.activeProfile.slotOrder)
                            }
                            orderedSlots.forEach { slotKey ->
                                when (slotKey) {
                                    RemoteSectionSlot.KEYBOARD.key -> {
                                        if (cfg.isVisible(BuiltInButtonId.KEYBOARD_BAR)) {
                                            RemoteTouchSurface(
                                                contentDescription = stringResource(R.string.action_open_keyboard),
                                                vibrationEnabled = vibration,
                                                onTap = onKeyboardClick,
                                                onLongPressStart = onOpenLayoutEditor,
                                                supportsLongPress = true,
                                                pressedScale = 0.96f,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height((50f * cfg.buttonSizeScale).coerceIn(48f, 60f).dp)
                                                    .clip(RoundedCornerShape(cfg.cornerRadiusDp.dp))
                                                    .testTag("classic_keyboard_button"),
                                            ) { pressed ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(cfg.cornerRadiusDp.dp))
                                                        .background(if (pressed) ClassicButtonElevated else ClassicButtonSurface)
                                                        .border(1.dp, ClassicButtonBorder, RoundedCornerShape(cfg.cornerRadiusDp.dp)),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Keyboard,
                                                        contentDescription = null,
                                                        tint = TextPrimary,
                                                        modifier = Modifier.size((20f * cfg.iconSizeScale).coerceIn(16f, 26f).dp),
                                                    )
                                                    if (cfg.showLabels) {
                                                        Spacer(Modifier.width(10.dp))
                                                        Text(
                                                            text = stringResource(R.string.action_open_keyboard),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = TextPrimary,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    RemoteSectionSlot.FAVORITES.key -> {
                                        if (uiState.settings.showFavoriteAppsStrip && cfg.isVisible(BuiltInButtonId.FAVORITES_STRIP)) {
                                            FavoriteAppsStrip(
                                                favorites = uiState.favoriteApps,
                                                launchingPackage = uiState.launchingAppPackage,
                                                surfaceStyle = surfaceStyle,
                                                onLaunchApp = onLaunchFavoriteApp,
                                                onOpenAppsLibrary = onOpenAppsLibrary,
                                            )
                                        }
                                    }

                                    RemoteSectionSlot.CUSTOM_BUTTONS.key -> {
                                        if (uiState.customButtons.isNotEmpty()) {
                                            CustomButtonsStrip(
                                                buttons = uiState.customButtons,
                                                surfaceStyle = surfaceStyle,
                                                vibrationEnabled = vibration,
                                                showLabels = cfg.showLabels,
                                                iconSizeScale = cfg.iconSizeScale,
                                                cornerRadiusDp = cfg.cornerRadiusDp,
                                                glowIntensity = cfg.glowIntensity,
                                                onTap = { onCustomButtonAction(it, false) },
                                                onLongPress = { onCustomButtonAction(it, true) },
                                            )
                                        }
                                    }

                                    RemoteSectionSlot.DPAD.key -> {
                                        if (cfg.isVisible(BuiltInButtonId.DPAD)) {
                                            val dpadFactor = when {
                                                compactHeight && uiState.settings.showFavoriteAppsStrip -> 0.78f
                                                compactHeight -> 0.88f
                                                uiState.settings.showFavoriteAppsStrip -> 0.86f
                                                else -> 0.94f
                                            } * cfg.dpadScale
                                            ClassicCircularDPad(
                                                diameter = (dpadDiameter * dpadFactor).coerceIn(190.dp, 312.dp),
                                                vibrationEnabled = vibration,
                                                accentColor = accent,
                                                onCommand = onCommand,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(2.dp))
                        }

                        RemoteMode.KEYBOARD -> KeyboardModePanel(
                            connectionState = uiState.connectionState,
                            imeState = uiState.imeState,
                            surfaceStyle = surfaceStyle,
                            vibrationEnabled = vibration,
                            onSendText = onSendImeText,
                            onClearTvField = onClearImeField,
                            onCommand = onCommand,
                            onClose = { onSelectMode(RemoteMode.REMOTE) },
                        )

                        RemoteMode.TOUCHPAD -> TouchpadModePanel(
                            sensitivity = uiState.settings.touchpadSensitivity,
                            surfaceStyle = surfaceStyle,
                            vibrationEnabled = vibration,
                            onSensitivityChange = onTouchpadSensitivityChange,
                            onCommand = onCommand,
                            onExit = { onSelectMode(RemoteMode.REMOTE) },
                        )

                        RemoteMode.MEDIA -> MediaControlsPanel(
                            surfaceStyle = surfaceStyle,
                            vibrationEnabled = vibration,
                            onCommand = onCommand,
                        )

                        RemoteMode.NUMPAD -> NumberPadPanel(
                            surfaceStyle = surfaceStyle,
                            vibrationEnabled = vibration,
                            onCommand = onCommand,
                        )
                    }
                }

                // BOTTOM CONTROLS (ordered by activeProfile.slotOrder)
                if (uiState.activeMode == RemoteMode.REMOTE) {
                val orderedBottomSlots = remember(uiState.activeProfile.slotOrder) {
                    RemoteSectionSlot.sanitizeOrder(uiState.activeProfile.slotOrder)
                        .filter { it == RemoteSectionSlot.NAV_ROW.key || it == RemoteSectionSlot.AUDIO_ROW.key }
                }
                val btnHeight = (62f * cfg.buttonSizeScale).coerceIn(48f, 76f).dp
                val pillCorner = cfg.cornerRadiusDp.dp
                val pillIconSize = (24f * cfg.iconSizeScale).coerceIn(18f, 30f).dp
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) (cfg.buttonSpacingDp - 2).coerceAtLeast(6).dp else cfg.buttonSpacingDp.dp),
                ) {
                    orderedBottomSlots.forEach { slotKey ->
                        when (slotKey) {
                            RemoteSectionSlot.NAV_ROW.key -> {
                                val showBack = cfg.isVisible(BuiltInButtonId.BACK)
                                val showHome = cfg.isVisible(BuiltInButtonId.HOME)
                                val showVoice = cfg.isVisible(BuiltInButtonId.VOICE)
                                if (showBack || showHome || showVoice) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cfg.buttonSpacingDp.dp),
                                    ) {
                                        if (showBack) {
                                            ClassicPillIconButton(
                                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = stringResource(R.string.cd_remote_back),
                                                vibrationEnabled = vibration,
                                                cornerRadius = pillCorner,
                                                iconSize = pillIconSize,
                                                accentColor = accent,
                                                supportsLongPress = true,
                                                onTap = { onCommand(RemoteCommand.BACK, KeyAction.TAP) },
                                                onLongPressStart = { onCommand(RemoteCommand.BACK, KeyAction.LONG_PRESS_START) },
                                                onLongPressEnd = { onCommand(RemoteCommand.BACK, KeyAction.LONG_PRESS_END) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(btnHeight)
                                                    .testTag("classic_back_button"),
                                            )
                                        }
                                        if (showHome) {
                                            ClassicPillIconButton(
                                                icon = Icons.Rounded.Home,
                                                contentDescription = stringResource(R.string.cd_remote_home),
                                                vibrationEnabled = vibration,
                                                cornerRadius = pillCorner,
                                                iconSize = pillIconSize,
                                                accentColor = accent,
                                                supportsLongPress = true,
                                                onTap = { onCommand(RemoteCommand.HOME, KeyAction.TAP) },
                                                onLongPressStart = { onCommand(RemoteCommand.HOME, KeyAction.LONG_PRESS_START) },
                                                onLongPressEnd = { onCommand(RemoteCommand.HOME, KeyAction.LONG_PRESS_END) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(btnHeight)
                                                    .testTag("classic_home_button"),
                                            )
                                        }
                                        if (showVoice) {
                                            ClassicPillIconButton(
                                                icon = Icons.Rounded.Mic,
                                                contentDescription = stringResource(R.string.cd_remote_voice),
                                                vibrationEnabled = vibration,
                                                cornerRadius = pillCorner,
                                                iconSize = pillIconSize,
                                                accentColor = accent,
                                                onTap = onVoiceClick,
                                                tint = accent,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(btnHeight)
                                                    .testTag("classic_voice_button"),
                                            )
                                        }
                                    }
                                }
                            }

                            RemoteSectionSlot.AUDIO_ROW.key -> {
                                val showMute = cfg.isVisible(BuiltInButtonId.MUTE)
                                val showPlayPause = cfg.isVisible(BuiltInButtonId.PLAY_PAUSE)
                                val showVolume = cfg.isVisible(BuiltInButtonId.VOLUME_ROCKER)
                                if (showMute || showPlayPause || showVolume) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cfg.buttonSpacingDp.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (showMute) {
                                            ClassicPillIconButton(
                                                icon = Icons.AutoMirrored.Rounded.VolumeMute,
                                                contentDescription = stringResource(R.string.cd_remote_mute),
                                                vibrationEnabled = vibration,
                                                cornerRadius = pillCorner,
                                                iconSize = pillIconSize,
                                                accentColor = accent,
                                                onTap = { onCommand(RemoteCommand.MUTE, KeyAction.TAP) },
                                                modifier = Modifier
                                                    .size(width = 66.dp, height = btnHeight)
                                                    .testTag("classic_mute_button"),
                                            )
                                        }
                                        if (showPlayPause) {
                                            ClassicPillIconButton(
                                                icon = Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.cd_remote_play_pause),
                                                vibrationEnabled = vibration,
                                                cornerRadius = pillCorner,
                                                iconSize = pillIconSize,
                                                accentColor = accent,
                                                onTap = { onCommand(RemoteCommand.PLAY_PAUSE, KeyAction.TAP) },
                                                modifier = Modifier
                                                    .size(width = 66.dp, height = btnHeight)
                                                    .testTag("classic_play_pause_button"),
                                            )
                                        }

                                        if (showVolume) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(btnHeight)
                                                    .clip(RoundedCornerShape(pillCorner))
                                                    .background(ClassicButtonSurface)
                                                    .border(1.dp, ClassicButtonBorder, RoundedCornerShape(pillCorner)),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                RemoteTouchSurface(
                                                    contentDescription = stringResource(R.string.cd_remote_vol_down),
                                                    vibrationEnabled = vibration,
                                                    supportsRepeat = true,
                                                    onTap = { onCommand(RemoteCommand.VOLUME_DOWN, KeyAction.TAP) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(btnHeight)
                                                        .testTag("classic_vol_down_button"),
                                                ) { pressed ->
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(if (pressed) ClassicButtonElevated else Color.Transparent),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Remove,
                                                            contentDescription = null,
                                                            tint = TextPrimary,
                                                            modifier = Modifier.size(pillIconSize),
                                                        )
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .width(1.dp)
                                                        .height(26.dp)
                                                        .background(ClassicButtonBorder),
                                                )
                                                RemoteTouchSurface(
                                                    contentDescription = stringResource(R.string.cd_remote_vol_up),
                                                    vibrationEnabled = vibration,
                                                    supportsRepeat = true,
                                                    onTap = { onCommand(RemoteCommand.VOLUME_UP, KeyAction.TAP) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(btnHeight)
                                                        .testTag("classic_vol_up_button"),
                                                ) { pressed ->
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(if (pressed) ClassicButtonElevated else Color.Transparent),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Add,
                                                            contentDescription = null,
                                                            tint = TextPrimary,
                                                            modifier = Modifier.size(pillIconSize),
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

                    Spacer(Modifier.height(4.dp))
                }
                }
            }
        }
    }
}

@Composable
private fun ClassicCircularDPad(
    diameter: Dp,
    vibrationEnabled: Boolean,
    accentColor: Color = ElectricCyan,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    val okSize = diameter * 0.39f
    var activeDir by remember { mutableStateOf<RemoteCommand?>(null) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(diameter)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ClassicPadTop, ClassicPadBottom),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                ),
            )
            .border(1.5.dp, ClassicButtonBorder, CircleShape),
    ) {
        // Subtle directional quadrant sheen when pressed
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowCenter = when (activeDir) {
                RemoteCommand.UP -> Offset(size.width / 2f, size.height * 0.18f)
                RemoteCommand.DOWN -> Offset(size.width / 2f, size.height * 0.82f)
                RemoteCommand.LEFT -> Offset(size.width * 0.18f, size.height / 2f)
                RemoteCommand.RIGHT -> Offset(size.width * 0.82f, size.height / 2f)
                else -> null
            }
            if (glowCenter != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
                        center = glowCenter,
                        radius = size.minDimension * 0.38f,
                    ),
                    center = glowCenter,
                    radius = size.minDimension * 0.38f,
                )
            }
        }

        // UP
        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_up),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.UP, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.UP else null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .size(width = diameter * 0.48f, height = diameter * 0.28f)
                .clip(RoundedCornerShape(36.dp))
                .testTag("classic_dpad_up"),
        ) { pressed ->
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = if (pressed) accentColor else TextPrimary.copy(alpha = 0.9f),
                modifier = Modifier.size(34.dp),
            )
        }

        // DOWN
        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_down),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.DOWN, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.DOWN else null },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .size(width = diameter * 0.48f, height = diameter * 0.28f)
                .clip(RoundedCornerShape(36.dp))
                .testTag("classic_dpad_down"),
        ) { pressed ->
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = if (pressed) accentColor else TextPrimary.copy(alpha = 0.9f),
                modifier = Modifier.size(34.dp),
            )
        }

        // LEFT
        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_left),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.LEFT, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.LEFT else null },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp)
                .size(width = diameter * 0.28f, height = diameter * 0.48f)
                .clip(RoundedCornerShape(36.dp))
                .testTag("classic_dpad_left"),
        ) { pressed ->
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = if (pressed) accentColor else TextPrimary.copy(alpha = 0.9f),
                modifier = Modifier.size(34.dp),
            )
        }

        // RIGHT
        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_right),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.RIGHT, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.RIGHT else null },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
                .size(width = diameter * 0.28f, height = diameter * 0.48f)
                .clip(RoundedCornerShape(36.dp))
                .testTag("classic_dpad_right"),
        ) { pressed ->
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (pressed) accentColor else TextPrimary.copy(alpha = 0.9f),
                modifier = Modifier.size(34.dp),
            )
        }

        // CENTER OK
        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_ok),
            vibrationEnabled = vibrationEnabled,
            supportsLongPress = true,
            onTap = { onCommand(RemoteCommand.OK, KeyAction.TAP) },
            onLongPressStart = { onCommand(RemoteCommand.OK, KeyAction.LONG_PRESS_START) },
            onLongPressEnd = { onCommand(RemoteCommand.OK, KeyAction.LONG_PRESS_END) },
            pressedScale = 0.93f,
            modifier = Modifier
                .size(okSize)
                .clip(CircleShape)
                .testTag("classic_dpad_ok"),
        ) { pressed ->
            val borderColor by animateColorAsState(
                if (pressed) accentColor else Color(0xFF3E424F),
                label = "ok_border",
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        if (pressed) accentColor.copy(alpha = 0.16f)
                        else ClassicOkSurface,
                    )
                    .border(1.5.dp, borderColor, CircleShape),
            ) {
                Text(
                    text = stringResource(R.string.label_ok),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (pressed) accentColor else TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun ClassicPillIconButton(
    icon: ImageVector,
    contentDescription: String,
    vibrationEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 31.dp,
    iconSize: Dp = 24.dp,
    accentColor: Color = ElectricCyan,
    tint: Color = TextPrimary,
    supportsLongPress: Boolean = false,
    onLongPressStart: (() -> Unit)? = null,
    onLongPressEnd: (() -> Unit)? = null,
) {
    RemoteTouchSurface(
        contentDescription = contentDescription,
        vibrationEnabled = vibrationEnabled,
        supportsLongPress = supportsLongPress,
        onTap = onTap,
        onLongPressStart = onLongPressStart,
        onLongPressEnd = onLongPressEnd,
        modifier = modifier.clip(RoundedCornerShape(cornerRadius)),
    ) { pressed ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(if (pressed) ClassicButtonElevated else ClassicButtonSurface)
                .border(
                    1.dp,
                    if (pressed) accentColor.copy(alpha = 0.45f) else ClassicButtonBorder,
                    RoundedCornerShape(cornerRadius),
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
