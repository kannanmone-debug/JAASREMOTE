package com.example.jaasremote.domain.model

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sign

/** All 8 built-in Keyboard Studio layouts (A–H). */
enum class KeyboardLayoutType(val label: String, val shortLabel: String) {
    FULL_QWERTY("Full QWERTY", "QWERTY"),
    LARGE_BUTTON("Large Button", "Large"),
    NUMERIC("Numeric", "123"),
    SYMBOLS("Symbols", "#+="),
    FUNCTION("Function", "F1–12"),
    NAVIGATION("Navigation", "Nav"),
    MEDIA("Media", "Media"),
    MALAYALAM("Malayalam & IME", "മലയാളം"),
}

/** All 6 built-in Mouse Studio modes (A–F). */
enum class MouseModeType(val label: String, val shortLabel: String) {
    STANDARD_TOUCH("Standard Touch Mouse", "Touch"),
    LARGE_TOUCHPAD("Large Touchpad", "Pad"),
    PRECISION("Precision Mouse", "Precise"),
    JOYSTICK("Joystick Mouse", "Stick"),
    DPAD_MOUSE("D-Pad Mouse", "D-Pad"),
    CUSTOM_MOUSE("Custom Mouse", "Custom"),
}

/** Full customization parameters for Keyboard Studio. */
data class KeyboardCustomizationConfig(
    val keyHeightDp: Int = 46,
    val keyWidthScale: Float = 1.0f,
    val keySpacingDp: Int = 4,
    val fontSizeSp: Int = 14,
    val cornerRadiusDp: Int = 10,
    val transparency: Float = 0.90f,
    val keyColorHex: String = "#1F2430",
    val iconSizeScale: Float = 1.0f,
    val keyboardHeightDp: Int = 310,
    val preferLandscapeCompact: Boolean = false,
) {
    fun sanitized(): KeyboardCustomizationConfig = copy(
        keyHeightDp = keyHeightDp.coerceIn(36, 72),
        keyWidthScale = keyWidthScale.coerceIn(0.8f, 1.35f),
        keySpacingDp = keySpacingDp.coerceIn(2, 12),
        fontSizeSp = fontSizeSp.coerceIn(11, 24),
        cornerRadiusDp = cornerRadiusDp.coerceIn(4, 24),
        transparency = transparency.coerceIn(0.35f, 1.0f),
        iconSizeScale = iconSizeScale.coerceIn(0.8f, 1.4f),
        keyboardHeightDp = keyboardHeightDp.coerceIn(220, 480),
    )
}

/** Full customization parameters for Mouse Studio. */
data class MouseCustomizationConfig(
    val touchpadSizeFraction: Float = 0.65f,
    val pointerSensitivity: Float = 1.1f,
    val scrollSpeed: Float = 1.0f,
    val clickAreaHeightDp: Int = 52,
    val buttonSpacingDp: Int = 8,
    val pointerAcceleration: Float = 0.35f,
    val precisionScale: Float = 0.35f,
    val joystickDeadZone: Float = 0.16f,
    val leftHandedMode: Boolean = false,
    val tapToClick: Boolean = true,
    val twoFingerScroll: Boolean = true,
    val holdToDrag: Boolean = true,
) {
    fun sanitized(): MouseCustomizationConfig = copy(
        touchpadSizeFraction = touchpadSizeFraction.coerceIn(0.40f, 0.90f),
        pointerSensitivity = pointerSensitivity.coerceIn(0.4f, 2.5f),
        scrollSpeed = scrollSpeed.coerceIn(0.4f, 2.5f),
        clickAreaHeightDp = clickAreaHeightDp.coerceIn(48, 76),
        buttonSpacingDp = buttonSpacingDp.coerceIn(4, 18),
        pointerAcceleration = pointerAcceleration.coerceIn(0f, 1.0f),
        precisionScale = precisionScale.coerceIn(0.15f, 0.70f),
        joystickDeadZone = joystickDeadZone.coerceIn(0.05f, 0.40f),
    )
}

