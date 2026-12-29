package com.example.jaasremote

import com.example.jaasremote.domain.connection.TransportFailoverPolicy
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.BluetoothHostInfo
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransportFailoverPolicyTest {

    private val savedTv = TvDevice(
        id = "tv-1",
        name = "Mi Box 4K",
        host = "192.168.1.50",
        isPaired = true,
    )

    private val pairedHost = BluetoothHostInfo(
        address = "AA:BB:CC:DD:EE:FF",
        name = "Mi Box 4K",
        isConnected = false,
        isBonded = true,
    )

    private fun btDisabledState() = BluetoothHidState(
        status = BluetoothHidStatus.BLUETOOTH_DISABLED,
        hasBluetoothHardware = true,
        supportsHidApi = true,
        isBluetoothEnabled = false,
        hasPermissions = true,
        lastHostAddress = pairedHost.address,
        pairedHosts = listOf(pairedHost),
    )

    private fun btReadyDisconnectedState() = BluetoothHidState(
        status = BluetoothHidStatus.REGISTERED_DISCONNECTED,
        hasBluetoothHardware = true,
        supportsHidApi = true,
        isBluetoothEnabled = true,
        hasPermissions = true,
        isRegistered = true,
        lastHostAddress = pairedHost.address,
        pairedHosts = listOf(pairedHost),
    )

    private fun btConnectedState() = btReadyDisconnectedState().copy(
        status = BluetoothHidStatus.CONNECTED,
        connectedHost = pairedHost.copy(isConnected = true),
    )

    private fun wifiConnectedState() = ConnectionState.Connected(
        device = savedTv,
        protocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
        verifiedAtMs = 50_000L,
        latencyMs = 42L,
    )

    private fun wifiFailedState() = ConnectionState.Failed(
        device = savedTv,
        message = "Unreachable",
        protocolTried = ActiveProtocol.ANDROID_TV_REMOTE_V2,
    )

    @Test
    fun btUnavailable_withConnectedWifi_switchesImmediatelyToWifi() {
        val action = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.BLUETOOTH,
            bluetoothState = btDisabledState(),
            connectionState = wifiConnectedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = true,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
        )
        assertTrue(action is TransportFailoverPolicy.Action.SwitchToWifi)
        assertEquals(
            TransportFailoverPolicy.MSG_BT_TO_WIFI,
            (action as TransportFailoverPolicy.Action.SwitchToWifi).message,
        )
    }

    @Test
    fun btTimedOut_withSavedWifiHost_requestsSilentWifiFallback() {
        val action = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.BLUETOOTH,
            bluetoothState = btReadyDisconnectedState().copy(status = BluetoothHidStatus.CONNECTING),
            connectionState = ConnectionState.Disconnected,
            hasSavedWifiDevice = true,
            isWifiOnline = true,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
            btTimedOutOrFailed = true,
        )
        assertEquals(TransportFailoverPolicy.Action.TryWifiFallback, action)
    }

    @Test
    fun wifiLost_withPairedBtHostAndBtEnabled_requestsBluetoothFallback() {
        val action = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.WIFI,
            bluetoothState = btReadyDisconnectedState(),
            connectionState = wifiFailedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = false,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
            wifiReconnectFailed = true,
        )
        assertTrue(action is TransportFailoverPolicy.Action.TryBluetoothFallback)
        assertEquals(
            pairedHost.address,
            (action as TransportFailoverPolicy.Action.TryBluetoothFallback).targetAddress,
        )
    }

    @Test
    fun wifiLost_withConnectedBt_switchesImmediatelyToBluetooth() {
        val action = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.WIFI,
            bluetoothState = btConnectedState(),
            connectionState = wifiFailedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = false,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
            wifiReconnectFailed = true,
        )
        assertTrue(action is TransportFailoverPolicy.Action.SwitchToBluetooth)
        assertEquals(
            TransportFailoverPolicy.MSG_WIFI_TO_BT,
            (action as TransportFailoverPolicy.Action.SwitchToBluetooth).message,
        )
    }

    @Test
    fun cooldownWindow_blocksRepeatedAutoSwitching() {
        val blockedAt11s = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.BLUETOOTH,
            bluetoothState = btDisabledState(),
            connectionState = wifiConnectedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = true,
            nowMs = 21_999L,
            lastSwitchMs = 10_000L,
        )
        assertEquals(TransportFailoverPolicy.Action.None, blockedAt11s)

        val allowedAt12s = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.BLUETOOTH,
            bluetoothState = btDisabledState(),
            connectionState = wifiConnectedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = true,
            nowMs = 22_000L,
            lastSwitchMs = 10_000L,
        )
        assertTrue(allowedAt12s is TransportFailoverPolicy.Action.SwitchToWifi)
    }

    @Test
    fun autoSwitchDisabled_neverRecommendsSwitching() {
        val btToWifi = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = false,
            activeTransport = RemoteTransport.BLUETOOTH,
            bluetoothState = btDisabledState(),
            connectionState = wifiConnectedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = true,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
        )
        val wifiToBt = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = false,
            activeTransport = RemoteTransport.WIFI,
            bluetoothState = btConnectedState(),
            connectionState = wifiFailedState(),
            hasSavedWifiDevice = true,
            isWifiOnline = false,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
            wifiReconnectFailed = true,
        )
        assertEquals(TransportFailoverPolicy.Action.None, btToWifi)
        assertEquals(TransportFailoverPolicy.Action.None, wifiToBt)
    }

    @Test
    fun pairingInProgress_blocksWifiToBtFailover() {
        val action = TransportFailoverPolicy.evaluate(
            autoSwitchEnabled = true,
            activeTransport = RemoteTransport.WIFI,
            bluetoothState = btConnectedState(),
            connectionState = ConnectionState.PairingInProgress(savedTv),
            hasSavedWifiDevice = true,
            isWifiOnline = false,
            nowMs = 50_000L,
            lastSwitchMs = 0L,
            wifiReconnectFailed = true,
        )
        assertEquals(TransportFailoverPolicy.Action.None, action)
    }
}
