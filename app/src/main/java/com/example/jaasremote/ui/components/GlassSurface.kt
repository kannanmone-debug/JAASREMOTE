package com.example.jaasremote.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.jaasremote.data.preferences.CustomBackgroundImageHelper
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.LiquidGlassOpticTokens
import com.example.jaasremote.domain.model.PhotoScaleMode
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.ui.theme.JaasTheme
import com.example.ui.theme.blendLightGlass
import dev.chrisbanes.haze.HazeState
import java.io.File
import kotlin.math.roundToInt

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
    val blurPercent = config.bgBlurPercent.coerceIn(0f, 1f)
    val blurBucket = if (blurPercent <= 0.01f) 0 else (blurPercent * 20f).roundToInt().coerceIn(1, 20)
    val cacheKey = "${photoFile.absolutePath}_${photoFile.lastModified()}"

    // Keep the last blurred bitmap visible while a new blur bucket finishes off-thread so dragging
    // BG Blur produces zero flickering or main-thread jank on all Android API levels.
    var blurredBitmap by remember(cacheKey) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(cacheKey, blurBucket) {
        if (blurBucket == 0) {
            blurredBitmap = null
        } else {
            val loaded = CustomBackgroundImageHelper.loadBlurredPhotoBitmap(photoFile, blurPercent)
            if (loaded != null && !loaded.isRecycled) {
                blurredBitmap = loaded
            }
        }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.clipToBounds(),
    ) {
        val targetW = if (swapAxes) maxHeight else maxWidth
        val targetH = if (swapAxes) maxWidth else maxHeight
        val imageMod = Modifier
            .requiredSize(width = targetW, height = targetH)
            .graphicsLayer {
                rotationZ = rot.toFloat()
                scaleX = zoom
                scaleY = zoom
            }
        val activeBlurred = blurredBitmap
        if (blurBucket > 0 && activeBlurred != null && !activeBlurred.isRecycled) {
            Image(
                bitmap = activeBlurred.asImageBitmap(),
                contentDescription = null,
                contentScale = scaleMode,
                modifier = imageMod,
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photoFile)
                    .memoryCacheKey(cacheKey)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = scaleMode,
                modifier = imageMod,
            )
        }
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
    val sp = JaasTheme.surfaceParams
    val proj = sp.buttonProjection.coerceIn(0f, 1f)
    val frost = sp.buttonFrost.coerceIn(0f, 1f)
    val shadowAmt = sp.buttonShadow.coerceIn(0f, 1f)
    val opacity = sp.buttonOpacity.coerceIn(
        CustomBackgroundConfig.MIN_BUTTON_OPACITY,
        CustomBackgroundConfig.MAX_BUTTON_OPACITY,
    )
    val pressScale by animateFloatAsState(
        targetValue = if (animatePress && pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "glass_press_scale",
    )

    // Pure Plain Flat fast-path (0% projection & 0% shadow): zero specular rims, zero sheen, zero bevels.
    if (proj <= 0.02f && shadowAmt <= 0.02f) {
        val baseOpaque = Color(
            red = colors.buttonSurface.red,
            green = colors.buttonSurface.green,
            blue = colors.buttonSurface.blue,
            alpha = 1f,
        )
        val fillColor = when {
            isActive -> {
                if (isDark) blendLightGlass(colors.buttonSurface, accentColor, 0.24f)
                else blendLightGlass(Color.White, accentColor, 0.14f)
            }
            tintOverride != null -> {
                val cleanTint = Color(tintOverride.red, tintOverride.green, tintOverride.blue, 1f)
                blendLightGlass(baseOpaque, cleanTint, if (pressed) 0.26f else 0.16f)
            }
            pressed -> colors.buttonElevated
            else -> baseOpaque
        }.copy(alpha = opacity)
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

    // Smooth opacity & milky frost scaling (0% frost = crystal clear tinted glass, 100% = thick frosted milk glass).
    val opacityScale = (opacity / 0.85f).coerceIn(0.24f, 1.25f)
    val frostBoost = (frost - 0.5f) * 0.42f // -0.21 at 0% frost .. +0.21 at 100% frost
    val baseFillAlpha = { raw: Float -> (raw * opacityScale + frostBoost).coerceIn(0.10f, 0.98f) }
    val frostMilkColor = if (isDark) Color(0xFFD8E4F0) else Color.White

    val fillBrush = when {
        isActive && isDark -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (if (pressed) 0.96f else 0.92f) * opacity.coerceAtLeast(0.45f)),
                Color.White.copy(alpha = (if (pressed) 0.88f else 0.84f) * opacity.coerceAtLeast(0.45f)),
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
                        alpha = (if (pressed) 0.94f else 0.88f) * opacity.coerceAtLeast(0.45f),
                    ),
                    Color(
                        red = 1f * 0.68f + activeTint.red * 0.32f,
                        green = 1f * 0.68f + activeTint.green * 0.32f,
                        blue = 1f * 0.68f + activeTint.blue * 0.32f,
                        alpha = (if (pressed) 0.88f else 0.80f) * opacity.coerceAtLeast(0.45f),
                    ),
                ),
            )
        }
        !isDark && tintOverride == null -> {
            val bottomTint = Color(
                red = 1f * 0.88f + accentColor.red * 0.12f,
                green = 1f * 0.88f + accentColor.green * 0.12f,
                blue = 1f * 0.88f + accentColor.blue * 0.12f,
                alpha = baseFillAlpha(if (pressed) 0.56f else 0.40f),
            )
            val topAlpha = baseFillAlpha(if (pressed) 0.72f else 0.56f)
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
                    tintOverride.copy(alpha = baseFillAlpha(if (pressed) 0.42f else 0.26f)),
                    Color.White.copy(alpha = baseFillAlpha(if (pressed) 0.44f else 0.34f)),
                    tintOverride.copy(alpha = baseFillAlpha(if (pressed) 0.32f else 0.20f)),
                ),
            )
        }
        tintOverride != null -> {
            Brush.verticalGradient(
                colors = listOf(
                    tintOverride.copy(alpha = baseFillAlpha(if (pressed) 0.38f else 0.24f)),
                    Color.Black.copy(alpha = (if (pressed) 0.16f else 0.22f) * opacityScale.coerceIn(0.3f, 1.1f)),
                    tintOverride.copy(alpha = baseFillAlpha(if (pressed) 0.24f else 0.16f)),
                ),
            )
        }
        else -> {
            val topWhiteAlpha = (if (pressed) 0.24f else 0.14f) * (0.35f + 1.15f * frost) * opacityScale.coerceIn(0.35f, 1.15f)
            val midDarkAlpha = (if (pressed) 0.18f else 0.26f) * opacityScale.coerceIn(0.25f, 1.15f)
            val botTint = Color(
                red = accentColor.red * 0.22f,
                green = accentColor.green * 0.22f,
                blue = accentColor.blue * 0.22f,
                alpha = (if (pressed) 0.22f else 0.28f) * opacityScale.coerceIn(0.25f, 1.15f),
            )
            Brush.verticalGradient(
                colors = listOf(
                    frostMilkColor.copy(alpha = topWhiteAlpha.coerceIn(0.03f, 0.72f)),
                    Color.Black.copy(alpha = midDarkAlpha.coerceIn(0.06f, 0.78f)),
                    botTint,
                ),
            )
        }
    }

    val effectiveBorderWidth = if (borderOverride != null) borderWidth else 1.dp
    val rimBrush = if (borderOverride != null) {
        Brush.linearGradient(
            colors = listOf(
                borderOverride.copy(alpha = (optic.rimTopAlpha.coerceAtLeast(0.75f) * (0.35f + 0.65f * proj)).coerceIn(0.2f, 1f)),
                borderOverride.copy(alpha = 0.30f),
                borderOverride.copy(alpha = (optic.rimBottomAlpha.coerceAtLeast(0.55f) * (0.35f + 0.65f * proj)).coerceIn(0.2f, 1f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else if (!isDark) {
        val baseBorder = colors.buttonBorder
        Brush.linearGradient(
            colors = listOf(
                lerp(baseBorder, Color.White, proj).copy(alpha = 0.45f + 0.45f * proj),
                lerp(baseBorder, accentColor.copy(alpha = 0.22f), proj),
                lerp(baseBorder, Color.White.copy(alpha = 0.64f), proj),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    } else {
        val flatRim = colors.buttonBorder
        Brush.linearGradient(
            colors = listOf(
                lerp(flatRim, Color.White.copy(alpha = if (isActive) 0.92f else 0.68f), proj),
                lerp(flatRim, Color.White.copy(alpha = if (isActive) 0.45f else 0.18f), proj),
                lerp(flatRim, Color.White.copy(alpha = if (isActive) 0.72f else 0.46f), proj),
            ),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }

    val shadowScale = (shadowAmt / 0.45f).coerceIn(0f, 2.2f)
    val baseAmbientDp = if (pressed) 3.5f else if (isActive) 10f else if (isDark) 8f else 7f
    val ambientElevation = (baseAmbientDp * shadowScale).coerceIn(0f, 20f).dp
    val contactElevation = ((if (pressed) 1.2f else 2.5f) * shadowScale).coerceIn(0f, 8f).dp
    val ambientShadowColor = when {
        !isDark -> accentColor.copy(alpha = ((if (isActive) 0.26f else 0.16f) * shadowScale.coerceIn(0f, 1.6f)).coerceIn(0f, 0.42f))
        isActive -> Color.White.copy(alpha = (0.20f * shadowScale.coerceIn(0f, 1.5f)).coerceIn(0f, 0.34f))
        optic.ambientGlowAlpha > 0.16f -> accentColor.copy(alpha = (optic.ambientGlowAlpha * 0.40f * shadowScale.coerceIn(0f, 1.5f)).coerceIn(0.08f, 0.36f))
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
        .then(
            if (shadowAmt > 0.01f) {
                Modifier
                    .shadow(
                        elevation = ambientElevation,
                        shape = shape,
                        ambientColor = ambientShadowColor,
                        spotColor = ambientShadowColor,
                    )
                    .shadow(
                        elevation = contactElevation,
                        shape = shape,
                        ambientColor = contactShadowColor,
                        spotColor = contactShadowColor,
                    )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(fillBrush)
        .drawWithContent {
            // Pure Compose milky frost veil (0% = crystal clear, 100% = thick frosted milk glass).
            if (frost > 0.02f) {
                val milkAlpha = if (isDark) (frost * 0.20f) else (frost * 0.36f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            frostMilkColor.copy(alpha = milkAlpha * 1.15f),
                            frostMilkColor.copy(alpha = milkAlpha * 0.72f),
                        ),
                    ),
                )
            }
            if (proj > 0.02f) {
                // Subtle bottom internal refraction glow tinted by active accent (zero hardware blur)
                if (isDark && !isActive && optic.ambientGlowAlpha > 0.04f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = optic.ambientGlowAlpha * 0.26f * proj),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.90f),
                            radius = size.maxDimension * 0.9f,
                        ),
                    )
                }
                if (!isDark) {
                    val glazeH = (size.height * 0.42f).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.56f * proj),
                                Color.White.copy(alpha = 0.14f * proj),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = glazeH,
                        ),
                    )
                    val lineY = 1.2.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.94f * proj),
                        start = Offset(size.width * 0.16f, lineY),
                        end = Offset(size.width * 0.84f, lineY),
                        strokeWidth = 1.dp.toPx(),
                    )
                    val botY = size.height - 1.2.dp.toPx()
                    if (botY > lineY) {
                        drawLine(
                            color = Color(0x1E132F28).copy(alpha = 0.12f * proj),
                            start = Offset(size.width * 0.18f, botY),
                            end = Offset(size.width * 0.82f, botY),
                            strokeWidth = 0.9.dp.toPx(),
                        )
                    }
                } else {
                    val sheenHeight = (size.height * optic.upperSheenFraction.coerceAtLeast(0.36f)).coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = ((optic.upperSheenAlpha + 0.08f).coerceIn(0.18f, 0.46f)) * proj),
                                Color.White.copy(alpha = (optic.upperSheenAlpha * 0.28f) * proj),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = sheenHeight,
                        ),
                    )
                    val botY = size.height - 1.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f * proj),
                        start = Offset(size.width * 0.18f, botY),
                        end = Offset(size.width * 0.82f, botY),
                        strokeWidth = 0.8.dp.toPx(),
                    )
                }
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
    val sp = JaasTheme.surfaceParams
    val isVisuallyFlat = sp.isVisuallyFlat
    val resolvedAccent = accentHighlight ?: colors.accent

    if ((surfaceStyle.isGlass && !isVisuallyFlat) || (!isVisuallyFlat && sp.buttonProjection > 0.02f)) {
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
        val fillBase = when {
            pressed -> {
                if (accentHighlight != null) {
                    blendLightGlass(colors.buttonSurface, resolvedAccent, if (isDark) 0.26f else 0.18f)
                } else {
                    colors.buttonElevated
                }
            }
            accentHighlight != null -> {
                blendLightGlass(colors.buttonSurface, resolvedAccent, if (isDark) 0.18f else 0.12f)
            }
            else -> colors.buttonSurface
        }
        val fillColor = fillBase.copy(
            alpha = sp.buttonOpacity.coerceIn(
                CustomBackgroundConfig.MIN_BUTTON_OPACITY,
                CustomBackgroundConfig.MAX_BUTTON_OPACITY,
            ),
        )
        val borderColor = borderColorOverride ?: when {
            pressed -> resolvedAccent.copy(alpha = 0.65f)
            accentHighlight != null -> resolvedAccent.copy(alpha = 0.42f)
            else -> colors.buttonBorder
        }
        val shadowModifier = if (sp.buttonShadow > 0.01f) {
            Modifier.shadow(
                elevation = (if (pressed) 2f else 6f).let { (it * sp.buttonShadow / 0.45f).coerceIn(0f, 12f) }.dp,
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
