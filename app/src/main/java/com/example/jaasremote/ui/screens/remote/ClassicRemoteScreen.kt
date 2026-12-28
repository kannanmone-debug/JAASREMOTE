package com.example.jaasremote.ui.screens.remote

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.GradientDirection
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.domain.model.QuadCornerButton
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteBackgroundStyle
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.CompactRemoteStatusBar
import com.example.jaasremote.ui.components.FreeformEditToolbar
import com.example.jaasremote.ui.components.FreeformRemoteCanvas
import com.example.jaasremote.ui.components.ModeSelectorBar
import com.example.jaasremote.ui.components.RemoteBackgroundPhotoLayer
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.screens.modes.CustomButtonGesture
import com.example.jaasremote.ui.screens.modes.KeyboardStudioPanel
import com.example.jaasremote.ui.screens.modes.MediaControlsPanel
import com.example.jaasremote.ui.screens.modes.MouseStudioPanel
import com.example.jaasremote.ui.screens.modes.NumberPadPanel
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.LocalJaasColors
import com.example.ui.theme.ResolvedRemotePalette
import com.example.ui.theme.rememberResolvedRemotePalette
import java.io.File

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
    onConnectBluetooth: () -> Unit = onOpenSettings,
    onOpenPairing: () -> Unit,
    isFreeformEditMode: Boolean = false,
    freeformSnapEnabled: Boolean = false,
    freeformItems: List<RemoteCanvasItem> = emptyList(),
    showAddCanvasSheet: Boolean = false,
    showModelsSheet: Boolean = false,
    onEnterFreeformEdit: () -> Unit = {},
    onFinishFreeformEdit: () -> Unit = {},
    onToggleFreeformSnap: () -> Unit = {},
    onResetFreeformLayout: () -> Unit = {},
    onOpenAddCanvasSheet: () -> Unit = {},
    onDismissAddCanvasSheet: () -> Unit = {},
    onOpenModelsSheet: () -> Unit = {},
    onDismissModelsSheet: () -> Unit = {},
    onSelectRemoteModel: (RemoteScreenModel) -> Unit = {},
    onSelectRemoteTheme: (RemoteSurfaceTheme) -> Unit = {},
    onSelectDPadStyle: (DPadStyle) -> Unit = {},
    onUpdateQuadCornerButtons: (List<QuadCornerButton>) -> Unit = {},
    resolvedPalette: ResolvedRemotePalette? = null,
    gridSpacing: GridSpacingPreset = uiState.settings.gridSpacing,
    customBackground: CustomBackgroundConfig = uiState.settings.customBackground,
    onGridSpacingChange: (GridSpacingPreset) -> Unit = {},
    onCustomBackgroundChange: (CustomBackgroundConfig) -> Unit = {},
    onClearCustomBackground: () -> Unit = {},
    onFreeformItemsChange: (List<RemoteCanvasItem>) -> Unit = {},
    onExecuteCanvasItem: (RemoteCanvasItem) -> Unit = {},
    onExecuteAction: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val baseColors = JaasTheme.colors
    val density = LocalDensity.current
    val vibration = uiState.settings.vibrationEnabled
    val deviceTitle = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv)
    val cfg = uiState.activeProfile.customization.sanitized()
    val selectedModel = uiState.settings.remoteScreenModel
    val surfaceTheme = uiState.settings.remoteSurfaceTheme
    val resolvedAlpha = if (customBackground.mode != RemoteBackgroundMode.THEME_DEFAULT) {
        customBackground.buttonGlassOpacity.coerceIn(0.20f, 1.0f)
    } else {
        cfg.buttonTransparency.coerceIn(0.15f, 0.90f)
    }
    val surfaceStyle = remember(resolvedAlpha, cfg.glassBlurDp, cfg.glowIntensity) {
        RemoteSurfaceStyle(
            isGlass = false,
            glassAlpha = resolvedAlpha,
            blurRadiusDp = cfg.glassBlurDp,
            glowIntensity = cfg.glowIntensity,
        )
    }
    val basePalette = resolvedPalette ?: rememberResolvedRemotePalette(
        surfaceTheme = surfaceTheme,
        customBackground = customBackground,
        baseColors = baseColors,
    )
    val palette = remember(basePalette, cfg.accentColorHex, surfaceTheme) {
        basePalette.withProfileAccent(cfg.accentColorHex, surfaceTheme)
    }
    val activeGridItems = remember(freeformItems, selectedModel, uiState.allInstalledApps) {
        freeformItems.ifEmpty {
            RemoteGridEngine.itemsForModel(
                model = selectedModel,
                installedApps = uiState.allInstalledApps,
                isGlassStyle = false,
            )
        }
    }
    var topBandHeightPx by remember { mutableIntStateOf(0) }

    CompositionLocalProvider(LocalJaasColors provides palette.extendedColors) {
    MaterialTheme(
        colorScheme = palette.colorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
    ) {
    val colors = JaasTheme.colors
    val accent = JaasTheme.resolveAccent(cfg.accentColorHex, colors.accent)
    val bgColor by animateColorAsState(colors.background, animationSpec = tween(260), label = "classic_bg_anim")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.TopCenter,
    ) {
        val photoFile = remember(palette.customPhotoPath) {
            palette.customPhotoPath?.let { File(it) }?.takeIf { it.exists() }
        }
        if (photoFile != null) {
            RemoteBackgroundPhotoLayer(
                photoFile = photoFile,
                config = customBackground,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (palette.gradientStops.size >= 2) {
            val gradBrush = if (palette.gradientDirection == GradientDirection.DIAGONAL) {
                Brush.linearGradient(
                    colors = palette.gradientStops,
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                )
            } else {
                Brush.verticalGradient(colors = palette.gradientStops)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(gradBrush),
            )
        } else if (customBackground.mode == RemoteBackgroundMode.THEME_DEFAULT &&
            colors.isDark &&
            cfg.backgroundStyle != RemoteBackgroundStyle.AMOLED_BLACK
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = cfg.backgroundStyle.backdropColors())),
            )
        }
        if (palette.overlayScrimColor.alpha > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.overlayScrimColor),
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 460.dp)
                .padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            val compactHeight = maxHeight < 700.dp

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
                        val showLightShadow = !colors.isDark && colors.buttonSurface.alpha >= 0.85f
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .then(
                                    if (showLightShadow) Modifier.shadow(3.dp, CircleShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                                    else Modifier,
                                )
                                .clip(CircleShape)
                                .background(colors.buttonSurface)
                                .border(1.dp, colors.buttonBorder, CircleShape)
                                .testTag("classic_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_remote),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 10.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .then(
                                    if (showLightShadow) Modifier.shadow(3.dp, RoundedCornerShape(24.dp), ambientColor = colors.shadow, spotColor = colors.shadow)
                                    else Modifier,
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.buttonSurface)
                                .border(1.dp, colors.buttonBorder, RoundedCornerShape(24.dp))
                                .combinedClickable(
                                    onClick = onOpenSwitcher,
                                    onLongClick = onOpenLayoutEditor,
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("classic_device_dropdown"),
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
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    if (isFreeformEditMode) onFinishFreeformEdit() else onEnterFreeformEdit()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(
                                        if (showLightShadow) Modifier.shadow(3.dp, CircleShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                                        else Modifier,
                                    )
                                    .clip(CircleShape)
                                    .background(if (isFreeformEditMode) accent.copy(alpha = 0.22f) else colors.buttonSurface)
                                    .border(1.dp, if (isFreeformEditMode) accent else colors.buttonBorder, CircleShape)
                                    .testTag("classic_customize_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = if (isFreeformEditMode) "Finish customizing remote" else "Customize remote layout",
                                    tint = if (isFreeformEditMode) accent else colors.textPrimary,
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
                                    .then(
                                        if (showLightShadow) Modifier.shadow(3.dp, CircleShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                                        else Modifier,
                                    )
                                    .clip(CircleShape)
                                    .background(if (pressed) colors.error.copy(alpha = 0.18f) else colors.buttonSurface)
                                    .border(
                                        1.dp,
                                        if (pressed) colors.error.copy(alpha = 0.7f) else colors.buttonBorder,
                                        CircleShape,
                                    ),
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
                    }

                    Spacer(Modifier.height(if (compactHeight) 6.dp else 8.dp))

                    // Top band reserves the exact View-mode height so toggling Edit Mode creates ZERO vertical jump.
                    if (isFreeformEditMode) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (topBandHeightPx > 0) {
                                        Modifier.height(with(density) { topBandHeightPx.toDp() })
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            FreeformEditToolbar(
                                snapEnabled = freeformSnapEnabled,
                                onDone = onFinishFreeformEdit,
                                onAdd = onOpenAddCanvasSheet,
                                onToggleSnap = onToggleFreeformSnap,
                                onOpenModels = onOpenModelsSheet,
                                onReset = onResetFreeformLayout,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { if (it.height > 0) topBandHeightPx = it.height },
                        ) {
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
                                showMediaTab = uiState.settings.showMediaTab,
                                showNumpadTab = uiState.settings.showNumpadTab,
                            )
                        }
                    }

                    Spacer(Modifier.height(if (compactHeight) 6.dp else 8.dp))
                }

                // ACTIVE MODE BODY (Unified 4-column grid in both View & Edit modes: zero jump!)
                Crossfade(
                    targetState = uiState.activeMode,
                    animationSpec = tween(200),
                    label = "classic_mode_crossfade",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { mode ->
                    when (mode) {
                        RemoteMode.REMOTE -> AnimatedContent(
                            targetState = selectedModel,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                            label = "classic_model_transition",
                            modifier = Modifier.fillMaxSize(),
                        ) { animModel ->
                            FreeformRemoteCanvas(
                                items = if (animModel == selectedModel) activeGridItems
                                else RemoteGridEngine.itemsForModel(animModel, uiState.allInstalledApps, isGlassStyle = false),
                                isEditMode = isFreeformEditMode,
                                snapEnabled = freeformSnapEnabled,
                                surfaceTheme = surfaceTheme,
                                selectedModel = animModel,
                                onSelectModel = onSelectRemoteModel,
                                onSelectTheme = onSelectRemoteTheme,
                                installedApps = uiState.allInstalledApps,
                                savedMacros = uiState.activeInputProfile.customButtons.filter { it.isMacro },
                                onItemsChange = onFreeformItemsChange,
                                onExecuteItem = onExecuteCanvasItem,
                                onCommand = onCommand,
                                showAddSheet = showAddCanvasSheet,
                                onDismissAddSheet = onDismissAddCanvasSheet,
                                dPadStyle = uiState.settings.dPadStyle,
                                quadCornerButtons = uiState.settings.quadCornerButtons,
                                onSelectDPadStyle = onSelectDPadStyle,
                                onUpdateQuadCornerButtons = onUpdateQuadCornerButtons,
                                gridSpacing = gridSpacing,
                                customBackground = customBackground,
                                onGridSpacingChange = onGridSpacingChange,
                                onCustomBackgroundChange = onCustomBackgroundChange,
                                onClearCustomBackground = onClearCustomBackground,
                                onExecuteAction = onExecuteAction,
                                showModelsSheet = showModelsSheet,
                                onDismissModelsSheet = onDismissModelsSheet,
                                customization = cfg,
                                uiStyle = UiStyle.CLASSIC,
                                customButtons = uiState.customButtons,
                                onCustomButtonAction = onCustomButtonAction,
                                surfaceStyle = surfaceStyle,
                            )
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
                            onConnectBluetooth = onConnectBluetooth,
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
            }
        }
    }
    }
    }
}
