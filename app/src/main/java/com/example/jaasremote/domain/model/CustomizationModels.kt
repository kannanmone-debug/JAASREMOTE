package com.example.jaasremote.domain.model

import androidx.compose.ui.graphics.Color

enum class RemoteLayoutPreset(val label: String, val description: String) {
    CLASSIC("Classic Remote", "Balanced full D-Pad and standard controls"),
    COMPACT("Compact Remote", "Tighter spacing for one-hand reach"),
    LARGE_BUTTON("Large Button", "Generous buttons for effortless tapping"),
    MINIMAL("Minimal Remote", "Essential D-Pad, Back, Home, and Volume"),
    CUSTOM("Custom Layout", "Your personalized arrangement and sizing"),
}

enum class RemoteBackgroundStyle(
    val label: String,
    val startColor: Color,
    val midColor: Color,
    val endColor: Color,
) {
    AMOLED_BLACK("AMOLED Black", Color(0xFF000000), Color(0xFF000000), Color(0xFF000000)),
    OBSIDIAN("Deep Obsidian", Color(0xFF0B0E15), Color(0xFF151C29), Color(0xFF090C12)),
    AURORA_GLASS("Aurora Glass", Color(0xFF061529), Color(0xFF122850), Color(0xFF081D33)),
    MIDNIGHT_BLUE("Midnight Blue", Color(0xFF040B1F), Color(0xFF0B234D), Color(0xFF061430));

    fun backdropColors(): List<Color> = listOf(startColor, midColor, endColor)
}

/**
 * Pure optical token calculator for iOS 26/27-inspired 3D Liquid Glass rendered strictly
 * with Compose Brush gradients, crisp diagonal specular rims, and soft halo glows (no Modifier.blur).
 */
