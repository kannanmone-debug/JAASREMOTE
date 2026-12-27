package com.example.jaasremote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidManager
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.WidgetAppearance
import com.example.jaasremote.domain.model.WidgetInstanceConfig
import com.example.jaasremote.domain.model.WidgetType
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface JaasWidgetEntryPoint {
    fun connectionManager(): TvConnectionManager
    fun bluetoothHidManager(): BluetoothHidManager
    fun customizationRepository(): CustomizationRepository
    fun appLibraryRepository(): TvAppLibraryRepository
    fun tvRepository(): TvRepository
}

/**
 * Shared widget renderer & secure action router.
 * Reuses the app's single TvConnectionManager & authenticated TvAppLibraryRepository
 * (no parallel or insecure sockets) and reports disconnected states honestly.
 */
object JaasWidgetHelper {
    const val ACTION_SEND_COMMAND = "com.jaas.remote.widget.ACTION_SEND_COMMAND"
    const val ACTION_LAUNCH_APP = "com.jaas.remote.widget.ACTION_LAUNCH_APP"
    const val EXTRA_COMMAND_NAME = "extra_command_name"
    const val EXTRA_APP_PACKAGE = "extra_app_package"
    const val EXTRA_FROM_TILE_OR_WIDGET = "extra_from_tile_or_widget"

    fun entryPoint(context: Context): JaasWidgetEntryPoint =
        EntryPointAccessors.fromApplication(context.applicationContext, JaasWidgetEntryPoint::class.java)

    fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FROM_TILE_OR_WIDGET, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun commandPendingIntent(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        command: RemoteCommand,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_SEND_COMMAND
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(EXTRA_COMMAND_NAME, command.name)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun launchAppPendingIntent(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        packageName: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_LAUNCH_APP
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(EXTRA_APP_PACKAGE, packageName)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun applyAppearance(
        views: RemoteViews,
        config: WidgetInstanceConfig?,
        widgetType: WidgetType? = config?.widgetType,
    ) {
        val appearance = config?.appearance ?: WidgetAppearance.DARK
        val isLight = appearance == WidgetAppearance.LIGHT
        val bgRes = when (appearance) {
            WidgetAppearance.DARK -> R.drawable.bg_widget_dark
            WidgetAppearance.LIGHT -> R.drawable.bg_widget_light
            WidgetAppearance.GLASS -> R.drawable.bg_widget_glass
        }
        val btnBgRes = if (isLight) R.drawable.bg_widget_btn_light else R.drawable.bg_widget_btn
        val titleColor = if (isLight) Color.parseColor("#171923") else Color.parseColor("#F4F6FA")
        val btnTextColor = if (isLight) Color.parseColor("#171923") else Color.parseColor("#F4F6FA")
        val powerTextColor = if (isLight) Color.parseColor("#DC2626") else Color.parseColor("#F87171")

        views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
        views.setTextColor(R.id.widget_title, titleColor)

        val buttonIds = when (widgetType) {
            WidgetType.MINI_REMOTE -> listOf(
                R.id.btn_up, R.id.btn_down, R.id.btn_left, R.id.btn_right,
                R.id.btn_ok, R.id.btn_back, R.id.btn_home,
            )
            WidgetType.MEDIA_REMOTE -> listOf(
                R.id.btn_prev, R.id.btn_play_pause, R.id.btn_next,
                R.id.btn_vol_down, R.id.btn_mute, R.id.btn_vol_up,
            )
            WidgetType.QUICK_CONTROL -> listOf(
                R.id.btn_power, R.id.btn_home, R.id.btn_back, R.id.btn_mute,
            )
            WidgetType.FAVORITE_APPS -> listOf(
                R.id.btn_app_1, R.id.btn_app_2, R.id.btn_app_3, R.id.btn_app_4,
            )
            null -> emptyList()
        }
        buttonIds.forEach { btnId ->
            views.setInt(btnId, "setBackgroundResource", btnBgRes)
            views.setTextColor(btnId, if (btnId == R.id.btn_power) powerTextColor else btnTextColor)
        }
    }

    fun applyConnectionStatus(views: RemoteViews, state: ConnectionState, isLight: Boolean = false) {
        when (state) {
            is ConnectionState.Connected -> {
                views.setTextViewText(R.id.widget_status, "Connected · ${state.protocol.shortLabel}")
                views.setTextColor(
                    R.id.widget_status,
                    Color.parseColor(if (isLight) "#16A34A" else "#34D399"),
                )
            }
            is ConnectionState.Connecting,
            is ConnectionState.Reconnecting -> {
                views.setTextViewText(R.id.widget_status, "Connecting…")
                views.setTextColor(
                    R.id.widget_status,
                    Color.parseColor(if (isLight) "#4057D6" else "#22D3EE"),
                )
            }
            else -> {
                views.setTextViewText(R.id.widget_status, "Disconnected · Tap to open")
                views.setTextColor(
                    R.id.widget_status,
                    Color.parseColor(if (isLight) "#D97706" else "#FBBF24"),
                )
            }
        }
    }

    fun parseAccentInt(hex: String?, isLight: Boolean = false): Int {
        val trimmed = hex?.trim().orEmpty()
        if (isLight && trimmed.equals("#22D3EE", ignoreCase = true)) {
            return Color.parseColor("#4057D6")
        }
        val raw = runCatching {
            Color.parseColor(trimmed)
        }.getOrDefault(Color.parseColor(if (isLight) "#4057D6" else "#22D3EE"))
        if (!isLight) return raw

        val r = Color.red(raw) / 255f
        val g = Color.green(raw) / 255f
        val b = Color.blue(raw) / 255f
        val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
        val scale = when {
            luminance > 0.58f -> 0.52f
            luminance > 0.42f -> 0.72f
            else -> 1f
        }
        if (scale == 1f) return raw
        val blueScale = if (luminance > 0.58f) 0.60f else 0.76f
        return Color.rgb(
            (Color.red(raw) * scale).toInt().coerceIn(0, 255),
            (Color.green(raw) * scale).toInt().coerceIn(0, 255),
            (Color.blue(raw) * blueScale).toInt().coerceIn(0, 255),
        )
    }

    suspend fun handleCommandBroadcast(context: Context, intent: Intent) {
        val cmdName = intent.getStringExtra(EXTRA_COMMAND_NAME) ?: return
        val command = runCatching { RemoteCommand.valueOf(cmdName) }.getOrNull() ?: return
        val ep = entryPoint(context)
        val state = ep.connectionManager().connectionState.value
        if (!state.isConnected) {
            // Honest behavior: never pretend a command was delivered; open main app to reconnect.
            refreshAllWidgets(context)
            runCatching {
                context.startActivity(
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(EXTRA_FROM_TILE_OR_WIDGET, true)
                    },
                )
            }
            return
        }
        ep.connectionManager().sendCommand(command)
        refreshAllWidgets(context)
    }

    suspend fun handleLaunchAppBroadcast(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_APP_PACKAGE) ?: return
        val ep = entryPoint(context)
        val device = ep.tvRepository().selectedDevice.first()
        if (device == null) {
            openMainAppForReconnect(context)
            return
        }
        val apps = ep.appLibraryRepository().observeApps(device.id).first()
        val matched = apps.firstOrNull { it.packageName == pkg && it.isInstalled }
        if (matched == null) {
            openMainAppForReconnect(context)
            return
        }
        val res = ep.appLibraryRepository().launchApp(device.id, matched)
        if (res.isFailure) {
            openMainAppForReconnect(context)
        }
        refreshAllWidgets(context)
    }

