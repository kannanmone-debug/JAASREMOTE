package com.example.jaasremote.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.jaasremote.domain.model.BarPlacement
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.EditorPanelDockPosition
import com.example.jaasremote.domain.model.FreeAlignGuides
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.JoystickMode
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.QuadCornerButton
import com.example.jaasremote.domain.model.QuadCornerCodec
import com.example.jaasremote.domain.model.QuadCornerSlot
import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasLabelMode
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteGridHorizontalAlign
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.domain.model.VolumeControlStyle
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Minimal top Edit toolbar showing ONLY `Done`, `+ Add`, and a compact `⋮` overflow menu
 * (`Look / Model / Theme`, `Snap to Grid`, `Reset Layout`).
 */
@Composable
fun FreeformEditToolbar(
    snapEnabled: Boolean,
    onDone: () -> Unit,
    onAdd: () -> Unit,
    onToggleSnap: () -> Unit,
    onOpenModels: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.96f))
            .border(1.dp, colors.accent.copy(alpha = 0.45f), shape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag("freeform_edit_toolbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(
            onClick = onDone,
            contentPadding = PaddingValues(horizontal = 12.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
            modifier = Modifier
                .height(48.dp)
                .testTag("freeform_done_button"),
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Done", style = MaterialTheme.typography.labelLarge)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onAdd,
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.textPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("freeform_add_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(3.dp))
                Text("Add", style = MaterialTheme.typography.labelLarge)
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("freeform_more_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More layout options",
                        tint = colors.textPrimary,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Look, Theme & Model") },
                        leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onOpenModels()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (snapEnabled) "Snap to Grid: ON" else "Snap to Grid: OFF") },
                        leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleSnap()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Reset Layout", color = colors.error) },
                        leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = colors.error) },
                        onClick = {
                            menuExpanded = false
                            onReset()
                        },
                    )
                }
            }
        }
    }
}

private enum class EditBottomTab(val label: String, val icon: ImageVector) {
    MOVE("Move", Icons.Rounded.OpenWith),
    SIZE("Size", Icons.Rounded.AspectRatio),
    STYLE("Style", Icons.Rounded.Style),
    LOOK("Look", Icons.Rounded.Dashboard),
}

private data class PendingAutoFit(
    val itemId: String,
    val itemLabel: String,
    val targetRow: Int,
    val insertCenterCol: Float,
    val proposedCount: Int,
    val proposedColsEach: Int,
)

private fun formatColSpanLabel(colSpan: Int): String = when (colSpan) {
    3 -> "3/12 (1/4)"
    4 -> "4/12 (1/3)"
    6 -> "6/12 (1/2)"
    9 -> "9/12 (3/4)"
    12 -> "12/12 (Full)"
    else -> "$colSpan/12 cols"
}

private val OvalTileShape: Shape = GenericShape { size, _ ->
    addOval(Rect(0f, 0f, size.width, size.height))
}

/** Smooth cubic-Bezier Apple-style squircle unmistakably distinct from Circle, Oval, and Rounded. */
private val SquircleTileShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = minOf(w, h) * 0.44f
    val k = 0.86f * c
    moveTo(0f, c)
    cubicTo(0f, c - k, c - k, 0f, c, 0f)
    lineTo(w - c, 0f)
    cubicTo(w - c + k, 0f, w, c - k, w, c)
    lineTo(w, h - c)
    cubicTo(w, h - c + k, w - c + k, h, w - c, h)
    lineTo(c, h)
    cubicTo(c - k, h, 0f, h - c + k, 0f, h - c)
    close()
}

private fun resolveTileShape(
    item: RemoteCanvasItem,
    customization: RemoteCustomizationConfig = RemoteCustomizationConfig(),
): Shape = when (item.shape) {
    RemoteCanvasShape.CIRCLE -> CircleShape
    RemoteCanvasShape.OVAL -> OvalTileShape
    RemoteCanvasShape.SQUARE -> RoundedCornerShape(4.dp)
    RemoteCanvasShape.ROUNDED_SQUARE -> {
        val radius = if (item.cornerRadiusDp == 14f) {
            14.dp
        } else {
            item.cornerRadiusDp.coerceIn(6f, 22f).dp
        }
        RoundedCornerShape(radius)
    }
    RemoteCanvasShape.PILL -> RoundedCornerShape(50)
    RemoteCanvasShape.SQUIRCLE -> SquircleTileShape
}

/**
 * Collision-free 12-subcolumn integer grid editor & live remote renderer.
 *
 * Supports:
 * - Zero-overlap integer subcell placement & variable per-row heights (`computeRowHeightsDp`)
 * - Selectable grid spacing (`Tight 2dp`, `Compact 4dp`, `Normal 8dp`, `Spacious 12dp`)
 * - Quick span presets + custom Width Scale / Height / Overall Scale + 2-finger pinch-to-resize
 * - All 6 shapes (Round, Oval, Square, Rounded, Pill, Squircle) + Orientation + Rotation (0/90/180/270)
 */
