package com.example.jaasremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.jaasremote.domain.model.QuickAppShortcutsPrefs
import com.example.jaasremote.domain.model.QuickAppsStripConfig
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasTheme

/**
 * Compact horizontal Quick TV App shortcut strip shown on the main Remote screen.
 * Includes built-in presets (YouTube, Netflix, Prime Video, Hotstar/JioHotstar, TV Settings),
 * pinned Companion apps, an All Apps button, and an inline Customize sheet to pin, reorder,
 * add, or hide any installed TV app.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FavoriteAppsStrip(
    favorites: List<TvAppItem>,
    launchingPackage: String?,
    surfaceStyle: RemoteSurfaceStyle,
    onLaunchApp: (TvAppItem) -> Unit,
    onOpenAppsLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    installedApps: List<TvAppItem> = favorites,
    onLaunchQuickShortcut: ((QuickTvAppShortcut) -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = JaasTheme.colors
    var stripConfig by remember { mutableStateOf(QuickAppShortcutsPrefs.load(context)) }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val mergedApps = remember(installedApps, favorites) {
        (installedApps + favorites).distinctBy { it.packageName }
    }
    val installedByPkg = remember(mergedApps) { mergedApps.associateBy { it.packageName } }
    val stripItems = remember(stripConfig, mergedApps) {
        QuickTvAppShortcut.resolveStripShortcuts(stripConfig, mergedApps)
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("favorite_apps_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(start = 2.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(stripItems, key = { it.packageName }) { shortcut ->
            val matchedApp = installedByPkg[shortcut.packageName]
            val isLaunching = launchingPackage == shortcut.packageName
            val badgeColor = parseAccentColor(shortcut.colorHex)

            AdaptiveSurfaceBox(
                surfaceStyle = surfaceStyle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .defaultMinSize(minWidth = 48.dp)
                    .clickable(enabled = !isLaunching) {
                        if (onLaunchQuickShortcut != null) {
                            onLaunchQuickShortcut(shortcut)
                        } else if (matchedApp != null) {
                            onLaunchApp(matchedApp)
                        }
                    }
                    .testTag("favorite_strip_${shortcut.packageName}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 9.dp),
                ) {
                    if (isLaunching) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else if (matchedApp?.localIconPath != null) {
                        TvAppIconView(
                            appName = matchedApp.effectiveLabel,
                            localIconPath = matchedApp.localIconPath,
                            size = 24.dp,
                            cornerRadius = 7.dp,
                            accentHex = matchedApp.accentColorHex,
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(badgeColor.copy(alpha = 0.22f)),
                        ) {
                            val icon = when (shortcut.packageName) {
                                QuickTvAppShortcut.YOUTUBE.packageName -> Icons.Rounded.PlayArrow
                                QuickTvAppShortcut.TV_SETTINGS.packageName -> Icons.Rounded.Settings
                                QuickTvAppShortcut.NETFLIX.packageName,
                                QuickTvAppShortcut.PRIME_VIDEO.packageName,
                                -> Icons.Rounded.Movie
                                else -> null
                            }
                            if (icon != null) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = shortcut.label,
                                    tint = badgeColor,
                                    modifier = Modifier.size(15.dp),
                                )
                            } else {
                                Text(
                                    text = shortcut.label.take(1).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                )
                            }
                        }
                    }
                    Text(
                        text = shortcut.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Trailing All Apps pill to open the full App Library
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
                        text = "All Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }

        // Compact Customize button to pin, reorder, add, or hide quick TV apps
        item(key = "__customize_apps__") {
            AdaptiveSurfaceBox(
                surfaceStyle = surfaceStyle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .size(48.dp)
                    .clickable { showCustomizeSheet = true }
                    .testTag("customize_quick_apps_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Customize quick TV apps",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (showCustomizeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
        ) {
            val activeList = stripItems
            val activePackages = activeList.map { it.packageName }.toSet()

            fun updateConfig(next: QuickAppsStripConfig) {
                stripConfig = next
                QuickAppShortcutsPrefs.save(context, next)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Quick TV Apps",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    TextButton(
                        onClick = {
                            QuickAppShortcutsPrefs.resetDefaults(context)
                            stripConfig = QuickAppsStripConfig()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Reset Defaults")
                    }
                }
                Text(
                    text = "Pin, reorder, or hide shortcuts. Launches use TV Companion or Wi-Fi ATV v2 even when Bluetooth is active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                // Current ordered shortcuts
                if (activeList.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.background.copy(alpha = 0.45f))
                            .border(1.dp, colors.buttonBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        activeList.forEachIndexed { idx, item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${idx + 1}. ${item.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 6.dp),
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val ordered = activeList.map { it.packageName }.toMutableList()
                                            val moved = ordered.removeAt(idx)
                                            ordered.add(idx - 1, moved)
                                            updateConfig(stripConfig.copy(pinnedPackages = ordered))
                                        }
                                    },
                                    enabled = idx > 0,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move ${item.label} up",
                                        tint = if (idx > 0) colors.textPrimary else colors.textMuted,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < activeList.lastIndex) {
                                            val ordered = activeList.map { it.packageName }.toMutableList()
                                            val moved = ordered.removeAt(idx)
                                            ordered.add(idx + 1, moved)
                                            updateConfig(stripConfig.copy(pinnedPackages = ordered))
                                        }
                                    },
                                    enabled = idx < activeList.lastIndex,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move ${item.label} down",
                                        tint = if (idx < activeList.lastIndex) colors.textPrimary else colors.textMuted,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val ordered = activeList.map { it.packageName }
                                            .filterNot { it == item.packageName }
                                        updateConfig(
                                            stripConfig.copy(
                                                pinnedPackages = ordered,
                                                hiddenPackages = stripConfig.hiddenPackages + item.packageName,
                                            ),
                                        )
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = "Hide ${item.label}",
                                        tint = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Add hidden presets or any installed TV Companion app
                val addablePresets = QuickTvAppShortcut.DEFAULT_PRESETS.filterNot { preset ->
                    preset.packageName in activePackages ||
                        (preset.packageName == QuickTvAppShortcut.HOTSTAR.packageName &&
                            activePackages.any { it.contains("hotstar", ignoreCase = true) })
                }
                val addableInstalled = mergedApps.filterNot { it.packageName in activePackages }

                if (addablePresets.isNotEmpty() || addableInstalled.isNotEmpty()) {
                    Text(
                        text = "Add or Unhide TV App",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        addablePresets.forEach { preset ->
                            QuickAppAddChip(
                                label = preset.label,
                                accent = colors.accent,
                                border = colors.buttonBorder,
                                textColor = colors.textPrimary,
                                bgColor = colors.background.copy(alpha = 0.5f),
                                onClick = {
                                    val nextPinned = (activeList.map { it.packageName } + preset.packageName).distinct()
                                    updateConfig(
                                        stripConfig.copy(
                                            pinnedPackages = nextPinned,
                                            hiddenPackages = stripConfig.hiddenPackages - preset.packageName,
                                        ),
                                    )
                                },
                            )
                        }
                        addableInstalled.take(16).forEach { app ->
                            QuickAppAddChip(
                                label = app.effectiveLabel,
                                accent = colors.accent,
                                border = colors.buttonBorder,
                                textColor = colors.textPrimary,
                                bgColor = colors.background.copy(alpha = 0.5f),
                                onClick = {
                                    val nextPinned = (activeList.map { it.packageName } + app.packageName).distinct()
                                    updateConfig(
                                        stripConfig.copy(
                                            pinnedPackages = nextPinned,
                                            hiddenPackages = stripConfig.hiddenPackages - app.packageName,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickAppAddChip(
    label: String,
    accent: Color,
    border: Color,
    textColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
        )
    }
}