/** Supported custom button actions inside Keyboard & Mouse Studio. */
enum class InputCustomAction(
    val label: String,
    val remoteCommand: RemoteCommand? = null,
    val isMouseClick: Int? = null,
    val isLaunchApp: Boolean = false,
) {
    NONE("None"),
    DPAD_UP("D-Pad Up", remoteCommand = RemoteCommand.UP),
    DPAD_DOWN("D-Pad Down", remoteCommand = RemoteCommand.DOWN),
    DPAD_LEFT("D-Pad Left", remoteCommand = RemoteCommand.LEFT),
    DPAD_RIGHT("D-Pad Right", remoteCommand = RemoteCommand.RIGHT),
    OK("OK / Select", remoteCommand = RemoteCommand.OK),
    BACK("Back", remoteCommand = RemoteCommand.BACK),
    HOME("Home", remoteCommand = RemoteCommand.HOME),
    MENU("Menu", remoteCommand = RemoteCommand.MENU),
    VOLUME_UP("Volume Up", remoteCommand = RemoteCommand.VOLUME_UP),
    VOLUME_DOWN("Volume Down", remoteCommand = RemoteCommand.VOLUME_DOWN),
    MUTE("Mute", remoteCommand = RemoteCommand.MUTE),
    PLAY_PAUSE("Play / Pause", remoteCommand = RemoteCommand.PLAY_PAUSE),
    ENTER("Enter", remoteCommand = RemoteCommand.ENTER),
    BACKSPACE("Backspace", remoteCommand = RemoteCommand.DEL),
    MOUSE_LEFT_CLICK("Left Click", isMouseClick = HidMouseButton.LEFT),
    MOUSE_RIGHT_CLICK("Right Click", isMouseClick = HidMouseButton.RIGHT),
    MOUSE_MIDDLE_CLICK("Middle Click", isMouseClick = HidMouseButton.MIDDLE),
    LAUNCH_APP("Launch Favourite App", isLaunchApp = true),
}

/** Supported actions inside a multi-step macro sequence. */
enum class MacroStepAction(
    val label: String,
    val remoteCommand: RemoteCommand? = null,
    val isText: Boolean = false,
) {
    MUTE("Mute", remoteCommand = RemoteCommand.MUTE),
    PLAY_PAUSE("Play / Pause", remoteCommand = RemoteCommand.PLAY_PAUSE),
    BACK("Back", remoteCommand = RemoteCommand.BACK),
    HOME("Home", remoteCommand = RemoteCommand.HOME),
    OK("OK / Select", remoteCommand = RemoteCommand.OK),
    DPAD_UP("D-Pad Up", remoteCommand = RemoteCommand.UP),
    DPAD_DOWN("D-Pad Down", remoteCommand = RemoteCommand.DOWN),
    DPAD_LEFT("D-Pad Left", remoteCommand = RemoteCommand.LEFT),
    DPAD_RIGHT("D-Pad Right", remoteCommand = RemoteCommand.RIGHT),
    VOLUME_UP("Volume Up", remoteCommand = RemoteCommand.VOLUME_UP),
    VOLUME_DOWN("Volume Down", remoteCommand = RemoteCommand.VOLUME_DOWN),
    ENTER("Enter", remoteCommand = RemoteCommand.ENTER),
    SEND_TEXT("Send Text", isText = true),
}

/** Single step in a 2–5 step sequential macro attached to a custom key. */
data class MacroStep(
    val action: MacroStepAction,
    val text: String = "",
    val delayAfterMs: Long = DEFAULT_DELAY_MS,
) {
    fun sanitized(): MacroStep = copy(
        text = if (action.isText) text.take(80) else "",
        delayAfterMs = delayAfterMs.coerceIn(MIN_DELAY_MS, MAX_DELAY_MS),
    )

    fun summaryLabel(): String = if (action.isText) {
        val preview = text.trim().ifBlank { "text" }.take(14)
        "\"$preview\""
    } else {
        action.label
    }

    companion object {
        const val MIN_STEPS = 2
        const val MAX_STEPS = 5
        const val MIN_DELAY_MS = 100L
        const val MAX_DELAY_MS = 500L
        const val DEFAULT_DELAY_MS = 200L
    }
}

/** Built-in quick example templates when creating a new Macro. */
data class MacroTemplate(
    val name: String,
    val steps: List<MacroStep>,
)

