package com.example.jaasremote.ui.screens.modes

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TouchpadGesture
import com.example.jaasremote.domain.model.TouchpadGestureMath
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.JaasHapticType
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.components.performJaasHaptic
import com.example.jaasremote.ui.components.performSafeHaptic
import com.example.ui.theme.JaasTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dual-mode touchpad panel:
 *  - When [isBluetoothMouse] is true: real native Bluetooth HID Mouse Pointer
 *    (1-finger drag moves pointer, tap = left click, 2-finger tap = right click,
 *    2-finger vertical drag = scroll wheel, hold + drag = left-button drag,
 *    plus dedicated Left / Middle / Right / Scroll buttons).
 *  - Otherwise (Wi-Fi mode): preserves the existing P2 D-Pad gesture touchpad intact.
 */
@Composable
fun TouchpadModePanel(
    sensitivity: Float,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSensitivityChange: (Float) -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    isBluetoothMouse: Boolean = false,
    onMouseMove: (dx: Int, dy: Int, wheel: Int) -> Unit = { _, _, _ -> },
    onMouseClick: (button: Int) -> Unit = {},
    onMouseButtonHeld: (button: Int, held: Boolean) -> Unit = { _, _ -> },
    onMouseScroll: (wheelDelta: Int) -> Unit = {},
) {
    val colors = JaasTheme.colors
    val view = LocalView.current
    val density = LocalDensity.current
    val firstSwipePx = with(density) { TouchpadGestureMath.FIRST_SWIPE_DP.dp.toPx() }
    val repeatSwipePx = with(density) { TouchpadGestureMath.REPEAT_SWIPE_DP.dp.toPx() }
    val scope = rememberCoroutineScope()
    var touchPoint by remember { mutableStateOf<Offset?>(null) }
    var lastGestureLabel by remember { mutableStateOf<String?>(null) }
    var lastTapUpMs by remember { mutableLongStateOf(0L) }

    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentVibration by rememberUpdatedState(vibrationEnabled)
    val currentOnCommand by rememberUpdatedState(onCommand)
    val currentOnMouseMove by rememberUpdatedState(onMouseMove)
    val currentOnMouseClick by rememberUpdatedState(onMouseClick)
    val currentOnMouseButtonHeld by rememberUpdatedState(onMouseButtonHeld)
    val currentOnMouseScroll by rememberUpdatedState(onMouseScroll)

    val glowAlpha by animateFloatAsState(
        targetValue = if (touchPoint != null) 1f else 0f,
        label = "touchpad_glow_alpha",
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Large tactile touch surface
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(28.dp),
            accentHighlight = if (touchPoint != null) colors.accent else null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics {
                    contentDescription = if (isBluetoothMouse) {
                        "Bluetooth HID mouse pointer touchpad"
                    } else {
                        "Navigation touchpad surface"
                    }
                }
                .pointerInput(isBluetoothMouse) {
                    if (isBluetoothMouse) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            touchPoint = down.position

                            var prevPos = down.position
                            var prevTwoFingerY: Float? = null
                            var remX = 0f
                            var remY = 0f
                            var remScroll = 0f
                            var totalMovePx = 0f
                            var lastScrollHapticMs = 0L
                            var multiTouchUsed = false
                            var dragging = false
                            var releasedNormally = false

                            val dragHoldJob = scope.launch {
                                delay(DRAG_HOLD_DELAY_MS)
                                if (!multiTouchUsed && totalMovePx < 14f) {
                                    dragging = true
                                    performSafeHaptic(view, currentVibration, strong = true)
                                    lastGestureLabel = "Dragging…"
                                    currentOnMouseButtonHeld(HidMouseButton.LEFT, true)
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) {
                                        releasedNormally = true
                                        break
                                    }

                                    if (pressed.size >= 2) {
                                        multiTouchUsed = true
                                        dragHoldJob.cancel()
                                        val avgY = (pressed[0].position.y + pressed[1].position.y) * 0.5f
                                        touchPoint = Offset(
                                            (pressed[0].position.x + pressed[1].position.x) * 0.5f,
                                            avgY,
                                        )
                                        val lastY = prevTwoFingerY
                                        if (lastY != null) {
                                            val dy = avgY - lastY
                                            totalMovePx += abs(dy)
                                            remScroll += (dy / 22f) * currentSensitivity
                                            val wheelStep = remScroll.toInt().coerceIn(-10, 10)
                                            if (wheelStep != 0) {
                                                remScroll -= wheelStep
                                                val nowMs = SystemClock.elapsedRealtime()
                                                if (nowMs - lastScrollHapticMs >= 50L) {
                                                    lastScrollHapticMs = nowMs
                                                    performJaasHaptic(view, currentVibration, JaasHapticType.DETENT_TICK)
                                                }
                                                // Swipe down scrolls page up (natural scroll inverted to standard HID wheel)
                                                currentOnMouseScroll(-wheelStep)
                                                lastGestureLabel = if (wheelStep < 0) "Scroll Down" else "Scroll Up"
                                            }
                                        }
                                        prevTwoFingerY = avgY
                                    } else {
                                        prevTwoFingerY = null
                                        val c = pressed[0]
                                        touchPoint = c.position
                                        val dx = c.position.x - prevPos.x
                                        val dy = c.position.y - prevPos.y
                                        prevPos = c.position
                                        totalMovePx += abs(dx) + abs(dy)

                                        val scale = currentSensitivity * 1.15f
                                        remX += dx * scale
                                        remY += dy * scale
                                        val sendDx = remX.toInt().coerceIn(-127, 127)
                                        val sendDy = remY.toInt().coerceIn(-127, 127)
                                        if (sendDx != 0 || sendDy != 0) {
                                            remX -= sendDx
                                            remY -= sendDy
                                            currentOnMouseMove(sendDx, sendDy, 0)
                                        }
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            } finally {
                                dragHoldJob.cancel()
                                touchPoint = null
                                if (dragging) {
                                    currentOnMouseButtonHeld(HidMouseButton.LEFT, false)
                                    lastGestureLabel = "Drag released"
                                } else if (releasedNormally && totalMovePx < 16f) {
                                    performSafeHaptic(view, currentVibration, strong = false)
                                    if (multiTouchUsed) {
                                        lastGestureLabel = "Right Click"
                                        currentOnMouseClick(HidMouseButton.RIGHT)
                                    } else {
                                        lastGestureLabel = "Left Click"
                                        currentOnMouseClick(HidMouseButton.LEFT)
                                    }
                                }
                            }
                        }
                    } else {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            touchPoint = down.position

                            var prevPos = down.position
                            var accX = 0f
                            var accY = 0f
                            var swiped = false
                            var longPressed = false
                            var releasedNormally = false
                            var lastSwipeTimeMs = 0L

                            val longPressJob = scope.launch {
                                delay(LONG_PRESS_DELAY_MS)
                                if (!swiped) {
                                    longPressed = true
                                    performSafeHaptic(view, currentVibration, strong = true)
                                    lastGestureLabel = "Hold OK"
                                    currentOnCommand(
                                        TouchpadGesture.LONG_PRESS_START.command,
                                        TouchpadGesture.LONG_PRESS_START.action,
                                    )
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!change.pressed) {
                                        releasedNormally = true
                                        break
                                    }

                                    val currentPos = change.position
                                    touchPoint = currentPos
                                    val stepDx = currentPos.x - prevPos.x
                                    val stepDy = currentPos.y - prevPos.y
                                    prevPos = currentPos

                                    if (!longPressed) {
                                        accX += stepDx
                                        accY += stepDy
                                        val baseThreshold = if (swiped) repeatSwipePx else firstSwipePx
                                        val scaledThreshold = (baseThreshold / currentSensitivity.coerceIn(
                                            TouchpadGestureMath.MIN_SENSITIVITY,
                                            TouchpadGestureMath.MAX_SENSITIVITY,
                                        )).coerceAtLeast(10f)
                                        val gesture = TouchpadGestureMath.classifyDirectionalStep(
                                            dx = accX,
                                            dy = accY,
                                            thresholdPx = scaledThreshold,
                                        )
                                        val now = SystemClock.elapsedRealtime()
                                        if (gesture != null && now - lastSwipeTimeMs >= TouchpadGestureMath.SWIPE_STEP_INTERVAL_MS) {
                                            swiped = true
                                            longPressJob.cancel()
                                            accX = 0f
                                            accY = 0f
                                            lastSwipeTimeMs = now
                                            performSafeHaptic(view, currentVibration, strong = false)
                                            lastGestureLabel = gesture.command.label
                                            currentOnCommand(gesture.command, gesture.action)
                                        }
                                    }
                                    change.consume()
                                }
                            } finally {
                                longPressJob.cancel()
                                accX = 0f
                                accY = 0f
                                touchPoint = null
                                if (longPressed) {
                                    currentOnCommand(
                                        TouchpadGesture.LONG_PRESS_END.command,
                                        TouchpadGesture.LONG_PRESS_END.action,
                                    )
                                } else if (releasedNormally && !swiped) {
                                    val now = SystemClock.elapsedRealtime()
                                    val isDouble = now - lastTapUpMs <= DOUBLE_TAP_WINDOW_MS
                                    lastTapUpMs = now
                                    performSafeHaptic(view, currentVibration, strong = false)
                                    val tapGesture = if (isDouble) TouchpadGesture.DOUBLE_TAP else TouchpadGesture.TAP
                                    lastGestureLabel = if (isDouble) "Double Tap · OK" else "Tap · OK"
                                    currentOnCommand(tapGesture.command, tapGesture.action)
                                }
                            }
                        }
                    }
                }
                .testTag("touchpad_surface"),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val guideColor = if (colors.isDark) {
                    Color.White.copy(alpha = 0.08f)
                } else {
                    colors.accent.copy(alpha = 0.14f)
                }
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawLine(
                    color = guideColor,
                    start = Offset(cx - 28f, cy),
                    end = Offset(cx + 28f, cy),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = guideColor,
                    start = Offset(cx, cy - 28f),
                    end = Offset(cx, cy + 28f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
                touchPoint?.let { pos ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = 0.34f * glowAlpha),
                                Color.Transparent,
                            ),
                            center = pos,
                            radius = size.minDimension * 0.32f,
                        ),
                        center = pos,
                        radius = size.minDimension * 0.32f,
                    )
                    drawCircle(
                        color = colors.accent.copy(alpha = 0.65f * glowAlpha),
                        radius = 12f,
                        center = pos,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                Icon(
                    imageVector = if (isBluetoothMouse) Icons.Rounded.Mouse else Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = colors.accent.copy(alpha = 0.78f),
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = lastGestureLabel ?: if (isBluetoothMouse) {
                        stringResource(R.string.bt_touchpad_title)
                    } else {
                        stringResource(R.string.p2_touchpad_title)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (isBluetoothMouse) {
                        stringResource(R.string.bt_touchpad_hint)
                    } else {
                        stringResource(R.string.p2_touchpad_surface_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Dedicated Bluetooth HID mouse buttons (Left · Middle · Right · Scroll Up/Down)
        if (isBluetoothMouse) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MouseActionButton(
                    label = stringResource(R.string.bt_mouse_left),
                    surfaceStyle = surfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    onClick = { onMouseClick(HidMouseButton.LEFT) },
                    modifier = Modifier.weight(1.2f).testTag("bt_mouse_left_button"),
                )
                MouseActionButton(
                    label = stringResource(R.string.bt_mouse_middle),
                    surfaceStyle = surfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    onClick = { onMouseClick(HidMouseButton.MIDDLE) },
                    modifier = Modifier.weight(0.9f).testTag("bt_mouse_middle_button"),
                )
                MouseActionButton(
                    label = stringResource(R.string.bt_mouse_right),
                    surfaceStyle = surfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    onClick = { onMouseClick(HidMouseButton.RIGHT) },
                    modifier = Modifier.weight(1.2f).testTag("bt_mouse_right_button"),
                )
                RemoteTouchSurface(
                    contentDescription = "Scroll up",
                    vibrationEnabled = vibrationEnabled,
                    supportsRepeat = true,
                    onTap = {
                        performJaasHaptic(view, currentVibration, JaasHapticType.DETENT_TICK)
                        onMouseScroll(2)
                    },
                    modifier = Modifier.height(48.dp).weight(0.75f).clip(RoundedCornerShape(16.dp)).testTag("bt_mouse_scroll_up"),
                ) { pressed ->
                    AdaptiveSurfaceBox(surfaceStyle = surfaceStyle, shape = RoundedCornerShape(16.dp), pressed = pressed, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                RemoteTouchSurface(
                    contentDescription = "Scroll down",
                    vibrationEnabled = vibrationEnabled,
                    supportsRepeat = true,
                    onTap = {
                        performJaasHaptic(view, currentVibration, JaasHapticType.DETENT_TICK)
                        onMouseScroll(-2)
                    },
                    modifier = Modifier.height(48.dp).weight(0.75f).clip(RoundedCornerShape(16.dp)).testTag("bt_mouse_scroll_down"),
                ) { pressed ->
                    AdaptiveSurfaceBox(surfaceStyle = surfaceStyle, shape = RoundedCornerShape(16.dp), pressed = pressed, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Sensitivity slider card
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.p2_touchpad_sensitivity),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${((sensitivity * 10f).roundToInt() / 10f)}×",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent,
                    )
                }
                Slider(
                    value = sensitivity,
                    onValueChange = { value ->
                        val stepped = ((value * 10f).roundToInt() / 10f)
                            .coerceIn(TouchpadGestureMath.MIN_SENSITIVITY, TouchpadGestureMath.MAX_SENSITIVITY)
                        onSensitivityChange(stepped)
                    },
                    valueRange = TouchpadGestureMath.MIN_SENSITIVITY..TouchpadGestureMath.MAX_SENSITIVITY,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = if (colors.isDark) Color.White.copy(alpha = 0.16f) else colors.divider,
                    ),
                    modifier = Modifier.testTag("touchpad_sensitivity_slider"),
                )
            }
        }

        Text(
            text = if (isBluetoothMouse) {
                stringResource(R.string.bt_touchpad_note)
            } else {
                stringResource(R.string.p2_touchpad_note)
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )

        RemoteTouchSurface(
            contentDescription = stringResource(R.string.p2_touchpad_exit),
            vibrationEnabled = vibrationEnabled,
            onTap = onExit,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .testTag("touchpad_exit_button"),
        ) { pressed ->
            AdaptiveSurfaceBox(
                surfaceStyle = surfaceStyle,
                shape = RoundedCornerShape(24.dp),
                pressed = pressed,
                modifier = Modifier.fillMaxSize(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.p2_touchpad_exit),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun MouseActionButton(
    label: String,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    RemoteTouchSurface(
        contentDescription = "$label mouse button",
        vibrationEnabled = vibrationEnabled,
        onTap = onClick,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp)),
    ) { pressed ->
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(16.dp),
            pressed = pressed,
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (pressed) colors.accent else colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

private const val LONG_PRESS_DELAY_MS = 480L
private const val DRAG_HOLD_DELAY_MS = 420L
private const val DOUBLE_TAP_WINDOW_MS = 260L
private const val SWIPE_COOLDOWN_MS = 90L
