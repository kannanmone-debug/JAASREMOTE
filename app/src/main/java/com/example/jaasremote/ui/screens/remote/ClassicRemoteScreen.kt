package com.example.jaasremote.ui.screens.remote

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.jaasremote.domain.model.BarPlacement
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.EditorPanelDockPosition
import com.example.jaasremote.domain.model.GradientDirection
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.ModeTabBarConfig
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
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.CompactRemoteStatusBar
import com.example.jaasremote.ui.components.FreeformEditToolbar
import com.example.jaasremote.ui.components.jaasSpringPress
import com.example.jaasremote.ui.components.FreeformRemoteCanvas
import com.example.jaasremote.ui.components.ModeSelectorBar
import com.example.jaasremote.ui.components.RemoteBackgroundPhotoLayer
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.components.SplitModeTabsStrip
import com.example.jaasremote.ui.components.extractSplitModeItemsForDisplay
import com.example.jaasremote.ui.components.findTopHoistableSplitModeItems
import com.example.jaasremote.ui.screens.modes.CustomButtonGesture
import com.example.jaasremote.ui.screens.modes.KeyboardStudioPanel
import com.example.jaasremote.ui.screens.modes.MediaControlsPanel
import com.example.jaasremote.ui.screens.modes.MouseStudioPanel
import com.example.jaasremote.ui.screens.modes.NumberPadPanel
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.LocalJaasButtonFinish
import com.example.ui.theme.LocalJaasColors
import com.example.ui.theme.LocalJaasSurfaceParams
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
    onOpenBluetoothSettings: () -> Unit = onOpenSettings,
    onOpenThemes: () -> Unit = onOpenSettings,
    onOpenSetup: () -> Unit,
    onRetry: () -> Unit,
    onConnectBluetooth: () -> Unit = onOpenBluetoothSettings,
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
    transportBarConfig: TransportBarConfig = uiState.settings.transportBarConfig,
    modeTabBarConfig: ModeTabBarConfig = uiState.settings.modeTabBarConfig,
    onTransportBarConfigChange: (TransportBarConfig) -> Unit = {},
    onModeTabBarConfigChange: (ModeTabBarConfig) -> Unit = {},
    onToggleMediaTab: (Boolean) -> Unit = {},
    onToggleNumpadTab: (Boolean) -> Unit = {},
    onResetBars: () -> Unit = {},
    editorPanelDockPosition: EditorPanelDockPosition = uiState.settings.editorPanelDockPosition,
    onEditorPanelDockPositionChange: (EditorPanelDockPosition) -> Unit = {},
    editInspectorSplitFraction: Float = uiState.settings.editInspectorSplitFraction,
    onEditInspectorSplitFractionChange: (Float) -> Unit = {},
    editInspectorOnStart: Boolean = uiState.settings.editInspectorOnStart,
    onEditInspectorOnStartChange: (Boolean) -> Unit = {},
    editInspectorVerticalMode: Boolean? = uiState.settings.editInspectorVerticalMode,
    onEditInspectorVerticalModeChange: (Boolean?) -> Unit = {},
    canvasLayoutMode: CanvasLayoutMode = uiState.settings.canvasLayoutMode,
    onCanvasLayoutModeChange: (CanvasLayoutMode) -> Unit = {},
    onFreeformItemsChange: (List<RemoteCanvasItem>) -> Unit = {},
    canUndoFreeformEdit: Boolean = false,
    canRedoFreeformEdit: Boolean = false,
    onUndoFreeformEdit: () -> Unit = {},
    onRedoFreeformEdit: () -> Unit = {},
    onLiveFreeformItemsChange: (List<RemoteCanvasItem>) -> Unit = onFreeformItemsChange,
    onFreeformResizeStart: () -> Unit = {},
    onFreeformResizeEnd: () -> Unit = {},
    onFreeformResizeCancel: () -> Unit = {},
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
    var headerRowHeightPx by remember { mutableIntStateOf(0) }
    var requestedBarEditTarget by remember(isFreeformEditMode) { mutableStateOf<String?>(null) }
    var requestedBarEditNonce by remember(isFreeformEditMode) { mutableIntStateOf(0) }
    var selectedBarTarget by remember(isFreeformEditMode) { mutableStateOf<String?>(null) }

    val totalGridRows = remember(activeGridItems) {
        (activeGridItems.filterNot { it.isHidden }.maxOfOrNull { it.row + it.rowSpan } ?: 1).coerceAtLeast(1)
    }
    val latestTransportBarConfig by rememberUpdatedState(transportBarConfig)
    val latestModeTabBarConfig by rememberUpdatedState(modeTabBarConfig)
    val latestTotalGridRows by rememberUpdatedState(totalGridRows)
    val dragStepPx = with(density) { 40.dp.toPx() }

    val renderTransportBar: @Composable (Boolean, () -> Unit, Modifier) -> Unit = { selected, onEditTap, barMod ->
        val dragMod = if (isFreeformEditMode) {
            Modifier.pointerInput(isFreeformEditMode, dragStepPx) {
                var accumDy = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumDy = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accumDy += dragAmount
                        val cur = latestTransportBarConfig
                        val maxRow = latestTotalGridRows
                        if (accumDy >= dragStepPx) {
                            accumDy -= dragStepPx
                            val next = when (cur.placement) {
                                BarPlacement.TOP -> cur.copy(placement = BarPlacement.MIDDLE, middleRowIndex = 0)
                                BarPlacement.MIDDLE -> if (cur.middleRowIndex < maxRow) {
                                    cur.copy(middleRowIndex = cur.middleRowIndex + 1)
                                } else {
                                    cur.copy(placement = BarPlacement.BOTTOM)
                                }
                                BarPlacement.BOTTOM -> cur
                            }
                            if (next != cur) onTransportBarConfigChange(next)
                        } else if (accumDy <= -dragStepPx) {
                            accumDy += dragStepPx
                            val next = when (cur.placement) {
                                BarPlacement.BOTTOM -> cur.copy(placement = BarPlacement.MIDDLE, middleRowIndex = maxRow)
                                BarPlacement.MIDDLE -> if (cur.middleRowIndex > 0) {
                                    cur.copy(middleRowIndex = cur.middleRowIndex - 1)
                                } else {
                                    cur.copy(placement = BarPlacement.TOP)
                                }
                                BarPlacement.TOP -> cur
                            }
                            if (next != cur) onTransportBarConfigChange(next)
                        }
                    },
                )
            }
        } else {
            Modifier
        }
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
            onOpenBluetoothSettings = onOpenBluetoothSettings,
            config = transportBarConfig,
            isEditMode = isFreeformEditMode,
            isSelected = selected,
            onEditTap = onEditTap,
            modifier = barMod.then(dragMod),
        )
    }

    val renderModeBar: @Composable (Boolean, () -> Unit, Modifier) -> Unit = { selected, onEditTap, barMod ->
        val dragMod = if (isFreeformEditMode) {
            Modifier.pointerInput(isFreeformEditMode, dragStepPx) {
                var accumDy = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumDy = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accumDy += dragAmount
                        val cur = latestModeTabBarConfig
                        val maxRow = latestTotalGridRows
                        if (accumDy >= dragStepPx) {
                            accumDy -= dragStepPx
                            val next = when (cur.placement) {
                                BarPlacement.TOP -> cur.copy(placement = BarPlacement.MIDDLE, middleRowIndex = 0)
                                BarPlacement.MIDDLE -> if (cur.middleRowIndex < maxRow) {
                                    cur.copy(middleRowIndex = cur.middleRowIndex + 1)
                                } else {
                                    cur.copy(placement = BarPlacement.BOTTOM)
                                }
                                BarPlacement.BOTTOM -> cur
                            }
                            if (next != cur) onModeTabBarConfigChange(next)
                        } else if (accumDy <= -dragStepPx) {
                            accumDy += dragStepPx
                            val next = when (cur.placement) {
                                BarPlacement.BOTTOM -> cur.copy(placement = BarPlacement.MIDDLE, middleRowIndex = maxRow)
                                BarPlacement.MIDDLE -> if (cur.middleRowIndex > 0) {
                                    cur.copy(middleRowIndex = cur.middleRowIndex - 1)
                                } else {
                                    cur.copy(placement = BarPlacement.TOP)
                                }
                                BarPlacement.TOP -> cur
                            }
                            if (next != cur) onModeTabBarConfigChange(next)
                        }
                    },
                )
            }
        } else {
            Modifier
        }
        ModeSelectorBar(
            activeMode = uiState.activeMode,
            surfaceStyle = surfaceStyle,
            vibrationEnabled = vibration,
            onSelectMode = onSelectMode,
            showMediaTab = uiState.settings.showMediaTab,
            showNumpadTab = uiState.settings.showNumpadTab,
            config = modeTabBarConfig,
            isEditMode = isFreeformEditMode,
            isSelected = selected,
            onEditTap = onEditTap,
            modifier = barMod.then(dragMod),
        )
    }

    val handleSplitBarAction: (String) -> Unit = { action ->
        when (action) {
            RemoteGridEngine.BAR_TRANSPORT_BT -> onSelectTransport(RemoteTransport.BLUETOOTH)
            RemoteGridEngine.BAR_TRANSPORT_WIFI -> onSelectTransport(RemoteTransport.WIFI)
            RemoteGridEngine.BAR_TRANSPORT_STATUS -> {
                if (uiState.activeTransport == RemoteTransport.BLUETOOTH) {
                    val bt = uiState.bluetoothState
                    val canConnect = bt.hasPermissions &&
                        bt.isBluetoothEnabled &&
                        bt.supportsHidApi &&
                        (!bt.lastHostAddress.isNullOrBlank() || bt.pairedHosts.isNotEmpty())
                    when {
                        bt.isConnected -> onOpenBluetoothSettings()
                        canConnect -> onRetry()
                        else -> onOpenBluetoothSettings()
                    }
                } else {
                    when {
                        uiState.selectedDevice == null -> onOpenSetup()
                        uiState.connectionState is ConnectionState.PairingRequired -> onOpenPairing()
                        uiState.connectionState is ConnectionState.Connected -> onOpenSetup()
                        else -> onRetry()
                    }
                }
            }
            RemoteGridEngine.BAR_MODE_REMOTE -> onSelectMode(RemoteMode.REMOTE)
            RemoteGridEngine.BAR_MODE_KEYS -> onSelectMode(RemoteMode.KEYBOARD)
            RemoteGridEngine.BAR_MODE_TOUCH -> onSelectMode(RemoteMode.TOUCHPAD)
            RemoteGridEngine.BAR_MODE_MEDIA -> onSelectMode(RemoteMode.MEDIA)
            RemoteGridEngine.BAR_MODE_NUMPAD -> onSelectMode(RemoteMode.NUMPAD)
        }
    }

    CompositionLocalProvider(
        LocalJaasColors provides palette.extendedColors,
        LocalJaasButtonFinish provides palette.buttonFinish,
        LocalJaasSurfaceParams provides palette.surfaceParams,
    ) {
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
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            val compactHeight = maxHeight < 700.dp

            val hoistedSplitModeItems = remember(activeGridItems, modeTabBarConfig, canvasLayoutMode, isFreeformEditMode) {
                findTopHoistableSplitModeItems(
                    items = activeGridItems,
                    modeTabBarConfig = modeTabBarConfig,
                    canvasLayoutMode = canvasLayoutMode,
                    isEditMode = isFreeformEditMode,
                )
            }
            val nonRemoteSplitModeItems = remember(
                activeGridItems,
                modeTabBarConfig,
                uiState.settings.showMediaTab,
                uiState.settings.showNumpadTab,
            ) {
                extractSplitModeItemsForDisplay(
                    items = activeGridItems,
                    modeTabBarConfig = modeTabBarConfig,
                    showMediaTab = uiState.settings.showMediaTab,
                    showNumpadTab = uiState.settings.showNumpadTab,
                    isGlassStyle = false,
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // TOP BAR + MOVABLE TOP-PLACED BARS (exact height preserved in Edit Mode: zero vertical jump)
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isFreeformEditMode) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (headerRowHeightPx > 0) {
                                        Modifier.height(with(density) { headerRowHeightPx.toDp() })
                                    } else {
                                        Modifier.height(48.dp)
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
                                canUndo = canUndoFreeformEdit,
                                canRedo = canRedoFreeformEdit,
                                onUndo = onUndoFreeformEdit,
                                onRedo = onRedoFreeformEdit,
                                vibrationEnabled = vibration,
                                hapticIntensity = uiState.settings.hapticIntensity,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .onSizeChanged { if (it.height > 0) headerRowHeightPx = it.height },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val isPlainFlatTheme = JaasTheme.isPlainFlat
                            val showLightShadow = !colors.isDark && !isPlainFlatTheme && colors.buttonSurface.alpha >= 0.85f
                            val headerBorderColor = if (!colors.isDark && !isPlainFlatTheme) Color.White.copy(alpha = 0.92f) else colors.buttonBorder
                            Text(
                                text = "JAAS",
                                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (!colors.isDark) Color(0xFF1A2623) else colors.textPrimary,
                                letterSpacing = (-0.5).sp,
                                maxLines = 1,
                                modifier = Modifier.testTag("jaas_wordmark"),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .widthIn(max = 164.dp)
                                        .jaasSpringPress()
                                        .defaultMinSize(minHeight = 40.dp)
                                        .then(
                                            if (showLightShadow) Modifier.shadow(3.dp, RoundedCornerShape(24.dp), ambientColor = colors.shadow, spotColor = colors.shadow)
                                            else Modifier,
                                        )
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(colors.buttonSurface)
                                        .border(1.dp, headerBorderColor, RoundedCornerShape(24.dp))
                                        .combinedClickable(
                                            onClick = onOpenSwitcher,
                                            onLongClick = onEnterFreeformEdit,
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                        .testTag("classic_device_dropdown"),
                                ) {
                                    Text(
                                        text = deviceTitle.uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.cd_select_device),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .jaasSpringPress()
                                        .testTag("classic_close_button"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .then(
                                                if (showLightShadow) Modifier.shadow(3.dp, CircleShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                                                else Modifier,
                                            )
                                            .clip(CircleShape)
                                            .background(colors.buttonSurface)
                                            .border(1.dp, headerBorderColor, CircleShape),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = stringResource(R.string.cd_close_remote),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                if (cfg.isVisible(BuiltInButtonId.POWER)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (!colors.isDark && !isPlainFlatTheme) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .background(
                                                        Brush.radialGradient(
                                                            colors = listOf(Color(0x40FF6B6B), Color.Transparent),
                                                        ),
                                                        shape = CircleShape,
                                                    ),
                                            )
                                        }
                                        RemoteTouchSurface(
                                            contentDescription = stringResource(R.string.cd_power),
                                            vibrationEnabled = vibration,
                                            supportsLongPress = true,
                                            onTap = { onCommand(RemoteCommand.POWER, KeyAction.TAP) },
                                            onLongPressStart = { onCommand(RemoteCommand.POWER, KeyAction.LONG_PRESS_START) },
                                            onLongPressEnd = { onCommand(RemoteCommand.POWER, KeyAction.LONG_PRESS_END) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .jaasSpringPress()
                                                .clip(CircleShape)
                                                .testTag("classic_power_button"),
                                        ) { pressed ->
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .then(
                                                        if (showLightShadow) Modifier.shadow(3.dp, CircleShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                                                        else Modifier,
                                                    )
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            !colors.isDark -> Color(0xFFFFE5E5)
                                                            pressed -> colors.error.copy(alpha = 0.18f)
                                                            else -> colors.buttonSurface
                                                        },
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (pressed) colors.error.copy(alpha = 0.7f) else headerBorderColor,
                                                        CircleShape,
                                                    ),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                                    contentDescription = null,
                                                    tint = if (!colors.isDark) Color(0xFFD93838) else colors.error,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val showSplitModeStrip = modeTabBarConfig.isSplit && !isFreeformEditMode &&
                        (hoistedSplitModeItems.isNotEmpty() || uiState.activeMode != RemoteMode.REMOTE) &&
                        nonRemoteSplitModeItems.isNotEmpty()
                    val showTopTransport = !transportBarConfig.isSplit &&
                        transportBarConfig.placement == BarPlacement.TOP &&
                        (transportBarConfig.visible || isFreeformEditMode)
                    val showTopMode = !modeTabBarConfig.isSplit && (
                        (modeTabBarConfig.placement == BarPlacement.TOP &&
                            (modeTabBarConfig.visible || isFreeformEditMode)) ||
                        (uiState.activeMode != RemoteMode.REMOTE &&
                            modeTabBarConfig.placement == BarPlacement.MIDDLE)
                    )

                    val moveTopBarsIntoCanvas = uiState.activeMode == RemoteMode.REMOTE && isFreeformEditMode
                    val uniformBarGapDp = RemoteGridEngine.effectiveGridGapDp(gridSpacing, cfg).dp

                    if (!moveTopBarsIntoCanvas) {
                        if (showTopTransport) {
                            Spacer(Modifier.height(uniformBarGapDp))
                            renderTransportBar(
                                isFreeformEditMode && selectedBarTarget == "TRANSPORT",
                                {
                                    selectedBarTarget = "TRANSPORT"
                                    requestedBarEditTarget = "TRANSPORT"
                                    requestedBarEditNonce++
                                },
                                Modifier.fillMaxWidth(),
                            )
                        }

                        if (showSplitModeStrip) {
                            Spacer(Modifier.height(uniformBarGapDp))
                            SplitModeTabsStrip(
                                items = if (hoistedSplitModeItems.isNotEmpty()) hoistedSplitModeItems else nonRemoteSplitModeItems,
                                activeMode = uiState.activeMode,
                                customization = cfg,
                                uiStyle = UiStyle.CLASSIC,
                                gridSpacing = gridSpacing,
                                vibrationEnabled = vibration,
                                hapticIntensity = uiState.settings.hapticIntensity,
                                onSelectMode = onSelectMode,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else if (showTopMode) {
                            Spacer(Modifier.height(uniformBarGapDp))
                            renderModeBar(
                                isFreeformEditMode && selectedBarTarget == "MODE",
                                {
                                    selectedBarTarget = "MODE"
                                    requestedBarEditTarget = "MODE"
                                    requestedBarEditNonce++
                                },
                                Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Spacer(Modifier.height(uniformBarGapDp))
                }

                // ACTIVE MODE BODY (Unified 4-column grid in both View & Edit modes: zero jump!)
                AnimatedContent(
                    targetState = uiState.activeMode,
                    transitionSpec = {
                        val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { dir * it / 14 }) togetherWith
                            (fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { -dir * it / 18 })
                    },
                    label = "classic_mode_transition",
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
                                transportBarConfig = transportBarConfig,
                                modeTabBarConfig = modeTabBarConfig,
                                showMediaTab = uiState.settings.showMediaTab,
                                showNumpadTab = uiState.settings.showNumpadTab,
                                onTransportBarConfigChange = onTransportBarConfigChange,
                                onModeTabBarConfigChange = onModeTabBarConfigChange,
                                onToggleMediaTab = onToggleMediaTab,
                                onToggleNumpadTab = onToggleNumpadTab,
                                onResetBars = onResetBars,
                                requestedBarEditTarget = requestedBarEditTarget,
                                requestedBarEditNonce = requestedBarEditNonce,
                                onSelectedBarTargetChange = { selectedBarTarget = it },
                                transportBarContent = renderTransportBar,
                                modeBarContent = renderModeBar,
                                topBarsContent = if (isFreeformEditMode) {
                                    {
                                        val topTransportVisible = !transportBarConfig.isSplit &&
                                            transportBarConfig.placement == BarPlacement.TOP &&
                                            (transportBarConfig.visible || isFreeformEditMode)
                                        val topModeVisible = !modeTabBarConfig.isSplit &&
                                            modeTabBarConfig.placement == BarPlacement.TOP &&
                                            (modeTabBarConfig.visible || isFreeformEditMode)
                                        val uniformTopBarGapDp = RemoteGridEngine.effectiveGridGapDp(gridSpacing, cfg).dp
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 2.dp, vertical = 0.dp),
                                            verticalArrangement = Arrangement.spacedBy(uniformTopBarGapDp),
                                        ) {
                                            if (topTransportVisible) {
                                                renderTransportBar(
                                                    selectedBarTarget == "TRANSPORT",
                                                    {
                                                        selectedBarTarget = "TRANSPORT"
                                                        requestedBarEditTarget = "TRANSPORT"
                                                        requestedBarEditNonce++
                                                    },
                                                    Modifier.fillMaxWidth(),
                                                )
                                            }
                                            if (topModeVisible) {
                                                renderModeBar(
                                                    selectedBarTarget == "MODE",
                                                    {
                                                        selectedBarTarget = "MODE"
                                                        requestedBarEditTarget = "MODE"
                                                        requestedBarEditNonce++
                                                    },
                                                    Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    null
                                },
                                activeTransport = uiState.activeTransport,
                                activeMode = uiState.activeMode,
                                connectionState = uiState.connectionState,
                                bluetoothState = uiState.bluetoothState,
                                vibrationEnabled = vibration,
                                hapticIntensity = uiState.settings.hapticIntensity,
                                onMouseMove = onMouseMove,
                                hasSavedDevice = uiState.selectedDevice != null,
                                isWifiOnline = uiState.isWifiOnline,
                                onSplitBarAction = handleSplitBarAction,
                                editorPanelDockPosition = editorPanelDockPosition,
                                onEditorPanelDockPositionChange = onEditorPanelDockPositionChange,
                                editInspectorSplitFraction = editInspectorSplitFraction,
                                onEditInspectorSplitFractionChange = onEditInspectorSplitFractionChange,
                                editInspectorOnStart = editInspectorOnStart,
                                onEditInspectorOnStartChange = onEditInspectorOnStartChange,
                                editInspectorVerticalMode = editInspectorVerticalMode,
                                onEditInspectorVerticalModeChange = onEditInspectorVerticalModeChange,
                                canvasLayoutMode = canvasLayoutMode,
                                onCanvasLayoutModeChange = onCanvasLayoutModeChange,
                                onEnterEditMode = onEnterFreeformEdit,
                                onOpenThemes = onOpenThemes,
                                onLiveItemsChange = onLiveFreeformItemsChange,
                                onResizeStart = onFreeformResizeStart,
                                onResizeEnd = onFreeformResizeEnd,
                                onResizeCancel = onFreeformResizeCancel,
                                hiddenItemIds = if (animModel == selectedModel && !isFreeformEditMode) {
                                    hoistedSplitModeItems.mapTo(mutableSetOf()) { it.id }
                                } else {
                                    emptySet()
                                },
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
                            onOpenBluetoothSettings = onOpenBluetoothSettings,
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

                // Keep bottom-placed bars accessible when viewing non-Remote tabs (Keys/Touch/Media/123)
                if (uiState.activeMode != RemoteMode.REMOTE) {
                    val uniformBottomBarGapDp = RemoteGridEngine.effectiveGridGapDp(gridSpacing, cfg).dp
                    if (transportBarConfig.placement == BarPlacement.BOTTOM && transportBarConfig.visible) {
                        Spacer(Modifier.height(uniformBottomBarGapDp))
                        renderTransportBar(false, {}, Modifier.fillMaxWidth())
                    }
                    if (!modeTabBarConfig.isSplit && modeTabBarConfig.placement == BarPlacement.BOTTOM && modeTabBarConfig.visible) {
                        Spacer(Modifier.height(uniformBottomBarGapDp))
                        renderModeBar(false, {}, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
    }
    }
}
