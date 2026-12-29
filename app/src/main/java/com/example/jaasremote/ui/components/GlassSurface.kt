package com.example.jaasremote.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.LiquidGlassOpticTokens
import com.example.jaasremote.domain.model.PhotoScaleMode
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.ui.theme.JaasTheme
import dev.chrisbanes.haze.HazeState
import java.io.File

/**
 * Renders the user's custom background photo with persisted manual rotation (0/90/180/270),
 * Crop vs Fit scaling, and Zoom (1.0x..2.5x). When rotated 90° or 270°, dimensions swap
 * using `requiredSize` so the rotated image covers edge-to-edge without black corners.
 */
@Composable
fun RemoteBackgroundPhotoLayer(
    photoFile: File,
    config: CustomBackgroundConfig,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val rot = RemoteGridEngine.normalizeRotation(config.photoRotationDeg)
    val swapAxes = rot == 90 || rot == 270
    val zoom = config.photoZoom.coerceIn(
        CustomBackgroundConfig.MIN_PHOTO_ZOOM,
        CustomBackgroundConfig.MAX_PHOTO_ZOOM,
    )
    val scaleMode = when (config.photoScaleMode) {
        PhotoScaleMode.CROP -> ContentScale.Crop
        PhotoScaleMode.FIT -> ContentScale.Fit
    }
    val cacheKey = "${photoFile.absolutePath}_${photoFile.lastModified()}"

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.clipToBounds(),
    ) {
        val targetW = if (swapAxes) maxHeight else maxWidth
        val targetH = if (swapAxes) maxWidth else maxHeight
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(photoFile)
                .memoryCacheKey(cacheKey)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = scaleMode,
            modifier = Modifier
                .requiredSize(width = targetW, height = targetH)
                .graphicsLayer {
                    rotationZ = rot.toFloat()
                    scaleX = zoom
                    scaleY = zoom
                },
        )
    }
}

/**
 * High-FPS iOS 26/27-inspired 3D projected Liquid Glass modifier built strictly with
 * Compose `Brush` gradients, crisp diagonal specular hairline rims, upper-35% curved white
 * inner gloss sheen, and soft ambient accent glow — zero `Modifier.blur()`.
 */