@Composable
fun FreeformRemoteCanvas(
    items: List<RemoteCanvasItem>,
    isEditMode: Boolean,
    snapEnabled: Boolean,
    surfaceTheme: RemoteSurfaceTheme,
    selectedModel: RemoteScreenModel,
    onSelectModel: (RemoteScreenModel) -> Unit,
    onSelectTheme: (RemoteSurfaceTheme) -> Unit,
    installedApps: List<TvAppItem>,
    savedMacros: List<InputCustomButton>,
    onItemsChange: (List<RemoteCanvasItem>) -> Unit,
    onExecuteItem: (RemoteCanvasItem) -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    dPadStyle: DPadStyle = DPadStyle.CLASSIC_CIRCLE,
    quadCornerButtons: List<QuadCornerButton> = QuadCornerButton.defaults(),
    onSelectDPadStyle: (DPadStyle) -> Unit = {},
    onUpdateQuadCornerButtons: (List<QuadCornerButton>) -> Unit = {},
    gridSpacing: GridSpacingPreset = GridSpacingPreset.NORMAL,
    customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    onGridSpacingChange: (GridSpacingPreset) -> Unit = {},
    onCustomBackgroundChange: (CustomBackgroundConfig) -> Unit = {},
    onClearCustomBackground: () -> Unit = {},
    onExecuteAction: (String, String) -> Unit = { _, _ -> },
    showModelsSheet: Boolean = false,
    onDismissModelsSheet: () -> Unit = {},
    customization: RemoteCustomizationConfig = RemoteCustomizationConfig(),
    uiStyle: UiStyle = UiStyle.CLASSIC,
    customButtons: List<CustomButtonDefinition> = emptyList(),
    onCustomButtonAction: (CustomButtonDefinition, Boolean) -> Unit = { _, _ -> },
    surfaceStyle: RemoteSurfaceStyle? = null,
    transportBarConfig: TransportBarConfig = TransportBarConfig(),
    modeTabBarConfig: ModeTabBarConfig = ModeTabBarConfig(),
    showMediaTab: Boolean = false,
    showNumpadTab: Boolean = false,
    onTransportBarConfigChange: (TransportBarConfig) -> Unit = {},
    onModeTabBarConfigChange: (ModeTabBarConfig) -> Unit = {},
    onToggleMediaTab: (Boolean) -> Unit = {},
    onToggleNumpadTab: (Boolean) -> Unit = {},
    onResetBars: () -> Unit = {},
    requestedBarEditTarget: String? = null,
    requestedBarEditNonce: Int = 0,
    onSelectedBarTargetChange: (String?) -> Unit = {},
    transportBarContent: (@Composable (isSelected: Boolean, onSelectInEdit: () -> Unit, Modifier) -> Unit)? = null,
    modeBarContent: (@Composable (isSelected: Boolean, onSelectInEdit: () -> Unit, Modifier) -> Unit)? = null,
    activeTransport: RemoteTransport = RemoteTransport.BLUETOOTH,
    activeMode: RemoteMode = RemoteMode.REMOTE,
    connectionState: ConnectionState = ConnectionState.Disconnected,
    bluetoothState: BluetoothHidState = BluetoothHidState(),
    hasSavedDevice: Boolean = false,
    isWifiOnline: Boolean = true,
    onSplitBarAction: (String) -> Unit = {},
    editorPanelDockPosition: EditorPanelDockPosition = EditorPanelDockPosition.BOTTOM,
    onEditorPanelDockPositionChange: (EditorPanelDockPosition) -> Unit = {},
    canvasLayoutMode: CanvasLayoutMode = CanvasLayoutMode.GRID,
    onCanvasLayoutModeChange: (CanvasLayoutMode) -> Unit = {},
    vibrationEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    onMouseMove: (Int, Int) -> Unit = { _, _ -> },
    onEnterEditMode: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val view = LocalView.current
    val density = LocalDensity.current
    val baseSafeItems = remember(items) { RemoteGridEngine.resolveNonOverlapping(items) }
    val safeItems = remember(baseSafeItems, dPadStyle, quadCornerButtons) {
        RemoteGridEngine.adjustBottomControlsForDPadStyle(baseSafeItems, dPadStyle, quadCornerButtons)
    }
    val visibleItems = remember(safeItems, customization) {
        RemoteGridEngine.applyCustomizationVisibility(safeItems, customization)
    }
    val normalizedCorners = remember(quadCornerButtons) { QuadCornerCodec.normalize(quadCornerButtons) }
    var selectedId by remember(isEditMode) { mutableStateOf<String?>(null) }
    var selectedCornerSlot by remember(isEditMode) { mutableStateOf<QuadCornerSlot?>(null) }
    var swapModeForId by remember { mutableStateOf<String?>(null) }
    var swapCornerSlot by remember { mutableStateOf<QuadCornerSlot?>(null) }
    var activeTab by remember(isEditMode) { mutableStateOf<EditBottomTab?>(null) }
    var pendingAutoFit by remember(isEditMode) { mutableStateOf<PendingAutoFit?>(null) }
    var focusedBarTarget by remember(isEditMode) { mutableStateOf<String?>(null) }
    var activeResizeLabel by remember { mutableStateOf<String?>(null) }

    val editEntryPop = remember { Animatable(1f) }
    var wasEditMode by remember { mutableStateOf(isEditMode) }
    LaunchedEffect(isEditMode) {
        if (isEditMode && !wasEditMode) {
            editEntryPop.snapTo(1f)
            editEntryPop.animateTo(1.02f, animationSpec = tween(durationMillis = 100))
            editEntryPop.animateTo(1f, animationSpec = tween(durationMillis = 140))
        }
        wasEditMode = isEditMode
    }

    LaunchedEffect(isEditMode, requestedBarEditNonce, requestedBarEditTarget) {
        if (isEditMode && requestedBarEditNonce > 0 && requestedBarEditTarget != null) {
            selectedId = null
            selectedCornerSlot = null
            focusedBarTarget = requestedBarEditTarget
            onSelectedBarTargetChange(requestedBarEditTarget)
            activeTab = EditBottomTab.LOOK
        }
    }

    val applyTransportSplit: (Boolean) -> Unit = { split ->
        val isGlass = uiStyle == UiStyle.LIQUID_GLASS
        val nextCfg = transportBarConfig.copy(isSplit = split)
        val nextItems = if (split) {
            RemoteGridEngine.splitTransportBarItems(safeItems, nextCfg, isGlass)
        } else {
            RemoteGridEngine.regroupTransportBarItems(safeItems)
        }
        onTransportBarConfigChange(nextCfg)
        onItemsChange(nextItems)
        if (split) {
            focusedBarTarget = null
            onSelectedBarTargetChange(null)
            selectedId = nextItems.firstOrNull { RemoteGridEngine.isSplitTransportAction(it.action) }?.id
        } else {
            selectedId = null
            focusedBarTarget = "TRANSPORT"
            onSelectedBarTargetChange("TRANSPORT")
        }
    }

    val applyModeSplit: (Boolean) -> Unit = { split ->
        val isGlass = uiStyle == UiStyle.LIQUID_GLASS
        val nextCfg = modeTabBarConfig.copy(isSplit = split)
        val nextItems = if (split) {
            RemoteGridEngine.splitModeBarItems(safeItems, nextCfg, showMediaTab, showNumpadTab, isGlass)
        } else {
            RemoteGridEngine.regroupModeBarItems(safeItems)
        }
        onModeTabBarConfigChange(nextCfg)
        onItemsChange(nextItems)
        if (split) {
            focusedBarTarget = null
            onSelectedBarTargetChange(null)
            selectedId = nextItems.firstOrNull { RemoteGridEngine.isSplitModeAction(it.action) }?.id
        } else {
            selectedId = null
            focusedBarTarget = "MODE"
            onSelectedBarTargetChange("MODE")
        }
    }

    val resetAllBarsAndSplitItems: () -> Unit = {
        val cleaned = RemoteGridEngine.regroupModeBarItems(
            RemoteGridEngine.regroupTransportBarItems(safeItems),
        )
        if (cleaned != safeItems) {
            onItemsChange(cleaned)
        }
        selectedId = null
        focusedBarTarget = null
        onSelectedBarTargetChange(null)
        onResetBars()
    }

    val selectedItem = remember(safeItems, selectedId) { safeItems.firstOrNull { it.id == selectedId } }
    val selectedCorner = remember(normalizedCorners, selectedCornerSlot) {
        selectedCornerSlot?.let { slot -> normalizedCorners.firstOrNull { it.slot == slot } }
    }
    val hiddenItems = remember(safeItems) { safeItems.filter { it.isHidden } }

    val gapVal = RemoteGridEngine.effectiveGridGapDp(gridSpacing, customization)
    val gapDp = gapVal.dp
    val rowHeightsDp = remember(visibleItems, gapVal, customization.buttonSizeScale, customization.dpadScale) {
        RemoteGridEngine.computeRowHeightsDp(
            items = visibleItems,
            gapDp = gapVal,
            buttonSizeScale = customization.buttonSizeScale,
            dpadScale = customization.dpadScale,
        )
    }
    val totalRows = rowHeightsDp.size.coerceAtLeast(1)

    // Snap any MIDDLE bar insertion row outside the interior of multi-row blocks (e.g., D-Pad) so it never slices them.
    fun safeMiddleRow(rawRow: Int): Int {
        val r = rawRow.coerceIn(0, totalRows)
        val blocker = visibleItems.firstOrNull { !it.isHidden && it.rowSpan > 1 && r > it.row && r < it.row + it.rowSpan }
        return if (blocker != null) {
            val distTop = r - blocker.row
            val distBot = (blocker.row + blocker.rowSpan) - r
            if (distTop <= distBot) blocker.row else (blocker.row + blocker.rowSpan).coerceAtMost(totalRows)
        } else {
            r
        }
    }

    val showMiddleTransport = !transportBarConfig.isSplit &&
        transportBarContent != null &&
        transportBarConfig.placement == BarPlacement.MIDDLE &&
        (transportBarConfig.visible || isEditMode)
    val showMiddleMode = !modeTabBarConfig.isSplit &&
        modeBarContent != null &&
        modeTabBarConfig.placement == BarPlacement.MIDDLE &&
        (modeTabBarConfig.visible || isEditMode)

    val middleTransportRow = if (showMiddleTransport) safeMiddleRow(transportBarConfig.middleRowIndex) else -1
    val middleModeRow = if (showMiddleMode) safeMiddleRow(modeTabBarConfig.middleRowIndex) else -1

    var middleTransportHeightPx by remember { mutableIntStateOf(0) }
    var middleModeHeightPx by remember { mutableIntStateOf(0) }
    val middleTransportHeightDp = if (showMiddleTransport) {
        with(density) { if (middleTransportHeightPx > 0) middleTransportHeightPx.toDp().value else 46f }
    } else 0f
    val middleModeHeightDp = if (showMiddleMode) {
        with(density) { if (middleModeHeightPx > 0) middleModeHeightPx.toDp().value else 52f }
    } else 0f

    val middleSlotsLayout = remember(
        rowHeightsDp,
        gapVal,
        showMiddleTransport,
        showMiddleMode,
        middleTransportRow,
        middleModeRow,
        middleTransportHeightDp,
        middleModeHeightDp,
    ) {
        val rowTops = FloatArray(totalRows)
        var transportY = 0f
        var modeY = 0f
        var acc = 0f
        for (r in 0..totalRows) {
            if (showMiddleTransport && middleTransportRow == r) {
                transportY = acc
                acc += middleTransportHeightDp + gapVal
            }
            if (showMiddleMode && middleModeRow == r) {
                modeY = acc
                acc += middleModeHeightDp + gapVal
            }
            if (r < totalRows) {
                rowTops[r] = acc
                acc += rowHeightsDp[r] + gapVal
            }
        }
        val totalGridH = (acc - gapVal).coerceAtLeast(RemoteGridEngine.BASE_ROW_DP)
        Triple(rowTops.toList(), totalGridH, transportY to modeY)
    }

    val rowOffsetsDp = middleSlotsLayout.first
    val gridHeightDp = middleSlotsLayout.second.dp
    val middleTransportOffsetDp = middleSlotsLayout.third.first
    val middleModeOffsetDp = middleSlotsLayout.third.second

    val isFreeCanvas = canvasLayoutMode == CanvasLayoutMode.FREE
    var lastCanvasWidthDp by remember { mutableFloatStateOf(RemoteGridEngine.FREE_DEFAULT_CANVAS_WIDTH_DP) }
    val freeSeededVisibleItems = remember(
        visibleItems,
        isFreeCanvas,
        lastCanvasWidthDp,
        gapVal,
        customization.buttonSizeScale,
        customization.dpadScale,
        rowOffsetsDp,
        rowHeightsDp,
    ) {
        if (!isFreeCanvas) visibleItems
        else RemoteGridEngine.seedFreePositionsFromGrid(
            items = visibleItems,
            canvasWidthDp = lastCanvasWidthDp,
            gapDp = gapVal,
            buttonSizeScale = customization.buttonSizeScale,
            dpadScale = customization.dpadScale,
            rowOffsetsDpOverride = rowOffsetsDp,
            rowHeightsDpOverride = rowHeightsDp,
        )
    }
    // Fixed minimum scrollable height (760.dp, growing dynamically if items go lower):
    // opening/closing the Customize panel NEVER changes canvas height or squishes items!
    val canvasHeightDp = remember(isFreeCanvas, freeSeededVisibleItems, gridHeightDp) {
        if (isFreeCanvas) RemoteGridEngine.computeFreeCanvasHeightDp(freeSeededVisibleItems).dp
        else gridHeightDp
    }
    val renderItems = if (isFreeCanvas) freeSeededVisibleItems else visibleItems

    val themeAccent = colors.accent
    val canvasScrollState = rememberScrollState()
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var inspectorHeightPx by remember { mutableIntStateOf(0) }
    val isDockedTop = editorPanelDockPosition == EditorPanelDockPosition.TOP
    var panelDragOffsetY by remember(isEditMode, editorPanelDockPosition) { mutableFloatStateOf(0f) }

    // Scroll any tapped button into unobstructed canvas view whether panel is docked Bottom or Top
    LaunchedEffect(
        isEditMode,
        selectedId,
        activeTab,
        inspectorHeightPx,
        viewportHeightPx,
        editorPanelDockPosition,
        rowOffsetsDp,
        rowHeightsDp,
        isFreeCanvas,
    ) {
        if (!isEditMode || selectedId == null || inspectorHeightPx <= 0 || viewportHeightPx <= 0) return@LaunchedEffect
        val item = renderItems.firstOrNull { it.id == selectedId && !it.isHidden } ?: return@LaunchedEffect
        val topClearancePx = if (isDockedTop) with(density) { (inspectorHeightPx.toDp() + 16.dp).toPx() } else 0f
        val (itemTopDp, itemBottomDp) = if (isFreeCanvas) {
            val fy = item.freeYdp ?: 0f
            val fh = item.freeHeightDp ?: item.heightDp
            fy to (fy + fh)
        } else {
            val startR = item.row.coerceIn(0, rowOffsetsDp.size - 1)
            val endR = (item.row + item.rowSpan - 1).coerceIn(startR, rowOffsetsDp.size - 1)
            rowOffsetsDp.getOrElse(startR) { 0f } to
                (rowOffsetsDp.getOrElse(endR) { 0f } + rowHeightsDp.getOrElse(endR) { RemoteGridEngine.BASE_ROW_DP })
        }
        val itemTopPx = topClearancePx + with(density) { itemTopDp.dp.toPx() }
        val itemBottomPx = topClearancePx + with(density) { itemBottomDp.dp.toPx() }
        val marginPx = with(density) { 20.dp.toPx() }

        if (isDockedTop) {
            val visibleTopPx = inspectorHeightPx + marginPx
            val underflow = visibleTopPx - (itemTopPx - canvasScrollState.value)
            if (underflow > 0f) {
                canvasScrollState.animateScrollTo((canvasScrollState.value - underflow).roundToInt().coerceAtLeast(0))
            }
        } else {
            val visibleBottomPx = (viewportHeightPx - inspectorHeightPx - marginPx).coerceAtLeast(0f)
            val overflow = itemBottomPx - canvasScrollState.value - visibleBottomPx
            if (overflow > 0f) {
                canvasScrollState.animateScrollTo((canvasScrollState.value + overflow).roundToInt())
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeightPx = it.height },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(canvasScrollState),
        ) {
            if (isEditMode && isDockedTop && abs(panelDragOffsetY) < 40f) {
                val topClearanceDp = with(density) { inspectorHeightPx.toDp() } + 16.dp
                Spacer(Modifier.height(topClearanceDp))
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeightDp)
                    .then(
                        if (isEditMode) {
                            Modifier.clickable(
                                interactionSource = null,
                                indication = null,
                                onClick = {
                                    selectedId = null
                                    selectedCornerSlot = null
                                    focusedBarTarget = null
                                    onSelectedBarTargetChange(null)
                                },
                            )
                        } else {
                            // Long-press empty canvas space (~550ms) to enter Edit Mode without
                            // interfering with hold-to-repeat controls (D-Pad, VOL, CH, Joystick).
                            Modifier.pointerInput(isEditMode, vibrationEnabled, hapticIntensity) {
                                detectTapGestures(
                                    onLongPress = {
                                        performJaasHaptic(view, vibrationEnabled, JaasHapticType.RIM_BUMP, hapticIntensity)
                                        onEnterEditMode()
                                    },
                                )
                            }
                        },
                    )
                    .testTag("freeform_remote_canvas"),
            ) {
                val totalWidthDp = maxWidth.value.coerceAtLeast(180f)
                SideEffect {
                    if (kotlin.math.abs(lastCanvasWidthDp - totalWidthDp) > 0.5f) {
                        lastCanvasWidthDp = totalWidthDp
                    }
                }
                val totalWidthPx = with(density) { maxWidth.toPx() }
                val gapPx = with(density) { gapDp.toPx() }
                val subColUnitPx = ((totalWidthPx + gapPx) / RemoteGridEngine.GRID_COLUMNS.toFloat())
                    .coerceAtLeast(1f)
                val rowHeightsPx = remember(rowHeightsDp, density) {
                    rowHeightsDp.map { with(density) { it.dp.toPx() } }
                }
                val rowOffsetsPx = remember(rowOffsetsDp, density) {
                    rowOffsetsDp.map { with(density) { it.dp.toPx() } }
                }

                var draggingId by remember { mutableStateOf<String?>(null) }
                var previewRow by remember { mutableIntStateOf(-1) }
                var previewCol by remember { mutableIntStateOf(-1) }
                var previewCenterCol by remember { mutableFloatStateOf(0f) }
                var previewPlan by remember {
                    mutableStateOf<RemoteGridEngine.DragDropPlan>(RemoteGridEngine.DragDropPlan.NoChange)
                }
                var activeAlignGuides by remember { mutableStateOf(FreeAlignGuides()) }

                // Dashed 1.dp magnetic alignment guides when dragging in Free Canvas mode
                if (isEditMode && isFreeCanvas && draggingId != null) {
                    val vGuideDp = activeAlignGuides.verticalGuideXdp
                    val hGuideDp = activeAlignGuides.horizontalGuideYdp
                    if (vGuideDp != null || hGuideDp != null) {
                        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
                        Canvas(modifier = Modifier.fillMaxSize().zIndex(9f)) {
                            val guideColor = themeAccent.copy(alpha = 0.80f)
                            val strokePx = 1.dp.toPx()
                            vGuideDp?.let { gx ->
                                val xPx = gx.dp.toPx()
                                drawLine(
                                    color = guideColor,
                                    start = Offset(xPx, 0f),
                                    end = Offset(xPx, size.height),
                                    strokeWidth = strokePx,
                                    pathEffect = dashEffect,
                                )
                            }
                            hGuideDp?.let { gy ->
                                val yPx = gy.dp.toPx()
                                drawLine(
                                    color = guideColor,
                                    start = Offset(0f, yPx),
                                    end = Offset(size.width, yPx),
                                    strokeWidth = strokePx,
                                    pathEffect = dashEffect,
                                )
                            }
                        }
                    }
                }

                // Subtle 12-subcolumn grid guides when editing in GRID mode + snap guides enabled
                if (isEditMode && !isFreeCanvas && snapEnabled) {
                    val slotColor = themeAccent.copy(alpha = 0.08f)
                    val borderColor = themeAccent.copy(alpha = 0.20f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        for (r in 0 until totalRows) {
                            val y = rowOffsetsPx.getOrElse(r) { 0f }
                            val h = rowHeightsPx.getOrElse(r) { with(density) { RemoteGridEngine.BASE_ROW_DP.dp.toPx() } }
                            // Draw 4 main columns cleanly (3 subcolumns each) for uncluttered visual guidance
                            for (mainCol in 0 until 4) {
                                val x = mainCol * 3 * subColUnitPx
                                val w = (3 * subColUnitPx - gapPx).coerceAtLeast(1f)
                                drawRoundRect(
                                    color = slotColor,
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                )
                                drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f),
                                )
                            }
                        }
                    }
                }

                // Target slot highlight or between-buttons insertion bar shown while dragging
                val activeDragItem = draggingId?.let { id -> safeItems.firstOrNull { it.id == id } }
                val baseRowFallbackPx = with(density) { RemoteGridEngine.BASE_ROW_DP.dp.toPx() }
                val lastGridBottomPx = if (totalRows > 0) {
                    rowOffsetsPx[totalRows - 1] + rowHeightsPx[totalRows - 1] + gapPx
                } else 0f
                fun previewRowTopPx(row: Int): Float = when {
                    row < 0 -> 0f
                    row < totalRows -> rowOffsetsPx[row]
                    else -> lastGridBottomPx + (row - totalRows) * (baseRowFallbackPx + gapPx)
                }
                fun previewBandHeightPx(startRow: Int, rowSpan: Int): Float {
                    val safeStart = startRow.coerceAtLeast(0)
                    val safeEnd = (safeStart + rowSpan - 1).coerceAtLeast(safeStart)
                    val topY = previewRowTopPx(safeStart)
                    val bottomY = if (safeEnd < totalRows) {
                        rowOffsetsPx[safeEnd] + rowHeightsPx[safeEnd]
                    } else {
                        previewRowTopPx(safeEnd) + baseRowFallbackPx
                    }
                    return (bottomY - topY).coerceAtLeast(baseRowFallbackPx)
                }
                if (isEditMode && !isFreeCanvas && activeDragItem != null) {
                    when (val plan = previewPlan) {
                        is RemoteGridEngine.DragDropPlan.FreeDrop -> {
                            val tx = plan.col * subColUnitPx
                            val ty = previewRowTopPx(plan.row)
                            val tw = (plan.colSpan * subColUnitPx - gapPx).coerceAtLeast(1f)
                            val th = previewBandHeightPx(plan.row, activeDragItem.rowSpan)
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                    .size(width = with(density) { tw.toDp() }, height = with(density) { th.toDp() })
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(themeAccent.copy(alpha = 0.22f))
                                    .border(2.dp, themeAccent, RoundedCornerShape(16.dp)),
                            )
                        }

                        is RemoteGridEngine.DragDropPlan.SwapWith -> {
                            val tx = plan.col * subColUnitPx
                            val ty = previewRowTopPx(plan.row)
                            val tw = (plan.colSpan * subColUnitPx - gapPx).coerceAtLeast(1f)
                            val th = previewBandHeightPx(plan.row, activeDragItem.rowSpan)
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                    .size(width = with(density) { tw.toDp() }, height = with(density) { th.toDp() })
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(themeAccent.copy(alpha = 0.18f))
                                    .border(2.dp, themeAccent, RoundedCornerShape(16.dp)),
                            )
                        }

                        is RemoteGridEngine.DragDropPlan.InsertBetween -> {
                            val ty = previewRowTopPx(plan.row)
                            val th = rowHeightsPx.getOrElse(plan.row) { baseRowFallbackPx }
                            val seamX = (plan.seamSubCol * subColUnitPx - gapPx / 2f)
                                .coerceIn(0f, (totalWidthPx - with(density) { 4.dp.toPx() }).coerceAtLeast(0f))
                            Box(
                                modifier = Modifier
                                    .zIndex(8f)
                                    .offset { IntOffset(seamX.roundToInt(), ty.roundToInt()) }
                                    .size(width = 4.dp, height = with(density) { th.toDp() })
                                    .clip(CircleShape)
                                    .background(themeAccent),
                            )
                        }

                        is RemoteGridEngine.DragDropPlan.RowFullHint -> {
                            val ty = previewRowTopPx(plan.row)
                            val th = rowHeightsPx.getOrElse(plan.row) { baseRowFallbackPx }
                            val seamX = (plan.seamSubCol * subColUnitPx - gapPx / 2f)
                                .coerceIn(0f, (totalWidthPx - with(density) { 4.dp.toPx() }).coerceAtLeast(0f))
                            val hintColor = Color(0xFFF59E0B)
                            Box(
                                modifier = Modifier
                                    .zIndex(8f)
                                    .offset { IntOffset(seamX.roundToInt(), ty.roundToInt()) }
                                    .size(width = 4.dp, height = with(density) { th.toDp() })
                                    .clip(CircleShape)
                                    .background(hintColor),
                            )
                        }

                        is RemoteGridEngine.DragDropPlan.ShiftRowBand -> {
                            val tx = plan.col * subColUnitPx
                            val ty = previewRowTopPx(plan.row)
                            val tw = (plan.colSpan * subColUnitPx - gapPx).coerceAtLeast(1f)
                            val th = previewBandHeightPx(plan.row, activeDragItem.rowSpan)
                            Box(
                                modifier = Modifier
                                    .zIndex(7f)
                                    .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                    .size(width = with(density) { tw.toDp() }, height = with(density) { th.toDp() })
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(themeAccent.copy(alpha = 0.20f))
                                    .border(2.dp, themeAccent, RoundedCornerShape(16.dp)),
                            )
                        }

                        is RemoteGridEngine.DragDropPlan.SideBySide -> {
                            // Subtle preview outlines for any neighbor that slides horizontally on the same row
                            val origById = safeItems.associateBy { it.id }
                            plan.resolvedItems.forEach { next ->
                                if (next.isHidden || next.id == activeDragItem.id) return@forEach
                                val orig = origById[next.id] ?: return@forEach
                                if (orig.col != next.col || orig.row != next.row) {
                                    val nx = next.col * subColUnitPx
                                    val ny = previewRowTopPx(next.row)
                                    val nw = (next.colSpan * subColUnitPx - gapPx).coerceAtLeast(1f)
                                    val nh = previewBandHeightPx(next.row, next.rowSpan)
                                    Box(
                                        modifier = Modifier
                                            .zIndex(6f)
                                            .offset { IntOffset(nx.roundToInt(), ny.roundToInt()) }
                                            .size(width = with(density) { nw.toDp() }, height = with(density) { nh.toDp() })
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(themeAccent.copy(alpha = 0.08f))
                                            .border(1.5.dp, themeAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                                    )
                                }
                            }
                            val tx = plan.col * subColUnitPx
                            val ty = previewRowTopPx(plan.row)
                            val tw = (plan.colSpan * subColUnitPx - gapPx).coerceAtLeast(1f)
                            val th = previewBandHeightPx(plan.row, plan.rowSpan)
                            Box(
                                modifier = Modifier
                                    .zIndex(7f)
                                    .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                    .size(width = with(density) { tw.toDp() }, height = with(density) { th.toDp() })
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(themeAccent.copy(alpha = 0.22f))
                                    .border(2.dp, themeAccent, RoundedCornerShape(16.dp)),
                            )
                        }

                        RemoteGridEngine.DragDropPlan.NoChange -> Unit
                    }
                }

                // Render MIDDLE-placed movable Status / Mode bars cleanly between grid rows
                if (showMiddleTransport && transportBarContent != null) {
                    val yPx = with(density) { middleTransportOffsetDp.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .zIndex(4f)
                            .fillMaxWidth()
                            .offset { IntOffset(0, yPx.roundToInt()) }
                            .onSizeChanged { if (it.height > 0) middleTransportHeightPx = it.height },
                    ) {
                        transportBarContent(
                            isEditMode && focusedBarTarget == "TRANSPORT",
                            {
                                selectedId = null
                                selectedCornerSlot = null
                                focusedBarTarget = "TRANSPORT"
                                onSelectedBarTargetChange("TRANSPORT")
                                activeTab = EditBottomTab.LOOK
                            },
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (showMiddleMode && modeBarContent != null) {
                    val yPx = with(density) { middleModeOffsetDp.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .zIndex(4f)
                            .fillMaxWidth()
                            .offset { IntOffset(0, yPx.roundToInt()) }
                            .onSizeChanged { if (it.height > 0) middleModeHeightPx = it.height },
                    ) {
                        modeBarContent(
                            isEditMode && focusedBarTarget == "MODE",
                            {
                                selectedId = null
                                selectedCornerSlot = null
                                focusedBarTarget = "MODE"
                                onSelectedBarTargetChange("MODE")
                                activeTab = EditBottomTab.LOOK
                            },
                            Modifier.fillMaxWidth(),
                        )
                    }
                }

                val latestSafeItems by rememberUpdatedState(safeItems)
                val latestOnItemsChange by rememberUpdatedState(onItemsChange)
                val latestFreeSeededAll by rememberUpdatedState(
                    if (isFreeCanvas) {
                        RemoteGridEngine.seedFreePositionsFromGrid(
                            items = safeItems,
                            canvasWidthDp = totalWidthDp,
                            gapDp = gapVal,
                            buttonSizeScale = customization.buttonSizeScale,
                            dpadScale = customization.dpadScale,
                            rowOffsetsDpOverride = rowOffsetsDp,
                            rowHeightsDpOverride = rowHeightsDp,
                        )
                    } else safeItems,
                )

                renderItems.filterNot { it.isHidden }.forEach { item ->
                    val isSelected = isEditMode && selectedId == item.id
                    val isDragging = draggingId == item.id

                    val startRow = item.row.coerceIn(0, totalRows - 1)
                    val endRow = (item.row + item.rowSpan - 1).coerceIn(startRow, totalRows - 1)
                    val slotXPx = item.col * subColUnitPx
                    val slotYPx = rowOffsetsPx.getOrElse(startRow) { 0f }
                    val slotWPx = (item.colSpan * subColUnitPx - gapPx).coerceAtLeast(1f)
                    val slotHPx = ((rowOffsetsPx.getOrElse(endRow) { slotYPx } + rowHeightsPx.getOrElse(endRow) { 0f }) - slotYPx)
                        .coerceAtLeast(1f)

                    val desiredHPx = with(density) {
                        val rawH = if (RemoteGridEngine.isDpadOrPad(item)) {
                            (item.heightDp * item.overallScale * customization.dpadScale.coerceIn(0.80f, 1.20f)).coerceIn(
                                RemoteGridEngine.MIN_DPAD_HEIGHT_DP * 0.80f,
                                RemoteGridEngine.MAX_DPAD_HEIGHT_DP * 1.20f,
                            )
                        } else {
                            (item.heightDp * item.overallScale * customization.buttonSizeScale.coerceIn(0.80f, 1.30f)).coerceIn(
                                RemoteGridEngine.MIN_BUTTON_HEIGHT_DP,
                                RemoteGridEngine.MAX_BUTTON_HEIGHT_DP * 1.30f,
                            )
                        }
                        rawH.dp.toPx()
                    }
                    // Render width fills the exact logical colSpan slot edge-to-edge (no phantom dead gap)
                    val rawWPx = slotWPx.coerceAtLeast(with(density) { 28.dp.toPx() })
                    val finalHPx = desiredHPx.coerceAtLeast(with(density) { 36.dp.toPx() })

                    val isCircleSquare = item.shape == RemoteCanvasShape.CIRCLE
                    val isOvalNarrow = item.shape == RemoteCanvasShape.OVAL &&
                        abs(rawWPx - finalHPx) < with(density) { 10.dp.toPx() }
                    val gridRenderWPx = if (isCircleSquare) minOf(rawWPx, finalHPx) else rawWPx
                    val gridRenderHPx = when {
                        isCircleSquare -> minOf(rawWPx, finalHPx)
                        isOvalNarrow -> (finalHPx * 0.78f).coerceAtLeast(with(density) { 34.dp.toPx() })
                        else -> finalHPx
                    }

                    val gridBaseXPx = (slotXPx + (slotWPx - gridRenderWPx) / 2f)
                        .coerceIn(0f, (totalWidthPx - gridRenderWPx).coerceAtLeast(0f))
                    val safeSlotHPx = maxOf(slotHPx, gridRenderHPx)
                    val gridBaseYPx = (slotYPx + (safeSlotHPx - gridRenderHPx) / 2f).coerceAtLeast(0f)

                    val squareLocked = RemoteGridEngine.isSquareLocked(item)
                    val freeMinW = when {
                        RemoteGridEngine.isDpadOrPad(item) -> RemoteGridEngine.FREE_MIN_DPAD_SIZE_DP
                        item.action == RemoteGridEngine.NAV_TOUCHPAD -> RemoteGridEngine.FREE_MIN_TOUCHPAD_WIDTH_DP
                        else -> RemoteGridEngine.FREE_MIN_BUTTON_WIDTH_DP
                    }
                    val freeMinH = when {
                        RemoteGridEngine.isDpadOrPad(item) -> RemoteGridEngine.FREE_MIN_DPAD_SIZE_DP
                        item.action == RemoteGridEngine.NAV_TOUCHPAD -> RemoteGridEngine.FREE_MIN_TOUCHPAD_HEIGHT_DP
                        else -> RemoteGridEngine.FREE_MIN_BUTTON_HEIGHT_DP
                    }
                    val freeMaxH = if (RemoteGridEngine.isDpadOrPad(item)) RemoteGridEngine.FREE_MAX_DPAD_SIZE_DP
                    else RemoteGridEngine.MAX_BUTTON_HEIGHT_DP * 2f
                    val rawFreeW = (item.freeWidthDp ?: with(density) { gridRenderWPx.toDp().value })
                        .coerceIn(freeMinW, totalWidthDp)
                    val rawFreeH = (item.freeHeightDp ?: with(density) { gridRenderHPx.toDp().value })
                        .coerceIn(freeMinH, freeMaxH)
                    val freeWDp = if (squareLocked) minOf(rawFreeW, rawFreeH).coerceIn(freeMinW, totalWidthDp) else rawFreeW
                    val freeHDp = if (squareLocked) freeWDp else rawFreeH
                    val freeXDp = (item.freeXdp ?: with(density) { gridBaseXPx.toDp().value })
                        .coerceIn(0f, (totalWidthDp - freeWDp).coerceAtLeast(0f))
                    val freeYDp = (item.freeYdp ?: with(density) { gridBaseYPx.toDp().value })
                        .coerceIn(0f, (RemoteGridEngine.FREE_CANVAS_MAX_HEIGHT_DP - freeHDp).coerceAtLeast(0f))

                    val renderWPx = if (isFreeCanvas) with(density) { freeWDp.dp.toPx() } else gridRenderWPx
                    val renderHPx = if (isFreeCanvas) with(density) { freeHDp.dp.toPx() } else gridRenderHPx
                    val baseXPx = if (isFreeCanvas) with(density) { freeXDp.dp.toPx() } else gridBaseXPx
                    val baseYPx = if (isFreeCanvas) with(density) { freeYDp.dp.toPx() } else gridBaseYPx

                    var liveDx by remember(item.id, item.row, item.col, item.freeXdp, item.freeYdp, isFreeCanvas) {
                        mutableFloatStateOf(0f)
                    }
                    var liveDy by remember(item.id, item.row, item.col, item.freeXdp, item.freeYdp, isFreeCanvas) {
                        mutableFloatStateOf(0f)
                    }
                    var livePinchScale by remember(item.id, item.overallScale, item.freeWidthDp, item.freeHeightDp) {
                        mutableFloatStateOf(1f)
                    }

                    val pinchMod = if (isEditMode) {
                        Modifier.pointerInput(item.id, item.overallScale, safeItems, isFreeCanvas, totalWidthDp) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var cumulativeZoom = 1f
                                var pinching = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        if (!pinching) {
                                            pinching = true
                                            selectedCornerSlot = null
                                            focusedBarTarget = null
                                            onSelectedBarTargetChange(null)
                                            selectedId = item.id
                                            draggingId = null
                                            liveDx = 0f
                                            liveDy = 0f
                                        }
                                        val zoomDelta = event.calculateZoom()
                                        if (zoomDelta != 1f) {
                                            cumulativeZoom = (cumulativeZoom * zoomDelta)
                                                .coerceIn(0.45f, 2.2f)
                                            livePinchScale = cumulativeZoom
                                        }
                                        event.changes.forEach { it.consume() }
                                    } else if (pressedCount == 0) {
                                        if (pinching) {
                                            livePinchScale = 1f
                                            if (isFreeCanvas) {
                                                val seededAll = latestFreeSeededAll
                                                val cur = seededAll.firstOrNull { it.id == item.id } ?: item
                                                val nextW = (cur.freeWidthDp ?: freeWDp) * cumulativeZoom
                                                val nextH = (cur.freeHeightDp ?: freeHDp) * cumulativeZoom
                                                latestOnItemsChange(
                                                    RemoteGridEngine.resizeFreeItem(
                                                        items = seededAll,
                                                        itemId = item.id,
                                                        newWidthDp = nextW,
                                                        newHeightDp = nextH,
                                                        canvasWidthDp = totalWidthDp,
                                                    ),
                                                )
                                            } else {
                                                val newScale = (item.overallScale * cumulativeZoom)
                                                    .coerceIn(RemoteGridEngine.MIN_OVERALL_SCALE, RemoteGridEngine.MAX_OVERALL_SCALE)
                                                latestOnItemsChange(
                                                    RemoteGridEngine.updateItemDimensions(
                                                        items = latestSafeItems,
                                                        itemId = item.id,
                                                        overallScale = newScale,
                                                    ),
                                                )
                                            }
                                        }
                                        break
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }

                    val dragMod = if (isEditMode && isFreeCanvas) {
                        Modifier.pointerInput(
                            item.id,
                            freeXDp,
                            freeYDp,
                            freeWDp,
                            freeHDp,
                            totalWidthDp,
                            density,
                        ) {
                            val maxXPx = (totalWidthPx - renderWPx).coerceAtLeast(0f)
                            val maxYDp = (RemoteGridEngine.FREE_CANVAS_MAX_HEIGHT_DP - freeHDp).coerceAtLeast(0f)
                            val maxYPx = with(density) { maxYDp.dp.toPx() }
                            var rawLiveDx = 0f
                            var rawLiveDy = 0f
                            var snappedXDp = freeXDp
                            var snappedYDp = freeYDp
                            detectDragGestures(
                                onDragStart = {
                                    activeTab = null
                                    selectedCornerSlot = null
                                    focusedBarTarget = null
                                    onSelectedBarTargetChange(null)
                                    selectedId = item.id
                                    draggingId = item.id
                                    pendingAutoFit = null
                                    activeAlignGuides = FreeAlignGuides()
                                    rawLiveDx = 0f
                                    rawLiveDy = 0f
                                    snappedXDp = freeXDp
                                    snappedYDp = freeYDp
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawLiveDx += dragAmount.x
                                    rawLiveDy += dragAmount.y
                                    val rawXPx = (baseXPx + rawLiveDx).coerceIn(0f, maxXPx)
                                    val rawYPx = (baseYPx + rawLiveDy).coerceIn(0f, maxYPx)
                                    val rawXDp = with(density) { rawXPx.toDp().value }
                                    val rawYDp = with(density) { rawYPx.toDp().value }
                                    val snap = RemoteGridEngine.snapFreePositionWithGuides(
                                        items = latestFreeSeededAll,
                                        movingId = item.id,
                                        rawXdp = rawXDp,
                                        rawYdp = rawYDp,
                                        widthDp = freeWDp,
                                        heightDp = freeHDp,
                                        canvasWidthDp = totalWidthDp,
                                    )
                                    snappedXDp = snap.snappedXdp
                                    snappedYDp = snap.snappedYdp.coerceIn(0f, maxYDp)
                                    liveDx = with(density) { snappedXDp.dp.toPx() } - baseXPx
                                    liveDy = with(density) { snappedYDp.dp.toPx() } - baseYPx
                                    activeAlignGuides = snap.guides
                                },
                                onDragEnd = {
                                    val finalXDp = snappedXDp
                                    val finalYDp = snappedYDp
                                    draggingId = null
                                    activeAlignGuides = FreeAlignGuides()
                                    liveDx = 0f
                                    liveDy = 0f
                                    rawLiveDx = 0f
                                    rawLiveDy = 0f
                                    latestOnItemsChange(
                                        RemoteGridEngine.moveFreeItem(
                                            items = latestFreeSeededAll,
                                            itemId = item.id,
                                            newXdp = finalXDp,
                                            newYdp = finalYDp,
                                            canvasWidthDp = totalWidthDp,
                                        ),
                                    )
                                },
                                onDragCancel = {
                                    draggingId = null
                                    activeAlignGuides = FreeAlignGuides()
                                    liveDx = 0f
                                    liveDy = 0f
                                    rawLiveDx = 0f
                                    rawLiveDy = 0f
                                },
                            )
                        }
                    } else if (isEditMode) {
                        Modifier.pointerInput(
                            item.id,
                            subColUnitPx,
                            rowOffsetsPx,
                            rowHeightsPx,
                            item.colSpan,
                            item.rowSpan,
                            safeItems,
                        ) {
                            detectDragGestures(
                                onDragStart = {
                                    // Auto-collapse expanded inspector immediately so entire grid stays clear!
                                    activeTab = null
                                    selectedCornerSlot = null
                                    focusedBarTarget = null
                                    onSelectedBarTargetChange(null)
                                    selectedId = item.id
                                    draggingId = item.id
                                    pendingAutoFit = null
                                    previewRow = item.row
                                    previewCol = item.col
                                    previewCenterCol = item.col + item.colSpan / 2f
                                    previewPlan = RemoteGridEngine.DragDropPlan.NoChange
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    liveDx += dragAmount.x
                                    liveDy += dragAmount.y
                                    val draggedCenterX = (slotXPx + liveDx + slotWPx / 2f)
                                        .coerceIn(0f, totalWidthPx.coerceAtLeast(1f))
                                    val centerCol = ((draggedCenterX + gapPx / 2f) / subColUnitPx)
                                        .coerceIn(0f, RemoteGridEngine.GRID_COLUMNS.toFloat())
                                    val targetCol = (centerCol - item.colSpan / 2f)
                                        .roundToInt()
                                        .coerceIn(0, RemoteGridEngine.GRID_COLUMNS - item.colSpan)
                                    val draggedCenterY = slotYPx + liveDy + safeSlotHPx / 2f
                                    var bestRow = 0
                                    var bestDist = Float.MAX_VALUE
                                    val isMultiRowBlock = item.rowSpan > 1 || RemoteGridEngine.isDpadOrPad(item)
                                    val maxStartRow = if (isMultiRowBlock) totalRows else (totalRows - item.rowSpan).coerceAtLeast(0)
                                    for (r in 0..maxStartRow) {
                                        val rCenter = if (r < totalRows) {
                                            val endR = (r + item.rowSpan - 1).coerceIn(r, totalRows - 1)
                                            (rowOffsetsPx[r] + rowOffsetsPx[endR] + rowHeightsPx[endR]) / 2f
                                        } else {
                                            lastGridBottomPx + (r - totalRows) * (baseRowFallbackPx + gapPx) + (item.rowSpan * baseRowFallbackPx) / 2f
                                        }
                                        val dist = abs(draggedCenterY - rCenter)
                                        if (dist < bestDist) {
                                            bestDist = dist
                                            bestRow = r
                                        }
                                    }
                                    previewCol = targetCol
                                    previewRow = bestRow
                                    previewCenterCol = centerCol
                                    previewPlan = RemoteGridEngine.planDragDrop(
                                        items = safeItems,
                                        itemId = item.id,
                                        targetRow = bestRow,
                                        targetCol = targetCol,
                                        pointerCenterCol = centerCol,
                                    )
                                },
                                onDragEnd = {
                                    val tRow = previewRow
                                    val tCol = previewCol
                                    val tCenterCol = previewCenterCol
                                    val finalPlan = previewPlan
                                    liveDx = 0f
                                    liveDy = 0f
                                    draggingId = null
                                    previewRow = -1
                                    previewCol = -1
                                    previewPlan = RemoteGridEngine.DragDropPlan.NoChange
                                    if (finalPlan is RemoteGridEngine.DragDropPlan.RowFullHint) {
                                        pendingAutoFit = PendingAutoFit(
                                            itemId = item.id,
                                            itemLabel = item.label,
                                            targetRow = finalPlan.row,
                                            insertCenterCol = tCenterCol,
                                            proposedCount = finalPlan.proposedCount,
                                            proposedColsEach = finalPlan.proposedColsEach,
                                        )
                                    } else if (finalPlan is RemoteGridEngine.DragDropPlan.SideBySide) {
                                        pendingAutoFit = null
                                        onItemsChange(finalPlan.resolvedItems)
                                    } else if (tRow >= 0 && tCol >= 0) {
                                        pendingAutoFit = null
                                        onItemsChange(
                                            RemoteGridEngine.moveOrInsert(
                                                items = safeItems,
                                                itemId = item.id,
                                                targetRow = tRow,
                                                targetCol = tCol,
                                                pointerCenterCol = tCenterCol,
                                            ),
                                        )
                                    }
                                },
                                onDragCancel = {
                                    liveDx = 0f
                                    liveDy = 0f
                                    draggingId = null
                                    previewRow = -1
                                    previewCol = -1
                                    previewPlan = RemoteGridEngine.DragDropPlan.NoChange
                                },
                            )
                        }
                    } else {
                        Modifier
                    }

                    val dragScale = if (isFreeCanvas && isDragging) 1.03f else 1f
                    val itemExactShape = resolveTileShape(item, customization)
                    Box(
                        modifier = Modifier
                            .zIndex(if (isDragging) 12f else if (isSelected) 5f else 0f)
                            .offset {
                                IntOffset(
                                    x = (baseXPx + liveDx).roundToInt(),
                                    y = (baseYPx + liveDy).roundToInt(),
                                )
                            }
                            .size(
                                width = with(density) { renderWPx.toDp() },
                                height = with(density) { renderHPx.toDp() },
                            )
                            .graphicsLayer {
                                scaleX = livePinchScale * dragScale * editEntryPop.value
                                scaleY = livePinchScale * dragScale * editEntryPop.value
                            }
                            .then(
                                if (isFreeCanvas && isDragging) {
                                    Modifier.shadow(
                                        elevation = 12.dp,
                                        shape = itemExactShape,
                                        ambientColor = colors.accent.copy(alpha = 0.45f),
                                        spotColor = Color.Black.copy(alpha = 0.55f),
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .then(pinchMod)
                            .then(dragMod)
                            .testTag("canvas_item_${item.id}"),
                    ) {
                        GridControlTile(
                            item = item,
                            dPadStyle = dPadStyle,
                            quadCornerButtons = normalizedCorners,
                            selectedCornerSlot = selectedCornerSlot,
                            customization = customization,
                            uiStyle = uiStyle,
                            isEditMode = isEditMode,
                            isSelected = isSelected,
                            activeTransport = activeTransport,
                            activeMode = activeMode,
                            connectionState = connectionState,
                            bluetoothState = bluetoothState,
                            hasSavedDevice = hasSavedDevice,
                            isWifiOnline = isWifiOnline,
                            vibrationEnabled = vibrationEnabled,
                            hapticIntensity = hapticIntensity,
                            onMouseMove = onMouseMove,
                            onTap = {
                                if (isEditMode) {
                                    selectedCornerSlot = null
                                    focusedBarTarget = null
                                    onSelectedBarTargetChange(null)
                                    selectedId = item.id
                                } else if (RemoteGridEngine.isSplitBarAction(item.action)) {
                                    onSplitBarAction(item.action)
                                } else {
                                    onExecuteItem(item)
                                }
                            },
                            onCornerTap = { corner ->
                                if (isEditMode) {
                                    selectedId = null
                                    focusedBarTarget = null
                                    onSelectedBarTargetChange(null)
                                    selectedCornerSlot = corner.slot
                                    activeTab = EditBottomTab.STYLE
                                } else {
                                    onExecuteAction(corner.action, corner.label)
                                }
                            },
                            onCommand = onCommand,
                        )

                        // Direct on-button drag-resize handles anchored tightly onto the actual visible frame/border
                        if (isSelected && !isDragging) {
                            val dpadLike = RemoteGridEngine.isDpadOrPad(item)
                            val minHDp = if (dpadLike) RemoteGridEngine.MIN_DPAD_HEIGHT_DP else RemoteGridEngine.MIN_BUTTON_HEIGHT_DP
                            val maxHDp = if (dpadLike) RemoteGridEngine.MAX_DPAD_HEIGHT_DP else RemoteGridEngine.MAX_BUTTON_HEIGHT_DP

                            val isSquareCenteredDpad = RemoteGridEngine.isSquareLocked(item) &&
                                dPadStyle != DPadStyle.QUAD_CORNER &&
                                dPadStyle != DPadStyle.SQUIRCLE_TRACKPAD
                            val frameWPx = if (isSquareCenteredDpad) minOf(renderWPx, renderHPx) else renderWPx
                            val frameHPx = if (isSquareCenteredDpad) minOf(renderWPx, renderHPx) else renderHPx
                            val frameWDp = with(density) { frameWPx.toDp() }
                            val frameHDp = with(density) { frameHPx.toDp() }
                            val minFrameSideDp = minOf(frameWDp, frameHDp)
                            val cornerInsetDp = when {
                                item.action == RemoteGridEngine.NAV_DPAD &&
                                    (dPadStyle == DPadStyle.CLASSIC_CIRCLE || dPadStyle == DPadStyle.APPLE_TV_RING || dPadStyle == DPadStyle.RETRO_DISC || dPadStyle == DPadStyle.JOYSTICK_PUCK) ->
                                    minFrameSideDp * 0.1464f
                                item.action == RemoteGridEngine.NAV_DPAD && dPadStyle == DPadStyle.SQUIRCLE_TRACKPAD ->
                                    minFrameSideDp * 0.078f
                                item.action == RemoteGridEngine.NAV_DPAD && dPadStyle == DPadStyle.QUAD_CORNER ->
                                    (customization.cornerRadiusDp + 4).coerceIn(14, 34).dp * 0.293f
                                item.action == RemoteGridEngine.NAV_DPAD && (dPadStyle == DPadStyle.CROSS_PLUS || dPadStyle == DPadStyle.OCTAGON_PRO) ->
                                    0.dp
                                item.shape == RemoteCanvasShape.CIRCLE ->
                                    minFrameSideDp * 0.1464f
                                item.shape == RemoteCanvasShape.SQUIRCLE ->
                                    minFrameSideDp * 0.078f
                                item.shape == RemoteCanvasShape.PILL ->
                                    minFrameSideDp * 0.1464f
                                item.shape == RemoteCanvasShape.OVAL ->
                                    minFrameSideDp * 0.12f
                                else ->
                                    (item.cornerRadiusDp.coerceIn(0f, 22f) * 0.293f).dp
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(width = frameWDp, height = frameHDp)
                                    .then(
                                        if (isSquareCenteredDpad) {
                                            val frameShape = if (dPadStyle == DPadStyle.CLASSIC_CIRCLE) CircleShape else RoundedCornerShape(16.dp)
                                            Modifier.border(1.dp, themeAccent.copy(alpha = 0.45f), frameShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                // Live size readout badge during active drag-resize
                                val resizeBadge = activeResizeLabel
                                if (resizeBadge != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .offset(y = (-24).dp)
                                            .zIndex(14f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.surface.copy(alpha = 0.96f))
                                            .border(1.dp, themeAccent, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = resizeBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = themeAccent,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                // 1. Right-edge Width resize handle (pill centered directly on the visible right border)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .offset(x = 12.dp)
                                        .zIndex(12f)
                                        .size(width = 24.dp, height = 38.dp)
                                        .pointerInput(item.id, subColUnitPx, isFreeCanvas, totalWidthDp, density) {
                                            var startWidthPx = 0f
                                            var startWidthDp = freeWDp
                                            var startHeightDp = freeHDp
                                            var startXDp = freeXDp
                                            var accumDx = 0f
                                            detectDragGestures(
                                                onDragStart = {
                                                    accumDx = 0f
                                                    if (isFreeCanvas) {
                                                        val cur = latestFreeSeededAll.firstOrNull { it.id == item.id } ?: item
                                                        startWidthDp = cur.freeWidthDp ?: freeWDp
                                                        startHeightDp = cur.freeHeightDp ?: freeHDp
                                                        startXDp = cur.freeXdp ?: freeXDp
                                                        activeResizeLabel = "${startWidthDp.roundToInt()} × ${startHeightDp.roundToInt()} dp"
                                                    } else {
                                                        val cur = latestSafeItems.firstOrNull { it.id == item.id } ?: item
                                                        startWidthPx = cur.colSpan * subColUnitPx - gapPx
                                                        activeResizeLabel = "${cur.colSpan}/12 cols"
                                                    }
                                                },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    accumDx += drag.x
                                                    if (isFreeCanvas) {
                                                        val deltaDp = with(density) { accumDx.toDp().value }
                                                        val updated = RemoteGridEngine.resizeFreeItem(
                                                            items = latestFreeSeededAll,
                                                            itemId = item.id,
                                                            newWidthDp = startWidthDp + deltaDp,
                                                            canvasWidthDp = totalWidthDp,
                                                        )
                                                        val resized = updated.firstOrNull { it.id == item.id }
                                                        if (resized != null) {
                                                            activeResizeLabel = "${(resized.freeWidthDp ?: startWidthDp).roundToInt()} × ${(resized.freeHeightDp ?: startHeightDp).roundToInt()} dp"
                                                        }
                                                        latestOnItemsChange(updated)
                                                    } else {
                                                        val minCol = if (dpadLike) RemoteGridEngine.MIN_DPAD_COL_SPAN else RemoteGridEngine.MIN_COL_SPAN
                                                        val nextColSpan = ((startWidthPx + accumDx + gapPx) / subColUnitPx)
                                                            .roundToInt()
                                                            .coerceIn(minCol, RemoteGridEngine.GRID_COLUMNS)
                                                        val curList = latestSafeItems
                                                        val cur = curList.firstOrNull { it.id == item.id } ?: item
                                                        activeResizeLabel = "$nextColSpan/12 cols"
                                                        if (nextColSpan != cur.colSpan) {
                                                            latestOnItemsChange(
                                                                RemoteGridEngine.resizeItemFromHandle(
                                                                    items = curList,
                                                                    itemId = item.id,
                                                                    newColSpan = nextColSpan,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                },
                                                onDragEnd = { activeResizeLabel = null },
                                                onDragCancel = { activeResizeLabel = null },
                                            )
                                        }
                                        .testTag("resize_handle_width_${item.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 6.dp, height = 22.dp)
                                            .clip(CircleShape)
                                            .background(colors.surface)
                                            .border(1.5.dp, themeAccent, CircleShape),
                                    )
                                }

                                // 2. Bottom-edge Height resize handle (pill centered directly on the visible bottom border)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = 12.dp)
                                        .zIndex(12f)
                                        .size(width = 38.dp, height = 24.dp)
                                        .pointerInput(item.id, density, isFreeCanvas, totalWidthDp) {
                                            var startHDp = if (isFreeCanvas) freeHDp else item.heightDp
                                            var startWDp = freeWDp
                                            var accumDy = 0f
                                            detectDragGestures(
                                                onDragStart = {
                                                    accumDy = 0f
                                                    if (isFreeCanvas) {
                                                        val cur = latestFreeSeededAll.firstOrNull { it.id == item.id } ?: item
                                                        startHDp = cur.freeHeightDp ?: freeHDp
                                                        startWDp = cur.freeWidthDp ?: freeWDp
                                                        activeResizeLabel = "${startWDp.roundToInt()} × ${startHDp.roundToInt()} dp"
                                                    } else {
                                                        val cur = latestSafeItems.firstOrNull { it.id == item.id } ?: item
                                                        startHDp = cur.heightDp
                                                        activeResizeLabel = "${startHDp.roundToInt()}dp"
                                                    }
                                                },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    accumDy += drag.y
                                                    val deltaDp = with(density) { accumDy.toDp().value }
                                                    if (isFreeCanvas) {
                                                        val updated = RemoteGridEngine.resizeFreeItem(
                                                            items = latestFreeSeededAll,
                                                            itemId = item.id,
                                                            newHeightDp = startHDp + deltaDp,
                                                            canvasWidthDp = totalWidthDp,
                                                        )
                                                        val resized = updated.firstOrNull { it.id == item.id }
                                                        if (resized != null) {
                                                            activeResizeLabel = "${(resized.freeWidthDp ?: startWDp).roundToInt()} × ${(resized.freeHeightDp ?: startHDp).roundToInt()} dp"
                                                        }
                                                        latestOnItemsChange(updated)
                                                    } else {
                                                        val nextHDp = ((startHDp + deltaDp) / 2f).roundToInt() * 2f
                                                        val clampedH = nextHDp.coerceIn(minHDp, maxHDp)
                                                        val curList = latestSafeItems
                                                        activeResizeLabel = "${clampedH.roundToInt()}dp"
                                                        latestOnItemsChange(
                                                            RemoteGridEngine.resizeItemFromHandle(
                                                                items = curList,
                                                                itemId = item.id,
                                                                newHeightDp = clampedH,
                                                            ),
                                                        )
                                                    }
                                                },
                                                onDragEnd = { activeResizeLabel = null },
                                                onDragCancel = { activeResizeLabel = null },
                                            )
                                        }
                                        .testTag("resize_handle_height_${item.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 22.dp, height = 6.dp)
                                            .clip(CircleShape)
                                            .background(colors.surface)
                                            .border(1.5.dp, themeAccent, CircleShape),
                                    )
                                }

                                // 3. Bottom-Right corner Width + Height resize handle (dot anchored directly onto the curve/corner rim)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 13.dp - cornerInsetDp, y = 13.dp - cornerInsetDp)
                                        .zIndex(13f)
                                        .size(26.dp)
                                        .pointerInput(item.id, subColUnitPx, density, isFreeCanvas, totalWidthDp) {
                                            var startWidthPx = 0f
                                            var startWidthDp = freeWDp
                                            var startHDp = if (isFreeCanvas) freeHDp else item.heightDp
                                            var startXDp = freeXDp
                                            var accumDx = 0f
                                            var accumDy = 0f
                                            detectDragGestures(
                                                onDragStart = {
                                                    accumDx = 0f
                                                    accumDy = 0f
                                                    if (isFreeCanvas) {
                                                        val cur = latestFreeSeededAll.firstOrNull { it.id == item.id } ?: item
                                                        startWidthDp = cur.freeWidthDp ?: freeWDp
                                                        startHDp = cur.freeHeightDp ?: freeHDp
                                                        startXDp = cur.freeXdp ?: freeXDp
                                                        activeResizeLabel = "${startWidthDp.roundToInt()} × ${startHDp.roundToInt()} dp"
                                                    } else {
                                                        val cur = latestSafeItems.firstOrNull { it.id == item.id } ?: item
                                                        startWidthPx = cur.colSpan * subColUnitPx - gapPx
                                                        startHDp = cur.heightDp
                                                        activeResizeLabel = "${cur.colSpan}/12 · ${startHDp.roundToInt()}dp"
                                                    }
                                                },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    accumDx += drag.x
                                                    accumDy += drag.y
                                                    val deltaDp = with(density) { accumDy.toDp().value }
                                                    if (isFreeCanvas) {
                                                        val deltaWDp = with(density) { accumDx.toDp().value }
                                                        val updated = RemoteGridEngine.resizeFreeItem(
                                                            items = latestFreeSeededAll,
                                                            itemId = item.id,
                                                            newWidthDp = startWidthDp + deltaWDp,
                                                            newHeightDp = startHDp + deltaDp,
                                                            canvasWidthDp = totalWidthDp,
                                                        )
                                                        val resized = updated.firstOrNull { it.id == item.id }
                                                        if (resized != null) {
                                                            activeResizeLabel = "${(resized.freeWidthDp ?: startWidthDp).roundToInt()} × ${(resized.freeHeightDp ?: startHDp).roundToInt()} dp"
                                                        }
                                                        latestOnItemsChange(updated)
                                                    } else {
                                                        val minCol = if (dpadLike) RemoteGridEngine.MIN_DPAD_COL_SPAN else RemoteGridEngine.MIN_COL_SPAN
                                                        val nextColSpan = ((startWidthPx + accumDx + gapPx) / subColUnitPx)
                                                            .roundToInt()
                                                            .coerceIn(minCol, RemoteGridEngine.GRID_COLUMNS)
                                                        val clampedH = (((startHDp + deltaDp) / 2f).roundToInt() * 2f)
                                                            .coerceIn(minHDp, maxHDp)
                                                        val curList = latestSafeItems
                                                        activeResizeLabel = "$nextColSpan/12 · ${clampedH.roundToInt()}dp"
                                                        latestOnItemsChange(
                                                            RemoteGridEngine.resizeItemFromHandle(
                                                                items = curList,
                                                                itemId = item.id,
                                                                newColSpan = nextColSpan,
                                                                newHeightDp = clampedH,
                                                            ),
                                                        )
                                                    }
                                                },
                                                onDragEnd = { activeResizeLabel = null },
                                                onDragCancel = { activeResizeLabel = null },
                                            )
                                        }
                                        .testTag("resize_handle_corner_${item.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(themeAccent)
                                            .border(2.dp, colors.surface, CircleShape),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (customButtons.isNotEmpty() && !isEditMode) {
                Spacer(Modifier.height(gapDp))
                val effectiveSurfaceStyle = surfaceStyle ?: RemoteSurfaceStyle(
                    isGlass = uiStyle == UiStyle.LIQUID_GLASS,
                    glassAlpha = customization.buttonTransparency,
                    blurRadiusDp = customization.glassBlurDp,
                    glowIntensity = customization.glowIntensity,
                )
                CustomButtonsStrip(
                    buttons = customButtons,
                    surfaceStyle = effectiveSurfaceStyle,
                    vibrationEnabled = vibrationEnabled,
                    showLabels = customization.showLabels,
                    iconSizeScale = customization.iconSizeScale,
                    cornerRadiusDp = customization.cornerRadiusDp,
                    glowIntensity = customization.glowIntensity,
                    onTap = { btn -> onCustomButtonAction(btn, false) },
                    onLongPress = { btn -> onCustomButtonAction(btn, true) },
                )
            }

            // Render BOTTOM-placed Status / Mode bars cleanly below the grid (when grouped)
            val showBottomTransport = !transportBarConfig.isSplit &&
                transportBarContent != null &&
                transportBarConfig.placement == BarPlacement.BOTTOM &&
                (transportBarConfig.visible || isEditMode)
            val showBottomMode = !modeTabBarConfig.isSplit &&
                modeBarContent != null &&
                modeTabBarConfig.placement == BarPlacement.BOTTOM &&
                (modeTabBarConfig.visible || isEditMode)

            if (showBottomTransport && transportBarContent != null) {
                Spacer(Modifier.height(gapDp))
                transportBarContent(
                    isEditMode && focusedBarTarget == "TRANSPORT",
                    {
                        selectedId = null
                        selectedCornerSlot = null
                        focusedBarTarget = "TRANSPORT"
                        onSelectedBarTargetChange("TRANSPORT")
                        activeTab = EditBottomTab.LOOK
                    },
                    Modifier.fillMaxWidth(),
                )
            }
            if (showBottomMode && modeBarContent != null) {
                Spacer(Modifier.height(gapDp))
                modeBarContent(
                    isEditMode && focusedBarTarget == "MODE",
                    {
                        selectedId = null
                        selectedCornerSlot = null
                        focusedBarTarget = "MODE"
                        onSelectedBarTargetChange("MODE")
                        activeTab = EditBottomTab.LOOK
                    },
                    Modifier.fillMaxWidth(),
                )
            }

            val bottomClearanceDp = if (isEditMode && !isDockedTop) {
                with(density) { inspectorHeightPx.toDp() } + 36.dp
            } else {
                16.dp
            }
            Spacer(Modifier.height(bottomClearanceDp))
        }

        // Movable floating Customize menu (0.96f opaque themed surface, Top/Bottom dockable + vertical drag)
        if (isEditMode) {
            val edgePadPx = with(density) { 8.dp.toPx() }
            val maxTravelPx = (viewportHeightPx - inspectorHeightPx - edgePadPx).coerceAtLeast(0f)
            val clampedOffsetY = if (isDockedTop) {
                panelDragOffsetY.coerceIn(0f, maxTravelPx)
            } else {
                panelDragOffsetY.coerceIn(-maxTravelPx, 0f)
            }
            val latestDockPos by rememberUpdatedState(editorPanelDockPosition)
            val latestViewportH by rememberUpdatedState(viewportHeightPx)
            val latestInspectorH by rememberUpdatedState(inspectorHeightPx)
            val latestMaxTravel by rememberUpdatedState(maxTravelPx)

            Column(
                modifier = Modifier
                    .align(if (isDockedTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .zIndex(20f)
                    .offset { IntOffset(0, clampedOffsetY.roundToInt()) }
                    .fillMaxWidth()
                    .onSizeChanged { inspectorHeightPx = it.height }
                    .padding(
                        top = if (isDockedTop) 4.dp else 0.dp,
                        bottom = if (isDockedTop) 0.dp else 4.dp,
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface.copy(alpha = 0.96f))
                    .border(1.dp, themeAccent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("freeform_inspector_bar"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Draggable grip handle + contextual Bar Split/Group pill + Dock Flip (Top <-> Bottom) button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 34.dp)
                            .pointerInput(isEditMode) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val next = panelDragOffsetY + dragAmount
                                        panelDragOffsetY = if (latestDockPos == EditorPanelDockPosition.TOP) {
                                            next.coerceIn(0f, latestMaxTravel)
                                        } else {
                                            next.coerceIn(-latestMaxTravel, 0f)
                                        }
                                    },
                                    onDragEnd = {
                                        val vh = latestViewportH.toFloat().coerceAtLeast(1f)
                                        val ih = latestInspectorH.toFloat()
                                        val baseTop = if (latestDockPos == EditorPanelDockPosition.TOP) {
                                            0f
                                        } else {
                                            (vh - ih).coerceAtLeast(0f)
                                        }
                                        val currentCenterY = (baseTop + panelDragOffsetY + ih / 2f).coerceIn(0f, vh)
                                        val fraction = currentCenterY / vh
                                        when {
                                            fraction < 0.25f -> {
                                                panelDragOffsetY = 0f
                                                if (latestDockPos != EditorPanelDockPosition.TOP) {
                                                    onEditorPanelDockPositionChange(EditorPanelDockPosition.TOP)
                                                }
                                            }
                                            fraction > 0.75f -> {
                                                panelDragOffsetY = 0f
                                                if (latestDockPos != EditorPanelDockPosition.BOTTOM) {
                                                    onEditorPanelDockPositionChange(EditorPanelDockPosition.BOTTOM)
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 4.dp)
                            .testTag("edit_panel_drag_handle"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(colors.textSecondary.copy(alpha = 0.45f)),
                        )
                        val barFocusLabel = when {
                            focusedBarTarget == "TRANSPORT" -> "BT/Wi-Fi Bar"
                            focusedBarTarget == "MODE" -> "Mode Bar"
                            selectedItem != null && RemoteGridEngine.isSplitTransportAction(selectedItem.action) ->
                                "Split BT/Wi-Fi"
                            selectedItem != null && RemoteGridEngine.isSplitModeAction(selectedItem.action) ->
                                "Split Mode Tab"
                            else -> "Customize · ${editorPanelDockPosition.label}"
                        }
                        Text(
                            text = barFocusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // 1-tap Split / Group contextual pill right in Edit Mode when a bar or split bar tile is active
                    if (focusedBarTarget == "TRANSPORT") {
                        CompactOptionChip(
                            label = if (transportBarConfig.isSplit) "Regroup Bar" else "Split to Buttons",
                            selected = transportBarConfig.isSplit,
                            accent = themeAccent,
                            onClick = { applyTransportSplit(!transportBarConfig.isSplit) },
                            modifier = Modifier.testTag("edit_bar_split_toggle_transport"),
                        )
                    } else if (focusedBarTarget == "MODE") {
                        CompactOptionChip(
                            label = if (modeTabBarConfig.isSplit) "Regroup Bar" else "Split to Buttons",
                            selected = modeTabBarConfig.isSplit,
                            accent = themeAccent,
                            onClick = { applyModeSplit(!modeTabBarConfig.isSplit) },
                            modifier = Modifier.testTag("edit_bar_split_toggle_mode"),
                        )
                    } else if (selectedItem != null && RemoteGridEngine.isSplitTransportAction(selectedItem.action)) {
                        CompactOptionChip(
                            label = "Regroup Bar",
                            selected = false,
                            accent = themeAccent,
                            onClick = { applyTransportSplit(false) },
                            modifier = Modifier.testTag("regroup_selected_bar_button"),
                        )
                    } else if (selectedItem != null && RemoteGridEngine.isSplitModeAction(selectedItem.action)) {
                        CompactOptionChip(
                            label = "Regroup Bar",
                            selected = false,
                            accent = themeAccent,
                            onClick = { applyModeSplit(false) },
                            modifier = Modifier.testTag("regroup_selected_bar_button"),
                        )
                    }

                    IconButton(
                        onClick = {
                            panelDragOffsetY = 0f
                            val next = if (isDockedTop) {
                                EditorPanelDockPosition.BOTTOM
                            } else {
                                EditorPanelDockPosition.TOP
                            }
                            onEditorPanelDockPositionChange(next)
                        },
                        modifier = Modifier.testTag("edit_panel_dock_flip_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Flip editor menu between top and bottom",
                            tint = themeAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                val rowFullPrompt = pendingAutoFit
                if (rowFullPrompt != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(themeAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Row ${rowFullPrompt.targetRow + 1} full — fit ${rowFullPrompt.itemLabel} (${rowFullPrompt.proposedCount} × ${rowFullPrompt.proposedColsEach}/12)?",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
                        CompactOptionChip(
                            label = "Auto-Fit Row",
                            selected = true,
                            accent = themeAccent,
                            onClick = {
                                onItemsChange(
                                    RemoteGridEngine.autoFitRow(
                                        items = safeItems,
                                        targetRow = rowFullPrompt.targetRow,
                                        extraItemId = rowFullPrompt.itemId,
                                        insertCenterCol = rowFullPrompt.insertCenterCol,
                                    ),
                                )
                                pendingAutoFit = null
                            },
                            modifier = Modifier.testTag("pending_autofit_row_button"),
                        )
                        Spacer(Modifier.width(4.dp))
                        CompactOptionChip(
                            label = "Cancel",
                            selected = false,
                            accent = colors.textSecondary,
                            onClick = { pendingAutoFit = null },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = activeTab != null,
                    enter = fadeIn() + slideInVertically { if (isDockedTop) -it / 2 else it / 2 },
                    exit = fadeOut() + slideOutVertically { if (isDockedTop) -it / 2 else it / 2 },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when (activeTab) {
                            EditBottomTab.MOVE -> {
                                // Grid | Free Canvas mode toggle always accessible inside Move tab
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Canvas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                    CompactOptionChip(
                                        label = "Grid",
                                        selected = !isFreeCanvas,
                                        accent = themeAccent,
                                        onClick = {
                                            if (isFreeCanvas) {
                                                onCanvasLayoutModeChange(CanvasLayoutMode.GRID)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("layout_mode_grid_chip"),
                                    )
                                    CompactOptionChip(
                                        label = "Free",
                                        selected = isFreeCanvas,
                                        accent = themeAccent,
                                        onClick = {
                                            if (!isFreeCanvas) {
                                                val seeded = RemoteGridEngine.seedFreePositionsFromGrid(
                                                    items = safeItems,
                                                    canvasWidthDp = lastCanvasWidthDp,
                                                    gapDp = gapVal,
                                                    buttonSizeScale = customization.buttonSizeScale,
                                                    dpadScale = customization.dpadScale,
                                                    rowOffsetsDpOverride = rowOffsetsDp,
                                                    rowHeightsDpOverride = rowHeightsDp,
                                                )
                                                onItemsChange(seeded)
                                                onCanvasLayoutModeChange(CanvasLayoutMode.FREE)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("layout_mode_free_chip"),
                                    )
                                }

                                if (selectedItem == null) {
                                    Text(
                                        text = if (isFreeCanvas) {
                                            "Free Canvas: drag freely anywhere with 6dp snap guides."
                                        } else {
                                            "Tap, drag, or pinch-zoom any button"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                } else {
                                    val activeSelectedItem = if (isFreeCanvas) {
                                        freeSeededVisibleItems.firstOrNull { it.id == selectedItem.id } ?: selectedItem
                                    } else selectedItem
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeSelectedItem.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (isFreeCanvas) {
                                                val fx = (activeSelectedItem.freeXdp ?: 0f).roundToInt()
                                                val fy = (activeSelectedItem.freeYdp ?: 0f).roundToInt()
                                                val fw = (activeSelectedItem.freeWidthDp ?: 0f).roundToInt()
                                                val fh = (activeSelectedItem.freeHeightDp ?: 0f).roundToInt()
                                                Text(
                                                    text = "X ${fx}dp · Y ${fy}dp · ${fw}×${fh}dp",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary,
                                                )
                                            }
                                        }
                                        IconButton(onClick = { swapModeForId = selectedItem.id }) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap action", tint = themeAccent, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = {
                                            onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(isHidden = true) else it })
                                            selectedId = null
                                        }) {
                                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide button", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = {
                                            onItemsChange(safeItems.filterNot { it.id == selectedItem.id })
                                            selectedId = null
                                        }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete button", tint = colors.error, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    val seededAllForMove = if (isFreeCanvas) {
                                        RemoteGridEngine.seedFreePositionsFromGrid(
                                            items = safeItems,
                                            canvasWidthDp = lastCanvasWidthDp,
                                            gapDp = gapVal,
                                            buttonSizeScale = customization.buttonSizeScale,
                                            dpadScale = customization.dpadScale,
                                            rowOffsetsDpOverride = rowOffsetsDp,
                                            rowHeightsDpOverride = rowHeightsDp,
                                        )
                                    } else safeItems
                                    val leftCol = 0
                                    val centerCol = (RemoteGridEngine.GRID_COLUMNS - selectedItem.colSpan) / 2
                                    val rightCol = RemoteGridEngine.GRID_COLUMNS - selectedItem.colSpan
                                    val freeWForAlign = activeSelectedItem.freeWidthDp ?: 0f
                                    val freeXForAlign = activeSelectedItem.freeXdp ?: 0f
                                    val freeCenterX = ((lastCanvasWidthDp - freeWForAlign) / 2f).coerceAtLeast(0f)
                                    val freeRightX = (lastCanvasWidthDp - freeWForAlign).coerceAtLeast(0f)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CompactOptionChip(
                                            label = "Left",
                                            selected = if (isFreeCanvas) abs(freeXForAlign) <= 1f
                                            else selectedItem.col == leftCol && selectedItem.colSpan < RemoteGridEngine.GRID_COLUMNS,
                                            accent = themeAccent,
                                            onClick = {
                                                onItemsChange(
                                                    if (isFreeCanvas) {
                                                        RemoteGridEngine.alignFreeItem(
                                                            items = seededAllForMove,
                                                            itemId = selectedItem.id,
                                                            alignment = RemoteGridHorizontalAlign.LEFT,
                                                            canvasWidthDp = lastCanvasWidthDp,
                                                        )
                                                    } else {
                                                        RemoteGridEngine.alignItem(
                                                            items = safeItems,
                                                            itemId = selectedItem.id,
                                                            alignment = RemoteGridHorizontalAlign.LEFT,
                                                        )
                                                    },
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("align_left_button"),
                                        )
                                        CompactOptionChip(
                                            label = "Center",
                                            selected = if (isFreeCanvas) abs(freeXForAlign - freeCenterX) <= 1f
                                            else selectedItem.col == centerCol && selectedItem.colSpan < RemoteGridEngine.GRID_COLUMNS,
                                            accent = themeAccent,
                                            onClick = {
                                                onItemsChange(
                                                    if (isFreeCanvas) {
                                                        RemoteGridEngine.alignFreeItem(
                                                            items = seededAllForMove,
                                                            itemId = selectedItem.id,
                                                            alignment = RemoteGridHorizontalAlign.CENTER,
                                                            canvasWidthDp = lastCanvasWidthDp,
                                                        )
                                                    } else {
                                                        RemoteGridEngine.alignItem(
                                                            items = safeItems,
                                                            itemId = selectedItem.id,
                                                            alignment = RemoteGridHorizontalAlign.CENTER,
                                                        )
                                                    },
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("align_center_button"),
                                        )
                                        CompactOptionChip(
                                            label = "Right",
                                            selected = if (isFreeCanvas) abs(freeXForAlign - freeRightX) <= 1f
                                            else selectedItem.col == rightCol && selectedItem.colSpan < RemoteGridEngine.GRID_COLUMNS,
                                            accent = themeAccent,
                                            onClick = {
                                                onItemsChange(
                                                    if (isFreeCanvas) {
                                                        RemoteGridEngine.alignFreeItem(
                                                            items = seededAllForMove,
                                                            itemId = selectedItem.id,
                                                            alignment = RemoteGridHorizontalAlign.RIGHT,
                                                            canvasWidthDp = lastCanvasWidthDp,
                                                        )
                                                    } else {
                                                        RemoteGridEngine.alignItem(
                                                            items = safeItems,
                                                            itemId = selectedItem.id,
                                                            alignment = RemoteGridHorizontalAlign.RIGHT,
                                                        )
                                                    },
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("align_right_button"),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        NudgeChip(
                                            icon = Icons.Rounded.KeyboardArrowLeft,
                                            description = "Left",
                                            modifier = Modifier.testTag("nudge_left_button"),
                                        ) {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(seededAllForMove, selectedItem.id, -4f, 0f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, 0, -1),
                                            )
                                        }
                                        NudgeChip(
                                            icon = Icons.Rounded.KeyboardArrowUp,
                                            description = "Up",
                                            modifier = Modifier.testTag("nudge_up_button"),
                                        ) {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(seededAllForMove, selectedItem.id, 0f, -4f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, -1, 0),
                                            )
                                        }
                                        NudgeChip(
                                            icon = Icons.Rounded.KeyboardArrowDown,
                                            description = "Down",
                                            modifier = Modifier.testTag("nudge_down_button"),
                                        ) {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(seededAllForMove, selectedItem.id, 0f, 4f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, 1, 0),
                                            )
                                        }
                                        NudgeChip(
                                            icon = Icons.Rounded.KeyboardArrowRight,
                                            description = "Right",
                                            modifier = Modifier.testTag("nudge_right_button"),
                                        ) {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(seededAllForMove, selectedItem.id, 4f, 0f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, 0, 1),
                                            )
                                        }
                                    }
                                }
                            }

                            EditBottomTab.SIZE -> {
                                // Grid Spacing selector (always available)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Spacing",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                    if (selectedItem != null && selectedItem.rowSpan == 1 && !RemoteGridEngine.isDpadOrPad(selectedItem)) {
                                        CompactOptionChip(
                                            label = "Auto-Fit Row",
                                            selected = false,
                                            accent = themeAccent,
                                            onClick = {
                                                onItemsChange(
                                                    RemoteGridEngine.autoFitRow(
                                                        items = safeItems,
                                                        targetRow = selectedItem.row,
                                                    ),
                                                )
                                            },
                                            modifier = Modifier.testTag("autofit_row_button"),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    GridSpacingPreset.entries.forEach { preset ->
                                        CompactOptionChip(
                                            label = preset.label,
                                            selected = gridSpacing == preset,
                                            accent = themeAccent,
                                            onClick = { onGridSpacingChange(preset) },
                                            modifier = Modifier.testTag("spacing_chip_${preset.name.lowercase()}"),
                                        )
                                    }
                                }

                                if (selectedItem == null) {
                                    Text(
                                        text = "Tap any button to resize width (columns), height & scale",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                } else {
                                    val isDpad = RemoteGridEngine.isDpadOrPad(selectedItem)
                                    val minCol = if (isDpad) RemoteGridEngine.MIN_DPAD_COL_SPAN else RemoteGridEngine.MIN_COL_SPAN
                                    val targetRowSpan = if (isDpad) selectedItem.rowSpan else 1
                                    val widthPresets = if (isDpad) {
                                        listOf("1/2" to 6, "2/3" to 8, "3/4" to 9, "Full" to 12)
                                    } else {
                                        listOf("1/4" to 3, "1/3" to 4, "1/2" to 6, "3/4" to 9, "Full" to 12)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        widthPresets.forEach { (label, cs) ->
                                            val active = selectedItem.colSpan == cs
                                            CompactOptionChip(
                                                label = label,
                                                selected = active,
                                                accent = themeAccent,
                                                onClick = {
                                                    onItemsChange(
                                                        RemoteGridEngine.resizeItem(safeItems, selectedItem.id, cs, targetRowSpan),
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("width_preset_${cs}"),
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(132.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        DimensionStepperSlider(
                                            label = "Width",
                                            valueLabel = formatColSpanLabel(selectedItem.colSpan),
                                            value = selectedItem.colSpan.toFloat(),
                                            valueRange = minCol.toFloat()..RemoteGridEngine.GRID_COLUMNS.toFloat(),
                                            step = 1f,
                                            accent = themeAccent,
                                            onValueChange = { next ->
                                                val nextCols = next.roundToInt().coerceIn(
                                                    minCol,
                                                    RemoteGridEngine.GRID_COLUMNS,
                                                )
                                                if (nextCols != selectedItem.colSpan) {
                                                    onItemsChange(
                                                        RemoteGridEngine.resizeItem(
                                                            items = safeItems,
                                                            itemId = selectedItem.id,
                                                            newColSpan = nextCols,
                                                            newRowSpan = selectedItem.rowSpan,
                                                        ),
                                                    )
                                                }
                                            },
                                        )
                                        val hMin = if (isDpad) RemoteGridEngine.MIN_DPAD_HEIGHT_DP else RemoteGridEngine.MIN_BUTTON_HEIGHT_DP
                                        val hMax = if (isDpad) RemoteGridEngine.MAX_DPAD_HEIGHT_DP else RemoteGridEngine.MAX_BUTTON_HEIGHT_DP
                                        DimensionStepperSlider(
                                            label = "Height",
                                            valueLabel = "${selectedItem.heightDp.roundToInt()}dp",
                                            value = selectedItem.heightDp.coerceIn(hMin, hMax),
                                            valueRange = hMin..hMax,
                                            step = 4f,
                                            accent = themeAccent,
                                            onValueChange = { next ->
                                                onItemsChange(
                                                    RemoteGridEngine.updateItemDimensions(
                                                        items = safeItems,
                                                        itemId = selectedItem.id,
                                                        heightDp = next,
                                                    ),
                                                )
                                            },
                                        )
                                        DimensionStepperSlider(
                                            label = "Overall Scale",
                                            valueLabel = "${(selectedItem.overallScale * 100f).roundToInt()}%",
                                            value = selectedItem.overallScale,
                                            valueRange = RemoteGridEngine.MIN_OVERALL_SCALE..RemoteGridEngine.MAX_OVERALL_SCALE,
                                            step = 0.05f,
                                            accent = themeAccent,
                                            onValueChange = { next ->
                                                onItemsChange(
                                                    RemoteGridEngine.updateItemDimensions(
                                                        items = safeItems,
                                                        itemId = selectedItem.id,
                                                        overallScale = next,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                                }
                            }

                            EditBottomTab.STYLE -> {
                                if (selectedCorner != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${selectedCorner.slot.displayName}: ${selectedCorner.label}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        CompactOptionChip(
                                            label = "Swap",
                                            selected = false,
                                            accent = themeAccent,
                                            onClick = { swapCornerSlot = selectedCorner.slot },
                                            modifier = Modifier.testTag("corner_swap_button"),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        IconButton(
                                            onClick = {
                                                val updated = normalizedCorners.map {
                                                    if (it.slot == selectedCorner.slot) it.copy(isVisible = !it.isVisible) else it
                                                }
                                                onUpdateQuadCornerButtons(updated)
                                            },
                                            modifier = Modifier.testTag("corner_visibility_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (selectedCorner.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = if (selectedCorner.isVisible) "Hide corner" else "Show corner",
                                                tint = if (selectedCorner.isVisible) themeAccent else colors.textSecondary,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RemoteGridEngine.COLOR_SWATCHES.forEach { (name, hex) ->
                                            val isAuto = hex.isEmpty()
                                            val active = if (isAuto) selectedCorner.accentColorHex.isNullOrBlank()
                                            else selectedCorner.accentColorHex.equals(hex, true)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isAuto) colors.buttonElevated else parseAccentColor(hex))
                                                    .border(if (active) 2.dp else 1.dp, if (active) themeAccent else colors.buttonBorder, CircleShape)
                                                    .clickable {
                                                        val updated = normalizedCorners.map {
                                                            if (it.slot == selectedCorner.slot) it.copy(accentColorHex = if (isAuto) null else hex) else it
                                                        }
                                                        onUpdateQuadCornerButtons(updated)
                                                    }
                                                    .testTag("corner_swatch_${name.lowercase()}"),
                                            ) {
                                                if (isAuto) Text("A", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                                            }
                                        }
                                    }
                                } else if (selectedItem == null) {
                                    Text(
                                        text = if (dPadStyle == DPadStyle.QUAD_CORNER) {
                                            "Tap any button or D-Pad corner to style"
                                        } else {
                                            "Tap any button to style shape, orientation & color"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                } else {
                                    // Shapes row (all 6 shapes) + Apply All & Reset
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RemoteCanvasShape.entries.forEach { shape ->
                                            CompactOptionChip(
                                                label = shape.label,
                                                selected = selectedItem.shape == shape,
                                                accent = themeAccent,
                                                onClick = { onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(shape = shape) else it }) },
                                                modifier = Modifier.testTag("shape_chip_${shape.name.lowercase()}"),
                                            )
                                        }
                                        CompactOptionChip(
                                            label = "Apply All",
                                            selected = false,
                                            accent = themeAccent,
                                            onClick = {
                                                onItemsChange(
                                                    safeItems.map { item ->
                                                        if (RemoteGridEngine.isDpadOrPad(item)) item
                                                        else item.copy(shape = selectedItem.shape)
                                                    },
                                                )
                                            },
                                            modifier = Modifier.testTag("apply_shape_all_button"),
                                        )
                                        CompactOptionChip(
                                            label = "Reset",
                                            selected = false,
                                            accent = colors.error,
                                            onClick = {
                                                onItemsChange(
                                                    safeItems.map { item ->
                                                        if (item.id == selectedItem.id) {
                                                            RemoteGridEngine.clampItem(
                                                                item.copy(
                                                                    shape = RemoteCanvasShape.ROUNDED_SQUARE,
                                                                    orientation = RemoteButtonOrientation.HORIZONTAL,
                                                                    rotationDeg = 0,
                                                                    widthScale = 1.0f,
                                                                    overallScale = 1.0f,
                                                                    heightDp = if (RemoteGridEngine.isDpadOrPad(item)) RemoteGridEngine.DEFAULT_DPAD_HEIGHT_DP else RemoteGridEngine.BASE_ROW_DP,
                                                                    accentColorHex = null,
                                                                    iconColorHex = null,
                                                                    textColorHex = null,
                                                                    opacity = 1.0f,
                                                                ),
                                                            )
                                                        } else {
                                                            item
                                                        }
                                                    },
                                                )
                                            },
                                            modifier = Modifier.testTag("reset_item_style_button"),
                                        )
                                    }

                                    // Orientation & Rotation row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RemoteButtonOrientation.entries.forEach { orient ->
                                            CompactOptionChip(
                                                label = orient.label,
                                                selected = selectedItem.orientation == orient,
                                                accent = themeAccent,
                                                onClick = {
                                                    onItemsChange(
                                                        RemoteGridEngine.setItemOrientation(
                                                            items = safeItems,
                                                            itemId = selectedItem.id,
                                                            targetOrientation = orient,
                                                        ),
                                                    )
                                                },
                                                modifier = Modifier.testTag("orient_${orient.name.lowercase()}"),
                                            )
                                        }
                                        listOf(0, 90, 180, 270).forEach { deg ->
                                            CompactOptionChip(
                                                label = "${deg}°",
                                                selected = selectedItem.rotationDeg == deg,
                                                accent = themeAccent,
                                                onClick = {
                                                    onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(rotationDeg = deg) else it })
                                                },
                                                modifier = Modifier.testTag("rot_$deg"),
                                            )
                                        }
                                    }

                                    // Contextual Volume Control Style picker (5 interactive styles)
                                    if (RemoteGridEngine.isVolumeOrChannelControl(selectedItem)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            VolumeControlStyle.entries.forEach { vStyle ->
                                                CompactOptionChip(
                                                    label = vStyle.displayName,
                                                    selected = selectedItem.volumeStyle == vStyle,
                                                    accent = themeAccent,
                                                    onClick = {
                                                        val updated = safeItems.map { item ->
                                                            if (item.id != selectedItem.id) item
                                                            else if (vStyle == VolumeControlStyle.GEAR_DIAL) {
                                                                val side = minOf(item.freeWidthDp ?: 112f, item.freeHeightDp ?: 112f).coerceAtLeast(88f)
                                                                item.copy(
                                                                    volumeStyle = vStyle,
                                                                    shape = RemoteCanvasShape.CIRCLE,
                                                                    freeWidthDp = if (item.freeWidthDp != null) side else null,
                                                                    freeHeightDp = if (item.freeHeightDp != null) side else null,
                                                                )
                                                            } else {
                                                                item.copy(volumeStyle = vStyle)
                                                            }
                                                        }
                                                        onItemsChange(updated)
                                                    },
                                                    modifier = Modifier.testTag("volume_style_chip_${vStyle.name.lowercase()}"),
                                                )
                                            }
                                        }
                                    }

                                    // Contextual Virtual Joystick Mode toggle (D-Pad | Mouse)
                                    if (RemoteGridEngine.isJoystick(selectedItem)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            JoystickMode.entries.forEach { jMode ->
                                                CompactOptionChip(
                                                    label = jMode.displayName,
                                                    selected = selectedItem.joystickMode == jMode,
                                                    accent = themeAccent,
                                                    onClick = {
                                                        onItemsChange(
                                                            safeItems.map {
                                                                if (it.id == selectedItem.id) it.copy(joystickMode = jMode) else it
                                                            },
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("joystick_mode_chip_${jMode.name.lowercase()}"),
                                                )
                                            }
                                        }
                                    }

                                    // 10 Visual Surface Appearances + "Apply to All" chip
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RemoteCanvasAppearance.entries.forEach { look ->
                                            SurfaceStyleSwatchChip(
                                                appearance = look,
                                                selected = selectedItem.appearance == look,
                                                accent = themeAccent,
                                                customization = customization,
                                                uiStyle = uiStyle,
                                                onClick = {
                                                    onItemsChange(
                                                        safeItems.map {
                                                            if (it.id == selectedItem.id) it.copy(appearance = look) else it
                                                        },
                                                    )
                                                },
                                            )
                                        }
                                        CompactOptionChip(
                                            label = "Apply to All",
                                            selected = false,
                                            accent = themeAccent,
                                            onClick = {
                                                onItemsChange(safeItems.map { it.copy(appearance = selectedItem.appearance) })
                                            },
                                            modifier = Modifier.testTag("apply_appearance_all_button"),
                                        )
                                    }

                                    // Label mode row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RemoteCanvasLabelMode.entries.forEach { lm ->
                                            CompactOptionChip(
                                                label = lm.label,
                                                selected = selectedItem.labelMode == lm,
                                                accent = themeAccent,
                                                onClick = { onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(labelMode = lm) else it }) },
                                            )
                                        }
                                    }

                                    // Swatches row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RemoteGridEngine.COLOR_SWATCHES.forEach { (name, hex) ->
                                            val isAuto = hex.isEmpty()
                                            val active = if (isAuto) selectedItem.accentColorHex.isNullOrBlank() else selectedItem.accentColorHex.equals(hex, true)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isAuto) colors.buttonElevated else parseAccentColor(hex))
                                                    .border(if (active) 2.dp else 1.dp, if (active) themeAccent else colors.buttonBorder, CircleShape)
                                                    .clickable {
                                                        onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(accentColorHex = if (isAuto) null else hex) else it })
                                                    }
                                                    .testTag("style_swatch_${name.lowercase()}"),
                                            ) {
                                                if (isAuto) Text("A", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                                            }
                                        }
                                    }
                                }
                            }

                            EditBottomTab.LOOK -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    RemoteModelsAndThemesPicker(
                                        selectedModel = selectedModel,
                                        selectedTheme = surfaceTheme,
                                        selectedDPadStyle = dPadStyle,
                                        onSelectModel = onSelectModel,
                                        onSelectTheme = onSelectTheme,
                                        onSelectDPadStyle = onSelectDPadStyle,
                                        customBackground = customBackground,
                                        onCustomBackgroundChange = onCustomBackgroundChange,
                                        onClearCustomBackground = onClearCustomBackground,
                                        transportBarConfig = transportBarConfig,
                                        modeTabBarConfig = modeTabBarConfig,
                                        showMediaTab = showMediaTab,
                                        showNumpadTab = showNumpadTab,
                                        onTransportBarConfigChange = onTransportBarConfigChange,
                                        onModeTabBarConfigChange = onModeTabBarConfigChange,
                                        onToggleMediaTab = onToggleMediaTab,
                                        onToggleNumpadTab = onToggleNumpadTab,
                                        onResetBars = resetAllBarsAndSplitItems,
                                        onSplitTransportChange = applyTransportSplit,
                                        onSplitModeChange = applyModeSplit,
                                        focusedBarTarget = focusedBarTarget,
                                        maxCanvasRows = totalRows,
                                        showThemesAndBackground = false,
                                        onOpenThemes = onOpenThemes,
                                    )
                                }
                            }

                            null -> Unit
                        }
                    }
                }

                // Single-row slim tab strip with collapse handle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    EditBottomTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) themeAccent.copy(alpha = 0.20f) else Color.Transparent)
                                .clickable { activeTab = if (selected) null else tab }
                                .padding(horizontal = 4.dp)
                                .testTag("edit_tab_${tab.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) themeAccent else colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) themeAccent else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (activeTab != null) {
                        IconButton(
                            onClick = { activeTab = null },
                            modifier = Modifier.testTag("edit_panel_collapse_button"),
                        ) {
                            Icon(
                                imageVector = if (isDockedTop) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Collapse panel",
                                tint = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showModelsSheet) {
        RemoteModelsSheet(
            selectedModel = selectedModel,
            selectedTheme = surfaceTheme,
            selectedDPadStyle = dPadStyle,
            onSelectModel = onSelectModel,
            onSelectTheme = onSelectTheme,
            onSelectDPadStyle = onSelectDPadStyle,
            customBackground = customBackground,
            onCustomBackgroundChange = onCustomBackgroundChange,
            onClearCustomBackground = onClearCustomBackground,
            transportBarConfig = transportBarConfig,
            modeTabBarConfig = modeTabBarConfig,
            showMediaTab = showMediaTab,
            showNumpadTab = showNumpadTab,
            onTransportBarConfigChange = onTransportBarConfigChange,
            onModeTabBarConfigChange = onModeTabBarConfigChange,
            onToggleMediaTab = onToggleMediaTab,
            onToggleNumpadTab = onToggleNumpadTab,
            onResetBars = resetAllBarsAndSplitItems,
            onSplitTransportChange = applyTransportSplit,
            onSplitModeChange = applyModeSplit,
            onDismiss = onDismissModelsSheet,
        )
    }

    if (showAddSheet || swapModeForId != null || swapCornerSlot != null) {
        val swapTarget = swapModeForId?.let { id -> safeItems.firstOrNull { it.id == id } }
        val activeCornerTarget = swapCornerSlot?.let { slot -> normalizedCorners.firstOrNull { it.slot == slot } }
        FreeformAddOrSwapSheet(
            title = when {
                activeCornerTarget != null -> "${activeCornerTarget.slot.displayName} Corner"
                swapTarget != null -> "Replace ${swapTarget.label}"
                else -> "Add Button or App"
            },
            installedApps = installedApps,
            savedMacros = savedMacros,
            hiddenItems = if (swapTarget == null && activeCornerTarget == null) hiddenItems else emptyList(),
            excludeFullWidgets = activeCornerTarget != null,
            onPickShortcut = { label, action, iconKey, colSpan, rowSpan, shape, accentHex ->
                if (activeCornerTarget != null) {
                    val updatedCorners = normalizedCorners.map {
                        if (it.slot == activeCornerTarget.slot) {
                            it.copy(
                                label = label,
                                action = action,
                                iconKey = iconKey,
                                accentColorHex = accentHex ?: it.accentColorHex,
                                isVisible = true,
                            )
                        } else {
                            it
                        }
                    }
                    onUpdateQuadCornerButtons(updatedCorners)
                } else if (swapTarget != null) {
                    onItemsChange(
                        safeItems.map {
                            if (it.id == swapTarget.id) {
                                it.copy(
                                    label = label,
                                    action = action,
                                    iconKey = iconKey,
                                    accentColorHex = accentHex ?: it.accentColorHex,
                                )
                            } else {
                                it
                            }
                        },
                    )
                } else {
                    val spot = RemoteGridEngine.firstEmptySpot(safeItems, colSpan, rowSpan)
                    val newId = "custom_${System.currentTimeMillis()}"
                    val isVerticalRocker = action == RemoteGridEngine.NAV_VOL_ROCKER_VERT ||
                        action == RemoteGridEngine.NAV_CH_ROCKER_VERT ||
                        (rowSpan >= 2 && colSpan <= 3)
                    val added = RemoteGridEngine.clampItem(
                        RemoteCanvasItem(
                            id = newId,
                            label = label,
                            action = action,
                            iconKey = iconKey,
                            row = spot.row,
                            col = spot.col,
                            colSpan = colSpan,
                            rowSpan = rowSpan,
                            heightDp = if (isVerticalRocker) {
                                RemoteGridEngine.BASE_ROW_DP * 2f + RemoteGridEngine.GRID_GAP_DP
                            } else {
                                RemoteGridEngine.BASE_ROW_DP
                            },
                            orientation = if (isVerticalRocker) {
                                RemoteButtonOrientation.VERTICAL
                            } else {
                                RemoteButtonOrientation.HORIZONTAL
                            },
                            shape = shape,
                            appearance = if (surfaceTheme == RemoteSurfaceTheme.SLATE_GLASS) {
                                RemoteCanvasAppearance.LIQUID_GLASS
                            } else {
                                RemoteCanvasAppearance.SOLID
                            },
                            accentColorHex = accentHex,
                            isBuiltIn = false,
                        ),
                    )
                    onItemsChange(RemoteGridEngine.resolveNonOverlapping(safeItems + added))
                    selectedId = newId
                }
            },
            onUnhideItem = { unhideId ->
                val unhidden = safeItems.map { if (it.id == unhideId) it.copy(isHidden = false) else it }
                onItemsChange(RemoteGridEngine.resolveNonOverlapping(unhidden))
                selectedId = unhideId
            },
            onDismiss = {
                swapModeForId = null
                swapCornerSlot = null
                onDismissAddSheet()
            },
        )
    }
}

@Composable
private fun DimensionStepperSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    val colors = JaasTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.buttonSurface)
                    .border(1.dp, colors.buttonBorder, CircleShape)
                    .clickable {
                        onValueChange((value - step).coerceIn(valueRange.start, valueRange.endInclusive))
                    },
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
            }
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = { onValueChange(it.coerceIn(valueRange.start, valueRange.endInclusive)) },
                valueRange = valueRange,
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                modifier = Modifier.weight(1f),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.buttonSurface)
                    .border(1.dp, colors.buttonBorder, CircleShape)
                    .clickable {
                        onValueChange((value + step).coerceIn(valueRange.start, valueRange.endInclusive))
                    },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun NudgeChip(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.buttonSurface)
            .border(1.dp, colors.buttonBorder, CircleShape),
    ) {
        Icon(icon, contentDescription = description, tint = colors.textPrimary)
    }
}

@Composable
private fun CompactOptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else colors.buttonSurface)
            .border(1.dp, if (selected) accent else colors.buttonBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GridControlTile(
    item: RemoteCanvasItem,
    dPadStyle: DPadStyle,
    quadCornerButtons: List<QuadCornerButton>,
    selectedCornerSlot: QuadCornerSlot?,
    customization: RemoteCustomizationConfig,
    uiStyle: UiStyle,
    isEditMode: Boolean,
    isSelected: Boolean,
    activeTransport: RemoteTransport = RemoteTransport.BLUETOOTH,
    activeMode: RemoteMode = RemoteMode.REMOTE,
    connectionState: ConnectionState = ConnectionState.Disconnected,
    bluetoothState: BluetoothHidState = BluetoothHidState(),
    hasSavedDevice: Boolean = false,
    isWifiOnline: Boolean = true,
    vibrationEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    onMouseMove: (Int, Int) -> Unit = { _, _ -> },
    onTap: () -> Unit,
    onCornerTap: (QuadCornerButton) -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    val colors = JaasTheme.colors
    val themeBtn = colors.buttonSurface
    val themeBorder = colors.buttonBorder
    val themeText = colors.textPrimary
    val isSplitActive = when (item.action) {
        RemoteGridEngine.BAR_TRANSPORT_BT -> activeTransport == RemoteTransport.BLUETOOTH
        RemoteGridEngine.BAR_TRANSPORT_WIFI -> activeTransport == RemoteTransport.WIFI
        RemoteGridEngine.BAR_MODE_REMOTE -> activeMode == RemoteMode.REMOTE
        RemoteGridEngine.BAR_MODE_KEYS -> activeMode == RemoteMode.KEYBOARD
        RemoteGridEngine.BAR_MODE_TOUCH -> activeMode == RemoteMode.TOUCHPAD
        RemoteGridEngine.BAR_MODE_MEDIA -> activeMode == RemoteMode.MEDIA
        RemoteGridEngine.BAR_MODE_NUMPAD -> activeMode == RemoteMode.NUMPAD
        else -> false
    }
    val themeAccent = item.accentColorHex?.let { parseAccentColor(it) } ?: colors.accent
    val iconColor = item.iconColorHex?.let { parseAccentColor(it) }
        ?: if (isSplitActive || item.accentColorHex != null) themeAccent else themeText
    val textColor = item.textColorHex?.let { parseAccentColor(it) }
        ?: if (isSplitActive) themeAccent else themeText
    val shape = resolveTileShape(item, customization)
    val useLiquidGlass = (uiStyle == UiStyle.LIQUID_GLASS || item.appearance == RemoteCanvasAppearance.LIQUID_GLASS) &&
        item.appearance != RemoteCanvasAppearance.OUTLINE &&
        item.appearance != RemoteCanvasAppearance.MINIMAL

    val bgColor = when {
        item.appearance == RemoteCanvasAppearance.LIQUID_GLASS ->
            themeBtn.copy(alpha = (customization.buttonTransparency * item.opacity).coerceIn(0.15f, 0.96f))
        item.appearance == RemoteCanvasAppearance.SOLID && isSplitActive ->
            themeAccent.copy(alpha = (0.18f * item.opacity).coerceIn(0.12f, 0.40f))
        item.appearance == RemoteCanvasAppearance.SOLID ->
            themeBtn.copy(alpha = (themeBtn.alpha * item.opacity).coerceIn(0.20f, 1.0f))
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> colors.accent
        isSplitActive -> themeAccent
        item.appearance == RemoteCanvasAppearance.OUTLINE -> themeAccent.copy(alpha = 0.80f)
        item.appearance == RemoteCanvasAppearance.MINIMAL -> Color.Transparent
        customization.glowIntensity > 0.65f && item.accentColorHex == null ->
            themeAccent.copy(alpha = (0.28f + 0.35f * customization.glowIntensity).coerceIn(0.25f, 0.68f))
        else -> themeBorder
    }
    val borderWidth = if (isSelected) 2.dp else if (isSplitActive) 1.5.dp else 1.dp

    val isLightFrostedBrandApp = !colors.isDark && useLiquidGlass && item.action.startsWith("APP:")

    @Composable
    fun Modifier.tileSurfaceModifier(targetShape: Shape): Modifier = remoteAppearanceSurface(
        appearance = item.appearance,
        shape = targetShape,
        uiStyle = uiStyle,
        customization = customization,
        opacity = item.opacity,
        accentColor = if (isLightFrostedBrandApp) colors.accent else themeAccent,
        tintOverride = if (isLightFrostedBrandApp) null else item.accentColorHex?.let { parseAccentColor(it) },
        isSelected = isSelected,
        isActive = isSplitActive,
        borderWidth = borderWidth,
    )

    when (item.action) {
        RemoteGridEngine.NAV_DPAD -> {
            DPadClusterTile(
                item = item,
                dPadStyle = dPadStyle,
                quadCornerButtons = quadCornerButtons,
                selectedCornerSlot = selectedCornerSlot,
                customization = customization,
                uiStyle = uiStyle,
                useLiquidGlass = useLiquidGlass,
                bgColor = bgColor,
                borderColor = borderColor,
                borderWidth = borderWidth,
                themeText = themeText,
                themeAccent = themeAccent,
                isSelected = isSelected,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                onMouseMove = onMouseMove,
                onTap = onTap,
                onCornerTap = onCornerTap,
                onCommand = onCommand,
            )
        }

        RemoteGridEngine.NAV_JOYSTICK -> {
            VirtualJoystickWidget(
                mode = item.joystickMode,
                appearance = item.appearance,
                uiStyle = uiStyle,
                customization = customization,
                themeAccent = themeAccent,
                themeText = themeText,
                isSelected = isSelected,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                onSelectInEdit = onTap,
                onCommand = onCommand,
                onMouseMove = onMouseMove,
            )
        }

        RemoteGridEngine.NAV_TRACKPAD -> {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .tileSurfaceModifier(shape)
                    .then(
                        if (isEditMode) {
                            Modifier.clickable(onClick = onTap)
                        } else {
                            Modifier
                                .pointerInput(Unit) {
                                    detectTapGestures { onCommand(RemoteCommand.OK, KeyAction.TAP) }
                                }
                                .pointerInput(Unit) {
                                    var totalX = 0f
                                    var totalY = 0f
                                    detectDragGestures(
                                        onDragStart = {
                                            totalX = 0f
                                            totalY = 0f
                                        },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            totalX += drag.x
                                            totalY += drag.y
                                        },
                                        onDragEnd = {
                                            val threshold = 48f
                                            if (abs(totalX) > abs(totalY) && abs(totalX) > threshold) {
                                                onCommand(if (totalX > 0f) RemoteCommand.RIGHT else RemoteCommand.LEFT, KeyAction.TAP)
                                            } else if (abs(totalY) > threshold) {
                                                onCommand(if (totalY > 0f) RemoteCommand.DOWN else RemoteCommand.UP, KeyAction.TAP)
                                            }
                                        },
                                    )
                                }
                        },
                    ),
            ) {
                val iconDp = (RemoteGridEngine.computeProportionalIconDp(maxWidth.value, maxHeight.value, item.overallScale) *
                    customization.iconSizeScale).coerceIn(14f, 44f).dp
                val fontSp = RemoteGridEngine.computeProportionalFontSp(maxWidth.value, maxHeight.value, item.overallScale).sp
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Rounded.TouchApp,
                        contentDescription = "Swipe pad",
                        tint = themeAccent,
                        modifier = Modifier
                            .size(iconDp)
                            .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                    )
                    if (customization.showLabels) {
                        Text(
                            text = "Swipe · Tap OK",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = fontSp),
                            color = themeText.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        RemoteGridEngine.NAV_VOL_ROCKER,
        RemoteGridEngine.NAV_VOL_ROCKER_VERT,
        RemoteGridEngine.NAV_CH_ROCKER,
        RemoteGridEngine.NAV_CH_ROCKER_VERT -> {
            val isVol = item.action == RemoteGridEngine.NAV_VOL_ROCKER || item.action == RemoteGridEngine.NAV_VOL_ROCKER_VERT
            val baseVertical = item.action == RemoteGridEngine.NAV_VOL_ROCKER_VERT ||
                item.action == RemoteGridEngine.NAV_CH_ROCKER_VERT ||
                item.orientation == RemoteButtonOrientation.VERTICAL
            val effectiveVertical = if (item.rotationDeg == 90 || item.rotationDeg == 270) !baseVertical else baseVertical
            val reverseEnds = item.rotationDeg == 180 || item.rotationDeg == 270

            InteractiveVolumeControl(
                item = item,
                isVol = isVol,
                isVertical = effectiveVertical,
                reverseEnds = reverseEnds,
                shape = shape,
                uiStyle = uiStyle,
                customization = customization,
                themeAccent = themeAccent,
                themeText = themeText,
                isSelected = isSelected,
                isEditMode = isEditMode,
                vibrationEnabled = vibrationEnabled,
                hapticIntensity = hapticIntensity,
                onSelectInEdit = onTap,
                onCommand = onCommand,
            )
        }

        else -> {
            val isSplitTransportTile = RemoteGridEngine.isSplitTransportAction(item.action)
            val isSplitStatusTile = item.action == RemoteGridEngine.BAR_TRANSPORT_STATUS
            val splitDotTargetColor: Color? = when (item.action) {
                RemoteGridEngine.BAR_TRANSPORT_BT -> when (bluetoothState.status) {
                    BluetoothHidStatus.CONNECTED -> colors.success
                    BluetoothHidStatus.REGISTERED_DISCONNECTED -> colors.accent
                    BluetoothHidStatus.REGISTERING,
                    BluetoothHidStatus.CONNECTING,
                    BluetoothHidStatus.PERMISSION_REQUIRED,
                    BluetoothHidStatus.BLUETOOTH_DISABLED -> colors.warning
                    BluetoothHidStatus.UNSUPPORTED_API,
                    BluetoothHidStatus.NO_HARDWARE,
                    BluetoothHidStatus.UNAVAILABLE_OEM,
                    BluetoothHidStatus.ERROR -> colors.error
                    else -> colors.textMuted
                }
                RemoteGridEngine.BAR_TRANSPORT_WIFI -> when {
                    !hasSavedDevice -> colors.textMuted
                    connectionState is ConnectionState.Connected -> colors.success
                    connectionState is ConnectionState.Connecting -> colors.accent
                    connectionState is ConnectionState.Reconnecting ||
                        connectionState is ConnectionState.PairingRequired ||
                        connectionState is ConnectionState.PairingInProgress -> colors.warning
                    connectionState is ConnectionState.Failed -> colors.error
                    else -> colors.textMuted
                }
                RemoteGridEngine.BAR_TRANSPORT_STATUS -> if (activeTransport == RemoteTransport.BLUETOOTH) {
                    when (bluetoothState.status) {
                        BluetoothHidStatus.CONNECTED -> colors.success
                        BluetoothHidStatus.REGISTERED_DISCONNECTED -> colors.accent
                        BluetoothHidStatus.REGISTERING,
                        BluetoothHidStatus.CONNECTING,
                        BluetoothHidStatus.PERMISSION_REQUIRED,
                        BluetoothHidStatus.BLUETOOTH_DISABLED -> colors.warning
                        BluetoothHidStatus.UNSUPPORTED_API,
                        BluetoothHidStatus.NO_HARDWARE,
                        BluetoothHidStatus.UNAVAILABLE_OEM,
                        BluetoothHidStatus.ERROR -> colors.error
                        else -> colors.textMuted
                    }
                } else {
                    when {
                        !hasSavedDevice -> colors.textMuted
                        connectionState is ConnectionState.Connected -> colors.success
                        connectionState is ConnectionState.Connecting -> colors.accent
                        connectionState is ConnectionState.Reconnecting ||
                            connectionState is ConnectionState.PairingRequired ||
                            connectionState is ConnectionState.PairingInProgress -> colors.warning
                        connectionState is ConnectionState.Failed -> colors.error
                        else -> colors.textMuted
                    }
                }
                else -> null
            }

            val dynamicLabel = if (isSplitStatusTile) {
                if (activeTransport == RemoteTransport.BLUETOOTH) {
                    when {
                        bluetoothState.isConnected -> "Connected"
                        bluetoothState.status == BluetoothHidStatus.CONNECTING ||
                            bluetoothState.status == BluetoothHidStatus.REGISTERING -> "Connecting…"
                        !bluetoothState.lastHostAddress.isNullOrBlank() &&
                            bluetoothState.hasPermissions &&
                            bluetoothState.isBluetoothEnabled &&
                            bluetoothState.supportsHidApi -> "Connect"
                        else -> "BT"
                    }
                } else {
                    when {
                        !hasSavedDevice -> "Setup"
                        connectionState is ConnectionState.Connected ->
                            connectionState.latencyMs?.let { "${it}ms" } ?: "Live"
                        connectionState is ConnectionState.Connecting ||
                            connectionState is ConnectionState.Reconnecting -> "Connecting…"
                        connectionState is ConnectionState.Failed -> "Retry"
                        connectionState is ConnectionState.PairingRequired -> "Code"
                        connectionState is ConnectionState.PairingInProgress -> "…"
                        !isWifiOnline -> "Offline"
                        else -> "Connect"
                    }
                }
            } else {
                item.label
            }

            val dotColor by animateColorAsState(
                targetValue = splitDotTargetColor ?: colors.textMuted,
                label = "split_bar_dot_anim",
            )
            val pulsing = isSplitStatusTile && if (activeTransport == RemoteTransport.BLUETOOTH) {
                bluetoothState.status == BluetoothHidStatus.REGISTERING ||
                    bluetoothState.status == BluetoothHidStatus.CONNECTING
            } else {
                connectionState is ConnectionState.Connecting ||
                    connectionState is ConnectionState.Reconnecting ||
                    connectionState is ConnectionState.PairingInProgress
            }
            val dotAlpha = if (pulsing) {
                val inf = rememberInfiniteTransition(label = "split_bar_pulse")
                val v by inf.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
                    label = "split_bar_pulse_a",
                )
                v
            } else {
                1f
            }

            val effectiveLabelMode = if (!customization.showLabels &&
                !RemoteGridEngine.isSplitBarAction(item.action) &&
                item.labelMode == RemoteCanvasLabelMode.ICON_AND_TEXT
            ) {
                RemoteCanvasLabelMode.ICON_ONLY
            } else {
                item.labelMode
            }
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .tileSurfaceModifier(shape)
                    .clickable(onClick = onTap),
            ) {
                val widthDp = maxWidth.value
                val heightDp = maxHeight.value
                val isNarrow = widthDp < 88f
                val stackVertical = (item.orientation == RemoteButtonOrientation.VERTICAL) ||
                    (isNarrow && heightDp >= 56f && effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT)
                val horizPad = if (isNarrow) 4.dp else 8.dp
                val iconDp = (RemoteGridEngine.computeProportionalIconDp(widthDp, heightDp, item.overallScale) *
                    customization.iconSizeScale).coerceIn(14f, 44f).dp
                val baseFontSp = RemoteGridEngine.computeProportionalFontSp(widthDp, heightDp, item.overallScale)
                val fittedFontSp = if (isNarrow && dynamicLabel.length >= 6) {
                    (baseFontSp * 0.88f).coerceAtLeast(10f).sp
                } else {
                    baseFontSp.sp
                }
                val iconSpacing = if (isNarrow) 3.dp else 6.dp

                if (stackVertical) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizPad, vertical = 2.dp),
                    ) {
                        if (isSplitTransportTile && splitDotTargetColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.TEXT_ONLY && !isSplitStatusTile) {
                            Icon(
                                imageVector = canvasIconForKey(item.iconKey),
                                contentDescription = dynamicLabel,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(iconDp)
                                    .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                            )
                        }
                        if (effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT && !isSplitStatusTile) {
                            Spacer(Modifier.height(2.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.ICON_ONLY || isSplitStatusTile) {
                            Text(
                                text = dynamicLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = fittedFontSp),
                                fontWeight = if (isSplitActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSplitStatusTile) dotColor else textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizPad),
                    ) {
                        if (isSplitTransportTile && splitDotTargetColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Spacer(Modifier.width(if (isNarrow) 3.dp else 5.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.TEXT_ONLY && !isSplitStatusTile) {
                            Icon(
                                imageVector = canvasIconForKey(item.iconKey),
                                contentDescription = dynamicLabel,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(iconDp)
                                    .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                            )
                        }
                        if (effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT && !isSplitStatusTile) {
                            Spacer(Modifier.width(iconSpacing))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.ICON_ONLY || isSplitStatusTile) {
                            Text(
                                text = dynamicLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = fittedFontSp),
                                fontWeight = if (isSplitActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSplitStatusTile) dotColor else textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DPadClusterTile(
    item: RemoteCanvasItem,
    dPadStyle: DPadStyle,
    quadCornerButtons: List<QuadCornerButton>,
    selectedCornerSlot: QuadCornerSlot?,
    customization: RemoteCustomizationConfig,
    uiStyle: UiStyle,
    useLiquidGlass: Boolean,
    bgColor: Color,
    borderColor: Color,
    borderWidth: androidx.compose.ui.unit.Dp,
    themeText: Color,
    themeAccent: Color,
    isSelected: Boolean,
    isEditMode: Boolean,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    onMouseMove: (Int, Int) -> Unit,
    onTap: () -> Unit,
    onCornerTap: (QuadCornerButton) -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
) {
    val colors = JaasTheme.colors
    val themeBorder = colors.buttonBorder
    val themeSurface = colors.surface

    @Composable
    fun Modifier.dpadBodyModifier(targetShape: Shape): Modifier = remoteAppearanceSurface(
        appearance = item.appearance,
        shape = targetShape,
        uiStyle = uiStyle,
        customization = customization,
        opacity = item.opacity,
        accentColor = themeAccent,
        isSelected = isSelected || borderColor == colors.accent,
        borderWidth = borderWidth,
    )

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .alpha(item.opacity)
            .testTag("dpad_cluster_${dPadStyle.name.lowercase()}"),
    ) {
        val minSide = minOf(maxWidth, maxHeight)
        val scaleFactor = (minSide.value / RemoteGridEngine.DEFAULT_DPAD_HEIGHT_DP).coerceIn(0.68f, 1.45f) *
            item.overallScale.coerceIn(0.75f, 1.35f) *
            customization.iconSizeScale.coerceIn(0.80f, 1.30f)
        when (dPadStyle) {
            DPadStyle.CLASSIC_CIRCLE -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(minSide)
                        .dpadBodyModifier(CircleShape)
                        .then(if (isEditMode) Modifier.clickable(onClick = onTap) else Modifier),
                ) {
                    CircularDPadCore(
                        okSize = (minSide * 0.36f).coerceIn(48.dp, 90.dp),
                        scaleFactor = scaleFactor,
                        themeText = themeText,
                        themeAccent = themeAccent,
                        isEditMode = isEditMode,
                        vibrationEnabled = vibrationEnabled,
                        hapticIntensity = hapticIntensity,
                        onSelectTile = onTap,
                        onCommand = onCommand,
                    )
                }
            }

            DPadStyle.QUAD_CORNER -> {
                val outerRadius = (customization.cornerRadiusDp + 4).coerceIn(14, 34).dp
                val outerShape = RoundedCornerShape(outerRadius)
                val isCompactDpad = minSide < 150.dp
                val innerCircleSize = if (isCompactDpad) {
                    (minSide * 0.80f).coerceAtLeast(88.dp)
                } else {
                    (minSide * 0.88f).coerceAtLeast(112.dp)
                }
                val cornersBySlot = quadCornerButtons.associateBy { it.slot }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (useLiquidGlass) {
                                Modifier.iosLiquidGlassSurface(
                                    shape = outerShape,
                                    transparency = (customization.buttonTransparency * 0.72f).coerceIn(0.15f, 0.82f),
                                    glassBlurDp = customization.glassBlurDp,
                                    glowIntensity = customization.glowIntensity * 0.65f,
                                    accentColor = themeAccent,
                                    borderWidth = borderWidth,
                                )
                            } else {
                                Modifier
                                    .clip(outerShape)
                                    .background(themeSurface.copy(alpha = colors.buttonSurface.alpha.coerceIn(0.20f, 0.96f)))
                                    .border(borderWidth, borderColor, outerShape)
                            },
                        )
                        .then(if (isEditMode) Modifier.clickable(onClick = onTap) else Modifier),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(innerCircleSize)
                            .dpadBodyModifier(CircleShape),
                    ) {
                        CircularDPadCore(
                            okSize = if (isCompactDpad) 38.dp else (innerCircleSize * 0.36f).coerceIn(48.dp, 84.dp),
                            scaleFactor = scaleFactor,
                            compact = isCompactDpad,
                            themeText = themeText,
                            themeAccent = themeAccent,
                            isEditMode = isEditMode,
                            vibrationEnabled = vibrationEnabled,
                            hapticIntensity = hapticIntensity,
                            onSelectTile = onTap,
                            onCommand = onCommand,
                        )
                    }

                    QuadCornerSlot.entries.forEach { slot ->
                        val corner = cornersBySlot[slot] ?: QuadCornerButton(slot = slot)
                        if (corner.isVisible || isEditMode) {
                            val alignment = when (slot) {
                                QuadCornerSlot.TOP_LEFT -> Alignment.TopStart
                                QuadCornerSlot.TOP_RIGHT -> Alignment.TopEnd
                                QuadCornerSlot.BOTTOM_LEFT -> Alignment.BottomStart
                                QuadCornerSlot.BOTTOM_RIGHT -> Alignment.BottomEnd
                            }
                            val cornerShape = when (slot) {
                                QuadCornerSlot.TOP_LEFT -> RoundedCornerShape(topStart = 22.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 20.dp)
                                QuadCornerSlot.TOP_RIGHT -> RoundedCornerShape(topStart = 12.dp, topEnd = 22.dp, bottomStart = 20.dp, bottomEnd = 12.dp)
                                QuadCornerSlot.BOTTOM_LEFT -> RoundedCornerShape(topStart = 12.dp, topEnd = 20.dp, bottomStart = 22.dp, bottomEnd = 12.dp)
                                QuadCornerSlot.BOTTOM_RIGHT -> RoundedCornerShape(topStart = 20.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 22.dp)
                            }
                            QuadCornerActionChip(
                                corner = corner,
                                shape = cornerShape,
                                bgColor = bgColor,
                                defaultBorder = themeBorder,
                                defaultText = themeText,
                                themeAccent = themeAccent,
                                useLiquidGlass = useLiquidGlass,
                                customization = customization,
                                isEditMode = isEditMode,
                                isSelected = isEditMode && selectedCornerSlot == slot,
                                compact = isCompactDpad,
                                scaleFactor = scaleFactor,
                                onClick = { onCornerTap(corner) },
                                modifier = Modifier
                                    .align(alignment)
                                    .padding(if (isCompactDpad) 3.dp else 6.dp)
                                    .testTag("quad_corner_${slot.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            DPadStyle.SQUIRCLE_TRACKPAD -> {
                val squircleShape = SquircleTileShape
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .dpadBodyModifier(squircleShape)
                        .then(
                            if (isEditMode) {
                                Modifier.clickable(onClick = onTap)
                            } else {
                                Modifier
                                    .pointerInput(Unit) {
                                        detectTapGestures { onCommand(RemoteCommand.OK, KeyAction.TAP) }
                                    }
                                    .pointerInput(Unit) {
                                        var totalX = 0f
                                        var totalY = 0f
                                        detectDragGestures(
                                            onDragStart = {
                                                totalX = 0f
                                                totalY = 0f
                                            },
                                            onDrag = { change, drag ->
                                                change.consume()
                                                totalX += drag.x
                                                totalY += drag.y
                                            },
                                            onDragEnd = {
                                                val threshold = 44f
                                                if (abs(totalX) > abs(totalY) && abs(totalX) > threshold) {
                                                    onCommand(if (totalX > 0f) RemoteCommand.RIGHT else RemoteCommand.LEFT, KeyAction.TAP)
                                                } else if (abs(totalY) > threshold) {
                                                    onCommand(if (totalY > 0f) RemoteCommand.DOWN else RemoteCommand.UP, KeyAction.TAP)
                                                }
                                            },
                                        )
                                    }
                            },
                        ),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val arcColor = themeAccent.copy(alpha = 0.25f)
                        val stroke = 2.dp.toPx()
                        val cornerLen = 18.dp.toPx()
                        val pad = 12.dp.toPx()
                        drawLine(arcColor, Offset(pad, pad), Offset(pad + cornerLen, pad), strokeWidth = stroke)
                        drawLine(arcColor, Offset(pad, pad), Offset(pad, pad + cornerLen), strokeWidth = stroke)
                        drawLine(arcColor, Offset(size.width - pad, pad), Offset(size.width - pad - cornerLen, pad), strokeWidth = stroke)
                        drawLine(arcColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + cornerLen), strokeWidth = stroke)
                        drawLine(arcColor, Offset(pad, size.height - pad), Offset(pad + cornerLen, size.height - pad), strokeWidth = stroke)
                        drawLine(arcColor, Offset(pad, size.height - pad), Offset(pad, size.height - pad - cornerLen), strokeWidth = stroke)
                        drawLine(arcColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - cornerLen, size.height - pad), strokeWidth = stroke)
                        drawLine(arcColor, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - cornerLen), strokeWidth = stroke)
                    }
                    CircularDPadCore(
                        okSize = (minSide * 0.34f).coerceIn(48.dp, 76.dp),
                        scaleFactor = scaleFactor,
                        themeText = themeText.copy(alpha = 0.78f),
                        themeAccent = themeAccent,
                        isEditMode = isEditMode,
                        vibrationEnabled = vibrationEnabled,
                        hapticIntensity = hapticIntensity,
                        onSelectTile = onTap,
                        onCommand = onCommand,
                    )
                }
            }

            DPadStyle.CROSS_PLUS -> {
                val crossSize = minSide
                val armThickness = (crossSize * 0.34f).coerceIn(52.dp, 86.dp)
                val armShape = RoundedCornerShape(customization.cornerRadiusDp.coerceIn(12, 30).dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(crossSize)
                        .then(if (isEditMode) Modifier.clickable(onClick = onTap) else Modifier),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = armThickness, height = crossSize)
                            .dpadBodyModifier(armShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = crossSize, height = armThickness)
                            .dpadBodyModifier(armShape),
                    )
                    CircularDPadCore(
                        okSize = (armThickness * 0.92f).coerceIn(48.dp, 76.dp),
                        scaleFactor = scaleFactor,
                        themeText = themeText,
                        themeAccent = themeAccent,
                        isEditMode = isEditMode,
                        vibrationEnabled = vibrationEnabled,
                        hapticIntensity = hapticIntensity,
                        onSelectTile = onTap,
                        onCommand = onCommand,
                    )
                }
            }

            DPadStyle.APPLE_TV_RING,
            DPadStyle.OCTAGON_PRO,
            DPadStyle.FLOATING_ARROWS,
            DPadStyle.SPLIT_PILLS,
            DPadStyle.JOYSTICK_PUCK,
            DPadStyle.RETRO_DISC -> {
                ExtendedDPadGeometry(
                    style = dPadStyle,
                    item = item,
                    uiStyle = uiStyle,
                    customization = customization,
                    minSide = minSide,
                    scaleFactor = scaleFactor,
                    themeText = themeText,
                    themeAccent = themeAccent,
                    isSelected = isSelected,
                    isEditMode = isEditMode,
                    vibrationEnabled = vibrationEnabled,
                    hapticIntensity = hapticIntensity,
                    onSelectTile = onTap,
                    onCommand = onCommand,
                    onMouseMove = onMouseMove,
                )
            }
        }
    }
}

@Composable
private fun CircularDPadCore(
    okSize: androidx.compose.ui.unit.Dp,
    themeText: Color,
    themeAccent: Color,
    isEditMode: Boolean,
    onSelectTile: () -> Unit,
    onCommand: (RemoteCommand, KeyAction) -> Unit,
    compact: Boolean = false,
    scaleFactor: Float = 1f,
    vibrationEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
) {
    val view = LocalView.current
    val colors = JaasTheme.colors
    val isLightGlass = !colors.isDark
    val arrowBoxSize = if (compact) 30.dp else (42f * scaleFactor).coerceIn(34f, 56f).dp
    val arrowIconSize = if (compact) 20.dp else (24f * scaleFactor).coerceIn(18f, 36f).dp
    val arrowPadding = if (compact) 2.dp else 4.dp
    val okFontSp = (if (compact) 11f else (14f * scaleFactor).coerceIn(11f, 20f)).sp
    val chevronTint = if (isLightGlass) colors.textSecondary else themeText
    fun fireArrow(cmd: RemoteCommand) {
        if (isEditMode) onSelectTile()
        else {
            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
            onCommand(cmd, KeyAction.TAP)
        }
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Recessed inner groove ring on Light 3D frosted D-Pad (accent-tinted via theme)
        if (isLightGlass) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val grooveRadius = size.minDimension * 0.30f
                val strokePx = 1.25.dp.toPx()
                drawCircle(
                    color = colors.dpadTick.copy(alpha = 0.85f),
                    radius = grooveRadius,
                    style = Stroke(width = strokePx),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = grooveRadius + strokePx,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = arrowPadding)
                .minimumInteractiveComponentSize()
                .size(arrowBoxSize)
                .clip(CircleShape)
                .clickable { fireArrow(RemoteCommand.UP) }
                .testTag("dpad_arrow_up"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Up", tint = chevronTint, modifier = Modifier.size(arrowIconSize))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = arrowPadding)
                .minimumInteractiveComponentSize()
                .size(arrowBoxSize)
                .clip(CircleShape)
                .clickable { fireArrow(RemoteCommand.DOWN) }
                .testTag("dpad_arrow_down"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Down", tint = chevronTint, modifier = Modifier.size(arrowIconSize))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = arrowPadding)
                .minimumInteractiveComponentSize()
                .size(arrowBoxSize)
                .clip(CircleShape)
                .clickable { fireArrow(RemoteCommand.LEFT) }
                .testTag("dpad_arrow_left"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Left", tint = chevronTint, modifier = Modifier.size(arrowIconSize))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = arrowPadding)
                .minimumInteractiveComponentSize()
                .size(arrowBoxSize)
                .clip(CircleShape)
                .clickable { fireArrow(RemoteCommand.RIGHT) }
                .testTag("dpad_arrow_right"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Right", tint = chevronTint, modifier = Modifier.size(arrowIconSize))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(okSize)
                .then(
                    if (isLightGlass) {
                        Modifier
                            .shadow(9.dp, CircleShape, ambientColor = colors.accent.copy(alpha = 0.24f), spotColor = colors.shadow)
                            .shadow(3.dp, CircleShape, ambientColor = Color(0x2A102620), spotColor = Color(0x2A102620))
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        colors.buttonElevated.copy(alpha = 0.74f),
                                        colors.okSurface.copy(alpha = 0.54f),
                                    ),
                                    center = Offset.Unspecified,
                                ),
                            )
                            .border(
                                1.35.dp,
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.98f),
                                        colors.accent.copy(alpha = 0.34f),
                                        Color.White.copy(alpha = 0.76f),
                                    ),
                                ),
                                CircleShape,
                            )
                    } else {
                        Modifier
                            .shadow(8.dp, CircleShape, ambientColor = themeAccent.copy(alpha = 0.30f), spotColor = Color(0x99000000))
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        themeAccent.copy(alpha = 0.32f),
                                        themeAccent.copy(alpha = 0.16f),
                                    ),
                                ),
                            )
                            .border(
                                1.25.dp,
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        themeAccent.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.35f),
                                    ),
                                ),
                                CircleShape,
                            )
                    },
                )
                .clickable {
                    if (isEditMode) onSelectTile()
                    else {
                        performJaasHaptic(view, vibrationEnabled, JaasHapticType.CONFIRM, hapticIntensity)
                        onCommand(RemoteCommand.OK, KeyAction.TAP)
                    }
                }
                .testTag("dpad_center_ok"),
        ) {
            if (isLightGlass) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.84f),
                        startAngle = 210f,
                        sweepAngle = 120f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.14f, size.height * 0.10f),
                        size = Size(size.width * 0.72f, size.height * 0.42f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            Text(
                text = "OK",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = okFontSp),
                fontWeight = FontWeight.Bold,
                color = if (isLightGlass) colors.accent else themeText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuadCornerActionChip(
    corner: QuadCornerButton,
    shape: Shape,
    bgColor: Color,
    defaultBorder: Color,
    defaultText: Color,
    themeAccent: Color,
    useLiquidGlass: Boolean,
    customization: RemoteCustomizationConfig,
    isEditMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    scaleFactor: Float = 1f,
) {
    val tint = corner.accentColorHex?.let { parseAccentColor(it) } ?: defaultText
    val border = if (isSelected) themeAccent else defaultBorder
    val chipAlpha = if (corner.isVisible) 1f else 0.36f
    val chipVisualSize = if (compact) 34.dp else (44f * scaleFactor).coerceIn(36f, 56f).dp
    val cornerIconSize = if (compact) 16.dp else (20f * scaleFactor).coerceIn(16f, 30f).dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(chipVisualSize)
            .alpha(chipAlpha)
            .then(
                if (useLiquidGlass) {
                    Modifier.iosLiquidGlassSurface(
                        shape = shape,
                        transparency = customization.buttonTransparency,
                        glassBlurDp = customization.glassBlurDp,
                        glowIntensity = customization.glowIntensity,
                        borderOverride = if (isSelected) themeAccent else null,
                        accentColor = corner.accentColorHex?.let { parseAccentColor(it) } ?: themeAccent,
                        borderWidth = if (isSelected) 2.dp else 1.dp,
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(bgColor)
                        .border(if (isSelected) 2.dp else 1.dp, border, shape)
                },
            )
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = if (!corner.isVisible && isEditMode) Icons.Rounded.VisibilityOff else canvasIconForKey(corner.iconKey),
            contentDescription = corner.label,
            tint = if (isSelected) themeAccent else tint,
            modifier = Modifier.size(cornerIconSize),
        )
    }
}
