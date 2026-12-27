package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.AppThemeMode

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
