package com.example.jaasremote.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.domain.model.VolumeControlStyle
import com.example.jaasremote.domain.model.VolumeStepMath
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dispatches any of the 5 interactive Volume / Channel styles (`Rocker`, `Slider`, `Gear`,
 * `Switch`, `Steps`) with local level feedback, throttled command dispatches (~100ms),
 * and Taptic-style haptics. Strictly read-only selection tap when [isEditMode] is true.
 */
@Composable
fun InteractiveVolumeControl(
    item: RemoteCanvasItem,
    isVol: Boolean,
    isVertical: Boolean,
    reverseEnds: Boolean,
    shape: Shape,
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
) {
    val view = LocalView.current
    val downCmd = if (isVol) RemoteCommand.VOLUME_DOWN else RemoteCommand.DOWN
    val upCmd = if (isVol) RemoteCommand.VOLUME_UP else RemoteCommand.UP
    val muteCmd = if (isVol) RemoteCommand.MUTE else RemoteCommand.OK
    val labelText = if (isVol) "VOL" else "CH"
    val contentColor = resolveAppearanceContentColor(item.appearance, themeText)

    var level by remember(item.id) { mutableFloatStateOf(0.5f) }
    var lastDispatchMs by remember(item.id) { mutableLongStateOf(0L) }
    val curVibration by rememberUpdatedState(vibrationEnabled)
    val curIntensity by rememberUpdatedState(hapticIntensity)
    val curOnCommand by rememberUpdatedState(onCommand)

    fun fireStep(up: Boolean, hapticType: JaasHapticType = JaasHapticType.DETENT_TICK, ignoreThrottle: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!ignoreThrottle && now - lastDispatchMs < VolumeStepMath.MIN_DISPATCH_INTERVAL_MS) return
        lastDispatchMs = now
        val nextLevel = (level + if (up) 0.05f else -0.05f).coerceIn(0f, 1f)
        val hitBoundary = (up && level < 1f && nextLevel >= 1f) || (!up && level > 0f && nextLevel <= 0f)
        level = nextLevel
        performJaasHaptic(
            view = view,
            vibrationEnabled = curVibration,
            type = if (hitBoundary) JaasHapticType.RIM_BUMP else hapticType,
            intensity = curIntensity,
        )
        curOnCommand(if (up) upCmd else downCmd, KeyAction.TAP)
    }

    val surfaceMod = Modifier.remoteAppearanceSurface(
        appearance = item.appearance,
        shape = shape,
        uiStyle = uiStyle,
        customization = customization,
        opacity = item.opacity,
        accentColor = themeAccent,
        isSelected = isSelected,
    )

    when (item.volumeStyle) {
        VolumeControlStyle.ROCKER -> {
            RockerVolumeBody(
                isVertical = isVertical,
                reverseEnds = reverseEnds,
                labelText = labelText,
                contentColor = contentColor,
                accentColor = themeAccent,
                overallScale = item.overallScale,
                customization = customization,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                surfaceMod = surfaceMod,
                onSelectInEdit = onSelectInEdit,
                onStep = { up -> fireStep(up, JaasHapticType.TAP, ignoreThrottle = true) },
            )
        }

        VolumeControlStyle.SLIDER -> {
            SliderVolumeBody(
                isVertical = isVertical,
                labelText = labelText,
                level = level,
                contentColor = contentColor,
                accentColor = themeAccent,
                isEditMode = isEditMode,
                surfaceMod = surfaceMod,
                onSelectInEdit = onSelectInEdit,
                onTargetLevel = { target ->
                    val steps = VolumeStepMath.sliderDeltaSteps(level, target, steps = 20)
                    if (steps != 0) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastDispatchMs >= VolumeStepMath.MIN_DISPATCH_INTERVAL_MS) {
                            lastDispatchMs = now
                            val up = steps > 0
                            level = target.coerceIn(0f, 1f)
                            val hitEdge = level <= 0.001f || level >= 0.999f
                            performJaasHaptic(
                                view = view,
                                vibrationEnabled = curVibration,
                                type = if (hitEdge) JaasHapticType.RIM_BUMP else JaasHapticType.DETENT_TICK,
                                intensity = curIntensity,
                            )
                            curOnCommand(if (up) upCmd else downCmd, KeyAction.TAP)
                        }
                    }
                },
                onTapHalf = { up -> fireStep(up, JaasHapticType.TAP, ignoreThrottle = true) },
            )
        }

        VolumeControlStyle.GEAR_DIAL -> {
            GearDialVolumeBody(
                labelText = labelText,
                level = level,
                contentColor = contentColor,
                accentColor = themeAccent,
                appearance = item.appearance,
                uiStyle = uiStyle,
                customization = customization,
                isSelected = isSelected,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                onSelectInEdit = onSelectInEdit,
                onNotch = { up -> fireStep(up, JaasHapticType.DETENT_TICK, ignoreThrottle = true) },
                onCenterTap = {
                    performJaasHaptic(view, curVibration, JaasHapticType.SWITCH_ON, curIntensity)
                    curOnCommand(muteCmd, KeyAction.TAP)
                },
            )
        }

        VolumeControlStyle.RADIO_SWITCH -> {
            RadioSwitchVolumeBody(
                isVertical = isVertical,
                reverseEnds = reverseEnds,
                labelText = labelText,
                contentColor = contentColor,
                accentColor = themeAccent,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                surfaceMod = surfaceMod,
                onSelectInEdit = onSelectInEdit,
                onStep = { up ->
                    fireStep(
                        up = up,
                        hapticType = if (up) JaasHapticType.SWITCH_ON else JaasHapticType.SWITCH_OFF,
                        ignoreThrottle = true,
                    )
                },
            )
        }

        VolumeControlStyle.STEPPED_BARS -> {
            SteppedBarsVolumeBody(
                isVertical = isVertical,
                labelText = labelText,
                level = level,
                contentColor = contentColor,
                accentColor = themeAccent,
                isEditMode = isEditMode,
                surfaceMod = surfaceMod,
                onSelectInEdit = onSelectInEdit,
                onTargetLevel = { raw ->
                    val snapped = VolumeStepMath.steppedBarTargetLevel(raw, barCount = 10)
                    val delta = VolumeStepMath.sliderDeltaSteps(level, snapped, steps = 10)
                    if (delta != 0) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastDispatchMs >= VolumeStepMath.MIN_DISPATCH_INTERVAL_MS) {
                            lastDispatchMs = now
                            level = snapped
                            val hitEdge = level <= 0.001f || level >= 0.999f
                            performJaasHaptic(
                                view = view,
                                vibrationEnabled = curVibration,
                                type = if (hitEdge) JaasHapticType.RIM_BUMP else JaasHapticType.DETENT_TICK,
                                intensity = curIntensity,
                            )
                            curOnCommand(if (delta > 0) upCmd else downCmd, KeyAction.TAP)
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun RockerVolumeBody(
    isVertical: Boolean,
    reverseEnds: Boolean,
    labelText: String,
    contentColor: Color,
    accentColor: Color,
    overallScale: Float,
    customization: RemoteCustomizationConfig,
    isEditMode: Boolean,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    surfaceMod: Modifier,
    onSelectInEdit: () -> Unit,
    onStep: (up: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    Box(
        modifier = Modifier.fillMaxSize().then(surfaceMod),
        contentAlignment = Alignment.Center,
    ) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        propagateMinConstraints = true,
    ) {
        val iconDp = (RemoteGridEngine.computeProportionalIconDp(maxWidth.value, maxHeight.value, overallScale) *
            customization.iconSizeScale).coerceIn(14f, 34f).dp
        val fontSp = (RemoteGridEngine.computeProportionalFontSp(maxWidth.value, maxHeight.value, overallScale) * 0.9f)
            .coerceIn(10f, 15f).sp

        fun Modifier.halfAction(up: Boolean, tag: String): Modifier =
            if (isEditMode) {
                Modifier.clickable(onClick = onSelectInEdit).testTag(tag)
            } else {
                Modifier
                    .semantics { contentDescription = "$labelText ${if (up) "up" else "down"}" }
                    .pointerInput(up) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            onStep(up)
                            val job = scope.launch {
                                delay(360L)
                                while (true) {
                                    onStep(up)
                                    delay(110L)
                                }
                            }
                            try {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.changes.none { it.pressed }) break
                                }
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                    .testTag(tag)
            }

        if (isVertical) {
            val topIsUp = !reverseEnds
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().weight(1f).halfAction(topIsUp, "vol_rocker_top"),
                ) {
                    Icon(if (topIsUp) Icons.Rounded.Add else Icons.Rounded.Remove, contentDescription = null, tint = contentColor, modifier = Modifier.size(iconDp))
                }
                Text(labelText, style = MaterialTheme.typography.labelSmall.copy(fontSize = fontSp), fontWeight = FontWeight.SemiBold, color = accentColor, maxLines = 1)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().weight(1f).halfAction(!topIsUp, "vol_rocker_bottom"),
                ) {
                    Icon(if (topIsUp) Icons.Rounded.Remove else Icons.Rounded.Add, contentDescription = null, tint = contentColor, modifier = Modifier.size(iconDp))
                }
            }
        } else {
            val leftIsUp = reverseEnds
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxHeight().halfAction(leftIsUp, "vol_rocker_left"),
                ) {
                    Icon(if (leftIsUp) Icons.Rounded.Add else Icons.Rounded.Remove, contentDescription = null, tint = contentColor, modifier = Modifier.size(iconDp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Text(labelText, style = MaterialTheme.typography.labelSmall.copy(fontSize = fontSp), fontWeight = FontWeight.SemiBold, color = accentColor, maxLines = 1)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxHeight().halfAction(!leftIsUp, "vol_rocker_right"),
                ) {
                    Icon(if (leftIsUp) Icons.Rounded.Remove else Icons.Rounded.Add, contentDescription = null, tint = contentColor, modifier = Modifier.size(iconDp))
                }
            }
        }
        @Suppress("UNUSED_VARIABLE") val unused = Pair(view, Pair(vibrationEnabled, hapticIntensity))
    }
    }
}

