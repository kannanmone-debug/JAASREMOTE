package com.example.jaasremote.domain.model

import androidx.compose.ui.graphics.Color

enum class RemoteLayoutPreset(val label: String, val description: String) {
    CLASSIC("Classic Remote", "Balanced full D-Pad and standard controls"),
    COMPACT("Compact Remote", "Tighter spacing for one-hand reach"),
    LARGE_BUTTON("Large Button", "Generous buttons for effortless tapping"),
    MINIMAL("Minimal Remote", "Essential D-Pad, Back, Home, and Volume"),
    CUSTOM("Custom Layout", "Your personalized arrangement and sizing"),
}

enum class RemoteBackgroundStyle(val label: String) {
    AMOLED_BLACK("AMOLED Black"),
    OBSIDIAN("Deep Obsidian"),
    AURORA_GLASS("Aurora Glass"),
    MIDNIGHT_BLUE("Midnight Blue"),
}

enum class BuiltInButtonId(val label: String, val group: String) {
    POWER("Power", "Header"),
    KEYBOARD_BAR("Keyboard Bar", "Actions"),
    FAVORITES_STRIP("Favourite Apps Strip", "Apps"),
    DPAD("D-Pad Wheel", "Navigation"),
    BACK("Back", "Navigation Row"),
    HOME("Home", "Navigation Row"),
    VOICE("Voice Shortcut", "Navigation Row"),
    MUTE("Mute", "Audio Row"),
    PLAY_PAUSE("Play / Pause", "Audio Row"),
    VOLUME_ROCKER("Volume Rocker", "Audio Row"),
}

/** Reorderable logical sections in the drag-and-drop Remote Layout Editor. */
enum class RemoteSectionSlot(val label: String, val key: String) {
    KEYBOARD("Keyboard Bar", "KEYBOARD"),
    FAVORITES("Favourite Apps", "FAVORITES"),
    CUSTOM_BUTTONS("Custom Buttons", "CUSTOM_BUTTONS"),
    DPAD("D-Pad", "DPAD"),
    NAV_ROW("Back · Home · Voice", "NAV_ROW"),
    AUDIO_ROW("Mute · Play · Volume", "AUDIO_ROW"),
    ;

    companion object {
        val DEFAULT_ORDER: List<String> = entries.map { it.key }

        fun sanitizeOrder(raw: List<String>): List<String> {
            val validKeys = entries.map { it.key }.toSet()
            val seen = LinkedHashSet<String>()
            for (k in raw) {
                if (k in validKeys) seen.add(k)
            }
            for (k in DEFAULT_ORDER) seen.add(k)
            return seen.toList()
        }
    }
}

enum class CustomButtonShape(val label: String) {
    PILL("Pill"),
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
}

enum class CustomButtonIcon(val label: String) {
    BOLT("Bolt"),
    PLAY("Play"),
    PAUSE("Pause"),
    STOP("Stop"),
    SKIP_NEXT("Next"),
    SKIP_PREV("Previous"),
    REWIND("Rewind"),
    FAST_FORWARD("Fast Forward"),
    HOME("Home"),
    BACK("Back"),
    MENU("Menu"),
    POWER("Power"),
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down"),
    MUTE("Mute"),
    ARROW_UP("Up"),
    ARROW_DOWN("Down"),
    ARROW_LEFT("Left"),
    ARROW_RIGHT("Right"),
    CHECK("OK"),
    KEYBOARD("Keyboard"),
    BACKSPACE("Backspace"),
    STAR("Star"),
    APPS("Apps"),
    TV("TV"),
    MOVIE("Movie"),
    MUSIC("Music"),
}

/** Strictly limited to real commands supported by existing TV transports + P3 Companion launch. */
enum class CustomButtonAction(
    val label: String,
    val remoteCommand: RemoteCommand? = null,
    val isLaunchApp: Boolean = false,
) {
    NONE("None"),
    DPAD_UP("D-Pad Up", RemoteCommand.UP),
    DPAD_DOWN("D-Pad Down", RemoteCommand.DOWN),
    DPAD_LEFT("D-Pad Left", RemoteCommand.LEFT),
    DPAD_RIGHT("D-Pad Right", RemoteCommand.RIGHT),
    OK("OK / Select", RemoteCommand.OK),
    BACK("Back", RemoteCommand.BACK),
    HOME("Home", RemoteCommand.HOME),
    MENU("Menu", RemoteCommand.MENU),
    VOLUME_UP("Volume Up", RemoteCommand.VOLUME_UP),
    VOLUME_DOWN("Volume Down", RemoteCommand.VOLUME_DOWN),
    MUTE("Mute", RemoteCommand.MUTE),
    POWER("Power", RemoteCommand.POWER),
    PLAY_PAUSE("Play / Pause", RemoteCommand.PLAY_PAUSE),
    STOP("Stop", RemoteCommand.MEDIA_STOP),
    PREVIOUS("Previous", RemoteCommand.MEDIA_PREVIOUS),
    NEXT("Next", RemoteCommand.MEDIA_NEXT),
    REWIND("Rewind", RemoteCommand.MEDIA_REWIND),
    FAST_FORWARD("Fast Forward", RemoteCommand.MEDIA_FAST_FORWARD),
    ENTER("Enter", RemoteCommand.ENTER),
    BACKSPACE("Backspace", RemoteCommand.DEL),
    LAUNCH_FAVORITE_APP("Launch Favourite App", isLaunchApp = true),
}

