package com.example.jaasremote.ui.screens.modes

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TouchpadGesture
import com.example.jaasremote.domain.model.TouchpadGestureMath
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.components.performSafeHaptic
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Dedicated gesture touchpad mapped cleanly to supported Android TV Remote directional keys.
 * Uses unified single-loop gesture detection so swipes, taps, double-taps, and long presses
 * never conflict, never flood duplicate commands, and never stick a key down.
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
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var touchPoint by remember { mutableStateOf<Offset?>(null) }
    var lastGestureLabel by remember { mutableStateOf<String?>(null) }
    var lastTapUpMs by remember { mutableLongStateOf(0L) }

    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentVibration by rememberUpdatedState(vibrationEnabled)
    val currentOnCommand by rememberUpdatedState(onCommand)

    val glowAlpha by animateFloatAsState(
        targetValue = if (touchPoint != null) 1f else 0f,
        label = "touchpad_glow_alpha",
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Large tactile touch surface
        AdaptiveSurfaceBox(
            surfaceStyle = surfaceStyle,
            shape = RoundedCornerShape(28.dp),
            accentHighlight = if (touchPoint != null) ElectricCyan else null,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .semantics {
                    contentDescription = "Navigation touchpad surface"
                }
                .pointerInput(Unit) {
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
                                    val gesture = TouchpadGestureMath.classifyStep(
                                        dx = accX,
                                        dy = accY,
                                        sensitivity = currentSensitivity,
                                    )
                                    val now = SystemClock.elapsedRealtime()
                                    if (gesture != null && now - lastSwipeTimeMs >= SWIPE_COOLDOWN_MS) {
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
                .testTag("touchpad_surface"),
        ) {
            // Subtle precision crosshairs & radial touch glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val guideColor = Color.White.copy(alpha = 0.08f)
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
                                ElectricCyan.copy(alpha = 0.34f * glowAlpha),
                                Color.Transparent,
                            ),
                            center = pos,
                            radius = size.minDimension * 0.32f,
                        ),
                        center = pos,
                        radius = size.minDimension * 0.32f,
                    )
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.65f * glowAlpha),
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
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = ElectricCyan.copy(alpha = 0.72f),
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = lastGestureLabel ?: stringResource(R.string.p2_touchpad_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.p2_touchpad_surface_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.p2_touchpad_sensitivity),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${((sensitivity * 10f).roundToInt() / 10f)}×",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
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
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.testTag("touchpad_sensitivity_slider"),
                )
            }
        }

        Text(
            text = stringResource(R.string.p2_touchpad_note),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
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
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.p2_touchpad_exit),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

private const val LONG_PRESS_DELAY_MS = 480L
private const val DOUBLE_TAP_WINDOW_MS = 260L
private const val SWIPE_COOLDOWN_MS = 90L
