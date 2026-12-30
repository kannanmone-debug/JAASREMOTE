package com.example.jaasremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.UiStyle
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.blendLightGlass
import kotlin.math.ceil

/**
 * Unified surface modifier rendering all 10 [RemoteCanvasAppearance] finishes strictly via
 * Compose `Brush` gradients, crisp borders, micro-textures, and exact-shape shadows — ZERO `Modifier.blur()`.
 */
@Composable
fun Modifier.remoteAppearanceSurface(
    appearance: RemoteCanvasAppearance,
    shape: Shape,
    uiStyle: UiStyle,
    customization: RemoteCustomizationConfig,
    opacity: Float = 1f,
    accentColor: Color = JaasTheme.colors.accent,
    tintOverride: Color? = null,
    isSelected: Boolean = false,
    isActive: Boolean = false,
    pressed: Boolean = false,
    borderWidth: Dp = if (isSelected) 2.dp else if (isActive) 1.5.dp else 1.dp,
): Modifier {
    val colors = JaasTheme.colors
    val isDark = colors.isDark
    val sp = JaasTheme.surfaceParams
    val liveFlat = sp.isVisuallyFlat
    val effectiveAppearance = when {
        appearance == RemoteCanvasAppearance.PLAIN_FLAT && liveFlat -> RemoteCanvasAppearance.PLAIN_FLAT
        appearance == RemoteCanvasAppearance.PLAIN_FLAT -> RemoteCanvasAppearance.LIQUID_GLASS
        appearance == RemoteCanvasAppearance.SOLID && liveFlat -> RemoteCanvasAppearance.PLAIN_FLAT
        appearance == RemoteCanvasAppearance.SOLID && (uiStyle == UiStyle.LIQUID_GLASS || sp.buttonProjection > 0.02f) ->
            RemoteCanvasAppearance.LIQUID_GLASS
        else -> appearance
    }
    val safeOpacity = (opacity * sp.buttonOpacity).coerceIn(0.20f, 1f)
    val baseSurface = tintOverride ?: colors.buttonSurface
    val selectionBorder = if (isSelected) colors.accent else if (isActive) accentColor else null

    return when (effectiveAppearance) {
        RemoteCanvasAppearance.PLAIN_FLAT -> {
            val solidBase = Color(colors.buttonSurface.red, colors.buttonSurface.green, colors.buttonSurface.blue, 1f)
            val fill = when {
                isActive -> blendLightGlass(solidBase, accentColor, if (isDark) 0.24f else 0.14f)
                tintOverride != null -> blendLightGlass(
                    solidBase,
                    Color(tintOverride.red, tintOverride.green, tintOverride.blue, 1f),
                    if (pressed) 0.26f else 0.15f,
                )
                pressed -> colors.buttonElevated
                else -> solidBase
            }.copy(alpha = safeOpacity)
            val borderCol = selectionBorder ?: when {
                tintOverride != null -> tintOverride.copy(alpha = if (isDark) 0.44f else 0.32f)
                else -> colors.buttonBorder
            }
            this
                .clip(shape)
                .background(fill)
                .border(borderWidth, borderCol, shape)
        }

        RemoteCanvasAppearance.LIQUID_GLASS -> this.iosLiquidGlassSurface(
            shape = shape,
            transparency = (customization.buttonTransparency * safeOpacity).coerceIn(0.15f, 0.92f),
            glassBlurDp = customization.glassBlurDp,
            glowIntensity = customization.glowIntensity,
            tintOverride = when {
                tintOverride != null -> tintOverride.copy(alpha = if (isDark) 0.22f else 0.18f)
                isActive -> accentColor.copy(alpha = if (isDark) 0.24f else 0.18f)
                else -> null
            },
            borderOverride = selectionBorder,
            accentColor = accentColor,
            pressed = pressed,
            isActive = isActive,
            borderWidth = borderWidth,
        )

        RemoteCanvasAppearance.SOLID -> {
            val fill = when {
                pressed -> if (isActive || tintOverride != null) accentColor.copy(alpha = if (isDark) 0.28f else 0.22f) else colors.buttonElevated
                isActive -> accentColor.copy(alpha = (0.18f * safeOpacity).coerceIn(0.12f, 0.42f))
                tintOverride != null -> tintOverride.copy(alpha = if (isDark) 0.20f else 0.14f)
                else -> baseSurface.copy(alpha = safeOpacity)
            }
            val borderCol = selectionBorder ?: when {
                tintOverride != null -> tintOverride.copy(alpha = if (isDark) 0.48f else 0.36f)
                customization.glowIntensity > 0.65f -> accentColor.copy(alpha = (0.28f + 0.35f * customization.glowIntensity).coerceIn(0.25f, 0.68f))
                else -> colors.buttonBorder
            }
            val elevDp = (sp.buttonShadow / 0.45f * (if (pressed) 1.5f else 3.5f)).coerceIn(0f, 10f).dp
            this
                .then(
                    if (sp.buttonShadow <= 0.01f) Modifier
                    else Modifier.shadow(elevation = elevDp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow),
                )
                .clip(shape)
                .background(fill)
                .border(borderWidth, borderCol, shape)
        }

        RemoteCanvasAppearance.OUTLINE -> {
            val borderCol = selectionBorder ?: accentColor.copy(alpha = if (pressed) 0.95f else 0.80f)
            val fill = if (pressed || isActive) accentColor.copy(alpha = if (isDark) 0.18f else 0.12f) else colors.surface.copy(alpha = 0.08f)
            this
                .alpha(safeOpacity)
                .clip(shape)
                .background(fill)
                .border(borderWidth.coerceAtLeast(1.25.dp), borderCol, shape)
        }

        RemoteCanvasAppearance.MINIMAL -> {
            val borderCol = selectionBorder ?: if (pressed) accentColor.copy(alpha = 0.40f) else Color.Transparent
            val fill = if (pressed || isActive) accentColor.copy(alpha = 0.14f) else Color.Transparent
            this
                .alpha(safeOpacity)
                .clip(shape)
                .background(fill)
                .border(if (selectionBorder != null) borderWidth else 0.dp, borderCol, shape)
        }

        RemoteCanvasAppearance.NEUMORPHIC -> {
            val neuBase = if (isDark) Color(0xFF1F2532) else Color(0xFFE7ECF4)
            val topLight = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.90f)
            val bottomDark = if (isDark) Color.Black.copy(alpha = 0.56f) else Color(0xFF9AA8BE).copy(alpha = 0.48f)
            val brush = if (pressed) {
                Brush.linearGradient(listOf(bottomDark.copy(alpha = 0.35f), neuBase, topLight.copy(alpha = 0.45f)))
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        if (isDark) Color(0xFF283042) else Color(0xFFF4F7FC),
                        neuBase,
                        if (isDark) Color(0xFF161B25) else Color(0xFFD5DCE8),
                    ),
                )
            }
            val borderBrush = selectionBorder?.let { Brush.linearGradient(listOf(it, it)) }
                ?: Brush.linearGradient(listOf(topLight, Color.Transparent, bottomDark))
            this
                .alpha(safeOpacity)
                .shadow(
                    elevation = if (pressed) 1.dp else 7.dp,
                    shape = shape,
                    ambientColor = topLight,
                    spotColor = bottomDark,
                )
                .clip(shape)
                .background(brush)
                .border(borderWidth.coerceAtLeast(1.dp), borderBrush, shape)
        }

        RemoteCanvasAppearance.BRUSHED_METAL -> {
            val metalBrush = if (isDark) {
                Brush.verticalGradient(
                    listOf(Color(0xFF4A5260), Color(0xFF343B46), Color(0xFF424A57), Color(0xFF262C35)),
                )
            } else {
                Brush.verticalGradient(
                    listOf(Color(0xFFE5EBF2), Color(0xFFCDD5DF), Color(0xFFDFE6EE), Color(0xFFBAC4D0)),
                )
            }
            val rimBrush = selectionBorder?.let { Brush.linearGradient(listOf(it, it)) }
                ?: Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.42f else 0.90f),
                        Color(0xFF7B8594).copy(alpha = 0.45f),
                        Color.Black.copy(alpha = 0.28f),
                    ),
                )
            this
                .alpha(safeOpacity)
                .shadow(elevation = if (pressed) 2.dp else 5.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
                .clip(shape)
                .background(metalBrush)
                .drawBehind {
                    // Fine horizontal brushed-aluminum micro-grain lines
                    val lineCol = if (isDark) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.035f)
                    val step = 3.dp.toPx().coerceAtLeast(2f)
                    var y = 0f
                    while (y < size.height) {
                        drawLine(lineCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                    if (pressed) {
                        drawRect(accentColor.copy(alpha = 0.14f))
                    }
                }
                .border(borderWidth, rimBrush, shape)
        }

        RemoteCanvasAppearance.NEON_CYBER -> {
            val coreFill = if (isDark) Color(0xFF0A0F1D) else Color(0xFF10192D)
            val glowAlpha = if (pressed) 0.95f else 0.78f
            val borderCol = selectionBorder ?: accentColor.copy(alpha = glowAlpha)
            this
                .alpha(safeOpacity)
                .shadow(
                    elevation = if (pressed) 10.dp else 8.dp,
                    shape = shape,
                    ambientColor = accentColor.copy(alpha = 0.75f),
                    spotColor = accentColor.copy(alpha = 0.85f),
                )
                .clip(shape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (pressed) 0.30f else 0.16f),
                            coreFill,
                        ),
                    ),
                )
                .drawWithContent {
                    // Subtle neon inner rim bloom (zero blur)
                    drawRect(
                        Brush.verticalGradient(
                            colors = listOf(accentColor.copy(alpha = 0.18f), Color.Transparent, accentColor.copy(alpha = 0.14f)),
                        ),
                    )
                    drawContent()
                }
                .border(borderWidth.coerceAtLeast(1.5.dp), borderCol, shape)
        }

        RemoteCanvasAppearance.CERAMIC_GLOSS -> {
            val topCol = if (isDark) Color(0xFF333947) else Color(0xFFFFFFFF)
            val midCol = if (isDark) Color(0xFF202530) else Color(0xFFF1F5FA)
            val botCol = if (isDark) Color(0xFF151922) else Color(0xFFDCE4EF)
            val rimCol = selectionBorder ?: if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.92f)
            this
                .alpha(safeOpacity)
                .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topCol, midCol, botCol)))
                .drawWithContent {
                    // Upper crisp curved specular gloss cap
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.22f else 0.78f),
                                Color.White.copy(alpha = if (isDark) 0.05f else 0.20f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = (size.height * 0.44f).coerceAtLeast(1f),
                        ),
                    )
                    if (pressed) drawRect(accentColor.copy(alpha = 0.15f))
                    drawContent()
                }
                .border(borderWidth, rimCol, shape)
        }

        RemoteCanvasAppearance.CARBON_MATTE -> {
            val baseDark = if (isDark) Color(0xFF171A21) else Color(0xFF262B34)
            val weaveLight = Color.White.copy(alpha = 0.055f)
            val borderCol = selectionBorder ?: if (isActive) accentColor else Color.White.copy(alpha = 0.14f)
            this
                .alpha(safeOpacity)
                .shadow(elevation = if (pressed) 1.dp else 4.dp, shape = shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(baseDark)
                .drawBehind {
                    // Diagonal carbon-fiber weave pattern
                    val cell = 6.dp.toPx().coerceAtLeast(4f)
                    val cols = ceil(size.width / cell).toInt()
                    val rows = ceil(size.height / cell).toInt()
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            if ((r + c) % 2 == 0) {
                                drawRect(
                                    color = weaveLight,
                                    topLeft = Offset(c * cell, r * cell),
                                    size = androidx.compose.ui.geometry.Size(cell * 0.55f, cell * 0.55f),
                                )
                            }
                        }
                    }
                    if (pressed) drawRect(accentColor.copy(alpha = 0.18f))
                }
                .border(borderWidth, borderCol, shape)
        }

        RemoteCanvasAppearance.RETRO_RUBBER -> {
            val bodyTop = if (isDark) Color(0xFF3E3B39) else Color(0xFFD6CEC2)
            val bodyBot = if (isDark) Color(0xFF2B2826) else Color(0xFFB7ADA0)
            val borderCol = selectionBorder ?: if (isDark) Color(0xFF5A5450) else Color(0xFF8C8174)
            this
                .alpha(safeOpacity)
                .shadow(elevation = if (pressed) 1.dp else 5.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.45f))
                .clip(shape)
                .background(Brush.verticalGradient(listOf(bodyTop, bodyBot)))
                .drawWithContent {
                    // Soft-touch matte inner bevel lip
                    drawRect(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                        ),
                    )
                    if (pressed) drawRect(Color.Black.copy(alpha = 0.12f))
                    drawContent()
                }
                .border(borderWidth.coerceAtLeast(1.2.dp), borderCol, shape)
        }
    }
}

