package com.example.jaasremote.domain.model

enum class ProtocolType {
    AUTO,
    MILINK,
    ANDROID_TV_REMOTE_V2,
}

enum class ActiveProtocol(val displayName: String, val shortLabel: String) {
    MILINK("Xiaomi MiLink (TCP 6091)", "MiLink"),
    ANDROID_TV_REMOTE_V2("Android TV Remote v2 (TLS 6466)", "ATV v2"),
}

enum class UiStyle {
    CLASSIC,
    LIQUID_GLASS,
}

data class TvDevice(
    val id: String,
    val name: String,
    val host: String,
    val model: String = "MIBOX4",
    val preferredProtocol: ProtocolType = ProtocolType.AUTO,
    val miLinkPort: Int = DEFAULT_MILINK_PORT,
    val remotePort: Int = DEFAULT_REMOTE_PORT,
    val pairingPort: Int = DEFAULT_PAIRING_PORT,
    val isPaired: Boolean = false,
    val lastConnectedProtocol: ActiveProtocol? = null,
    val lastConnectedAtMs: Long = 0L,
) {
    companion object {
        const val DEFAULT_MILINK_PORT = 6091
        const val DEFAULT_REMOTE_PORT = 6466
        const val DEFAULT_PAIRING_PORT = 6467
    }
}

data class DiscoveredDevice(
    val id: String,
    val name: String,
    val host: String,
    val model: String,
    val supportsMiLink: Boolean,
    val supportsAndroidTvRemoteV2: Boolean,
    val source: String,
)

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/** User-selectable tactile feedback strength under Settings -> Controls -> Vibration. */
enum class HapticIntensity(val displayName: String) {
    LIGHT("Light"),
    MEDIUM("Medium"),
    STRONG("Strong");

    companion object {
        fun fromStored(raw: String?): HapticIntensity =
            if (raw.isNullOrBlank()) MEDIUM
            else runCatching { valueOf(raw) }.getOrDefault(MEDIUM)
    }
}

const val MIN_EDIT_INSPECTOR_SPLIT = 0.25f
const val MAX_EDIT_INSPECTOR_SPLIT = 0.70f
const val DEFAULT_EDIT_INSPECTOR_SPLIT = 0.36f

fun clampEditInspectorSplitFraction(value: Float): Float =
    if (value.isNaN() || value.isInfinite()) DEFAULT_EDIT_INSPECTOR_SPLIT
    else value.coerceIn(MIN_EDIT_INSPECTOR_SPLIT, MAX_EDIT_INSPECTOR_SPLIT)

fun resolveEditInspectorVertical(verticalMode: Boolean?, availableWidthDp: Float): Boolean =
    verticalMode ?: (availableWidthDp < 600f)

fun computeEditPreviewFitScale(
    availableHeightPx: Float,
    contentHeightPx: Float,
    availableWidthPx: Float = 1f,
    contentWidthPx: Float = 1f,
    minScale: Float = 0.45f,
): Float {
    if (availableHeightPx <= 0f || contentHeightPx <= 0f || availableWidthPx <= 0f || contentWidthPx <= 0f) {
        return 1f
    }
    val hScale = availableHeightPx / contentHeightPx
    val wScale = availableWidthPx / contentWidthPx
    return minOf(hScale, wScale).coerceIn(minScale, 1f)
}

data class AppSettings(
    val selectedDeviceId: String? = null,
    val uiStyle: UiStyle = UiStyle.LIQUID_GLASS,
    val autoConnect: Boolean = true,
    val autoReconnect: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val keepScreenOn: Boolean = false,
    val touchpadSensitivity: Float = 1.0f,
    val showFavoriteAppsStrip: Boolean = true,
    val activeProfileId: String = RemoteProfile.ID_STANDARD,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val preferredTransport: RemoteTransport = RemoteTransport.BLUETOOTH,
    val lastBtHostAddress: String? = null,
    val lastBtHostName: String? = null,
    val btHidAvailable: Boolean? = null,
    val usePhoneVolumeKeys: Boolean = true,
    val showMediaTab: Boolean = false,
    val showNumpadTab: Boolean = false,
    val remoteScreenModel: RemoteScreenModel = RemoteScreenModel.CLASSIC_TV,
    val remoteSurfaceTheme: RemoteSurfaceTheme = RemoteSurfaceTheme.MINT_BREEZE,
    val dPadStyle: DPadStyle = DPadStyle.CLASSIC_CIRCLE,
    val quadCornerButtons: List<QuadCornerButton> = QuadCornerButton.defaults(),
    val gridSpacing: GridSpacingPreset = GridSpacingPreset.NORMAL,
    val customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    val transportBarConfig: TransportBarConfig = TransportBarConfig(),
    val modeTabBarConfig: ModeTabBarConfig = ModeTabBarConfig(),
    val editorPanelDockPosition: EditorPanelDockPosition = EditorPanelDockPosition.BOTTOM,
    val editInspectorSplitFraction: Float = DEFAULT_EDIT_INSPECTOR_SPLIT,
    val editInspectorOnStart: Boolean = false,
    val editInspectorVerticalMode: Boolean? = null,
    val canvasLayoutMode: CanvasLayoutMode = CanvasLayoutMode.GRID,
    val hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    val autoSwitchTransport: Boolean = true,
)
