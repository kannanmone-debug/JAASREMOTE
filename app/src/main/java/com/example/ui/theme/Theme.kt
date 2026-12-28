package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.GradientDirection
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.parseAccentColor

/**
 * Centralized glass styling tokens for Dark Glass and Light Glass interfaces.
 */
@Immutable
data class JaasGlassStyle(
    val backdropBase: Color,
    val fill: Color,
    val fallbackFill: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val innerSheen: Color,
    val ambientA: Color,
    val ambientB: Color,
    val ambientC: Color,
    val shadowColor: Color,
    val divider: Color,
    val statusBarFill: Color,
    val statusBarBorder: Color,
)

val DarkGlassStyle = JaasGlassStyle(
    backdropBase = Color(0xFF060B16),
    fill = GlassFillDark,
    fallbackFill = GlassFallbackFill,
    borderTop = GlassBorderTop,
    borderBottom = GlassBorderBottom,
    innerSheen = GlassFillHighlight,
    ambientA = SapphireGlow,
    ambientB = DeepVioletGlow,
    ambientC = ElectricCyanDim,
    shadowColor = Color(0x80000000),
    divider = Color(0x40FFFFFF),
    statusBarFill = Color(0x45121826),
    statusBarBorder = Color(0x28FFFFFF),
)

val LightGlassStyle = JaasGlassStyle(
    backdropBase = LightGlassBackdrop,
    fill = LightGlassFill,
    fallbackFill = LightGlassFallbackFill,
    borderTop = LightGlassBorderTop,
    borderBottom = LightGlassBorderBottom,
    innerSheen = LightGlassHighlight,
    ambientA = Color(0xFF6B85F5),
    ambientB = Color(0xFF9BA8FA),
    ambientC = Color(0xFF8CC8F8),
    shadowColor = Color(0x1F273B7A),
    divider = Color(0xFFD7DEF0),
    statusBarFill = Color(0xCCF7F9FF),
    statusBarBorder = Color(0xFFCFD8EE),
)

/**
 * Extended theme-aware semantic color roles shared across Classic, Liquid Glass,
 * mode panels, settings, customization, dialogs, and empty/error states.
 */
@Immutable
data class JaasExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val buttonSurface: Color,
    val buttonElevated: Color,
    val buttonBorder: Color,
    val padTop: Color,
    val padBottom: Color,
    val okSurface: Color,
    val statusBarFill: Color,
    val statusBarBorder: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val onError: Color,
    val shadow: Color,
    val dpadTick: Color,
    val glass: JaasGlassStyle,
)

val DarkJaasColors = JaasExtendedColors(
    isDark = true,
    background = AmoledBlack,
    surface = ObsidianSurface,
    surfaceElevated = DarkSurfaceElevated,
    buttonSurface = ClassicButtonSurface,
    buttonElevated = ClassicButtonElevated,
    buttonBorder = ClassicButtonBorder,
    padTop = ClassicPadTop,
    padBottom = ClassicPadBottom,
    okSurface = ClassicOkSurface,
    statusBarFill = Color(0xFF111217),
    statusBarBorder = Color(0xFF23252E),
    divider = ClassicButtonBorder,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    accent = ElectricCyan,
    onAccent = AmoledBlack,
    accentContainer = Color(0xFF0A3240),
    success = ConnectedEmerald,
    warning = PairingAmber,
    error = PowerCoral,
    onError = AmoledBlack,
    shadow = Color(0x99000000),
    dpadTick = Color(0x4DFFFFFF),
    glass = DarkGlassStyle,
)

val AmoledJaasColors = DarkJaasColors.copy(
    background = AmoledBlack,
    surface = Color(0xFF08090C),
)

val LightJaasColors = JaasExtendedColors(
    isDark = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    buttonSurface = LightButtonSurface,
    buttonElevated = LightButtonElevated,
    buttonBorder = LightButtonBorder,
    padTop = LightPadTop,
    padBottom = LightPadBottom,
    okSurface = LightOkSurface,
    statusBarFill = LightSurface,
    statusBarBorder = LightDivider,
    divider = LightDivider,
    textPrimary = TextDarkPrimary,
    textSecondary = TextDarkSecondary,
    textMuted = TextDarkMuted,
    accent = LightPrimary,
    onAccent = Color.White,
    accentContainer = LightPrimaryContainer,
    success = LightSuccess,
    warning = LightWarning,
    error = LightError,
    onError = Color.White,
    shadow = Color(0x18171923),
    dpadTick = Color(0x3D4057D6),
    glass = LightGlassStyle,
)

val JaasDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = AmoledBlack,
    primaryContainer = Color(0xFF0A3240),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = SapphireGlow,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = ConnectedEmerald,
    onTertiary = AmoledBlack,
    error = PowerCoral,
    onError = AmoledBlack,
    errorContainer = Color(0xFF3F1317),
    onErrorContainer = Color(0xFFFEE2E2),
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ClassicButtonSurface,
    onSurfaceVariant = TextSecondary,
    outline = ClassicButtonBorder,
    outlineVariant = Color(0xFF1E2028),
)

val JaasAmoledColorScheme = JaasDarkColorScheme.copy(
    background = AmoledBlack,
    surface = Color(0xFF08090C),
)

val JaasLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = Color(0xFF1A237E),
    secondary = LightSecondaryAccent,
    onSecondary = Color.White,
    secondaryContainer = LightSecondary,
    onSecondaryContainer = Color(0xFF1E2A78),
    tertiary = LightSuccess,
    onTertiary = Color.White,
    error = LightError,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = TextDarkPrimary,
    surface = LightSurface,
    onSurface = TextDarkPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = TextDarkSecondary,
    outline = LightButtonBorder,
    outlineVariant = LightDivider,
)

val JaasShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

val LocalJaasColors = staticCompositionLocalOf { DarkJaasColors }

object JaasTheme {
    val colors: JaasExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJaasColors.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalJaasColors.current.isDark

    val glass: JaasGlassStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalJaasColors.current.glass

    /**
     * Resolves a user-selected accent hex color safely with high contrast in both themes.
     * In Light mode, the default cyan (#22D3EE) and near-white Ice (#E2E8F0) are mapped
     * to readable Deep Indigo / Slate shades so icons and text remain sharp on white surfaces.
     */
    @Composable
    @ReadOnlyComposable
    fun resolveAccent(hex: String?, fallback: Color = colors.accent): Color {
        val raw = if (hex.isNullOrBlank()) return fallback else {
            runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrNull() ?: return fallback
        }
        if (isDark) return raw
        if (hex.equals("#22D3EE", ignoreCase = true)) return LightPrimary
        return if (raw.luminance() > 0.58f) {
            Color(
                red = (raw.red * 0.52f).coerceIn(0f, 1f),
                green = (raw.green * 0.52f).coerceIn(0f, 1f),
                blue = (raw.blue * 0.60f).coerceIn(0f, 1f),
                alpha = raw.alpha,
            )
        } else if (raw.luminance() > 0.42f) {
            Color(
                red = (raw.red * 0.72f).coerceIn(0f, 1f),
                green = (raw.green * 0.72f).coerceIn(0f, 1f),
                blue = (raw.blue * 0.76f).coerceIn(0f, 1f),
                alpha = raw.alpha,
            )
        } else {
            raw
        }
    }

    /** Computes crisp foreground text/icon color over a solid button filled with [background]. */
    fun onColor(background: Color): Color =
        if (background.luminance() > 0.45f) TextDarkPrimary else Color.White
}

@Composable
fun JaasRemoteTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    useAmoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = when {
        !darkTheme -> JaasLightColorScheme
        useAmoled -> JaasAmoledColorScheme
        else -> JaasDarkColorScheme
    }
    val extendedColors = when {
        !darkTheme -> LightJaasColors
        useAmoled -> AmoledJaasColors
        else -> DarkJaasColors
    }

    CompositionLocalProvider(LocalJaasColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = JaasShapes,
            content = content,
        )
    }
}

/**
 * Pure helper determining whether the active Remote screen background is dark (`true`) or light (`false`)
 * so system status/navigation bar icon appearance matches the active theme or custom background.
 */
