package com.example.jaasremote.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.JoystickDirection
import com.example.jaasremote.domain.model.JoystickMath
import com.example.jaasremote.domain.model.JoystickMode
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.UiStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interactive draggable thumb-puck Joystick supporting:
 *  - [JoystickMode.DPAD]: 28% deadzone, immediate cardinal emit + hold-repeat (260ms mid / 140ms rim), center tap = OK.
 *  - [JoystickMode.CURSOR]: 15% deadzone, 16ms (~60Hz) quadratic relative HID mouse delta loop, center tap = Left Click.
 *  Zero `Modifier.blur(` — uses layered gradients, crisp directional ticks, and bouncy spring-back.
 */
@Composable
fun VirtualJoystickWidget(
    mode: JoystickMode,
    appearance: RemoteCanvasAppearance,
    uiStyle: UiStyle,
    customization: RemoteCustomizationConfig,
    themeAccent: Color,
    themeText: Color,
    isSelected: Boolean,
    isEditMode: Boolean,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    onSelectInEdit: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onMouseMove: (Int, Int) -> Unit = { _, _ -> },
    onMouseLeftClick: () -> Unit = { onCommand(RemoteCommand.OK, KeyAction.TAP) },
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var activeDir by remember { mutableStateOf<JoystickDirection?>(null) }
    var isHolding by remember { mutableStateOf(false) }

    val curMode by rememberUpdatedState(mode)
    val curVibration by rememberUpdatedState(vibrationEnabled)
    val curIntensity by rememberUpdatedState(hapticIntensity)
    val curOnCommand by rememberUpdatedState(onCommand)
    val curOnMouseMove by rememberUpdatedState(onMouseMove)
    val curOnMouseLeftClick by rememberUpdatedState(onMouseLeftClick)

    fun dispatchDir(dir: JoystickDirection) {
        val cmd = when (dir) {
            JoystickDirection.UP -> RemoteCommand.UP
            JoystickDirection.DOWN -> RemoteCommand.DOWN
            JoystickDirection.LEFT -> RemoteCommand.LEFT
            JoystickDirection.RIGHT -> RemoteCommand.RIGHT
        }
        curOnCommand(cmd, KeyAction.TAP)
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize().testTag("virtual_joystick_${mode.name.lowercase()}"),
    ) {
        val outerSize = minOf(maxWidth, maxHeight)
        val puckSize = (outerSize * 0.42f).coerceIn(48.dp, 88.dp)
        val maxTravelPx = with(density) { ((outerSize - puckSize) / 2f).toPx().coerceAtLeast(16f) }
        val tapSlopPx = with(density) { 8.dp.toPx() }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(outerSize)
                .remoteAppearanceSurface(
                    appearance = appearance,
                    shape = CircleShape,
                    uiStyle = uiStyle,
                    customization = customization,
                    accentColor = themeAccent,
                    isSelected = isSelected,
                    borderWidth = if (isSelected) 2.dp else 1.5.dp,
                )
                .then(
                    if (isEditMode) {
                        Modifier.clickable(onClick = onSelectInEdit)
                    } else {
                        Modifier
                            .semantics {
                                contentDescription = if (mode == JoystickMode.DPAD) "Virtual D-Pad Joystick" else "Virtual Mouse Joystick"
                            }
                            .pointerInput(maxTravelPx) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    var normX = 0f
                                    var normY = 0f
                                    var maxDragPx = 0f
                                    var outsideDeadzone = false
                                    var hitRim = false
                                    var lastDir: JoystickDirection? = null
                                    isHolding = true

                                    val loopJob = scope.launch {
                                        if (curMode == JoystickMode.CURSOR) {
                                            while (true) {
                                                val (dx, dy) = JoystickMath.cursorVelocity(normX, normY)
                                                if (dx != 0 || dy != 0) curOnMouseMove(dx, dy)
                                                delay(JoystickMath.CURSOR_LOOP_INTERVAL_MS)
                                            }
                                        } else {
                                            // D-Pad hold-repeat driven by active direction & deflection magnitude
                                            while (true) {
                                                val dir = JoystickMath.dpadDirection(normX, normY)
                                                if (dir != null) {
                                                    val mag = JoystickMath.magnitude(normX, normY)
                                                    delay(JoystickMath.dpadRepeatIntervalMs(mag))
                                                    val stillDir = JoystickMath.dpadDirection(normX, normY)
                                                    if (stillDir != null) {
                                                        performJaasHaptic(view, curVibration, JaasHapticType.DETENT_TICK, curIntensity)
                                                        dispatchDir(stillDir)
                                                    }
                                                } else {
                                                    delay(40L)
                                                }
                                            }
                                        }
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            if (!change.pressed) break
                                            change.consume()

                                            val rawDx = change.position.x - center.x
                                            val rawDy = change.position.y - center.y
                                            maxDragPx = maxOf(maxDragPx, hypot(change.position.x - down.position.x, change.position.y - down.position.y))

                                            val (cx, cy) = JoystickMath.clampToUnitCircle(rawDx / maxTravelPx, rawDy / maxTravelPx)
                                            normX = cx
                                            normY = cy
                                            scope.launch {
                                                offsetX.snapTo(cx * maxTravelPx)
                                                offsetY.snapTo(cy * maxTravelPx)
                                            }

                                            val mag = JoystickMath.magnitude(cx, cy)
                                            val deadzone = if (curMode == JoystickMode.CURSOR) JoystickMath.CURSOR_DEADZONE else JoystickMath.DPAD_DEADZONE
                                            val nowOutside = mag >= deadzone
                                            if (nowOutside && !outsideDeadzone) {
                                                outsideDeadzone = true
                                                performJaasHaptic(view, curVibration, JaasHapticType.DETENT_TICK, curIntensity)
                                            } else if (!nowOutside) {
                                                outsideDeadzone = false
                                            }
                                            val nowRim = mag >= 0.94f
                                            if (nowRim && !hitRim) {
                                                hitRim = true
                                                performJaasHaptic(view, curVibration, JaasHapticType.RIM_BUMP, curIntensity)
                                            } else if (mag < 0.85f) {
                                                hitRim = false
                                            }

                                            if (curMode == JoystickMode.DPAD) {
                                                val dir = JoystickMath.dpadDirection(cx, cy)
                                                activeDir = dir
                                                if (dir != null && dir != lastDir) {
                                                    dispatchDir(dir)
                                                    lastDir = dir
                                                } else if (dir == null) {
                                                    lastDir = null
                                                }
                                            } else {
                                                activeDir = JoystickMath.dpadDirection(cx, cy, deadzone = JoystickMath.CURSOR_DEADZONE)
                                            }
                                        }
                                    } finally {
                                        loopJob.cancel()
                                        isHolding = false
                                        activeDir = null
                                        scope.launch {
                                            offsetX.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 560f))
                                        }
                                        scope.launch {
                                            offsetY.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 560f))
                                        }
                                        if (maxDragPx < tapSlopPx) {
                                            performJaasHaptic(view, curVibration, JaasHapticType.CONFIRM, curIntensity)
                                            if (curMode == JoystickMode.CURSOR) {
                                                curOnMouseLeftClick()
                                            } else {
                                                curOnCommand(RemoteCommand.OK, KeyAction.TAP)
                                            }
                                        } else if (outsideDeadzone) {
                                            performJaasHaptic(view, curVibration, JaasHapticType.TAP, curIntensity)
                                        }
                                    }
                                }
                            }
                    },
                ),
        ) {
            val tickInk = resolveAppearanceContentColor(appearance, themeText)
            // Recessed inner ring + directional glow + cardinal tick triangles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
                        center = c,
                        radius = r * 0.88f,
                    ),
                    radius = r * 0.88f,
                    center = c,
                )
                // Active directional wedge glow
                val dirGlowCenter = when (activeDir) {
                    JoystickDirection.UP -> Offset(c.x, c.y - r * 0.62f)
                    JoystickDirection.DOWN -> Offset(c.x, c.y + r * 0.62f)
                    JoystickDirection.LEFT -> Offset(c.x - r * 0.62f, c.y)
                    JoystickDirection.RIGHT -> Offset(c.x + r * 0.62f, c.y)
                    null -> null
                }
                if (dirGlowCenter != null) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(themeAccent.copy(alpha = 0.45f), Color.Transparent),
                            center = dirGlowCenter,
                            radius = r * 0.48f,
                        ),
                        center = dirGlowCenter,
                        radius = r * 0.48f,
                    )
                }
                // Crisp cardinal triangles
                val tickDist = r * 0.80f
                val triSize = 5.dp.toPx()
                val ink = tickInk
                fun drawTri(cx: Float, cy: Float, dir: JoystickDirection) {
                    val col = if (activeDir == dir) themeAccent else ink.copy(alpha = 0.48f)
                    val path = Path().apply {
                        when (dir) {
                            JoystickDirection.UP -> {
                                moveTo(cx, cy - triSize)
                                lineTo(cx - triSize, cy + triSize * 0.6f)
                                lineTo(cx + triSize, cy + triSize * 0.6f)
                            }
                            JoystickDirection.DOWN -> {
                                moveTo(cx, cy + triSize)
                                lineTo(cx - triSize, cy - triSize * 0.6f)
                                lineTo(cx + triSize, cy - triSize * 0.6f)
                            }
                            JoystickDirection.LEFT -> {
                                moveTo(cx - triSize, cy)
                                lineTo(cx + triSize * 0.6f, cy - triSize)
                                lineTo(cx + triSize * 0.6f, cy + triSize)
                            }
                            JoystickDirection.RIGHT -> {
                                moveTo(cx + triSize, cy)
                                lineTo(cx - triSize * 0.6f, cy - triSize)
                                lineTo(cx - triSize * 0.6f, cy + triSize)
                            }
                        }
                        close()
                    }
                    drawPath(path, col)
                }
                drawTri(c.x, c.y - tickDist, JoystickDirection.UP)
                drawTri(c.x, c.y + tickDist, JoystickDirection.DOWN)
                drawTri(c.x - tickDist, c.y, JoystickDirection.LEFT)
                drawTri(c.x + tickDist, c.y, JoystickDirection.RIGHT)
            }

            // Draggable spring-back metallic/glass thumb puck
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                    .size(puckSize)
                    .shadow(elevation = if (isHolding) 10.dp else 6.dp, shape = CircleShape, ambientColor = themeAccent, spotColor = Color.Black)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f),
                                themeAccent.copy(alpha = if (isHolding) 0.56f else 0.34f),
                                Color(0xFF1A2232).copy(alpha = 0.90f),
                            ),
                            center = Offset(puckSize.value * 0.6f, puckSize.value * 0.5f),
                        ),
                    )
                    .border(
                        width = if (isHolding) 2.dp else 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.72f), themeAccent.copy(alpha = 0.78f)),
                        ),
                        shape = CircleShape,
                    ),
            ) {
                Icon(
                    imageVector = if (mode == JoystickMode.CURSOR) Icons.Rounded.Mouse else Icons.Rounded.Gamepad,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size((puckSize * 0.36f).coerceIn(18.dp, 30.dp)),
                )
            }
        }
    }
}
