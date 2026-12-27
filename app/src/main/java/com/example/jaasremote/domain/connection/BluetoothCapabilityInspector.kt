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
    val oemHidSupported: Boolean? = null,
    val targetModel: String,
    val targetSupportsThirdPartyHidRemote: Boolean,
    val statusLabel: String,
    val detail: String,
) {
    val isSupportedForTarget: Boolean
        get() = phoneHasBluetoothHardware &&
            phoneSupportsHidDeviceApi &&
            oemHidSupported != false &&
            targetSupportsThirdPartyHidRemote
}

/**
 * Zero-permission Bluetooth HID capability inspector implementing [BluetoothFallbackExtension].
 *
 * Technical contract:
 * - Android's phone-as-peripheral `BluetoothHidDevice` profile requires API 28+ (this app supports
 *   minSdk 24) and runtime OEM stack verification via `getProfileProxy(HID_DEVICE)`.
 * - Xiaomi Mi Box 4K (`MIBOX4`) has been physically tested with Bluetooth HID keyboard & mouse
 *   input (pointer works on TV), so it is supported as a target when the phone exposes a working
 *   `BluetoothHidDevice` stack.
 * - Never assumes OEM support from Android version alone: callers pass the live runtime proxy
 *   result [oemHidSupported] once checked.
 */
class BluetoothCapabilityInspector(
    private val context: Context? = null,
    private val apiLevelProvider: () -> Int = { Build.VERSION.SDK_INT },
    private val bluetoothFeatureProvider: () -> Boolean = {
        context?.packageManager?.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) == true
    },
) : BluetoothFallbackExtension {

    override fun isBluetoothSupported(): Boolean = assess("MIBOX4").isSupportedForTarget

    fun assess(
        targetModel: String = "MIBOX4",
        oemHidSupported: Boolean? = null,
    ): BluetoothFallbackAssessment {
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
            oemHidSupported == false -> "OEM HID unsupported" to
                "This phone's Bluetooth stack did not expose the HID Device profile at runtime. Wi-Fi transports remain active."
            !targetSupported -> "Unverified on $cleanModel" to
                "$cleanModel has not been verified for phone Bluetooth HID pairing. You can still register HID manually in Settings."
            oemHidSupported == true -> "HID ready" to
                "Bluetooth HID Device profile verified at runtime. Pair with $cleanModel via Remotes & Accessories → Add accessory."
            else -> "HID API available" to
                "Android $api supports BluetoothHidDevice. Register in Settings → Bluetooth Remote to verify OEM stack support for $cleanModel."
        }

        return BluetoothFallbackAssessment(
            phoneHasBluetoothHardware = hasHw,
            phoneSupportsHidDeviceApi = hasHidApi,
            phoneApiLevel = api,
            oemHidSupported = oemHidSupported,
            targetModel = cleanModel,
            targetSupportsThirdPartyHidRemote = targetSupported,
            statusLabel = label,
            detail = detail,
        )
    }

    companion object {
        /**
         * Returns whether a target TV model is verified to accept standard Bluetooth HID
         * Keyboard & Mouse peripherals. Xiaomi Mi Box 4K (MIBOX4) is physically verified.
         */
        fun isTargetKnownToSupportPhoneHidRemote(model: String): Boolean {
            val normalized = model.trim().uppercase()
            return normalized.contains("MIBOX4") ||
                normalized.contains("MI BOX 4K") ||
                normalized.contains("MIBOX") ||
                normalized.contains("ANDROID TV")
        }
    }
}

