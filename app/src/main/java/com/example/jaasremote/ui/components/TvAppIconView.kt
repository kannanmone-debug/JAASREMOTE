package com.example.jaasremote.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.jaasremote.domain.model.TvAppFallbackKind
import com.example.jaasremote.domain.model.TvAppIconResolver
import com.example.ui.theme.JaasTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Bounded in-memory cache of decoded TV app PNG bitmaps keyed by canonical file path + lastModified.
 * Prevents decode flicker during scrolling, tab switching, and Edit Mode drags.
 */
private object TvAppBitmapMemoryCache {
    private val cache = object : LruCache<String, ImageBitmap>(48) {}

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(key, bitmap) }
    }
}

/**
 * Shared reusable TV app icon composable rendering the REAL cached PNG fetched by `:tvcompanion`
 * asynchronously off the main thread (`Dispatchers.IO` -> `BitmapFactory.decodeFile`) with zero
 * tint override so original brand colors remain intact on both Glass and Plain Flat themes.
 *
 * When no cached PNG exists on disk, renders a crisp recognizable brand/monogram badge instead
 * of a generic green TV monitor icon.
 */
@Composable
fun TvAppOriginalIcon(
    appName: String,
    localIconPath: String?,
    modifier: Modifier = Modifier,
    actionOrPackage: String = "",
    size: Dp = 24.dp,
    cornerRadius: Dp = 7.dp,
    accentHex: String? = null,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val sanitizedPath = localIconPath?.takeIf { it.isNotBlank() }

    // Fast synchronous memory cache hit avoids any single-frame blank flicker
    val cacheKeyAndFile = remember(sanitizedPath) {
        sanitizedPath?.let { path ->
            val file = File(path)
            if (file.exists() && file.length() > 0L) {
                "${file.absolutePath}@${file.lastModified()}" to file
            } else {
                null
            }
        }
    }
    val initialBitmap = remember(cacheKeyAndFile?.first) {
        cacheKeyAndFile?.first?.let { TvAppBitmapMemoryCache.get(it) }
    }
    val decodedBitmap by produceState<ImageBitmap?>(
        initialValue = initialBitmap,
        key1 = cacheKeyAndFile?.first,
    ) {
        if (value != null) return@produceState
        val entry = cacheKeyAndFile ?: return@produceState
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeFile(entry.second.absolutePath)?.asImageBitmap()
            }.getOrNull()
        }
        if (loaded != null) {
            TvAppBitmapMemoryCache.put(entry.first, loaded)
            value = loaded
        }
    }

    if (decodedBitmap != null) {
        decodedBitmap?.let { bmp ->
            Image(
                bitmap = bmp,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(shape),
            )
        }
        return
    }

    val colors = JaasTheme.colors
    val fallbackKind = remember(actionOrPackage, appName) {
        TvAppIconResolver.resolveFallbackKind(actionOrPackage = actionOrPackage, label = appName)
    }
    val brandHex = accentHex ?: TvAppIconResolver.defaultBrandColorHex(fallbackKind)
    val brandColor = JaasTheme.resolveAccent(brandHex, colors.accent)
    val fontSize = (size.value * 0.42f).coerceIn(8f, 20f).sp

    when (fallbackKind) {
        TvAppFallbackKind.YOUTUBE -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFEF4444)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = appName,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.68f),
                )
            }
        }
        TvAppFallbackKind.NETFLIX -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF141414)),
            ) {
                Text(
                    text = "N",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = (size.value * 0.56f).coerceIn(10f, 24f).sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = Color(0xFFE50914),
                    maxLines = 1,
                )
            }
        }
        TvAppFallbackKind.PRIME_VIDEO -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF00A8E1)),
            ) {
                Text(
                    text = "P",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = (size.value * 0.52f).coerceIn(10f, 22f).sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        TvAppFallbackKind.HOTSTAR -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF1D4ED8)),
            ) {
                Text(
                    text = "JH",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.36f).coerceIn(7f, 16f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        TvAppFallbackKind.SONYLIV -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF4F46E5)),
            ) {
                Text(
                    text = "LIV",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.31f).coerceIn(7f, 14f).sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.4).sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
        TvAppFallbackKind.PLAY_STORE -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF0F9D58)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shop,
                    contentDescription = appName,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.60f),
                )
            }
        }
        TvAppFallbackKind.FILE_MANAGER -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFF59E0B)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = appName,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.60f),
                )
            }
        }
        TvAppFallbackKind.SETTINGS -> {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = appName,
                tint = colors.textPrimary,
                modifier = modifier.size(size),
            )
        }
        TvAppFallbackKind.INPUT -> {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Input,
                contentDescription = appName,
                tint = colors.textPrimary,
                modifier = modifier.size(size),
            )
        }
        TvAppFallbackKind.JAAS_APP,
        TvAppFallbackKind.MONOGRAM,
        -> {
            val monogram = remember(appName) { TvAppIconResolver.monogramForLabel(appName) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(brandColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                    .border(1.dp, brandColor.copy(alpha = 0.35f), shape),
            ) {
                Text(
                    text = monogram,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (monogram != "?") brandColor else colors.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Backward-compatible wrapper used by TV App Library cards and rows.
 * Delegates directly to [TvAppOriginalIcon] so all lists share the exact same in-memory LRU cache.
 */
@Composable
fun TvAppIconView(
    appName: String,
    localIconPath: String?,
    size: Dp = 48.dp,
    cornerRadius: Dp = 14.dp,
    accentHex: String? = null,
    actionOrPackage: String = "",
    modifier: Modifier = Modifier,
) {
    TvAppOriginalIcon(
        appName = appName,
        localIconPath = localIconPath,
        actionOrPackage = actionOrPackage,
        size = size,
        cornerRadius = cornerRadius,
        accentHex = accentHex,
        modifier = modifier,
    )
}
