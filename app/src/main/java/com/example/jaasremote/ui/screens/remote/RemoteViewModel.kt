package com.example.jaasremote.ui.screens.remote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.InputStudioRepository
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.connection.CommandRouteCategory
import com.example.jaasremote.domain.connection.DualTransportRouter
import com.example.jaasremote.domain.connection.MacroExecutionResult
import com.example.jaasremote.domain.connection.MacroRunner
import com.example.jaasremote.domain.connection.RouteDecision
import com.example.jaasremote.domain.connection.TransportFailoverPolicy
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.CustomButtonAction
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.HidKeyModifier
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.InputCustomAction
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.InputStudioProfile
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.domain.model.QuadCornerButton
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.screens.modes.CustomButtonGesture
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemoteUiState(
    val settings: AppSettings = AppSettings(),
    val devices: List<TvDevice> = emptyList(),
    val selectedDevice: TvDevice? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val bluetoothState: BluetoothHidState = BluetoothHidState(),
    val isWifiOnline: Boolean = true,
    val pairingError: String? = null,
    val activeMode: RemoteMode = RemoteMode.REMOTE,
    val imeState: ImeSessionState = ImeSessionState(),
    val favoriteApps: List<TvAppItem> = emptyList(),
    val allInstalledApps: List<TvAppItem> = emptyList(),
    val launchingAppPackage: String? = null,
    val profiles: List<RemoteProfile> = RemoteProfile.builtInDefaults(),
    val activeProfile: RemoteProfile = RemoteProfile.builtInDefaults().first(),
    val customButtons: List<CustomButtonDefinition> = emptyList(),
    val activeInputProfile: InputStudioProfile = InputStudioProfile.builtInDefaults().first(),
    val canvasItems: List<RemoteCanvasItem> = emptyList(),
    val isPreferencesLoaded: Boolean = false,
) {
    val activeTransport: RemoteTransport
        get() = settings.preferredTransport
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val repository: TvRepository,
    private val appLibraryRepository: TvAppLibraryRepository,
    private val customizationRepository: CustomizationRepository,
    private val inputStudioRepository: InputStudioRepository,
    private val connectionManager: TvConnectionManager,
) : ViewModel() {

    private val _pairingError = MutableStateFlow<String?>(null)
    private val _activeMode = MutableStateFlow(RemoteMode.REMOTE)
    private val _launchingAppPackage = MutableStateFlow<String?>(null)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    private var autoOpenedKeyboard = false
    private var lastHandledFieldShowId = 0L
    private var activeMacroJob: Job? = null

    // Smart bidirectional BT <-> Wi-Fi failover coordinator state
    @Volatile private var lastTransportSwitchMs: Long = 0L
    @Volatile private var lastFailoverAttemptMs: Long = 0L
    @Volatile private var pendingFailoverTarget: RemoteTransport? = null
    @Volatile private var btWasConnected: Boolean = false
    @Volatile private var btAttemptTimedOutOrFailed: Boolean = false
    @Volatile private var wifiReconnectFailed: Boolean = false
    private var btConnectWatchdogJob: Job? = null

    private val allTvAppsFlow = repository.selectedDevice
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { deviceId ->
            appLibraryRepository.observeApps(deviceId)
        }

    private val favoriteAppsFlow = allTvAppsFlow.map { apps ->
        apps.filter { it.isFavorite && !it.isHidden && it.isInstalled }
            .sortedWith(compareBy<TvAppItem> { it.displayOrder }.thenBy { it.effectiveLabel.lowercase() })
    }

    private val customizationTripleFlow = combine(
        customizationRepository.profilesFlow,
        customizationRepository.activeProfileFlow,
        customizationRepository.activeCustomButtonsFlow,
    ) { profiles, active, buttons ->
        Triple(profiles, active, buttons)
    }

    val uiState: StateFlow<RemoteUiState> = combine(
        repository.hydratedPreferences,
        repository.connectionState,
        repository.isWifiOnline,
    ) { hydrated, connState, wifiOnline ->
        RemoteUiState(
            settings = hydrated.settings,
            devices = hydrated.devices,
            selectedDevice = hydrated.selectedDevice,
            connectionState = connState,
            isWifiOnline = wifiOnline,
            pairingError = _pairingError.value,
            activeMode = _activeMode.value,
            imeState = repository.imeState.value,
            canvasItems = hydrated.canvasItems,
            isPreferencesLoaded = true,
        )
    }.combine(
        combine(
            _pairingError,
            _activeMode,
            repository.imeState,
            favoriteAppsFlow,
            _launchingAppPackage,
        ) { err, mode, ime, favs, launching ->
            RemoteUiExtras(err, mode, ime, favs, launching)
        },
    ) { state, extras ->
        val safeMode = RemoteMode.resolveVisibleMode(
            mode = extras.activeMode,
            showRemoteTab = state.settings.modeTabBarConfig.showRemoteTab,
            showKeysTab = state.settings.modeTabBarConfig.showKeysTab,
            showTouchTab = state.settings.modeTabBarConfig.showTouchTab,
            showMediaTab = state.settings.showMediaTab,
            showNumpadTab = state.settings.showNumpadTab,
        )
        state.copy(
            pairingError = extras.pairingError,
            activeMode = safeMode,
            imeState = extras.imeState,
            favoriteApps = extras.favoriteApps,
            launchingAppPackage = extras.launchingAppPackage,
        )
    }.combine(customizationTripleFlow) { state, (profiles, active, buttons) ->
        state.copy(
            profiles = profiles,
            activeProfile = active,
            customButtons = buttons,
        )
    }.combine(repository.bluetoothState) { state, btState ->
        state.copy(bluetoothState = btState)
    }.combine(inputStudioRepository.activeProfileFlow) { state, inputProfile ->
        state.copy(activeInputProfile = inputProfile)
    }.combine(allTvAppsFlow) { state, allApps ->
        state.copy(allInstalledApps = allApps.filter { it.isInstalled })
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemoteUiState(isPreferencesLoaded = false),
    )

    private data class RemoteUiExtras(
        val pairingError: String?,
        val activeMode: RemoteMode,
        val imeState: ImeSessionState,
        val favoriteApps: List<TvAppItem>,
        val launchingAppPackage: String?,
    )

    init {
        viewModelScope.launch {
            customizationRepository.ensureBuiltInProfilesSeeded()
            inputStudioRepository.ensureBuiltInSeeded()
        }
        // Trigger non-blocking auto-connect immediately after loading saved device.
        viewModelScope.launch {
            val savedDevice = repository.selectedDevice.first()
            repository.autoConnectIfConfigured(savedDevice)
            if (savedDevice != null) {
                appLibraryRepository.autoSyncIfStale(savedDevice.id, savedDevice.host)
            }
            val prefs = repository.settings.first()
            if (prefs.autoConnect && prefs.preferredTransport == RemoteTransport.BLUETOOTH) {
                val bt = repository.refreshBluetoothCapability()
                if (bt.isBluetoothEnabled && bt.hasPermissions && bt.supportsHidApi && !bt.isConnected) {
                    repository.ensureBluetoothRegisteredAndConnect()
                }
            }
        }
        // Quietly fill any missing cached TV app PNG icons in the background without blocking UI
        viewModelScope.launch {
            allTvAppsFlow.collect { apps ->
                val deviceId = apps.firstOrNull { it.isInstalled && it.localIconPath.isNullOrBlank() }?.tvDeviceId
                if (!deviceId.isNullOrBlank()) {
                    appLibraryRepository.ensureMissingIconsFetched(deviceId)
                }
            }
        }
        // Auto-open TV keyboard when ATV v2 emits field-show / active search focus
        viewModelScope.launch {
            repository.imeState.collect { ime ->
                val newShow = ime.fieldShowEventId > lastHandledFieldShowId
                if (newShow && ime.isActive) {
                    lastHandledFieldShowId = ime.fieldShowEventId
                    if (_activeMode.value == RemoteMode.REMOTE) {
                        autoOpenedKeyboard = true
                        _activeMode.value = RemoteMode.KEYBOARD
                    }
                } else if (!ime.isActive && autoOpenedKeyboard && _activeMode.value == RemoteMode.KEYBOARD) {
                    autoOpenedKeyboard = false
                    _activeMode.value = RemoteMode.REMOTE
                }
            }
        }
        // Cancel any running multi-step macro if both Wi-Fi and Bluetooth drop
        viewModelScope.launch {
            combine(
                repository.connectionState,
                repository.bluetoothState,
            ) { wifi, bt -> wifi.isConnected || bt.isConnected }
                .distinctUntilChanged()
                .collect { anyConnected ->
                    if (!anyConnected) cancelActiveMacro()
                }
        }
        // Fall back cleanly if any tab is hidden while active.
        viewModelScope.launch {
            repository.settings.collect { settings ->
                val resolved = RemoteMode.resolveVisibleMode(
                    mode = _activeMode.value,
                    showRemoteTab = settings.modeTabBarConfig.showRemoteTab,
                    showKeysTab = settings.modeTabBarConfig.showKeysTab,
                    showTouchTab = settings.modeTabBarConfig.showTouchTab,
                    showMediaTab = settings.showMediaTab,
                    showNumpadTab = settings.showNumpadTab,
                )
                if (resolved != _activeMode.value) {
                    _activeMode.value = resolved
                }
            }
        }
        // Smart bidirectional BT <-> Wi-Fi automatic failover coordinator (12s anti-flapping cooldown)
        viewModelScope.launch {
            combine(
                repository.settings,
                repository.bluetoothState,
                repository.connectionState,
                repository.selectedDevice,
                repository.isWifiOnline,
            ) { settings, bt, wifi, savedDevice, wifiOnline ->
                FailoverSnapshot(
                    autoSwitch = settings.autoSwitchTransport,
                    activeTransport = settings.preferredTransport,
                    bt = bt,
                    wifi = wifi,
                    hasSavedWifiDevice = savedDevice != null,
                    isWifiOnline = wifiOnline,
                )
            }.collect { snap ->
                if (!snap.autoSwitch) {
                    pendingFailoverTarget = null
                    btConnectWatchdogJob?.cancel()
                    btConnectWatchdogJob = null
                    return@collect
                }

                // Track BT connection drops & handshake timeouts
                if (snap.bt.isConnected) {
                    btWasConnected = true
                    btAttemptTimedOutOrFailed = false
                    btConnectWatchdogJob?.cancel()
                    btConnectWatchdogJob = null
                } else {
                    if (btWasConnected &&
                        snap.bt.status != BluetoothHidStatus.CONNECTING &&
                        snap.bt.status != BluetoothHidStatus.REGISTERING
                    ) {
                        btWasConnected = false
                        btAttemptTimedOutOrFailed = true
                    }
                    if (snap.bt.status == BluetoothHidStatus.CONNECTING ||
                        snap.bt.status == BluetoothHidStatus.REGISTERING
                    ) {
                        if (btConnectWatchdogJob?.isActive != true) {
                            btConnectWatchdogJob = viewModelScope.launch {
                                delay(TransportFailoverPolicy.BT_CONNECT_TIMEOUT_FALLBACK_MS)
                                if (!repository.bluetoothState.value.isConnected) {
                                    btAttemptTimedOutOrFailed = true
                                    evaluateFailoverNow()
                                }
                            }
                        }
                    } else {
                        btConnectWatchdogJob?.cancel()
                        btConnectWatchdogJob = null
                        if (snap.bt.status == BluetoothHidStatus.ERROR) {
                            btAttemptTimedOutOrFailed = true
                        }
                    }
                }

                // Track Wi-Fi failure / recovery
                when {
                    snap.wifi is ConnectionState.Connected -> wifiReconnectFailed = false
                    snap.wifi is ConnectionState.Failed || !snap.isWifiOnline -> wifiReconnectFailed = true
                }

                handleFailoverDecision(snap)
            }
        }
    }

    private data class FailoverSnapshot(
        val autoSwitch: Boolean,
        val activeTransport: RemoteTransport,
        val bt: BluetoothHidState,
        val wifi: ConnectionState,
        val hasSavedWifiDevice: Boolean,
        val isWifiOnline: Boolean,
    )

    private fun evaluateFailoverNow() {
        viewModelScope.launch {
            val settings = repository.settings.first()
            val savedDevice = repository.selectedDevice.first()
            handleFailoverDecision(
                FailoverSnapshot(
                    autoSwitch = settings.autoSwitchTransport,
                    activeTransport = settings.preferredTransport,
                    bt = repository.bluetoothState.value,
                    wifi = repository.connectionState.value,
                    hasSavedWifiDevice = savedDevice != null,
                    isWifiOnline = repository.isWifiOnline.value,
                ),
            )
        }
    }

    private suspend fun handleFailoverDecision(snap: FailoverSnapshot) {
        if (!snap.autoSwitch) return
        val now = System.currentTimeMillis()
        val action = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = snap.autoSwitch,
            activeTransport = snap.activeTransport,
            bluetoothState = snap.bt,
            connectionState = snap.wifi,
            hasSavedWifiDevice = snap.hasSavedWifiDevice,
            isWifiOnline = snap.isWifiOnline,
            nowMs = now,
            lastSwitchMs = lastTransportSwitchMs,
            btTimedOutOrFailed = btAttemptTimedOutOrFailed,
            wifiReconnectFailed = wifiReconnectFailed,
        )
        when (action) {
            TransportFailoverPolicy.Action.None -> {
                // Also honor a previously triggered silent fallback once its target comes online.
                val pending = pendingFailoverTarget
                if (pending != null && !TransportFailoverPolicy.isInCooldown(now, lastTransportSwitchMs)) {
                    when {
                        pending == RemoteTransport.WIFI &&
                            snap.activeTransport == RemoteTransport.BLUETOOTH &&
                            snap.wifi is ConnectionState.Connected &&
                            !snap.bt.isConnected -> {
                            pendingFailoverTarget = null
                            lastTransportSwitchMs = now
                            repository.setPreferredTransport(RemoteTransport.WIFI)
                            _messages.tryEmit(TransportFailoverPolicy.MSG_BT_TO_WIFI)
                        }
                        pending == RemoteTransport.BLUETOOTH &&
                            snap.activeTransport == RemoteTransport.WIFI &&
                            snap.bt.isConnected &&
                            snap.wifi !is ConnectionState.Connected -> {
                            pendingFailoverTarget = null
                            lastTransportSwitchMs = now
                            repository.setPreferredTransport(RemoteTransport.BLUETOOTH)
                            _messages.tryEmit(TransportFailoverPolicy.MSG_WIFI_TO_BT)
                        }
                    }
                }
            }

            is TransportFailoverPolicy.Action.SwitchToWifi -> {
                pendingFailoverTarget = null
                lastTransportSwitchMs = now
                repository.setPreferredTransport(RemoteTransport.WIFI)
                _messages.tryEmit(action.message)
            }

            is TransportFailoverPolicy.Action.SwitchToBluetooth -> {
                pendingFailoverTarget = null
                lastTransportSwitchMs = now
                repository.setPreferredTransport(RemoteTransport.BLUETOOTH)
                _messages.tryEmit(action.message)
            }

            TransportFailoverPolicy.Action.TryWifiFallback -> {
                if (!TransportFailoverPolicy.isInCooldown(now, lastFailoverAttemptMs)) {
                    lastFailoverAttemptMs = now
                    pendingFailoverTarget = RemoteTransport.WIFI
                    val saved = repository.selectedDevice.first()
                    if (saved != null) {
                        connectionManager.connect(
                            device = saved,
                            resetBackoff = true,
                            reason = "auto_failover",
                        )
                    } else {
                        repository.reconnect()
                    }
                }
            }

            is TransportFailoverPolicy.Action.TryBluetoothFallback -> {
                if (!TransportFailoverPolicy.isInCooldown(now, lastFailoverAttemptMs)) {
                    lastFailoverAttemptMs = now
                    pendingFailoverTarget = RemoteTransport.BLUETOOTH
                    repository.ensureBluetoothRegisteredAndConnect(action.targetAddress)
                }
            }
        }
    }

    fun onAppResumed() {
        repository.onAppResumed()
        repository.refreshBluetoothCapability()
    }

    fun onAppPaused() {
        cancelActiveMacro()
        repository.releaseAllBluetoothInputs()
    }

    fun cancelActiveMacro() {
        activeMacroJob?.cancel()
        activeMacroJob = null
    }

    fun releaseAllBluetoothInputs() {
        repository.releaseAllBluetoothInputs()
    }

    fun selectTransport(transport: RemoteTransport) {
        viewModelScope.launch {
            // Respect explicit manual choice immediately and reset the anti-flapping cooldown timer.
            lastTransportSwitchMs = System.currentTimeMillis()
            lastFailoverAttemptMs = lastTransportSwitchMs
            pendingFailoverTarget = null
            btAttemptTimedOutOrFailed = false
            wifiReconnectFailed = false
            btConnectWatchdogJob?.cancel()
            btConnectWatchdogJob = null
            // Persists preferred transport without disconnecting a healthy Wi-Fi or Bluetooth session.
            repository.setPreferredTransport(transport)
            if (transport == RemoteTransport.BLUETOOTH) {
                val bt = repository.refreshBluetoothCapability()
                val prefs = repository.settings.first()
                if (prefs.autoConnect && bt.isBluetoothEnabled && bt.hasPermissions && bt.supportsHidApi && !bt.isConnected) {
                    repository.ensureBluetoothRegisteredAndConnect()
                }
            }
        }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            customizationRepository.selectProfile(profileId)
        }
    }

    fun selectKeyboardLayout(layout: KeyboardLayoutType) {
        viewModelScope.launch {
            val current = uiState.value.activeInputProfile
            inputStudioRepository.saveProfile(current.copy(activeKeyboardLayout = layout))
        }
    }

    fun selectMouseMode(mode: MouseModeType) {
        viewModelScope.launch {
            val current = uiState.value.activeInputProfile
            inputStudioRepository.saveProfile(current.copy(activeMouseMode = mode))
        }
    }

    fun executeInputCustomButton(button: InputCustomButton, gesture: CustomButtonGesture) {
        if (gesture == CustomButtonGesture.TAP && button.isMacro) {
            executeMacro(button)
            return
        }
        val action = when (gesture) {
            CustomButtonGesture.TAP -> button.tapAction
            CustomButtonGesture.LONG_PRESS -> button.longPressAction
            CustomButtonGesture.DOUBLE_TAP -> button.doubleTapAction
        }
        when {
            action == InputCustomAction.NONE -> Unit
            action.isLaunchApp -> launchAppByPackage(button.targetAppPackage, button.label)
            action.isMouseClick != null -> sendMouseClick(action.isMouseClick)
            action.remoteCommand != null -> sendCommand(action.remoteCommand, KeyAction.TAP)
        }
    }

    private fun executeMacro(button: InputCustomButton) {
        cancelActiveMacro()
        activeMacroJob = viewModelScope.launch {
            val result = MacroRunner.execute(
                steps = button.macroSteps,
                isStillConnected = {
                    uiState.value.connectionState.isConnected || uiState.value.bluetoothState.isConnected
                },
                onCommand = { command ->
                    when (val decision = decideRoute(CommandRouteCategory.TV_CONTROL_COMMAND, command = command)) {
                        is RouteDecision.UseWifi -> repository.sendCommand(command, KeyAction.TAP)
                        is RouteDecision.UseBluetoothHid -> repository.sendBluetoothCommand(command, KeyAction.TAP)
                        is RouteDecision.Unavailable -> CommandResult.NotConnected(decision.reason)
                    }
                },
                onSendText = { text ->
                    val hasNonAscii = text.any { it.code > 0x7F }
                    val category = if (hasNonAscii) CommandRouteCategory.UNICODE_IME_TEXT else CommandRouteCategory.ASCII_TEXT
                    when (val decision = decideRoute(category)) {
                        is RouteDecision.UseWifi -> repository.sendImeText(text, replaceAll = false)
                        is RouteDecision.UseBluetoothHid -> repository.sendBluetoothText(text)
                        is RouteDecision.Unavailable -> CommandResult.UnsupportedText(decision.reason)
                    }
                },
            )
            when (result) {
                is MacroExecutionResult.Completed -> Unit
                is MacroExecutionResult.Cancelled -> _messages.tryEmit(result.reason)
                is MacroExecutionResult.Failed -> _messages.tryEmit(result.message)
                is MacroExecutionResult.Invalid -> _messages.tryEmit(result.message)
            }
        }
    }

    fun executeCustomButton(button: CustomButtonDefinition, isLongPress: Boolean) {
        val action = if (isLongPress) button.longPressAction else button.tapAction
        val targetPkg = if (isLongPress) button.longPressAppPackage else button.tapAppPackage
        when {
            action == CustomButtonAction.NONE -> Unit
            action.isLaunchApp -> launchAppByPackage(targetPkg, button.name)
            action.remoteCommand != null -> sendCommand(action.remoteCommand, KeyAction.TAP)
        }
    }

    private fun launchAppByPackage(targetPkg: String?, label: String) {
        if (targetPkg.isNullOrBlank()) {
            _messages.tryEmit("No app assigned to \"$label\".")
            return
        }
        val deviceId = uiState.value.selectedDevice?.id
        viewModelScope.launch {
            val matched = allTvAppsFlow.first().firstOrNull { it.packageName == targetPkg }
                ?: uiState.value.favoriteApps.firstOrNull { it.packageName == targetPkg }
            _launchingAppPackage.value = targetPkg
            val res = appLibraryRepository.launchQuickApp(
                tvDeviceId = deviceId,
                packageName = targetPkg,
                label = matched?.effectiveLabel ?: label,
                deepLinkUri = QuickTvAppShortcut.deepLinkForPackage(targetPkg),
                launchActivity = matched?.launchActivity,
                connectionManager = connectionManager,
            )
            _launchingAppPackage.value = null
            if (res.isFailure) {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: QuickTvAppShortcut.MSG_CONNECT_WIFI_TO_LAUNCH)
            }
        }
    }

    fun launchQuickApp(shortcut: QuickTvAppShortcut) {
        if (shortcut.isAllApps) return
        if (_launchingAppPackage.value != null) return
        val deviceId = uiState.value.selectedDevice?.id
        viewModelScope.launch {
            val matched = uiState.value.allInstalledApps.firstOrNull { it.packageName == shortcut.packageName }
                ?: uiState.value.favoriteApps.firstOrNull { it.packageName == shortcut.packageName }
            _launchingAppPackage.value = shortcut.packageName
            val res = appLibraryRepository.launchQuickApp(
                tvDeviceId = deviceId,
                packageName = matched?.packageName ?: shortcut.packageName,
                label = matched?.effectiveLabel ?: shortcut.label,
                deepLinkUri = shortcut.deepLinkUri,
                launchActivity = matched?.launchActivity,
                connectionManager = connectionManager,
            )
            _launchingAppPackage.value = null
            if (res.isFailure) {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: QuickTvAppShortcut.MSG_CONNECT_WIFI_TO_LAUNCH)
            }
        }
    }

    fun launchFavoriteApp(app: TvAppItem) {
        val deviceId = uiState.value.selectedDevice?.id
        if (_launchingAppPackage.value != null) return
        viewModelScope.launch {
            _launchingAppPackage.value = app.packageName
            val res = appLibraryRepository.launchQuickApp(
                tvDeviceId = deviceId,
                packageName = app.packageName,
                label = app.effectiveLabel,
                deepLinkUri = QuickTvAppShortcut.deepLinkForPackage(app.packageName),
                launchActivity = app.launchActivity,
                connectionManager = connectionManager,
            )
            _launchingAppPackage.value = null
            if (res.isFailure) {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: QuickTvAppShortcut.MSG_CONNECT_WIFI_TO_LAUNCH)
            }
        }
    }

    fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP) {
        viewModelScope.launch {
            if (command == RemoteCommand.VOICE) {
                _messages.tryEmit("Voice unavailable — use Keyboard")
                return@launch
            }
            val decision = decideRoute(CommandRouteCategory.TV_CONTROL_COMMAND, command = command)
            val result = when (decision) {
                is RouteDecision.UseWifi -> repository.sendCommand(command, action)
                is RouteDecision.UseBluetoothHid -> repository.sendBluetoothCommand(command, action)
                is RouteDecision.Unavailable -> CommandResult.NotConnected(decision.reason)
            }
            emitIfFailed(result)
        }
    }

    fun setMode(mode: RemoteMode) {
        if (_activeMode.value != mode) {
            autoOpenedKeyboard = false
        }
        if (_activeMode.value != mode &&
            (_activeMode.value == RemoteMode.KEYBOARD || _activeMode.value == RemoteMode.TOUCHPAD)
        ) {
            repository.releaseAllBluetoothInputs()
        }
        _activeMode.value = mode
    }

    fun sendImeText(text: String, replaceAll: Boolean) {
        viewModelScope.launch {
            val hasNonAscii = text.any { it.code > 0x7F }
            val category = if (hasNonAscii) CommandRouteCategory.UNICODE_IME_TEXT else CommandRouteCategory.ASCII_TEXT
            val decision = decideRoute(category)
            val result = when (decision) {
                is RouteDecision.UseWifi -> repository.sendImeText(text, replaceAll)
                is RouteDecision.UseBluetoothHid -> repository.sendBluetoothText(text)
                is RouteDecision.Unavailable -> CommandResult.UnsupportedText(decision.reason)
            }
            emitIfFailed(result)
        }
    }

    fun clearImeField() {
        val state = uiState.value
        val decision = decideRoute(CommandRouteCategory.TV_CONTROL_COMMAND, command = RemoteCommand.DEL)
        when (decision) {
            is RouteDecision.UseWifi -> if (state.imeState.isActive) {
                viewModelScope.launch { emitIfFailed(repository.sendImeText(text = "", replaceAll = true)) }
            } else {
                sendCommand(RemoteCommand.DEL, KeyAction.TAP)
            }
            is RouteDecision.UseBluetoothHid -> sendCommand(RemoteCommand.DEL, KeyAction.TAP)
            is RouteDecision.Unavailable -> _messages.tryEmit(decision.reason)
        }
    }

    // --- Capability-routed Bluetooth HID Mouse & Keyboard reports (never duplicated over Wi-Fi) ---
    fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0) {
        if (decideRoute(CommandRouteCategory.MOUSE_REPORT) !is RouteDecision.UseBluetoothHid) return
        repository.enqueueBluetoothMouseMove(dx, dy, wheel)
    }

    fun sendMouseClick(button: Int = HidMouseButton.LEFT) {
        val decision = decideRoute(CommandRouteCategory.MOUSE_REPORT)
        if (decision is RouteDecision.Unavailable) {
            _messages.tryEmit(decision.reason)
            return
        }
        viewModelScope.launch {
            emitIfFailed(repository.sendBluetoothMouseClick(button))
        }
    }

    fun setMouseButtonHeld(button: Int, held: Boolean) {
        if (!held) {
            // Always allow releasing a held button even if state just transitioned.
            viewModelScope.launch { repository.setBluetoothMouseButtonHeld(button, false) }
            return
        }
        if (decideRoute(CommandRouteCategory.MOUSE_REPORT) !is RouteDecision.UseBluetoothHid) return
        viewModelScope.launch {
            repository.setBluetoothMouseButtonHeld(button, true)
        }
    }

    fun sendMouseScroll(wheelDelta: Int) {
        if (decideRoute(CommandRouteCategory.MOUSE_REPORT) !is RouteDecision.UseBluetoothHid) return
        repository.enqueueBluetoothMouseMove(0, 0, wheelDelta)
    }

    fun connectBluetoothForMouse() {
        viewModelScope.launch {
            val bt = repository.refreshBluetoothCapability()
            if (!bt.hasBluetoothHardware) {
                _messages.tryEmit("Bluetooth unavailable on this device.")
                return@launch
            }
            if (!bt.hasPermissions) {
                _messages.tryEmit("Bluetooth permission required — open Settings.")
                return@launch
            }
            if (!bt.isBluetoothEnabled) {
                _messages.tryEmit("Turn on Bluetooth for mouse pointer.")
                return@launch
            }
            val res = repository.ensureBluetoothRegisteredAndConnect()
            if (res.isFailure) {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Pair TV in Bluetooth Settings.")
            } else {
                val updated = repository.bluetoothState.value
                if (updated.pairedHosts.isEmpty() && updated.lastHostAddress.isNullOrBlank()) {
                    _messages.tryEmit("Pair your TV in Bluetooth Settings first.")
                }
            }
        }
    }

    fun sendBluetoothKeyboardKey(usage: Int, modifiers: Int = HidKeyModifier.NONE) {
        val decision = decideRoute(CommandRouteCategory.PHYSICAL_KEY_REPORT)
        if (decision is RouteDecision.Unavailable) {
            _messages.tryEmit(decision.reason)
            return
        }
        viewModelScope.launch {
            emitIfFailed(repository.sendBluetoothKeyboardKey(usage, modifiers, KeyAction.TAP))
        }
    }

    fun requestImeFocus() {
        val decision = decideRoute(CommandRouteCategory.TV_CONTROL_COMMAND)
        if (decision !is RouteDecision.UseWifi) return
        viewModelScope.launch {
            repository.requestImeFocus()
        }
    }

    private fun decideRoute(
        category: CommandRouteCategory,
        command: RemoteCommand? = null,
    ): RouteDecision {
        val state = uiState.value
        val wifiConn = state.connectionState
        return DualTransportRouter.decide(
            category = category,
            preferredTransport = state.activeTransport,
            wifiConnected = wifiConn.isConnected,
            wifiProtocol = (wifiConn as? ConnectionState.Connected)?.protocol,
            bluetoothReady = state.bluetoothState.isConnected,
            hasActiveImeFocus = state.imeState.isActive,
            command = command,
        )
    }

    private fun emitIfFailed(result: CommandResult) {
        when (result) {
            is CommandResult.Success -> Unit
            is CommandResult.Unsupported ->
                _messages.tryEmit("${result.command.label} is not supported over ${result.protocolName}.")
            is CommandResult.UnsupportedText -> _messages.tryEmit(result.reason)
            is CommandResult.NotConnected -> _messages.tryEmit(result.reason)
            is CommandResult.Error -> _messages.tryEmit(result.message)
        }
    }

    fun setTouchpadSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            repository.setTouchpadSensitivity(sensitivity)
        }
    }

    fun onKeyboardClicked() {
        _activeMode.value = RemoteMode.KEYBOARD
    }

    fun onVoiceClicked() {
        _messages.tryEmit("Voice unavailable — use Keyboard")
    }

    fun selectDevice(device: TvDevice) {
        viewModelScope.launch {
            repository.selectDevice(device)
            appLibraryRepository.autoSyncIfStale(device.id, device.host)
        }
    }

    fun retryConnection() {
        if (uiState.value.activeTransport == RemoteTransport.BLUETOOTH) {
            viewModelScope.launch {
                val res = repository.ensureBluetoothRegisteredAndConnect()
                if (res.isFailure) {
                    _messages.tryEmit(res.exceptionOrNull()?.message ?: "Open Bluetooth Remote to pair")
                }
            }
        } else {
            repository.reconnect()
        }
    }

    fun submitPairingCode(code: String) {
        viewModelScope.launch {
            _pairingError.value = null
            val res = repository.submitPairingCode(code)
            if (res.isFailure) {
                _pairingError.value = res.exceptionOrNull()?.message ?: "Pairing failed."
            }
        }
    }

    fun cancelPairing() {
        viewModelScope.launch {
            _pairingError.value = null
            repository.cancelPairing()
        }
    }

    fun saveCanvasLayout(items: List<RemoteCanvasItem>) {
        viewModelScope.launch {
            repository.saveRemoteCanvasLayout(RemoteGridEngine.resolveNonOverlapping(items))
        }
    }

    fun restoreCanvasEditSnapshot(snapshot: com.example.jaasremote.domain.model.CanvasEditSnapshot) {
        viewModelScope.launch {
            repository.setRemoteScreenModel(snapshot.remoteScreenModel)
            repository.setCanvasLayoutMode(snapshot.canvasLayoutMode)
            repository.setDPadStyle(snapshot.dPadStyle)
            repository.setQuadCornerButtons(snapshot.quadCornerButtons)
            repository.setGridSpacing(snapshot.gridSpacing)
            repository.setTransportBarConfig(snapshot.transportBarConfig.clamped())
            repository.setModeTabBarConfig(snapshot.modeTabBarConfig.clamped())
            repository.saveRemoteCanvasLayout(RemoteGridEngine.resolveNonOverlapping(snapshot.items))
        }
    }

    fun selectRemoteModel(model: RemoteScreenModel) {
        viewModelScope.launch {
            val s = uiState.value.settings
            val isGlass = s.uiStyle == UiStyle.LIQUID_GLASS
            var modelItems = RemoteGridEngine.itemsForModel(
                model = model,
                installedApps = uiState.value.allInstalledApps,
                isGlassStyle = isGlass,
            )
            if (s.modeTabBarConfig.isSplit) {
                modelItems = RemoteGridEngine.splitModeBarItems(
                    items = modelItems,
                    config = s.modeTabBarConfig,
                    showMediaTab = s.showMediaTab,
                    showNumpadTab = s.showNumpadTab,
                    isGlassStyle = isGlass,
                )
            }
            if (s.transportBarConfig.isSplit) {
                modelItems = RemoteGridEngine.splitTransportBarItems(
                    items = modelItems,
                    config = s.transportBarConfig,
                    isGlassStyle = isGlass,
                )
            }
            repository.setRemoteScreenModel(model)
            repository.saveRemoteCanvasLayout(modelItems)
        }
    }

    fun selectRemoteTheme(theme: RemoteSurfaceTheme) {
        viewModelScope.launch {
            repository.setRemoteSurfaceTheme(theme)
        }
    }

    fun selectDPadStyle(style: DPadStyle) {
        viewModelScope.launch {
            repository.setDPadStyle(style)
        }
    }

    fun updateQuadCornerButtons(corners: List<QuadCornerButton>) {
        viewModelScope.launch {
            repository.setQuadCornerButtons(corners)
        }
    }

    fun setGridSpacing(preset: GridSpacingPreset) {
        viewModelScope.launch {
            repository.setGridSpacing(preset)
        }
    }

    fun setCustomBackground(config: CustomBackgroundConfig) {
        viewModelScope.launch {
            repository.setCustomBackground(config)
        }
    }

    fun clearCustomBackground() {
        viewModelScope.launch {
            repository.clearCustomBackground()
        }
    }

    fun updateTransportBarConfig(config: TransportBarConfig) {
        viewModelScope.launch {
            repository.setTransportBarConfig(config.clamped())
        }
    }

    fun updateModeTabBarConfig(config: ModeTabBarConfig) {
        viewModelScope.launch {
            repository.setModeTabBarConfig(config.clamped())
        }
    }

    fun setShowMediaTab(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowMediaTab(enabled)
        }
    }

    fun setShowNumpadTab(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowNumpadTab(enabled)
        }
    }

    fun setEditorPanelDockPosition(position: com.example.jaasremote.domain.model.EditorPanelDockPosition) {
        viewModelScope.launch {
            repository.setEditorPanelDockPosition(position)
        }
    }

    fun setEditInspectorSplitFraction(fraction: Float) {
        viewModelScope.launch {
            repository.setEditInspectorSplitFraction(fraction)
        }
    }

    fun setEditInspectorOnStart(onStart: Boolean) {
        viewModelScope.launch {
            repository.setEditInspectorOnStart(onStart)
        }
    }

    fun setEditInspectorVerticalMode(verticalMode: Boolean?) {
        viewModelScope.launch {
            repository.setEditInspectorVerticalMode(verticalMode)
        }
    }

    fun setCanvasLayoutMode(mode: com.example.jaasremote.domain.model.CanvasLayoutMode) {
        viewModelScope.launch {
            repository.setCanvasLayoutMode(mode)
        }
    }

    fun resetBarsToDefault() {
        viewModelScope.launch {
            repository.resetBarsToDefault()
        }
    }

    fun resetCanvasLayout() {
        viewModelScope.launch {
            repository.setRemoteScreenModel(RemoteScreenModel.CLASSIC_TV)
            repository.setDPadStyle(DPadStyle.CLASSIC_CIRCLE)
            repository.setQuadCornerButtons(QuadCornerButton.defaults())
            repository.setGridSpacing(GridSpacingPreset.NORMAL)
            repository.setCanvasLayoutMode(com.example.jaasremote.domain.model.CanvasLayoutMode.GRID)
            repository.resetBarsToDefault()
            repository.clearRemoteCanvasLayout()
        }
    }

    fun executeCanvasItem(item: RemoteCanvasItem, onOpenAppsLibrary: () -> Unit) {
        executeCanvasAction(item.action, item.label, onOpenAppsLibrary)
    }

    fun executeCanvasAction(action: String, label: String, onOpenAppsLibrary: () -> Unit) {
        when {
            action.startsWith(RemoteGridEngine.ACTION_CMD_PREFIX) -> {
                val cmdName = action.removePrefix(RemoteGridEngine.ACTION_CMD_PREFIX)
                val cmd = runCatching { RemoteCommand.valueOf(cmdName) }.getOrNull() ?: return
                sendCommand(cmd, KeyAction.TAP)
            }
            action == RemoteGridEngine.NAV_KEYBOARD -> onKeyboardClicked()
            action == RemoteGridEngine.NAV_APPS -> onOpenAppsLibrary()
            action == RemoteGridEngine.NAV_TOUCHPAD -> setMode(RemoteMode.TOUCHPAD)
            action == RemoteGridEngine.NAV_MEDIA -> setMode(RemoteMode.MEDIA)
            action == RemoteGridEngine.NAV_NUMPAD -> setMode(RemoteMode.NUMPAD)
            action == RemoteGridEngine.NAV_VOICE -> onVoiceClicked()
            action.startsWith(RemoteGridEngine.ACTION_MACRO_PREFIX) -> {
                val macroId = action.removePrefix(RemoteGridEngine.ACTION_MACRO_PREFIX)
                val macro = uiState.value.activeInputProfile.customButtons.firstOrNull { it.id == macroId }
                if (macro != null && macro.isMacro) {
                    executeMacro(macro)
                } else {
                    _messages.tryEmit("Macro not found.")
                }
            }
            action.startsWith(RemoteGridEngine.ACTION_APP_PREFIX) -> {
                val pkg = action.removePrefix(RemoteGridEngine.ACTION_APP_PREFIX)
                launchAppByPackage(pkg, label)
            }
        }
    }
}
