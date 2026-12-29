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
            red = 0xED / 255f * 0.96f + accentColor.red * 0.04f,
            green = 0xF3 / 255f * 0.96f + accentColor.green * 0.04f,
            blue = 0xF1 / 255f * 0.96f + accentColor.blue * 0.04f,
            alpha = if (pressed) 0.88f else 0.80f,
        )
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (pressed) 0.97f else 0.92f),
                bottomTint,
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                baseFillColor.copy(alpha = optic.fillTopAlpha),
                baseFillColor.copy(alpha = (optic.fillTopAlpha + optic.fillBottomAlpha) * 0.5f),
                (if (isDark) glass.backdropBase else Color(0xFFEDF3F1)).copy(alpha = optic.fillBottomAlpha),
            ),
        )
    }

    val effectiveBorderWidth = if (!isDark && borderOverride == null) 1.25.dp else borderWidth
    val rimBrush = if (borderOverride != null) {
        Brush.linearGradient(
            colors = listOf(
                borderOverride.copy(alpha = optic.rimTopAlpha.coerceAtLeast(0.8f)),
                borderOverride.copy(alpha = optic.rimMidAlpha),
                borderOverride.copy(alpha = optic.rimBottomAlpha),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else if (!isDark) {
        val rimBottomRight = Color(
            red = 0xA8 / 255f * 0.78f + accentColor.red * 0.22f,
            green = 0xC1 / 255f * 0.78f + accentColor.green * 0.22f,
            blue = 0xBA / 255f * 0.78f + accentColor.blue * 0.22f,
            alpha = 0.90f,
        )
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.98f),
                rimBottomRight,
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        val rimHighlight = Color.White
        val rimMid = Color.White
        val rimBottom = if (optic.ambientGlowAlpha > 0.14f) {
            accentColor.copy(alpha = optic.rimBottomAlpha)
        } else {
            glass.borderBottom.copy(alpha = optic.rimBottomAlpha)
        }
        Brush.linearGradient(
            colors = listOf(
                rimHighlight.copy(alpha = optic.rimTopAlpha),
                rimMid.copy(alpha = optic.rimMidAlpha),
                rimBottom,
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    val shadowElevation = if (pressed) 3.dp else if (isDark) 8.dp else 7.dp
    val ambientShadowColor = if (!isDark) {
        Color(0x28132F28)
    } else if (optic.ambientGlowAlpha > 0.15f) {
        accentColor.copy(alpha = optic.ambientGlowAlpha.coerceIn(0.15f, 0.55f))
    } else {
        glass.shadowColor
    }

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
        .shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = ambientShadowColor,
            spotColor = if (isDark) colors.shadow else Color(0x28132F28),
        )
        .clip(shape)
        .background(fillBrush)
        .drawWithContent {
            // Subtle inner accent edge glow under content (zero hardware blur)
            if (isDark && optic.ambientGlowAlpha > 0.04f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = optic.ambientGlowAlpha * 0.28f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.88f),
                        radius = size.maxDimension * 0.9f,
                    ),
                )
            }
            if (!isDark) {
                // Soft upper glaze + crisp 0.8dp white top inner specular gloss line
                val glazeH = (size.height * 0.36f).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.48f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = glazeH,
                    ),
                )
                val lineY = 1.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.96f),
                    start = Offset(size.width * 0.14f, lineY),
                    end = Offset(size.width * 0.86f, lineY),
                    strokeWidth = 0.8.dp.toPx(),
                )
                // Soft bottom inner rim bevel for tactile 3D lift
                val botY = size.height - 1.dp.toPx()
                if (botY > lineY) {
                    drawLine(
                        color = Color(0x22132F28),
                        start = Offset(size.width * 0.18f, botY),
                        end = Offset(size.width * 0.82f, botY),
                        strokeWidth = 0.7.dp.toPx(),
                    )
                }
            } else {
                // Upper-35% crystal white specular sheen
                val sheenHeight = size.height * optic.upperSheenFraction
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = optic.upperSheenAlpha),
                            Color.White.copy(alpha = optic.upperSheenAlpha * 0.35f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = sheenHeight.coerceAtLeast(1f),
                    ),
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
