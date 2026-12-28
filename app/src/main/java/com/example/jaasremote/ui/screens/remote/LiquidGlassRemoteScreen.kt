package com.example.jaasremote.ui.screens.remote

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.material.icons.rounded.Apps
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.ui.components.CompactRemoteStatusBar
import com.example.jaasremote.ui.components.CustomButtonsStrip
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.ui.components.FavoriteAppsStrip
import com.example.jaasremote.ui.components.GlassLensContainer
import com.example.jaasremote.ui.components.ModeSelectorBar
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.screens.modes.CustomButtonGesture
import com.example.jaasremote.ui.screens.modes.KeyboardModePanel
import com.example.jaasremote.ui.screens.modes.KeyboardStudioPanel
import com.example.jaasremote.ui.screens.modes.MediaControlsPanel
import com.example.jaasremote.ui.screens.modes.MouseStudioPanel
import com.example.jaasremote.ui.screens.modes.NumberPadPanel
import com.example.jaasremote.ui.screens.modes.TouchpadModePanel
import com.example.ui.theme.JaasTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Premium Liquid Glass Remote UI powered by `dev.chrisbanes.haze`.
 * Shares 100% of command dispatch, reconnect, and accessibility logic with ClassicRemoteScreen.
 * Gracefully falls back to layered translucent glass fills on Android < 12 (API < 31).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassRemoteScreen(
    uiState: RemoteUiState,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onKeyboardClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onSelectMode: (RemoteMode) -> Unit,
    onSelectTransport: (RemoteTransport) -> Unit = {},
    onSelectKeyboardLayout: (KeyboardLayoutType) -> Unit = {},
    onSelectMouseMode: (MouseModeType) -> Unit = {},
    onBluetoothKey: (Int, Int) -> Unit = { _, _ -> },
    onMouseMove: (Int, Int) -> Unit = { _, _ -> },
    onMouseClick: (Int) -> Unit = {},
    onMouseButtonHeld: (Int, Boolean) -> Unit = { _, _ -> },
    onMouseScroll: (Int) -> Unit = {},
    onExecuteInputCustomButton: (InputCustomButton, CustomButtonGesture) -> Unit = { _, _ -> },
    onReleaseAllInputs: () -> Unit = {},
    onSendImeText: (String, Boolean) -> Unit,
    onClearImeField: () -> Unit,
    onTouchpadSensitivityChange: (Float) -> Unit,
    onLaunchFavoriteApp: (TvAppItem) -> Unit,
    onLaunchQuickShortcut: ((QuickTvAppShortcut) -> Unit)? = null,
    onOpenAppsLibrary: () -> Unit,
    onCustomButtonAction: (CustomButtonDefinition, Boolean) -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenInputStudio: () -> Unit = {},
    onOpenSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSetup: () -> Unit,
    onRetry: () -> Unit,
    onOpenPairing: () -> Unit,
    glassAlpha: Float = 0.34f,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val glass = JaasTheme.glass
    val isDark = colors.isDark
    val hazeState = rememberHazeState()
    val supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val vibration = uiState.settings.vibrationEnabled
    val deviceTitle = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv)
    val cfg = uiState.activeProfile.customization
    val resolvedAlpha = cfg.buttonTransparency.coerceIn(0.15f, 0.90f)
    val resolvedBlur = cfg.glassBlurDp.coerceIn(8, 36)
    val resolvedAccent = JaasTheme.resolveAccent(cfg.accentColorHex, colors.accent)
    val surfaceStyle = remember(hazeState, supportsHardwareBlur, resolvedAlpha, resolvedBlur) {
        RemoteSurfaceStyle(
            isGlass = true,
            hazeState = hazeState,
            supportsHardwareBlur = supportsHardwareBlur,
            glassAlpha = resolvedAlpha,
            blurRadiusDp = resolvedBlur,
        )
    }
    val bgBase = if (isDark) {
        when (cfg.backgroundStyle) {
            RemoteBackgroundStyle.AMOLED_BLACK -> Color(0xFF000000)
            RemoteBackgroundStyle.OBSIDIAN -> Color(0xFF0A0D12)
            RemoteBackgroundStyle.AURORA_GLASS -> Color(0xFF000000)
            RemoteBackgroundStyle.MIDNIGHT_BLUE -> Color(0xFF050A1B)
        }
    } else {
        when (cfg.backgroundStyle) {
            RemoteBackgroundStyle.AMOLED_BLACK,
            RemoteBackgroundStyle.OBSIDIAN -> Color(0xFFF3F6FC)
            RemoteBackgroundStyle.AURORA_GLASS -> Color(0xFFEEF2FC)
            RemoteBackgroundStyle.MIDNIGHT_BLUE -> Color(0xFFEAF0FC)
        }
    }

    val driftTransition = rememberInfiniteTransition(label = "glass_ambient_drift")
    val drift by driftTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glass_drift_progress",
    )

    val previewPainter = if (LocalInspectionMode.current && isDark) {
        painterResource(R.drawable.img_liquid_glass_bg)
    } else null

    Box(modifier = modifier.fillMaxSize().background(bgBase)) {
        // BACKGROUND SOURCE CAPTURED BY HAZE
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
            if (isDark && cfg.backgroundStyle == RemoteBackgroundStyle.AURORA_GLASS) {
                AsyncImage(
                    model = R.drawable.img_liquid_glass_bg,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (!isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFF8FAFF),
                                    Color(0xFFEDF2FE),
                                    Color(0xFFE8EEFF),
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                            ),
                        ),
                )
            }
            // Soft drifting radial gradient aurora orbs to give frosted lenses real depth
            Canvas(modifier = Modifier.fillMaxSize()) {
                val orbOneCenter = Offset(
                    x = size.width * (0.20f + 0.35f * drift),
                    y = size.height * (0.22f + 0.16f * drift),
                )
                val orbTwoCenter = Offset(
                    x = size.width * (0.85f - 0.30f * drift),
                    y = size.height * (0.62f - 0.12f * drift),
                )
                val orbThreeCenter = Offset(
                    x = size.width * (0.45f + 0.18f * (1f - drift)),
                    y = size.height * 0.85f,
                )
                val glowAlphaA = if (isDark) 0.28f else 0.22f
                val glowAlphaB = if (isDark) 0.26f else 0.18f
                val glowAlphaC = if (isDark) 0.20f else 0.20f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.ambientC.copy(alpha = glowAlphaA), Color.Transparent),
                        center = orbOneCenter,
                        radius = size.minDimension * 0.72f,
                    ),
                    center = orbOneCenter,
                    radius = size.minDimension * 0.72f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.ambientB.copy(alpha = glowAlphaB), Color.Transparent),
                        center = orbTwoCenter,
                        radius = size.minDimension * 0.80f,
                    ),
                    center = orbTwoCenter,
                    radius = size.minDimension * 0.80f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.ambientA.copy(alpha = glowAlphaC), Color.Transparent),
                        center = orbThreeCenter,
                        radius = size.minDimension * 0.65f,
                    ),
                    center = orbThreeCenter,
                    radius = size.minDimension * 0.65f,
                )
            }
        }

        // FOREGROUND FROSTED LIQUID GLASS CONTROLS
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                val dpadDiameter = (maxWidth * 0.72f).coerceIn(216.dp, 240.dp)
                val compactHeight = maxHeight < 700.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    // TOP BAR + STATUS + KEYBOARD
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            GlassLensContainer(
                                hazeState = hazeState,
                                supportsHardwareBlur = supportsHardwareBlur,
                                shape = CircleShape,
                                alpha = resolvedAlpha,
                                blurRadius = resolvedBlur.dp,
                                modifier = Modifier.size(48.dp),
                            ) {
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("glass_close_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_remote),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            GlassLensContainer(
                                hazeState = hazeState,
                                supportsHardwareBlur = supportsHardwareBlur,
                                shape = RoundedCornerShape(24.dp),
                                alpha = resolvedAlpha,
                                blurRadius = resolvedBlur.dp,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(horizontal = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .combinedClickable(
                                            onClick = onOpenSwitcher,
                                            onLongClick = onOpenLayoutEditor,
                                        )
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                        .testTag("glass_device_dropdown"),
                                ) {
                                    Text(
                                        text = deviceTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.cd_select_device),
                                        tint = resolvedAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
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
                                        .testTag("glass_power_button"),
                                ) { pressed ->
                                    GlassLensContainer(
                                        hazeState = hazeState,
                                        supportsHardwareBlur = supportsHardwareBlur,
                                        shape = CircleShape,
                                        alpha = resolvedAlpha,
                                        blurRadius = resolvedBlur.dp,
                                        tintOverride = if (pressed) colors.error.copy(alpha = 0.24f) else null,
                                        borderOverride = if (pressed) colors.error.copy(alpha = 0.8f) else null,
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PowerSettingsNew,
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.size(48.dp))
                            }
                        }

                        Spacer(Modifier.height(if (compactHeight) 6.dp else 8.dp))

                        CompactRemoteStatusBar(
                            activeTransport = uiState.activeTransport,
                            connectionState = uiState.connectionState,
                            bluetoothState = uiState.bluetoothState,
                            hasSavedDevice = uiState.selectedDevice != null,
                            isWifiOnline = uiState.isWifiOnline,
                            surfaceStyle = surfaceStyle,
                            vibrationEnabled = vibration,
                            onSelectTransport = onSelectTransport,
                            onRetry = onRetry,
                            onOpenSetup = onOpenSetup,
                            onOpenPairing = onOpenPairing,
                            onOpenBluetoothSettings = onOpenSettings,
                        )

                        Spacer(Modifier.height(if (compactHeight) 5.dp else 7.dp))

                        ModeSelectorBar(
                            activeMode = uiState.activeMode,
                            surfaceStyle = surfaceStyle,
                            vibrationEnabled = vibration,
                            onSelectMode = onSelectMode,
                        )

                        Spacer(Modifier.height(if (compactHeight) 6.dp else 8.dp))
                    }

                    // ACTIVE MODE BODY (P1 Liquid Glass D-Pad preserved cleanly under RemoteMode.REMOTE)
                    Crossfade(
                        targetState = uiState.activeMode,
                        animationSpec = tween(220),
                        label = "glass_mode_crossfade",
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
                                                val actionBtnHeight = (48f * cfg.buttonSizeScale).coerceIn(48f, 54f).dp
                                                val actionShape = RoundedCornerShape(cfg.cornerRadiusDp.dp)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    RemoteTouchSurface(
                                                        contentDescription = stringResource(R.string.action_open_keyboard),
                                                        vibrationEnabled = vibration,
                                                        onTap = onKeyboardClick,
                                                        onLongPressStart = onOpenLayoutEditor,
                                                        supportsLongPress = true,
                                                        pressedScale = 0.96f,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(actionBtnHeight)
                                                            .clip(actionShape)
                                                            .testTag("glass_keyboard_button"),
                                                    ) { pressed ->
                                                        GlassLensContainer(
                                                            hazeState = hazeState,
                                                            supportsHardwareBlur = supportsHardwareBlur,
                                                            shape = actionShape,
                                                            alpha = resolvedAlpha,
                                                            blurRadius = resolvedBlur.dp,
                                                            tintOverride = if (pressed) resolvedAccent.copy(alpha = 0.16f) else null,
                                                            borderOverride = if (pressed) resolvedAccent.copy(alpha = 0.6f) else null,
                                                            modifier = Modifier.fillMaxSize(),
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.Center,
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Keyboard,
                                                                    contentDescription = null,
                                                                    tint = colors.textPrimary,
                                                                    modifier = Modifier.size((19f * cfg.iconSizeScale).coerceIn(16f, 24f).dp),
                                                                )
                                                                if (cfg.showLabels) {
                                                                    Spacer(Modifier.width(7.dp))
                                                                    Text(
                                                                        text = "Keyboard",
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        color = colors.textPrimary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    RemoteTouchSurface(
                                                        contentDescription = stringResource(R.string.p3_cd_open_apps),
                                                        vibrationEnabled = vibration,
                                                        onTap = onOpenAppsLibrary,
                                                        pressedScale = 0.96f,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(actionBtnHeight)
                                                            .clip(actionShape)
                                                            .testTag("open_apps_library_pill"),
                                                    ) { pressed ->
                                                        GlassLensContainer(
                                                            hazeState = hazeState,
                                                            supportsHardwareBlur = supportsHardwareBlur,
                                                            shape = actionShape,
                                                            alpha = resolvedAlpha,
                                                            blurRadius = resolvedBlur.dp,
                                                            tintOverride = if (pressed) resolvedAccent.copy(alpha = 0.16f) else null,
                                                            borderOverride = if (pressed) resolvedAccent.copy(alpha = 0.6f) else null,
                                                            modifier = Modifier.fillMaxSize(),
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.Center,
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Apps,
                                                                    contentDescription = null,
                                                                    tint = resolvedAccent,
                                                                    modifier = Modifier.size((19f * cfg.iconSizeScale).coerceIn(16f, 24f).dp),
                                                                )
                                                                if (cfg.showLabels) {
                                                                    Spacer(Modifier.width(7.dp))
                                                                    Text(
                                                                        text = "TV Apps",
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        color = colors.textPrimary,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        RemoteSectionSlot.FAVORITES.key -> {
                                            if (uiState.settings.showFavoriteAppsStrip && cfg.isVisible(BuiltInButtonId.FAVORITES_STRIP)) {
                                                FavoriteAppsStrip(
                                                    favorites = uiState.favoriteApps,
                                                    installedApps = uiState.allInstalledApps,
                                                    launchingPackage = uiState.launchingAppPackage,
                                                    surfaceStyle = surfaceStyle,
                                                    onLaunchApp = onLaunchFavoriteApp,
                                                    onLaunchQuickShortcut = onLaunchQuickShortcut,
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
                                                val sized = (dpadDiameter * cfg.dpadScale.coerceIn(0.90f, 1.04f))
                                                    .coerceIn(216.dp, 244.dp)
                                                GlassCircularDPad(
                                                    diameter = sized,
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    glassAlpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    accentColor = resolvedAccent,
                                                    glowIntensity = cfg.glowIntensity,
                                                    vibrationEnabled = vibration,
                                                    onCommand = onCommand,
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(2.dp))
                            }

                            RemoteMode.KEYBOARD -> KeyboardStudioPanel(
                                activeLayout = uiState.activeInputProfile.activeKeyboardLayout,
                                config = uiState.activeInputProfile.keyboardConfig,
                                connectionState = uiState.connectionState,
                                bluetoothState = uiState.bluetoothState,
                                imeState = uiState.imeState,
                                surfaceStyle = surfaceStyle,
                                vibrationEnabled = vibration,
                                onSelectLayout = onSelectKeyboardLayout,
                                onBluetoothKey = onBluetoothKey,
                                onSendText = onSendImeText,
                                onClearTvField = onClearImeField,
                                onCommand = onCommand,
                                onOpenStudioSettings = onOpenInputStudio,
                                onClose = { onSelectMode(RemoteMode.REMOTE) },
                            )

                            RemoteMode.TOUCHPAD -> MouseStudioPanel(
                                activeMode = uiState.activeInputProfile.activeMouseMode,
                                config = uiState.activeInputProfile.mouseConfig,
                                customButtons = uiState.activeInputProfile.customButtons,
                                connectionState = uiState.connectionState,
                                bluetoothState = uiState.bluetoothState,
                                surfaceStyle = surfaceStyle,
                                vibrationEnabled = vibration,
                                onSelectMode = onSelectMouseMode,
                                onMouseMove = onMouseMove,
                                onMouseClick = onMouseClick,
                                onMouseButtonHeld = onMouseButtonHeld,
                                onMouseScroll = onMouseScroll,
                                onExecuteCustomButton = onExecuteInputCustomButton,
                                onReleaseAll = onReleaseAllInputs,
                                onOpenBluetoothSettings = onOpenSettings,
                                onOpenStudioSettings = onOpenInputStudio,
                                onClose = { onSelectMode(RemoteMode.REMOTE) },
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

                    // BOTTOM GLASS CAPSULES (ordered by activeProfile.slotOrder)
                    if (uiState.activeMode == RemoteMode.REMOTE) {
                    val orderedBottomSlots = remember(uiState.activeProfile.slotOrder) {
                        RemoteSectionSlot.sanitizeOrder(uiState.activeProfile.slotOrder)
                            .filter { it == RemoteSectionSlot.NAV_ROW.key || it == RemoteSectionSlot.AUDIO_ROW.key }
                    }
                    val btnHeight = (54f * cfg.buttonSizeScale).coerceIn(48f, 62f).dp
                    val pillCorner = cfg.cornerRadiusDp.dp
                    val pillIconSize = (22f * cfg.iconSizeScale).coerceIn(18f, 26f).dp
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else (cfg.buttonSpacingDp - 1).coerceAtLeast(8).dp),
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
                                                GlassPillIconButton(
                                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                                    contentDescription = stringResource(R.string.cd_remote_back),
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    glassAlpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    cornerRadius = pillCorner,
                                                    iconSize = pillIconSize,
                                                    accentColor = resolvedAccent,
                                                    vibrationEnabled = vibration,
                                                    supportsLongPress = true,
                                                    onTap = { onCommand(RemoteCommand.BACK, KeyAction.TAP) },
                                                    onLongPressStart = { onCommand(RemoteCommand.BACK, KeyAction.LONG_PRESS_START) },
                                                    onLongPressEnd = { onCommand(RemoteCommand.BACK, KeyAction.LONG_PRESS_END) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(btnHeight)
                                                        .testTag("glass_back_button"),
                                                )
                                            }
                                            if (showHome) {
                                                GlassPillIconButton(
                                                    icon = Icons.Rounded.Home,
                                                    contentDescription = stringResource(R.string.cd_remote_home),
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    glassAlpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    cornerRadius = pillCorner,
                                                    iconSize = pillIconSize,
                                                    accentColor = resolvedAccent,
                                                    vibrationEnabled = vibration,
                                                    supportsLongPress = true,
                                                    onTap = { onCommand(RemoteCommand.HOME, KeyAction.TAP) },
                                                    onLongPressStart = { onCommand(RemoteCommand.HOME, KeyAction.LONG_PRESS_START) },
                                                    onLongPressEnd = { onCommand(RemoteCommand.HOME, KeyAction.LONG_PRESS_END) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(btnHeight)
                                                        .testTag("glass_home_button"),
                                                )
                                            }
                                            if (showVoice) {
                                                GlassPillIconButton(
                                                    icon = Icons.Rounded.Mic,
                                                    contentDescription = stringResource(R.string.cd_remote_voice),
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    glassAlpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    cornerRadius = pillCorner,
                                                    iconSize = pillIconSize,
                                                    accentColor = resolvedAccent,
                                                    vibrationEnabled = vibration,
                                                    tint = resolvedAccent,
                                                    onTap = onVoiceClick,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(btnHeight)
                                                        .testTag("glass_voice_button"),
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
                                                GlassPillIconButton(
                                                    icon = Icons.AutoMirrored.Rounded.VolumeMute,
                                                    contentDescription = stringResource(R.string.cd_remote_mute),
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    glassAlpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    cornerRadius = pillCorner,
                                                    iconSize = pillIconSize,
                                                    accentColor = resolvedAccent,
                                                    vibrationEnabled = vibration,
                                                    onTap = { onCommand(RemoteCommand.MUTE, KeyAction.TAP) },
                                                    modifier = Modifier
                                                        .weight(0.95f)
                                                        .height(btnHeight)
                                                        .testTag("glass_mute_button"),
                                                )
                                            }
                                            if (showPlayPause) {
                                                GlassPillIconButton(
                                                    icon = Icons.Rounded.PlayArrow,
                                                    contentDescription = stringResource(R.string.cd_remote_play_pause),
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    glassAlpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    cornerRadius = pillCorner,
                                                    iconSize = pillIconSize,
                                                    accentColor = resolvedAccent,
                                                    vibrationEnabled = vibration,
                                                    onTap = { onCommand(RemoteCommand.PLAY_PAUSE, KeyAction.TAP) },
                                                    modifier = Modifier
                                                        .weight(0.95f)
                                                        .height(btnHeight)
                                                        .testTag("glass_play_pause_button"),
                                                )
                                            }
                                            if (showVolume) {
                                                GlassLensContainer(
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    shape = RoundedCornerShape(pillCorner),
                                                    alpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    modifier = Modifier
                                                        .weight(1.7f)
                                                        .height(btnHeight),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxSize(),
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
                                                                .testTag("glass_vol_down_button"),
                                                        ) { pressed ->
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(if (pressed) resolvedAccent.copy(alpha = 0.16f) else Color.Transparent),
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.Remove,
                                                                    contentDescription = null,
                                                                    tint = colors.textPrimary,
                                                                    modifier = Modifier.size(pillIconSize),
                                                                )
                                                            }
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .width(1.dp)
                                                                .height(26.dp)
                                                                .background(glass.divider),
                                                        )
                                                        RemoteTouchSurface(
                                                            contentDescription = stringResource(R.string.cd_remote_vol_up),
                                                            vibrationEnabled = vibration,
                                                            supportsRepeat = true,
                                                            onTap = { onCommand(RemoteCommand.VOLUME_UP, KeyAction.TAP) },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(btnHeight)
                                                                .testTag("glass_vol_up_button"),
                                                        ) { pressed ->
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .background(if (pressed) resolvedAccent.copy(alpha = 0.16f) else Color.Transparent),
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.Add,
                                                                    contentDescription = null,
                                                                    tint = colors.textPrimary,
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
                        }

                        Spacer(Modifier.height(4.dp))
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCircularDPad(
    diameter: Dp,
    hazeState: HazeState,
    supportsHardwareBlur: Boolean,
    glassAlpha: Float,
    blurRadius: Dp = 28.dp,
    accentColor: Color = JaasTheme.colors.accent,
    glowIntensity: Float = 0.45f,
    vibrationEnabled: Boolean,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    val colors = JaasTheme.colors
    val glass = JaasTheme.glass
    val okSize = (diameter * 0.34f).coerceIn(74.dp, 84.dp)
    val ringThickness = (diameter - okSize) / 2f
    val arrowTouchThickness = 48.dp
    val arrowEdgePad = ((ringThickness - arrowTouchThickness) / 2f).coerceAtLeast(8.dp)
    val arrowSpan = (diameter * 0.36f).coerceIn(64.dp, 88.dp)
    var activeDir by remember { mutableStateOf<RemoteCommand?>(null) }
    val glowAlpha = (0.14f + 0.32f * glowIntensity).coerceIn(0f, 0.55f)

    GlassLensContainer(
        hazeState = hazeState,
        supportsHardwareBlur = supportsHardwareBlur,
        shape = CircleShape,
        alpha = glassAlpha,
        blurRadius = blurRadius,
        modifier = Modifier.size(diameter),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowCenter = when (activeDir) {
                RemoteCommand.UP -> Offset(size.width / 2f, size.height * 0.17f)
                RemoteCommand.DOWN -> Offset(size.width / 2f, size.height * 0.83f)
                RemoteCommand.LEFT -> Offset(size.width * 0.17f, size.height / 2f)
                RemoteCommand.RIGHT -> Offset(size.width * 0.83f, size.height / 2f)
                else -> null
            }
            if (glowCenter != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = glowAlpha), Color.Transparent),
                        center = glowCenter,
                        radius = size.minDimension * 0.36f,
                    ),
                    center = glowCenter,
                    radius = size.minDimension * 0.36f,
                )
            }
        }

        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_up),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.UP, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.UP else null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = arrowEdgePad)
                .size(width = arrowSpan, height = arrowTouchThickness)
                .clip(RoundedCornerShape(24.dp))
                .testTag("glass_dpad_up"),
        ) { pressed ->
            Icon(
                Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = if (pressed) accentColor else colors.textPrimary,
                modifier = Modifier.size(28.dp),
            )
        }

        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_down),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.DOWN, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.DOWN else null },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = arrowEdgePad)
                .size(width = arrowSpan, height = arrowTouchThickness)
                .clip(RoundedCornerShape(24.dp))
                .testTag("glass_dpad_down"),
        ) { pressed ->
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = if (pressed) accentColor else colors.textPrimary,
                modifier = Modifier.size(28.dp),
            )
        }

        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_left),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.LEFT, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.LEFT else null },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = arrowEdgePad)
                .size(width = arrowTouchThickness, height = arrowSpan)
                .clip(RoundedCornerShape(24.dp))
                .testTag("glass_dpad_left"),
        ) { pressed ->
            Icon(
                Icons.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = if (pressed) accentColor else colors.textPrimary,
                modifier = Modifier.size(28.dp),
            )
        }

        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_right),
            vibrationEnabled = vibrationEnabled,
            supportsRepeat = true,
            onTap = { onCommand(RemoteCommand.RIGHT, KeyAction.TAP) },
            onPressedChange = { activeDir = if (it) RemoteCommand.RIGHT else null },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = arrowEdgePad)
                .size(width = arrowTouchThickness, height = arrowSpan)
                .clip(RoundedCornerShape(24.dp))
                .testTag("glass_dpad_right"),
        ) { pressed ->
            Icon(
                Icons.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (pressed) accentColor else colors.textPrimary,
                modifier = Modifier.size(28.dp),
            )
        }

        RemoteTouchSurface(
            contentDescription = stringResource(R.string.cd_dpad_ok),
            vibrationEnabled = vibrationEnabled,
            supportsLongPress = true,
            onTap = { onCommand(RemoteCommand.OK, KeyAction.TAP) },
            onLongPressStart = { onCommand(RemoteCommand.OK, KeyAction.LONG_PRESS_START) },
            onLongPressEnd = { onCommand(RemoteCommand.OK, KeyAction.LONG_PRESS_END) },
            pressedScale = 0.92f,
            modifier = Modifier
                .size(okSize)
                .clip(CircleShape)
                .testTag("glass_dpad_ok"),
        ) { pressed ->
            val okIdleBorder = if (colors.isDark) glass.borderTop else accentColor.copy(alpha = 0.30f)
            val okBorder by animateColorAsState(
                if (pressed) accentColor else okIdleBorder,
                label = "glass_ok_border",
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = when {
                                pressed -> listOf(
                                    accentColor.copy(alpha = if (colors.isDark) 0.30f else 0.22f),
                                    glass.ambientA.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                                )
                                colors.isDark -> listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.05f),
                                )
                                else -> listOf(
                                    Color(0xFFFFFFFF),
                                    Color(0xFFE8EEFF),
                                )
                            },
                        ),
                    )
                    .border(1.2.dp, okBorder, CircleShape),
            ) {
                Text(
                    text = stringResource(R.string.label_ok),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (pressed || !colors.isDark) accentColor else colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun GlassPillIconButton(
    icon: ImageVector,
    contentDescription: String,
    hazeState: HazeState,
    supportsHardwareBlur: Boolean,
    glassAlpha: Float,
    vibrationEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 22.dp,
    cornerRadius: Dp = 31.dp,
    iconSize: Dp = 24.dp,
    accentColor: Color = JaasTheme.colors.accent,
    tint: Color = JaasTheme.colors.textPrimary,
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
        GlassLensContainer(
            hazeState = hazeState,
            supportsHardwareBlur = supportsHardwareBlur,
            shape = RoundedCornerShape(cornerRadius),
            alpha = glassAlpha,
            blurRadius = blurRadius,
            tintOverride = if (pressed) accentColor.copy(alpha = 0.18f) else null,
            borderOverride = if (pressed) accentColor.copy(alpha = 0.65f) else null,
            modifier = Modifier.fillMaxSize(),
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
