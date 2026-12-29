package com.example.jaasremote.ui.components

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.HapticIntensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tactile feedback vocabulary inspired by crisp Taptic Engine detents. */
enum class JaasHapticType {
    TAP,
    DETENT_TICK,
    SWITCH_ON,
    SWITCH_OFF,
    CONFIRM,
    RIM_BUMP,
    HOLD,
}

/**
 * Tactile low-latency remote button wrapper:
 *  - Immediate dispatch with zero artificial delay.
 *  - Non-blocking haptic feedback respecting the user's Vibration setting.
 *  - Optional auto-repeat while holding (for D-Pad and Volume).
 *  - Optional long-press start/end signals (for OK, Back, Home, Power).
 *  - Double-tap debounce guard against accidental double commands.
 *  - Spring-based scale press animation.
 *  - Minimum 48.dp touch target guaranteed.
 */
@Composable
fun RemoteTouchSurface(
    contentDescription: String,
    vibrationEnabled: Boolean,
    supportsRepeat: Boolean = false,
    supportsLongPress: Boolean = false,
    onTap: () -> Unit,
    onLongPressStart: (() -> Unit)? = null,
    onLongPressEnd: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    pressedScale: Float = 0.92f,
    onPressedChange: ((Boolean) -> Unit)? = null,
    content: @Composable BoxScope.(isPressed: Boolean) -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val currentVibration by rememberUpdatedState(vibrationEnabled)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongStart by rememberUpdatedState(onLongPressStart)
    val currentOnLongEnd by rememberUpdatedState(onLongPressEnd)
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "remote_press_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .indication(interactionSource, ripple(bounded = true))
            .pointerInput(supportsRepeat, supportsLongPress) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pressInteraction = PressInteraction.Press(down.position)
                        isPressed = true
                        currentOnPressedChange?.invoke(true)
                        scope.launch { interactionSource.emit(pressInteraction) }

                        var longStarted = false
                        var repeated = false
                        val holdJob = when {
                            supportsRepeat -> scope.launch {
                                delay(REPEAT_INITIAL_DELAY_MS)
                                while (true) {
                                    repeated = true
                                    performSafeHaptic(view, currentVibration, strong = false)
                                    currentOnTap()
                                    delay(REPEAT_INTERVAL_MS)
                                }
                            }
                            supportsLongPress && currentOnLongStart != null -> scope.launch {
                                delay(LONG_PRESS_THRESHOLD_MS)
                                longStarted = true
                                performSafeHaptic(view, currentVibration, strong = true)
                                currentOnLongStart?.invoke()
                            }
                            else -> null
                        }

                        val up = waitForUpOrCancellation()
                        holdJob?.cancel()
                        isPressed = false
                        currentOnPressedChange?.invoke(false)

                        if (up != null) {
                            scope.launch { interactionSource.emit(PressInteraction.Release(pressInteraction)) }
                            if (longStarted) {
                                currentOnLongEnd?.invoke()
                            } else if (!repeated) {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastTapMs >= TAP_DEBOUNCE_MS) {
                                    lastTapMs = now
                                    performSafeHaptic(view, currentVibration, strong = false)
                                    currentOnTap()
                                }
                            }
                        } else {
                            scope.launch { interactionSource.emit(PressInteraction.Cancel(pressInteraction)) }
                            if (longStarted) {
                                currentOnLongEnd?.invoke()
                            }
                        }
                    }
                }
            },
        content = { content(isPressed) },
    )
}

fun performSafeHaptic(view: View, enabled: Boolean, strong: Boolean) {
    performJaasHaptic(
        view = view,
        vibrationEnabled = enabled,
        type = if (strong) JaasHapticType.HOLD else JaasHapticType.TAP,
        intensity = HapticIntensity.MEDIUM,
    )
}

/**
 * Triggers platform-native, crisp tactile feedback mapped to [type] and scaled conservatively
 * by the user's [intensity] preference (`Light | Medium | Strong`). Always wrapped in `runCatching`.
 */
fun performJaasHaptic(
    view: View,
    vibrationEnabled: Boolean,
    type: JaasHapticType,
    intensity: HapticIntensity = HapticIntensity.MEDIUM,
) {
    if (!vibrationEnabled) return
    val constant = resolveHapticConstant(type, intensity)
    runCatching {
        view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
    }
}

private fun resolveHapticConstant(type: JaasHapticType, intensity: HapticIntensity): Int {
    val sdk = Build.VERSION.SDK_INT
    return when (type) {
        JaasHapticType.TAP -> when {
            intensity == HapticIntensity.LIGHT -> HapticFeedbackConstants.CLOCK_TICK
            intensity == HapticIntensity.STRONG && sdk >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
            sdk >= Build.VERSION_CODES.O_MR1 -> HapticFeedbackConstants.KEYBOARD_TAP
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }

        JaasHapticType.DETENT_TICK -> when {
            intensity == HapticIntensity.STRONG && sdk >= 34 -> HapticFeedbackConstants.SEGMENT_TICK
            sdk >= 34 -> HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            else -> HapticFeedbackConstants.CLOCK_TICK
        }

        JaasHapticType.SWITCH_ON -> when {
            sdk >= 34 -> HapticFeedbackConstants.TOGGLE_ON
            sdk >= Build.VERSION_CODES.O_MR1 -> HapticFeedbackConstants.KEYBOARD_TAP
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }

        JaasHapticType.SWITCH_OFF -> when {
            sdk >= 34 -> HapticFeedbackConstants.TOGGLE_OFF
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }

        JaasHapticType.CONFIRM -> when {
            intensity == HapticIntensity.LIGHT && sdk >= Build.VERSION_CODES.O_MR1 -> HapticFeedbackConstants.KEYBOARD_TAP
            sdk >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }

        JaasHapticType.RIM_BUMP -> when {
            intensity == HapticIntensity.LIGHT && sdk >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
            sdk >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
            else -> HapticFeedbackConstants.LONG_PRESS
        }

        JaasHapticType.HOLD -> when {
            intensity == HapticIntensity.LIGHT && sdk >= Build.VERSION_CODES.R -> HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
            else -> HapticFeedbackConstants.LONG_PRESS
        }
    }
}

/**
 * Reusable 60/120fps GPU-only spring press animation using `graphicsLayer` (`scaleX`/`scaleY`).
 * Observes press state via `PointerEventPass.Initial` without consuming events so click/ripple/drag
 * handlers continue to work normally underneath.
 */
fun Modifier.jaasSpringPress(
    scaleDown: Float = 0.94f,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "jaas_spring_press",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.none { it.pressed }) break
                    }
                } finally {
                    pressed = false
                }
            }
        }
}

private const val TAP_DEBOUNCE_MS = 75L
private const val REPEAT_INITIAL_DELAY_MS = 380L
private const val REPEAT_INTERVAL_MS = 105L
private const val LONG_PRESS_THRESHOLD_MS = 480L
