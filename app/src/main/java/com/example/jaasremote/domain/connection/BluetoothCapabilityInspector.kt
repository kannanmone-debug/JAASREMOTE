package com.example.jaasremote.domain.connection

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.jaasremote.domain.extension.BluetoothFallbackExtension

/**
 * Result of inspecting real phone + target TV Bluetooth HID remote-control capability.
 * Strictly read-only and requires ZERO Bluetooth permissions.
 */
data class BluetoothFallbackAssessment(
    val phoneHasBluetoothHardware: Boolean,
    val phoneSupportsHidDeviceApi: Boolean,
    val phoneApiLevel: Int,
    val targetModel: String,
    val targetSupportsThirdPartyHidRemote: Boolean,
    val statusLabel: String,
    val detail: String,
) {
    val isSupportedForTarget: Boolean
        get() = phoneHasBluetoothHardware && phoneSupportsHidDeviceApi && targetSupportsThirdPartyHidRemote
}

/**
 * Real, zero-permission Bluetooth HID capability inspector implementing [BluetoothFallbackExtension].
 *
 * Technical finding (P5.1):
 * - Android's phone-as-peripheral `BluetoothHidDevice` profile requires API 28+ (this app supports
 *   minSdk 24), relies on OEM Bluetooth stacks exposing HID SDP registration, and requires the
 *   target TV to actively accept a phone as a Bluetooth HID Host keyboard/remote.
 * - Xiaomi Mi Box 4K (`MIBOX4`) exposes no documented, reliable pairing path for third-party
 *   Android phone apps acting as a Bluetooth HID remote (unlike its official Wi-Fi Android TV
 *   Remote Protocol v2 on TLS 6466/6467).
 * - Therefore, Bluetooth fallback is honestly marked unsupported for `MIBOX4`, zero `BLUETOOTH_*`
 *   permissions are requested, and the hardened Wi-Fi transports remain authoritative.
 */
class BluetoothCapabilityInspector(
    private val context: Context? = null,
    private val apiLevelProvider: () -> Int = { Build.VERSION.SDK_INT },
    private val bluetoothFeatureProvider: () -> Boolean = {
        context?.packageManager?.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) == true
    },
) : BluetoothFallbackExtension {

    override fun isBluetoothSupported(): Boolean = assess("MIBOX4").isSupportedForTarget

    fun assess(targetModel: String = "MIBOX4"): BluetoothFallbackAssessment {
        val api = apiLevelProvider()
        val hasHw = bluetoothFeatureProvider()
        val hasHidApi = api >= Build.VERSION_CODES.P
        val cleanModel = targetModel.trim().ifBlank { "MIBOX4" }
        val targetSupported = isTargetKnownToSupportPhoneHidRemote(cleanModel)

        val (label, detail) = when {
            !hasHw -> "Unavailable on this phone" to
                "No Bluetooth adapter detected. Using local Wi-Fi (ATV v2 / MiLink)."
            !hasHidApi -> "Requires Android 9+ (API 28)" to
                "This device runs API $api, which lacks BluetoothHidDevice. Using Wi-Fi transports."
            !targetSupported -> "Unsupported on $cleanModel" to
                "$cleanModel does not expose a documented Bluetooth HID remote pairing path for phone apps. " +
                "Wi-Fi (sticky ATV v2 / MiLink) remains active with zero extra Bluetooth permissions."
            else -> "Not configured" to
                "Wi-Fi (ATV v2 / MiLink) remains primary and will not be interrupted."
        }

        return BluetoothFallbackAssessment(
            phoneHasBluetoothHardware = hasHw,
            phoneSupportsHidDeviceApi = hasHidApi,
            phoneApiLevel = api,
            targetModel = cleanModel,
            targetSupportsThirdPartyHidRemote = targetSupported,
            statusLabel = label,
            detail = detail,
        )
    }

    companion object {
        /**
         * Conservative allowlist of TV targets verified to expose a documented, reliable
         * third-party phone Bluetooth HID remote-control pairing flow.
         * Xiaomi Mi Box 4K (MIBOX4) is intentionally excluded after P5.1 investigation.
         */
        fun isTargetKnownToSupportPhoneHidRemote(model: String): Boolean {
            return false
        }
    }
}
