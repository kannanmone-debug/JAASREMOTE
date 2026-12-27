package com.example.jaasremote.domain.model

/** Active remote transport chosen by the user. Wi-Fi and Bluetooth stay completely independent. */
enum class RemoteTransport(val label: String, val shortLabel: String) {
    WIFI("Wi-Fi Remote", "Wi-Fi"),
    BLUETOOTH("Bluetooth Remote", "Bluetooth"),
}

/** Honest lifecycle state for Android's native BluetoothHidDevice profile (API 28+). */
enum class BluetoothHidStatus(val displayLabel: String, val isConnected: Boolean = false) {
    UNSUPPORTED_API("Requires Android 9+ (API 28)"),
    NO_HARDWARE("Bluetooth unavailable"),
    BLUETOOTH_DISABLED("Bluetooth is turned off"),
    PERMISSION_REQUIRED("Permission required"),
    UNAVAILABLE_OEM("OEM HID unsupported"),
    IDLE("Ready to register"),
    REGISTERING("Registering HID…"),
    REGISTERED_DISCONNECTED("Waiting for TV host"),
    CONNECTING("Connecting…"),
    CONNECTED("Connected · BT HID", isConnected = true),
    DISCONNECTING("Disconnecting…"),
    ERROR("HID error"),
}

/** Summary of a bonded/connected Bluetooth HID host (no pairing secrets ever stored). */
data class BluetoothHostInfo(
    val address: String,
    val name: String,
    val isConnected: Boolean = false,
    val isBonded: Boolean = false,
)

/** Live read-only state exposed by BluetoothHidManager to UI layers. */
data class BluetoothHidState(
    val status: BluetoothHidStatus = BluetoothHidStatus.IDLE,
    val apiLevel: Int = 0,
    val hasBluetoothHardware: Boolean = false,
    val supportsHidApi: Boolean = false,
    val oemHidSupported: Boolean? = null,
    val isBluetoothEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val isRegistered: Boolean = false,
    val isDiscoverable: Boolean = false,
    val connectedHost: BluetoothHostInfo? = null,
    val pairedHosts: List<BluetoothHostInfo> = emptyList(),
    val lastHostAddress: String? = null,
    val lastHostName: String? = null,
    val statusMessage: String = "Check capability to enable Bluetooth HID Remote.",
    val errorDetail: String? = null,
) {
    val canUseHid: Boolean
        get() = hasBluetoothHardware &&
            supportsHidApi &&
            oemHidSupported != false

    val isConnected: Boolean
        get() = status == BluetoothHidStatus.CONNECTED && connectedHost != null

    val isReadyForCommands: Boolean
        get() = isRegistered && isConnected
}

/** Standard mouse buttons encoded in the Mouse HID report (Report ID 1). */
object HidMouseButton {
    const val NONE = 0
    const val LEFT = 1
    const val RIGHT = 2
    const val MIDDLE = 4
}

/** Standard USB HID keyboard modifier bitmask (Report ID 2, byte 0). */
object HidKeyModifier {
    const val NONE = 0x00
    const val LEFT_CTRL = 0x01
    const val LEFT_SHIFT = 0x02
    const val LEFT_ALT = 0x04
    const val LEFT_GUI = 0x08
    const val RIGHT_CTRL = 0x10
    const val RIGHT_SHIFT = 0x20
    const val RIGHT_ALT = 0x40
    const val RIGHT_GUI = 0x80
}
