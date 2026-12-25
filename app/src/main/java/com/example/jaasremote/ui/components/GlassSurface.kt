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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClassicButtonBorder
import com.example.ui.theme.ClassicButtonElevated
import com.example.ui.theme.ClassicButtonSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderBottom
import com.example.ui.theme.GlassBorderTop
import com.example.ui.theme.GlassFallbackFill
import com.example.ui.theme.GlassFillDark
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * Shared frosted Liquid Glass lens container powered by Haze on API 31+
 * with layered translucent glass fallback on older Android versions.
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
    val hazeModifier = if (supportsHardwareBlur) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Color(0xFF0A0F1A),
                blurRadius = blurRadius,
                tint = HazeTint(tintOverride ?: GlassFillDark.copy(alpha = alpha)),
                noiseFactor = 0.08f,
            ),
        )
    } else {
        Modifier.background(
            tintOverride ?: GlassFallbackFill.copy(alpha = (alpha + 0.35f).coerceIn(0.4f, 0.88f)),
        )
    }

    val borderBrush = if (borderOverride != null) {
        Brush.linearGradient(listOf(borderOverride, borderOverride.copy(alpha = 0.4f)))
    } else {
        Brush.linearGradient(
            colors = listOf(GlassBorderTop, GlassBorderBottom),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .clip(shape)
            .then(hazeModifier)
            .border(width = 1.dp, brush = borderBrush, shape = shape),
        content = content,
    )
}

/**
 * Theme-adaptive surface styling shared across P2 mode panels so Keyboard,
 * Touchpad, Media, and Number Pad look native in both Classic AMOLED and Liquid Glass.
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
    val resolvedAccent = accentHighlight ?: ElectricCyan
    if (surfaceStyle.isGlass && surfaceStyle.hazeState != null) {
        GlassLensContainer(
            hazeState = surfaceStyle.hazeState,
            supportsHardwareBlur = surfaceStyle.supportsHardwareBlur,
            shape = shape,
            alpha = surfaceStyle.glassAlpha,
            blurRadius = surfaceStyle.blurRadiusDp.coerceIn(8, 36).dp,
            tintOverride = when {
                pressed -> resolvedAccent.copy(alpha = 0.22f)
                accentHighlight != null -> resolvedAccent.copy(alpha = 0.14f)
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
            pressed -> if (accentHighlight != null) resolvedAccent.copy(alpha = 0.22f) else ClassicButtonElevated
            accentHighlight != null -> resolvedAccent.copy(alpha = 0.12f)
            else -> ClassicButtonSurface
        }
        val borderColor = borderColorOverride ?: when {
            pressed -> resolvedAccent.copy(alpha = 0.65f)
            accentHighlight != null -> resolvedAccent.copy(alpha = 0.42f)
            else -> ClassicButtonBorder
        }
        Box(
            contentAlignment = contentAlignment,
            modifier = modifier
                .clip(shape)
                .background(fillColor)
                .border(1.dp, borderColor, shape),
            content = content,
        )
    }
}