fun resolveEffectiveRemoteDark(
    surfaceTheme: RemoteSurfaceTheme,
    customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
): Boolean = when (customBackground.mode) {
    RemoteBackgroundMode.THEME_DEFAULT -> surfaceTheme.isDark
    RemoteBackgroundMode.CUSTOM_COLOR -> parseAccentColor(customBackground.colorHex).luminance() < 0.45f
    RemoteBackgroundMode.CUSTOM_GRADIENT -> {
        val avgLum = (
            parseAccentColor(customBackground.gradientStartHex).luminance() +
                parseAccentColor(customBackground.gradientEndHex).luminance()
            ) / 2f
        avgLum < 0.45f
    }
    RemoteBackgroundMode.CUSTOM_PHOTO -> !customBackground.overlayIsLight
}

@Immutable
data class ResolvedRemotePalette(
    val extendedColors: JaasExtendedColors,
    val colorScheme: ColorScheme,
    val gradientStops: List<Color>,
    val gradientDirection: GradientDirection,
    val customPhotoPath: String?,
    val overlayScrimColor: Color,
    val buttonSurfaceOpacity: Float,
    val isDark: Boolean,
) {
    fun withProfileAccent(
        accentColorHex: String?,
        surfaceTheme: RemoteSurfaceTheme,
    ): ResolvedRemotePalette {
        val shouldApplyCustomAccent = !accentColorHex.isNullOrBlank() && (
            surfaceTheme == RemoteSurfaceTheme.MIDNIGHT_OLED ||
                !accentColorHex.equals("#22D3EE", ignoreCase = true)
            )
        if (!shouldApplyCustomAccent) return this
        val parsed = parseAccentColor(accentColorHex, extendedColors.accent)
        val contrasted = if (extendedColors.isDark) {
            parsed
        } else if (accentColorHex.equals("#22D3EE", ignoreCase = true)) {
            LightPrimary
        } else if (parsed.luminance() > 0.58f) {
            Color(
                red = (parsed.red * 0.52f).coerceIn(0f, 1f),
                green = (parsed.green * 0.52f).coerceIn(0f, 1f),
                blue = (parsed.blue * 0.60f).coerceIn(0f, 1f),
                alpha = parsed.alpha,
            )
        } else if (parsed.luminance() > 0.42f) {
            Color(
                red = (parsed.red * 0.72f).coerceIn(0f, 1f),
                green = (parsed.green * 0.72f).coerceIn(0f, 1f),
                blue = (parsed.blue * 0.76f).coerceIn(0f, 1f),
                alpha = parsed.alpha,
            )
        } else {
            parsed
        }
        val onContrasted = if (contrasted.luminance() > 0.45f) TextDarkPrimary else Color.White
        val updatedExtended = extendedColors.copy(
            accent = contrasted,
            onAccent = onContrasted,
            accentContainer = contrasted.copy(alpha = if (extendedColors.isDark) 0.22f else 0.14f),
            glass = extendedColors.glass.copy(ambientA = contrasted),
        )
        return copy(
            extendedColors = updatedExtended,
            colorScheme = updatedExtended.toMaterialColorScheme(),
        )
    }
}

/**
 * Resolves live palette tokens for the active [RemoteSurfaceTheme] (including Material You
 * `dynamicLightColorScheme` / `dynamicDarkColorScheme` on Android 12+ and multi-stop gradients)
 * layered with any active [CustomBackgroundConfig].
 */