data class LiquidGlassOpticTokens(
    val fillTopAlpha: Float,
    val fillBottomAlpha: Float,
    val rimTopAlpha: Float,
    val rimMidAlpha: Float,
    val rimBottomAlpha: Float,
    val upperSheenAlpha: Float,
    val upperSheenFraction: Float,
    val ambientGlowAlpha: Float,
) {
    companion object {
        fun compute(
            transparency: Float,
            glassBlurDp: Int,
            glowIntensity: Float,
            isDark: Boolean,
            pressed: Boolean = false,
        ): LiquidGlassOpticTokens {
            val t = transparency.coerceIn(0.15f, 0.90f)
            val blurNorm = ((glassBlurDp.coerceIn(8, 36) - 8f) / 28f).coerceIn(0f, 1f)
            val glow = glowIntensity.coerceIn(0f, 1f)
            val pressBoost = if (pressed) 0.14f else 0f

            val baseTop = if (isDark) {
                (t * 0.68f + 0.08f + pressBoost).coerceIn(0.14f, 0.92f)
            } else {
                (t * 0.92f + 0.06f + pressBoost * 0.5f).coerceIn(0.20f, 0.95f)
            }
            val baseBottom = if (isDark) {
                (t * 0.42f + 0.04f + pressBoost * 0.7f).coerceIn(0.10f, 0.85f)
            } else {
                (t * 0.74f + 0.04f + pressBoost * 0.4f).coerceIn(0.15f, 0.90f)
            }

            val rimTop = (if (isDark) 0.56f else 0.92f) + (0.20f * blurNorm) + (if (pressed) 0.16f else 0f)
            val rimMid = (if (isDark) 0.18f else 0.36f) + (0.08f * glow)
            val rimBot = (if (isDark) 0.32f else 0.52f) + (0.12f * glow)

            val sheenAlpha = ((if (isDark) 0.24f else 0.56f) * (0.65f + 0.35f * blurNorm) + (if (pressed) 0.14f else 0f))
                .coerceIn(0.10f, 0.78f)
            val sheenFrac = (0.30f + 0.10f * blurNorm).coerceIn(0.28f, 0.42f)
            val ambient = (glow * (if (isDark) 0.42f else 0.28f) + (if (pressed) 0.18f else 0f))
                .coerceIn(0f, 0.75f)

            return LiquidGlassOpticTokens(
                fillTopAlpha = baseTop,
                fillBottomAlpha = baseBottom,
                rimTopAlpha = rimTop.coerceIn(0.25f, 0.98f),
                rimMidAlpha = rimMid.coerceIn(0.10f, 0.65f),
                rimBottomAlpha = rimBot.coerceIn(0.18f, 0.85f),
                upperSheenAlpha = sheenAlpha,
                upperSheenFraction = sheenFrac,
                ambientGlowAlpha = ambient,
            )
        }
    }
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

/** Vertical placement for the BT/Wi-Fi Status Bar and Remote/Keys/Touch Tab Bar. */
enum class BarPlacement(val label: String) {
    TOP("Top"),
    MIDDLE("Canvas Row"),
    BOTTOM("Bottom");

    companion object {
        fun fromStored(raw: String?): BarPlacement =
            if (raw.isNullOrBlank()) TOP
            else runCatching { valueOf(raw) }.getOrDefault(TOP)
    }
}

enum class TransportBarSize(val label: String, val heightDp: Int) {
    SLIM("Slim", 36),
    NORMAL("Normal", 44),
    COMPACT_DOTS("Compact Dots", 36);

    companion object {
        fun fromStored(raw: String?): TransportBarSize =
            if (raw.isNullOrBlank()) NORMAL
            else runCatching { valueOf(raw) }.getOrDefault(NORMAL)
    }
}

enum class ModeBarSize(val label: String, val heightDp: Int) {
    SLIM("Slim", 40),
    NORMAL("Normal", 48),
    LARGE("Large", 54);

    companion object {
        fun fromStored(raw: String?): ModeBarSize =
            if (raw.isNullOrBlank()) NORMAL
            else runCatching { valueOf(raw) }.getOrDefault(NORMAL)
    }
}

enum class BarShapeOption(val label: String, val cornerDp: Int) {
    PILL("Pill", 50),
    ROUNDED("Rounded", 16),
    SQUARE("Square", 6);

    companion object {
        fun fromStored(raw: String?): BarShapeOption =
            if (raw.isNullOrBlank()) PILL
            else runCatching { valueOf(raw) }.getOrDefault(PILL)
    }
}

enum class ModeTabDisplayStyle(val label: String) {
    ICON_AND_TEXT("Icon + Text"),
    ICON_ONLY("Icon"),
    TEXT_ONLY("Text");

    companion object {
        fun fromStored(raw: String?): ModeTabDisplayStyle =
            if (raw.isNullOrBlank()) ICON_AND_TEXT
            else runCatching { valueOf(raw) }.getOrDefault(ICON_AND_TEXT)
    }
}

enum class EditorPanelDockPosition(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom");

    companion object {
        fun fromStored(raw: String?): EditorPanelDockPosition =
            if (raw.isNullOrBlank()) BOTTOM
            else runCatching { valueOf(raw) }.getOrDefault(BOTTOM)
    }
}

/** Customization state for the BT / Wi-Fi / Latency Status Bar. */
data class TransportBarConfig(
    val visible: Boolean = true,
    val showLatencyBadge: Boolean = true,
    val displayStyle: ModeTabDisplayStyle = ModeTabDisplayStyle.ICON_ONLY,
    val size: TransportBarSize = TransportBarSize.NORMAL,
    val shape: BarShapeOption = BarShapeOption.PILL,
    val appearance: RemoteCanvasAppearance = RemoteCanvasAppearance.SOLID,
    val placement: BarPlacement = BarPlacement.TOP,
    val middleRowIndex: Int = 2,
    val isSplit: Boolean = false,
) {
    fun clamped(): TransportBarConfig = copy(
        middleRowIndex = middleRowIndex.coerceIn(0, 20),
    )
}

/** Customization state for the Remote | Keys | Touch (+ optional Media | 123) Tab Bar. */
data class ModeTabBarConfig(
    val visible: Boolean = true,
    val showRemoteTab: Boolean = true,
    val showKeysTab: Boolean = true,
    val showTouchTab: Boolean = true,
    val displayStyle: ModeTabDisplayStyle = ModeTabDisplayStyle.ICON_AND_TEXT,
    val size: ModeBarSize = ModeBarSize.NORMAL,
    val shape: BarShapeOption = BarShapeOption.PILL,
    val appearance: RemoteCanvasAppearance = RemoteCanvasAppearance.SOLID,
    val placement: BarPlacement = BarPlacement.TOP,
    val middleRowIndex: Int = 2,
    val isSplit: Boolean = false,
) {
    fun clamped(): ModeTabBarConfig {
        val safeRemote = showRemoteTab || (!showKeysTab && !showTouchTab)
        return copy(
            showRemoteTab = safeRemote,
            middleRowIndex = middleRowIndex.coerceIn(0, 20),
        )
    }
}

object TransportBarCodec {
    fun encode(config: TransportBarConfig): String {
        val c = config.clamped()
        return org.json.JSONObject().apply {
            put("visible", c.visible)
            put("latency", c.showLatencyBadge)
            put("displayStyle", c.displayStyle.name)
            put("size", c.size.name)
            put("shape", c.shape.name)
            put("appearance", c.appearance.name)
            put("placement", c.placement.name)
            put("midRow", c.middleRowIndex)
            put("split", c.isSplit)
        }.toString()
    }

    fun decode(raw: String?): TransportBarConfig {
        if (raw.isNullOrBlank()) return TransportBarConfig()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            val rawDisplay = obj.optString("displayStyle")
            val parsedDisplay = if (rawDisplay.isNullOrBlank()) {
                ModeTabDisplayStyle.ICON_ONLY
            } else {
                runCatching { ModeTabDisplayStyle.valueOf(rawDisplay) }
                    .getOrDefault(ModeTabDisplayStyle.ICON_ONLY)
            }
            TransportBarConfig(
                visible = obj.optBoolean("visible", true),
                showLatencyBadge = obj.optBoolean("latency", true),
                displayStyle = parsedDisplay,
                size = TransportBarSize.fromStored(obj.optString("size")),
                shape = BarShapeOption.fromStored(obj.optString("shape")),
                appearance = runCatching {
                    RemoteCanvasAppearance.valueOf(obj.optString("appearance", RemoteCanvasAppearance.SOLID.name))
                }.getOrDefault(RemoteCanvasAppearance.SOLID),
                placement = BarPlacement.fromStored(obj.optString("placement")),
                middleRowIndex = obj.optInt("midRow", 2),
                isSplit = obj.optBoolean("split", false),
            ).clamped()
        }.getOrDefault(TransportBarConfig())
    }
}

