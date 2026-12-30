package com.example.jaasremote.ui.screens.remote

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
import com.example.jaasremote.ui.components.FreeformRemoteCanvas
import com.example.jaasremote.ui.components.GlassLensContainer
import com.example.jaasremote.ui.components.ModeSelectorBar
import com.example.jaasremote.ui.components.RemoteBackgroundPhotoLayer
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.components.SplitModeTabsStrip
import com.example.jaasremote.ui.components.extractSplitModeItemsForDisplay
import com.example.jaasremote.ui.components.findTopHoistableSplitModeItems
import com.example.jaasremote.ui.components.jaasSpringPress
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
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File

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
    glassAlpha: Float = 0.34f,
    modifier: Modifier = Modifier,
) {
    val baseColors = JaasTheme.colors
    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    val supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val vibration = uiState.settings.vibrationEnabled
    val deviceTitle = uiState.selectedDevice?.name ?: stringResource(R.string.status_no_tv)
    val cfg = uiState.activeProfile.customization.sanitized()
    val selectedModel = uiState.settings.remoteScreenModel
    val surfaceTheme = uiState.settings.remoteSurfaceTheme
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
                isGlassStyle = true,
            )
        }
    }
    val resolvedAlpha = if (customBackground.mode != RemoteBackgroundMode.THEME_DEFAULT) {
        customBackground.buttonGlassOpacity.coerceIn(0.20f, 1.0f)
    } else {
        cfg.buttonTransparency.coerceIn(0.15f, 0.90f)
    }
    val resolvedBlur = cfg.glassBlurDp.coerceIn(8, 36)
    val resolvedGlow = cfg.glowIntensity.coerceIn(0f, 1f)
    val surfaceStyle = remember(hazeState, supportsHardwareBlur, resolvedAlpha, resolvedBlur, resolvedGlow) {
        RemoteSurfaceStyle(
            isGlass = true,
            hazeState = hazeState,
            supportsHardwareBlur = supportsHardwareBlur,
            glassAlpha = resolvedAlpha,
            blurRadiusDp = resolvedBlur,
            glowIntensity = resolvedGlow,
        )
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
    val glass = JaasTheme.glass
    val isDark = colors.isDark
    val resolvedAccent = JaasTheme.resolveAccent(cfg.accentColorHex, colors.accent)
    val bgBase by animateColorAsState(colors.background, animationSpec = tween(260), label = "glass_bg_anim")

    val driftTransition = rememberInfiniteTransition(label = "glass_ambient_drift")
    val drift by driftTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glass_drift_progress",
    )

    val previewPainter = if (LocalInspectionMode.current && isDark) {
        painterResource(R.drawable.img_liquid_glass_bg)
    } else null

    val photoFile = remember(palette.customPhotoPath) {
        palette.customPhotoPath?.let { File(it) }?.takeIf { it.exists() }
    }

    Box(modifier = modifier.fillMaxSize().background(bgBase)) {
        // BACKGROUND SOURCE CAPTURED BY HAZE
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState),
        ) {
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
            } else if (isDark && cfg.backgroundStyle == RemoteBackgroundStyle.AURORA_GLASS &&
                surfaceTheme == RemoteSurfaceTheme.MIDNIGHT_OLED &&
                customBackground.mode == RemoteBackgroundMode.THEME_DEFAULT
            ) {
                AsyncImage(
                    model = R.drawable.img_liquid_glass_bg,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (isDark && customBackground.mode == RemoteBackgroundMode.THEME_DEFAULT &&
                surfaceTheme == RemoteSurfaceTheme.MIDNIGHT_OLED &&
                cfg.backgroundStyle != RemoteBackgroundStyle.AMOLED_BLACK
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(colors = cfg.backgroundStyle.backdropColors())),
                )
            } else if (!isDark) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.surface,
                                    bgBase,
                                    colors.buttonBorder.copy(alpha = 0.25f),
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                            ),
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    bgBase,
                                    colors.surface,
                                    bgBase,
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                            ),
                        ),
                )
            }
            if (palette.overlayScrimColor.alpha > 0.001f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.overlayScrimColor),
                )
            }
            if (photoFile == null) {
                // Organic layered radial-gradient orbs derived dynamically from the active theme accent
                // so translucent Liquid Glass 26 buttons visibly refract soft color behind them.
                val lightPrimaryOrb = Color(
                    red = (resolvedAccent.red * 0.55f + 0.45f).coerceIn(0f, 1f),
                    green = (resolvedAccent.green * 0.55f + 0.45f).coerceIn(0f, 1f),
                    blue = (resolvedAccent.blue * 0.55f + 0.45f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
                val lightSecondaryOrb = Color(
                    red = (resolvedAccent.blue * 0.48f + 0.52f).coerceIn(0f, 1f),
                    green = (resolvedAccent.red * 0.36f + 0.62f).coerceIn(0f, 1f),
                    blue = (resolvedAccent.green * 0.44f + 0.56f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
                val lightWarmOrb = Color(
                    red = (resolvedAccent.green * 0.42f + 0.58f).coerceIn(0f, 1f),
                    green = (resolvedAccent.blue * 0.46f + 0.54f).coerceIn(0f, 1f),
                    blue = (resolvedAccent.red * 0.40f + 0.60f).coerceIn(0f, 1f),
                    alpha = 1f,
                )
                val driftAmpPx = with(density) { 18.dp.toPx() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val orbOneCenter = Offset(
                        x = size.width * 0.24f + driftAmpPx * drift,
                        y = size.height * 0.22f + driftAmpPx * 0.7f * drift,
                    )
                    val orbTwoCenter = Offset(
                        x = size.width * 0.80f - driftAmpPx * drift,
                        y = size.height * 0.56f - driftAmpPx * 0.6f * drift,
                    )
                    val orbThreeCenter = Offset(
                        x = size.width * 0.44f - driftAmpPx * 0.8f * drift,
                        y = size.height * 0.84f + driftAmpPx * 0.4f * drift,
                    )
                    val orbFourCenter = Offset(
                        x = size.width * 0.74f - driftAmpPx * 0.5f * drift,
                        y = size.height * 0.18f + driftAmpPx * 0.5f * drift,
                    )
                    val glowFactor = (0.55f + 0.45f * resolvedGlow).coerceIn(0.45f, 1.15f)
                    val bgBlur = customBackground.bgBlurPercent.coerceIn(0f, 1f)
                    val orbSpread = 1f + bgBlur * 0.55f
                    val orbSoften = 1f - bgBlur * 0.30f
                    if (isDark) {
                        val glowAlphaA = (0.30f * glowFactor * orbSoften).coerceIn(0f, 0.48f)
                        val glowAlphaB = (0.28f * glowFactor * orbSoften).coerceIn(0f, 0.46f)
                        val glowAlphaC = (0.24f * glowFactor * orbSoften).coerceIn(0f, 0.42f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(resolvedAccent.copy(alpha = glowAlphaA), Color.Transparent),
                                center = orbOneCenter,
                                radius = size.minDimension * 0.78f * orbSpread,
                            ),
                            center = orbOneCenter,
                            radius = size.minDimension * 0.78f * orbSpread,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.ambientB.copy(alpha = glowAlphaB), Color.Transparent),
                                center = orbTwoCenter,
                                radius = size.minDimension * 0.84f * orbSpread,
                            ),
                            center = orbTwoCenter,
                            radius = size.minDimension * 0.84f * orbSpread,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glass.ambientC.copy(alpha = glowAlphaC), Color.Transparent),
                                center = orbThreeCenter,
                                radius = size.minDimension * 0.70f * orbSpread,
                            ),
                            center = orbThreeCenter,
                            radius = size.minDimension * 0.70f * orbSpread,
                        )
                    } else {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(lightPrimaryOrb.copy(alpha = 0.56f * orbSoften), Color.Transparent),
                                center = orbOneCenter,
                                radius = size.minDimension * 0.78f * orbSpread,
                            ),
                            center = orbOneCenter,
                            radius = size.minDimension * 0.78f * orbSpread,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(lightSecondaryOrb.copy(alpha = 0.48f * orbSoften), Color.Transparent),
                                center = orbTwoCenter,
                                radius = size.minDimension * 0.84f * orbSpread,
                            ),
                            center = orbTwoCenter,
                            radius = size.minDimension * 0.84f * orbSpread,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(lightPrimaryOrb.copy(alpha = 0.44f * orbSoften), Color.Transparent),
                                center = orbThreeCenter,
                                radius = size.minDimension * 0.72f * orbSpread,
                            ),
                            center = orbThreeCenter,
                            radius = size.minDimension * 0.72f * orbSpread,
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(lightWarmOrb.copy(alpha = 0.36f * orbSoften), Color.Transparent),
                                center = orbFourCenter,
                                radius = size.minDimension * 0.58f * orbSpread,
                            ),
                            center = orbFourCenter,
                            radius = size.minDimension * 0.58f * orbSpread,
                        )
                    }
                }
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
                        isGlassStyle = true,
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
                                Text(
                                    text = "JAAS",
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary,
                                    letterSpacing = (-0.5).sp,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("jaas_wordmark"),
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    GlassLensContainer(
                                        hazeState = hazeState,
                                        supportsHardwareBlur = supportsHardwareBlur,
                                        shape = RoundedCornerShape(24.dp),
                                        alpha = resolvedAlpha,
                                        blurRadius = resolvedBlur.dp,
                                        glowIntensity = resolvedGlow,
                                        accentColor = resolvedAccent,
                                        modifier = Modifier
                                            .widthIn(max = 164.dp)
                                            .jaasSpringPress(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .combinedClickable(
                                                    onClick = onOpenSwitcher,
                                                    onLongClick = onEnterFreeformEdit,
                                                )
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                                .testTag("glass_device_dropdown"),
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
                                    }

                                    GlassLensContainer(
                                        hazeState = hazeState,
                                        supportsHardwareBlur = supportsHardwareBlur,
                                        shape = CircleShape,
                                        alpha = resolvedAlpha,
                                        blurRadius = resolvedBlur.dp,
                                        glowIntensity = resolvedGlow,
                                        accentColor = resolvedAccent,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .jaasSpringPress(),
                                    ) {
                                        IconButton(
                                            onClick = onOpenSettings,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("glass_close_button"),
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
                                        val powerTint = colors.error
                                        Box(contentAlignment = Alignment.Center) {
                                            if (!isDark && !JaasTheme.isPlainFlat) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .background(
                                                            Brush.radialGradient(
                                                                colors = listOf(powerTint.copy(alpha = 0.24f), Color.Transparent),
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
                                                    .testTag("glass_power_button"),
                                            ) { pressed ->
                                                GlassLensContainer(
                                                    hazeState = hazeState,
                                                    supportsHardwareBlur = supportsHardwareBlur,
                                                    shape = CircleShape,
                                                    alpha = resolvedAlpha,
                                                    blurRadius = resolvedBlur.dp,
                                                    glowIntensity = resolvedGlow,
                                                    pressed = pressed,
                                                    accentColor = powerTint,
                                                    tintOverride = when {
                                                        !isDark && pressed -> powerTint.copy(alpha = 0.26f)
                                                        !isDark -> powerTint.copy(alpha = 0.14f)
                                                        pressed -> powerTint.copy(alpha = 0.28f)
                                                        else -> powerTint.copy(alpha = 0.16f)
                                                    },
                                                    borderOverride = if (pressed) {
                                                        powerTint.copy(alpha = 0.85f)
                                                    } else if (!isDark) {
                                                        Color.White.copy(alpha = 0.92f)
                                                    } else {
                                                        powerTint.copy(alpha = 0.45f)
                                                    },
                                                    modifier = Modifier.size(40.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                                        contentDescription = null,
                                                        tint = if (isDark) Color(0xFFFF6B6B) else powerTint,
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
                                    uiStyle = UiStyle.LIQUID_GLASS,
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
                        label = "glass_mode_transition",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { mode ->
                        when (mode) {
                            RemoteMode.REMOTE -> AnimatedContent(
                                targetState = selectedModel,
                                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                                label = "glass_model_transition",
                                modifier = Modifier.fillMaxSize(),
                            ) { animModel ->
                                FreeformRemoteCanvas(
                                    items = if (animModel == selectedModel) activeGridItems
                                    else RemoteGridEngine.itemsForModel(animModel, uiState.allInstalledApps, isGlassStyle = true),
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
                                    uiStyle = UiStyle.LIQUID_GLASS,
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
                                    vibrationEnabled = vibration,
                                    hapticIntensity = uiState.settings.hapticIntensity,
                                    onMouseMove = onMouseMove,
                                    connectionState = uiState.connectionState,
                                    bluetoothState = uiState.bluetoothState,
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
}