@Composable
fun Modifier.iosLiquidGlassSurface(
    shape: Shape,
    transparency: Float,
    glassBlurDp: Int = 22,
    glowIntensity: Float = 0.45f,
    tintOverride: Color? = null,
    borderOverride: Color? = null,
    accentColor: Color = JaasTheme.colors.accent,
    pressed: Boolean = false,
    borderWidth: Dp = 1.15.dp,
    animatePress: Boolean = false,
): Modifier {
    val isDark = JaasTheme.isDark
    val glass = JaasTheme.glass
    val colors = JaasTheme.colors
    val optic = LiquidGlassOpticTokens.compute(
        transparency = transparency,
        glassBlurDp = glassBlurDp,
        glowIntensity = glowIntensity,
        isDark = isDark,
        pressed = pressed,
    )

    val pressScale by animateFloatAsState(
        targetValue = if (animatePress && pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "glass_press_scale",
    )

    val baseFillColor = tintOverride ?: glass.fill
    val fillBrush = if (!isDark && tintOverride == null) {
        val bottomTint = Color(
            red = 1f * 0.90f + accentColor.red * 0.10f,
            green = 1f * 0.90f + accentColor.green * 0.10f,
            blue = 1f * 0.90f + accentColor.blue * 0.10f,
            alpha = if (pressed) 0.54f else 0.38f,
        )
        val topAlpha = if (pressed) 0.72f else 0.56f
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                Color.White.copy(alpha = (topAlpha + bottomTint.alpha) * 0.5f),
                bottomTint,
            ),
        )
    } else if (!isDark && tintOverride != null) {
        Brush.verticalGradient(
            colors = listOf(
                tintOverride.copy(alpha = if (pressed) 0.52f else 0.38f),
                Color.White.copy(alpha = if (pressed) 0.44f else 0.30f),
                tintOverride.copy(alpha = if (pressed) 0.40f else 0.26f),
            ),
        )
    } else {
        val darkTop = (if (pressed) 0.36f else optic.fillTopAlpha.coerceIn(0.18f, 0.28f))
        val darkBot = (if (pressed) 0.22f else optic.fillBottomAlpha.coerceIn(0.14f, 0.22f))
        Brush.verticalGradient(
            colors = listOf(
                baseFillColor.copy(alpha = darkTop),
                baseFillColor.copy(alpha = (darkTop + darkBot) * 0.5f),
                glass.backdropBase.copy(alpha = darkBot),
            ),
        )
    }

    val effectiveBorderWidth = if (borderOverride == null) {
        if (!isDark) 1.35.dp else 1.25.dp
    } else {
        borderWidth
    }
    val rimBrush = if (borderOverride != null) {
        Brush.linearGradient(
            colors = listOf(
                borderOverride.copy(alpha = optic.rimTopAlpha.coerceAtLeast(0.82f)),
                borderOverride.copy(alpha = optic.rimMidAlpha.coerceAtLeast(0.45f)),
                borderOverride.copy(alpha = optic.rimBottomAlpha.coerceAtLeast(0.65f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else if (!isDark) {
        val midRim = Color(
            red = 1f * 0.68f + accentColor.red * 0.32f,
            green = 1f * 0.68f + accentColor.green * 0.32f,
            blue = 1f * 0.68f + accentColor.blue * 0.32f,
            alpha = 0.52f,
        )
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                midRim,
                Color.White.copy(alpha = 0.78f),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        val midRim = accentColor.copy(alpha = (0.28f + 0.16f * optic.ambientGlowAlpha).coerceIn(0.22f, 0.50f))
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (optic.rimTopAlpha + 0.12f).coerceIn(0.62f, 0.92f)),
                midRim,
                Color.White.copy(alpha = (optic.rimBottomAlpha + 0.10f).coerceIn(0.32f, 0.58f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    val ambientElevation = if (pressed) 4.dp else if (isDark) 11.dp else 9.dp
    val contactElevation = if (pressed) 1.5.dp else 3.dp
    val ambientShadowColor = if (!isDark) {
        accentColor.copy(alpha = 0.18f)
    } else if (optic.ambientGlowAlpha > 0.12f) {
        accentColor.copy(alpha = optic.ambientGlowAlpha.coerceIn(0.18f, 0.52f))
    } else {
        glass.shadowColor
    }
    val contactShadowColor = if (isDark) Color(0x99000000) else Color(0x2A102620)

    return this
        .then(
            if (animatePress) {
                Modifier.graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            } else {
                Modifier
            },
        )
        // Wide diffused ambient shadow for 3D floating projection
        .shadow(
            elevation = ambientElevation,
            shape = shape,
            ambientColor = ambientShadowColor,
            spotColor = ambientShadowColor,
        )
        // Tighter contact shadow matching the exact shape
        .shadow(
            elevation = contactElevation,
            shape = shape,
            ambientColor = contactShadowColor,
            spotColor = contactShadowColor,
        )
        .clip(shape)
        .background(fillBrush)
        .drawWithContent {
            // Subtle bottom internal refraction glow tinted by active accent (zero hardware blur)
            if (isDark && optic.ambientGlowAlpha > 0.04f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = optic.ambientGlowAlpha * 0.30f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.90f),
                        radius = size.maxDimension * 0.9f,
                    ),
                )
            }
            if (!isDark) {
                // Curved convex top specular sheen + crisp inner catch-light
                val glazeH = (size.height * 0.42f).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.54f),
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = glazeH,
                    ),
                )
                val lineY = 1.2.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.94f),
                    start = Offset(size.width * 0.16f, lineY),
                    end = Offset(size.width * 0.84f, lineY),
                    strokeWidth = 1.dp.toPx(),
                )
                // Soft bottom inner bevel for convex 3D glass thickness
                val botY = size.height - 1.2.dp.toPx()
                if (botY > lineY) {
                    drawLine(
                        color = Color(0x1E132F28),
                        start = Offset(size.width * 0.18f, botY),
                        end = Offset(size.width * 0.82f, botY),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                }
            } else {
                // Upper-38% crystal white specular sheen + subtle top rim catch-light
                val sheenHeight = (size.height * optic.upperSheenFraction.coerceAtLeast(0.36f)).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (optic.upperSheenAlpha + 0.06f).coerceIn(0.18f, 0.42f)),
                            Color.White.copy(alpha = optic.upperSheenAlpha * 0.28f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = sheenHeight,
                    ),
                )
                val botY = size.height - 1.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(size.width * 0.18f, botY),
                    end = Offset(size.width * 0.82f, botY),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            drawContent()
        }
        .border(width = effectiveBorderWidth, brush = rimBrush, shape = shape)
}

