package com.example.jaasremote.ui.screens.modes

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.MouseCustomizationConfig
import com.example.jaasremote.domain.model.MouseMath
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.ui.components.AdaptiveSurfaceBox
import com.example.jaasremote.ui.components.RemoteSurfaceStyle
import com.example.jaasremote.ui.components.RemoteTouchSurface
import com.example.jaasremote.ui.components.iosLiquidGlassSurface
import com.example.ui.theme.JaasTheme
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class CustomButtonGesture { TAP, LONG_PRESS, DOUBLE_TAP }

/**
 * Advanced Mouse Studio supporting all 6 modes (A–F):
 *  A. Standard Touch Mouse
 *  B. Large Touchpad
 *  C. Precision Mouse
 *  D. Joystick Mouse (virtual thumbstick with dead zone & center reset)
 *  E. D-Pad Mouse
 *  F. Custom Mouse (user-defined reorderable buttons with tap / long-press / double-tap)
 */
@Composable
fun MouseStudioPanel(
    activeMode: MouseModeType,
    config: MouseCustomizationConfig,
    customButtons: List<InputCustomButton>,
    connectionState: ConnectionState,
    bluetoothState: BluetoothHidState,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSelectMode: (MouseModeType) -> Unit,
    onMouseMove: (dx: Int, dy: Int) -> Unit,
    onMouseClick: (button: Int) -> Unit,
    onMouseButtonHeld: (button: Int, held: Boolean) -> Unit,
    onMouseScroll: (wheelDelta: Int) -> Unit,
    onExecuteCustomButton: (button: InputCustomButton, gesture: CustomButtonGesture) -> Unit,
    onReleaseAll: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenStudioSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onConnectBluetooth: () -> Unit = onOpenBluetoothSettings,
) {
    val colors = JaasTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cfg = config.sanitized()
    var dragHeld by remember { mutableStateOf(false) }
    var airMouseActive by remember { mutableStateOf(false) }
    var airSensitivity by remember(cfg.pointerSensitivity) { mutableFloatStateOf(cfg.pointerSensitivity) }
    var precisionActive by remember(activeMode) { mutableStateOf(activeMode == MouseModeType.PRECISION) }
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    val currentOnMove by rememberUpdatedState(onMouseMove)
    val currentSensitivity by rememberUpdatedState(airSensitivity)
    val currentOnReleaseAll by rememberUpdatedState(onReleaseAll)

    LaunchedEffect(bluetoothState.isConnected) {
        if (!bluetoothState.isConnected) {
            if (airMouseActive) airMouseActive = false
            if (dragHeld) {
                dragHeld = false
                currentOnReleaseAll()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE -> {
                    isLifecycleResumed = false
                    if (dragHeld) {
                        dragHeld = false
                    }
                    currentOnReleaseAll()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Lifecycle-safe Gyroscope Air-Mouse with DisplayManager rotation remapping, low-pass smoothing, deadzone & 60Hz throttling
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val gyroAvailable = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
    }

    DisposableEffect(airMouseActive, bluetoothState.isConnected, isLifecycleResumed, sensorManager) {
        if (!airMouseActive || !bluetoothState.isConnected || !isLifecycleResumed || sensorManager == null) {
            onDispose { }
        } else {
            val gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
            if (gyro == null) {
                onDispose { }
            } else {
                val displayManager = context.getSystemService(DisplayManager::class.java)
                val gyroProcessor = MouseMath.GyroProcessor()
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                            ?: Surface.ROTATION_0
                        val delta = gyroProcessor.onSample(
                            rawX = event.values[0],
                            rawY = event.values[1],
                            rawZ = event.values[2],
                            surfaceRotation = rotation,
                            timestampNs = event.timestamp,
                            sensitivity = currentSensitivity,
                        )
                        if (delta != null) {
                            currentOnMove(delta.first, delta.second)
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sensorManager.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
                onDispose {
                    sensorManager.unregisterListener(listener)
                    gyroProcessor.reset()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            airMouseActive = false
            dragHeld = false
            currentOnReleaseAll()
        }
    }

    val leftButtonCode = if (cfg.leftHandedMode) HidMouseButton.RIGHT else HidMouseButton.LEFT
    val rightButtonCode = if (cfg.leftHandedMode) HidMouseButton.LEFT else HidMouseButton.RIGHT
    val leftLabel = if (cfg.leftHandedMode) "Right" else "Left"
    val rightLabel = if (cfg.leftHandedMode) "Left" else "Right"

    val activePillBg = colors.accent
    val activePillFg = remember(activePillBg) {
        if (activePillBg.luminance() > 0.42f) Color(0xFF0F172A) else Color.White
    }
    val warningPillFg = remember(colors.warning, colors.isDark) {
        if (!colors.isDark && colors.warning.luminance() > 0.35f) {
            lerp(colors.warning, Color(0xFF0F172A), 0.55f)
        } else {
            colors.warning
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Balanced single-line toolbar: compact active mode pill on left, frosted Air + Tune pills on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .height(34.dp)
                    .iosLiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        transparency = if (colors.isDark) 0.52f else 0.72f,
                        tintOverride = if (airMouseActive && bluetoothState.isConnected) {
                            colors.accent.copy(alpha = 0.22f)
                        } else null,
                    )
                    .padding(horizontal = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = if (!colors.isDark && colors.accent.luminance() > 0.35f) {
                        lerp(colors.accent, Color(0xFF0F172A), 0.50f)
                    } else colors.accent,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (airMouseActive && bluetoothState.isConnected) {
                        "Air · ${"%.1f".format(airSensitivity)}×"
                    } else {
                        "${activeMode.shortLabel} Pad"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (gyroAvailable) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .then(
                                if (airMouseActive) {
                                    Modifier
                                        .background(activePillBg, RoundedCornerShape(50))
                                        .border(1.dp, activePillBg, RoundedCornerShape(50))
                                } else {
                                    Modifier.iosLiquidGlassSurface(
                                        shape = RoundedCornerShape(50),
                                        transparency = if (colors.isDark) 0.54f else 0.74f,
                                    )
                                },
                            )
                            .clickable {
                                if (!bluetoothState.isConnected) {
                                    airMouseActive = false
                                    onConnectBluetooth()
                                } else {
                                    airMouseActive = !airMouseActive
                                }
                            }
                            .padding(horizontal = 12.dp)
                            .testTag("mouse_air_mouse_toggle"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = "Toggle Gyro Air-Mouse",
                                tint = if (airMouseActive) activePillFg else colors.textPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Air",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (airMouseActive) activePillFg else colors.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .iosLiquidGlassSurface(
                            shape = CircleShape,
                            transparency = if (colors.isDark) 0.54f else 0.74f,
                        )
                        .clickable(onClick = onOpenStudioSettings)
                        .testTag("mouse_open_studio_settings"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Customize mouse",
                        tint = if (!colors.isDark && colors.accent.luminance() > 0.35f) {
                            lerp(colors.accent, Color(0xFF0F172A), 0.50f)
                        } else colors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Crisp single-line frosted Bluetooth connection pill (zero 2-line wrapping)
        if (!bluetoothState.isConnected) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .iosLiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        transparency = if (colors.isDark) 0.58f else 0.78f,
                        tintOverride = colors.warning.copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                        borderOverride = colors.warning.copy(alpha = 0.48f),
                    )
                    .padding(start = 12.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("mouse_bt_required_banner"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BluetoothConnected,
                    contentDescription = null,
                    tint = warningPillFg,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Connect Bluetooth",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.warning.copy(alpha = if (colors.isDark) 0.24f else 0.22f))
                        .border(1.dp, colors.warning.copy(alpha = 0.50f), RoundedCornerShape(50))
                        .clickable(onClick = onConnectBluetooth)
                        .padding(horizontal = 12.dp)
                        .testTag("mouse_connect_bt_button"),
                ) {
                    Text(
                        text = "Connect",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = warningPillFg,
                        maxLines = 1,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenBluetoothSettings)
                        .testTag("mouse_bt_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Bluetooth settings",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Quick Air Mouse active strip with live 0.5x–3.0x speed tuning
        if (airMouseActive && bluetoothState.isConnected) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .iosLiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        transparency = if (colors.isDark) 0.56f else 0.76f,
                        tintOverride = colors.accent.copy(alpha = 0.16f),
                        borderOverride = colors.accent.copy(alpha = 0.42f),
                    )
                    .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                    .testTag("mouse_air_active_bar"),
            ) {
                Text(
                    text = "Air Mouse · ${"%.1f".format(airSensitivity)}×",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { airSensitivity = (airSensitivity - 0.2f).coerceIn(0.5f, 3.0f) }
                            .testTag("mouse_air_sens_down"),
                    ) {
                        Text("−", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { airSensitivity = (airSensitivity + 0.2f).coerceIn(0.5f, 3.0f) }
                            .testTag("mouse_air_sens_up"),
                    ) {
                        Text("+", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                }
            }
        }

        // Instant 6-mode frosted selector strip (matches Keys tab chip rhythm)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp)
                .testTag("mouse_mode_selector"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MouseModeType.entries.forEach { mode ->
                val selected = mode == activeMode
                val chipShape = RoundedCornerShape(14.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .then(
                            if (selected) {
                                Modifier
                                    .clip(chipShape)
                                    .background(activePillBg, chipShape)
                                    .border(1.dp, activePillBg, chipShape)
                            } else {
                                Modifier.iosLiquidGlassSurface(
                                    shape = chipShape,
                                    transparency = if (colors.isDark) 0.50f else 0.72f,
                                )
                            },
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 13.dp)
                        .testTag("mouse_mode_chip_${mode.name.lowercase()}"),
                ) {
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) activePillFg else colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Mode Body
        when (activeMode) {
            MouseModeType.STANDARD_TOUCH,
            MouseModeType.LARGE_TOUCHPAD,
            MouseModeType.PRECISION -> {
                val baseHeight = when (activeMode) {
                    MouseModeType.LARGE_TOUCHPAD -> (380f * cfg.touchpadSizeFraction.coerceAtLeast(0.72f)).dp
                    MouseModeType.PRECISION -> (300f * cfg.touchpadSizeFraction).dp
                    MouseModeType.STANDARD_TOUCH -> (290f * cfg.touchpadSizeFraction).dp
                    else -> 240.dp
                }.coerceIn(190.dp, 390.dp)

                if (activeMode == MouseModeType.PRECISION) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(cfg.buttonSpacingDp.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MouseActionButton(
                            label = if (precisionActive) "Precision ON (${(cfg.precisionScale * 100).toInt()}%)" else "Precision OFF",
                            icon = Icons.Rounded.CenterFocusStrong,
                            active = precisionActive,
                            height = 48.dp,
                            vibrationEnabled = vibrationEnabled,
                            onClick = { precisionActive = !precisionActive },
                            modifier = Modifier.weight(1f).testTag("mouse_precision_toggle"),
                        )
                    }
                }

                TouchPointerSurface(
                    height = baseHeight,
                    showGrid = activeMode == MouseModeType.PRECISION,
                    config = cfg,
                    precisionMode = precisionActive && activeMode == MouseModeType.PRECISION,
                    isHoldingDrag = dragHeld,
                    surfaceStyle = surfaceStyle,
                    onMove = onMouseMove,
                    onTapClick = { onMouseClick(leftButtonCode) },
                    onTwoFingerTap = { onMouseClick(rightButtonCode) },
                    onScroll = onMouseScroll,
                    onDragHoldChanged = { held ->
                        dragHeld = held
                        onMouseButtonHeld(leftButtonCode, held)
                    },
                )

                // Dedicated Left / Middle / Right / Hold-to-Drag / Scroll row
                MouseButtonsBar(
                    leftLabel = leftLabel,
                    rightLabel = rightLabel,
                    leftCode = leftButtonCode,
                    rightCode = rightButtonCode,
                    height = cfg.clickAreaHeightDp.dp,
                    spacing = cfg.buttonSpacingDp.dp,
                    dragHeld = dragHeld,
                    holdToDragEnabled = cfg.holdToDrag,
                    vibrationEnabled = vibrationEnabled,
                    onClick = onMouseClick,
                    onToggleDrag = {
                        val next = !dragHeld
                        dragHeld = next
                        onMouseButtonHeld(leftButtonCode, next)
                    },
                    onScroll = onMouseScroll,
                )
            }

            MouseModeType.JOYSTICK -> {
                JoystickMousePad(
                    deadZone = cfg.joystickDeadZone,
                    sensitivity = cfg.pointerSensitivity,
                    vibrationEnabled = vibrationEnabled,
                    onMove = onMouseMove,
                )
                MouseButtonsBar(
                    leftLabel = leftLabel,
                    rightLabel = rightLabel,
                    leftCode = leftButtonCode,
                    rightCode = rightButtonCode,
                    height = cfg.clickAreaHeightDp.dp,
                    spacing = cfg.buttonSpacingDp.dp,
                    dragHeld = dragHeld,
                    holdToDragEnabled = cfg.holdToDrag,
                    vibrationEnabled = vibrationEnabled,
                    onClick = onMouseClick,
                    onToggleDrag = {
                        val next = !dragHeld
                        dragHeld = next
                        onMouseButtonHeld(leftButtonCode, next)
                    },
                    onScroll = onMouseScroll,
                )
            }

            MouseModeType.DPAD_MOUSE -> {
                DpadMouseControls(
                    sensitivity = cfg.pointerSensitivity,
                    spacing = cfg.buttonSpacingDp.dp,
                    leftCode = leftButtonCode,
                    rightCode = rightButtonCode,
                    vibrationEnabled = vibrationEnabled,
                    onMove = onMouseMove,
                    onClick = onMouseClick,
                    onScroll = onMouseScroll,
                )
            }

            MouseModeType.CUSTOM_MOUSE -> {
                CustomMouseButtonsGrid(
                    buttons = customButtons.sortedBy { it.orderIndex },
                    height = cfg.clickAreaHeightDp.dp,
                    spacing = cfg.buttonSpacingDp.dp,
                    vibrationEnabled = vibrationEnabled,
                    onExecute = onExecuteCustomButton,
                    onOpenStudioSettings = onOpenStudioSettings,
                )
                MouseButtonsBar(
                    leftLabel = leftLabel,
                    rightLabel = rightLabel,
                    leftCode = leftButtonCode,
                    rightCode = rightButtonCode,
                    height = cfg.clickAreaHeightDp.dp,
                    spacing = cfg.buttonSpacingDp.dp,
                    dragHeld = dragHeld,
                    holdToDragEnabled = cfg.holdToDrag,
                    vibrationEnabled = vibrationEnabled,
                    onClick = onMouseClick,
                    onToggleDrag = {
                        val next = !dragHeld
                        dragHeld = next
                        onMouseButtonHeld(leftButtonCode, next)
                    },
                    onScroll = onMouseScroll,
                )
            }
        }

        // Close button
        RemoteTouchSurface(
            contentDescription = "Close mouse",
            vibrationEnabled = vibrationEnabled,
            onTap = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .testTag("mouse_close_button"),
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
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Text("Close Mouse", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun TouchPointerSurface(
    height: Dp,
    showGrid: Boolean,
    config: MouseCustomizationConfig,
    precisionMode: Boolean,
    isHoldingDrag: Boolean,
    surfaceStyle: RemoteSurfaceStyle,
    onMove: (Int, Int) -> Unit,
    onTapClick: () -> Unit,
    onTwoFingerTap: () -> Unit,
    onScroll: (Int) -> Unit,
    onDragHoldChanged: (Boolean) -> Unit,
) {
    val colors = JaasTheme.colors
    val currentConfig by rememberUpdatedState(config)
    val currentPrecision by rememberUpdatedState(precisionMode)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnTap by rememberUpdatedState(onTapClick)
    val currentOnTwoTap by rememberUpdatedState(onTwoFingerTap)
    val currentOnScroll by rememberUpdatedState(onScroll)
    val currentOnHold by rememberUpdatedState(onDragHoldChanged)
    val shape = RoundedCornerShape(24.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(
                width = if (isHoldingDrag) 2.dp else 1.dp,
                color = if (isHoldingDrag) colors.accent else colors.buttonBorder,
                shape = shape,
            )
            .background(
                if (surfaceStyle.isGlass) colors.surfaceElevated.copy(alpha = 0.55f)
                else colors.surfaceElevated,
            ),
    ) {
        // Primary Touchpad Surface (consumes all gestures cleanly, 60Hz throttled, double-tap & long-press drag)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .pointerInput(Unit) {
                    var lastTapUpTimeMs = 0L
                    var lastTapPos = Offset.Zero

                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        firstDown.consume()
                        val downTime = firstDown.uptimeMillis
                        val downPos = firstDown.position
                        var lastSingle = downPos
                        var lastTwoY: Float? = null
                        var totalDist = 0f
                        var maxPointers = 1
                        var dragActivated = false
                        var accumX = 0f
                        var accumY = 0f
                        var accumWheel = 0f
                        var lastMoveEmitMs = 0L
                        var lastScrollEmitMs = 0L

                        // Double-tap & hold/drag: engage left mouse button immediately on rapid second tap
                        if (currentConfig.holdToDrag &&
                            lastTapUpTimeMs > 0L &&
                            (downTime - lastTapUpTimeMs) <= DOUBLE_TAP_DRAG_WINDOW_MS &&
                            hypot(
                                (downPos.x - lastTapPos.x).toDouble(),
                                (downPos.y - lastTapPos.y).toDouble(),
                            ) <= DOUBLE_TAP_MAX_DIST_PX
                        ) {
                            dragActivated = true
                            lastTapUpTimeMs = 0L
                            currentOnHold(true)
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break

                                if (pressed.size >= 2) {
                                    maxPointers = 2
                                    val avgY = pressed.map { it.position.y }.average().toFloat()
                                    val prevY = lastTwoY
                                    val nowMs = pressed.first().uptimeMillis
                                    if (prevY != null && currentConfig.twoFingerScroll) {
                                        val dy = avgY - prevY
                                        totalDist += abs(dy)
                                        accumWheel += (-dy) * 0.12f * currentConfig.scrollSpeed.coerceIn(0.4f, 2.5f)
                                        if (abs(accumWheel) >= 1.0f && (nowMs - lastScrollEmitMs) >= POINTER_THROTTLE_MS) {
                                            val wheelStep = accumWheel.toInt().coerceIn(-8, 8)
                                            if (wheelStep != 0) {
                                                accumWheel -= wheelStep
                                                lastScrollEmitMs = nowMs
                                                currentOnScroll(wheelStep)
                                            }
                                        }
                                    }
                                    lastTwoY = avgY
                                    pressed.forEach { it.consume() }
                                } else {
                                    val ptr = pressed.first()
                                    lastTwoY = null
                                    val dxRaw = ptr.position.x - lastSingle.x
                                    val dyRaw = ptr.position.y - lastSingle.y
                                    lastSingle = ptr.position
                                    totalDist += hypot(dxRaw.toDouble(), dyRaw.toDouble()).toFloat()

                                    // Stationary long-press drag fallback
                                    if (!dragActivated &&
                                        currentConfig.holdToDrag &&
                                        maxPointers == 1 &&
                                        totalDist < 14f &&
                                        ptr.uptimeMillis - downTime > 450L
                                    ) {
                                        dragActivated = true
                                        currentOnHold(true)
                                    }

                                    if (abs(dxRaw) > 0.15f || abs(dyRaw) > 0.15f) {
                                        accumX += MouseMath.applyAcceleration(
                                            delta = dxRaw,
                                            sensitivity = currentConfig.pointerSensitivity,
                                            acceleration = currentConfig.pointerAcceleration,
                                            precisionMode = currentPrecision,
                                            precisionScale = currentConfig.precisionScale,
                                        )
                                        accumY += MouseMath.applyAcceleration(
                                            delta = dyRaw,
                                            sensitivity = currentConfig.pointerSensitivity,
                                            acceleration = currentConfig.pointerAcceleration,
                                            precisionMode = currentPrecision,
                                            precisionScale = currentConfig.precisionScale,
                                        )
                                        if (ptr.uptimeMillis - lastMoveEmitMs >= POINTER_THROTTLE_MS) {
                                            val sendX = accumX.toInt().coerceIn(-127, 127)
                                            val sendY = accumY.toInt().coerceIn(-127, 127)
                                            if (sendX != 0 || sendY != 0) {
                                                accumX -= sendX
                                                accumY -= sendY
                                                lastMoveEmitMs = ptr.uptimeMillis
                                                currentOnMove(sendX, sendY)
                                            }
                                        }
                                    }
                                    ptr.consume()
                                }
                            }

                            // Flush remaining fractional movement on lift
                            val remX = accumX.toInt().coerceIn(-127, 127)
                            val remY = accumY.toInt().coerceIn(-127, 127)
                            if (remX != 0 || remY != 0) {
                                currentOnMove(remX, remY)
                            }

                            if (!dragActivated && totalDist < 14f) {
                                if (maxPointers >= 2) {
                                    lastTapUpTimeMs = 0L
                                    currentOnTwoTap()
                                } else if (currentConfig.tapToClick) {
                                    lastTapUpTimeMs = System.currentTimeMillis()
                                    lastTapPos = downPos
                                    currentOnTap()
                                }
                            } else if (dragActivated) {
                                lastTapUpTimeMs = 0L
                            }
                        } finally {
                            if (dragActivated) {
                                currentOnHold(false)
                            }
                        }
                    }
                }
                .testTag("mouse_touchpad_surface"),
            contentAlignment = Alignment.Center,
        ) {
            if (showGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = colors.accent.copy(alpha = 0.14f)
                    val step = 36.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Icon(
                    imageVector = if (isHoldingDrag) Icons.Rounded.TouchApp else Icons.Rounded.Mouse,
                    contentDescription = null,
                    tint = if (isHoldingDrag) colors.accent else colors.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier.size(32.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        isHoldingDrag -> "Dragging (release to drop)"
                        precisionMode -> "Precision Surface · Slow Glide"
                        else -> "Slide move · Tap click · 2× tap drag"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        // Dedicated Right-Edge Scroll Wheel Strip (48dp wide accessible touch target)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .width(48.dp)
                .fillMaxSize()
                .background(colors.buttonSurface.copy(alpha = 0.55f))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        firstDown.consume()
                        var lastY = firstDown.position.y
                        var accumWheel = 0f
                        var lastEmitMs = 0L

                        while (true) {
                            val event = awaitPointerEvent()
                            val ptr = event.changes.firstOrNull { it.pressed } ?: break
                            val dy = ptr.position.y - lastY
                            lastY = ptr.position.y
                            accumWheel += (-dy) * 0.14f * currentConfig.scrollSpeed.coerceIn(0.4f, 2.5f)
                            if (abs(accumWheel) >= 1.0f && (ptr.uptimeMillis - lastEmitMs) >= POINTER_THROTTLE_MS) {
                                val step = accumWheel.toInt().coerceIn(-8, 8)
                                if (step != 0) {
                                    accumWheel -= step
                                    lastEmitMs = ptr.uptimeMillis
                                    currentOnScroll(step)
                                }
                            }
                            ptr.consume()
                        }
                    }
                }
                .padding(vertical = 12.dp)
                .testTag("mouse_scroll_strip"),
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Scroll wheel up",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                repeat(5) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(colors.textSecondary.copy(alpha = 0.4f)),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Scroll wheel down",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun JoystickMousePad(
    deadZone: Float,
    sensitivity: Float,
    vibrationEnabled: Boolean,
    onMove: (Int, Int) -> Unit,
) {
    val colors = JaasTheme.colors
    var normX by remember { mutableFloatStateOf(0f) }
    var normY by remember { mutableFloatStateOf(0f) }
    var active by remember { mutableStateOf(false) }
    val currentOnMove by rememberUpdatedState(onMove)

    LaunchedEffect(active, deadZone, sensitivity) {
        while (active) {
            val (dx, dy) = MouseMath.joystickVelocity(normX, normY, deadZone, sensitivity)
            if (dx != 0 || dy != 0) {
                currentOnMove(dx, dy)
            }
            delay(18L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            active = false
            normX = 0f
            normY = 0f
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(24.dp))
            .testTag("mouse_joystick_pad"),
    ) {
        Canvas(
            modifier = Modifier
                .size(210.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = minOf(size.width, size.height) / 2f * 0.85f
                        active = true
                        fun update(pos: Offset) {
                            val dx = (pos.x - center.x) / radius
                            val dy = (pos.y - center.y) / radius
                            val mag = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                            if (mag > 1f) {
                                normX = dx / mag
                                normY = dy / mag
                            } else {
                                normX = dx
                                normY = dy
                            }
                        }
                        update(down.position)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ptr = ev.changes.firstOrNull { it.pressed } ?: break
                            update(ptr.position)
                            ptr.consume()
                        }
                        active = false
                        normX = 0f
                        normY = 0f
                    }
                },
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f * 0.90f
            val travelR = size.minDimension / 2f * 0.85f
            val dzR = travelR * deadZone.coerceIn(0.05f, 0.45f)

            drawCircle(color = colors.buttonSurface, radius = outerR, center = center)
            drawCircle(color = colors.buttonBorder, radius = outerR, center = center, style = Stroke(width = 2.dp.toPx()))
            drawCircle(color = colors.accent.copy(alpha = 0.25f), radius = dzR, center = center, style = Stroke(width = 1.5.dp.toPx()))
            drawLine(colors.divider, Offset(center.x - outerR + 12f, center.y), Offset(center.x + outerR - 12f, center.y))
            drawLine(colors.divider, Offset(center.x, center.y - outerR + 12f), Offset(center.x, center.y + outerR - 12f))

            val thumb = Offset(center.x + normX * travelR, center.y + normY * travelR)
            drawCircle(color = if (active) colors.accent else colors.accent.copy(alpha = 0.72f), radius = 26.dp.toPx(), center = thumb)
            drawCircle(color = colors.onAccent.copy(alpha = 0.8f), radius = 6.dp.toPx(), center = thumb)
        }
    }
}

@Composable
private fun DpadMouseControls(
    sensitivity: Float,
    spacing: Dp,
    leftCode: Int,
    rightCode: Int,
    vibrationEnabled: Boolean,
    onMove: (Int, Int) -> Unit,
    onClick: (Int) -> Unit,
    onScroll: (Int) -> Unit,
) {
    val step = (14f * sensitivity.coerceIn(0.4f, 2.5f)).roundToInt().coerceIn(6, 48)
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().testTag("mouse_dpad_panel"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            Spacer(Modifier.weight(1f))
            MouseIconButton(Icons.Rounded.KeyboardArrowUp, "Move Up", Modifier.weight(1f), 64.dp, vibrationEnabled) {
                onMove(0, -step)
            }
            Spacer(Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            MouseIconButton(Icons.Rounded.KeyboardArrowLeft, "Move Left", Modifier.weight(1f), 64.dp, vibrationEnabled) {
                onMove(-step, 0)
            }
            MouseActionButton(
                label = "Click",
                active = true,
                height = 64.dp,
                vibrationEnabled = vibrationEnabled,
                onClick = { onClick(leftCode) },
                modifier = Modifier.weight(1f),
            )
            MouseIconButton(Icons.Rounded.KeyboardArrowRight, "Move Right", Modifier.weight(1f), 64.dp, vibrationEnabled) {
                onMove(step, 0)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            Spacer(Modifier.weight(1f))
            MouseIconButton(Icons.Rounded.KeyboardArrowDown, "Move Down", Modifier.weight(1f), 64.dp, vibrationEnabled) {
                onMove(0, step)
            }
            Spacer(Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            MouseActionButton("Scroll ↑", height = 48.dp, vibrationEnabled = vibrationEnabled, onClick = { onScroll(3) }, modifier = Modifier.weight(1f))
            MouseActionButton("Right Click", height = 48.dp, vibrationEnabled = vibrationEnabled, onClick = { onClick(rightCode) }, modifier = Modifier.weight(1f))
            MouseActionButton("Scroll ↓", height = 48.dp, vibrationEnabled = vibrationEnabled, onClick = { onScroll(-3) }, modifier = Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomMouseButtonsGrid(
    buttons: List<InputCustomButton>,
    height: Dp,
    spacing: Dp,
    vibrationEnabled: Boolean,
    onExecute: (InputCustomButton, CustomButtonGesture) -> Unit,
    onOpenStudioSettings: () -> Unit,
) {
    val colors = JaasTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = Modifier.fillMaxWidth().testTag("mouse_custom_grid"),
    ) {
        if (buttons.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenStudioSettings),
            ) {
                Text(
                    "No custom buttons yet. Tap to add in Studio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        } else {
            buttons.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    row.forEach { btn ->
                        val shape = RoundedCornerShape(16.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(height.coerceAtLeast(52.dp))
                                .clip(shape)
                                .background(colors.buttonSurface)
                                .border(1.dp, colors.buttonBorder, shape)
                                .combinedClickable(
                                    onClick = { onExecute(btn, CustomButtonGesture.TAP) },
                                    onLongClick = { onExecute(btn, CustomButtonGesture.LONG_PRESS) },
                                    onDoubleClick = { onExecute(btn, CustomButtonGesture.DOUBLE_TAP) },
                                )
                                .padding(horizontal = 12.dp)
                                .testTag("custom_mouse_btn_${btn.id}"),
                        ) {
                            Icon(
                                imageVector = customButtonIcon(btn.iconName),
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = btn.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (btn.isMacro) "${btn.macroSteps.size}-step Macro" else btn.tapAction.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MouseButtonsBar(
    leftLabel: String,
    rightLabel: String,
    leftCode: Int,
    rightCode: Int,
    height: Dp,
    spacing: Dp,
    dragHeld: Boolean,
    holdToDragEnabled: Boolean,
    vibrationEnabled: Boolean,
    onClick: (Int) -> Unit,
    onToggleDrag: () -> Unit,
    onScroll: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            MouseActionButton(
                label = leftLabel,
                height = height,
                vibrationEnabled = vibrationEnabled,
                onClick = { onClick(leftCode) },
                modifier = Modifier.weight(1.2f).testTag("mouse_btn_left"),
            )
            MouseActionButton(
                label = "Middle",
                height = height,
                vibrationEnabled = vibrationEnabled,
                onClick = { onClick(HidMouseButton.MIDDLE) },
                modifier = Modifier.weight(0.9f).testTag("mouse_btn_middle"),
            )
            MouseActionButton(
                label = rightLabel,
                height = height,
                vibrationEnabled = vibrationEnabled,
                onClick = { onClick(rightCode) },
                modifier = Modifier.weight(1.2f).testTag("mouse_btn_right"),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing)) {
            if (holdToDragEnabled) {
                MouseActionButton(
                    label = if (dragHeld) "Drop" else "Hold Drag",
                    active = dragHeld,
                    height = 48.dp,
                    vibrationEnabled = vibrationEnabled,
                    onClick = onToggleDrag,
                    modifier = Modifier.weight(1.2f).testTag("mouse_btn_drag_toggle"),
                )
            }
            MouseIconButton(Icons.Rounded.ArrowUpward, "Scroll Up", Modifier.weight(1f), 48.dp, vibrationEnabled) {
                onScroll(3)
            }
            MouseIconButton(Icons.Rounded.ArrowDownward, "Scroll Down", Modifier.weight(1f), 48.dp, vibrationEnabled) {
                onScroll(-3)
            }
        }
    }
}

@Composable
private fun MouseActionButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    active: Boolean = false,
    height: Dp = 48.dp,
    vibrationEnabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(14.dp)
    RemoteTouchSurface(
        contentDescription = label,
        vibrationEnabled = vibrationEnabled,
        onTap = onClick,
        modifier = modifier.height(height).clip(shape),
    ) { pressed ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    when {
                        active -> colors.accent
                        pressed -> colors.accent.copy(alpha = 0.22f)
                        else -> colors.buttonSurface
                    },
                )
                .border(1.dp, if (active) colors.accent else colors.buttonBorder, shape)
                .padding(horizontal = 8.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) colors.onAccent else colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = if (active) colors.onAccent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MouseIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    vibrationEnabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(14.dp)
    RemoteTouchSurface(
        contentDescription = contentDescription,
        vibrationEnabled = vibrationEnabled,
        onTap = onClick,
        modifier = modifier.height(height).clip(shape),
    ) { pressed ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(if (pressed) colors.accent.copy(alpha = 0.2f) else colors.buttonSurface)
                .border(1.dp, colors.buttonBorder, shape),
        ) {
            Icon(icon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun MouseStatusPill(label: String, active: Boolean) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) colors.success else colors.textMuted.copy(alpha = 0.5f)),
        )
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
    }
}

private fun customButtonIcon(name: String): ImageVector = when (name) {
    "ArrowBack" -> Icons.AutoMirrored.Rounded.ArrowBack
    "Home" -> Icons.Rounded.Home
    "PlayArrow" -> Icons.Rounded.PlayArrow
    "VolumeUp" -> Icons.Rounded.VolumeUp
    "VolumeDown" -> Icons.Rounded.VolumeDown
    else -> Icons.Rounded.TouchApp
}

private const val POINTER_THROTTLE_MS = 16L
private const val DOUBLE_TAP_DRAG_WINDOW_MS = 280L
private const val DOUBLE_TAP_MAX_DIST_PX = 56.0
