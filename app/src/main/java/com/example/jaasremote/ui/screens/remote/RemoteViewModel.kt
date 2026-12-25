package com.example.jaasremote.ui.screens.remote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomButtonAction
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.TvDevice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    val isWifiOnline: Boolean = true,
    val pairingError: String? = null,
    val activeMode: RemoteMode = RemoteMode.REMOTE,
    val imeState: ImeSessionState = ImeSessionState(),
    val favoriteApps: List<TvAppItem> = emptyList(),
    val launchingAppPackage: String? = null,
    val profiles: List<RemoteProfile> = RemoteProfile.builtInDefaults(),
    val activeProfile: RemoteProfile = RemoteProfile.builtInDefaults().first(),
    val customButtons: List<CustomButtonDefinition> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RemoteViewModel @Inject constructor(
    private val repository: TvRepository,
    private val appLibraryRepository: TvAppLibraryRepository,
    private val customizationRepository: CustomizationRepository,
) : ViewModel() {

    private val _pairingError = MutableStateFlow<String?>(null)
    private val _activeMode = MutableStateFlow(RemoteMode.REMOTE)
    private val _launchingAppPackage = MutableStateFlow<String?>(null)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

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
        repository.settings,
        repository.devices,
        repository.selectedDevice,
        repository.connectionState,
        repository.isWifiOnline,
    ) { settings, devices, selected, connState, wifiOnline ->
        RemoteUiState(
            settings = settings,
            devices = devices,
            selectedDevice = selected,
            connectionState = connState,
            isWifiOnline = wifiOnline,
            pairingError = _pairingError.value,
            activeMode = _activeMode.value,
            imeState = repository.imeState.value,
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
        state.copy(
            pairingError = extras.pairingError,
            activeMode = extras.activeMode,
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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemoteUiState(),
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
        }
        // Trigger non-blocking auto-connect immediately after loading saved device.
        viewModelScope.launch {
            val savedDevice = repository.selectedDevice.first()
            repository.autoConnectIfConfigured(savedDevice)
            if (savedDevice != null) {
                appLibraryRepository.autoSyncIfStale(savedDevice.id, savedDevice.host)
            }
        }
    }

    fun onAppResumed() {
        repository.onAppResumed()
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            customizationRepository.selectProfile(profileId)
        }
    }

    fun executeCustomButton(button: CustomButtonDefinition, isLongPress: Boolean) {
        val action = if (isLongPress) button.longPressAction else button.tapAction
        val targetPkg = if (isLongPress) button.longPressAppPackage else button.tapAppPackage
        when {
            action == CustomButtonAction.NONE -> Unit
            action.isLaunchApp -> {
                if (targetPkg.isNullOrBlank()) {
                    _messages.tryEmit("No app assigned to \"${button.name}\".")
                    return
                }
                val deviceId = uiState.value.selectedDevice?.id ?: run {
                    _messages.tryEmit("No TV selected.")
                    return
                }
                viewModelScope.launch {
                    val matched = allTvAppsFlow.first().firstOrNull { it.packageName == targetPkg }
                        ?: uiState.value.favoriteApps.firstOrNull { it.packageName == targetPkg }
                    if (matched == null) {
                        _messages.tryEmit("App is not available in your TV App Library yet.")
                        return@launch
                    }
                    _launchingAppPackage.value = matched.packageName
                    val res = appLibraryRepository.launchApp(deviceId, matched)
                    _launchingAppPackage.value = null
                    if (res.isFailure) {
                        _messages.tryEmit(res.exceptionOrNull()?.message ?: "Could not launch ${matched.effectiveLabel}.")
                    }
                }
            }
            action.remoteCommand != null -> sendCommand(action.remoteCommand, KeyAction.TAP)
        }
    }

    fun launchFavoriteApp(app: TvAppItem) {
        val deviceId = uiState.value.selectedDevice?.id ?: return
        if (_launchingAppPackage.value != null) return
        viewModelScope.launch {
            _launchingAppPackage.value = app.packageName
            val res = appLibraryRepository.launchApp(deviceId, app)
            _launchingAppPackage.value = null
            if (res.isFailure) {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Could not launch ${app.effectiveLabel}.")
            }
        }
    }

    fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP) {
        viewModelScope.launch {
            if (command == RemoteCommand.VOICE) {
                _messages.tryEmit("Voice audio streaming (PCM 8kHz) is not included yet in P2. Use the Keyboard tab to search.")
                return@launch
            }
            when (val result = repository.sendCommand(command, action)) {
                is CommandResult.Success -> Unit
                is CommandResult.Unsupported -> {
                    _messages.tryEmit("${result.command.label} is not supported over ${result.protocolName}.")
                }
                is CommandResult.UnsupportedText -> {
                    _messages.tryEmit(result.reason)
                }
                is CommandResult.NotConnected -> {
                    _messages.tryEmit(result.reason)
                }
                is CommandResult.Error -> {
                    _messages.tryEmit(result.message)
                }
            }
        }
    }

    fun setMode(mode: RemoteMode) {
        _activeMode.value = mode
    }

    fun sendImeText(text: String, replaceAll: Boolean) {
        viewModelScope.launch {
            when (val result = repository.sendImeText(text, replaceAll)) {
                is CommandResult.Success -> Unit
                is CommandResult.UnsupportedText -> _messages.tryEmit(result.reason)
                is CommandResult.Unsupported -> _messages.tryEmit("Text input is not supported over ${result.protocolName}.")
                is CommandResult.NotConnected -> _messages.tryEmit(result.reason)
                is CommandResult.Error -> _messages.tryEmit(result.message)
            }
        }
    }

    fun clearImeField() {
        sendImeText(text = "", replaceAll = true)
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
        _messages.tryEmit("Voice audio streaming (PCM 8kHz) is not included yet in P2. Use the Keyboard tab to search.")
    }

    fun selectDevice(device: TvDevice) {
        viewModelScope.launch {
            repository.selectDevice(device)
            appLibraryRepository.autoSyncIfStale(device.id, device.host)
        }
    }

    fun retryConnection() {
        repository.reconnect()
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
}
