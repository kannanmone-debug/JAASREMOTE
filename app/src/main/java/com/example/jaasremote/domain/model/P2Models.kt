package com.example.jaasremote.domain.model

/** Active mode panel inside JAAS Remote P2. */
enum class RemoteMode(val label: String, val shortLabel: String) {
    REMOTE("Remote", "Remote"),
    KEYBOARD("Keyboard", "Keys"),
    TOUCHPAD("Touchpad", "Touch"),
    MEDIA("Media", "Media"),
    NUMPAD("Number Pad", "123");

    companion object {
        fun visibleModes(
            showMediaTab: Boolean = false,
            showNumpadTab: Boolean = false,
            showRemoteTab: Boolean = true,
            showKeysTab: Boolean = true,
            showTouchTab: Boolean = true,
        ): List<RemoteMode> = buildList {
            if (showRemoteTab) add(REMOTE)
            if (showKeysTab) add(KEYBOARD)
            if (showTouchTab) add(TOUCHPAD)
            if (showMediaTab) add(MEDIA)
            if (showNumpadTab) add(NUMPAD)
            if (isEmpty()) add(REMOTE)
        }

        fun resolveVisibleMode(
            mode: RemoteMode,
            showMediaTab: Boolean = false,
            showNumpadTab: Boolean = false,
            showRemoteTab: Boolean = true,
            showKeysTab: Boolean = true,
            showTouchTab: Boolean = true,
        ): RemoteMode {
            val allowed = visibleModes(
                showMediaTab = showMediaTab,
                showNumpadTab = showNumpadTab,
                showRemoteTab = showRemoteTab,
                showKeysTab = showKeysTab,
                showTouchTab = showTouchTab,
            )
            return if (mode in allowed) mode else allowed.first()
        }
    }
}

/**
 * Live Android TV Remote Protocol v2 IME session state synced with the TV.
 * Counters are echoed back in RemoteImeBatchEdit so edits stay ordered on the TV side.
 */
data class ImeSessionState(
    val isActive: Boolean = false,
    val fieldLabel: String = "",
    val currentText: String = "",
    val imeCounter: Int = 0,
    val fieldCounter: Int = 0,
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
    val packageName: String? = null,
    val statusNote: String? = null,
    val fieldShowEventId: Long = 0L,
)

/** Logical touchpad gestures mapped to supported Android TV navigation commands. */
enum class TouchpadGesture(val command: RemoteCommand, val action: KeyAction = KeyAction.TAP) {
    SWIPE_UP(RemoteCommand.UP, KeyAction.TAP),
    SWIPE_DOWN(RemoteCommand.DOWN, KeyAction.TAP),
    SWIPE_LEFT(RemoteCommand.LEFT, KeyAction.TAP),
    SWIPE_RIGHT(RemoteCommand.RIGHT, KeyAction.TAP),
    TAP(RemoteCommand.OK, KeyAction.TAP),
    DOUBLE_TAP(RemoteCommand.OK, KeyAction.TAP),
    LONG_PRESS_START(RemoteCommand.OK, KeyAction.LONG_PRESS_START),
    LONG_PRESS_END(RemoteCommand.OK, KeyAction.LONG_PRESS_END),
}

/** Pure, deterministic touchpad swipe classifier for easy testing and jitter-free control. */
object TouchpadGestureMath {
    const val BASE_SWIPE_THRESHOLD_PX = 84f
    const val FIRST_SWIPE_DP = 18f
    const val REPEAT_SWIPE_DP = 32f
    const val SWIPE_STEP_INTERVAL_MS = 90L
    const val MIN_SENSITIVITY = 0.5f
    const val MAX_SENSITIVITY = 2.0f

    fun thresholdForSensitivity(sensitivity: Float): Float {
        val clamped = sensitivity.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)
        // Higher sensitivity => smaller swipe distance needed to trigger navigation.
        return BASE_SWIPE_THRESHOLD_PX / clamped
    }

    fun classifyDirectionalStep(dx: Float, dy: Float, thresholdPx: Float): TouchpadGesture? {
        val absX = kotlin.math.abs(dx)
        val absY = kotlin.math.abs(dy)
        if (maxOf(absX, absY) < thresholdPx) return null
        return if (absX >= absY) {
            if (dx > 0f) TouchpadGesture.SWIPE_RIGHT else TouchpadGesture.SWIPE_LEFT
        } else {
            if (dy > 0f) TouchpadGesture.SWIPE_DOWN else TouchpadGesture.SWIPE_UP
        }
    }

    fun classifyStep(dx: Float, dy: Float, sensitivity: Float): TouchpadGesture? =
        classifyDirectionalStep(dx, dy, thresholdForSensitivity(sensitivity))
}