@Composable
fun rememberResolvedRemotePalette(
    surfaceTheme: RemoteSurfaceTheme,
    customBackground: CustomBackgroundConfig,
    baseColors: JaasExtendedColors,
): ResolvedRemotePalette {
    val context = LocalContext.current
    val dynamicScheme = if (surfaceTheme.isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (surfaceTheme.isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    return remember(surfaceTheme, customBackground, baseColors, dynamicScheme) {
        val baseExtended = if (dynamicScheme != null) {
            surfaceTheme.toDynamicExtendedColors(baseColors, dynamicScheme)
        } else {
            surfaceTheme.toJaasExtendedColors(baseColors)
        }

        when (customBackground.mode) {
            RemoteBackgroundMode.THEME_DEFAULT -> {
                val stops = listOfNotNull(
                    surfaceTheme.gradientStartHex?.let { parseAccentColor(it) },
                    surfaceTheme.gradientMidHex?.let { parseAccentColor(it) },
                    surfaceTheme.gradientEndHex?.let { parseAccentColor(it) },
                )
                val finalColors = if (stops.isNotEmpty()) {
                    baseExtended.copy(
                        buttonSurface = baseExtended.buttonSurface.copy(alpha = customBackground.buttonGlassOpacity),
                    )
                } else {
                    baseExtended
                }
                ResolvedRemotePalette(
                    extendedColors = finalColors,
                    colorScheme = finalColors.toMaterialColorScheme(dynamicScheme),
                    gradientStops = stops,
                    gradientDirection = GradientDirection.VERTICAL,
                    customPhotoPath = null,
                    overlayScrimColor = Color.Transparent,
                    buttonSurfaceOpacity = if (stops.isNotEmpty()) customBackground.buttonGlassOpacity else 1f,
                    isDark = surfaceTheme.isDark,
                )
            }

            RemoteBackgroundMode.CUSTOM_COLOR -> {
                val solidBg = parseAccentColor(customBackground.colorHex)
                val dark = solidBg.luminance() < 0.45f
                val adjusted = buildContrastAdjustedColors(
                    base = baseExtended,
                    bg = solidBg,
                    isDark = dark,
                    buttonOpacity = customBackground.buttonGlassOpacity,
                    accent = baseExtended.accent,
                )
                ResolvedRemotePalette(
                    extendedColors = adjusted,
                    colorScheme = adjusted.toMaterialColorScheme(),
                    gradientStops = emptyList(),
                    gradientDirection = GradientDirection.VERTICAL,
                    customPhotoPath = null,
                    overlayScrimColor = Color.Transparent,
                    buttonSurfaceOpacity = customBackground.buttonGlassOpacity,
                    isDark = dark,
                )
            }

            RemoteBackgroundMode.CUSTOM_GRADIENT -> {
                val startC = parseAccentColor(customBackground.gradientStartHex)
                val endC = parseAccentColor(customBackground.gradientEndHex)
                val avgLum = (startC.luminance() + endC.luminance()) / 2f
                val dark = avgLum < 0.45f
                val midBg = Color(
                    red = (startC.red + endC.red) / 2f,
                    green = (startC.green + endC.green) / 2f,
                    blue = (startC.blue + endC.blue) / 2f,
                    alpha = 1f,
                )
                val adjusted = buildContrastAdjustedColors(
                    base = baseExtended,
                    bg = midBg,
                    isDark = dark,
                    buttonOpacity = customBackground.buttonGlassOpacity,
                    accent = baseExtended.accent,
                )
                val scrimTint = if (customBackground.overlayIsLight) Color.White else Color.Black
                ResolvedRemotePalette(
                    extendedColors = adjusted,
                    colorScheme = adjusted.toMaterialColorScheme(),
                    gradientStops = listOf(startC, endC),
                    gradientDirection = customBackground.gradientDirection,
                    customPhotoPath = null,
                    overlayScrimColor = scrimTint.copy(alpha = customBackground.overlayDim.coerceIn(0f, 0.75f)),
                    buttonSurfaceOpacity = customBackground.buttonGlassOpacity,
                    isDark = dark,
                )
            }

            RemoteBackgroundMode.CUSTOM_PHOTO -> {
                val dark = !customBackground.overlayIsLight
                val fallbackBg = if (dark) Color(0xFF0A0D14) else Color(0xFFF4F7FB)
                val adjusted = buildContrastAdjustedColors(
                    base = baseExtended,
                    bg = fallbackBg,
                    isDark = dark,
                    buttonOpacity = customBackground.buttonGlassOpacity,
                    accent = baseExtended.accent,
                )
                val scrimTint = if (customBackground.overlayIsLight) Color.White else Color.Black
                ResolvedRemotePalette(
                    extendedColors = adjusted,
                    colorScheme = adjusted.toMaterialColorScheme(),
                    gradientStops = emptyList(),
                    gradientDirection = GradientDirection.VERTICAL,
                    customPhotoPath = customBackground.photoPath,
                    overlayScrimColor = scrimTint.copy(alpha = customBackground.overlayDim.coerceIn(0f, 0.75f)),
                    buttonSurfaceOpacity = customBackground.buttonGlassOpacity,
                    isDark = dark,
                )
            }
        }
    }
}

private fun buildContrastAdjustedColors(
    base: JaasExtendedColors,
    bg: Color,
    isDark: Boolean,
    buttonOpacity: Float,
    accent: Color,
): JaasExtendedColors {
    val surface = if (isDark) Color(0xFF141923) else Color(0xFFFFFFFF)
    val btn = if (isDark) Color(0xFF1D2433) else Color(0xFFFFFFFF)
    val border = if (isDark) Color(0x4DFFFFFF) else Color(0xFFD0DAE8)
    val text = if (isDark) Color(0xFFF8FAFC) else Color(0xFF111827)
    val muted = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val safeOpacity = buttonOpacity.coerceIn(0.20f, 1.0f)
    val resolvedAccent = if (isDark) accent else {
        if (accent.luminance() > 0.55f) LightPrimary else accent
    }
    val lightBorder = if (safeOpacity < 0.78f) Color(0x99FFFFFF) else Color(0xFFD0DAE8)
    return base.copy(
        isDark = isDark,
        background = bg,
        surface = surface,
        surfaceElevated = btn,
        buttonSurface = btn.copy(alpha = safeOpacity),
        buttonElevated = surface.copy(alpha = (safeOpacity + 0.08f).coerceAtMost(1f)),
        buttonBorder = if (isDark) border else lightBorder,
        padTop = surface.copy(alpha = safeOpacity),
        padBottom = btn.copy(alpha = safeOpacity),
        okSurface = btn.copy(alpha = (safeOpacity + 0.08f).coerceAtMost(1f)),
        statusBarFill = surface.copy(alpha = (safeOpacity * 0.92f).coerceIn(0.20f, 0.96f)),
        statusBarBorder = if (isDark) border else lightBorder,
        divider = border,
        textPrimary = text,
        textSecondary = muted,
        textMuted = muted.copy(alpha = 0.78f),
        accent = resolvedAccent,
        onAccent = if (resolvedAccent.luminance() > 0.45f) TextDarkPrimary else Color.White,
        accentContainer = resolvedAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
        shadow = if (isDark) Color(0x99000000) else Color(0x18171923),
        glass = if (isDark) {
            DarkGlassStyle.copy(
                backdropBase = bg,
                fill = surface.copy(alpha = (safeOpacity * 0.72f).coerceIn(0.20f, 0.90f)),
                fallbackFill = surface.copy(alpha = safeOpacity),
                borderTop = border,
                borderBottom = border.copy(alpha = 0.3f),
                divider = border,
                statusBarFill = surface.copy(alpha = (safeOpacity * 0.86f).coerceIn(0.20f, 0.96f)),
                statusBarBorder = border,
            )
        } else {
            LightGlassStyle.copy(
                backdropBase = bg,
                fill = surface.copy(alpha = (safeOpacity * 0.88f).coerceIn(0.20f, 0.96f)),
                fallbackFill = surface.copy(alpha = safeOpacity),
                borderTop = Color.White,
                borderBottom = lightBorder,
                divider = border,
                statusBarFill = surface.copy(alpha = (safeOpacity * 0.92f).coerceIn(0.20f, 0.96f)),
                statusBarBorder = lightBorder,
            )
        },
    )
}

private fun RemoteSurfaceTheme.toDynamicExtendedColors(
    base: JaasExtendedColors,
    scheme: ColorScheme,
): JaasExtendedColors {
    val bg = scheme.background
    val surf = scheme.surfaceContainerLow
    val btn = scheme.surfaceContainerHigh
    val border = scheme.outlineVariant
    val text = scheme.onSurface
    val muted = scheme.onSurfaceVariant
    val themeAccent = scheme.primary
    val glassStyle = if (isDark) {
        DarkGlassStyle.copy(
            backdropBase = bg,
            fill = surf.copy(alpha = 0.65f),
            fallbackFill = surf.copy(alpha = 0.88f),
            borderTop = border.copy(alpha = 0.7f),
            borderBottom = border.copy(alpha = 0.3f),
            divider = border,
            statusBarFill = surf.copy(alpha = 0.78f),
            statusBarBorder = border,
            ambientA = themeAccent,
            ambientB = scheme.tertiary,
        )
    } else {
        LightGlassStyle.copy(
            backdropBase = bg,
            fill = surf.copy(alpha = 0.86f),
            fallbackFill = surf.copy(alpha = 0.95f),
            borderTop = Color.White,
            borderBottom = border,
            divider = border,
            statusBarFill = surf.copy(alpha = 0.92f),
            statusBarBorder = border,
            ambientA = themeAccent.copy(alpha = 0.42f),
            ambientB = scheme.secondaryContainer,
        )
    }
    return base.copy(
        isDark = isDark,
        background = bg,
        surface = surf,
        surfaceElevated = btn,
        buttonSurface = btn,
        buttonElevated = surf,
        buttonBorder = border,
        padTop = surf,
        padBottom = btn,
        okSurface = btn,
        statusBarFill = surf,
        statusBarBorder = border,
        divider = border,
        textPrimary = text,
        textSecondary = muted,
        textMuted = muted.copy(alpha = 0.78f),
        accent = themeAccent,
        onAccent = scheme.onPrimary,
        accentContainer = scheme.primaryContainer,
        shadow = if (isDark) Color(0x99000000) else Color(0x18171923),
        glass = glassStyle,
    )
}

fun JaasExtendedColors.toMaterialColorScheme(dynamicOverride: ColorScheme? = null): ColorScheme {
    if (dynamicOverride != null) return dynamicOverride
    return if (isDark) {
        JaasDarkColorScheme.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = buttonSurface,
            onSurfaceVariant = textSecondary,
            outline = buttonBorder,
        )
    } else {
        JaasLightColorScheme.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentContainer,
            background = background,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = buttonBorder,
        )
    }
}

