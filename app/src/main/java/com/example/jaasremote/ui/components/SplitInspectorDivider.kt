package com.example.jaasremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.computeEditPreviewFitScale
import com.example.ui.theme.JaasTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SplitRatioPreset(
    val label: String,
    val fraction: Float,
    val tag: String,
)

private val SPLIT_RATIO_PRESETS = listOf(
    SplitRatioPreset("S", 0.30f, "split_preset_s"),
    SplitRatioPreset("M", 0.40f, "split_preset_m"),
    SplitRatioPreset("L", 0.55f, "split_preset_l"),
)

/**
 * Draggable One UI 8.5 frosted divider bar separating the full Remote Canvas pane
 * and the docked Split-Screen Inspector pane with zero overlapping elements and zero blur.
 */
@Composable
fun SplitInspectorDivider(
    isVerticalSplit: Boolean,
    inspectorOnStart: Boolean,
    isCollapsed: Boolean,
    splitFraction: Float,
    accent: Color,
    onDragStart: () -> Unit,
    onDragDeltaPx: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onSelectPreset: (Float) -> Unit,
    onSwapSide: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleCollapsed: () -> Unit,
    vibrationEnabled: Boolean = true,
    hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val view = LocalView.current
    val surfaceFill = colors.surface.copy(alpha = if (colors.isDark) 0.90f else 0.94f)
    val borderColor = accent.copy(alpha = if (colors.isDark) 0.36f else 0.28f)
    val shape = RoundedCornerShape(16.dp)

    val chevronRotation by animateFloatAsState(
        targetValue = if (isVerticalSplit) {
            when {
                !inspectorOnStart && !isCollapsed -> 0f
                !inspectorOnStart && isCollapsed -> 180f
                inspectorOnStart && !isCollapsed -> 180f
                else -> 0f
            }
        } else {
            when {
                !inspectorOnStart && !isCollapsed -> 0f
                !inspectorOnStart && isCollapsed -> 180f
                inspectorOnStart && !isCollapsed -> 180f
                else -> 0f
            }
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "split_chevron_rotation",
    )

    if (isVerticalSplit) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .shadow(4.dp, shape, spotColor = Color.Black.copy(alpha = 0.14f))
                .clip(shape)
                .background(surfaceFill)
                .border(1.dp, borderColor, shape)
                .pointerInput(isVerticalSplit, inspectorOnStart, isCollapsed) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                            onDragStart()
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            onDragDeltaPx(dragAmount)
                        },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd,
                    )
                }
                .testTag("split_inspector_divider"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Slim dedicated top drag strip — standalone 28x3 pill with zero overlap
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .padding(top = 3.dp)
                    .semantics { contentDescription = "Drag to resize inspector" }
                    .testTag("edit_panel_drag_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 28.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(colors.textSecondary.copy(alpha = 0.45f)),
                )
            }

            // Tight single controls row (~32dp) directly below -> ~42dp total height
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .padding(start = 6.dp, end = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: compact S | M | L split ratio pills (26dp high, 11sp, zero clipping)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SPLIT_RATIO_PRESETS.forEach { preset ->
                        val active = !isCollapsed && abs(splitFraction - preset.fraction) < 0.045f
                        SplitRatioChip(
                            label = preset.label,
                            selected = active,
                            accent = accent,
                            onClick = {
                                performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                                onSelectPreset(preset.fraction)
                            },
                            modifier = Modifier.testTag(preset.tag),
                        )
                    }
                }

                // Right: compact 32dp Swap Side, Orientation, and Collapse/Expand actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    CompactDividerAction(
                        contentDescription = if (inspectorOnStart) "Move inspector to bottom" else "Move inspector to top",
                        onClick = {
                            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                            onSwapSide()
                        },
                        modifier = Modifier.testTag("edit_panel_dock_flip_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    CompactDividerAction(
                        contentDescription = "Switch to side-by-side split",
                        onClick = {
                            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                            onToggleOrientation()
                        },
                        modifier = Modifier.testTag("split_orientation_toggle_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewColumn,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }

                    CompactDividerAction(
                        contentDescription = if (isCollapsed) "Expand inspector" else "Collapse inspector",
                        onClick = {
                            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                            onToggleCollapsed()
                        },
                        modifier = Modifier.testTag("edit_panel_collapse_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }
        }
    } else {
        // Horizontal side-by-side split divider strip
        Column(
            modifier = modifier
                .fillMaxHeight()
                .width(50.dp)
                .shadow(4.dp, shape, spotColor = Color.Black.copy(alpha = 0.14f))
                .clip(shape)
                .background(surfaceFill)
                .border(1.dp, borderColor, shape)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp)
                .testTag("split_inspector_divider"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Standalone drag grip handle in its own top zone
            Box(
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .height(44.dp)
                    .pointerInput(isVerticalSplit, inspectorOnStart, isCollapsed) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                                onDragStart()
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                onDragDeltaPx(dragAmount)
                            },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd,
                        )
                    }
                    .semantics { contentDescription = "Drag to resize inspector" }
                    .testTag("edit_panel_drag_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(colors.textSecondary.copy(alpha = 0.45f)),
                )
            }

            // Stacked S / M / L chips with zero clipping
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SPLIT_RATIO_PRESETS.forEach { preset ->
                    val active = !isCollapsed && abs(splitFraction - preset.fraction) < 0.045f
                    SplitRatioChip(
                        label = preset.label,
                        selected = active,
                        accent = accent,
                        onClick = {
                            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                            onSelectPreset(preset.fraction)
                        },
                        modifier = Modifier.testTag(preset.tag),
                    )
                }
            }

            // Swap / Orientation / Collapse icon actions
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                IconButton(
                    onClick = {
                        performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                        onSwapSide()
                    },
                    modifier = Modifier.testTag("edit_panel_dock_flip_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = if (inspectorOnStart) "Move inspector to right" else "Move inspector to left",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = {
                        performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                        onToggleOrientation()
                    },
                    modifier = Modifier.testTag("split_orientation_toggle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewAgenda,
                        contentDescription = "Switch to top/bottom split",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = {
                        performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                        onToggleCollapsed()
                    },
                    modifier = Modifier.testTag("edit_panel_collapse_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowRight,
                        contentDescription = if (isCollapsed) "Expand inspector" else "Collapse inspector",
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDividerAction(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        content()
    }
}

@Composable
private fun SplitRatioChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f) else colors.buttonSurface.copy(alpha = 0.55f),
        label = "split_ratio_bg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) accent else colors.textSecondary,
        label = "split_ratio_fg",
    )
    val borderCol = if (selected) accent.copy(alpha = 0.55f) else colors.buttonBorder.copy(alpha = 0.45f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .jaasSpringPress()
            .height(26.dp)
            .widthIn(min = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 12.sp),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Measures [content] at full natural width and unbounded height, then scales it
 * proportionally via GPU [placeWithLayer] so the entire remote preview fits inside
 * [availableHeightPx] (clamped to [minScale]..1f) while reporting its true scaled
 * height to parent scrolling and keeping Compose pointer hit-testing exact.
 */
@Composable
fun ScaledRemotePreview(
    availableHeightPx: Float,
    minScale: Float = 0.45f,
    onScaleComputed: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val measurable = measurables.firstOrNull() ?: return@Layout layout(0, 0) {}
        val fullWidth = constraints.maxWidth.coerceAtLeast(1)
        val placeable = measurable.measure(
            constraints.copy(
                minWidth = fullWidth,
                maxWidth = fullWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )
        val scale = computeEditPreviewFitScale(
            availableHeightPx = availableHeightPx,
            contentHeightPx = placeable.height.toFloat(),
            availableWidthPx = fullWidth.toFloat(),
            contentWidthPx = placeable.width.toFloat(),
            minScale = minScale,
        )
        onScaleComputed(scale)
        val scaledW = placeable.width * scale
        val scaledH = (placeable.height * scale).roundToInt().coerceAtLeast(1)
        val translationX = ((fullWidth - scaledW) / 2f).coerceAtLeast(0f)
        layout(fullWidth, scaledH) {
            placeable.placeWithLayer(x = 0, y = 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
                this.translationX = translationX
            }
        }
    }
}
