package com.example.jaasremote.domain.connection

import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.RemoteTransport

/**
 * Pure, deterministic bidirectional failover policy between Bluetooth HID and Wi-Fi (ATV v2).
 *
 * Guarantees:
 *  - Anti-flapping cooldown ([DEFAULT_COOLDOWN_MS] = 12s) blocks automatic ping-pong loops.
 *  - Respects `autoSwitchEnabled = false` completely.
 *  - Never interrupts an active pairing prompt ([ConnectionState.PairingRequired] /
 *    [ConnectionState.PairingInProgress]).
 *  - Never interrupts a healthy in-progress Bluetooth handshake before timeout/failure.
 *  - Returns explicit, side-effect-free [Action] recommendations so callers stay testable.
 */
object TransportFailoverPolicy {
    const val DEFAULT_COOLDOWN_MS = 12_000L
    const val BT_CONNECT_TIMEOUT_FALLBACK_MS = 10_000L

    const val MSG_BT_TO_WIFI = "BT unavailable — switched to Wi-Fi"
    const val MSG_WIFI_TO_BT = "Wi-Fi lost — switched to Bluetooth"

    sealed class Action {
        data object None : Action()

        /** Silently start reconnecting the saved Wi-Fi TV host before switching transport. */
        data object TryWifiFallback : Action()

        /** Switch active transport to Wi-Fi immediately (Wi-Fi link is already live). */
        data class SwitchToWifi(val message: String = MSG_BT_TO_WIFI) : Action()

        /** Silently connect a paired Bluetooth HID host before switching transport. */
        data class TryBluetoothFallback(val targetAddress: String) : Action()

        /** Switch active transport to Bluetooth immediately (BT HID link is already live). */
        data class SwitchToBluetooth(val message: String = MSG_WIFI_TO_BT) : Action()
    }

    /** True when the cooldown window after the last automatic or manual switch is still active. */
    fun isInCooldown(
        nowMs: Long,
        lastSwitchMs: Long,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    ): Boolean {
        if (lastSwitchMs <= 0L) return false
        val elapsed = nowMs - lastSwitchMs
        return elapsed in 0L until cooldownMs
    }

    /** True when Bluetooth cannot currently serve HID and cannot recover on its own without user action/timeout. */
    fun isBluetoothUnavailable(
        bluetoothState: BluetoothHidState,
        btTimedOutOrFailed: Boolean,
    ): Boolean {
        if (bluetoothState.isConnected) return false
        if (btTimedOutOrFailed) return true
        if (!bluetoothState.hasBluetoothHardware ||
            !bluetoothState.supportsHidApi ||
            bluetoothState.oemHidSupported == false ||
            !bluetoothState.isBluetoothEnabled ||
            !bluetoothState.hasPermissions
        ) {
            return true
        }
        return when (bluetoothState.status) {
            BluetoothHidStatus.UNSUPPORTED_API,
            BluetoothHidStatus.NO_HARDWARE,
            BluetoothHidStatus.BLUETOOTH_DISABLED,
            BluetoothHidStatus.PERMISSION_REQUIRED,
            BluetoothHidStatus.UNAVAILABLE_OEM,
            BluetoothHidStatus.ERROR,
            -> true
            else -> false
        }
    }

    /** Resolves the best paired Bluetooth host address for Wi-Fi -> BT failover, if eligible. */
    fun eligibleBluetoothHost(bluetoothState: BluetoothHidState): String? {
        if (!bluetoothState.hasBluetoothHardware ||
            !bluetoothState.supportsHidApi ||
            bluetoothState.oemHidSupported == false ||
            !bluetoothState.isBluetoothEnabled ||
            !bluetoothState.hasPermissions
        ) {
            return null
        }
        return bluetoothState.connectedHost?.address?.takeIf { it.isNotBlank() }
            ?: bluetoothState.lastHostAddress?.takeIf { it.isNotBlank() }
            ?: bluetoothState.pairedHosts.firstOrNull { it.address.isNotBlank() }?.address
    }

    fun evaluate(
        autoSwitchEnabled: Boolean,
        activeTransport: RemoteTransport,
        bluetoothState: BluetoothHidState,
        connectionState: ConnectionState,
        hasSavedWifiDevice: Boolean,
        isWifiOnline: Boolean,
        nowMs: Long,
        lastSwitchMs: Long,
        btTimedOutOrFailed: Boolean = false,
        wifiReconnectFailed: Boolean = false,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    ): Action {
        if (!autoSwitchEnabled) return Action.None
        if (isInCooldown(nowMs, lastSwitchMs, cooldownMs)) return Action.None

        return when (activeTransport) {
            RemoteTransport.BLUETOOTH -> {
                if (bluetoothState.isConnected) return Action.None
                if (!hasSavedWifiDevice) return Action.None

                // Wait for an active BT handshake unless it already timed out or failed hard.
                val btHandshaking = bluetoothState.status == BluetoothHidStatus.CONNECTING ||
                    bluetoothState.status == BluetoothHidStatus.REGISTERING
                if (btHandshaking && !btTimedOutOrFailed) return Action.None

                if (!isBluetoothUnavailable(bluetoothState, btTimedOutOrFailed)) return Action.None

                if (connectionState is ConnectionState.Connected) {
                    Action.SwitchToWifi(MSG_BT_TO_WIFI)
                } else if (
                    isWifiOnline &&
                    connectionState !is ConnectionState.Connecting &&
                    connectionState !is ConnectionState.Reconnecting &&
                    connectionState !is ConnectionState.PairingRequired &&
                    connectionState !is ConnectionState.PairingInProgress
                ) {
                    Action.TryWifiFallback
                } else {
                    Action.None
                }
            }

            RemoteTransport.WIFI -> {
                if (connectionState is ConnectionState.Connected) return Action.None
                if (connectionState is ConnectionState.PairingRequired ||
                    connectionState is ConnectionState.PairingInProgress
                ) {
                    return Action.None
                }

                val wifiLost = wifiReconnectFailed ||
                    !isWifiOnline ||
                    connectionState is ConnectionState.Failed
                if (!wifiLost) return Action.None

                val targetBtAddress = eligibleBluetoothHost(bluetoothState) ?: return Action.None
                if (bluetoothState.isConnected) {
                    Action.SwitchToBluetooth(MSG_WIFI_TO_BT)
                } else if (
                    bluetoothState.status != BluetoothHidStatus.CONNECTING &&
                    bluetoothState.status != BluetoothHidStatus.REGISTERING
                ) {
                    Action.TryBluetoothFallback(targetBtAddress)
                } else {
                    Action.None
                }
            }
        }
    }
}