object MacroTemplates {
    val MUTE_THEN_PAUSE = MacroTemplate(
        name = "Mute → Pause",
        steps = listOf(
            MacroStep(MacroStepAction.MUTE, delayAfterMs = 200L),
            MacroStep(MacroStepAction.PLAY_PAUSE, delayAfterMs = 200L),
        ),
    )
    val HOME_THEN_BACK = MacroTemplate(
        name = "Home → Back",
        steps = listOf(
            MacroStep(MacroStepAction.HOME, delayAfterMs = 250L),
            MacroStep(MacroStepAction.BACK, delayAfterMs = 200L),
        ),
    )
    val ALL: List<MacroTemplate> = listOf(MUTE_THEN_PAUSE, HOME_THEN_BACK)
}

/** Reorderable custom key/button inside Keyboard & Mouse Studio profiles. */
data class InputCustomButton(
    val id: String,
    val label: String,
    val iconName: String = "TouchApp",
    val tapAction: InputCustomAction = InputCustomAction.OK,
    val longPressAction: InputCustomAction = InputCustomAction.NONE,
    val doubleTapAction: InputCustomAction = InputCustomAction.NONE,
    val targetAppPackage: String? = null,
    val orderIndex: Int = 0,
    val macroSteps: List<MacroStep> = emptyList(),
) {
    val isMacro: Boolean
        get() = macroSteps.size in MacroStep.MIN_STEPS..MacroStep.MAX_STEPS

    fun macroSummary(): String = macroSteps.joinToString(" → ") { it.summaryLabel() }
}

/** Saved Keyboard + Mouse Studio profile stored in Room v3 `input_profiles`. */
data class InputStudioProfile(
    val id: String,
    val name: String,
    val isDefault: Boolean = false,
    val isBuiltIn: Boolean = false,
    val activeKeyboardLayout: KeyboardLayoutType = KeyboardLayoutType.FULL_QWERTY,
    val activeMouseMode: MouseModeType = MouseModeType.STANDARD_TOUCH,
    val keyboardConfig: KeyboardCustomizationConfig = KeyboardCustomizationConfig(),
    val mouseConfig: MouseCustomizationConfig = MouseCustomizationConfig(),
    val customButtons: List<InputCustomButton> = defaultCustomMouseButtons(),
    val updatedAtMs: Long = 0L,
) {
    companion object {
        const val ID_STD_KB = "studio_standard_kb"
        const val ID_LARGE_KB = "studio_large_kb"
        const val ID_GAMING_KB = "studio_gaming_kb"
        const val ID_MEDIA_KB = "studio_media_kb"
        const val ID_MALAYALAM_KB = "studio_malayalam_kb"
        const val ID_STD_MOUSE = "studio_standard_mouse"
        const val ID_PRECISION_MOUSE = "studio_precision_mouse"
        const val ID_CUSTOM_COMBO = "studio_custom_combo"

        fun defaultCustomMouseButtons(): List<InputCustomButton> = listOf(
            InputCustomButton(
                id = "cbtn_back",
                label = "Back",
                iconName = "ArrowBack",
                tapAction = InputCustomAction.BACK,
                doubleTapAction = InputCustomAction.HOME,
                orderIndex = 0,
            ),
            InputCustomButton(
                id = "cbtn_home",
                label = "Home",
                iconName = "Home",
                tapAction = InputCustomAction.HOME,
                longPressAction = InputCustomAction.MENU,
                orderIndex = 1,
            ),
            InputCustomButton(
                id = "cbtn_play",
                label = "Play",
                iconName = "PlayArrow",
                tapAction = InputCustomAction.PLAY_PAUSE,
                longPressAction = InputCustomAction.MUTE,
                orderIndex = 2,
            ),
            InputCustomButton(
                id = "cbtn_vol_up",
                label = "Vol +",
                iconName = "VolumeUp",
                tapAction = InputCustomAction.VOLUME_UP,
                orderIndex = 3,
            ),
            InputCustomButton(
                id = "cbtn_vol_dn",
                label = "Vol −",
                iconName = "VolumeDown",
                tapAction = InputCustomAction.VOLUME_DOWN,
                orderIndex = 4,
            ),
        )

        fun builtInDefaults(nowMs: Long = 0L): List<InputStudioProfile> = listOf(
            InputStudioProfile(
                id = ID_STD_KB,
                name = "Standard Keyboard",
                isDefault = true,
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.FULL_QWERTY,
                activeMouseMode = MouseModeType.STANDARD_TOUCH,
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_LARGE_KB,
                name = "Large Keyboard",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.LARGE_BUTTON,
                activeMouseMode = MouseModeType.LARGE_TOUCHPAD,
                keyboardConfig = KeyboardCustomizationConfig(
                    keyHeightDp = 60,
                    fontSizeSp = 19,
                    keySpacingDp = 6,
                    cornerRadiusDp = 14,
                    keyboardHeightDp = 380,
                ),
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_GAMING_KB,
                name = "Gaming Keyboard",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.NAVIGATION,
                activeMouseMode = MouseModeType.JOYSTICK,
                keyboardConfig = KeyboardCustomizationConfig(
                    keyHeightDp = 52,
                    cornerRadiusDp = 12,
                    keyColorHex = "#1B2A4A",
                ),
                mouseConfig = MouseCustomizationConfig(
                    pointerSensitivity = 1.6f,
                    pointerAcceleration = 0.5f,
                    joystickDeadZone = 0.12f,
                ),
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_MEDIA_KB,
                name = "Media Keyboard",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.MEDIA,
                activeMouseMode = MouseModeType.DPAD_MOUSE,
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_MALAYALAM_KB,
                name = "Malayalam Keyboard",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.MALAYALAM,
                activeMouseMode = MouseModeType.STANDARD_TOUCH,
                keyboardConfig = KeyboardCustomizationConfig(
                    keyHeightDp = 50,
                    fontSizeSp = 16,
                ),
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_STD_MOUSE,
                name = "Standard Mouse",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.FULL_QWERTY,
                activeMouseMode = MouseModeType.STANDARD_TOUCH,
                mouseConfig = MouseCustomizationConfig(
                    touchpadSizeFraction = 0.72f,
                    pointerSensitivity = 1.15f,
                ),
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_PRECISION_MOUSE,
                name = "Precision Mouse",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.FULL_QWERTY,
                activeMouseMode = MouseModeType.PRECISION,
                mouseConfig = MouseCustomizationConfig(
                    pointerSensitivity = 0.75f,
                    precisionScale = 0.30f,
                    pointerAcceleration = 0.15f,
                    touchpadSizeFraction = 0.75f,
                ),
                updatedAtMs = nowMs,
            ),
            InputStudioProfile(
                id = ID_CUSTOM_COMBO,
                name = "Custom Keyboard + Mouse",
                isBuiltIn = true,
                activeKeyboardLayout = KeyboardLayoutType.FULL_QWERTY,
                activeMouseMode = MouseModeType.CUSTOM_MOUSE,
                customButtons = defaultCustomMouseButtons(),
                updatedAtMs = nowMs,
            ),
        )
    }
}

