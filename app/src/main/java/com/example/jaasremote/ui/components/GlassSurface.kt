package com.example.jaasremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JaasTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Shared frosted Liquid Glass lens container powered by Haze on API 31+
 * with layered translucent glass fallback on older Android versions.
 * Adapts automatically between Dark Glass and Light Glass palettes.
 */
@Composable
fun GlassLensContainer(
    hazeState: HazeState,
    supportsHardwareBlur: Boolean,
    shape: Shape,
    alpha: Float,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 22.dp,
    tintOverride: Color? = null,
    borderOverride: Color? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = JaasTheme.isDark
    val glass = JaasTheme.glass

    val effectiveAlpha = if (isDark) {
        alpha
    } else {
        // Keep Light Glass frosted-white and luminous — never dark translucent
        (0.55f + alpha * 0.42f).coerceIn(0.55f, 0.92f)
    }

    val hazeModifier = if (supportsHardwareBlur) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = glass.backdropBase,
                blurRadius = blurRadius,
                tint = HazeTint(tintOverride ?: glass.fill.copy(alpha = effectiveAlpha)),
                noiseFactor = if (isDark) 0.08f else 0.03f,
            ),
        )
    } else {
        val fallbackFill = tintOverride ?: glass.fallbackFill.copy(
            alpha = if (isDark) {
                (alpha + 0.35f).coerceIn(0.4f, 0.88f)
            } else {
                (0.76f + alpha * 0.22f).coerceIn(0.76f, 0.96f)
            },
        )
        Modifier.background(fallbackFill)
    }

    val borderBrush = if (borderOverride != null) {
        Brush.linearGradient(listOf(borderOverride, borderOverride.copy(alpha = 0.4f)))
    } else {
        Brush.linearGradient(
            colors = listOf(glass.borderTop, glass.borderBottom),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    val shadowModifier = if (!isDark) {
        Modifier.shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = glass.shadowColor,
            spotColor = glass.shadowColor,
        )
    } else {
        Modifier
    }

    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .then(hazeModifier)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content,
    )
}

/**
 * Theme-adaptive surface styling shared across P2 mode panels so Keyboard,
 * Touchpad, Media, and Number Pad look native in Classic (Light/Dark/AMOLED)
 * and Liquid Glass (Light Glass/Dark Glass).
 */
data class RemoteSurfaceStyle(
    val isGlass: Boolean,
    val hazeState: HazeState? = null,
    val supportsHardwareBlur: Boolean = false,
    val glassAlpha: Float = 0.34f,
    val blurRadiusDp: Int = 22,
)

@Composable
fun AdaptiveSurfaceBox(
    surfaceStyle: RemoteSurfaceStyle,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    pressed: Boolean = false,
    accentHighlight: Color? = null,
    borderColorOverride: Color? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JaasTheme.colors
    val isDark = colors.isDark
    val resolvedAccent = accentHighlight ?: colors.accent

    if (surfaceStyle.isGlass && surfaceStyle.hazeState != null) {
        GlassLensContainer(
            hazeState = surfaceStyle.hazeState,
            supportsHardwareBlur = surfaceStyle.supportsHardwareBlur,
            shape = shape,
            alpha = surfaceStyle.glassAlpha,
            blurRadius = surfaceStyle.blurRadiusDp.coerceIn(8, 36).dp,
            tintOverride = when {
                pressed -> resolvedAccent.copy(alpha = if (isDark) 0.22f else 0.18f)
                accentHighlight != null -> resolvedAccent.copy(alpha = if (isDark) 0.14f else 0.12f)
                else -> null
            },
            borderOverride = borderColorOverride ?: when {
                pressed -> resolvedAccent.copy(alpha = 0.72f)
                accentHighlight != null -> resolvedAccent.copy(alpha = 0.48f)
                else -> null
            },
            contentAlignment = contentAlignment,
            modifier = modifier,
            content = content,
        )
    } else {
        val fillColor = when {
            pressed -> if (accentHighlight != null) {
                resolvedAccent.copy(alpha = if (isDark) 0.22f else 0.16f)
            } else {
                colors.buttonElevated
            }
            accentHighlight != null -> resolvedAccent.copy(alpha = if (isDark) 0.12f else 0.10f)
            else -> colors.buttonSurface
        }
        val borderColor = borderColorOverride ?: when {
            pressed -> resolvedAccent.copy(alpha = 0.65f)
            accentHighlight != null -> resolvedAccent.copy(alpha = 0.42f)
            else -> colors.buttonBorder
        }
        val shadowModifier = if (!isDark) {
            Modifier.shadow(
                elevation = if (pressed) 1.dp else 3.dp,
                shape = shape,
                ambientColor = colors.shadow,
                spotColor = colors.shadow,
            )
        } else {
            Modifier
        }
        Box(
            contentAlignment = contentAlignment,
            modifier = modifier
                .then(shadowModifier)
                .clip(shape)
                .background(fillColor)
                .border(1.dp, borderColor, shape),
            content = content,
        )
    }
}
