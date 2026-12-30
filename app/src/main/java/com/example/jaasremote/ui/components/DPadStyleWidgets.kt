package com.example.jaasremote.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.JoystickMode
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.UiStyle
import com.example.ui.theme.JaasTheme
import kotlin.math.abs

/** Beveled regular octagon shape for [DPadStyle.OCTAGON_PRO]. */
val OctagonDPadShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = 0.2929f
    moveTo(w * c, 0f)
    lineTo(w * (1f - c), 0f)
    lineTo(w, h * c)
    lineTo(w, h * (1f - c))
    lineTo(w * (1f - c), h)
    lineTo(w * c, h)
    lineTo(0f, h * (1f - c))
    lineTo(0f, h * c)
    close()
}

/**
 * Renders the 6 additional D-Pad geometries (`APPLE_TV_RING`, `OCTAGON_PRO`, `FLOATING_ARROWS`,
 * `SPLIT_PILLS`, `JOYSTICK_PUCK`, `RETRO_DISC`) using the unified [remoteAppearanceSurface]
 * and Taptic-style haptics.
 */
@Composable
fun ExtendedDPadGeometry(
    style: DPadStyle,
    item: RemoteCanvasItem,
    uiStyle: UiStyle,
    customization: RemoteCustomizationConfig,
    minSide: Dp,
    scaleFactor: Float,
    themeText: Color,
    themeAccent: Color,
    isSelected: Boolean,
    isEditMode: Boolean,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    onSelectTile: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    onMouseMove: (Int, Int) -> Unit,
) {
    val view = LocalView.current
    val contentColor = resolveAppearanceContentColor(item.appearance, themeText)

    fun fireArrow(cmd: RemoteCommand) {
        if (isEditMode) onSelectTile()
        else {
            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
            onCommand(cmd, KeyAction.TAP)
        }
    }

    fun fireOk() {
        if (isEditMode) onSelectTile()
        else {
            performJaasHaptic(view, vibrationEnabled, JaasHapticType.CONFIRM, hapticIntensity)
            onCommand(RemoteCommand.OK, KeyAction.TAP)
        }
    }

    when (style) {
        DPadStyle.APPLE_TV_RING -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(minSide)
                    .remoteAppearanceSurface(
                        appearance = item.appearance,
                        shape = CircleShape,
                        uiStyle = uiStyle,
                        customization = customization,
                        opacity = item.opacity,
                        accentColor = themeAccent,
                        isSelected = isSelected,
                        borderWidth = if (isSelected) 2.dp else 1.5.dp,
                    )
                    .then(if (isEditMode) Modifier.clickable(onClick = onSelectTile) else Modifier),
            ) {
                // Sleek outer metallic ring groove
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    drawCircle(
                        color = contentColor.copy(alpha = 0.22f),
                        radius = size.minDimension / 2f,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
                // Inner clickpad disc with swipe support
                val innerSize = (minSide * 0.56f).coerceIn(72.dp, 160.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(innerSize)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(contentColor.copy(alpha = 0.14f), themeAccent.copy(alpha = 0.08f)),
                            ),
                        )
                        .border(1.dp, contentColor.copy(alpha = 0.28f), CircleShape)
                        .then(
                            if (isEditMode) {
                                Modifier.clickable(onClick = onSelectTile)
                            } else {
                                Modifier
                                    .pointerInput(Unit) { detectTapGestures { fireOk() } }
                                    .pointerInput(Unit) {
                                        var tx = 0f
                                        var ty = 0f
                                        detectDragGestures(
                                            onDragStart = { tx = 0f; ty = 0f },
                                            onDrag = { change, d -> change.consume(); tx += d.x; ty += d.y },
                                            onDragEnd = {
                                                val th = 36f
                                                if (abs(tx) > abs(ty) && abs(tx) > th) fireArrow(if (tx > 0f) RemoteCommand.RIGHT else RemoteCommand.LEFT)
                                                else if (abs(ty) > th) fireArrow(if (ty > 0f) RemoteCommand.DOWN else RemoteCommand.UP)
                                            },
                                        )
                                    }
                            },
                        )
                        .testTag("dpad_ring_clickpad"),
                ) {
                    Text(
                        text = "OK",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = (13f * scaleFactor).coerceIn(11f, 18f).sp),
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                    )
                }
                DirectionalEdgeArrows(
                    arrowBoxSize = (40f * scaleFactor).coerceIn(34f, 48f).dp,
                    arrowIconSize = (20f * scaleFactor).coerceIn(16f, 28f).dp,
                    tint = contentColor.copy(alpha = 0.85f),
                    pad = 2.dp,
                    onArrow = ::fireArrow,
                )
            }
        }

        DPadStyle.OCTAGON_PRO -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(minSide)
                    .remoteAppearanceSurface(
                        appearance = item.appearance,
                        shape = OctagonDPadShape,
                        uiStyle = uiStyle,
                        customization = customization,
                        opacity = item.opacity,
                        accentColor = themeAccent,
                        isSelected = isSelected,
                        borderWidth = if (isSelected) 2.dp else 1.5.dp,
                    )
                    .then(if (isEditMode) Modifier.clickable(onClick = onSelectTile) else Modifier),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val c = size.minDimension / 2f
                    val r = size.minDimension * 0.42f
                    drawLine(themeAccent.copy(alpha = 0.28f), Offset(c - r * 0.7f, c - r * 0.7f), Offset(c + r * 0.7f, c + r * 0.7f), 1.5.dp.toPx())
                    drawLine(themeAccent.copy(alpha = 0.28f), Offset(c + r * 0.7f, c - r * 0.7f), Offset(c - r * 0.7f, c + r * 0.7f), 1.5.dp.toPx())
                }
                DirectionalEdgeArrows(
                    arrowBoxSize = (42f * scaleFactor).coerceIn(34f, 52f).dp,
                    arrowIconSize = (24f * scaleFactor).coerceIn(18f, 34f).dp,
                    tint = contentColor,
                    pad = 4.dp,
                    onArrow = ::fireArrow,
                )
                CenterOkButton(
                    size = (minSide * 0.34f).coerceIn(48.dp, 82.dp),
                    shape = OctagonDPadShape,
                    accent = themeAccent,
                    textColor = contentColor,
                    fontSp = (13f * scaleFactor).coerceIn(11f, 18f),
                    onClick = ::fireOk,
                )
            }
        }

        DPadStyle.FLOATING_ARROWS -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(minSide)
                    .then(if (isEditMode) Modifier.clickable(onClick = onSelectTile) else Modifier),
            ) {
                val pillSize = (minSide * 0.28f).coerceIn(48.dp, 64.dp)
                val iconDp = (26f * scaleFactor).coerceIn(20f, 34f).dp
                listOf(
                    Triple(Alignment.TopCenter, Icons.Rounded.KeyboardArrowUp, RemoteCommand.UP),
                    Triple(Alignment.BottomCenter, Icons.Rounded.KeyboardArrowDown, RemoteCommand.DOWN),
                    Triple(Alignment.CenterStart, Icons.Rounded.KeyboardArrowLeft, RemoteCommand.LEFT),
                    Triple(Alignment.CenterEnd, Icons.Rounded.KeyboardArrowRight, RemoteCommand.RIGHT),
                ).forEach { (align, icon, cmd) ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(align)
                            .minimumInteractiveComponentSize()
                            .size(pillSize)
                            .clip(CircleShape)
                            .background(themeAccent.copy(alpha = 0.12f))
                            .clickable { fireArrow(cmd) }
                            .testTag("dpad_arrow_${cmd.name.lowercase()}"),
                    ) {
                        Icon(icon, contentDescription = cmd.label, tint = themeAccent, modifier = Modifier.size(iconDp))
                    }
                }
                CenterOkButton(
                    size = (minSide * 0.34f).coerceIn(48.dp, 78.dp),
                    shape = CircleShape,
                    accent = themeAccent,
                    textColor = contentColor,
                    fontSp = (14f * scaleFactor).coerceIn(11f, 19f),
                    onClick = ::fireOk,
                )
            }
        }

        DPadStyle.SPLIT_PILLS -> {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(minSide)
                    .then(if (isEditMode) Modifier.clickable(onClick = onSelectTile) else Modifier),
            ) {
                val pillLong = (minSide * 0.38f).coerceIn(48.dp, 88.dp)
                val pillShort = (minSide * 0.26f).coerceIn(48.dp, 62.dp)
                val iconDp = (24f * scaleFactor).coerceIn(18f, 32f).dp
                val pillShape = RoundedCornerShape(50)

                val keySurface = Modifier.remoteAppearanceSurface(
                    appearance = item.appearance,
                    shape = pillShape,
                    uiStyle = uiStyle,
                    customization = customization,
                    opacity = item.opacity,
                    accentColor = themeAccent,
                    isSelected = isSelected,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.TopCenter).size(width = pillLong, height = pillShort).then(keySurface).clickable { fireArrow(RemoteCommand.UP) }.testTag("dpad_arrow_up"),
                ) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Up", tint = contentColor, modifier = Modifier.size(iconDp)) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).size(width = pillLong, height = pillShort).then(keySurface).clickable { fireArrow(RemoteCommand.DOWN) }.testTag("dpad_arrow_down"),
                ) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Down", tint = contentColor, modifier = Modifier.size(iconDp)) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.CenterStart).size(width = pillShort, height = pillLong).then(keySurface).clickable { fireArrow(RemoteCommand.LEFT) }.testTag("dpad_arrow_left"),
                ) { Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Left", tint = contentColor, modifier = Modifier.size(iconDp)) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.align(Alignment.CenterEnd).size(width = pillShort, height = pillLong).then(keySurface).clickable { fireArrow(RemoteCommand.RIGHT) }.testTag("dpad_arrow_right"),
                ) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Right", tint = contentColor, modifier = Modifier.size(iconDp)) }
                CenterOkButton(
                    size = (minSide * 0.30f).coerceIn(48.dp, 72.dp),
                    shape = CircleShape,
                    accent = themeAccent,
                    textColor = contentColor,
                    fontSp = (13f * scaleFactor).coerceIn(11f, 18f),
                    onClick = ::fireOk,
                )
            }
        }

        DPadStyle.JOYSTICK_PUCK -> {
            VirtualJoystickWidget(
                mode = JoystickMode.DPAD,
                appearance = item.appearance,
                uiStyle = uiStyle,
                customization = customization,
                themeAccent = themeAccent,
                themeText = themeText,
                isSelected = isSelected,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                onSelectInEdit = onSelectTile,
                onCommand = onCommand,
                onMouseMove = onMouseMove,
            )
        }

        DPadStyle.RETRO_DISC -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(minSide)
                    .remoteAppearanceSurface(
                        appearance = item.appearance,
                        shape = CircleShape,
                        uiStyle = uiStyle,
                        customization = customization,
                        opacity = item.opacity,
                        accentColor = themeAccent,
                        isSelected = isSelected,
                    )
                    .then(if (isEditMode) Modifier.clickable(onClick = onSelectTile) else Modifier),
            ) {
                val proj = JaasTheme.surfaceParams.buttonProjection.coerceIn(0f, 1f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f
                    if (proj > 0.02f) {
                        // Concave dished TV remote bevel rings
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.28f * proj),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.14f * proj),
                                ),
                                center = c,
                                radius = r * 0.92f,
                            ),
                            radius = r * 0.92f,
                            center = c,
                        )
                    }
                    drawCircle(contentColor.copy(alpha = 0.16f), radius = r * 0.72f, style = Stroke(1.dp.toPx()))
                    drawCircle(contentColor.copy(alpha = 0.20f), radius = r * 0.44f, style = Stroke(1.dp.toPx()))
                }
                DirectionalEdgeArrows(
                    arrowBoxSize = (42f * scaleFactor).coerceIn(34f, 52f).dp,
                    arrowIconSize = (24f * scaleFactor).coerceIn(18f, 34f).dp,
                    tint = contentColor,
                    pad = 6.dp,
                    onArrow = ::fireArrow,
                )
                CenterOkButton(
                    size = (minSide * 0.36f).coerceIn(48.dp, 82.dp),
                    shape = CircleShape,
                    accent = themeAccent,
                    textColor = contentColor,
                    fontSp = (14f * scaleFactor).coerceIn(11f, 19f),
                    onClick = ::fireOk,
                )
            }
        }

        else -> Unit
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.DirectionalEdgeArrows(
    arrowBoxSize: Dp,
    arrowIconSize: Dp,
    tint: Color,
    pad: Dp,
    onArrow: (RemoteCommand) -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = pad).minimumInteractiveComponentSize().size(arrowBoxSize).clip(CircleShape).clickable { onArrow(RemoteCommand.UP) }.testTag("dpad_arrow_up"),
    ) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Up", tint = tint, modifier = Modifier.size(arrowIconSize)) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = pad).minimumInteractiveComponentSize().size(arrowBoxSize).clip(CircleShape).clickable { onArrow(RemoteCommand.DOWN) }.testTag("dpad_arrow_down"),
    ) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Down", tint = tint, modifier = Modifier.size(arrowIconSize)) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.CenterStart).padding(start = pad).minimumInteractiveComponentSize().size(arrowBoxSize).clip(CircleShape).clickable { onArrow(RemoteCommand.LEFT) }.testTag("dpad_arrow_left"),
    ) { Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Left", tint = tint, modifier = Modifier.size(arrowIconSize)) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.align(Alignment.CenterEnd).padding(end = pad).minimumInteractiveComponentSize().size(arrowBoxSize).clip(CircleShape).clickable { onArrow(RemoteCommand.RIGHT) }.testTag("dpad_arrow_right"),
    ) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Right", tint = tint, modifier = Modifier.size(arrowIconSize)) }
}

@Composable
private fun CenterOkButton(
    size: Dp,
    shape: Shape,
    accent: Color,
    textColor: Color,
    fontSp: Float,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = 0.24f))
            .border(1.2.dp, accent.copy(alpha = 0.72f), shape)
            .clickable(onClick = onClick)
            .testTag("dpad_center_ok"),
    ) {
        Text(
            text = "OK",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = fontSp.sp),
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
        )
    }
}