object ModeTabBarCodec {
    fun encode(config: ModeTabBarConfig): String {
        val c = config.clamped()
        return org.json.JSONObject().apply {
            put("visible", c.visible)
            put("remote", c.showRemoteTab)
            put("keys", c.showKeysTab)
            put("touch", c.showTouchTab)
            put("displayStyle", c.displayStyle.name)
            put("size", c.size.name)
            put("shape", c.shape.name)
            put("appearance", c.appearance.name)
            put("placement", c.placement.name)
            put("midRow", c.middleRowIndex)
            put("split", c.isSplit)
        }.toString()
    }

    fun decode(raw: String?): ModeTabBarConfig {
        if (raw.isNullOrBlank()) return ModeTabBarConfig()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            ModeTabBarConfig(
                visible = obj.optBoolean("visible", true),
                showRemoteTab = obj.optBoolean("remote", true),
                showKeysTab = obj.optBoolean("keys", true),
                showTouchTab = obj.optBoolean("touch", true),
                displayStyle = ModeTabDisplayStyle.fromStored(obj.optString("displayStyle")),
                size = ModeBarSize.fromStored(obj.optString("size")),
                shape = BarShapeOption.fromStored(obj.optString("shape")),
                appearance = runCatching {
                    RemoteCanvasAppearance.valueOf(obj.optString("appearance", RemoteCanvasAppearance.SOLID.name))
                }.getOrDefault(RemoteCanvasAppearance.SOLID),
                placement = BarPlacement.fromStored(obj.optString("placement")),
                middleRowIndex = obj.optInt("midRow", 2),
                isSplit = obj.optBoolean("split", false),
            ).clamped()
        }.getOrDefault(ModeTabBarConfig())
    }
}