/**
 * Projects any of the 13 [RemoteSurfaceTheme]s onto [JaasExtendedColors] so headers,
 * status bars, mode tabs, edit toolbars, and control tiles remain crisp and
 * high-contrast regardless of the system's OS light/dark mode.
 */
fun RemoteSurfaceTheme.toJaasExtendedColors(base: JaasExtendedColors): JaasExtendedColors {
    val bg = parseAccentColor(bgHex)
    val surf = parseAccentColor(surfaceHex)
    val btn = parseAccentColor(buttonHex)
    val border = parseAccentColor(borderHex)
    val text = parseAccentColor(textHex)
    val muted = parseAccentColor(mutedTextHex)
    val themeAccent = parseAccentColor(accentHex)
    val glassStyle = if (isDark) {
        DarkGlassStyle.copy(
            backdropBase = bg,
            fill = surf.copy(alpha = 0.56f),
            fallbackFill = surf.copy(alpha = 0.86f),
            borderTop = border.copy(alpha = 0.65f),
            borderBottom = border.copy(alpha = 0.25f),
            divider = border.copy(alpha = 0.55f),
            statusBarFill = surf.copy(alpha = 0.72f),
            statusBarBorder = border.copy(alpha = 0.55f),
            ambientA = themeAccent,
            ambientB = btn,
        )
    } else {
        LightGlassStyle.copy(
            backdropBase = bg,
            fill = surf.copy(alpha = 0.82f),
            fallbackFill = surf.copy(alpha = 0.94f),
            borderTop = Color.White,
            borderBottom = border,
            divider = border,
            statusBarFill = surf.copy(alpha = 0.90f),
            statusBarBorder = border,
            ambientA = themeAccent.copy(alpha = 0.45f),
            ambientB = border,
        )
    }
    return base.copy(
        isDark = isDark,
        background = bg,
        surface = surf,
        surfaceElevated = btn,
        buttonSurface = btn,
        buttonElevated = surf,
        buttonBorder = border,
        padTop = surf,
        padBottom = btn,
        okSurface = if (isDark) btn else surf,
        statusBarFill = surf,
        statusBarBorder = border,
        divider = border,
        textPrimary = text,
        textSecondary = muted,
        textMuted = muted.copy(alpha = 0.78f),
        accent = themeAccent,
        onAccent = if (isDark) Color.Black else Color.White,
        accentContainer = themeAccent.copy(alpha = if (isDark) 0.20f else 0.14f),
        shadow = if (isDark) Color(0x99000000) else Color(0x18171923),
        glass = glassStyle,
    )
}
