package com.example.jaasremote.domain.connection

import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteTransport

/** Capability category for strict dual-connection routing. */
enum class CommandRouteCategory {
    MOUSE_REPORT,
    PHYSICAL_KEY_REPORT,
    TV_CONTROL_COMMAND,
    APP_LAUNCH_OR_COMPANION,
    UNICODE_IME_TEXT,
    ASCII_TEXT,
}

/** Deterministic route outcome returned by [DualTransportRouter]. */
sealed class RouteDecision {
    data class UseWifi(val reason: String) : RouteDecision()
    data class UseBluetoothHid(val reason: String) : RouteDecision()
    data class Unavailable(val reason: String) : RouteDecision()
}

/**
 * Pure capability-based dual-connection router.
 *
 * Guarantees:
 *  - Never sends the same physical event through both transports simultaneously.
 *  - Mouse movement/clicks and physical HID key events route exclusively to Bluetooth HID when connected.
 *  - TV app launching and authenticated TV Companion features route exclusively to Wi-Fi.
 *  - Arbitrary Unicode / Malayalam text routes exclusively to Wi-Fi ATV v2 IME (honestly reports if unavailable).
 *  - If Bluetooth disconnects, Wi-Fi TV commands continue working seamlessly.
 *  - If Wi-Fi disconnects, Bluetooth Mouse & Keyboard reports continue working seamlessly.
 */
object DualTransportRouter {

    fun decide(
        category: CommandRouteCategory,
        preferredTransport: RemoteTransport,
        wifiConnected: Boolean,
        wifiProtocol: ActiveProtocol?,
        bluetoothReady: Boolean,
        hasActiveImeFocus: Boolean = false,
        command: RemoteCommand? = null,
    ): RouteDecision = when (category) {
        CommandRouteCategory.MOUSE_REPORT -> {
            if (bluetoothReady) {
                RouteDecision.UseBluetoothHid("Mouse reports require Bluetooth HID.")
            } else {
                RouteDecision.Unavailable("Connect Bluetooth Remote in Settings to use the mouse pointer.")
            }
        }

        CommandRouteCategory.PHYSICAL_KEY_REPORT -> {
            if (bluetoothReady) {
                RouteDecision.UseBluetoothHid("Physical HID key routed over Bluetooth.")
            } else {
                RouteDecision.Unavailable("Bluetooth HID is not connected for physical key events.")
            }
        }

        CommandRouteCategory.APP_LAUNCH_OR_COMPANION -> {
            if (wifiConnected) {
                RouteDecision.UseWifi("TV apps & Companion require Wi-Fi.")
            } else {
                RouteDecision.Unavailable("Wi-Fi connection required to launch TV apps (not supported over Bluetooth HID).")
            }
        }

        CommandRouteCategory.UNICODE_IME_TEXT -> {
            if (!wifiConnected) {
                RouteDecision.Unavailable(
                    "Malayalam / Unicode text requires Wi-Fi ATV v2 IME (Bluetooth HID only sends ASCII scancodes).",
                )
            } else if (wifiProtocol != ActiveProtocol.ANDROID_TV_REMOTE_V2) {
                RouteDecision.Unavailable(
                    "Unicode text requires Android TV Remote v2 IME (not supported over ${wifiProtocol?.shortLabel ?: "current protocol"}).",
                )
            } else if (!hasActiveImeFocus) {
                RouteDecision.Unavailable(
                    "Open a search box on your TV first, then type and send text.",
                )
            } else {
                RouteDecision.UseWifi("Unicode text routed to Wi-Fi ATV v2 IME.")
            }
        }

        CommandRouteCategory.ASCII_TEXT -> when (preferredTransport) {
            RemoteTransport.BLUETOOTH -> {
                if (bluetoothReady) RouteDecision.UseBluetoothHid("ASCII text routed via Bluetooth HID keyboard.")
                else if (wifiConnected && wifiProtocol == ActiveProtocol.ANDROID_TV_REMOTE_V2) {
                    RouteDecision.UseWifi("Bluetooth disconnected; using Wi-Fi ATV v2 IME.")
                } else {
                    RouteDecision.Unavailable("Connect Bluetooth HID or Wi-Fi ATV v2 to type text.")
                }
            }
            RemoteTransport.WIFI -> {
                if (wifiConnected && wifiProtocol == ActiveProtocol.ANDROID_TV_REMOTE_V2 && hasActiveImeFocus) {
                    RouteDecision.UseWifi("ASCII text routed via Wi-Fi ATV v2 IME.")
                } else if (bluetoothReady) {
                    RouteDecision.UseBluetoothHid("No active TV IME focus; routing ASCII text via Bluetooth HID keyboard.")
                } else if (wifiConnected && wifiProtocol == ActiveProtocol.ANDROID_TV_REMOTE_V2) {
                    RouteDecision.Unavailable("Open a search box on your TV first, or connect Bluetooth HID keyboard.")
                } else {
                    RouteDecision.Unavailable("Connect Wi-Fi ATV v2 or Bluetooth HID to type text.")
                }
            }
        }

        CommandRouteCategory.TV_CONTROL_COMMAND -> when (preferredTransport) {
            RemoteTransport.BLUETOOTH -> {
                if (bluetoothReady) {
                    if (command == RemoteCommand.VOICE) {
                        RouteDecision.Unavailable("Voice audio streaming is not supported over Bluetooth HID.")
                    } else {
                        RouteDecision.UseBluetoothHid("Command routed via preferred Bluetooth HID transport.")
                    }
                } else if (wifiConnected) {
                    RouteDecision.UseWifi("Bluetooth disconnected; continuing seamlessly via Wi-Fi.")
                } else {
                    RouteDecision.Unavailable("Neither Bluetooth HID nor Wi-Fi TV connection is active.")
                }
            }
            RemoteTransport.WIFI -> {
                if (wifiConnected) {
                    RouteDecision.UseWifi("Command routed via preferred Wi-Fi transport.")
                } else if (bluetoothReady && command != RemoteCommand.VOICE) {
                    RouteDecision.UseBluetoothHid("Wi-Fi disconnected; continuing seamlessly via Bluetooth HID.")
                } else {
                    RouteDecision.Unavailable("Neither Wi-Fi nor Bluetooth HID connection is active.")
                }
            }
        }
    }
}
