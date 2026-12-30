package com.example.jaasremote.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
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
import com.example.jaasremote.domain.model.BarShapeOption
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.DEFAULT_EDIT_INSPECTOR_SPLIT
import com.example.jaasremote.domain.model.EditorPanelDockPosition
import com.example.jaasremote.domain.model.FreeAlignGuides
import com.example.jaasremote.domain.model.clampEditInspectorSplitFraction
import com.example.jaasremote.domain.model.resolveEditInspectorVertical
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.JoystickMode
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ModeBarSize
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.ModeTabDisplayStyle
import com.example.jaasremote.domain.model.QuadCornerButton
import com.example.jaasremote.domain.model.QuadCornerCodec
import com.example.jaasremote.domain.model.QuadCornerSlot
import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteButtonSizePreset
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
import com.example.jaasremote.domain.model.ThemeCategory
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TransportBarSize
import androidx.compose.material.icons.automirrored.rounded.Input
import com.example.jaasremote.domain.model.TvAppIconResolver
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.domain.model.VolumeControlStyle
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.blendLightGlass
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
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    vibrationEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val view = LocalView.current
    var menuExpanded by remember { mutableStateOf(false) }

    val isDark = colors.isDark
    val pillFill = if (isDark) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.78f)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.28f) else colors.accent.copy(alpha = 0.28f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
            .testTag("freeform_edit_toolbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left frosted "Panel" pill (opens Look / Snap / Reset menu)
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .jaasSpringPress()
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(pillFill)
                    .border(1.dp, pillBorder, RoundedCornerShape(20.dp))
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("freeform_more_menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Dashboard,
                    contentDescription = "Panel options",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Panel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Add Control") },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onAdd()
                    },
                )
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

        // Center compact Undo / Redo icon buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = {
                    performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                    onUndo()
                },
                enabled = canUndo,
                modifier = Modifier
                    .jaasSpringPress(enabled = canUndo, scaleDown = 0.90f)
                    .alpha(if (canUndo) 1f else 0.35f)
                    .testTag("freeform_undo_button"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(1.dp, pillBorder, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo layout edit",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                    onRedo()
                },
                enabled = canRedo,
                modifier = Modifier
                    .jaasSpringPress(enabled = canRedo, scaleDown = 0.90f)
                    .alpha(if (canRedo) 1f else 0.35f)
                    .testTag("freeform_redo_button"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(pillFill)
                        .border(1.dp, pillBorder, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo layout edit",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Right crisp "Done" pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .jaasSpringPress()
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (isDark) Color.White.copy(alpha = 0.92f) else colors.accent)
                .clickable(onClick = onDone)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("freeform_done_button"),
        ) {
            Text(
                text = "Done",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isDark) Color(0xFF14181F) else colors.onAccent,
            )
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

internal fun resolveTileShape(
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
    topBarsContent: (@Composable () -> Unit)? = null,
    activeTransport: RemoteTransport = RemoteTransport.BLUETOOTH,
    activeMode: RemoteMode = RemoteMode.REMOTE,
    connectionState: ConnectionState = ConnectionState.Disconnected,
    bluetoothState: BluetoothHidState = BluetoothHidState(),
    hasSavedDevice: Boolean = false,
    isWifiOnline: Boolean = true,
    onSplitBarAction: (String) -> Unit = {},
    editorPanelDockPosition: EditorPanelDockPosition = EditorPanelDockPosition.BOTTOM,
    onEditorPanelDockPositionChange: (EditorPanelDockPosition) -> Unit = {},
    editInspectorSplitFraction: Float = DEFAULT_EDIT_INSPECTOR_SPLIT,
    onEditInspectorSplitFractionChange: (Float) -> Unit = {},
    editInspectorOnStart: Boolean = false,
    onEditInspectorOnStartChange: (Boolean) -> Unit = {},
    editInspectorVerticalMode: Boolean? = null,
    onEditInspectorVerticalModeChange: (Boolean?) -> Unit = {},
    canvasLayoutMode: CanvasLayoutMode = CanvasLayoutMode.GRID,
    onCanvasLayoutModeChange: (CanvasLayoutMode) -> Unit = {},
    vibrationEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    onMouseMove: (Int, Int) -> Unit = { _, _ -> },
    onEnterEditMode: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onLiveItemsChange: (List<RemoteCanvasItem>) -> Unit = onItemsChange,
    onResizeStart: () -> Unit = {},
    onResizeEnd: () -> Unit = {},
    onResizeCancel: () -> Unit = {},
    hiddenItemIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val view = LocalView.current
    val density = LocalDensity.current
    val baseSafeItems = remember(items) { RemoteGridEngine.resolveNonOverlapping(items) }
    val safeItems = remember(baseSafeItems, dPadStyle, quadCornerButtons) {
        RemoteGridEngine.adjustBottomControlsForDPadStyle(baseSafeItems, dPadStyle, quadCornerButtons)
    }
    val rawVisibleItems = remember(safeItems, customization) {
        RemoteGridEngine.applyCustomizationVisibility(safeItems, customization)
    }
    val visibleItems = remember(rawVisibleItems, hiddenItemIds, isEditMode, canvasLayoutMode) {
        if (canvasLayoutMode != CanvasLayoutMode.GRID) {
            rawVisibleItems
        } else {
            val filtered = if (!isEditMode && hiddenItemIds.isNotEmpty()) {
                rawVisibleItems.filterNot { it.id in hiddenItemIds }
            } else {
                rawVisibleItems
            }
            RemoteGridEngine.compactEmptyRows(filtered)
        }
    }
    val normalizedCorners = remember(quadCornerButtons) { QuadCornerCodec.normalize(quadCornerButtons) }
    var selectedId by remember(isEditMode) { mutableStateOf<String?>(null) }
    var selectedCornerSlot by remember(isEditMode) { mutableStateOf<QuadCornerSlot?>(null) }
    var swapModeForId by remember { mutableStateOf<String?>(null) }
    var swapCornerSlot by remember { mutableStateOf<QuadCornerSlot?>(null) }
    var activeTab by remember(isEditMode) {
        mutableStateOf<EditBottomTab?>(if (isEditMode) EditBottomTab.MOVE else null)
    }
    var lastActiveTab by remember(isEditMode) { mutableStateOf(EditBottomTab.MOVE) }
    var isInspectorCollapsed by remember(isEditMode) { mutableStateOf(false) }
    var isDraggingSplit by remember { mutableStateOf(false) }
    var liveSplitFraction by remember {
        mutableFloatStateOf(clampEditInspectorSplitFraction(editInspectorSplitFraction))
    }
    LaunchedEffect(editInspectorSplitFraction, isDraggingSplit) {
        if (!isDraggingSplit) {
            liveSplitFraction = clampEditInspectorSplitFraction(editInspectorSplitFraction)
        }
    }
    fun openInspectorTab(tab: EditBottomTab) {
        activeTab = tab
        lastActiveTab = tab
        isInspectorCollapsed = false
    }
    var pendingAutoFit by remember(isEditMode) { mutableStateOf<PendingAutoFit?>(null) }
    var focusedBarTarget by remember(isEditMode) { mutableStateOf<String?>(null) }
    var activeResizeLabel by remember { mutableStateOf<String?>(null) }
    var autoMatchSizeEnabled by remember { mutableStateOf(true) }
    var canvasLayoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var showInlineAddSheet by remember(isEditMode) { mutableStateOf(false) }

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
            openInspectorTab(EditBottomTab.LOOK)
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
    var topBarsHeightPx by remember { mutableIntStateOf(0) }
    val lastFitScaleRef = remember { FloatArray(1) { 1f } }
    val animatedSplitFraction by animateFloatAsState(
        targetValue = clampEditInspectorSplitFraction(liveSplitFraction),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "split_inspector_fraction",
    )
    val effectiveSplitFraction = if (isDraggingSplit) {
        clampEditInspectorSplitFraction(liveSplitFraction)
    } else {
        animatedSplitFraction
    }
    val effectiveInspectorStart = editInspectorOnStart

    // Scroll any tapped button cleanly inside the unobstructed split Canvas pane
    LaunchedEffect(
        isEditMode,
        selectedId,
        viewportHeightPx,
        topBarsHeightPx,
        rowOffsetsDp,
        rowHeightsDp,
        isFreeCanvas,
    ) {
        if (!isEditMode || selectedId == null || viewportHeightPx <= 0) return@LaunchedEffect
        val item = renderItems.firstOrNull { it.id == selectedId && !it.isHidden } ?: return@LaunchedEffect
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
        val topOffsetPx = if (topBarsContent != null) topBarsHeightPx.toFloat() else 0f
        val activeScale = if (isEditMode) lastFitScaleRef[0].coerceIn(0.45f, 1f) else 1f
        val topPadPx = if (isEditMode) with(density) { 8.dp.toPx() } else 0f
        val itemTopPx = topPadPx + (topOffsetPx + with(density) { itemTopDp.dp.toPx() }) * activeScale
        val itemBottomPx = topPadPx + (topOffsetPx + with(density) { itemBottomDp.dp.toPx() }) * activeScale
        val marginPx = with(density) { 16.dp.toPx() }
        val visibleTopPx = marginPx
        val visibleBottomPx = (viewportHeightPx - marginPx).coerceAtLeast(marginPx)
        when {
            itemTopPx - canvasScrollState.value < visibleTopPx -> {
                canvasScrollState.animateScrollTo((itemTopPx - visibleTopPx).roundToInt().coerceAtLeast(0))
            }
            itemBottomPx - canvasScrollState.value > visibleBottomPx -> {
                canvasScrollState.animateScrollTo((itemBottomPx - visibleBottomPx).roundToInt().coerceAtLeast(0))
            }
        }
    }

    val canvasPane: @Composable (Modifier) -> Unit = { paneModifier ->
        val remoteBodyContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (topBarsContent != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { topBarsHeightPx = it.height },
                    ) {
                        topBarsContent()
                        Spacer(Modifier.height(gapDp))
                    }
                }
                BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeightDp)
                    .onGloballyPositioned { canvasLayoutCoords = it }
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

                // Dashed 1.dp magnetic alignment & neighbor size-match guides when dragging in Free Canvas mode
                if (isEditMode && isFreeCanvas && draggingId != null) {
                    val vGuideDp = activeAlignGuides.verticalGuideXdp
                    val hGuideDp = activeAlignGuides.horizontalGuideYdp
                    val matchedNeighborId = activeAlignGuides.matchedNeighborId
                    val matchedLabel = activeAlignGuides.sizeMatchLabel
                    if (vGuideDp != null || hGuideDp != null || matchedNeighborId != null) {
                        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
                        val matchedNeighbor = if (matchedNeighborId != null) {
                            freeSeededVisibleItems.firstOrNull { it.id == matchedNeighborId }
                        } else null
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
                            if (matchedNeighbor != null) {
                                val nx = (matchedNeighbor.freeXdp ?: 0f).dp.toPx()
                                val ny = (matchedNeighbor.freeYdp ?: 0f).dp.toPx()
                                val nw = (matchedNeighbor.freeWidthDp ?: 0f).dp.toPx()
                                val nh = (matchedNeighbor.freeHeightDp ?: matchedNeighbor.heightDp).dp.toPx()
                                if (nw > 1f && nh > 1f) {
                                    drawRoundRect(
                                        color = themeAccent.copy(alpha = 0.90f),
                                        topLeft = Offset(nx - 2.dp.toPx(), ny - 2.dp.toPx()),
                                        size = Size(nw + 4.dp.toPx(), nh + 4.dp.toPx()),
                                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = dashEffect),
                                    )
                                }
                            }
                        }
                        if (matchedNeighbor != null && matchedLabel != null) {
                            val nxDp = (matchedNeighbor.freeXdp ?: 0f)
                            val nyDp = ((matchedNeighbor.freeYdp ?: 0f) - 22f).coerceAtLeast(0f)
                            Box(
                                modifier = Modifier
                                    .zIndex(15f)
                                    .offset(x = nxDp.dp, y = nyDp.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface.copy(alpha = 0.94f))
                                    .border(1.dp, themeAccent.copy(alpha = 0.70f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = matchedLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = themeAccent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // One UI 8.5 subtle dot grid at snap intersections (shown ONLY while in Edit Mode)
                if (isEditMode) {
                    val dotColor = if (colors.isDark) Color.White.copy(alpha = 0.35f) else themeAccent.copy(alpha = 0.35f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dotRadius = 1.dp.toPx() // 2.dp diameter
                        if (isFreeCanvas) {
                            val stepPx = 28.dp.toPx()
                            var y = stepPx / 2f
                            while (y < size.height) {
                                var x = stepPx / 2f
                                while (x < size.width) {
                                    drawCircle(
                                        color = dotColor,
                                        radius = dotRadius,
                                        center = Offset(x, y),
                                    )
                                    x += stepPx
                                }
                                y += stepPx
                            }
                        } else {
                            for (r in 0..totalRows) {
                                val y = if (r < totalRows) {
                                    rowOffsetsPx.getOrElse(r) { 0f }
                                } else {
                                    val lastY = rowOffsetsPx.getOrElse(totalRows - 1) { 0f }
                                    val lastH = rowHeightsPx.getOrElse(totalRows - 1) { with(density) { RemoteGridEngine.BASE_ROW_DP.dp.toPx() } }
                                    lastY + lastH
                                }
                                for (mainCol in 0..4) {
                                    val x = (mainCol * 3 * subColUnitPx - if (mainCol in 1..3) gapPx / 2f else 0f)
                                        .coerceIn(dotRadius, (size.width - dotRadius).coerceAtLeast(dotRadius))
                                    drawCircle(
                                        color = dotColor,
                                        radius = dotRadius,
                                        center = Offset(x, y),
                                    )
                                }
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
                                lastActiveTab = EditBottomTab.LOOK
                                isInspectorCollapsed = false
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
                                lastActiveTab = EditBottomTab.LOOK
                                isInspectorCollapsed = false
                            },
                            Modifier.fillMaxWidth(),
                        )
                    }
                }

                val latestSafeItems by rememberUpdatedState(safeItems)
                val latestOnItemsChange by rememberUpdatedState(onItemsChange)
                val latestOnLiveItemsChange by rememberUpdatedState(onLiveItemsChange)
                val latestOnResizeStart by rememberUpdatedState(onResizeStart)
                val latestOnResizeEnd by rememberUpdatedState(onResizeEnd)
                val latestOnResizeCancel by rememberUpdatedState(onResizeCancel)
                val latestAutoMatchSize by rememberUpdatedState(autoMatchSizeEnabled)
                val latestCanvasCoords by rememberUpdatedState(canvasLayoutCoords)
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

                    val isMultiRowVerticalSlider = item.rowSpan > 1 && (
                        item.action == RemoteGridEngine.NAV_VOL_ROCKER_VERT ||
                            item.action == RemoteGridEngine.NAV_CH_ROCKER_VERT ||
                            item.orientation == RemoteButtonOrientation.VERTICAL
                        )
                    val desiredHPx = with(density) {
                        val rawH = if (RemoteGridEngine.isDpadOrPad(item)) {
                            (item.heightDp * item.overallScale * customization.dpadScale.coerceIn(0.80f, 1.20f)).coerceIn(
                                RemoteGridEngine.MIN_DPAD_HEIGHT_DP * 0.80f,
                                RemoteGridEngine.MAX_DPAD_HEIGHT_DP * 1.20f,
                            )
                        } else {
                            val baseMin = if (item.orientation == RemoteButtonOrientation.VERTICAL) 96f else RemoteGridEngine.MIN_BUTTON_HEIGHT_DP
                            (item.heightDp * item.overallScale * customization.buttonSizeScale.coerceIn(0.80f, 1.30f)).coerceIn(
                                baseMin,
                                RemoteGridEngine.MAX_BUTTON_HEIGHT_DP * 1.30f,
                            )
                        }
                        rawH.dp.toPx()
                    }
                    // Render width fills the exact logical colSpan slot edge-to-edge (no phantom dead gap)
                    val rawWPx = slotWPx.coerceAtLeast(with(density) { 28.dp.toPx() })
                    val maxVerticalSliderHPx = with(density) { (RemoteGridEngine.MAX_DPAD_HEIGHT_DP * 1.20f).dp.toPx() }
                    val finalHPx = if (isMultiRowVerticalSlider) {
                        maxOf(desiredHPx, slotHPx).coerceAtMost(maxVerticalSliderHPx)
                    } else {
                        desiredHPx
                    }.coerceAtLeast(with(density) { 36.dp.toPx() })

                    // Allow CIRCLE, PILL, and split top-bar buttons to stretch freely into ovals/capsules
                    // horizontally and vertically instead of forcing a 1:1 square bounding box.
                    val isOvalNarrow = item.shape == RemoteCanvasShape.OVAL &&
                        !RemoteGridEngine.isSplitBarAction(item.action) &&
                        abs(rawWPx - finalHPx) < with(density) { 10.dp.toPx() }
                    val gridRenderWPx = rawWPx
                    val gridRenderHPx = if (isOvalNarrow) {
                        (finalHPx * 0.78f).coerceAtLeast(with(density) { RemoteGridEngine.MIN_BUTTON_HEIGHT_DP.dp.toPx() })
                    } else {
                        finalHPx
                    }

                    val gridBaseXPx = (slotXPx + (slotWPx - gridRenderWPx) / 2f)
                        .coerceIn(0f, (totalWidthPx - gridRenderWPx).coerceAtLeast(0f))
                    val safeSlotHPx = maxOf(slotHPx, gridRenderHPx)
                    val gridBaseYPx = (slotYPx + (safeSlotHPx - gridRenderHPx) / 2f).coerceAtLeast(0f)

                    val squareLocked = RemoteGridEngine.isSquareLocked(item)
                    val dpadOrPad = RemoteGridEngine.isDpadOrPad(item)
                    val touchpadLike = item.action == RemoteGridEngine.NAV_TOUCHPAD
                    val freeMinW = when {
                        dpadOrPad -> RemoteGridEngine.FREE_MIN_DPAD_SIZE_DP
                        touchpadLike -> RemoteGridEngine.FREE_MIN_TOUCHPAD_WIDTH_DP
                        else -> RemoteGridEngine.FREE_MIN_BUTTON_WIDTH_DP
                    }
                    val freeMaxW = if (dpadOrPad || touchpadLike) {
                        totalWidthDp
                    } else {
                        minOf(totalWidthDp, RemoteGridEngine.FREE_MAX_BUTTON_WIDTH_DP).coerceAtLeast(freeMinW)
                    }
                    val freeMinH = when {
                        dpadOrPad -> RemoteGridEngine.FREE_MIN_DPAD_SIZE_DP
                        touchpadLike -> RemoteGridEngine.FREE_MIN_TOUCHPAD_HEIGHT_DP
                        else -> RemoteGridEngine.FREE_MIN_BUTTON_HEIGHT_DP
                    }
                    val freeMaxH = when {
                        dpadOrPad -> RemoteGridEngine.FREE_MAX_DPAD_SIZE_DP
                        touchpadLike -> 300f
                        else -> RemoteGridEngine.FREE_MAX_BUTTON_HEIGHT_DP
                    }
                    val rawFreeW = (item.freeWidthDp ?: with(density) { gridRenderWPx.toDp().value })
                        .coerceIn(freeMinW, freeMaxW)
                    val rawFreeH = (item.freeHeightDp ?: with(density) { gridRenderHPx.toDp().value })
                        .coerceIn(freeMinH, freeMaxH)
                    val freeWDp = if (squareLocked) minOf(rawFreeW, rawFreeH).coerceIn(freeMinW, freeMaxW) else rawFreeW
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
                            var lastMatchedNeighborId: String? = null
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
                                    lastMatchedNeighborId = null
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
                                        autoMatchSize = latestAutoMatchSize,
                                    )
                                    snappedXDp = snap.snappedXdp
                                    snappedYDp = snap.snappedYdp.coerceIn(0f, maxYDp)
                                    lastMatchedNeighborId = snap.guides.matchedNeighborId
                                    liveDx = with(density) { snappedXDp.dp.toPx() } - baseXPx
                                    liveDy = with(density) { snappedYDp.dp.toPx() } - baseYPx
                                    activeAlignGuides = snap.guides
                                },
                                onDragEnd = {
                                    val finalXDp = snappedXDp
                                    val finalYDp = snappedYDp
                                    val matchId = lastMatchedNeighborId
                                    draggingId = null
                                    activeAlignGuides = FreeAlignGuides()
                                    liveDx = 0f
                                    liveDy = 0f
                                    rawLiveDx = 0f
                                    rawLiveDy = 0f
                                    lastMatchedNeighborId = null
                                    val moved = RemoteGridEngine.moveFreeItem(
                                        items = latestFreeSeededAll,
                                        itemId = item.id,
                                        newXdp = finalXDp,
                                        newYdp = finalYDp,
                                        canvasWidthDp = totalWidthDp,
                                    )
                                    val finalItems = if (latestAutoMatchSize && matchId != null) {
                                        RemoteGridEngine.applyNeighborSizeAndShapeMatch(
                                            items = moved,
                                            targetId = item.id,
                                            neighborId = matchId,
                                            isFreeCanvas = true,
                                            canvasWidthDp = totalWidthDp,
                                        )
                                    } else {
                                        moved
                                    }
                                    latestOnItemsChange(finalItems)
                                },
                                onDragCancel = {
                                    draggingId = null
                                    activeAlignGuides = FreeAlignGuides()
                                    liveDx = 0f
                                    liveDy = 0f
                                    rawLiveDx = 0f
                                    rawLiveDy = 0f
                                    lastMatchedNeighborId = null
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
                                    val maxStartRow = if (isMultiRowBlock) (totalRows - 1).coerceAtLeast(0) else (totalRows - item.rowSpan).coerceAtLeast(0)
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
                                        val nextList = if (latestAutoMatchSize && RemoteGridEngine.isRegularButton(item)) {
                                            val neighbor = RemoteGridEngine.findNearestRowNeighborGrid(finalPlan.resolvedItems, item.id)
                                            if (neighbor != null && RemoteGridEngine.isRegularButton(neighbor)) {
                                                RemoteGridEngine.applyNeighborSizeAndShapeMatch(
                                                    items = finalPlan.resolvedItems,
                                                    targetId = item.id,
                                                    neighborId = neighbor.id,
                                                    isFreeCanvas = false,
                                                )
                                            } else finalPlan.resolvedItems
                                        } else finalPlan.resolvedItems
                                        onItemsChange(nextList)
                                    } else if (tRow >= 0 && tCol >= 0) {
                                        pendingAutoFit = null
                                        val movedList = RemoteGridEngine.moveOrInsert(
                                            items = safeItems,
                                            itemId = item.id,
                                            targetRow = tRow,
                                            targetCol = tCol,
                                            pointerCenterCol = tCenterCol,
                                        )
                                        val nextList = if (movedList != safeItems && latestAutoMatchSize && RemoteGridEngine.isRegularButton(item)) {
                                            val neighbor = RemoteGridEngine.findNearestRowNeighborGrid(movedList, item.id)
                                            if (neighbor != null && RemoteGridEngine.isRegularButton(neighbor)) {
                                                RemoteGridEngine.applyNeighborSizeAndShapeMatch(
                                                    items = movedList,
                                                    targetId = item.id,
                                                    neighborId = neighbor.id,
                                                    isFreeCanvas = false,
                                                )
                                            } else movedList
                                        } else movedList
                                        onItemsChange(nextList)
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

                    val dragScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.05f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "tile_lift_scale_${item.id}",
                    )
                    val itemExactShape = resolveTileShape(item, customization)
                    Box(
                        modifier = Modifier
                            .zIndex(if (isDragging) 14f else if (isSelected) 6f else 0f)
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
                                if (isDragging) {
                                    Modifier.shadow(
                                        elevation = 16.dp,
                                        shape = itemExactShape,
                                        ambientColor = colors.accent.copy(alpha = 0.40f),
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
                            installedApps = installedApps,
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
                                    openInspectorTab(EditBottomTab.STYLE)
                                } else {
                                    onExecuteAction(corner.action, corner.label)
                                }
                            },
                            onCommand = onCommand,
                        )

                        // One UI 8.5 red "−" circular remove badge anchored tightly to the tile/D-Pad rim
                        if (isEditMode && !isDragging) {
                            val isSquareCenteredDpad = RemoteGridEngine.isSquareLocked(item) &&
                                dPadStyle != DPadStyle.QUAD_CORNER &&
                                dPadStyle != DPadStyle.SQUIRCLE_TRACKPAD
                            val isCircularDpadStyle = isSquareCenteredDpad &&
                                dPadStyle != DPadStyle.OCTAGON_PRO &&
                                dPadStyle != DPadStyle.CROSS_PLUS
                            val touchHalfPx = with(density) { 24.dp.toPx() }
                            val (targetCenterXPx, targetCenterYPx) = when {
                                isCircularDpadStyle -> {
                                    val frameSidePx = minOf(renderWPx, renderHPx)
                                    val padXPx = (renderWPx - frameSidePx) / 2f
                                    val padYPx = (renderHPx - frameSidePx) / 2f
                                    val rimInsetPx = frameSidePx * 0.1464f
                                    (padXPx + rimInsetPx) to (padYPx + rimInsetPx)
                                }
                                isSquareCenteredDpad -> {
                                    val frameSidePx = minOf(renderWPx, renderHPx)
                                    val padXPx = (renderWPx - frameSidePx) / 2f
                                    val padYPx = (renderHPx - frameSidePx) / 2f
                                    val rimInsetPx = frameSidePx * 0.08f
                                    (padXPx + rimInsetPx) to (padYPx + rimInsetPx)
                                }
                                item.shape == RemoteCanvasShape.CIRCLE -> {
                                    val frameSidePx = minOf(renderWPx, renderHPx)
                                    val padXPx = (renderWPx - frameSidePx) / 2f
                                    val padYPx = (renderHPx - frameSidePx) / 2f
                                    val rimInsetPx = frameSidePx * 0.12f
                                    (padXPx + rimInsetPx) to (padYPx + rimInsetPx)
                                }
                                else -> {
                                    val cornerPx = with(density) { 6.dp.toPx() }
                                    cornerPx to cornerPx
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        IntOffset(
                                            x = (targetCenterXPx - touchHalfPx).roundToInt(),
                                            y = (targetCenterYPx - touchHalfPx).roundToInt(),
                                        )
                                    }
                                    .zIndex(15f)
                                    .size(48.dp)
                                    .clickable(
                                        interactionSource = null,
                                        indication = null,
                                    ) {
                                        onItemsChange(safeItems.map { if (it.id == item.id) it.copy(isHidden = true) else it })
                                        if (selectedId == item.id) selectedId = null
                                    }
                                    .testTag("remove_badge_${item.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .shadow(4.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.35f))
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                        .border(1.5.dp, Color.White, CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Remove ${item.label}",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }

                        // Single sleek One UI 8.5 bottom-right corner resize arc (↘), locking 1:1 for square controls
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

                                // Single bottom-right corner arc resize handle (↘)
                                // Measures pointer delta in unscaled canvas space so resizing the parent box
                                // or running inside ScaledRemotePreview never causes runaway feedback drift.
                                var handleLayoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 12.dp - cornerInsetDp, y = 12.dp - cornerInsetDp)
                                        .zIndex(13f)
                                        .size(32.dp)
                                        .onGloballyPositioned { handleLayoutCoords = it }
                                        .pointerInput(item.id, subColUnitPx, density, isFreeCanvas, totalWidthDp, squareLocked) {
                                            var startWidthPx = 0f
                                            var startWidthDp = freeWDp
                                            var startHDp = if (isFreeCanvas) freeHDp else item.heightDp
                                            var startCanvasPos: Offset? = null
                                            var fallbackAccumDx = 0f
                                            var fallbackAccumDy = 0f
                                            var startItemsSnapshot: List<RemoteCanvasItem> = emptyList()
                                            detectDragGestures(
                                                onDragStart = { startOffset ->
                                                    fallbackAccumDx = 0f
                                                    fallbackAccumDy = 0f
                                                    val cCoords = latestCanvasCoords
                                                    val hCoords = handleLayoutCoords
                                                    startCanvasPos = if (cCoords != null && hCoords != null && cCoords.isAttached && hCoords.isAttached) {
                                                        cCoords.localPositionOf(hCoords, startOffset)
                                                    } else {
                                                        null
                                                    }
                                                    latestOnResizeStart()
                                                    if (isFreeCanvas) {
                                                        startItemsSnapshot = latestFreeSeededAll
                                                        val cur = startItemsSnapshot.firstOrNull { it.id == item.id } ?: item
                                                        startWidthDp = cur.freeWidthDp ?: freeWDp
                                                        startHDp = cur.freeHeightDp ?: freeHDp
                                                        activeResizeLabel = "${startWidthDp.roundToInt()} × ${startHDp.roundToInt()} dp"
                                                    } else {
                                                        startItemsSnapshot = latestSafeItems
                                                        val cur = startItemsSnapshot.firstOrNull { it.id == item.id } ?: item
                                                        startWidthPx = cur.colSpan * subColUnitPx - gapPx
                                                        startHDp = cur.heightDp
                                                        activeResizeLabel = "${cur.colSpan}/12 · ${startHDp.roundToInt()}dp"
                                                    }
                                                },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    val cCoords = latestCanvasCoords
                                                    val hCoords = handleLayoutCoords
                                                    val anchor = startCanvasPos
                                                    val totalDx: Float
                                                    val totalDy: Float
                                                    if (anchor != null && cCoords != null && hCoords != null && cCoords.isAttached && hCoords.isAttached) {
                                                        val curCanvasPos = cCoords.localPositionOf(hCoords, change.position)
                                                        totalDx = curCanvasPos.x - anchor.x
                                                        totalDy = curCanvasPos.y - anchor.y
                                                    } else {
                                                        fallbackAccumDx += drag.x
                                                        fallbackAccumDy += drag.y
                                                        totalDx = fallbackAccumDx
                                                        totalDy = fallbackAccumDy
                                                    }
                                                    val deltaDp = totalDy / density.density
                                                    val baseList = startItemsSnapshot.ifEmpty {
                                                        if (isFreeCanvas) latestFreeSeededAll else latestSafeItems
                                                    }
                                                    if (isFreeCanvas) {
                                                        val deltaWDp = totalDx / density.density
                                                        val isRegularFree = RemoteGridEngine.isRegularButton(item)
                                                        val isVolFree = RemoteGridEngine.isVolumeOrChannelControl(item)
                                                        val targetW = if (squareLocked) {
                                                            maxOf(startWidthDp + deltaWDp, startHDp + deltaDp)
                                                        } else {
                                                            startWidthDp + deltaWDp
                                                        }.coerceIn(
                                                            if (dpadLike) 168f else 68f,
                                                            totalWidthDp,
                                                        )
                                                        val targetH = when {
                                                            squareLocked -> targetW.coerceIn(168f, 224f)
                                                            isRegularFree -> RemoteGridEngine.BASE_ROW_DP
                                                            isVolFree -> listOf(52f, 112f, 156f)
                                                                .minByOrNull { abs(it - (startHDp + deltaDp)) } ?: 112f
                                                            else -> listOf(168f, 196f, 224f)
                                                                .minByOrNull { abs(it - (startHDp + deltaDp)) } ?: 216f
                                                        }
                                                        val updated = RemoteGridEngine.resizeFreeItem(
                                                            items = baseList,
                                                            itemId = item.id,
                                                            newWidthDp = targetW,
                                                            newHeightDp = targetH,
                                                            canvasWidthDp = totalWidthDp,
                                                        )
                                                        val resized = updated.firstOrNull { it.id == item.id }
                                                        if (resized != null) {
                                                            activeResizeLabel = "${(resized.freeWidthDp ?: startWidthDp).roundToInt()} × ${(resized.freeHeightDp ?: startHDp).roundToInt()} dp"
                                                        }
                                                        latestOnLiveItemsChange(updated)
                                                    } else {
                                                        val rawColSpan = ((startWidthPx + totalDx + gapPx) / subColUnitPx)
                                                            .roundToInt()
                                                            .coerceIn(RemoteGridEngine.MIN_COL_SPAN, RemoteGridEngine.GRID_COLUMNS)
                                                        val rawH = (startHDp + deltaDp).roundToInt().toFloat()
                                                        val snapped = RemoteGridEngine.snapCornerResizeGrid(
                                                            items = baseList,
                                                            itemId = item.id,
                                                            rawColSpan = rawColSpan,
                                                            rawHeightDp = rawH,
                                                        )
                                                        val resized = snapped.firstOrNull { it.id == item.id }
                                                        if (resized != null) {
                                                            val presetName = RemoteGridEngine.activeSizePreset(resized).label
                                                            activeResizeLabel = "$presetName · ${resized.colSpan}/12 · ${resized.heightDp.roundToInt()}dp"
                                                        }
                                                        latestOnLiveItemsChange(snapped)
                                                    }
                                                },
                                                onDragEnd = {
                                                    startCanvasPos = null
                                                    startItemsSnapshot = emptyList()
                                                    activeResizeLabel = null
                                                    latestOnResizeEnd()
                                                },
                                                onDragCancel = {
                                                    startCanvasPos = null
                                                    startItemsSnapshot = emptyList()
                                                    activeResizeLabel = null
                                                    latestOnResizeCancel()
                                                },
                                            )
                                        }
                                        .testTag("resize_handle_corner_${item.id}"),
                                ) {
                                    Canvas(modifier = Modifier.size(20.dp)) {
                                        drawArc(
                                            color = if (colors.isDark) Color.White else themeAccent,
                                            startAngle = 10f,
                                            sweepAngle = 70f,
                                            useCenter = false,
                                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                                            size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                        )
                                    }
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
                        openInspectorTab(EditBottomTab.LOOK)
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
                        openInspectorTab(EditBottomTab.LOOK)
                    },
                    Modifier.fillMaxWidth(),
                )
            }

            if (isEditMode) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    val isDarkEdit = colors.isDark
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .jaasSpringPress()
                            .heightIn(min = 42.dp)
                            .shadow(6.dp, RoundedCornerShape(22.dp), spotColor = Color.Black.copy(alpha = 0.25f))
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (isDarkEdit) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.84f))
                            .border(
                                1.dp,
                                if (isDarkEdit) Color.White.copy(alpha = 0.32f) else colors.accent.copy(alpha = 0.32f),
                                RoundedCornerShape(22.dp),
                            )
                            .clickable { showInlineAddSheet = true }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("freeform_add_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add a control",
                            tint = if (isDarkEdit) Color.White else colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Add a control",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkEdit) Color.White else colors.textPrimary,
                        )
                    }
                }
            }

            if (!isEditMode) {
                Spacer(Modifier.height(16.dp))
            }
        }
        }

        if (isEditMode) {
            BoxWithConstraints(
                modifier = paneModifier
                    .onSizeChanged { viewportHeightPx = it.height },
            ) {
                val verticalPadPx = with(density) { 16.dp.toPx() }
                val availHeightPx = (with(density) { maxHeight.toPx() } - verticalPadPx).coerceAtLeast(1f)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(canvasScrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(8.dp))
                    ScaledRemotePreview(
                        availableHeightPx = availHeightPx,
                        minScale = 0.45f,
                        onScaleComputed = { lastFitScaleRef[0] = it },
                        modifier = Modifier.fillMaxWidth(),
                        content = remoteBodyContent,
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            lastFitScaleRef[0] = 1f
            Column(
                modifier = paneModifier
                    .onSizeChanged { viewportHeightPx = it.height }
                    .verticalScroll(canvasScrollState),
            ) {
                remoteBodyContent()
            }
        }
    }

    val inspectorPane: @Composable (Modifier) -> Unit = { paneModifier ->
        val isSplitTransportSelected = selectedItem != null && RemoteGridEngine.isSplitTransportAction(selectedItem.action)
        val isSplitModeSelected = selectedItem != null && RemoteGridEngine.isSplitModeAction(selectedItem.action)
        val hasBarFocusHeader = focusedBarTarget == "TRANSPORT" ||
            focusedBarTarget == "MODE" ||
            isSplitTransportSelected ||
            isSplitModeSelected
        var showInlineBarEditor by remember { mutableStateOf(false) }
        var editingBarKind by remember { mutableStateOf("TRANSPORT") }
        LaunchedEffect(focusedBarTarget, requestedBarEditNonce) {
            val target = focusedBarTarget
            if (target == "TRANSPORT" || target == "MODE") {
                editingBarKind = target
                showInlineBarEditor = true
            }
        }
        val themeDropdownGroups = remember {
            listOf(
                InspectorDropdownGroup(
                    title = "Flat / Solid",
                    items = RemoteSurfaceTheme.entries.filter { it.buttonFinish.isFlat },
                ),
                InspectorDropdownGroup(
                    title = "Material You",
                    items = RemoteSurfaceTheme.entries.filter { it.isDynamic && !it.buttonFinish.isFlat },
                ),
                InspectorDropdownGroup(
                    title = "Glass",
                    items = RemoteSurfaceTheme.entries.filter {
                        !it.isDynamic && !it.buttonFinish.isFlat && it.category != ThemeCategory.GRADIENT
                    },
                ),
                InspectorDropdownGroup(
                    title = "Gradient",
                    items = RemoteSurfaceTheme.entries.filter {
                        it.category == ThemeCategory.GRADIENT && !it.buttonFinish.isFlat
                    },
                ),
            )
        }

        Column(
            modifier = paneModifier
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface.copy(alpha = if (colors.isDark) 0.92f else 0.96f))
                .border(1.dp, themeAccent.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
                .padding(horizontal = INSPECTOR_CARD_PAD, vertical = INSPECTOR_CARD_PAD)
                .testTag("freeform_inspector_bar"),
            verticalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
        ) {
            // Contextual Split/Regroup bar header appears only when a top bar or split bar tile is focused
            if (hasBarFocusHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                ) {
                    val barFocusLabel = when {
                        focusedBarTarget == "TRANSPORT" -> "BT / Wi-Fi Bar"
                        focusedBarTarget == "MODE" -> "Mode Bar"
                        isSplitTransportSelected -> "Split BT/Wi-Fi"
                        else -> "Split Mode Tab"
                    }
                    Text(
                        text = barFocusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp),
                    )
                    when {
                        focusedBarTarget == "TRANSPORT" -> InspectorChip(
                            label = if (transportBarConfig.isSplit) "Regroup" else "Split Bar",
                            selected = transportBarConfig.isSplit,
                            accent = themeAccent,
                            onClick = { applyTransportSplit(!transportBarConfig.isSplit) },
                            modifier = Modifier.testTag("edit_bar_split_toggle_transport"),
                        )
                        focusedBarTarget == "MODE" -> InspectorChip(
                            label = if (modeTabBarConfig.isSplit) "Regroup" else "Split Bar",
                            selected = modeTabBarConfig.isSplit,
                            accent = themeAccent,
                            onClick = { applyModeSplit(!modeTabBarConfig.isSplit) },
                            modifier = Modifier.testTag("edit_bar_split_toggle_mode"),
                        )
                        isSplitTransportSelected -> InspectorChip(
                            label = "Regroup Bar",
                            selected = false,
                            accent = themeAccent,
                            onClick = { applyTransportSplit(false) },
                            modifier = Modifier.testTag("regroup_selected_bar_button"),
                        )
                        isSplitModeSelected -> InspectorChip(
                            label = "Regroup Bar",
                            selected = false,
                            accent = themeAccent,
                            onClick = { applyModeSplit(false) },
                            modifier = Modifier.testTag("regroup_selected_bar_button"),
                        )
                    }
                }
            }

            // Uniform 34.dp tab strip (Move | Size | Style | Look) with zero dead padding
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactTabs = maxWidth < 250.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(INSPECTOR_CONTROL_HEIGHT),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    EditBottomTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(INSPECTOR_CORNER)
                                .background(
                                    if (selected) themeAccent.copy(alpha = 0.20f)
                                    else Color.Transparent,
                                )
                                .then(
                                    if (selected) Modifier.border(1.dp, themeAccent.copy(alpha = 0.50f), INSPECTOR_CORNER)
                                    else Modifier,
                                )
                                .clickable { openInspectorTab(tab) }
                                .padding(horizontal = if (compactTabs) 2.dp else 4.dp)
                                .testTag("edit_tab_${tab.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) themeAccent else colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            if (!compactTabs) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) themeAccent else colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            val rowFullPrompt = pendingAutoFit
            if (rowFullPrompt != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(INSPECTOR_CORNER)
                        .background(themeAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                ) {
                    Text(
                        text = "Row ${rowFullPrompt.targetRow + 1} full (${rowFullPrompt.proposedCount}×${rowFullPrompt.proposedColsEach}/12)",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    InspectorChip(
                        label = "Fit Row",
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
                    InspectorChip(
                        label = "Cancel",
                        selected = false,
                        accent = colors.textSecondary,
                        onClick = { pendingAutoFit = null },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
            ) {
                val activeInspectorTab = activeTab ?: lastActiveTab
                when (activeInspectorTab) {
                    EditBottomTab.MOVE -> {
                        val moveSeededAll = if (isFreeCanvas) {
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
                        val moveMatchNeighbor = if (selectedItem != null && RemoteGridEngine.isEligibleForSizeMatch(selectedItem)) {
                            if (isFreeCanvas) {
                                val sFree = moveSeededAll.firstOrNull { it.id == selectedItem.id }
                                if (sFree != null) {
                                    RemoteGridEngine.findNearestRowNeighborFree(
                                        items = moveSeededAll,
                                        targetId = sFree.id,
                                        xDp = sFree.freeXdp ?: 0f,
                                        yDp = sFree.freeYdp ?: 0f,
                                        widthDp = sFree.freeWidthDp ?: RemoteGridEngine.FREE_MIN_BUTTON_WIDTH_DP,
                                        heightDp = sFree.freeHeightDp ?: sFree.heightDp,
                                    )
                                } else null
                            } else {
                                RemoteGridEngine.findNearestRowNeighborGrid(safeItems, selectedItem.id)
                            }
                        } else null

                        // Row 1: Grid | Free segmented toggle + Auto-match chip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InspectorSegmentedToggle(
                                options = CanvasLayoutMode.entries,
                                selectedOption = if (isFreeCanvas) CanvasLayoutMode.FREE else CanvasLayoutMode.GRID,
                                optionLabel = { it.label },
                                accent = themeAccent,
                                onSelect = { mode ->
                                    if (mode == CanvasLayoutMode.GRID && isFreeCanvas) {
                                        onCanvasLayoutModeChange(CanvasLayoutMode.GRID)
                                    } else if (mode == CanvasLayoutMode.FREE && !isFreeCanvas) {
                                        val seeded = RemoteGridEngine.seedFreePositionsFromGrid(
                                            items = safeItems,
                                            canvasWidthDp = lastCanvasWidthDp,
                                            gapDp = gapVal,
                                            buttonSizeScale = customization.buttonSizeScale,
                                            dpadScale = customization.dpadScale,
                                            rowOffsetsDpOverride = rowOffsetsDp,
                                            rowHeightsDpOverride = rowHeightsDp,
                                        )
                                        onCanvasLayoutModeChange(CanvasLayoutMode.FREE)
                                        onItemsChange(seeded)
                                    }
                                },
                                optionTag = { "layout_mode_${it.name.lowercase()}_chip" },
                                modifier = Modifier.weight(1f),
                            )
                            InspectorChip(
                                label = "Auto-match",
                                selected = autoMatchSizeEnabled,
                                accent = themeAccent,
                                onClick = { autoMatchSizeEnabled = !autoMatchSizeEnabled },
                                modifier = Modifier
                                    .weight(0.78f)
                                    .testTag("auto_match_size_toggle"),
                            )
                        }

                        if (selectedItem == null) {
                            Text(
                                text = if (isFreeCanvas) {
                                    "Tap a button to align, rotate, or nudge. Drag freely with snap guides."
                                } else {
                                    "Tap any control to align, rotate, or nudge. Drag to reorder."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                            )
                        } else {
                            val activeSelectedItem = if (isFreeCanvas) {
                                freeSeededVisibleItems.firstOrNull { it.id == selectedItem.id } ?: selectedItem
                            } else selectedItem
                            val isPadControl = RemoteGridEngine.isDpadOrPad(selectedItem)

                            // Row 2: Selected control name + compact 32dp actions (Match, H/V, Swap, Hide, Delete)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeSelectedItem.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                        fontWeight = FontWeight.SemiBold,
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
                                            text = "${fx},${fy} · ${fw}×${fh}dp",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (moveMatchNeighbor != null) {
                                    InspectorIconAction(
                                        icon = Icons.Rounded.AspectRatio,
                                        contentDescription = "Match nearby size",
                                        tint = themeAccent,
                                        onClick = {
                                            onItemsChange(
                                                RemoteGridEngine.copyNeighborSizeAndShape(
                                                    items = moveSeededAll,
                                                    targetId = selectedItem.id,
                                                    neighborId = moveMatchNeighbor.id,
                                                    isFreeCanvas = isFreeCanvas,
                                                    canvasWidthDp = lastCanvasWidthDp,
                                                ),
                                            )
                                        },
                                        modifier = Modifier.testTag("match_nearby_button"),
                                    )
                                }
                                if (!isPadControl) {
                                    val isVert = selectedItem.orientation == RemoteButtonOrientation.VERTICAL
                                    InspectorIconAction(
                                        icon = Icons.Rounded.RotateRight,
                                        contentDescription = if (isVert) "Switch to Horizontal" else "Switch to Vertical",
                                        tint = colors.textPrimary,
                                        accent = themeAccent,
                                        selected = isVert,
                                        onClick = {
                                            val next = if (isVert) RemoteButtonOrientation.HORIZONTAL else RemoteButtonOrientation.VERTICAL
                                            onItemsChange(
                                                RemoteGridEngine.setItemOrientation(
                                                    items = safeItems,
                                                    itemId = selectedItem.id,
                                                    targetOrientation = next,
                                                ),
                                            )
                                        },
                                        modifier = Modifier.testTag("move_rotate_hv_button"),
                                    )
                                }
                                InspectorIconAction(
                                    icon = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Swap action",
                                    tint = themeAccent,
                                    onClick = { swapModeForId = selectedItem.id },
                                    modifier = Modifier.testTag("move_swap_button"),
                                )
                                InspectorIconAction(
                                    icon = Icons.Rounded.VisibilityOff,
                                    contentDescription = "Hide button",
                                    tint = colors.textSecondary,
                                    onClick = {
                                        onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(isHidden = true) else it })
                                        selectedId = null
                                    },
                                    modifier = Modifier.testTag("move_hide_button"),
                                )
                                InspectorIconAction(
                                    icon = Icons.Rounded.Delete,
                                    contentDescription = "Delete button",
                                    tint = colors.error,
                                    onClick = {
                                        onItemsChange(safeItems.filterNot { it.id == selectedItem.id })
                                        selectedId = null
                                    },
                                    modifier = Modifier.testTag("move_delete_button"),
                                )
                            }

                            // Row 3: Left | Center | Right segmented bar + inline 32dp circular nudge buttons
                            val leftCol = 0
                            val centerCol = (RemoteGridEngine.GRID_COLUMNS - selectedItem.colSpan) / 2
                            val rightCol = RemoteGridEngine.GRID_COLUMNS - selectedItem.colSpan
                            val freeWForAlign = activeSelectedItem.freeWidthDp ?: 0f
                            val freeXForAlign = activeSelectedItem.freeXdp ?: 0f
                            val freeCenterX = ((lastCanvasWidthDp - freeWForAlign) / 2f).coerceAtLeast(0f)
                            val freeRightX = (lastCanvasWidthDp - freeWForAlign).coerceAtLeast(0f)
                            val selectedAlign = when {
                                isFreeCanvas && abs(freeXForAlign) <= 1f -> RemoteGridHorizontalAlign.LEFT
                                isFreeCanvas && abs(freeXForAlign - freeCenterX) <= 1f -> RemoteGridHorizontalAlign.CENTER
                                isFreeCanvas && abs(freeXForAlign - freeRightX) <= 1f -> RemoteGridHorizontalAlign.RIGHT
                                !isFreeCanvas && selectedItem.colSpan < RemoteGridEngine.GRID_COLUMNS && selectedItem.col == leftCol -> RemoteGridHorizontalAlign.LEFT
                                !isFreeCanvas && selectedItem.colSpan < RemoteGridEngine.GRID_COLUMNS && selectedItem.col == centerCol -> RemoteGridHorizontalAlign.CENTER
                                !isFreeCanvas && selectedItem.colSpan < RemoteGridEngine.GRID_COLUMNS && selectedItem.col == rightCol -> RemoteGridHorizontalAlign.RIGHT
                                else -> null
                            }
                            val applyAlign: (RemoteGridHorizontalAlign) -> Unit = { alignment ->
                                onItemsChange(
                                    if (isFreeCanvas) {
                                        RemoteGridEngine.alignFreeItem(
                                            items = moveSeededAll,
                                            itemId = selectedItem.id,
                                            alignment = alignment,
                                            canvasWidthDp = lastCanvasWidthDp,
                                        )
                                    } else {
                                        RemoteGridEngine.alignItem(
                                            items = safeItems,
                                            itemId = selectedItem.id,
                                            alignment = alignment,
                                        )
                                    },
                                )
                            }
                            val renderAlignToggle: @Composable (Modifier) -> Unit = { mod ->
                                InspectorSegmentedToggle(
                                    options = RemoteGridHorizontalAlign.entries,
                                    selectedOption = selectedAlign ?: RemoteGridHorizontalAlign.LEFT,
                                    optionLabel = { it.label },
                                    accent = themeAccent,
                                    onSelect = applyAlign,
                                    optionTag = { "align_${it.name.lowercase()}_button" },
                                    modifier = mod,
                                )
                            }
                            val renderNudgeRow: @Composable () -> Unit = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    InspectorIconAction(
                                        icon = Icons.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Nudge left",
                                        tint = colors.textPrimary,
                                        circular = true,
                                        onClick = {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(moveSeededAll, selectedItem.id, -4f, 0f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, 0, -1),
                                            )
                                        },
                                        modifier = Modifier.testTag("nudge_left_button"),
                                    )
                                    InspectorIconAction(
                                        icon = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Nudge up",
                                        tint = colors.textPrimary,
                                        circular = true,
                                        onClick = {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(moveSeededAll, selectedItem.id, 0f, -4f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, -1, 0),
                                            )
                                        },
                                        modifier = Modifier.testTag("nudge_up_button"),
                                    )
                                    InspectorIconAction(
                                        icon = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Nudge down",
                                        tint = colors.textPrimary,
                                        circular = true,
                                        onClick = {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(moveSeededAll, selectedItem.id, 0f, 4f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, 1, 0),
                                            )
                                        },
                                        modifier = Modifier.testTag("nudge_down_button"),
                                    )
                                    InspectorIconAction(
                                        icon = Icons.Rounded.KeyboardArrowRight,
                                        contentDescription = "Nudge right",
                                        tint = colors.textPrimary,
                                        circular = true,
                                        onClick = {
                                            onItemsChange(
                                                if (isFreeCanvas) RemoteGridEngine.nudgeFreeItem(moveSeededAll, selectedItem.id, 4f, 0f, lastCanvasWidthDp)
                                                else RemoteGridEngine.nudge(safeItems, selectedItem.id, 0, 1),
                                            )
                                        },
                                        modifier = Modifier.testTag("nudge_right_button"),
                                    )
                                }
                            }
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                if (maxWidth >= 310.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        renderAlignToggle(Modifier.weight(1f))
                                        renderNudgeRow()
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                    ) {
                                        renderAlignToggle(Modifier.fillMaxWidth())
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            renderNudgeRow()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    EditBottomTab.SIZE -> {
                        val isDpad = selectedItem != null && (RemoteGridEngine.isDpadOrPad(selectedItem) || RemoteGridEngine.isJoystick(selectedItem))
                        val allowedPresets = if (selectedItem != null) RemoteGridEngine.allowedSizePresets(selectedItem) else emptySet()
                        val currentPreset = if (selectedItem != null) RemoteGridEngine.activeSizePreset(selectedItem) else null
                        val sizeSeededAll = if (isFreeCanvas) {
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
                        val sizeNeighbor = if (selectedItem != null && RemoteGridEngine.isEligibleForSizeMatch(selectedItem)) {
                            if (isFreeCanvas) {
                                val sf = sizeSeededAll.firstOrNull { it.id == selectedItem.id }
                                if (sf != null) {
                                    RemoteGridEngine.findNearestRowNeighborFree(
                                        items = sizeSeededAll,
                                        targetId = sf.id,
                                        xDp = sf.freeXdp ?: 0f,
                                        yDp = sf.freeYdp ?: 0f,
                                        widthDp = sf.freeWidthDp ?: RemoteGridEngine.FREE_MIN_BUTTON_WIDTH_DP,
                                        heightDp = sf.freeHeightDp ?: sf.heightDp,
                                    )
                                } else null
                            } else {
                                RemoteGridEngine.findNearestRowNeighborGrid(safeItems, selectedItem.id)
                            }
                        } else null

                        // Row 1: Preset dropdown + Spacing dropdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InspectorDropdownField(
                                label = "Preset",
                                valueText = currentPreset?.label ?: "Select",
                                options = if (selectedItem != null) {
                                    RemoteButtonSizePreset.entries.filter { it in allowedPresets }
                                } else {
                                    emptyList()
                                },
                                optionLabel = { "${it.label} (${it.heightDp.roundToInt()}dp)" },
                                selectedOption = currentPreset,
                                accent = themeAccent,
                                enabled = selectedItem != null,
                                onSelect = { preset ->
                                    selectedItem?.let { sel ->
                                        onItemsChange(
                                            RemoteGridEngine.applySizePreset(
                                                items = safeItems,
                                                itemId = sel.id,
                                                preset = preset,
                                            ),
                                        )
                                    }
                                },
                                dropdownTagPrefix = "size_preset",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("size_preset_dropdown"),
                            )
                            InspectorDropdownField(
                                label = "Space",
                                valueText = gridSpacing.shortLabel,
                                options = GridSpacingPreset.entries,
                                optionLabel = { it.label },
                                selectedOption = gridSpacing,
                                accent = themeAccent,
                                onSelect = onGridSpacingChange,
                                dropdownTagPrefix = "spacing_chip",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("spacing_dropdown"),
                            )
                        }

                        if (selectedItem == null) {
                            Text(
                                text = "Tap any control to set preset, orientation, or width.",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                        } else {
                            val widthPresets = if (isDpad) {
                                listOf("1/2" to 6, "2/3" to 8, "3/4" to 9, "Full" to 12)
                            } else {
                                listOf("1/4" to 3, "1/3" to 4, "1/2" to 6, "Full" to 12)
                            }
                            val selectedWidthEntry = widthPresets.firstOrNull { it.second == selectedItem.colSpan } ?: widthPresets.first()
                            val targetRowSpan = when {
                                isDpad -> selectedItem.rowSpan
                                selectedItem.orientation == RemoteButtonOrientation.VERTICAL -> selectedItem.rowSpan
                                else -> 1
                            }
                            val lockedHeight = when {
                                isDpad -> selectedItem.heightDp
                                selectedItem.orientation == RemoteButtonOrientation.VERTICAL -> selectedItem.heightDp
                                else -> RemoteGridEngine.BASE_ROW_DP
                            }

                            // Row 2: Horizontal | Vertical segmented toggle + Width segmented row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InspectorSegmentedToggle(
                                    options = RemoteButtonOrientation.entries,
                                    selectedOption = selectedItem.orientation,
                                    optionLabel = { if (it == RemoteButtonOrientation.HORIZONTAL) "Horiz" else "Vert" },
                                    accent = themeAccent,
                                    enabled = !isDpad,
                                    onSelect = { orient ->
                                        onItemsChange(
                                            RemoteGridEngine.setItemOrientation(
                                                items = safeItems,
                                                itemId = selectedItem.id,
                                                targetOrientation = orient,
                                            ),
                                        )
                                    },
                                    optionTag = { "orient_${it.name.lowercase()}" },
                                    modifier = Modifier.weight(0.92f),
                                )
                                InspectorSegmentedToggle(
                                    options = widthPresets,
                                    selectedOption = selectedWidthEntry,
                                    optionLabel = { it.first },
                                    accent = themeAccent,
                                    onSelect = { (_, cs) ->
                                        val normalized = safeItems.map { item ->
                                            if (item.id == selectedItem.id) {
                                                item.copy(
                                                    heightDp = lockedHeight,
                                                    widthScale = 1.0f,
                                                    overallScale = 1.0f,
                                                )
                                            } else item
                                        }
                                        onItemsChange(
                                            RemoteGridEngine.resizeItem(normalized, selectedItem.id, cs, targetRowSpan),
                                        )
                                    },
                                    optionTag = { "width_preset_${it.second}" },
                                    modifier = Modifier.weight(1.30f),
                                )
                            }

                            // Row 3: Quick contextual actions + height badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (sizeNeighbor != null) {
                                    InspectorChip(
                                        label = "Match",
                                        selected = false,
                                        accent = themeAccent,
                                        onClick = {
                                            onItemsChange(
                                                RemoteGridEngine.copyNeighborSizeAndShape(
                                                    items = sizeSeededAll,
                                                    targetId = selectedItem.id,
                                                    neighborId = sizeNeighbor.id,
                                                    isFreeCanvas = isFreeCanvas,
                                                    canvasWidthDp = lastCanvasWidthDp,
                                                ),
                                            )
                                        },
                                        modifier = Modifier.testTag("size_match_nearby_button"),
                                    )
                                }
                                if (selectedItem.rowSpan == 1 && !RemoteGridEngine.isDpadOrPad(selectedItem)) {
                                    InspectorChip(
                                        label = "Fit Row",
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
                                Text(
                                    text = when {
                                        isDpad -> "${selectedItem.heightDp.roundToInt()}dp · balanced"
                                        selectedItem.orientation == RemoteButtonOrientation.VERTICAL -> "${selectedItem.heightDp.roundToInt()}dp · vertical"
                                        else -> "52dp · standard"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    EditBottomTab.STYLE -> {
                        if (selectedCorner != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                            ) {
                                Text(
                                    text = "${selectedCorner.slot.displayName}: ${selectedCorner.label}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                InspectorChip(
                                    label = "Swap",
                                    selected = false,
                                    accent = themeAccent,
                                    onClick = { swapCornerSlot = selectedCorner.slot },
                                    modifier = Modifier.testTag("corner_swap_button"),
                                )
                                InspectorIconAction(
                                    icon = if (selectedCorner.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (selectedCorner.isVisible) "Hide corner" else "Show corner",
                                    tint = if (selectedCorner.isVisible) themeAccent else colors.textSecondary,
                                    onClick = {
                                        val updated = normalizedCorners.map {
                                            if (it.slot == selectedCorner.slot) it.copy(isVisible = !it.isVisible) else it
                                        }
                                        onUpdateQuadCornerButtons(updated)
                                    },
                                    modifier = Modifier.testTag("corner_visibility_button"),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RemoteGridEngine.COLOR_SWATCHES.forEach { (name, hex) ->
                                    val isAuto = hex.isEmpty()
                                    val active = if (isAuto) selectedCorner.accentColorHex.isNullOrBlank()
                                    else selectedCorner.accentColorHex.equals(hex, true)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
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
                                        if (isAuto) Text("A", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.textPrimary)
                                    }
                                }
                            }
                        } else if (selectedItem == null) {
                            Text(
                                text = if (dPadStyle == DPadStyle.QUAD_CORNER) {
                                    "Tap any button or D-Pad corner to style."
                                } else {
                                    "Tap any button to style shape, surface & color."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                        } else {
                            // Row 1: Shape dropdown + Surface dropdown
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InspectorDropdownField(
                                    label = "Shape",
                                    valueText = selectedItem.shape.label,
                                    options = RemoteCanvasShape.entries,
                                    optionLabel = { it.label },
                                    selectedOption = selectedItem.shape,
                                    accent = themeAccent,
                                    onSelect = { shape ->
                                        onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(shape = shape) else it })
                                    },
                                    dropdownTagPrefix = "shape_chip",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("style_shape_dropdown"),
                                )
                                InspectorDropdownField(
                                    label = "Surface",
                                    valueText = selectedItem.appearance.label,
                                    options = RemoteCanvasAppearance.entries,
                                    optionLabel = { it.label },
                                    selectedOption = selectedItem.appearance,
                                    accent = themeAccent,
                                    onSelect = { look ->
                                        onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(appearance = look) else it })
                                    },
                                    dropdownTagPrefix = "appearance_chip",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("style_surface_dropdown"),
                                )
                            }

                            // Row 2: Display dropdown + Apply/Reset menu pill
                            val displayLabel: (RemoteCanvasLabelMode) -> String = {
                                when (it) {
                                    RemoteCanvasLabelMode.ICON_AND_TEXT -> "Icon + Text"
                                    RemoteCanvasLabelMode.ICON_ONLY -> "Icon Only"
                                    RemoteCanvasLabelMode.TEXT_ONLY -> "Text Only"
                                }
                            }
                            var showApplyMenu by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InspectorDropdownField(
                                    label = "Display",
                                    valueText = displayLabel(selectedItem.labelMode),
                                    options = RemoteCanvasLabelMode.entries,
                                    optionLabel = displayLabel,
                                    selectedOption = selectedItem.labelMode,
                                    accent = themeAccent,
                                    onSelect = { lm ->
                                        onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(labelMode = lm) else it })
                                    },
                                    dropdownTagPrefix = "label_mode_chip",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("style_display_dropdown"),
                                )
                                Box(modifier = Modifier.weight(0.72f)) {
                                    InspectorChip(
                                        label = "Apply",
                                        selected = showApplyMenu,
                                        accent = themeAccent,
                                        leadingIcon = Icons.Rounded.Check,
                                        onClick = { showApplyMenu = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("style_apply_menu"),
                                    )
                                    DropdownMenu(
                                        expanded = showApplyMenu,
                                        onDismissRequest = { showApplyMenu = false },
                                        modifier = Modifier.background(colors.surface),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Apply Shape to All", fontSize = 12.sp, color = colors.textPrimary) },
                                            onClick = {
                                                showApplyMenu = false
                                                onItemsChange(
                                                    safeItems.map { item ->
                                                        if (RemoteGridEngine.isDpadOrPad(item)) item
                                                        else item.copy(shape = selectedItem.shape)
                                                    },
                                                )
                                            },
                                            modifier = Modifier
                                                .height(38.dp)
                                                .testTag("apply_shape_all_button"),
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Apply Surface to All", fontSize = 12.sp, color = colors.textPrimary) },
                                            onClick = {
                                                showApplyMenu = false
                                                onItemsChange(safeItems.map { it.copy(appearance = selectedItem.appearance) })
                                            },
                                            modifier = Modifier
                                                .height(38.dp)
                                                .testTag("apply_appearance_all_button"),
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Reset Control", fontSize = 12.sp, color = colors.error) },
                                            onClick = {
                                                showApplyMenu = false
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
                                                        } else item
                                                    },
                                                )
                                            },
                                            modifier = Modifier
                                                .height(38.dp)
                                                .testTag("reset_item_style_button"),
                                        )
                                    }
                                }
                            }

                            // Contextual dropdown/toggle for D-Pad, VOL/CH, or Joystick
                            val isSelectedDpad = selectedItem.action == RemoteGridEngine.NAV_DPAD
                            val isSelectedVolume = RemoteGridEngine.isVolumeOrChannelControl(selectedItem)
                            val isSelectedJoystick = RemoteGridEngine.isJoystick(selectedItem)
                            if (isSelectedDpad || isSelectedVolume || isSelectedJoystick) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isSelectedDpad) {
                                        InspectorDropdownField(
                                            label = "D-Pad",
                                            valueText = dPadStyle.displayName,
                                            options = DPadStyle.entries,
                                            optionLabel = { it.displayName },
                                            selectedOption = dPadStyle,
                                            accent = themeAccent,
                                            onSelect = onSelectDPadStyle,
                                            dropdownTagPrefix = "dpad_style_chip",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("style_dpad_dropdown"),
                                        )
                                    }
                                    if (isSelectedVolume) {
                                        InspectorDropdownField(
                                            label = "Volume",
                                            valueText = selectedItem.volumeStyle.displayName,
                                            options = VolumeControlStyle.entries,
                                            optionLabel = { it.displayName },
                                            selectedOption = selectedItem.volumeStyle,
                                            accent = themeAccent,
                                            onSelect = { vStyle ->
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
                                                    } else item.copy(volumeStyle = vStyle)
                                                }
                                                onItemsChange(updated)
                                            },
                                            dropdownTagPrefix = "volume_style_chip",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("style_volume_dropdown"),
                                        )
                                    }
                                    if (isSelectedJoystick) {
                                        InspectorSegmentedToggle(
                                            options = JoystickMode.entries,
                                            selectedOption = selectedItem.joystickMode,
                                            optionLabel = { it.displayName },
                                            accent = themeAccent,
                                            onSelect = { jMode ->
                                                onItemsChange(
                                                    safeItems.map {
                                                        if (it.id == selectedItem.id) it.copy(joystickMode = jMode) else it
                                                    },
                                                )
                                            },
                                            optionTag = { "joystick_mode_chip_${it.name.lowercase()}" },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            // Single-row compact accent color swatch strip (26.dp circles)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RemoteGridEngine.COLOR_SWATCHES.forEach { (name, hex) ->
                                    val isAuto = hex.isEmpty()
                                    val active = if (isAuto) selectedItem.accentColorHex.isNullOrBlank()
                                    else selectedItem.accentColorHex.equals(hex, true)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (isAuto) colors.buttonElevated else parseAccentColor(hex))
                                            .border(if (active) 2.dp else 1.dp, if (active) themeAccent else colors.buttonBorder, CircleShape)
                                            .clickable {
                                                onItemsChange(safeItems.map { if (it.id == selectedItem.id) it.copy(accentColorHex = if (isAuto) null else hex) else it })
                                            }
                                            .testTag("style_swatch_${name.lowercase()}"),
                                    ) {
                                        if (isAuto) Text("A", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }

                    EditBottomTab.LOOK -> {
                        // Row 1: Remote Model dropdown + grouped Theme dropdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InspectorDropdownField(
                                label = "Model",
                                valueText = selectedModel.displayName,
                                options = RemoteScreenModel.entries,
                                optionLabel = { it.displayName },
                                selectedOption = selectedModel,
                                accent = themeAccent,
                                onSelect = onSelectModel,
                                dropdownTagPrefix = "model_chip",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("look_model_dropdown"),
                            )
                            InspectorGroupedDropdownField(
                                label = "Theme",
                                valueText = surfaceTheme.shortName,
                                groups = themeDropdownGroups,
                                optionLabel = { it.displayName },
                                selectedOption = surfaceTheme,
                                accent = themeAccent,
                                onSelect = onSelectTheme,
                                dropdownTagPrefix = "theme_chip",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("look_theme_dropdown"),
                            )
                        }

                        // Row 2: Compact Status & Mode Bars trigger + Themes/Photo shortcut
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            InspectorChip(
                                label = "Status & Mode Bars",
                                selected = showInlineBarEditor,
                                accent = themeAccent,
                                onClick = { showInlineBarEditor = !showInlineBarEditor },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("look_bars_toggle"),
                            )
                            if (onOpenThemes != null) {
                                InspectorChip(
                                    label = "Themes & Photo",
                                    selected = false,
                                    accent = themeAccent,
                                    onClick = onOpenThemes,
                                    modifier = Modifier
                                        .weight(0.86f)
                                        .testTag("look_open_themes"),
                                )
                            }
                        }

                        if (showInlineBarEditor) {
                            val editingTransport = editingBarKind == "TRANSPORT"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InspectorSegmentedToggle(
                                    options = listOf("TRANSPORT", "MODE"),
                                    selectedOption = editingBarKind,
                                    optionLabel = { if (it == "TRANSPORT") "BT/Wi-Fi" else "Mode Bar" },
                                    accent = themeAccent,
                                    onSelect = { editingBarKind = it },
                                    modifier = Modifier.weight(1f),
                                )
                                val isSplit = if (editingTransport) transportBarConfig.isSplit else modeTabBarConfig.isSplit
                                InspectorSegmentedToggle(
                                    options = listOf(false, true),
                                    selectedOption = isSplit,
                                    optionLabel = { if (it) "Split" else "Grouped" },
                                    accent = themeAccent,
                                    onSelect = { split ->
                                        if (editingTransport) applyTransportSplit(split) else applyModeSplit(split)
                                    },
                                    modifier = Modifier.weight(0.92f),
                                )
                            }

                            if (editingTransport) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                ) {
                                    InspectorDropdownField(
                                        label = "Display",
                                        valueText = transportBarConfig.displayStyle.label,
                                        options = ModeTabDisplayStyle.entries,
                                        optionLabel = { it.label },
                                        selectedOption = transportBarConfig.displayStyle,
                                        accent = themeAccent,
                                        onSelect = { onTransportBarConfigChange(transportBarConfig.copy(displayStyle = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InspectorDropdownField(
                                        label = "Size",
                                        valueText = transportBarConfig.size.label,
                                        options = TransportBarSize.entries,
                                        optionLabel = { it.label },
                                        selectedOption = transportBarConfig.size,
                                        accent = themeAccent,
                                        onSelect = { onTransportBarConfigChange(transportBarConfig.copy(size = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                ) {
                                    InspectorDropdownField(
                                        label = "Shape",
                                        valueText = transportBarConfig.shape.label,
                                        options = BarShapeOption.entries,
                                        optionLabel = { it.label },
                                        selectedOption = transportBarConfig.shape,
                                        accent = themeAccent,
                                        onSelect = { onTransportBarConfigChange(transportBarConfig.copy(shape = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InspectorDropdownField(
                                        label = "Place",
                                        valueText = transportBarConfig.placement.label,
                                        options = BarPlacement.entries,
                                        optionLabel = { it.label },
                                        selectedOption = transportBarConfig.placement,
                                        accent = themeAccent,
                                        onSelect = { onTransportBarConfigChange(transportBarConfig.copy(placement = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    InspectorDropdownField(
                                        label = "Appear",
                                        valueText = transportBarConfig.appearance.label,
                                        options = RemoteCanvasAppearance.entries,
                                        optionLabel = { it.label },
                                        selectedOption = transportBarConfig.appearance,
                                        accent = themeAccent,
                                        onSelect = { onTransportBarConfigChange(transportBarConfig.copy(appearance = it)) },
                                        dropdownTagPrefix = "transport_appearance",
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("transport_appearance_dropdown"),
                                    )
                                    if (transportBarConfig.placement == BarPlacement.MIDDLE) {
                                        val safeRowIdx = transportBarConfig.middleRowIndex.coerceIn(0, 19)
                                        InspectorRowStepper(
                                            displayText = "Row ${safeRowIdx + 1}",
                                            canDecrement = safeRowIdx > 0,
                                            canIncrement = safeRowIdx < 19,
                                            accent = themeAccent,
                                            onDecrement = {
                                                onTransportBarConfigChange(
                                                    transportBarConfig.copy(
                                                        middleRowIndex = (safeRowIdx - 1).coerceIn(0, 19),
                                                    ),
                                                )
                                            },
                                            onIncrement = {
                                                onTransportBarConfigChange(
                                                    transportBarConfig.copy(
                                                        middleRowIndex = (safeRowIdx + 1).coerceIn(0, 19),
                                                    ),
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("transport_row_stepper"),
                                        )
                                    } else {
                                        InspectorChip(
                                            label = if (transportBarConfig.visible) "Shown" else "Hidden",
                                            selected = transportBarConfig.visible,
                                            accent = themeAccent,
                                            onClick = { onTransportBarConfigChange(transportBarConfig.copy(visible = !transportBarConfig.visible)) },
                                            modifier = Modifier.weight(0.68f),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (transportBarConfig.placement == BarPlacement.MIDDLE) {
                                        InspectorChip(
                                            label = if (transportBarConfig.visible) "Shown" else "Hidden",
                                            selected = transportBarConfig.visible,
                                            accent = themeAccent,
                                            onClick = { onTransportBarConfigChange(transportBarConfig.copy(visible = !transportBarConfig.visible)) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    InspectorChip(
                                        label = "Latency",
                                        selected = transportBarConfig.showLatencyBadge,
                                        accent = themeAccent,
                                        onClick = { onTransportBarConfigChange(transportBarConfig.copy(showLatencyBadge = !transportBarConfig.showLatencyBadge)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InspectorIconAction(
                                        icon = Icons.Rounded.RestartAlt,
                                        contentDescription = "Reset bars",
                                        tint = colors.textSecondary,
                                        onClick = resetAllBarsAndSplitItems,
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                ) {
                                    InspectorDropdownField(
                                        label = "Display",
                                        valueText = modeTabBarConfig.displayStyle.label,
                                        options = ModeTabDisplayStyle.entries,
                                        optionLabel = { it.label },
                                        selectedOption = modeTabBarConfig.displayStyle,
                                        accent = themeAccent,
                                        onSelect = { onModeTabBarConfigChange(modeTabBarConfig.copy(displayStyle = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InspectorDropdownField(
                                        label = "Size",
                                        valueText = modeTabBarConfig.size.label,
                                        options = ModeBarSize.entries,
                                        optionLabel = { it.label },
                                        selectedOption = modeTabBarConfig.size,
                                        accent = themeAccent,
                                        onSelect = { onModeTabBarConfigChange(modeTabBarConfig.copy(size = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                ) {
                                    InspectorDropdownField(
                                        label = "Shape",
                                        valueText = modeTabBarConfig.shape.label,
                                        options = BarShapeOption.entries,
                                        optionLabel = { it.label },
                                        selectedOption = modeTabBarConfig.shape,
                                        accent = themeAccent,
                                        onSelect = { onModeTabBarConfigChange(modeTabBarConfig.copy(shape = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    InspectorDropdownField(
                                        label = "Place",
                                        valueText = modeTabBarConfig.placement.label,
                                        options = BarPlacement.entries,
                                        optionLabel = { it.label },
                                        selectedOption = modeTabBarConfig.placement,
                                        accent = themeAccent,
                                        onSelect = { onModeTabBarConfigChange(modeTabBarConfig.copy(placement = it)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    InspectorDropdownField(
                                        label = "Appear",
                                        valueText = modeTabBarConfig.appearance.label,
                                        options = RemoteCanvasAppearance.entries,
                                        optionLabel = { it.label },
                                        selectedOption = modeTabBarConfig.appearance,
                                        accent = themeAccent,
                                        onSelect = { onModeTabBarConfigChange(modeTabBarConfig.copy(appearance = it)) },
                                        dropdownTagPrefix = "mode_appearance",
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mode_appearance_dropdown"),
                                    )
                                    if (modeTabBarConfig.placement == BarPlacement.MIDDLE) {
                                        val safeRowIdx = modeTabBarConfig.middleRowIndex.coerceIn(0, 19)
                                        InspectorRowStepper(
                                            displayText = "Row ${safeRowIdx + 1}",
                                            canDecrement = safeRowIdx > 0,
                                            canIncrement = safeRowIdx < 19,
                                            accent = themeAccent,
                                            onDecrement = {
                                                onModeTabBarConfigChange(
                                                    modeTabBarConfig.copy(
                                                        middleRowIndex = (safeRowIdx - 1).coerceIn(0, 19),
                                                    ),
                                                )
                                            },
                                            onIncrement = {
                                                onModeTabBarConfigChange(
                                                    modeTabBarConfig.copy(
                                                        middleRowIndex = (safeRowIdx + 1).coerceIn(0, 19),
                                                    ),
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("mode_row_stepper"),
                                        )
                                    } else {
                                        InspectorChip(
                                            label = if (modeTabBarConfig.visible) "Shown" else "Hidden",
                                            selected = modeTabBarConfig.visible,
                                            accent = themeAccent,
                                            onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(visible = !modeTabBarConfig.visible)) },
                                            modifier = Modifier.weight(0.68f),
                                        )
                                        InspectorIconAction(
                                            icon = Icons.Rounded.RestartAlt,
                                            contentDescription = "Reset bars",
                                            tint = colors.textSecondary,
                                            onClick = resetAllBarsAndSplitItems,
                                        )
                                    }
                                }
                                if (modeTabBarConfig.placement == BarPlacement.MIDDLE) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(INSPECTOR_GAP),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        InspectorChip(
                                            label = if (modeTabBarConfig.visible) "Shown" else "Hidden",
                                            selected = modeTabBarConfig.visible,
                                            accent = themeAccent,
                                            onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(visible = !modeTabBarConfig.visible)) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        InspectorIconAction(
                                            icon = Icons.Rounded.RestartAlt,
                                            contentDescription = "Reset bars",
                                            tint = colors.textSecondary,
                                            onClick = resetAllBarsAndSplitItems,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    InspectorChip(
                                        label = "Remote",
                                        selected = modeTabBarConfig.showRemoteTab,
                                        accent = themeAccent,
                                        onClick = {
                                            onModeTabBarConfigChange(
                                                modeTabBarConfig.copy(showRemoteTab = !modeTabBarConfig.showRemoteTab).clamped(),
                                            )
                                        },
                                        modifier = Modifier.testTag("mode_tab_toggle_remote"),
                                    )
                                    InspectorChip(
                                        label = "Keys",
                                        selected = modeTabBarConfig.showKeysTab,
                                        accent = themeAccent,
                                        onClick = {
                                            onModeTabBarConfigChange(
                                                modeTabBarConfig.copy(showKeysTab = !modeTabBarConfig.showKeysTab).clamped(),
                                            )
                                        },
                                        modifier = Modifier.testTag("mode_tab_toggle_keys"),
                                    )
                                    InspectorChip(
                                        label = "Touch",
                                        selected = modeTabBarConfig.showTouchTab,
                                        accent = themeAccent,
                                        onClick = {
                                            onModeTabBarConfigChange(
                                                modeTabBarConfig.copy(showTouchTab = !modeTabBarConfig.showTouchTab).clamped(),
                                            )
                                        },
                                        modifier = Modifier.testTag("mode_tab_toggle_touch"),
                                    )
                                    InspectorChip(
                                        label = "Media",
                                        selected = showMediaTab,
                                        accent = themeAccent,
                                        onClick = { onToggleMediaTab(!showMediaTab) },
                                        modifier = Modifier.testTag("mode_tab_toggle_media"),
                                    )
                                    InspectorChip(
                                        label = "123",
                                        selected = showNumpadTab,
                                        accent = themeAccent,
                                        onClick = { onToggleNumpadTab(!showNumpadTab) },
                                        modifier = Modifier.testTag("mode_tab_toggle_numpad"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isVerticalSplit = resolveEditInspectorVertical(editInspectorVerticalMode, maxWidth.value)
        if (!isEditMode) {
            canvasPane(Modifier.fillMaxSize())
        } else {
            val totalAxisPx = with(density) { (if (isVerticalSplit) maxHeight else maxWidth).toPx() }
            val dividerReservePx = with(density) { (if (isVerticalSplit) 44.dp else 56.dp).toPx() }
            val usableAxisPx = (totalAxisPx - dividerReservePx).coerceAtLeast(1f)
            val latestInspectorOnStart by rememberUpdatedState(effectiveInspectorStart)
            val latestUsablePx by rememberUpdatedState(usableAxisPx)

            val renderDivider: @Composable () -> Unit = {
                SplitInspectorDivider(
                    isVerticalSplit = isVerticalSplit,
                    inspectorOnStart = effectiveInspectorStart,
                    isCollapsed = isInspectorCollapsed,
                    splitFraction = effectiveSplitFraction,
                    accent = themeAccent,
                    onDragStart = {
                        isDraggingSplit = true
                        if (isInspectorCollapsed) isInspectorCollapsed = false
                    },
                    onDragDeltaPx = { deltaPx ->
                        val signedDelta = if (latestInspectorOnStart) deltaPx else -deltaPx
                        liveSplitFraction = clampEditInspectorSplitFraction(
                            liveSplitFraction + (signedDelta / latestUsablePx),
                        )
                    },
                    onDragEnd = {
                        isDraggingSplit = false
                        val clamped = clampEditInspectorSplitFraction(liveSplitFraction)
                        liveSplitFraction = clamped
                        onEditInspectorSplitFractionChange(clamped)
                    },
                    onSelectPreset = { preset ->
                        val clamped = clampEditInspectorSplitFraction(preset)
                        isInspectorCollapsed = false
                        liveSplitFraction = clamped
                        onEditInspectorSplitFractionChange(clamped)
                    },
                    onSwapSide = {
                        val nextOnStart = !effectiveInspectorStart
                        onEditInspectorOnStartChange(nextOnStart)
                        onEditorPanelDockPositionChange(
                            if (nextOnStart) EditorPanelDockPosition.TOP else EditorPanelDockPosition.BOTTOM,
                        )
                    },
                    onToggleOrientation = {
                        onEditInspectorVerticalModeChange(!isVerticalSplit)
                    },
                    onToggleCollapsed = {
                        isInspectorCollapsed = !isInspectorCollapsed
                    },
                    vibrationEnabled = vibrationEnabled,
                    hapticIntensity = hapticIntensity,
                )
            }

            if (isVerticalSplit) {
                val maxInspectorHeightDp = (
                    (maxHeight - 44.dp).coerceAtLeast(160.dp) *
                        effectiveSplitFraction.coerceIn(0.25f, 0.70f)
                    ).coerceAtLeast(120.dp)
                val verticalInspectorModifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = 480f,
                        ),
                    )
                    .wrapContentHeight(align = Alignment.Top)
                    .heightIn(max = maxInspectorHeightDp)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (effectiveInspectorStart) {
                        if (!isInspectorCollapsed) {
                            inspectorPane(verticalInspectorModifier)
                        }
                        renderDivider()
                        canvasPane(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    } else {
                        canvasPane(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        renderDivider()
                        if (!isInspectorCollapsed) {
                            inspectorPane(verticalInspectorModifier)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (effectiveInspectorStart) {
                        if (!isInspectorCollapsed) {
                            inspectorPane(
                                Modifier
                                    .fillMaxHeight()
                                    .weight(effectiveSplitFraction.coerceIn(0.25f, 0.70f)),
                            )
                        }
                        renderDivider()
                        canvasPane(
                            Modifier
                                .fillMaxHeight()
                                .weight(
                                    if (isInspectorCollapsed) 1f
                                    else (1f - effectiveSplitFraction).coerceIn(0.30f, 0.75f),
                                ),
                        )
                    } else {
                        canvasPane(
                            Modifier
                                .fillMaxHeight()
                                .weight(
                                    if (isInspectorCollapsed) 1f
                                    else (1f - effectiveSplitFraction).coerceIn(0.30f, 0.75f),
                                ),
                        )
                        renderDivider()
                        if (!isInspectorCollapsed) {
                            inspectorPane(
                                Modifier
                                    .fillMaxHeight()
                                    .weight(effectiveSplitFraction.coerceIn(0.25f, 0.70f)),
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

    if (showAddSheet || showInlineAddSheet || swapModeForId != null || swapCornerSlot != null) {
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
                showInlineAddSheet = false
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
    onLiveValueChange: (Float) -> Unit = onValueChange,
    onSliderDragStart: () -> Unit = {},
    onSliderDragEnd: () -> Unit = {},
) {
    val colors = JaasTheme.colors
    var sliderDragging by remember { mutableStateOf(false) }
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
                onValueChange = {
                    if (!sliderDragging) {
                        sliderDragging = true
                        onSliderDragStart()
                    }
                    onLiveValueChange(it.coerceIn(valueRange.start, valueRange.endInclusive))
                },
                onValueChangeFinished = {
                    if (sliderDragging) {
                        sliderDragging = false
                        onSliderDragEnd()
                    }
                },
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
    enabled: Boolean = true,
) {
    val colors = JaasTheme.colors
    val alpha = if (enabled) 1f else 0.42f
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) accent.copy(alpha = 0.22f * alpha)
                else colors.buttonSurface.copy(alpha = alpha),
            )
            .border(
                1.dp,
                if (selected) accent.copy(alpha = alpha) else colors.buttonBorder.copy(alpha = alpha),
                RoundedCornerShape(12.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent.copy(alpha = alpha) else colors.textPrimary.copy(alpha = alpha),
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
    installedApps: List<TvAppItem> = emptyList(),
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
    val isPowerTile = item.action == "CMD:POWER" || item.iconKey == "power"
    val isBrandAppTile = TvAppIconResolver.isAppShortcutAction(item.action, item.label, item.id)
    val isInputTile = TvAppIconResolver.isInputShortcut(item.action, item.label, item.id)
    val cachedAppIconPath = remember(item.action, item.label, installedApps, isBrandAppTile) {
        if (isBrandAppTile) {
            TvAppIconResolver.resolveCachedIconPath(item.action, item.label, installedApps)
        } else {
            null
        }
    }
    val themeAccent = item.accentColorHex?.let { parseAccentColor(it) } ?: colors.accent
    val highContrastActiveFg = remember(themeAccent, colors.isDark) {
        when {
            colors.isDark && themeAccent.luminance() < 0.28f -> lerp(themeAccent, Color.White, 0.45f)
            !colors.isDark && themeAccent.luminance() > 0.35f -> lerp(themeAccent, Color(0xFF0F172A), 0.58f)
            !colors.isDark && themeAccent.luminance() > 0.18f -> lerp(themeAccent, Color(0xFF0F172A), 0.32f)
            else -> themeAccent
        }
    }
    val iconColor = when {
        item.iconColorHex != null -> parseAccentColor(item.iconColorHex)
        isPowerTile -> if (colors.isDark) Color(0xFFFF6B6B) else Color(0xFFDC2626)
        isBrandAppTile && item.accentColorHex != null -> parseAccentColor(item.accentColorHex)
        isSplitActive -> highContrastActiveFg
        item.accentColorHex != null -> themeAccent
        else -> themeText
    }
    val textColor = when {
        item.textColorHex != null -> parseAccentColor(item.textColorHex)
        isBrandAppTile -> themeText
        isSplitActive -> highContrastActiveFg
        else -> themeText
    }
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

    @Composable
    fun Modifier.tileSurfaceModifier(targetShape: Shape): Modifier = remoteAppearanceSurface(
        appearance = item.appearance,
        shape = targetShape,
        uiStyle = uiStyle,
        customization = customization,
        opacity = item.opacity,
        accentColor = if (isBrandAppTile) colors.accent else themeAccent,
        tintOverride = when {
            isBrandAppTile -> null // Clean frosted surface with brand-colored icon & high-contrast text
            isPowerTile -> Color(0xFFEF4444)
            else -> item.accentColorHex?.let { parseAccentColor(it) }
        },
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
                    .then(if (!isEditMode) Modifier.jaasSpringPress() else Modifier)
                    .tileSurfaceModifier(shape)
                    .clickable(onClick = onTap),
            ) {
                val widthDp = maxWidth.value
                val heightDp = maxHeight.value
                val isNarrow = widthDp < 88f
                val stackVertical = (item.orientation == RemoteButtonOrientation.VERTICAL) ||
                    (isNarrow && heightDp >= 56f && effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT)
                val horizPad = if (isNarrow) 6.dp else 10.dp
                val iconDp = (RemoteGridEngine.computeProportionalIconDp(widthDp, heightDp, item.overallScale) *
                    customization.iconSizeScale).coerceIn(14f, 44f).dp
                val baseFontSp = RemoteGridEngine.computeProportionalFontSp(widthDp, heightDp, item.overallScale)
                val fittedFontSp = if (isNarrow && dynamicLabel.length >= 6) {
                    (baseFontSp * 0.88f).coerceAtLeast(10f).sp
                } else {
                    baseFontSp.sp
                }
                val iconSpacing = if (isNarrow) 4.dp else 6.dp

                if (stackVertical) {
                    val rotateLabel = item.orientation == RemoteButtonOrientation.VERTICAL
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = if (rotateLabel) 4.dp else horizPad,
                                vertical = if (rotateLabel) 8.dp else 2.dp,
                            ),
                    ) {
                        if (isSplitTransportTile && splitDotTargetColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.TEXT_ONLY && !isSplitStatusTile) {
                            if (isBrandAppTile) {
                                TvAppOriginalIcon(
                                    appName = dynamicLabel,
                                    localIconPath = cachedAppIconPath,
                                    actionOrPackage = item.action,
                                    size = iconDp.coerceIn(20.dp, 28.dp),
                                    cornerRadius = 6.dp,
                                    accentHex = item.accentColorHex,
                                    modifier = Modifier.graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                                )
                            } else {
                                Icon(
                                    imageVector = if (isInputTile) Icons.AutoMirrored.Rounded.Input else canvasIconForKey(item.iconKey),
                                    contentDescription = dynamicLabel,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(iconDp)
                                        .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                                )
                            }
                        }
                        if (effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT && !isSplitStatusTile) {
                            Spacer(Modifier.height(if (rotateLabel) 8.dp else 2.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.ICON_ONLY || isSplitStatusTile) {
                            if (rotateLabel) {
                                RotatedVerticalLabel(
                                    text = dynamicLabel,
                                    fontSize = fittedFontSp,
                                    fontWeight = if (isSplitActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSplitStatusTile) dotColor else textColor,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            } else {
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
                            Spacer(Modifier.width(if (isNarrow) 5.dp else 6.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.TEXT_ONLY && !isSplitStatusTile) {
                            if (isBrandAppTile) {
                                TvAppOriginalIcon(
                                    appName = dynamicLabel,
                                    localIconPath = cachedAppIconPath,
                                    actionOrPackage = item.action,
                                    size = iconDp.coerceIn(20.dp, 28.dp),
                                    cornerRadius = 6.dp,
                                    accentHex = item.accentColorHex,
                                    modifier = Modifier.graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                                )
                            } else {
                                Icon(
                                    imageVector = if (isInputTile) Icons.AutoMirrored.Rounded.Input else canvasIconForKey(item.iconKey),
                                    contentDescription = dynamicLabel,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(iconDp)
                                        .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                                )
                            }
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
        val sp = JaasTheme.surfaceParams
        val proj = sp.buttonProjection.coerceIn(0f, 1f)
        val shadowAmt = sp.buttonShadow.coerceIn(0f, 1f)
        val frost = sp.buttonFrost.coerceIn(0f, 1f)
        val opacity = sp.buttonOpacity.coerceIn(0.20f, 1.0f)
        val isPlainFlatTheme = sp.isVisuallyFlat
        val okFlatFill = if (colors.isDark) {
            blendLightGlass(colors.buttonSurface, themeAccent, 0.22f)
        } else {
            blendLightGlass(colors.buttonSurface, colors.accent, 0.14f)
        }.copy(alpha = opacity)
        val okFlatFg = if (colors.isDark) colors.textPrimary else {
            if (colors.accent.luminance() > 0.35f) lerp(colors.accent, Color(0xFF0F172A), 0.50f)
            else colors.accent
        }
        val okShadowScale = (shadowAmt / 0.45f).coerceIn(0f, 2.0f)
        val okElevDp = ((if (isLightGlass) 8f else 7f) * okShadowScale).coerceIn(0f, 18f).dp
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(okSize)
                .then(
                    when {
                        isPlainFlatTheme -> Modifier
                            .clip(CircleShape)
                            .background(okFlatFill)
                            .border(1.dp, colors.accent.copy(alpha = if (colors.isDark) 0.52f else 0.42f), CircleShape)
                        isLightGlass -> Modifier
                            .then(
                                if (shadowAmt > 0.01f) {
                                    Modifier
                                        .shadow(okElevDp, CircleShape, ambientColor = colors.accent.copy(alpha = 0.24f), spotColor = colors.shadow)
                                        .shadow((okElevDp.value * 0.35f).dp, CircleShape, ambientColor = Color(0x2A102620), spotColor = Color(0x2A102620))
                                } else {
                                    Modifier
                                },
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        colors.buttonElevated.copy(alpha = (0.54f + 0.36f * frost) * opacity.coerceAtLeast(0.4f)),
                                        colors.okSurface.copy(alpha = (0.38f + 0.32f * frost) * opacity.coerceAtLeast(0.4f)),
                                    ),
                                    center = Offset.Unspecified,
                                ),
                            )
                            .border(
                                1.25.dp,
                                Brush.linearGradient(
                                    colors = listOf(
                                        lerp(colors.buttonBorder, Color.White, proj).copy(alpha = 0.45f + 0.53f * proj),
                                        colors.accent.copy(alpha = 0.28f + 0.14f * proj),
                                        lerp(colors.buttonBorder, Color.White, proj).copy(alpha = 0.42f + 0.34f * proj),
                                    ),
                                ),
                                CircleShape,
                            )
                        else -> Modifier
                            .then(
                                if (shadowAmt > 0.01f) {
                                    Modifier.shadow(okElevDp, CircleShape, ambientColor = themeAccent.copy(alpha = 0.30f), spotColor = Color(0x99000000))
                                } else {
                                    Modifier
                                },
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        themeAccent.copy(alpha = ((0.22f + 0.20f * frost) * opacity).coerceIn(0.10f, 0.72f)),
                                        themeAccent.copy(alpha = ((0.12f + 0.14f * frost) * opacity).coerceIn(0.06f, 0.55f)),
                                    ),
                                ),
                            )
                            .border(
                                1.25.dp,
                                Brush.linearGradient(
                                    colors = listOf(
                                        lerp(colors.buttonBorder, Color.White.copy(alpha = 0.72f), proj),
                                        themeAccent.copy(alpha = 0.45f + 0.15f * proj),
                                        lerp(colors.buttonBorder, Color.White.copy(alpha = 0.35f), proj),
                                    ),
                                ),
                                CircleShape,
                            )
                    },
                )
                .then(if (!isEditMode) Modifier.jaasSpringPress(scaleDown = 0.92f) else Modifier)
                .clickable {
                    if (isEditMode) onSelectTile()
                    else {
                        performJaasHaptic(view, vibrationEnabled, JaasHapticType.CONFIRM, hapticIntensity)
                        onCommand(RemoteCommand.OK, KeyAction.TAP)
                    }
                }
                .testTag("dpad_center_ok"),
        ) {
            if (isLightGlass && proj > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.86f * proj),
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
                color = when {
                    isPlainFlatTheme -> okFlatFg
                    isLightGlass -> colors.accent
                    else -> themeText
                },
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