/**
 * Shared 3D Liquid Glass lens container powered strictly by multi-stop Compose Brush gradients,
 * diagonal specular rims, and upper-sheen reflections (NO `Modifier.blur()`).
 */
@Composable
fun GlassLensContainer(
    hazeState: HazeState? = null,
    supportsHardwareBlur: Boolean = false,
    shape: Shape,
    alpha: Float,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 22.dp,
    glowIntensity: Float = 0.45f,
    pressed: Boolean = false,
    tintOverride: Color? = null,
    borderOverride: Color? = null,
    accentColor: Color = JaasTheme.colors.accent,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    // Keep hazeState/supportsHardwareBlur params for API compatibility without hardware blur
    @Suppress("UNUSED_VARIABLE")
    val unusedHaze = hazeState
    @Suppress("UNUSED_VARIABLE")
    val unusedHwBlur = supportsHardwareBlur

    Box(
        contentAlignment = contentAlignment,
        modifier = modifier.iosLiquidGlassSurface(
            shape = shape,
            transparency = alpha,
            glassBlurDp = blurRadius.value.toInt().coerceIn(8, 36),
            glowIntensity = glowIntensity,
            tintOverride = tintOverride,
            borderOverride = borderOverride,
            accentColor = accentColor,
            pressed = pressed,
        ),
        content = content,
    )
}

/**
 * Theme-adaptive surface styling shared across mode panels so Keyboard,
 * Touchpad, Media, and Number Pad look native in Classic and 3D Liquid Glass.
 */
data class RemoteSurfaceStyle(
    val isGlass: Boolean,
    val hazeState: HazeState? = null,
    val supportsHardwareBlur: Boolean = false,
    val glassAlpha: Float = 0.34f,
    val blurRadiusDp: Int = 22,
    val glowIntensity: Float = 0.45f,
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

    if (surfaceStyle.isGlass) {
        GlassLensContainer(
            hazeState = surfaceStyle.hazeState,
            supportsHardwareBlur = surfaceStyle.supportsHardwareBlur,
            shape = shape,
            alpha = surfaceStyle.glassAlpha,
            blurRadius = surfaceStyle.blurRadiusDp.coerceIn(8, 36).dp,
            glowIntensity = surfaceStyle.glowIntensity,
            pressed = pressed,
            tintOverride = when {
                pressed -> resolvedAccent.copy(alpha = if (isDark) 0.24f else 0.18f)
                accentHighlight != null -> resolvedAccent.copy(alpha = if (isDark) 0.14f else 0.12f)
                else -> null
            },
            borderOverride = borderColorOverride ?: when {
                pressed -> resolvedAccent.copy(alpha = 0.78f)
                accentHighlight != null -> resolvedAccent.copy(alpha = 0.52f)
                else -> null
            },
            accentColor = resolvedAccent,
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
        val shadowModifier = if (!isDark && fillColor.alpha >= 0.85f) {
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