data class CustomButtonDefinition(
    val id: String,
    val profileId: String,
    val name: String,
    val label: String,
    val icon: CustomButtonIcon = CustomButtonIcon.BOLT,
    val colorHex: String = "#22D3EE",
    val sizeScale: Float = 1.0f,
    val shape: CustomButtonShape = CustomButtonShape.ROUNDED,
    val positionOrder: Int = 0,
    val tapAction: CustomButtonAction = CustomButtonAction.MENU,
    val tapAppPackage: String? = null,
    val longPressAction: CustomButtonAction = CustomButtonAction.NONE,
    val longPressAppPackage: String? = null,
)

data class RemoteCustomizationConfig(
    val layoutPreset: RemoteLayoutPreset = RemoteLayoutPreset.CLASSIC,
    val hiddenButtons: Set<BuiltInButtonId> = emptySet(),
    val dpadEnabled: Boolean = true,
    val navRowEnabled: Boolean = true,
    val audioRowEnabled: Boolean = true,
    val buttonSizeScale: Float = 1.0f,
    val buttonSpacingDp: Int = 12,
    val cornerRadiusDp: Int = 24,
    val buttonTransparency: Float = 0.34f,
    val glassBlurDp: Int = 22,
    val glowIntensity: Float = 0.45f,
    val backgroundStyle: RemoteBackgroundStyle = RemoteBackgroundStyle.AMOLED_BLACK,
    val accentColorHex: String = "#22D3EE",
    val iconSizeScale: Float = 1.0f,
    val showLabels: Boolean = true,
    val dpadScale: Float = 1.0f,
) {
    fun isVisible(id: BuiltInButtonId): Boolean {
        if (id == BuiltInButtonId.DPAD && !dpadEnabled) return false
        if ((id == BuiltInButtonId.BACK || id == BuiltInButtonId.HOME || id == BuiltInButtonId.VOICE) && !navRowEnabled) return false
        if ((id == BuiltInButtonId.MUTE || id == BuiltInButtonId.PLAY_PAUSE || id == BuiltInButtonId.VOLUME_ROCKER) && !audioRowEnabled) return false
        return id !in hiddenButtons
    }

    fun sanitized(): RemoteCustomizationConfig = copy(
        buttonSizeScale = buttonSizeScale.coerceIn(0.80f, 1.30f),
        buttonSpacingDp = buttonSpacingDp.coerceIn(6, 20),
        cornerRadiusDp = cornerRadiusDp.coerceIn(8, 32),
        buttonTransparency = buttonTransparency.coerceIn(0.15f, 0.90f),
        glassBlurDp = glassBlurDp.coerceIn(8, 36),
        glowIntensity = glowIntensity.coerceIn(0f, 1f),
        iconSizeScale = iconSizeScale.coerceIn(0.80f, 1.30f),
        dpadScale = dpadScale.coerceIn(0.80f, 1.20f),
    )

    companion object {
        val ACCENT_PRESETS: List<Pair<String, String>> = listOf(
            "Cyan" to "#22D3EE",
            "Sapphire" to "#3B82F6",
            "Violet" to "#8B5CF6",
            "Emerald" to "#34D399",
            "Amber" to "#FBBF24",
            "Coral" to "#F87171",
            "Rose" to "#FB7185",
            "Ice" to "#E2E8F0",
        )

        fun forPreset(preset: RemoteLayoutPreset): RemoteCustomizationConfig = when (preset) {
            RemoteLayoutPreset.CLASSIC -> RemoteCustomizationConfig(
                layoutPreset = RemoteLayoutPreset.CLASSIC,
                buttonSizeScale = 1.0f,
                buttonSpacingDp = 12,
                cornerRadiusDp = 24,
                dpadScale = 1.0f,
                showLabels = true,
            )
            RemoteLayoutPreset.COMPACT -> RemoteCustomizationConfig(
                layoutPreset = RemoteLayoutPreset.COMPACT,
                buttonSizeScale = 0.86f,
                buttonSpacingDp = 8,
                cornerRadiusDp = 18,
                dpadScale = 0.88f,
                showLabels = false,
            )
            RemoteLayoutPreset.LARGE_BUTTON -> RemoteCustomizationConfig(
                layoutPreset = RemoteLayoutPreset.LARGE_BUTTON,
                buttonSizeScale = 1.18f,
                buttonSpacingDp = 14,
                cornerRadiusDp = 28,
                iconSizeScale = 1.16f,
                dpadScale = 1.08f,
                showLabels = true,
            )
            RemoteLayoutPreset.MINIMAL -> RemoteCustomizationConfig(
                layoutPreset = RemoteLayoutPreset.MINIMAL,
                hiddenButtons = setOf(BuiltInButtonId.KEYBOARD_BAR, BuiltInButtonId.VOICE, BuiltInButtonId.PLAY_PAUSE),
                buttonSizeScale = 1.04f,
                buttonSpacingDp = 14,
                cornerRadiusDp = 28,
                showLabels = false,
            )
            RemoteLayoutPreset.CUSTOM -> RemoteCustomizationConfig(layoutPreset = RemoteLayoutPreset.CUSTOM)
        }
    }
}