@Composable
private fun SliderVolumeBody(
    isVertical: Boolean,
    labelText: String,
    level: Float,
    contentColor: Color,
    accentColor: Color,
    isEditMode: Boolean,
    surfaceMod: Modifier,
    onSelectInEdit: () -> Unit,
    onTargetLevel: (Float) -> Unit,
    onTapHalf: (Boolean) -> Unit,
) {
    val animLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "vol_slider_fill",
    )
    val isDark = com.example.ui.theme.JaasTheme.isDark
    val fillPrimary = if (isDark) Color.White.copy(alpha = 0.92f) else accentColor.copy(alpha = 0.88f)
    val fillSecondary = if (isDark) accentColor.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.92f)
    val trackBackdrop = if (isDark) Color(0xFF0F172A) else Color(0xFFE2E8F0)
    val primaryOnFillInk = if (fillPrimary.compositeOver(trackBackdrop).luminance() > 0.42f) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }
    val secondaryOnFillInk = if (fillSecondary.compositeOver(trackBackdrop).luminance() > 0.42f) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }
    val labelFillSample = androidx.compose.ui.graphics.lerp(fillSecondary, fillPrimary, 0.25f)
        .compositeOver(trackBackdrop)
    val horizontalLabelOnFillInk = if (labelFillSample.luminance() > 0.42f) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }
    val onFill = if (isVertical) {
        if (animLevel >= 0.45f) secondaryOnFillInk else contentColor
    } else {
        if (animLevel >= 0.22f) horizontalLabelOnFillInk else contentColor
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(surfaceMod)
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (isDark) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.26f),
            )
            .then(
                if (isEditMode) {
                    Modifier.clickable(onClick = onSelectInEdit)
                } else {
                    Modifier
                        .semantics { contentDescription = "$labelText slider ${(level * 100).roundToInt()} percent" }
                        .pointerInput(isVertical) {
                            detectTapGestures { pos ->
                                val up = if (isVertical) pos.y < size.height / 2f else pos.x >= size.width / 2f
                                onTapHalf(up)
                            }
                        }
                        .pointerInput(isVertical) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val frac = if (isVertical) {
                                    1f - (change.position.y / size.height.coerceAtLeast(1))
                                } else {
                                    change.position.x / size.width.coerceAtLeast(1)
                                }
                                onTargetLevel(frac.coerceIn(0f, 1f))
                            }
                        }
                },
            )
            .testTag("vol_style_slider"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f).coerceAtMost(24.dp.toPx())
            val fillBrush = if (isVertical) {
                Brush.verticalGradient(listOf(fillPrimary, fillSecondary))
            } else {
                Brush.horizontalGradient(listOf(fillSecondary, fillPrimary))
            }
            if (isVertical) {
                val h = size.height * animLevel
                if (h > 1f) {
                    drawRoundRect(
                        brush = fillBrush,
                        topLeft = Offset(0f, size.height - h),
                        size = Size(size.width, h),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                    // Subtle top meniscus sheen
                    drawLine(
                        color = Color.White.copy(alpha = 0.72f),
                        start = Offset(radius * 0.45f, (size.height - h) + 1.5.dp.toPx()),
                        end = Offset(size.width - radius * 0.45f, (size.height - h) + 1.5.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            } else {
                val w = size.width * animLevel
                if (w > 1f) {
                    drawRoundRect(
                        brush = fillBrush,
                        topLeft = Offset.Zero,
                        size = Size(w, size.height),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                    // Subtle vertical leading sheen
                    drawLine(
                        color = Color.White.copy(alpha = 0.72f),
                        start = Offset(w - 1.5.dp.toPx(), radius * 0.45f),
                        end = Offset(w - 1.5.dp.toPx(), size.height - radius * 0.45f),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isVertical) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Text(
                        "${(level * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (animLevel >= 0.85f) primaryOnFillInk else contentColor,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = if (level <= 0.01f) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (animLevel >= 0.16f) secondaryOnFillInk else contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = if (level <= 0.01f) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (animLevel >= 0.16f) secondaryOnFillInk else contentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    labelText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = onFill,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${(level * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (animLevel >= 0.88f) primaryOnFillInk else contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GearDialVolumeBody(
    labelText: String,
    level: Float,
    contentColor: Color,
    accentColor: Color,
    appearance: com.example.jaasremote.domain.model.RemoteCanvasAppearance,
    uiStyle: UiStyle,
    customization: RemoteCustomizationConfig,
    isSelected: Boolean,
    isEditMode: Boolean,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    onSelectInEdit: () -> Unit,
    onNotch: (up: Boolean) -> Unit,
    onCenterTap: () -> Unit,
) {
    var dialAngleDeg by remember { mutableFloatStateOf(0f) }
    var accumDeg by remember { mutableFloatStateOf(0f) }
    val curOnNotch by rememberUpdatedState(onNotch)
    val curOnCenterTap by rememberUpdatedState(onCenterTap)
    val view = LocalView.current

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().testTag("vol_style_gear_dial"),
    ) {
        val side = minOf(maxWidth, maxHeight)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(side)
                .remoteAppearanceSurface(
                    appearance = appearance,
                    shape = CircleShape,
                    uiStyle = uiStyle,
                    customization = customization,
                    accentColor = accentColor,
                    isSelected = isSelected,
                )
                .then(
                    if (isEditMode) {
                        Modifier.clickable(onClick = onSelectInEdit)
                    } else {
                        Modifier
                            .semantics { contentDescription = "$labelText rotary dial" }
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    curOnCenterTap()
                                }
                            }
                            .pointerInput(Unit) {
                                var prevAngle: Float? = null
                                detectDragGestures(
                                    onDragStart = { start ->
                                        prevAngle = VolumeStepMath.angleDeg(size.width / 2f, size.height / 2f, start.x, start.y)
                                        accumDeg = 0f
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val nextAngle = VolumeStepMath.angleDeg(size.width / 2f, size.height / 2f, change.position.x, change.position.y)
                                        val last = prevAngle
                                        if (last != null) {
                                            val delta = VolumeStepMath.shortestAngleDeltaDeg(last, nextAngle)
                                            dialAngleDeg += delta
                                            accumDeg += delta
                                            val (notches, rem) = VolumeStepMath.rotaryNotches(accumDeg, VolumeStepMath.MIN_NOTCH_DEGREES)
                                            if (notches != 0) {
                                                accumDeg = rem
                                                val up = notches > 0
                                                repeat(kotlin.math.abs(notches).coerceAtMost(3)) {
                                                    curOnNotch(up)
                                                }
                                            }
                                        }
                                        prevAngle = nextAngle
                                    },
                                    onDragEnd = { prevAngle = null },
                                    onDragCancel = { prevAngle = null },
                                )
                            }
                    },
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val toothCount = 24
                for (i in 0 until toothCount) {
                    val rad = ((i * (360f / toothCount)) + dialAngleDeg) * (PI / 180.0)
                    val inner = radius * 0.80f
                    val outer = radius * 0.96f
                    val major = i % 3 == 0
                    drawLine(
                        color = if (major) accentColor.copy(alpha = 0.85f) else contentColor.copy(alpha = 0.35f),
                        start = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat()),
                        end = Offset(center.x + (cos(rad) * outer).toFloat(), center.y + (sin(rad) * outer).toFloat()),
                        strokeWidth = if (major) 2.5.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Progress arc inside ring
                drawArc(
                    color = accentColor.copy(alpha = 0.20f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(center.x - radius * 0.66f, center.y - radius * 0.66f),
                    size = Size(radius * 1.32f, radius * 1.32f),
                )
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * level.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(center.x - radius * 0.66f, center.y - radius * 0.66f),
                    size = Size(radius * 1.32f, radius * 1.32f),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Text("${(level * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1)
            }
        }
        @Suppress("UNUSED_VARIABLE") val unused = Pair(view, Pair(vibrationEnabled, hapticIntensity))
    }
}

@Composable
private fun RadioSwitchVolumeBody(
    isVertical: Boolean,
    reverseEnds: Boolean,
    labelText: String,
    contentColor: Color,
    accentColor: Color,
    isEditMode: Boolean,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    surfaceMod: Modifier,
    onSelectInEdit: () -> Unit,
    onStep: (up: Boolean) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    var tiltDir by remember { mutableIntStateOf(0) } // -1 down, 0 neutral, +1 up
    val animTilt by animateFloatAsState(
        targetValue = tiltDir * 11f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 620f),
        label = "radio_switch_tilt",
    )

    fun Modifier.paddleZone(up: Boolean, tag: String): Modifier =
        if (isEditMode) {
            Modifier.clickable(onClick = onSelectInEdit).testTag(tag)
        } else {
            Modifier
                .semantics { contentDescription = "$labelText switch ${if (up) "up" else "down"}" }
                .pointerInput(up) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        tiltDir = if (up) 1 else -1
                        onStep(up)
                        val job = scope.launch {
                            delay(340L)
                            while (true) {
                                onStep(up)
                                delay(120L)
                            }
                        }
                        try {
                            while (true) {
                                val ev = awaitPointerEvent()
                                if (ev.changes.none { it.pressed }) break
                            }
                        } finally {
                            job.cancel()
                            tiltDir = 0
                        }
                    }
                }
                .testTag(tag)
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (isVertical) rotationX = animTilt else rotationY = animTilt
                cameraDistance = 12f * density
            }
            .then(surfaceMod)
            .testTag("vol_style_radio_switch"),
    ) {
        if (isVertical) {
            val topIsUp = !reverseEnds
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().weight(1f).paddleZone(topIsUp, "switch_top")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if ((topIsUp && tiltDir > 0) || (!topIsUp && tiltDir < 0)) accentColor else contentColor.copy(alpha = 0.25f)),
                        )
                        Text(if (topIsUp) "+" else "−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
                    }
                }
                Box(modifier = Modifier.fillMaxWidth(0.6f).height(2.dp).background(contentColor.copy(alpha = 0.20f)))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().weight(1f).paddleZone(!topIsUp, "switch_bottom")) {
                    Text(if (topIsUp) "−" else "+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
                }
            }
        } else {
            val leftIsUp = reverseEnds
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxHeight().weight(1f).paddleZone(leftIsUp, "switch_left")) {
                    Text(if (leftIsUp) "+" else "−", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (tiltDir != 0) accentColor else contentColor.copy(alpha = 0.28f)),
                    )
                    Text(labelText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = contentColor.copy(alpha = 0.85f), maxLines = 1)
                }
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxHeight().weight(1f).paddleZone(!leftIsUp, "switch_right")) {
                    Text(if (leftIsUp) "−" else "+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = contentColor)
                }
            }
        }
        @Suppress("UNUSED_VARIABLE") val unused = Pair(view, Pair(vibrationEnabled, hapticIntensity))
    }
}

