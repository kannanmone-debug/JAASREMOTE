package com.example.jaasremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.BarShapeOption
import com.example.jaasremote.domain.model.ModeBarSize
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.ModeTabDisplayStyle
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.domain.model.UiStyle
import com.example.ui.theme.JaasTheme

/**
 * Compact 5-mode segmented selector shared by Classic and Liquid Glass themes.
 * Supports configurable visible tabs, display style (Icon+Text / Icon / Text), size, shape, and style.
 */
@Composable
fun ModeSelectorBar(
    activeMode: RemoteMode,
    surfaceStyle: RemoteSurfaceStyle,
    vibrationEnabled: Boolean,
    onSelectMode: (RemoteMode) -> Unit,
    modifier: Modifier = Modifier,
    showMediaTab: Boolean = false,
    showNumpadTab: Boolean = false,
    config: ModeTabBarConfig = ModeTabBarConfig(),
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onEditTap: (() -> Unit)? = null,
) {
    if (!config.visible && !isEditMode) return

    val visibleModes = remember(
        config.showRemoteTab,
        config.showKeysTab,
        config.showTouchTab,
        showMediaTab,
        showNumpadTab,
    ) {
        RemoteMode.visibleModes(
            showRemoteTab = config.showRemoteTab,
            showKeysTab = config.showKeysTab,
            showTouchTab = config.showTouchTab,
            showMediaTab = showMediaTab,
            showNumpadTab = showNumpadTab,
        )
    }
    val view = LocalView.current
    val colors = JaasTheme.colors
    val shape = when (config.shape) {
        BarShapeOption.PILL -> RoundedCornerShape(26.dp)
        BarShapeOption.ROUNDED -> RoundedCornerShape(14.dp)
        BarShapeOption.SQUARE -> RoundedCornerShape(6.dp)
    }
    val innerTabShape = when (config.shape) {
        BarShapeOption.PILL -> RoundedCornerShape(20.dp)
        BarShapeOption.ROUNDED -> RoundedCornerShape(11.dp)
        BarShapeOption.SQUARE -> RoundedCornerShape(4.dp)
    }
    val tabMinHeight = when (config.size) {
        ModeBarSize.SLIM -> 36.dp
        ModeBarSize.NORMAL -> 36.dp
        ModeBarSize.LARGE -> 48.dp
    }
    val effectiveStyle = surfaceStyle.copy(
        isGlass = config.appearance == RemoteCanvasAppearance.LIQUID_GLASS ||
            (config.appearance == RemoteCanvasAppearance.SOLID && surfaceStyle.isGlass),
    )

    if (!config.visible && isEditMode) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .alpha(0.65f)
                .clip(shape)
                .background(colors.buttonSurface.copy(alpha = 0.35f))
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accent else colors.buttonBorder,
                    shape = shape,
                )
                .clickable { onEditTap?.invoke() }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("mode_selector_bar"),
        ) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = "Mode bar hidden",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Mode Tabs Bar (Hidden) — Tap to show",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    @Composable
    fun TabsRow() {
        val density = LocalDensity.current
        val activeIndex = visibleModes.indexOf(activeMode).coerceAtLeast(0)
        val slotGap = 4.dp
        val vertPad = if (config.size == ModeBarSize.SLIM) 2.dp else 3.dp
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = vertPad),
        ) {
            val count = visibleModes.size.coerceAtLeast(1)
            val totalGap = slotGap * (count - 1)
            val slotWidth = ((maxWidth - totalGap) / count).coerceAtLeast(1.dp)
            val targetOffsetX = with(density) { ((slotWidth + slotGap) * activeIndex).toPx() }
            val animatedOffsetX by animateFloatAsState(
                targetValue = targetOffsetX,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "mode_sliding_pill_x",
            )
            val pillHeight = tabMinHeight + if (config.size == ModeBarSize.SLIM) 4.dp else 8.dp
            val sp = JaasTheme.surfaceParams
            val pillProj = sp.buttonProjection.coerceIn(0f, 1f)
            val pillShadow = sp.buttonShadow.coerceIn(0f, 1f)
            val pillOpacity = sp.buttonOpacity.coerceIn(0.20f, 1f)
            val isPlainFlatTheme = sp.isVisuallyFlat || config.appearance == RemoteCanvasAppearance.PLAIN_FLAT
            // Sliding active pill gliding smoothly on GPU translationX
            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .height(pillHeight)
                    .graphicsLayer { translationX = animatedOffsetX }
                    .then(
                        if (isPlainFlatTheme) {
                            Modifier
                                .clip(innerTabShape)
                                .background(colors.accent.copy(alpha = pillOpacity.coerceAtLeast(0.55f)))
                                .border(0.dp, Color.Transparent, innerTabShape)
                        } else {
                            Modifier
                                .then(
                                    if (pillShadow > 0.01f) {
                                        Modifier.shadow(
                                            elevation = ((6f * pillShadow / 0.45f).coerceIn(0f, 14f)).dp,
                                            shape = innerTabShape,
                                            ambientColor = if (colors.isDark) Color.White.copy(alpha = 0.22f) else colors.accent.copy(alpha = 0.22f),
                                            spotColor = colors.shadow,
                                        )
                                    } else Modifier,
                                )
                                .clip(innerTabShape)
                                .background(
                                    if (colors.isDark) {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = (0.94f * pillOpacity.coerceAtLeast(0.45f)).coerceIn(0.4f, 0.98f)),
                                                Color.White.copy(alpha = (0.86f * pillOpacity.coerceAtLeast(0.45f)).coerceIn(0.35f, 0.95f)),
                                            ),
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = (0.97f * pillOpacity.coerceAtLeast(0.45f)).coerceIn(0.4f, 0.99f)),
                                                colors.okSurface.copy(alpha = (0.93f * pillOpacity.coerceAtLeast(0.45f)).coerceIn(0.35f, 0.96f)),
                                            ),
                                        )
                                    },
                                )
                                .border(
                                    width = if (colors.isDark) 1.dp else 1.25.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            lerp(colors.buttonBorder, Color.White.copy(alpha = 0.96f), pillProj),
                                            colors.accent.copy(alpha = (if (colors.isDark) 0.22f else 0.52f) * (0.4f + 0.6f * pillProj)),
                                            lerp(colors.buttonBorder, Color.White.copy(alpha = 0.80f), pillProj),
                                        ),
                                    ),
                                    shape = innerTabShape,
                                )
                        },
                    ),
            )

            // Guarantee crisp high-contrast active text/icon even on bright themes or photo backgrounds
            val lightActiveFg = when {
                colors.accent.luminance() > 0.35f -> lerp(colors.accent, Color(0xFF0F172A), 0.58f)
                colors.accent.luminance() > 0.18f -> lerp(colors.accent, Color(0xFF0F172A), 0.32f)
                else -> colors.accent
            }
            val flatActiveFg = if (colors.accent.luminance() > 0.42f) Color(0xFF0F172A) else Color.White

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(slotGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                visibleModes.forEach { mode ->
                    val tabSelected = mode == activeMode
                    val fgColor by animateColorAsState(
                        targetValue = when {
                            tabSelected && isPlainFlatTheme -> flatActiveFg
                            tabSelected && colors.isDark -> Color(0xFF0F172A)
                            tabSelected -> lightActiveFg
                            else -> colors.textSecondary
                        },
                        label = "mode_pill_fg_${mode.name}",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    val itemMod = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = pillHeight)
                        .jaasSpringPress(scaleDown = 0.94f)
                        .clip(innerTabShape)
                        .semantics {
                            role = Role.Tab
                            selected = tabSelected
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = colors.accent),
                            role = Role.Tab,
                        ) {
                            if (isEditMode && onEditTap != null) {
                                onEditTap()
                            } else if (!tabSelected) {
                                performSafeHaptic(view, vibrationEnabled, strong = false)
                                onSelectMode(mode)
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = if (config.size == ModeBarSize.SLIM) 2.dp else 4.dp)
                        .testTag("mode_tab_${mode.name.lowercase()}")

                    if (config.size == ModeBarSize.SLIM && config.displayStyle == ModeTabDisplayStyle.ICON_AND_TEXT) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = itemMod,
                        ) {
                            Icon(
                                imageVector = modeIcon(mode),
                                contentDescription = mode.label,
                                tint = fgColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = mode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (tabSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = itemMod,
                        ) {
                            if (config.displayStyle != ModeTabDisplayStyle.TEXT_ONLY) {
                                Icon(
                                    imageVector = modeIcon(mode),
                                    contentDescription = mode.label,
                                    tint = fgColor,
                                    modifier = Modifier.size(if (config.displayStyle == ModeTabDisplayStyle.ICON_ONLY) 20.dp else 17.dp),
                                )
                            }
                            if (config.displayStyle != ModeTabDisplayStyle.ICON_ONLY) {
                                Text(
                                    text = mode.shortLabel,
                                    style = if (config.size == ModeBarSize.LARGE) {
                                        MaterialTheme.typography.labelMedium
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    fontWeight = if (tabSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = fgColor,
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

    val outerMod = modifier
        .fillMaxWidth()
        .then(
            if (isEditMode && onEditTap != null) {
                Modifier.border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.accent else colors.accent.copy(alpha = 0.35f),
                    shape = shape,
                )
            } else {
                Modifier
            },
        )
        .testTag("mode_selector_bar")

    when (config.appearance) {
        RemoteCanvasAppearance.OUTLINE -> {
            Box(
                modifier = outerMod
                    .clip(shape)
                    .background(Color.Transparent)
                    .border(1.2.dp, colors.accent.copy(alpha = 0.65f), shape)
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                TabsRow()
            }
        }
        RemoteCanvasAppearance.MINIMAL -> {
            Box(
                modifier = outerMod
                    .clip(shape)
                    .background(Color.Transparent)
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                TabsRow()
            }
        }
        RemoteCanvasAppearance.PLAIN_FLAT -> {
            Box(
                modifier = outerMod
                    .clip(shape)
                    .background(colors.buttonSurface)
                    .border(1.dp, if (isEditMode && isSelected) colors.accent else colors.buttonBorder, shape)
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                TabsRow()
            }
        }
        RemoteCanvasAppearance.SOLID,
        RemoteCanvasAppearance.LIQUID_GLASS -> {
            val spBar = JaasTheme.surfaceParams
            val barOpacity = spBar.buttonOpacity.coerceIn(0.20f, 1f)
            val barProj = spBar.buttonProjection.coerceIn(0f, 1f)
            val barFrost = spBar.buttonFrost.coerceIn(0f, 1f)
            val barShadow = spBar.buttonShadow.coerceIn(0f, 1f)
            if (spBar.isVisuallyFlat) {
                Box(
                    modifier = outerMod
                        .clip(shape)
                        .background(colors.buttonSurface.copy(alpha = barOpacity))
                        .border(1.dp, if (isEditMode && isSelected) colors.accent else colors.buttonBorder, shape)
                        .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
                ) {
                    TabsRow()
                }
            } else if (!colors.isDark) {
                Box(
                    modifier = outerMod
                        .then(
                            if (barShadow > 0.01f) {
                                Modifier.shadow(
                                    ((5f * barShadow / 0.45f).coerceIn(0f, 12f)).dp,
                                    shape,
                                    ambientColor = colors.accent.copy(alpha = 0.14f),
                                    spotColor = colors.shadow,
                                )
                            } else Modifier,
                        )
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = ((0.26f + 0.44f * barFrost) * barOpacity).coerceIn(0.12f, 0.94f)),
                                    colors.divider.copy(alpha = ((0.26f + 0.24f * barFrost) * barOpacity).coerceIn(0.10f, 0.86f)),
                                ),
                            ),
                        )
                        .border(
                            1.25.dp,
                            Brush.linearGradient(
                                listOf(
                                    lerp(colors.buttonBorder, Color.White.copy(alpha = 0.92f), barProj),
                                    colors.accent.copy(alpha = 0.18f * barProj),
                                    lerp(colors.buttonBorder, Color.White.copy(alpha = 0.68f), barProj),
                                ),
                            ),
                            shape,
                        )
                        .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
                ) {
                    TabsRow()
                }
            } else {
                AdaptiveSurfaceBox(
                    surfaceStyle = effectiveStyle,
                    shape = shape,
                    borderColorOverride = if (isEditMode && isSelected) colors.accent else null,
                    modifier = outerMod.then(
                        if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier,
                    ),
                ) {
                    TabsRow()
                }
            }
        }
        RemoteCanvasAppearance.NEUMORPHIC,
        RemoteCanvasAppearance.BRUSHED_METAL,
        RemoteCanvasAppearance.NEON_CYBER,
        RemoteCanvasAppearance.CERAMIC_GLOSS,
        RemoteCanvasAppearance.CARBON_MATTE,
        RemoteCanvasAppearance.RETRO_RUBBER -> {
            Box(
                modifier = outerMod
                    .remoteAppearanceSurface(
                        appearance = config.appearance,
                        shape = shape,
                        uiStyle = if (surfaceStyle.isGlass) UiStyle.LIQUID_GLASS else UiStyle.CLASSIC,
                        customization = RemoteCustomizationConfig(),
                        accentColor = colors.accent,
                        isSelected = isEditMode && isSelected,
                    )
                    .then(if (isEditMode && onEditTap != null) Modifier.clickable { onEditTap() } else Modifier),
            ) {
                TabsRow()
            }
        }
    }
}

private fun modeIcon(mode: RemoteMode): ImageVector = when (mode) {
    RemoteMode.REMOTE -> Icons.Rounded.Gamepad
    RemoteMode.KEYBOARD -> Icons.Rounded.Keyboard
    RemoteMode.TOUCHPAD -> Icons.Rounded.TouchApp
    RemoteMode.MEDIA -> Icons.Rounded.PlayCircle
    RemoteMode.NUMPAD -> Icons.Rounded.Dialpad
}
