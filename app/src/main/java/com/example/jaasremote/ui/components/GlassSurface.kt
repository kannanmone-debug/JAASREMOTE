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
import com.example.jaasremote.domain.model.ThemeButtonFinish
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.blendLightGlass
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
    isActive: Boolean = false,
    borderWidth: Dp = 1.dp,
    animatePress: Boolean = false,
): Modifier {
    val colors = JaasTheme.colors
    val isDark = colors.isDark
    val finish = JaasTheme.buttonFinish
    val glass = JaasTheme.glass
    val pressScale by animateFloatAsState(
        targetValue = if (animatePress && pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "glass_press_scale",
    )

    // PLAIN_FLAT / SOFT_FLAT: zero shadows, zero diagonal specular rims, zero sheen, zero bevels.
    if (finish.isFlat) {
        val baseOpaque = Color(
            red = colors.buttonSurface.red,
            green = colors.buttonSurface.green,
            blue = colors.buttonSurface.blue,
            alpha = 1f,
        )
        val fillColor = when {
            isActive -> accentColor.copy(alpha = if (isDark) 0.24f else 0.14f).let {
                if (finish == ThemeButtonFinish.PLAIN_FLAT) {
                    if (isDark) blendLightGlass(colors.buttonSurface, accentColor, 0.24f)
                    else blendLightGlass(Color.White, accentColor, 0.14f)
                } else it
            }
            tintOverride != null -> {
                val cleanTint = Color(tintOverride.red, tintOverride.green, tintOverride.blue, 1f)
                blendLightGlass(baseOpaque, cleanTint, if (pressed) 0.26f else 0.16f)
            }
            pressed -> colors.buttonElevated
            else -> baseOpaque
        }
        val flatBorder = when {
            borderOverride != null -> borderOverride
            isActive -> accentColor.copy(alpha = if (isDark) 0.72f else 0.55f)
            tintOverride != null -> Color(tintOverride.red, tintOverride.green, tintOverride.blue, 0.36f)
            else -> colors.buttonBorder
        }
        val effectiveFlatBorderWidth = if (borderOverride != null || isActive) borderWidth else 1.dp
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
            .clip(shape)
            .background(fillColor)
            .border(width = effectiveFlatBorderWidth, color = flatBorder, shape = shape)
    }

    val optic = LiquidGlassOpticTokens.compute(
        transparency = transparency,
        glassBlurDp = glassBlurDp,
        glowIntensity = glowIntensity,
        isDark = isDark,
        pressed = pressed,
    )

    // One UI 8.5 translucent glass projection:
    // - Active controls: crisp bright frosted white (dark/rich) or accent-tinted crystal (light)
    // - Inactive controls: rich smoky translucent glass letting backdrop gradients/orbs/photos shine through
    val fillBrush = when {
        isActive && isDark -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (pressed) 0.96f else 0.92f),
                Color.White.copy(alpha = if (pressed) 0.88f else 0.84f),
            ),
        )
        isActive && !isDark -> {
            val activeTint = tintOverride ?: accentColor
            Brush.verticalGradient(
                colors = listOf(
                    Color(
                        red = 1f * 0.80f + activeTint.red * 0.20f,
                        green = 1f * 0.80f + activeTint.green * 0.20f,
                        blue = 1f * 0.80f + activeTint.blue * 0.20f,
                        alpha = if (pressed) 0.94f else 0.88f,
                    ),
                    Color(
                        red = 1f * 0.68f + activeTint.red * 0.32f,
                        green = 1f * 0.68f + activeTint.green * 0.32f,
                        blue = 1f * 0.68f + activeTint.blue * 0.32f,
                        alpha = if (pressed) 0.88f else 0.80f,
                    ),
                ),
            )
        }
        !isDark && tintOverride == null -> {
            val bottomTint = Color(
                red = 1f * 0.88f + accentColor.red * 0.12f,
                green = 1f * 0.88f + accentColor.green * 0.12f,
                blue = 1f * 0.88f + accentColor.blue * 0.12f,
                alpha = if (pressed) 0.56f else 0.38f,
            )
            val topAlpha = if (pressed) 0.72f else 0.54f
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = topAlpha),
                    Color.White.copy(alpha = (topAlpha + bottomTint.alpha) * 0.5f),
                    bottomTint,
                ),
            )
        }
        !isDark && tintOverride != null -> {
            Brush.verticalGradient(
                colors = listOf(
                    tintOverride.copy(alpha = if (pressed) 0.42f else 0.26f),
                    Color.White.copy(alpha = if (pressed) 0.44f else 0.34f),
                    tintOverride.copy(alpha = if (pressed) 0.32f else 0.20f),
                ),
            )
        }
        tintOverride != null -> {
            // Subtle theme/brand tinted smoky dark glass (lets backdrop bleed through)
            Brush.verticalGradient(
                colors = listOf(
                    tintOverride.copy(alpha = if (pressed) 0.38f else 0.24f),
                    Color.Black.copy(alpha = if (pressed) 0.16f else 0.22f),
                    tintOverride.copy(alpha = if (pressed) 0.24f else 0.16f),
                ),
            )
        }
        else -> {
            // Rich smoky translucent glass: dark tint blended subtly with theme ambient
            val topWhiteAlpha = if (pressed) 0.24f else 0.14f
            val midDarkAlpha = if (pressed) 0.16f else 0.22f
            val botTint = Color(
                red = accentColor.red * 0.22f,
                green = accentColor.green * 0.22f,
                blue = accentColor.blue * 0.22f,
                alpha = if (pressed) 0.20f else 0.24f,
            )
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = topWhiteAlpha),
                    Color.Black.copy(alpha = midDarkAlpha),
                    botTint,
                ),
            )
        }
    }

    val effectiveBorderWidth = if (borderOverride != null) borderWidth else 1.dp
    val rimBrush = if (borderOverride != null) {
        Brush.linearGradient(
            colors = listOf(
                borderOverride.copy(alpha = optic.rimTopAlpha.coerceAtLeast(0.75f)),
                borderOverride.copy(alpha = 0.30f),
                borderOverride.copy(alpha = optic.rimBottomAlpha.coerceAtLeast(0.55f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else if (!isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.60f),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        // One UI 8.5 diagonal white specular hairline rim: 0.65 -> 0.18 -> 0.45
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isActive) 0.92f else 0.65f),
                Color.White.copy(alpha = if (isActive) 0.45f else 0.18f),
                Color.White.copy(alpha = if (isActive) 0.72f else 0.45f),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    val ambientElevation = if (pressed) 4.dp else if (isActive) 12.dp else if (isDark) 10.dp else 8.dp
    val contactElevation = if (pressed) 1.5.dp else 3.dp
    val ambientShadowColor = when {
        !isDark -> accentColor.copy(alpha = if (isActive) 0.26f else 0.16f)
        isActive -> Color.White.copy(alpha = 0.22f)
        optic.ambientGlowAlpha > 0.16f -> accentColor.copy(alpha = (optic.ambientGlowAlpha * 0.45f).coerceIn(0.12f, 0.34f))
        else -> Color(0x66000000)
    }
    val contactShadowColor = if (isDark) Color(0x88000000) else Color(0x24102620)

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
        // Wide diffused floating shadow matching the exact Shape
        .shadow(
            elevation = ambientElevation,
            shape = shape,
            ambientColor = ambientShadowColor,
            spotColor = ambientShadowColor,
        )
        // Tighter contact shadow for crisp projection off the canvas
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
            if (isDark && !isActive && optic.ambientGlowAlpha > 0.04f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = optic.ambientGlowAlpha * 0.24f),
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
    val isPlainFlat = JaasTheme.isPlainFlat
    val resolvedAccent = accentHighlight ?: colors.accent

    if (surfaceStyle.isGlass && !isPlainFlat) {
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
            isPlainFlat && pressed -> {
                if (accentHighlight != null) {
                    blendLightGlass(colors.buttonSurface, resolvedAccent, if (isDark) 0.26f else 0.18f)
                } else {
                    colors.buttonElevated
                }
            }
            isPlainFlat && accentHighlight != null -> {
                blendLightGlass(colors.buttonSurface, resolvedAccent, if (isDark) 0.18f else 0.12f)
            }
            isPlainFlat -> colors.buttonSurface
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
        val shadowModifier = if (!isPlainFlat && !isDark && fillColor.alpha >= 0.85f) {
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
