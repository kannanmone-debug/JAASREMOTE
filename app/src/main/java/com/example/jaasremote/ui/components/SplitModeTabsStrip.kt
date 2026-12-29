package com.example.jaasremote.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasLabelMode
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasTheme

/** Maps a split mode bar action key to its [RemoteMode] destination. */
fun modeForSplitAction(action: String): RemoteMode? = when (action) {
    RemoteGridEngine.BAR_MODE_REMOTE -> RemoteMode.REMOTE
    RemoteGridEngine.BAR_MODE_KEYS -> RemoteMode.KEYBOARD
    RemoteGridEngine.BAR_MODE_TOUCH -> RemoteMode.TOUCHPAD
    RemoteGridEngine.BAR_MODE_MEDIA -> RemoteMode.MEDIA
    RemoteGridEngine.BAR_MODE_NUMPAD -> RemoteMode.NUMPAD
    else -> null
}

/**
 * Returns visible split mode bar items that occupy the top row (`row == 0`) in Grid view mode
 * so they can be hoisted above `AnimatedContent` and remain identical across all tabs with zero jump.
 *
 * Always returns empty in Edit Mode, Free Canvas mode, or when items span multiple rows / sit below row 0.
 */
fun findTopHoistableSplitModeItems(
    items: List<RemoteCanvasItem>,
    modeTabBarConfig: ModeTabBarConfig,
    canvasLayoutMode: CanvasLayoutMode,
    isEditMode: Boolean,
): List<RemoteCanvasItem> {
    if (!modeTabBarConfig.isSplit || isEditMode || canvasLayoutMode != CanvasLayoutMode.GRID) {
        return emptyList()
    }
    val splitModes = items.filter { !it.isHidden && RemoteGridEngine.isSplitModeAction(it.action) }
    if (splitModes.isEmpty()) return emptyList()
    val allRowZeroSingleHeight = splitModes.all { it.row == 0 && it.rowSpan == 1 }
    if (!allRowZeroSingleHeight) return emptyList()
    return splitModes.sortedBy { it.col }
}

/**
 * Returns the exact visible split mode bar items for rendering above non-Remote tabs
 * (`Keys`, `Touch`, `Media`, `123`) so split customization (shape, appearance, colors,
 * labelMode, height, spacing) is preserved identically across every tab.
 */
fun extractSplitModeItemsForDisplay(
    items: List<RemoteCanvasItem>,
    modeTabBarConfig: ModeTabBarConfig,
    showMediaTab: Boolean,
    showNumpadTab: Boolean,
    isGlassStyle: Boolean,
): List<RemoteCanvasItem> {
    if (!modeTabBarConfig.isSplit) return emptyList()
    val existing = items
        .filter { !it.isHidden && RemoteGridEngine.isSplitModeAction(it.action) }
        .sortedWith(compareBy({ it.row }, { it.col }))
    if (existing.isNotEmpty()) return existing
    return RemoteGridEngine.splitModeBarItems(
        items = emptyList(),
        config = modeTabBarConfig,
        showMediaTab = showMediaTab,
        showNumpadTab = showNumpadTab,
        isGlassStyle = isGlassStyle,
    )
        .filter { !it.isHidden && RemoteGridEngine.isSplitModeAction(it.action) }
        .sortedWith(compareBy({ it.row }, { it.col }))
}

/**
 * Renders the user's customized split `BAR_MODE_*` pills outside `FreeformRemoteCanvas`
 * using the exact same shape, surface finish, typography, icon sizing, and contrast rules
 * as `GridControlTile` inside `FreeformRemoteEditor.kt`.
 */
