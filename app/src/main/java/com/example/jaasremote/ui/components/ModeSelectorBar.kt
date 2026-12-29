package com.example.jaasremote.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.theme.MintAccentFillBottom
import com.example.ui.theme.MintAccentFillTop
import com.example.ui.theme.MintActiveInk
import com.example.ui.theme.MintSecondaryInk
import com.example.ui.theme.MintShadow
import com.example.ui.theme.MintTabCapsule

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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = if (config.size == ModeBarSize.SLIM) 2.dp else 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            visibleModes.forEach { mode ->
                val tabSelected = mode == activeMode
                val isLightMode = !colors.isDark
                val bgColor by animateColorAsState(
                    targetValue = if (tabSelected) {
                        if (colors.isDark) colors.accent.copy(alpha = 0.20f) else colors.buttonElevated
                    } else {
                        Color.Transparent
                    },
                    label = "mode_pill_bg_${mode.name}",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (tabSelected) colors.accent else colors.textSecondary,
                    label = "mode_pill_fg_${mode.name}",
                )
                val interactionSource = remember { MutableInteractionSource() }
                val iconTint = if (tabSelected) colors.accent else colors.textSecondary

                val itemMod = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 48.dp, minHeight = tabMinHeight)
                    .then(
                        if (tabSelected && isLightMode) {
                            Modifier
                                .shadow(6.dp, innerTabShape, ambientColor = colors.accent.copy(alpha = 0.22f), spotColor = colors.shadow)
                                .clip(innerTabShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            colors.buttonElevated.copy(alpha = 0.72f),
                                            colors.okSurface.copy(alpha = 0.56f),
                                        ),
                                    ),
                                )
                                .border(
                                    1.25.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.96f),
                                            colors.accent.copy(alpha = 0.34f),
                                            Color.White.copy(alpha = 0.74f),
                                        ),
                                    ),
                                    innerTabShape,
                                )
                        } else {
                            Modifier
                                .clip(innerTabShape)
                                .background(bgColor)
                        },
                    )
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
                            tint = iconTint,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = mode.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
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
                                tint = iconTint,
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
        RemoteCanvasAppearance.SOLID,
        RemoteCanvasAppearance.LIQUID_GLASS -> {
            if (!colors.isDark) {
                Box(
                    modifier = outerMod
                        .shadow(5.dp, shape, ambientColor = colors.accent.copy(alpha = 0.14f), spotColor = colors.shadow)
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    colors.divider.copy(alpha = 0.36f),
                                ),
                            ),
                        )
                        .border(
                            1.25.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    colors.accent.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.68f),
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
