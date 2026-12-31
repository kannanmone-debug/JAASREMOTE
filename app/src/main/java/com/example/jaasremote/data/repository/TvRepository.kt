package com.example.jaasremote.data.repository

import com.example.jaasremote.data.discovery.TvDiscoveryManager
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.HydratedAppPreferences
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidManager
import com.example.jaasremote.data.security.ClientCertificateStore
import com.example.jaasremote.domain.connection.CommandRouteCategory
import com.example.jaasremote.domain.connection.DualTransportRouter
import com.example.jaasremote.domain.connection.RouteDecision
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.DiscoveredDevice
import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.EditorPanelDockPosition
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.HidKeyModifier
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.QuadCornerButton
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TransportBarConfig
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
    private val bluetoothHidManager: BluetoothHidManager,
) {
    val devices: Flow<List<TvDevice>> = preferencesStore.devicesFlow
    val settings: Flow<AppSettings> = preferencesStore.settingsFlow
    val hydratedPreferences: Flow<HydratedAppPreferences> = preferencesStore.hydratedPreferencesFlow
    val remoteCanvasLayout: Flow<List<RemoteCanvasItem>> = preferencesStore.remoteCanvasLayoutFlow
    val connectionState: StateFlow<ConnectionState> = connectionManager.connectionState
    val bluetoothState: StateFlow<BluetoothHidState> = bluetoothHidManager.state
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
    fun onAppStopped() = connectionManager.onAppStopped()
    fun onAppDestroyed() = connectionManager.onAppDestroyed()
    suspend fun disconnect() = connectionManager.disconnect(manual = true)
    suspend fun pingActive(): Result<Long> = connectionManager.testActiveConnection()

    suspend fun submitPairingCode(code: String): Result<Unit> =
        connectionManager.submitPairingCode(code)

    suspend fun cancelPairing() = connectionManager.cancelPairing()

    suspend fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult =
        connectionManager.sendCommand(command, action)

    suspend fun sendImeText(text: String, replaceAll: Boolean = false): CommandResult =
        connectionManager.sendImeText(text, replaceAll)

    suspend fun requestImeFocus(): CommandResult =
        connectionManager.requestImeFocus()

    // --- Independent Bluetooth HID Remote Transport ---
    fun bluetoothRequiredPermissions(): Array<String> = bluetoothHidManager.requiredPermissions()
    fun refreshBluetoothCapability(resetOemCache: Boolean = false): BluetoothHidState =
        bluetoothHidManager.refreshCapability(resetOemCache = resetOemCache)
    fun buildBluetoothDiscoverableIntent(durationSeconds: Int = 120) =
        bluetoothHidManager.buildDiscoverableIntent(durationSeconds)
    fun onBluetoothDiscoverableResult(granted: Boolean) =
        bluetoothHidManager.onDiscoverableResult(granted)
    fun refreshBluetoothBondedHosts() = bluetoothHidManager.refreshBondedHosts()
    suspend fun registerBluetoothHid(): Result<Unit> = bluetoothHidManager.registerHidDevice()
    suspend fun retryRegisterBluetoothHid(): Result<Unit> = bluetoothHidManager.retryRegisterHidDevice()
    suspend fun ensureBluetoothRegisteredAndConnect(address: String? = null): Result<Unit> =
        bluetoothHidManager.ensureRegisteredAndConnect(address)
    suspend fun unregisterBluetoothHid() = bluetoothHidManager.unregisterHidDevice()
    suspend fun connectBluetoothHost(address: String): Result<Unit> = bluetoothHidManager.ensureRegisteredAndConnect(address)
    suspend fun reconnectLastBluetoothHost(): Result<Unit> = bluetoothHidManager.reconnectLastHost()
    suspend fun disconnectBluetoothHost() = bluetoothHidManager.disconnectHost()
    suspend fun sendBluetoothCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult =
        bluetoothHidManager.sendCommand(command, action)
    suspend fun sendBluetoothText(text: String): CommandResult = bluetoothHidManager.sendText(text)
    fun enqueueBluetoothMouseMove(dx: Int, dy: Int, wheel: Int = 0) =
        bluetoothHidManager.enqueueMouseMove(dx, dy, wheel)
    suspend fun sendBluetoothMouseMove(dx: Int, dy: Int, wheel: Int = 0): CommandResult =
        bluetoothHidManager.sendMouseMove(dx, dy, wheel)
    suspend fun sendBluetoothMouseClick(button: Int = HidMouseButton.LEFT): CommandResult =
        bluetoothHidManager.sendMouseClick(button)
    suspend fun setBluetoothMouseButtonHeld(button: Int, held: Boolean): CommandResult =
        bluetoothHidManager.setMouseButtonHeld(button, held)
    suspend fun sendBluetoothMouseScroll(wheelDelta: Int): CommandResult =
        bluetoothHidManager.sendMouseScroll(wheelDelta)
    suspend fun sendBluetoothKeyboardKey(
        usage: Int,
        modifiers: Int = HidKeyModifier.NONE,
        action: KeyAction = KeyAction.TAP,
    ): CommandResult = bluetoothHidManager.sendKeyboardKey(usage, modifiers, action)
    fun releaseAllBluetoothInputs() = bluetoothHidManager.releaseAllKeysAndButtons()

    suspend fun sendRoutedVolumeCommand(
        command: RemoteCommand,
        preferredTransport: RemoteTransport,
    ): CommandResult {
        val wifiConn = connectionState.value
        val decision = DualTransportRouter.decide(
            category = CommandRouteCategory.TV_CONTROL_COMMAND,
            preferredTransport = preferredTransport,
            wifiConnected = wifiConn.isConnected,
            wifiProtocol = (wifiConn as? ConnectionState.Connected)?.protocol,
            bluetoothReady = bluetoothState.value.isConnected,
            hasActiveImeFocus = imeState.value.isActive,
            command = command,
        )
        return when (decision) {
            is RouteDecision.UseWifi -> sendCommand(command, KeyAction.TAP)
            is RouteDecision.UseBluetoothHid -> sendBluetoothCommand(command, KeyAction.TAP)
            is RouteDecision.Unavailable -> CommandResult.NotConnected(decision.reason)
        }
    }

    suspend fun setUiStyle(style: UiStyle) = preferencesStore.setUiStyle(style)
    suspend fun setThemeMode(mode: AppThemeMode) = preferencesStore.setThemeMode(mode)
    suspend fun setPreferredTransport(transport: RemoteTransport) = preferencesStore.setPreferredTransport(transport)
    suspend fun setAutoConnect(enabled: Boolean) = preferencesStore.setAutoConnect(enabled)
    suspend fun setAutoReconnect(enabled: Boolean) = preferencesStore.setAutoReconnect(enabled)
    suspend fun setAutoSwitchTransport(enabled: Boolean) = preferencesStore.setAutoSwitchTransport(enabled)
    suspend fun setVibrationEnabled(enabled: Boolean) = preferencesStore.setVibrationEnabled(enabled)
    suspend fun setHapticIntensity(intensity: com.example.jaasremote.domain.model.HapticIntensity) =
        preferencesStore.setHapticIntensity(intensity)
    suspend fun setKeepScreenOn(enabled: Boolean) = preferencesStore.setKeepScreenOn(enabled)
    suspend fun setTouchpadSensitivity(sensitivity: Float) = preferencesStore.setTouchpadSensitivity(sensitivity)
    suspend fun setShowFavoriteAppsStrip(enabled: Boolean) = preferencesStore.setShowFavoriteAppsStrip(enabled)
    suspend fun setUsePhoneVolumeKeys(enabled: Boolean) = preferencesStore.setUsePhoneVolumeKeys(enabled)
    suspend fun saveRemoteCanvasLayout(items: List<RemoteCanvasItem>) = preferencesStore.saveRemoteCanvasLayout(items)
    suspend fun clearRemoteCanvasLayout() = preferencesStore.clearRemoteCanvasLayout()
    suspend fun setShowMediaTab(enabled: Boolean) = preferencesStore.setShowMediaTab(enabled)
    suspend fun setShowNumpadTab(enabled: Boolean) = preferencesStore.setShowNumpadTab(enabled)
    suspend fun setRemoteScreenModel(model: RemoteScreenModel) = preferencesStore.setRemoteScreenModel(model)
    suspend fun setRemoteSurfaceTheme(theme: RemoteSurfaceTheme) = preferencesStore.setRemoteSurfaceTheme(theme)
    suspend fun setDPadStyle(style: DPadStyle) = preferencesStore.setDPadStyle(style)
    suspend fun setQuadCornerButtons(corners: List<QuadCornerButton>) = preferencesStore.setQuadCornerButtons(corners)
    suspend fun setGridSpacing(preset: GridSpacingPreset) = preferencesStore.setGridSpacing(preset)
    suspend fun setCustomBackground(config: CustomBackgroundConfig) = preferencesStore.setCustomBackground(config)
    suspend fun clearCustomBackground() = preferencesStore.clearCustomBackground()
    suspend fun setTransportBarConfig(config: TransportBarConfig) = preferencesStore.setTransportBarConfig(config)
    suspend fun setModeTabBarConfig(config: ModeTabBarConfig) = preferencesStore.setModeTabBarConfig(config)
    suspend fun setEditorPanelDockPosition(position: EditorPanelDockPosition) = preferencesStore.setEditorPanelDockPosition(position)
    suspend fun setEditInspectorSplitFraction(fraction: Float) = preferencesStore.setEditInspectorSplitFraction(fraction)
    suspend fun setEditInspectorOnStart(onStart: Boolean) = preferencesStore.setEditInspectorOnStart(onStart)
    suspend fun setEditInspectorVerticalMode(verticalMode: Boolean?) = preferencesStore.setEditInspectorVerticalMode(verticalMode)
    suspend fun setCanvasLayoutMode(mode: CanvasLayoutMode) = preferencesStore.setCanvasLayoutMode(mode)
    suspend fun resetBarsToDefault() = preferencesStore.resetBarsToDefault()
}
