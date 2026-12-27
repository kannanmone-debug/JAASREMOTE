package com.example.jaasremote.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.TvAppItem
import com.example.ui.theme.JaasTheme

/**
 * Compact horizontal Favourite Apps shortcut strip shown optionally on the main Remote screen.
 * Designed to stay slim so it never crowds or disturbs the D-Pad in either theme.
 */
@Composable
fun FavoriteAppsStrip(
    favorites: List<TvAppItem>,
    launchingPackage: String?,
    surfaceStyle: RemoteSurfaceStyle,
    onLaunchApp: (TvAppItem) -> Unit,
    onOpenAppsLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("favorite_apps_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(favorites, key = { it.packageName }) { app ->
            val isLaunching = launchingPackage == app.packageName
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isLaunching) { onLaunchApp(app) }
                    .testTag("favorite_strip_${app.packageName}"),
            ) {
                TvAppIconView(
                    appName = app.effectiveLabel,
                    localIconPath = app.localIconPath,
                    size = 44.dp,
                    cornerRadius = 13.dp,
                    accentHex = app.accentColorHex,
                )
                if (isLaunching) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Trailing compact Apps pill to open the full App Library
        item(key = "__open_apps__") {
            AdaptiveSurfaceBox(
                surfaceStyle = surfaceStyle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onOpenAppsLibrary)
                    .testTag("open_apps_library_pill"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = stringResource(R.string.p3_cd_open_apps),
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (favorites.isEmpty()) stringResource(R.string.p3_apps_title) else "Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}
