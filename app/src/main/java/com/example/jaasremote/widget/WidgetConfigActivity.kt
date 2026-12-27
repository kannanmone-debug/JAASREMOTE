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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaasremote.domain.model.AppThemeMode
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
 * Shared configuration Activity launched when adding or reconfiguring any of the 4 JAAS widgets.
 * Persists per-widget appearance, accent color, and selected apps in Room `widget_configs`.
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
        var accentHex by remember { mutableStateOf("#22D3EE") }
        var availableApps by remember { mutableStateOf<List<TvAppItem>>(emptyList()) }
        val selectedPkgs = remember { mutableStateListOf<String>() }

        LaunchedEffect(appWidgetId) {
            val ep = JaasWidgetHelper.entryPoint(this@WidgetConfigActivity)
            ep.customizationRepository().getWidgetConfig(appWidgetId)?.let { existing ->
                appearance = existing.appearance
                accentHex = existing.accentColorHex
                selectedPkgs.clear()
                selectedPkgs.addAll(existing.selectedAppPackages)
            }
            if (widgetType == WidgetType.FAVORITE_APPS) {
                val device = ep.tvRepository().selectedDevice.first()
                if (device != null) {
                    availableApps = ep.appLibraryRepository().observeApps(device.id).first()
                        .filter { it.isInstalled }
                        .sortedWith(compareByDescending<TvAppItem> { it.isFavorite }.thenBy { it.effectiveLabel.lowercase() })
                }
            }
        }

        val accent = JaasTheme.resolveAccent(accentHex, colors.accent)
        val onAccent = JaasTheme.onColor(accent)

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
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Configure ${widgetType.label}", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text(
                    "Choose appearance and accent color. Widgets always report real TV connection status honestly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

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
                                .clickable { appearance = opt },
                        ) {
                            Text(opt.label, style = MaterialTheme.typography.labelLarge, color = if (active) accent else colors.textPrimary)
                        }
                    }
                }

                Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RemoteCustomizationConfig.ACCENT_PRESETS.forEach { (_, hex) ->
                        val swatch = parseAccentColor(hex)
                        val active = accentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) (if (colors.isDark) Color.White else colors.textPrimary) else colors.buttonBorder,
                                    shape = CircleShape,
                                )
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .clickable { accentHex = hex },
                        )
                    }
                }

                if (widgetType == WidgetType.FAVORITE_APPS) {
                    Text("Select up to 4 TV Apps", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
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
                                        .clickable {
                                            if (checked) selectedPkgs.remove(app.packageName)
                                            else if (selectedPkgs.size < 4) selectedPkgs.add(app.packageName)
                                        }
                                        .padding(vertical = 4.dp),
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
                                    Text(app.effectiveLabel, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onCancel, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val config = WidgetInstanceConfig(
                                appWidgetId = appWidgetId,
                                widgetType = widgetType,
                                appearance = appearance,
                                accentColorHex = accentHex,
                                selectedAppPackages = selectedPkgs.toList(),
                            )
                            scope.launch {
                                val ep = JaasWidgetHelper.entryPoint(this@WidgetConfigActivity)
                                ep.customizationRepository().saveWidgetConfig(config)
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
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Save Widget")
                    }
                }
            }
        }
    }
}