data class RemoteProfile(
    val id: String,
    val name: String,
    val isDefault: Boolean = false,
    val isBuiltIn: Boolean = false,
    val uiStyle: UiStyle = UiStyle.CLASSIC,
    val customization: RemoteCustomizationConfig = RemoteCustomizationConfig(),
    val slotOrder: List<String> = RemoteSectionSlot.DEFAULT_ORDER,
    val updatedAtMs: Long = 0L,
) {
    companion object {
        const val ID_STANDARD = "profile_standard"
        const val ID_COMPACT = "profile_compact"
        const val ID_MEDIA = "profile_media"
        const val ID_CUSTOM = "profile_custom"

        fun builtInDefaults(nowMs: Long = 0L): List<RemoteProfile> = listOf(
            RemoteProfile(
                id = ID_STANDARD,
                name = "Standard Remote",
                isDefault = true,
                isBuiltIn = true,
                uiStyle = UiStyle.CLASSIC,
                customization = RemoteCustomizationConfig.forPreset(RemoteLayoutPreset.CLASSIC),
                slotOrder = RemoteSectionSlot.DEFAULT_ORDER,
                updatedAtMs = nowMs,
            ),
            RemoteProfile(
                id = ID_COMPACT,
                name = "Compact Remote",
                isDefault = false,
                isBuiltIn = true,
                uiStyle = UiStyle.CLASSIC,
                customization = RemoteCustomizationConfig.forPreset(RemoteLayoutPreset.COMPACT),
                slotOrder = listOf(
                    RemoteSectionSlot.FAVORITES.key,
                    RemoteSectionSlot.DPAD.key,
                    RemoteSectionSlot.CUSTOM_BUTTONS.key,
                    RemoteSectionSlot.NAV_ROW.key,
                    RemoteSectionSlot.AUDIO_ROW.key,
                    RemoteSectionSlot.KEYBOARD.key,
                ),
                updatedAtMs = nowMs,
            ),
            RemoteProfile(
                id = ID_MEDIA,
                name = "Media Remote",
                isDefault = false,
                isBuiltIn = true,
                uiStyle = UiStyle.CLASSIC,
                customization = RemoteCustomizationConfig(
                    layoutPreset = RemoteLayoutPreset.LARGE_BUTTON,
                    hiddenButtons = setOf(BuiltInButtonId.KEYBOARD_BAR),
                    buttonSizeScale = 1.12f,
                    buttonSpacingDp = 12,
                    cornerRadiusDp = 26,
                    dpadScale = 0.88f,
                    accentColorHex = "#34D399",
                    showLabels = true,
                ),
                slotOrder = listOf(
                    RemoteSectionSlot.AUDIO_ROW.key,
                    RemoteSectionSlot.CUSTOM_BUTTONS.key,
                    RemoteSectionSlot.DPAD.key,
                    RemoteSectionSlot.NAV_ROW.key,
                    RemoteSectionSlot.FAVORITES.key,
                    RemoteSectionSlot.KEYBOARD.key,
                ),
                updatedAtMs = nowMs,
            ),
            RemoteProfile(
                id = ID_CUSTOM,
                name = "Liquid Glass Custom",
                isDefault = false,
                isBuiltIn = true,
                uiStyle = UiStyle.LIQUID_GLASS,
                customization = RemoteCustomizationConfig(
                    layoutPreset = RemoteLayoutPreset.CUSTOM,
                    backgroundStyle = RemoteBackgroundStyle.AURORA_GLASS,
                    buttonTransparency = 0.34f,
                    glassBlurDp = 24,
                    glowIntensity = 0.65f,
                    accentColorHex = "#22D3EE",
                    showLabels = true,
                ),
                slotOrder = RemoteSectionSlot.DEFAULT_ORDER,
                updatedAtMs = nowMs,
            ),
        )
    }
}

enum class WidgetType(val label: String) {
    MINI_REMOTE("Mini Remote"),
    MEDIA_REMOTE("Media Remote"),
    FAVORITE_APPS("Favourite Apps"),
    QUICK_CONTROL("Quick Control"),
}

enum class WidgetAppearance(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    GLASS("Liquid Glass"),
}

data class WidgetInstanceConfig(
    val appWidgetId: Int,
    val widgetType: WidgetType,
    val appearance: WidgetAppearance = WidgetAppearance.DARK,
    val accentColorHex: String = "#22D3EE",
    val selectedButtons: List<String> = emptyList(),
    val selectedAppPackages: List<String> = emptyList(),
)

/** Safely parses a hex color like #22D3EE into a Compose Color, falling back cleanly. */
fun parseAccentColor(hex: String?, fallback: Color = Color(0xFF22D3EE)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}
