package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JaasDarkColorScheme = darkColorScheme(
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

val JaasShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun JaasRemoteTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = JaasDarkColorScheme,
        typography = Typography,
        shapes = JaasShapes,
        content = content,
    )
}