@Composable
fun SplitModeTabsStrip(
    items: List<RemoteCanvasItem>,
    activeMode: RemoteMode,
    customization: RemoteCustomizationConfig,
    uiStyle: UiStyle,
    gridSpacing: GridSpacingPreset,
    vibrationEnabled: Boolean,
    hapticIntensity: HapticIntensity,
    onSelectMode: (RemoteMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = JaasTheme.colors
    val view = LocalView.current
    val gapVal = RemoteGridEngine.effectiveGridGapDp(gridSpacing, customization)
    val gapDp = gapVal.dp
    val rowHeightDp = remember(items, customization.buttonSizeScale) {
        val safeBtnScale = customization.buttonSizeScale.coerceIn(0.80f, 1.30f)
        val baseFloor = RemoteGridEngine.BASE_ROW_DP * safeBtnScale
        val rawMax = items.maxOfOrNull { item ->
            (item.heightDp * item.overallScale * safeBtnScale)
                .coerceIn(RemoteGridEngine.MIN_BUTTON_HEIGHT_DP, RemoteGridEngine.MAX_BUTTON_HEIGHT_DP * 1.30f)
        } ?: baseFloor
        maxOf(baseFloor, rawMax).coerceIn(38f, 120f).dp
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("split_mode_tabs_strip"),
        horizontalArrangement = Arrangement.spacedBy(gapDp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val targetMode = modeForSplitAction(item.action)
            val isSplitActive = targetMode != null && targetMode == activeMode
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
                isSplitActive -> highContrastActiveFg
                item.accentColorHex != null -> themeAccent
                else -> colors.textPrimary
            }
            val textColor = when {
                item.textColorHex != null -> parseAccentColor(item.textColorHex)
                isSplitActive -> highContrastActiveFg
                else -> colors.textPrimary
            }
            val shape = resolveTileShape(item, customization)
            val borderWidth = if (isSplitActive) 1.5.dp else 1.dp
            val effectiveLabelMode = item.labelMode
            val tagSuffix = targetMode?.name?.lowercase() ?: item.id

            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(item.colSpan.coerceAtLeast(1).toFloat())
                    .height(rowHeightDp)
                    .jaasSpringPress(scaleDown = 0.94f)
                    .remoteAppearanceSurface(
                        appearance = item.appearance,
                        shape = shape,
                        uiStyle = uiStyle,
                        customization = customization,
                        opacity = item.opacity,
                        accentColor = themeAccent,
                        tintOverride = item.accentColorHex?.let { parseAccentColor(it) },
                        isSelected = false,
                        isActive = isSplitActive,
                        borderWidth = borderWidth,
                    )
                    .clickable {
                        if (targetMode != null) {
                            performJaasHaptic(view, vibrationEnabled, JaasHapticType.TAP, hapticIntensity)
                            onSelectMode(targetMode)
                        }
                    }
                    .testTag("split_mode_tab_$tagSuffix"),
            ) {
                val widthDp = maxWidth.value
                val heightDp = maxHeight.value
                val isNarrow = widthDp < 88f
                val stackVertical = (item.orientation == RemoteButtonOrientation.VERTICAL) ||
                    (isNarrow && heightDp >= 56f && effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT)
                val horizPad = if (isNarrow) 5.dp else 8.dp
                val iconDp = (RemoteGridEngine.computeProportionalIconDp(widthDp, heightDp, item.overallScale) *
                    customization.iconSizeScale).coerceIn(14f, 44f).dp
                val baseFontSp = RemoteGridEngine.computeProportionalFontSp(widthDp, heightDp, item.overallScale)
                val fittedFontSp = if (isNarrow && item.label.length >= 6) {
                    (baseFontSp * 0.88f).coerceAtLeast(10f).sp
                } else {
                    baseFontSp.sp
                }
                val iconSpacing = if (isNarrow) 4.dp else 6.dp

                if (stackVertical) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizPad, vertical = 2.dp),
                    ) {
                        if (effectiveLabelMode != RemoteCanvasLabelMode.TEXT_ONLY) {
                            Icon(
                                imageVector = canvasIconForKey(item.iconKey),
                                contentDescription = item.label,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(iconDp)
                                    .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                            )
                        }
                        if (effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT) {
                            Spacer(Modifier.height(2.dp))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.ICON_ONLY) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = fittedFontSp),
                                fontWeight = if (isSplitActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor,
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
                        if (effectiveLabelMode != RemoteCanvasLabelMode.TEXT_ONLY) {
                            Icon(
                                imageVector = canvasIconForKey(item.iconKey),
                                contentDescription = item.label,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(iconDp)
                                    .graphicsLayer { rotationZ = item.rotationDeg.toFloat() },
                            )
                        }
                        if (effectiveLabelMode == RemoteCanvasLabelMode.ICON_AND_TEXT) {
                            Spacer(Modifier.width(iconSpacing))
                        }
                        if (effectiveLabelMode != RemoteCanvasLabelMode.ICON_ONLY) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = fittedFontSp),
                                fontWeight = if (isSplitActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor,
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
