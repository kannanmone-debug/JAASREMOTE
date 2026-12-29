package com.example.jaasremote.domain.model

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Direction emitted by the virtual joystick in D-Pad mode. */
enum class JoystickDirection {
    UP, DOWN, LEFT, RIGHT
}

/** Pure, unit-testable math helpers for the 5 interactive volume control styles. */
object VolumeStepMath {
    const val MIN_NOTCH_DEGREES = 22f
    const val MIN_DISPATCH_INTERVAL_MS = 100L

    /**
     * Converts a continuous slider fraction (`0f..1f`) into discrete volume steps between
     * [currentLevel] and [targetLevel] on a [steps] scale (e.g., 20 steps = 5% each).
     * Positive = VOLUME_UP steps, Negative = VOLUME_DOWN steps.
     */
    fun sliderDeltaSteps(
        currentLevel: Float,
        targetLevel: Float,
        steps: Int = 20,
    ): Int {
        val safeSteps = steps.coerceAtLeast(1)
        val curIdx = (currentLevel.coerceIn(0f, 1f) * safeSteps).roundToInt()
        val tgtIdx = (targetLevel.coerceIn(0f, 1f) * safeSteps).roundToInt()
        return tgtIdx - curIdx
    }

    /** Computes shortest signed angular delta in degrees (`-180f..180f`) between two polar angles. */
    fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    /**
     * Converts accumulated rotary angle in degrees into whole volume notches and leftover angle.
     * Returns Pair(notchCount, remainingDeg). Clockwise (positive) = VOLUME_UP.
     */
    fun rotaryNotches(
        accumulatedDeg: Float,
        degreesPerNotch: Float = MIN_NOTCH_DEGREES,
    ): Pair<Int, Float> {
        val step = degreesPerNotch.coerceAtLeast(8f)
        val count = (accumulatedDeg / step).toInt()
        val remainder = accumulatedDeg - count * step
        return count to remainder
    }

    /** Polar angle in degrees from center `(cx, cy)` to `(px, py)`. */
    fun angleDeg(cx: Float, cy: Float, px: Float, py: Float): Float =
        Math.toDegrees(atan2((py - cy).toDouble(), (px - cx).toDouble())).toFloat()

    /** Computes discrete stepped-bar segment index (`0..barCount`) for a normalized touch position (`0f..1f`). */
    fun steppedBarTargetLevel(fraction: Float, barCount: Int = 10): Float {
        val safeCount = barCount.coerceAtLeast(2)
        val idx = (fraction.coerceIn(0f, 1f) * safeCount).roundToInt().coerceIn(0, safeCount)
        return idx.toFloat() / safeCount.toFloat()
    }
}

/** Pure, unit-testable math helpers for the virtual thumb-puck joystick. */
object JoystickMath {
    const val DPAD_DEADZONE = 0.28f
    const val CURSOR_DEADZONE = 0.15f
    const val REPEAT_MID_ZONE_MS = 260L
    const val REPEAT_FULL_RIM_MS = 140L
    const val FULL_RIM_THRESHOLD = 0.80f
    const val CURSOR_LOOP_INTERVAL_MS = 16L
    const val CURSOR_MAX_DELTA_PX = 18f

    /** Normalized radial distance clamped to `0f..1f`. */
    fun magnitude(nx: Float, ny: Float): Float = hypot(nx, ny).coerceIn(0f, 1f)

    /** Clamps a normalized offset vector `(nx, ny)` onto the unit circle (`r <= 1f`). */
    fun clampToUnitCircle(nx: Float, ny: Float): Pair<Float, Float> {
        val mag = hypot(nx, ny)
        return if (mag <= 1f || mag == 0f) nx to ny else (nx / mag) to (ny / mag)
    }

    /**
     * Resolves the dominant cardinal direction when normalized offset exceeds [deadzone] (`28%`).
     * Returns null inside the deadzone.
     */
    fun dpadDirection(
        nx: Float,
        ny: Float,
        deadzone: Float = DPAD_DEADZONE,
    ): JoystickDirection? {
        val mag = magnitude(nx, ny)
        if (mag < deadzone) return null
        return if (abs(nx) >= abs(ny)) {
            if (nx >= 0f) JoystickDirection.RIGHT else JoystickDirection.LEFT
        } else {
            if (ny >= 0f) JoystickDirection.DOWN else JoystickDirection.UP
        }
    }

    /** Hold-repeat interval for D-Pad mode: `260ms` in mid-zone, `140ms` near the outer rim. */
    fun dpadRepeatIntervalMs(mag: Float): Long =
        if (mag.coerceIn(0f, 1f) >= FULL_RIM_THRESHOLD) REPEAT_FULL_RIM_MS else REPEAT_MID_ZONE_MS

    /**
     * Quadratically scaled relative cursor velocity per 16ms tick in Mouse mode.
     * Inside [deadzone] (`15%`), returns `(0, 0)`.
     */
    fun cursorVelocity(
        nx: Float,
        ny: Float,
        deadzone: Float = CURSOR_DEADZONE,
        maxSpeed: Float = CURSOR_MAX_DELTA_PX,
    ): Pair<Int, Int> {
        val (cx, cy) = clampToUnitCircle(nx, ny)
        val mag = magnitude(cx, cy)
        if (mag < deadzone) return 0 to 0
        val normalized = ((mag - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
        val curvedSpeed = normalized * normalized * maxSpeed
        val scale = curvedSpeed / mag
        return (cx * scale).roundToInt() to (cy * scale).roundToInt()
    }
}
