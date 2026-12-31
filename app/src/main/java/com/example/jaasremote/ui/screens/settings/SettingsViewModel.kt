package com.example.jaasremote.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.UiStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val selectedDevice: TvDevice? = null,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val bluetoothState: BluetoothHidState = BluetoothHidState(),
    val statusNote: String? = null,
    val isTesting: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: TvRepository,
) : ViewModel() {

    private val _statusNote = MutableStateFlow<String?>(null)
    private val _isTesting = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.settings,
        repository.selectedDevice,
        repository.connectionState,
        _statusNote,
        _isTesting,
    ) { settings, selected, connState, note, testing ->
        SettingsUiState(
            settings = settings,
            selectedDevice = selected,
            connectionState = connState,
            statusNote = note,
            isTesting = testing,
        )
    }.combine(repository.bluetoothState) { state, btState ->
        state.copy(bluetoothState = btState)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setUiStyle(style: UiStyle) {
        viewModelScope.launch { repository.setUiStyle(style) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
            val currentSurface = uiState.value.settings.remoteSurfaceTheme
            when (mode) {
                AppThemeMode.LIGHT -> if (currentSurface.isDark) {
                    repository.setRemoteSurfaceTheme(RemoteSurfaceTheme.LIGHT_FROST)
                }
                AppThemeMode.DARK -> if (!currentSurface.isDark) {
                    repository.setRemoteSurfaceTheme(RemoteSurfaceTheme.MIDNIGHT_OLED)
                }
                AppThemeMode.SYSTEM -> Unit
            }
        }
    }

    fun setPreferredTransport(transport: RemoteTransport) {
        viewModelScope.launch { repository.setPreferredTransport(transport) }
    }

    fun setRemoteScreenModel(model: RemoteScreenModel) {
        viewModelScope.launch {
            val isGlass = uiState.value.settings.uiStyle == UiStyle.LIQUID_GLASS
            repository.setRemoteScreenModel(model)
            repository.saveRemoteCanvasLayout(
                RemoteGridEngine.itemsForModel(model = model, isGlassStyle = isGlass),
            )
        }
    }

    fun setRemoteSurfaceTheme(theme: RemoteSurfaceTheme) {
        viewModelScope.launch { repository.setRemoteSurfaceTheme(theme) }
    }

    fun setDPadStyle(style: DPadStyle) {
        viewModelScope.launch { repository.setDPadStyle(style) }
    }

    fun setGridSpacing(preset: GridSpacingPreset) {
        viewModelScope.launch { repository.setGridSpacing(preset) }
    }

    fun setCustomBackground(config: CustomBackgroundConfig) {
        viewModelScope.launch { repository.setCustomBackground(config) }
    }

    fun clearCustomBackground() {
        viewModelScope.launch { repository.clearCustomBackground() }
    }

    // --- Bluetooth HID Remote Actions ---
    fun bluetoothRequiredPermissions(): Array<String> = repository.bluetoothRequiredPermissions()
    fun buildBluetoothDiscoverableIntent(durationSeconds: Int = 120) =
        repository.buildBluetoothDiscoverableIntent(durationSeconds)
    fun onBluetoothDiscoverableResult(granted: Boolean) =
        repository.onBluetoothDiscoverableResult(granted)

    fun refreshBluetoothCapability() {
        repository.refreshBluetoothCapability(resetOemCache = true)
    }

    fun registerBluetoothHid() {
        viewModelScope.launch {
            val res = repository.registerBluetoothHid()
            if (res.isFailure) {
                _statusNote.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun retryRegisterBluetoothHid() {
        viewModelScope.launch {
            val res = repository.retryRegisterBluetoothHid()
            if (res.isFailure) {
                _statusNote.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun unregisterBluetoothHid() {
        viewModelScope.launch {
            repository.unregisterBluetoothHid()
        }
    }

    fun connectBluetoothHost(address: String) {
        viewModelScope.launch {
            val res = repository.connectBluetoothHost(address)
            if (res.isFailure) {
                _statusNote.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun reconnectLastBluetoothHost() {
        viewModelScope.launch {
            val res = repository.reconnectLastBluetoothHost()
            if (res.isFailure) {
                _statusNote.value = res.exceptionOrNull()?.message
            }
        }
    }

    fun disconnectBluetoothHost() {
        viewModelScope.launch {
            repository.disconnectBluetoothHost()
        }
    }

    fun refreshBluetoothBondedHosts() {
        repository.refreshBluetoothBondedHosts()
    }

    fun setAutoConnect(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoConnect(enabled) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoReconnect(enabled) }
    }

    fun setAutoSwitchTransport(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoSwitchTransport(enabled) }
    }

    fun setVibration(enabled: Boolean) {
        viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        viewModelScope.launch { repository.setHapticIntensity(intensity) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { repository.setKeepScreenOn(enabled) }
    }

    fun setShowFavoriteAppsStrip(enabled: Boolean) {
        viewModelScope.launch { repository.setShowFavoriteAppsStrip(enabled) }
    }

    fun setUsePhoneVolumeKeys(enabled: Boolean) {
        viewModelScope.launch { repository.setUsePhoneVolumeKeys(enabled) }
    }

    fun setShowMediaTab(enabled: Boolean) {
        viewModelScope.launch { repository.setShowMediaTab(enabled) }
    }

    fun setShowNumpadTab(enabled: Boolean) {
        viewModelScope.launch { repository.setShowNumpadTab(enabled) }
    }

    fun setProtocolPreference(protocolType: ProtocolType) {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            _statusNote.value = "Switching method to ${protocolType.name}…"
            repository.updateProtocolPreference(device.id, protocolType, device)
        }
    }

    fun testConnection() {
        val device = uiState.value.selectedDevice
        if (device == null) {
            _statusNote.value = "No TV selected to test."
            return
        }
        viewModelScope.launch {
            _isTesting.value = true
            val probe = repository.probeHost(device.host)
            val pingMs = if (uiState.value.connectionState.isConnected) {
                repository.pingActive().getOrNull()
            } else null
            _isTesting.value = false
            _statusNote.value = buildString {
                if (probe.isAnyOpen) {
                    append("Ports reachable: ${probe.summary()}")
                } else {
                    append("No remote ports responded at ${device.host}.")
                }
                if (pingMs != null) {
                    append(" · Live ping ${pingMs}ms")
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            repository.disconnect()
            _statusNote.value = "Disconnected from TV."
        }
    }

    fun reconnect() {
        repository.reconnect()
        _statusNote.value = "Reconnecting…"
    }

    fun forgetSelectedDevice() {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            repository.forgetDevice(device.id)
            _statusNote.value = "Removed ${device.name} and cleared its saved trust certificate."
        }
    }
}