@Composable
private fun SteppedBarsVolumeBody(
    isVertical: Boolean,
    labelText: String,
    level: Float,
    contentColor: Color,
    accentColor: Color,
    isEditMode: Boolean,
    surfaceMod: Modifier,
    onSelectInEdit: () -> Unit,
    onTargetLevel: (Float) -> Unit,
) {
    val barCount = 10
    val litBars = (level.coerceIn(0f, 1f) * barCount).roundToInt()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .then(surfaceMod)
            .then(
                if (isEditMode) {
                    Modifier.clickable(onClick = onSelectInEdit)
                } else {
                    Modifier
                        .semantics { contentDescription = "$labelText stepped bars $litBars of $barCount" }
                        .pointerInput(isVertical) {
                            detectTapGestures { pos ->
                                val frac = if (isVertical) 1f - (pos.y / size.height.coerceAtLeast(1)) else pos.x / size.width.coerceAtLeast(1)
                                onTargetLevel(frac.coerceIn(0f, 1f))
                            }
                        }
                        .pointerInput(isVertical) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val frac = if (isVertical) 1f - (change.position.y / size.height.coerceAtLeast(1)) else change.position.x / size.width.coerceAtLeast(1)
                                onTargetLevel(frac.coerceIn(0f, 1f))
                            }
                        }
                },
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("vol_style_stepped_bars"),
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                for (i in barCount downTo 1) {
                    val active = i <= litBars
                    val barColor = when {
                        !active -> contentColor.copy(alpha = 0.16f)
                        i >= 9 -> Color(0xFFEF4444)
                        i >= 7 -> Color(0xFFF59E0B)
                        else -> accentColor
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(3.dp))
                            .background(barColor),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                for (i in 1..barCount) {
                    val active = i <= litBars
                    val heightFrac = 0.36f + 0.64f * (i.toFloat() / barCount)
                    val barColor = when {
                        !active -> contentColor.copy(alpha = 0.16f)
                        i >= 9 -> Color(0xFFEF4444)
                        i >= 7 -> Color(0xFFF59E0B)
                        else -> accentColor
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(heightFrac)
                            .clip(RoundedCornerShape(3.dp))
                            .background(barColor),
                    )
                }
            }
        }
    }
}
