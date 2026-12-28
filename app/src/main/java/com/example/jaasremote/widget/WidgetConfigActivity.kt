package com.example.jaasremote.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.WidgetAppearance
import com.example.jaasremote.domain.model.WidgetInstanceConfig
import com.example.jaasremote.domain.model.WidgetType
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasRemoteTheme
import com.example.ui.theme.JaasTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Shared configuration Activity launched when adding or reconfiguring any of the 4 JAAS widgets
 * (via long-press → gear icon enabled by `widgetFeatures="reconfigurable"`).
 * Persists per-widget appearance, accent color, selected apps, custom shortcut order (up to 12)
 * in Room `widget_configs`, and layout style in `WidgetLayoutPrefs`.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val mgr = AppWidgetManager.getInstance(this)
        val info = mgr.getAppWidgetInfo(appWidgetId)
        val className = info?.provider?.className.orEmpty()
        val widgetType = when {
            className.contains("MediaRemote") -> WidgetType.MEDIA_REMOTE
            className.contains("FavoriteApps") -> WidgetType.FAVORITE_APPS
            className.contains("QuickControl") -> WidgetType.QUICK_CONTROL
            else -> WidgetType.MINI_REMOTE
        }
        val providerClass: Class<*> = when (widgetType) {
            WidgetType.MINI_REMOTE -> MiniRemoteWidgetProvider::class.java
            WidgetType.MEDIA_REMOTE -> MediaRemoteWidgetProvider::class.java
            WidgetType.FAVORITE_APPS -> FavoriteAppsWidgetProvider::class.java
            WidgetType.QUICK_CONTROL -> QuickControlWidgetProvider::class.java
        }

        val ep = JaasWidgetHelper.entryPoint(this)

        setContent {
            val settings by ep.tvRepository().settings.collectAsStateWithLifecycle(initialValue = null)
            val themeMode = settings?.themeMode ?: AppThemeMode.SYSTEM
            val systemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            JaasRemoteTheme(themeMode = themeMode) {
                WidgetConfigContent(
                    appWidgetId = appWidgetId,
                    widgetType = widgetType,
                    onSave = { _ ->
                        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, result)
                        finish()
                    },
                    onCancel = { finish() },
                    providerClass = providerClass,
                )
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun WidgetConfigContent(
        appWidgetId: Int,
        widgetType: WidgetType,
        providerClass: Class<*>,
        onSave: (WidgetInstanceConfig) -> Unit,
        onCancel: () -> Unit,
    ) {
        val colors = JaasTheme.colors
        val scope = rememberCoroutineScope()
        var appearance by remember {
            mutableStateOf(if (colors.isDark) WidgetAppearance.DARK else WidgetAppearance.LIGHT)
        }
        var layoutStyle by remember { mutableStateOf(WidgetLayoutStyle.AUTO) }
        var accentHex by remember { mutableStateOf("#22D3EE") }
        var availableApps by remember { mutableStateOf<List<TvAppItem>>(emptyList()) }
        var availableMacros by remember { mutableStateOf<List<InputCustomButton>>(emptyList()) }
        val selectedPkgs = remember { mutableStateListOf<String>() }
        val selectedTokens = remember { mutableStateListOf<String>() }

        LaunchedEffect(appWidgetId) {
            val ep = JaasWidgetHelper.entryPoint(this@WidgetConfigActivity)
            layoutStyle = WidgetLayoutPrefs.getLayoutStyle(this@WidgetConfigActivity, appWidgetId)
            ep.customizationRepository().getWidgetConfig(appWidgetId)?.let { existing ->
                appearance = existing.appearance
                accentHex = existing.accentColorHex
                selectedPkgs.clear()
                selectedPkgs.addAll(existing.selectedAppPackages)
                selectedTokens.clear()
                selectedTokens.addAll(existing.selectedButtons.take(WidgetShortcutItem.MAX_SHORTCUTS))
            }
            availableMacros = runCatching {
                ep.inputStudioRepository().activeProfileFlow.first()
                    .customButtons
                    .filter { it.isMacro }
            }.getOrDefault(emptyList())

            val device = ep.tvRepository().selectedDevice.first()
            if (device != null) {
                availableApps = ep.appLibraryRepository().observeApps(device.id).first()
                    .filter { it.isInstalled }
                    .sortedWith(compareByDescending<TvAppItem> { it.isFavorite }.thenBy { it.effectiveLabel.lowercase() })
            }
        }

        val accent = JaasTheme.resolveAccent(accentHex, colors.accent)
        val onAccent = JaasTheme.onColor(accent)
        val canAddMore = selectedTokens.size < WidgetShortcutItem.MAX_SHORTCUTS

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    "Configure ${widgetType.label}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )
                Text(
                    "Drag the widget edges on your home screen anytime to resize freely. Customize style and up to 12 shortcuts below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                // Appearance
                Text("Appearance", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WidgetAppearance.entries.forEach { opt ->
                        val active = appearance == opt
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) {
                                        if (colors.isDark) accent.copy(alpha = 0.22f) else colors.accentContainer
                                    } else {
                                        colors.surface
                                    },
                                )
                                .border(1.dp, if (active) accent else colors.buttonBorder, RoundedCornerShape(14.dp))
                                .clickable { appearance = opt }
                                .testTag("widget_appearance_${opt.name.lowercase()}"),
                        ) {
                            Text(
                                opt.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) accent else colors.textPrimary,
                            )
                        }
                    }
                }

                // Layout Style
                Text("Layout Style", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WidgetLayoutStyle.entries.forEach { opt ->
                        val active = layoutStyle == opt
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) {
                                        if (colors.isDark) accent.copy(alpha = 0.22f) else colors.accentContainer
                                    } else {
                                        colors.surface
                                    },
                                )
                                .border(1.dp, if (active) accent else colors.buttonBorder, RoundedCornerShape(14.dp))
                                .clickable { layoutStyle = opt }
                                .padding(horizontal = 14.dp)
                                .testTag("widget_layout_${opt.name.lowercase()}"),
                        ) {
                            Text(
                                opt.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) accent else colors.textPrimary,
                            )
                        }
                    }
                }

                // Accent Color
                Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RemoteCustomizationConfig.ACCENT_PRESETS.forEach { (label, hex) ->
                        val swatch = parseAccentColor(hex)
                        val active = accentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) {
                                        if (colors.isDark) Color.White else colors.textPrimary
                                    } else {
                                        colors.buttonBorder
                                    },
                                    shape = CircleShape,
                                )
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .clickable { accentHex = hex }
                                .testTag("widget_accent_${label.lowercase().replace(' ', '_')}"),
                        )
                    }
                }

                // Favorite Apps quick picker (preserved for Favorite Apps widget default view)
                if (widgetType == WidgetType.FAVORITE_APPS) {
                    Text(
                        "Default Favorite TV Apps (up to 4)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                    )
                    if (availableApps.isEmpty()) {
                        Text(
                            "No cached TV apps yet. Pair JAAS Remote TV Companion first — this widget will automatically update once apps are synced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.buttonBorder, RoundedCornerShape(18.dp))
                                .padding(8.dp),
                        ) {
                            availableApps.forEach { app ->
                                val checked = app.packageName in selectedPkgs
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clickable {
                                            if (checked) selectedPkgs.remove(app.packageName)
                                            else if (selectedPkgs.size < 4) selectedPkgs.add(app.packageName)
                                        }
                                        .padding(horizontal = 4.dp),
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { want ->
                                            if (!want) selectedPkgs.remove(app.packageName)
                                            else if (selectedPkgs.size < 4 && app.packageName !in selectedPkgs) {
                                                selectedPkgs.add(app.packageName)
                                            }
                                        },
                                    )
                                    Text(
                                        app.effectiveLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Custom Shortcuts (reorder / remove)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Shortcuts (${selectedTokens.size}/${WidgetShortcutItem.MAX_SHORTCUTS})",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                    )
                    if (selectedTokens.isNotEmpty()) {
                        TextButton(
                            onClick = { selectedTokens.clear() },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("widget_clear_shortcuts_button"),
                        ) {
                            Text("Use Defaults")
                        }
                    }
                }

                if (selectedTokens.isEmpty()) {
                    Text(
                        "Using this widget's default layout. Tap any shortcut below to build a custom grid (up to 12).",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.buttonBorder, RoundedCornerShape(18.dp))
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        selectedTokens.forEachIndexed { idx, token ->
                            val resolved = WidgetShortcutItem.resolve(token, availableMacros, availableApps)
                            val title = resolved?.label ?: token.substringAfter(":")
                            val tagLabel = when {
                                token.startsWith(WidgetShortcutItem.PREFIX_MACRO) -> "Macro"
                                token.startsWith(WidgetShortcutItem.PREFIX_APP) -> "TV App"
                                token.startsWith(WidgetShortcutItem.PREFIX_NAV) -> "Screen"
                                else -> "Control"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                                    Text(
                                        "${idx + 1}. $title",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        tagLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val item = selectedTokens.removeAt(idx)
                                            selectedTokens.add(idx - 1, item)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier.testTag("shortcut_up_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move $title up",
                                        tint = if (idx > 0) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < selectedTokens.lastIndex) {
                                            val item = selectedTokens.removeAt(idx)
                                            selectedTokens.add(idx + 1, item)
                                        }
                                    },
                                    enabled = idx < selectedTokens.lastIndex,
                                    modifier = Modifier.testTag("shortcut_down_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move $title down",
                                        tint = if (idx < selectedTokens.lastIndex) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                                    )
                                }
                                IconButton(
                                    onClick = { selectedTokens.removeAt(idx) },
                                    modifier = Modifier.testTag("shortcut_remove_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove $title",
                                        tint = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Built-in Shortcut Catalog
                Text("Add Built-in Shortcut", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WidgetShortcutItem.BUILT_IN_SHORTCUTS.forEach { item ->
                        val added = item.token in selectedTokens
                        ShortcutAddChip(
                            label = item.label,
                            added = added,
                            enabled = added || canAddMore,
                            accent = accent,
                            isDark = colors.isDark,
                            surface = colors.surface,
                            border = colors.buttonBorder,
                            textPrimary = colors.textPrimary,
                            accentContainer = colors.accentContainer,
                            onClick = {
                                if (added) {
                                    selectedTokens.remove(item.token)
                                } else if (canAddMore) {
                                    selectedTokens.add(item.token)
                                }
                            },
                            testTag = "add_shortcut_${item.label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                        )
                    }
                }

                // Quick TV App Presets Catalog (available even before Companion sync)
                Text("Add Quick TV App", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WidgetShortcutItem.QUICK_APP_SHORTCUTS.forEach { preset ->
                        val resolved = WidgetShortcutItem.resolve(preset.token, availableMacros, availableApps) ?: preset
                        val added = preset.token in selectedTokens
                        ShortcutAddChip(
                            label = resolved.label,
                            added = added,
                            enabled = added || canAddMore,
                            accent = accent,
                            isDark = colors.isDark,
                            surface = colors.surface,
                            border = colors.buttonBorder,
                            textPrimary = colors.textPrimary,
                            accentContainer = colors.accentContainer,
                            onClick = {
                                if (added) {
                                    selectedTokens.remove(preset.token)
                                } else if (canAddMore) {
                                    selectedTokens.add(preset.token)
                                }
                            },
                            testTag = "add_quick_app_${preset.label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                        )
                    }
                }

                // Saved Macros Catalog
                if (availableMacros.isNotEmpty()) {
                    Text("Add Saved Macro", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableMacros.forEach { macro ->
                            val token = "${WidgetShortcutItem.PREFIX_MACRO}${macro.id}"
                            val added = token in selectedTokens
                            ShortcutAddChip(
                                label = macro.label,
                                added = added,
                                enabled = added || canAddMore,
                                accent = accent,
                                isDark = colors.isDark,
                                surface = colors.surface,
                                border = colors.buttonBorder,
                                textPrimary = colors.textPrimary,
                                accentContainer = colors.accentContainer,
                                onClick = {
                                    if (added) selectedTokens.remove(token)
                                    else if (canAddMore) selectedTokens.add(token)
                                },
                                testTag = "add_macro_${macro.id}",
                            )
                        }
                    }
                }

                // Favourite / Installed TV Apps Catalog
                if (availableApps.isNotEmpty()) {
                    Text("Add TV App Shortcut", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableApps.take(12).forEach { app ->
                            val token = "${WidgetShortcutItem.PREFIX_APP}${app.packageName}"
                            val added = token in selectedTokens
                            ShortcutAddChip(
                                label = app.effectiveLabel,
                                added = added,
                                enabled = added || canAddMore,
                                accent = accent,
                                isDark = colors.isDark,
                                surface = colors.surface,
                                border = colors.buttonBorder,
                                textPrimary = colors.textPrimary,
                                accentContainer = colors.accentContainer,
                                onClick = {
                                    if (added) selectedTokens.remove(token)
                                    else if (canAddMore) selectedTokens.add(token)
                                },
                                testTag = "add_app_${app.packageName}",
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("widget_cancel_button"),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val config = WidgetInstanceConfig(
                                appWidgetId = appWidgetId,
                                widgetType = widgetType,
                                appearance = appearance,
                                accentColorHex = accentHex,
                                selectedButtons = selectedTokens.take(WidgetShortcutItem.MAX_SHORTCUTS),
                                selectedAppPackages = selectedPkgs.toList(),
                            )
                            scope.launch {
                                val ep = JaasWidgetHelper.entryPoint(this@WidgetConfigActivity)
                                ep.customizationRepository().saveWidgetConfig(config)
                                WidgetLayoutPrefs.setLayoutStyle(
                                    this@WidgetConfigActivity,
                                    appWidgetId,
                                    layoutStyle,
                                )
                                JaasWidgetHelper.updateSingleWidget(
                                    this@WidgetConfigActivity,
                                    AppWidgetManager.getInstance(this@WidgetConfigActivity),
                                    appWidgetId,
                                    widgetType,
                                    providerClass,
                                )
                                onSave(config)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("widget_save_button"),
                    ) {
                        Text("Save Widget")
                    }
                }
            }
        }
    }

    @Composable
    private fun ShortcutAddChip(
        label: String,
        added: Boolean,
        enabled: Boolean,
        accent: Color,
        isDark: Boolean,
        surface: Color,
        border: Color,
        textPrimary: Color,
        accentContainer: Color,
        onClick: () -> Unit,
        testTag: String,
    ) {
        val bg = if (added) {
            if (isDark) accent.copy(alpha = 0.22f) else accentContainer
        } else {
            surface
        }
        val fg = when {
            added -> accent
            enabled -> textPrimary
            else -> textPrimary.copy(alpha = 0.4f)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(1.dp, if (added) accent else border, RoundedCornerShape(14.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 12.dp)
                .testTag(testTag),
        ) {
            if (!added) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
            )
        }
    }
}