    private fun openMainAppForReconnect(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_FROM_TILE_OR_WIDGET, true)
                },
            )
        }
    }

    suspend fun loadFavoriteAppsForWidget(
        context: Context,
        config: WidgetInstanceConfig?,
    ): List<TvAppItem> {
        val ep = entryPoint(context)
        val device = ep.tvRepository().selectedDevice.first() ?: return emptyList()
        val all = ep.appLibraryRepository().observeApps(device.id).first()
            .filter { it.isInstalled }
        val selectedPkgs = config?.selectedAppPackages.orEmpty()
        return if (selectedPkgs.isNotEmpty()) {
            selectedPkgs.mapNotNull { pkg -> all.firstOrNull { it.packageName == pkg } }.take(4)
        } else {
            all.filter { it.isFavorite && !it.isHidden }
                .sortedBy { it.displayOrder }
                .take(4)
        }
    }

    suspend fun refreshAllWidgets(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        listOf(
            MiniRemoteWidgetProvider::class.java to WidgetType.MINI_REMOTE,
            MediaRemoteWidgetProvider::class.java to WidgetType.MEDIA_REMOTE,
            FavoriteAppsWidgetProvider::class.java to WidgetType.FAVORITE_APPS,
            QuickControlWidgetProvider::class.java to WidgetType.QUICK_CONTROL,
        ).forEach { (cls, type) ->
            val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
            ids.forEach { id ->
                updateSingleWidget(context, mgr, id, type, cls)
            }
        }
    }

    suspend fun updateSingleWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        widgetType: WidgetType,
        providerClass: Class<*>,
    ) {
        val ep = entryPoint(context)
        val config = ep.customizationRepository().getWidgetConfig(appWidgetId)
        val connState = ep.connectionManager().connectionState.value
        val isLight = config?.appearance == WidgetAppearance.LIGHT
        val accent = parseAccentInt(config?.accentColorHex, isLight = isLight)

        val layoutId = when (widgetType) {
            WidgetType.MINI_REMOTE -> R.layout.widget_mini_remote
            WidgetType.MEDIA_REMOTE -> R.layout.widget_media_remote
            WidgetType.FAVORITE_APPS -> R.layout.widget_favorite_apps
            WidgetType.QUICK_CONTROL -> R.layout.widget_quick_control
        }
        val views = RemoteViews(context.packageName, layoutId)
        applyAppearance(views, config, widgetType)
        applyConnectionStatus(views, connState, isLight)
        views.setOnClickPendingIntent(R.id.widget_title, openAppPendingIntent(context, appWidgetId * 100 + 1))
        views.setOnClickPendingIntent(R.id.widget_status, openAppPendingIntent(context, appWidgetId * 100 + 2))

        when (widgetType) {
            WidgetType.MINI_REMOTE -> {
                views.setTextColor(R.id.btn_ok, accent)
                bindCommand(context, views, R.id.btn_up, providerClass, appWidgetId, RemoteCommand.UP, 10)
                bindCommand(context, views, R.id.btn_down, providerClass, appWidgetId, RemoteCommand.DOWN, 11)
                bindCommand(context, views, R.id.btn_left, providerClass, appWidgetId, RemoteCommand.LEFT, 12)
                bindCommand(context, views, R.id.btn_right, providerClass, appWidgetId, RemoteCommand.RIGHT, 13)
                bindCommand(context, views, R.id.btn_ok, providerClass, appWidgetId, RemoteCommand.OK, 14)
                bindCommand(context, views, R.id.btn_back, providerClass, appWidgetId, RemoteCommand.BACK, 15)
                bindCommand(context, views, R.id.btn_home, providerClass, appWidgetId, RemoteCommand.HOME, 16)
            }
            WidgetType.MEDIA_REMOTE -> {
                views.setTextColor(R.id.btn_play_pause, accent)
                bindCommand(context, views, R.id.btn_prev, providerClass, appWidgetId, RemoteCommand.MEDIA_PREVIOUS, 20)
                bindCommand(context, views, R.id.btn_play_pause, providerClass, appWidgetId, RemoteCommand.PLAY_PAUSE, 21)
                bindCommand(context, views, R.id.btn_next, providerClass, appWidgetId, RemoteCommand.MEDIA_NEXT, 22)
                bindCommand(context, views, R.id.btn_vol_down, providerClass, appWidgetId, RemoteCommand.VOLUME_DOWN, 23)
                bindCommand(context, views, R.id.btn_mute, providerClass, appWidgetId, RemoteCommand.MUTE, 24)
                bindCommand(context, views, R.id.btn_vol_up, providerClass, appWidgetId, RemoteCommand.VOLUME_UP, 25)
            }
            WidgetType.QUICK_CONTROL -> {
                bindCommand(context, views, R.id.btn_power, providerClass, appWidgetId, RemoteCommand.POWER, 30)
                bindCommand(context, views, R.id.btn_home, providerClass, appWidgetId, RemoteCommand.HOME, 31)
                bindCommand(context, views, R.id.btn_back, providerClass, appWidgetId, RemoteCommand.BACK, 32)
                bindCommand(context, views, R.id.btn_mute, providerClass, appWidgetId, RemoteCommand.MUTE, 33)
            }
            WidgetType.FAVORITE_APPS -> {
                val favs = loadFavoriteAppsForWidget(context, config)
                val slotIds = listOf(R.id.btn_app_1, R.id.btn_app_2, R.id.btn_app_3, R.id.btn_app_4)
                val emptySlotColor = Color.parseColor(if (isLight) "#687080" else "#9CA3AF")
                slotIds.forEachIndexed { idx, btnId ->
                    val app = favs.getOrNull(idx)
                    if (app != null) {
                        views.setTextViewText(btnId, app.effectiveLabel.take(10))
                        views.setTextColor(btnId, accent)
                        views.setOnClickPendingIntent(
                            btnId,
                            launchAppPendingIntent(context, providerClass, appWidgetId, app.packageName, appWidgetId * 100 + 40 + idx),
                        )
                    } else {
                        views.setTextViewText(btnId, if (idx == 0 && favs.isEmpty()) "Open Apps" else "+")
                        views.setTextColor(btnId, emptySlotColor)
                        views.setOnClickPendingIntent(btnId, openAppPendingIntent(context, appWidgetId * 100 + 40 + idx))
                    }
                }
                val companionState = ep.appLibraryRepository().companionState.value
                if (companionState.isPaired) {
                    views.setTextViewText(R.id.widget_status, if (favs.isEmpty()) "Pick apps in JAAS" else "Companion ready")
                    views.setTextColor(R.id.widget_status, Color.parseColor(if (isLight) "#16A34A" else "#34D399"))
                } else {
                    views.setTextViewText(R.id.widget_status, "Pair TV Companion")
                    views.setTextColor(R.id.widget_status, Color.parseColor(if (isLight) "#D97706" else "#FBBF24"))
                }
            }
        }
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun bindCommand(
        context: Context,
        views: RemoteViews,
        viewId: Int,
        providerClass: Class<*>,
        appWidgetId: Int,
        command: RemoteCommand,
        slotOffset: Int,
    ) {
        views.setOnClickPendingIntent(
            viewId,
            commandPendingIntent(context, providerClass, appWidgetId, command, appWidgetId * 100 + slotOffset),
        )
    }
}