/**
 * Returns WCAG-safe foreground tint for icons/text sitting on top of [appearance] surfaces,
 * automatically flipping dark-toned materials (Neon Cyber, Carbon Matte) to crisp light ink.
 */
@Composable
fun resolveAppearanceContentColor(
    appearance: RemoteCanvasAppearance,
    fallback: Color,
    accentOverride: Color? = null,
): Color {
    if (accentOverride != null) {
        return if (appearance == RemoteCanvasAppearance.CARBON_MATTE || appearance == RemoteCanvasAppearance.NEON_CYBER) {
            if (accentOverride.luminance() < 0.18f) Color(0xFFF1F5F9) else accentOverride
        } else {
            accentOverride
        }
    }
    return when (appearance) {
        RemoteCanvasAppearance.NEON_CYBER -> Color(0xFFEAF6FF)
        RemoteCanvasAppearance.CARBON_MATTE -> Color(0xFFF1F5F9)
        RemoteCanvasAppearance.NEUMORPHIC -> if (JaasTheme.isDark) Color(0xFFEBF0F7) else Color(0xFF1A2233)
        RemoteCanvasAppearance.RETRO_RUBBER -> if (JaasTheme.isDark) Color(0xFFF5EFE6) else Color(0xFF26211D)
        RemoteCanvasAppearance.BRUSHED_METAL -> if (JaasTheme.isDark) Color(0xFFF3F6FA) else Color(0xFF1A212C)
        RemoteCanvasAppearance.CERAMIC_GLOSS -> if (JaasTheme.isDark) Color(0xFFF5F7FB) else Color(0xFF141B29)
        else -> fallback
    }
}

/** Compact visual mini swatch chip used inside Edit Mode -> Style tab for picking the 10 surfaces. */
@Composable
fun SurfaceStyleSwatchChip(
    appearance: RemoteCanvasAppearance,
    selected: Boolean,
    accent: Color,
    customization: RemoteCustomizationConfig,
    uiStyle: UiStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val chipShape = RoundedCornerShape(12.dp)
    val swatchShape = RoundedCornerShape(6.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .height(48.dp)
            .clip(chipShape)
            .background(if (selected) accent.copy(alpha = 0.20f) else colors.surfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else colors.buttonBorder,
                shape = chipShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag("appearance_chip_${appearance.name.lowercase()}"),
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .remoteAppearanceSurface(
                    appearance = appearance,
                    shape = swatchShape,
                    uiStyle = uiStyle,
                    customization = customization,
                    accentColor = accent,
                    borderWidth = 1.dp,
                ),
        )
        Text(
            text = appearance.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) accent else colors.textPrimary,
            maxLines = 1,
        )
    }
}