/** Pure math helpers for mouse pointer acceleration and virtual joystick velocity. */
object MouseMath {
    fun applyAcceleration(
        delta: Float,
        sensitivity: Float,
        acceleration: Float,
        precisionMode: Boolean,
        precisionScale: Float,
    ): Float {
        val baseScale = sensitivity * if (precisionMode) precisionScale else 1.0f
        val mag = abs(delta)
        val accelBoost = if (precisionMode || acceleration <= 0f) {
            1.0f
        } else {
            1.0f + (mag / 20f).coerceAtMost(2.0f) * acceleration
        }
        return delta * baseScale * accelBoost
    }

    /** Computes continuous HID mouse delta from normalized joystick offset [-1..1]. */
    fun joystickVelocity(
        normX: Float,
        normY: Float,
        deadZone: Float,
        sensitivity: Float,
        maxSpeedPx: Float = 18f,
    ): Pair<Int, Int> {
        val dist = hypot(normX.toDouble(), normY.toDouble()).toFloat()
        val dz = deadZone.coerceIn(0.05f, 0.45f)
        if (dist <= dz) return 0 to 0
        val rescaled = ((dist - dz) / (1f - dz)).coerceIn(0f, 1f)
        val curved = rescaled.pow(1.4f)
        val speed = curved * maxSpeedPx * sensitivity.coerceIn(0.4f, 2.5f)
        val dx = (normX / dist * speed).toInt().coerceIn(-127, 127)
        val dy = (normY / dist * speed).toInt().coerceIn(-127, 127)
        return dx to dy
    }

    fun clampWheel(delta: Float, scrollSpeed: Float): Int {
        val scaled = delta * scrollSpeed.coerceIn(0.4f, 2.5f)
        if (abs(scaled) < 0.8f) return 0
        return (sign(scaled) * abs(scaled).coerceAtMost(8f)).toInt()
    }
}
