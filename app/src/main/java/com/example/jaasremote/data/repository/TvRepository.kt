package com.example.jaasremote.data.repository

import com.example.jaasremote.data.discovery.TvDiscoveryManager
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.security.ClientCertificateStore
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.DiscoveredDevice
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.UiStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TvRepository @Inject constructor(
    private val preferencesStore: JaasPreferencesStore,
    private val connectionManager: TvConnectionManager,
    private val discoveryManager: TvDiscoveryManager,
    private val certificateStore: ClientCertificateStore,
    private val networkMonitor: NetworkMonitor,
) {
    val devices: Flow<List<TvDevice>> = preferencesStore.devicesFlow
    val settings: Flow<AppSettings> = preferencesStore.settingsFlow
    val connectionState: StateFlow<ConnectionState> = connectionManager.connectionState
    val imeState: StateFlow<ImeSessionState> = connectionManager.imeState
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = discoveryManager.devices
    val isScanning: StateFlow<Boolean> = discoveryManager.isScanning
    val isWifiOnline: StateFlow<Boolean> = networkMonitor.isWifiOrLanConnected

    val selectedDevice: Flow<TvDevice?> = combine(
        preferencesStore.devicesFlow,
        preferencesStore.settingsFlow,
    ) { list, prefs ->
        list.firstOrNull { it.id == prefs.selectedDeviceId } ?: list.firstOrNull()
    }

    fun startDiscovery() = discoveryManager.startScan()
    fun stopDiscovery() = discoveryManager.stopScan()

    suspend fun probeHost(host: String): TvDiscoveryManager.PortProbeResult =
        discoveryManager.probePorts(host)

    suspend fun saveAndSelectDevice(device: TvDevice, connectNow: Boolean = true) {
        preferencesStore.upsertDevice(device, select = true)
        if (connectNow) {
            connectionManager.connect(device, resetBackoff = true)
        }
    }

    suspend fun selectDevice(device: TvDevice) {
        preferencesStore.selectDevice(device.id)
        connectionManager.connect(device, resetBackoff = true)
    }

    suspend fun updateProtocolPreference(deviceId: String, protocolType: ProtocolType, updatedDevice: TvDevice?) {
        preferencesStore.updateDeviceProtocol(deviceId, protocolType)
        if (updatedDevice != null) {
            connectionManager.connect(
                device = updatedDevice.copy(preferredProtocol = protocolType),
                resetBackoff = true,
                reason = "user_explicit_protocol_change",
                explicitProtocolSwitch = true,
            )
        }
    }

    suspend fun forgetDevice(deviceId: String) {
        certificateStore.clearTrustedServerCert(deviceId)
        connectionManager.forgetDevice(deviceId)
        preferencesStore.removeDevice(deviceId)
    }

    fun autoConnectIfConfigured(device: TvDevice?) = connectionManager.autoConnectIfConfigured(device)
    fun reconnect() = connectionManager.retry()
    fun onAppResumed() = connectionManager.onAppResumed()
    suspend fun disconnect() = connectionManager.disconnect(manual = true)
    suspend fun pingActive(): Result<Long> = connectionManager.testActiveConnection()

    suspend fun submitPairingCode(code: String): Result<Unit> =
        connectionManager.submitPairingCode(code)

    suspend fun cancelPairing() = connectionManager.cancelPairing()

    suspend fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult =
        connectionManager.sendCommand(command, action)

    suspend fun sendImeText(text: String, replaceAll: Boolean = false): CommandResult =
        connectionManager.sendImeText(text, replaceAll)

    suspend fun setUiStyle(style: UiStyle) = preferencesStore.setUiStyle(style)
    suspend fun setAutoConnect(enabled: Boolean) = preferencesStore.setAutoConnect(enabled)
    suspend fun setAutoReconnect(enabled: Boolean) = preferencesStore.setAutoReconnect(enabled)
    suspend fun setVibrationEnabled(enabled: Boolean) = preferencesStore.setVibrationEnabled(enabled)
    suspend fun setKeepScreenOn(enabled: Boolean) = preferencesStore.setKeepScreenOn(enabled)
    suspend fun setTouchpadSensitivity(sensitivity: Float) = preferencesStore.setTouchpadSensitivity(sensitivity)
    suspend fun setShowFavoriteAppsStrip(enabled: Boolean) = preferencesStore.setShowFavoriteAppsStrip(enabled)
}
