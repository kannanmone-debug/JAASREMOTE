package com.example.jaasremote.ui.screens.remote

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaasremote.domain.model.CanvasEditHistory
import com.example.jaasremote.domain.model.CanvasEditSnapshot
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.components.DeviceSwitcherSheet
import com.example.jaasremote.ui.components.PairingCodeDialog
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.LocalJaasButtonFinish
import com.example.ui.theme.LocalJaasColors
import com.example.ui.theme.LocalJaasSurfaceParams
import com.example.ui.theme.rememberResolvedRemotePalette

@Composable
fun RemoteHostScreen(
    onOpenSetup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenCustomize: () -> Unit,
    onOpenInputStudio: () -> Unit = {},
    openKeyboardRequested: Boolean = false,
    onOpenKeyboardConsumed: () -> Unit = {},
    openEditModeRequested: Boolean = false,
    onOpenEditModeConsumed: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = onOpenSettings,
    onOpenThemes: () -> Unit = onOpenSettings,
    viewModel: RemoteViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSwitcher by remember { mutableStateOf(false) }
    var showPairingDialog by remember { mutableStateOf(false) }
    var isFreeformEditMode by remember { mutableStateOf(false) }
    var freeformSnapEnabled by remember { mutableStateOf(false) }
    var showAddCanvasSheet by remember { mutableStateOf(false) }
    var showModelsSheet by remember { mutableStateOf(false) }
    var draftCanvasItems by remember { mutableStateOf<List<RemoteCanvasItem>>(emptyList()) }
    val editHistory = remember { CanvasEditHistory() }
    var editHistoryVersion by remember { mutableIntStateOf(0) }
    var pendingResizeSnapshot by remember { mutableStateOf<CanvasEditSnapshot?>(null) }
    val canUndoEdit = remember(editHistoryVersion, isFreeformEditMode) { isFreeformEditMode && editHistory.canUndo }
    val canRedoEdit = remember(editHistoryVersion, isFreeformEditMode) { isFreeformEditMode && editHistory.canRedo }

    fun captureEditSnapshot(): CanvasEditSnapshot = CanvasEditSnapshot(
        items = draftCanvasItems,
        canvasLayoutMode = uiState.settings.canvasLayoutMode,
        dPadStyle = uiState.settings.dPadStyle,
        quadCornerButtons = uiState.settings.quadCornerButtons,
        transportBarConfig = uiState.settings.transportBarConfig,
        modeTabBarConfig = uiState.settings.modeTabBarConfig,
        remoteScreenModel = uiState.settings.remoteScreenModel,
        gridSpacing = uiState.settings.gridSpacing,
    )

    fun recordBeforeEdit() {
        if (!isFreeformEditMode) return
        editHistory.record(captureEditSnapshot())
        editHistoryVersion++
    }

    val applyUndoEdit: () -> Unit = {
        val current = captureEditSnapshot()
        val previous = editHistory.undo(current)
        if (previous != null) {
            draftCanvasItems = previous.items
            viewModel.restoreCanvasEditSnapshot(previous)
            editHistoryVersion++
        }
    }

    val applyRedoEdit: () -> Unit = {
        val current = captureEditSnapshot()
        val next = editHistory.redo(current)
        if (next != null) {
            draftCanvasItems = next.items
            viewModel.restoreCanvasEditSnapshot(next)
            editHistoryVersion++
        }
    }

    val handleResizeStart: () -> Unit = {
        if (isFreeformEditMode) {
            pendingResizeSnapshot = captureEditSnapshot()
        }
    }

    val handleResizeEnd: () -> Unit = {
        val startSnap = pendingResizeSnapshot
        pendingResizeSnapshot = null
        if (startSnap != null && draftCanvasItems != startSnap.items) {
            editHistory.record(startSnap)
            editHistoryVersion++
        }
    }

    val handleResizeCancel: () -> Unit = {
        pendingResizeSnapshot = null
    }

    androidx.compose.runtime.LaunchedEffect(openKeyboardRequested) {
        if (openKeyboardRequested) {
            isFreeformEditMode = false
            viewModel.setMode(RemoteMode.KEYBOARD)
            onOpenKeyboardConsumed()
        }
    }

    LaunchedEffect(openEditModeRequested) {
        if (openEditModeRequested) {
            viewModel.setMode(RemoteMode.REMOTE)
            draftCanvasItems = uiState.canvasItems.ifEmpty {
                RemoteGridEngine.itemsForModel(
                    model = uiState.settings.remoteScreenModel,
                    installedApps = uiState.allInstalledApps,
                    isGlassStyle = uiState.settings.uiStyle == UiStyle.LIQUID_GLASS,
                )
            }
            editHistory.clear()
            pendingResizeSnapshot = null
            editHistoryVersion++
            isFreeformEditMode = true
            onOpenEditModeConsumed()
        }
    }

    val enterFreeformEdit: () -> Unit = {
        viewModel.setMode(RemoteMode.REMOTE)
        draftCanvasItems = uiState.canvasItems.ifEmpty {
            RemoteGridEngine.itemsForModel(
                model = uiState.settings.remoteScreenModel,
                installedApps = uiState.allInstalledApps,
                isGlassStyle = uiState.settings.uiStyle == UiStyle.LIQUID_GLASS,
            )
        }
        editHistory.clear()
        pendingResizeSnapshot = null
        editHistoryVersion++
        isFreeformEditMode = true
    }

    val finishFreeformEdit: () -> Unit = {
        viewModel.saveCanvasLayout(draftCanvasItems)
        pendingResizeSnapshot = null
        isFreeformEditMode = false
        showAddCanvasSheet = false
        showModelsSheet = false
    }

    val resetFreeformLayout: () -> Unit = {
        recordBeforeEdit()
        viewModel.resetCanvasLayout()
        draftCanvasItems = emptyList()
        pendingResizeSnapshot = null
        isFreeformEditMode = false
        showAddCanvasSheet = false
        showModelsSheet = false
    }

    val selectRemoteModel: (RemoteScreenModel) -> Unit = { model ->
        recordBeforeEdit()
        val s = uiState.settings
        val isGlass = s.uiStyle == UiStyle.LIQUID_GLASS
        var next = RemoteGridEngine.itemsForModel(
            model = model,
            installedApps = uiState.allInstalledApps,
            isGlassStyle = isGlass,
        )
        if (s.modeTabBarConfig.isSplit) {
            next = RemoteGridEngine.splitModeBarItems(
                items = next,
                config = s.modeTabBarConfig,
                showMediaTab = s.showMediaTab,
                showNumpadTab = s.showNumpadTab,
                isGlassStyle = isGlass,
            )
        }
        if (s.transportBarConfig.isSplit) {
            next = RemoteGridEngine.splitTransportBarItems(
                items = next,
                config = s.transportBarConfig,
                isGlassStyle = isGlass,
            )
        }
        draftCanvasItems = next
        viewModel.selectRemoteModel(model)
    }

    val selectRemoteTheme: (RemoteSurfaceTheme) -> Unit = { theme ->
        viewModel.selectRemoteTheme(theme)
    }

    BackHandler(enabled = isFreeformEditMode) {
        finishFreeformEdit()
    }

    // Pressing system back from Keyboard/Touchpad/Media/Number Pad returns cleanly to main Remote.
    BackHandler(enabled = !isFreeformEditMode && uiState.activeMode != RemoteMode.REMOTE) {
        viewModel.setMode(RemoteMode.REMOTE)
    }

    // Keep screen on toggle applied cleanly to Activity window
    val view = LocalView.current
    DisposableEffect(uiState.settings.keepScreenOn) {
        val window = (view.context as? Activity)?.window
        if (uiState.settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Immediate reconnect check on app resume / screen unlock
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.cancelActiveMacro()
        }
    }

    // Open pairing dialog automatically when Android TV Remote v2 requests code
    LaunchedEffect(uiState.connectionState) {
        when (uiState.connectionState) {
            is ConnectionState.PairingRequired -> showPairingDialog = true
            is ConnectionState.Connected, is ConnectionState.Disconnected -> showPairingDialog = false
            else -> Unit
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    if (!uiState.isPreferencesLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(JaasTheme.colors.background),
        )
        return
    }

    val baseResolvedPalette = rememberResolvedRemotePalette(
        surfaceTheme = uiState.settings.remoteSurfaceTheme,
        customBackground = uiState.settings.customBackground,
        baseColors = JaasTheme.colors,
    )
    val accentHex = uiState.activeProfile.customization.accentColorHex
    val resolvedPalette = remember(baseResolvedPalette, accentHex, uiState.settings.remoteSurfaceTheme) {
        baseResolvedPalette.withProfileAccent(accentHex, uiState.settings.remoteSurfaceTheme)
    }

    CompositionLocalProvider(
        LocalJaasColors provides resolvedPalette.extendedColors,
        LocalJaasButtonFinish provides resolvedPalette.buttonFinish,
        LocalJaasSurfaceParams provides resolvedPalette.surfaceParams,
    ) {
        MaterialTheme(
            colorScheme = resolvedPalette.colorScheme,
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
        ) {
            val colors = JaasTheme.colors
            Scaffold(
                containerColor = colors.background,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = colors.surface,
                            contentColor = colors.textPrimary,
                            actionColor = colors.accent,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                },
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Crossfade(
                        targetState = uiState.settings.uiStyle,
                        animationSpec = tween(260),
                        label = "ui_style_crossfade",
                    ) { style ->
                        when (style) {
                            UiStyle.CLASSIC -> ClassicRemoteScreen(
                                uiState = uiState,
                                resolvedPalette = resolvedPalette,
                                onCommand = viewModel::sendCommand,
                                onKeyboardClick = viewModel::onKeyboardClicked,
                                onVoiceClick = viewModel::onVoiceClicked,
                                onSelectMode = viewModel::setMode,
                                onSelectTransport = viewModel::selectTransport,
                                onSelectKeyboardLayout = viewModel::selectKeyboardLayout,
                                onSelectMouseMode = viewModel::selectMouseMode,
                                onBluetoothKey = viewModel::sendBluetoothKeyboardKey,
                                onMouseMove = { dx, dy -> viewModel.sendMouseMove(dx, dy) },
                                onMouseClick = viewModel::sendMouseClick,
                                onMouseButtonHeld = viewModel::setMouseButtonHeld,
                                onMouseScroll = viewModel::sendMouseScroll,
                                onExecuteInputCustomButton = viewModel::executeInputCustomButton,
                                onReleaseAllInputs = viewModel::releaseAllBluetoothInputs,
                                onSendImeText = viewModel::sendImeText,
                                onClearImeField = viewModel::clearImeField,
                                onTouchpadSensitivityChange = viewModel::setTouchpadSensitivity,
                                onLaunchFavoriteApp = viewModel::launchFavoriteApp,
                                onLaunchQuickShortcut = viewModel::launchQuickApp,
                                onOpenAppsLibrary = onOpenApps,
                                onCustomButtonAction = viewModel::executeCustomButton,
                                onOpenLayoutEditor = onOpenLayoutEditor,
                                onOpenCustomize = onOpenCustomize,
                                onOpenInputStudio = onOpenInputStudio,
                                onOpenSwitcher = { showSwitcher = true },
                                onOpenSettings = onOpenSettings,
                                onOpenBluetoothSettings = onOpenBluetoothSettings,
                                onOpenSetup = onOpenSetup,
                                onOpenThemes = onOpenThemes,
                                onRetry = viewModel::retryConnection,
                                onConnectBluetooth = viewModel::connectBluetoothForMouse,
                                onOpenPairing = { showPairingDialog = true },
                                isFreeformEditMode = isFreeformEditMode,
                                freeformSnapEnabled = freeformSnapEnabled,
                                freeformItems = if (isFreeformEditMode) draftCanvasItems else uiState.canvasItems,
                                showAddCanvasSheet = showAddCanvasSheet,
                                showModelsSheet = showModelsSheet,
                                onEnterFreeformEdit = enterFreeformEdit,
                                onFinishFreeformEdit = finishFreeformEdit,
                                onToggleFreeformSnap = { freeformSnapEnabled = !freeformSnapEnabled },
                                onResetFreeformLayout = resetFreeformLayout,
                                onOpenAddCanvasSheet = { showAddCanvasSheet = true },
                                onDismissAddCanvasSheet = { showAddCanvasSheet = false },
                                onOpenModelsSheet = { showModelsSheet = true },
                                onDismissModelsSheet = { showModelsSheet = false },
                                onSelectRemoteModel = selectRemoteModel,
                                onSelectRemoteTheme = selectRemoteTheme,
                                onSelectDPadStyle = { style ->
                                    recordBeforeEdit()
                                    viewModel.selectDPadStyle(style)
                                },
                                onUpdateQuadCornerButtons = { corners ->
                                    recordBeforeEdit()
                                    viewModel.updateQuadCornerButtons(corners)
                                },
                                gridSpacing = uiState.settings.gridSpacing,
                                customBackground = uiState.settings.customBackground,
                                onGridSpacingChange = { spacing ->
                                    recordBeforeEdit()
                                    viewModel.setGridSpacing(spacing)
                                },
                                onCustomBackgroundChange = viewModel::setCustomBackground,
                                onClearCustomBackground = viewModel::clearCustomBackground,
                                transportBarConfig = uiState.settings.transportBarConfig,
                                modeTabBarConfig = uiState.settings.modeTabBarConfig,
                                onTransportBarConfigChange = { cfg ->
                                    recordBeforeEdit()
                                    viewModel.updateTransportBarConfig(cfg)
                                },
                                onModeTabBarConfigChange = { cfg ->
                                    recordBeforeEdit()
                                    viewModel.updateModeTabBarConfig(cfg)
                                },
                                onToggleMediaTab = viewModel::setShowMediaTab,
                                onToggleNumpadTab = viewModel::setShowNumpadTab,
                                onResetBars = {
                                    recordBeforeEdit()
                                    viewModel.resetBarsToDefault()
                                },
                                editorPanelDockPosition = uiState.settings.editorPanelDockPosition,
                                onEditorPanelDockPositionChange = viewModel::setEditorPanelDockPosition,
                                editInspectorSplitFraction = uiState.settings.editInspectorSplitFraction,
                                onEditInspectorSplitFractionChange = viewModel::setEditInspectorSplitFraction,
                                editInspectorOnStart = uiState.settings.editInspectorOnStart,
                                onEditInspectorOnStartChange = viewModel::setEditInspectorOnStart,
                                editInspectorVerticalMode = uiState.settings.editInspectorVerticalMode,
                                onEditInspectorVerticalModeChange = viewModel::setEditInspectorVerticalMode,
                                canvasLayoutMode = uiState.settings.canvasLayoutMode,
                                onCanvasLayoutModeChange = { mode ->
                                    recordBeforeEdit()
                                    viewModel.setCanvasLayoutMode(mode)
                                },
                                onFreeformItemsChange = { updated ->
                                    recordBeforeEdit()
                                    draftCanvasItems = updated
                                    viewModel.saveCanvasLayout(updated)
                                },
                                canUndoFreeformEdit = canUndoEdit,
                                canRedoFreeformEdit = canRedoEdit,
                                onUndoFreeformEdit = applyUndoEdit,
                                onRedoFreeformEdit = applyRedoEdit,
                                onLiveFreeformItemsChange = { updated ->
                                    draftCanvasItems = updated
                                    viewModel.saveCanvasLayout(updated)
                                },
                                onFreeformResizeStart = handleResizeStart,
                                onFreeformResizeEnd = handleResizeEnd,
                                onFreeformResizeCancel = handleResizeCancel,
                                onExecuteCanvasItem = { item -> viewModel.executeCanvasItem(item, onOpenApps) },
                                onExecuteAction = { action, label -> viewModel.executeCanvasAction(action, label, onOpenApps) },
                            )
                            UiStyle.LIQUID_GLASS -> LiquidGlassRemoteScreen(
                                uiState = uiState,
                                resolvedPalette = resolvedPalette,
                                onCommand = viewModel::sendCommand,
                                onKeyboardClick = viewModel::onKeyboardClicked,
                                onVoiceClick = viewModel::onVoiceClicked,
                                onSelectMode = viewModel::setMode,
                                onSelectTransport = viewModel::selectTransport,
                                onSelectKeyboardLayout = viewModel::selectKeyboardLayout,
                                onSelectMouseMode = viewModel::selectMouseMode,
                                onBluetoothKey = viewModel::sendBluetoothKeyboardKey,
                                onMouseMove = { dx, dy -> viewModel.sendMouseMove(dx, dy) },
                                onMouseClick = viewModel::sendMouseClick,
                                onMouseButtonHeld = viewModel::setMouseButtonHeld,
                                onMouseScroll = viewModel::sendMouseScroll,
                                onExecuteInputCustomButton = viewModel::executeInputCustomButton,
                                onReleaseAllInputs = viewModel::releaseAllBluetoothInputs,
                                onSendImeText = viewModel::sendImeText,
                                onClearImeField = viewModel::clearImeField,
                                onTouchpadSensitivityChange = viewModel::setTouchpadSensitivity,
                                onLaunchFavoriteApp = viewModel::launchFavoriteApp,
                                onLaunchQuickShortcut = viewModel::launchQuickApp,
                                onOpenAppsLibrary = onOpenApps,
                                onCustomButtonAction = viewModel::executeCustomButton,
                                onOpenLayoutEditor = onOpenLayoutEditor,
                                onOpenCustomize = onOpenCustomize,
                                onOpenInputStudio = onOpenInputStudio,
                                onOpenSwitcher = { showSwitcher = true },
                                onOpenSettings = onOpenSettings,
                                onOpenBluetoothSettings = onOpenBluetoothSettings,
                                onOpenSetup = onOpenSetup,
                                onOpenThemes = onOpenThemes,
                                onRetry = viewModel::retryConnection,
                                onConnectBluetooth = viewModel::connectBluetoothForMouse,
                                onOpenPairing = { showPairingDialog = true },
                                isFreeformEditMode = isFreeformEditMode,
                                freeformSnapEnabled = freeformSnapEnabled,
                                freeformItems = if (isFreeformEditMode) draftCanvasItems else uiState.canvasItems,
                                showAddCanvasSheet = showAddCanvasSheet,
                                showModelsSheet = showModelsSheet,
                                onEnterFreeformEdit = enterFreeformEdit,
                                onFinishFreeformEdit = finishFreeformEdit,
                                onToggleFreeformSnap = { freeformSnapEnabled = !freeformSnapEnabled },
                                onResetFreeformLayout = resetFreeformLayout,
                                onOpenAddCanvasSheet = { showAddCanvasSheet = true },
                                onDismissAddCanvasSheet = { showAddCanvasSheet = false },
                                onOpenModelsSheet = { showModelsSheet = true },
                                onDismissModelsSheet = { showModelsSheet = false },
                                onSelectRemoteModel = selectRemoteModel,
                                onSelectRemoteTheme = selectRemoteTheme,
                                onSelectDPadStyle = { style ->
                                    recordBeforeEdit()
                                    viewModel.selectDPadStyle(style)
                                },
                                onUpdateQuadCornerButtons = { corners ->
                                    recordBeforeEdit()
                                    viewModel.updateQuadCornerButtons(corners)
                                },
                                gridSpacing = uiState.settings.gridSpacing,
                                customBackground = uiState.settings.customBackground,
                                onGridSpacingChange = { spacing ->
                                    recordBeforeEdit()
                                    viewModel.setGridSpacing(spacing)
                                },
                                onCustomBackgroundChange = viewModel::setCustomBackground,
                                onClearCustomBackground = viewModel::clearCustomBackground,
                                transportBarConfig = uiState.settings.transportBarConfig,
                                modeTabBarConfig = uiState.settings.modeTabBarConfig,
                                onTransportBarConfigChange = { cfg ->
                                    recordBeforeEdit()
                                    viewModel.updateTransportBarConfig(cfg)
                                },
                                onModeTabBarConfigChange = { cfg ->
                                    recordBeforeEdit()
                                    viewModel.updateModeTabBarConfig(cfg)
                                },
                                onToggleMediaTab = viewModel::setShowMediaTab,
                                onToggleNumpadTab = viewModel::setShowNumpadTab,
                                onResetBars = {
                                    recordBeforeEdit()
                                    viewModel.resetBarsToDefault()
                                },
                                editorPanelDockPosition = uiState.settings.editorPanelDockPosition,
                                onEditorPanelDockPositionChange = viewModel::setEditorPanelDockPosition,
                                editInspectorSplitFraction = uiState.settings.editInspectorSplitFraction,
                                onEditInspectorSplitFractionChange = viewModel::setEditInspectorSplitFraction,
                                editInspectorOnStart = uiState.settings.editInspectorOnStart,
                                onEditInspectorOnStartChange = viewModel::setEditInspectorOnStart,
                                editInspectorVerticalMode = uiState.settings.editInspectorVerticalMode,
                                onEditInspectorVerticalModeChange = viewModel::setEditInspectorVerticalMode,
                                canvasLayoutMode = uiState.settings.canvasLayoutMode,
                                onCanvasLayoutModeChange = { mode ->
                                    recordBeforeEdit()
                                    viewModel.setCanvasLayoutMode(mode)
                                },
                                onFreeformItemsChange = { updated ->
                                    recordBeforeEdit()
                                    draftCanvasItems = updated
                                    viewModel.saveCanvasLayout(updated)
                                },
                                canUndoFreeformEdit = canUndoEdit,
                                canRedoFreeformEdit = canRedoEdit,
                                onUndoFreeformEdit = applyUndoEdit,
                                onRedoFreeformEdit = applyRedoEdit,
                                onLiveFreeformItemsChange = { updated ->
                                    draftCanvasItems = updated
                                    viewModel.saveCanvasLayout(updated)
                                },
                                onFreeformResizeStart = handleResizeStart,
                                onFreeformResizeEnd = handleResizeEnd,
                                onFreeformResizeCancel = handleResizeCancel,
                                onExecuteCanvasItem = { item -> viewModel.executeCanvasItem(item, onOpenApps) },
                                onExecuteAction = { action, label -> viewModel.executeCanvasAction(action, label, onOpenApps) },
                            )
                        }
                    }
                }
            }

            if (showSwitcher) {
                DeviceSwitcherSheet(
                    devices = uiState.devices,
                    selectedDeviceId = uiState.selectedDevice?.id,
                    onSelectDevice = viewModel::selectDevice,
                    onAddNewTv = onOpenSetup,
                    onOpenSettings = onOpenSettings,
                    onDismiss = { showSwitcher = false },
                )
            }

            val pairingState = uiState.connectionState
            if (showPairingDialog &&
                (pairingState is ConnectionState.PairingRequired || pairingState is ConnectionState.PairingInProgress)
            ) {
                val deviceName = when (pairingState) {
                    is ConnectionState.PairingRequired -> pairingState.device.name
                    is ConnectionState.PairingInProgress -> pairingState.device.name
                    else -> uiState.selectedDevice?.name ?: "Android TV"
                }
                PairingCodeDialog(
                    deviceName = deviceName,
                    isSubmitting = pairingState is ConnectionState.PairingInProgress,
                    errorMessage = uiState.pairingError ?: (pairingState as? ConnectionState.PairingRequired)?.reason,
                    onSubmit = viewModel::submitPairingCode,
                    onDismiss = {
                        showPairingDialog = false
                        viewModel.cancelPairing()
                    },
                )
            }
        }
    }
}
