package com.example.jaasremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.JaasTheme
import java.io.File

/**
 * Renders the real cached TV app PNG icon downloaded from JAAS Remote TV Companion,
 * falling back cleanly to a crisp typographic monogram when offline or unavailable.
 */
@Composable
fun TvAppIconView(
    appName: String,
    localIconPath: String?,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
    accentHex: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val iconFile = remember(localIconPath) {
        localIconPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
    val shape = RoundedCornerShape(cornerRadius)
    val accentTint = JaasTheme.resolveAccent(accentHex, colors.accent)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (colors.isDark) colors.surface else colors.surfaceElevated)
            .border(1.dp, colors.buttonBorder, shape),
    ) {
        if (iconFile != null) {
            AsyncImage(
                model = iconFile,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val monogram = appName
                .trim()
                .split(Regex("\\s+"))
                .take(2)
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .joinToString("")
                .ifBlank { "?" }
            Text(
                text = monogram,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentTint.copy(alpha = 0.92f).takeIf { monogram != "?" } ?: colors.textPrimary,
            )
        }
    }
}
