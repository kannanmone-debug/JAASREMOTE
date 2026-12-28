package com.example.jaasremote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidManager
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.InputStudioRepository
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.connection.CommandRouteCategory
import com.example.jaasremote.domain.connection.DualTransportRouter
import com.example.jaasremote.domain.connection.MacroExecutionResult
import com.example.jaasremote.domain.connection.MacroRunner
import com.example.jaasremote.domain.connection.RouteDecision
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.WidgetAppearance
import com.example.jaasremote.domain.model.WidgetInstanceConfig
import com.example.jaasremote.domain.model.WidgetType
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface JaasWidgetEntryPoint {
    fun connectionManager(): TvConnectionManager
    fun bluetoothHidManager(): BluetoothHidManager
    fun customizationRepository(): CustomizationRepository
    fun appLibraryRepository(): TvAppLibraryRepository
    fun tvRepository(): TvRepository
    fun inputStudioRepository(): InputStudioRepository
}

/**
 * Shared widget renderer & secure action router.
 * Reuses the app's single TvConnectionManager, BluetoothHidManager, InputStudioRepository,
 * and authenticated TvAppLibraryRepository (zero parallel sockets).
 * Supports free home-screen resizing, per-widget custom shortcuts, macros, and 1-tap auto-connect.
 */
object JaasWidgetHelper {
    const val ACTION_SEND_COMMAND = "com.jaas.remote.widget.ACTION_SEND_COMMAND"
    const val ACTION_LAUNCH_APP = "com.jaas.remote.widget.ACTION_LAUNCH_APP"
    const val ACTION_CONNECT = "com.jaas.remote.widget.ACTION_CONNECT"
    const val ACTION_TRIGGER_MACRO = "com.jaas.remote.widget.ACTION_TRIGGER_MACRO"
    const val ACTION_OPEN_ROUTE = "com.jaas.remote.widget.ACTION_OPEN_ROUTE"

    const val EXTRA_COMMAND_NAME = "extra_command_name"
    const val EXTRA_APP_PACKAGE = "extra_app_package"
    const val EXTRA_MACRO_ID = "extra_macro_id"
    const val EXTRA_OPEN_TARGET = "extra_open_target"
    const val EXTRA_FROM_TILE_OR_WIDGET = "extra_from_tile_or_widget"

    private const val RECONNECT_TIMEOUT_MS = 1800L
    private const val RECONNECT_POLL_MS = 150L

    private val COMPACT_SLOT_IDS = intArrayOf(R.id.slot_0, R.id.slot_1, R.id.slot_2, R.id.slot_3)

    private val GRID_SLOT_IDS = intArrayOf(
        R.id.slot_0, R.id.slot_1, R.id.slot_2,
        R.id.slot_3, R.id.slot_4, R.id.slot_5,
        R.id.slot_6, R.id.slot_7, R.id.slot_8,
        R.id.slot_9, R.id.slot_10, R.id.slot_11,
    )

    private val GRID_ROW_IDS = intArrayOf(
        R.id.grid_row_0, R.id.grid_row_1, R.id.grid_row_2, R.id.grid_row_3,
    )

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

    fun openTargetPendingIntent(
        context: Context,
        target: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FROM_TILE_OR_WIDGET, true)
            putExtra(EXTRA_OPEN_TARGET, target)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun connectPendingIntent(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_CONNECT
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(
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

    fun macroPendingIntent(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        macroId: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_TRIGGER_MACRO
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(EXTRA_MACRO_ID, macroId)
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

    /**
     * Applies surface, title, and button styling to any JAAS widget layout.
     * Backward-compatible when called with `(views, config)` or `(views, config, widgetType)`.
     */
    fun applyAppearance(
        views: RemoteViews,
        config: WidgetInstanceConfig?,
        widgetType: WidgetType? = config?.widgetType,
        layoutResId: Int? = null,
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

        val buttonIds: List<Int> = when (layoutResId) {
            R.layout.widget_compact_bar -> COMPACT_SLOT_IDS.toList()
            R.layout.widget_custom_grid -> GRID_SLOT_IDS.toList()
            R.layout.widget_mini_remote -> listOf(
                R.id.btn_power,
                R.id.btn_up, R.id.btn_down, R.id.btn_left, R.id.btn_right,
                R.id.btn_ok, R.id.btn_back, R.id.btn_home, R.id.btn_mute,
                R.id.btn_vol_down, R.id.btn_play_pause, R.id.btn_vol_up,
            )
            R.layout.widget_media_remote -> listOf(
                R.id.btn_prev, R.id.btn_play_pause, R.id.btn_next,
                R.id.btn_vol_down, R.id.btn_mute, R.id.btn_vol_up,
            )
            R.layout.widget_quick_control -> listOf(
                R.id.btn_power, R.id.btn_home, R.id.btn_back, R.id.btn_mute,
            )
            R.layout.widget_favorite_apps -> listOf(
                R.id.btn_app_1, R.id.btn_app_2, R.id.btn_app_3, R.id.btn_app_4,
            )
            else -> when (widgetType) {
                WidgetType.MINI_REMOTE -> listOf(
                    R.id.btn_power,
                    R.id.btn_up, R.id.btn_down, R.id.btn_left, R.id.btn_right,
                    R.id.btn_ok, R.id.btn_back, R.id.btn_home, R.id.btn_mute,
                    R.id.btn_vol_down, R.id.btn_play_pause, R.id.btn_vol_up,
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
        }
        buttonIds.forEach { btnId ->
            views.setInt(btnId, "setBackgroundResource", btnBgRes)
            views.setTextColor(btnId, if (btnId == R.id.btn_power) powerTextColor else btnTextColor)
        }
    }

    /** Legacy Wi-Fi status helper preserved for P4CustomizationAndWidgetsTest compatibility. */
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

    /** Dual-transport status renderer for both Bluetooth HID and Wi-Fi ATV v2 / MiLink. */
    fun applyDualConnectionStatus(
        views: RemoteViews,
        wifiState: ConnectionState,
        btState: BluetoothHidState,
        preferredTransport: RemoteTransport,
        isLight: Boolean = false,
        compactDotOnly: Boolean = false,
    ) {
        val btConnected = btState.isConnected
        val wifiConnected = wifiState is ConnectionState.Connected
        val connecting = btState.status == BluetoothHidStatus.CONNECTING ||
            btState.status == BluetoothHidStatus.REGISTERING ||
            wifiState is ConnectionState.Connecting ||
            wifiState is ConnectionState.Reconnecting

        val (text, colorHex) = when {
            btConnected && preferredTransport == RemoteTransport.BLUETOOTH ->
                "BT Connected" to if (isLight) "#16A34A" else "#34D399"
            wifiConnected && preferredTransport == RemoteTransport.WIFI ->
                "Wi-Fi Connected" to if (isLight) "#16A34A" else "#34D399"
            btConnected ->
                "BT Connected" to if (isLight) "#16A34A" else "#34D399"
            wifiConnected ->
                "Wi-Fi Connected" to if (isLight) "#16A34A" else "#34D399"
            connecting ->
                "Connecting…" to if (isLight) "#4057D6" else "#22D3EE"
            else ->
                "Connect" to if (isLight) "#D97706" else "#FBBF24"
        }

        val resolvedColor = Color.parseColor(colorHex)
        if (compactDotOnly) {
            views.setTextViewText(R.id.widget_title, "●")
            views.setTextColor(R.id.widget_title, resolvedColor)
            views.setTextViewText(R.id.widget_status, text)
        } else {
            views.setTextViewText(R.id.widget_status, text)
            views.setTextColor(R.id.widget_status, resolvedColor)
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

    private suspend fun getPreferredTransport(ep: JaasWidgetEntryPoint): RemoteTransport =
        runCatching { ep.tvRepository().settings.first().preferredTransport }
            .getOrDefault(RemoteTransport.BLUETOOTH)

    private fun isAnyTransportReady(ep: JaasWidgetEntryPoint): Boolean =
        ep.bluetoothHidManager().state.value.isReadyForCommands ||
            ep.connectionManager().connectionState.value.isConnected

    /**
     * Triggers auto-reconnect on the user's preferred transport (Bluetooth default or Wi-Fi)
     * and waits briefly so a single widget tap can reconnect and send the command automatically.
     */
    private suspend fun ensureConnectedForWidget(
        context: Context,
        ep: JaasWidgetEntryPoint,
        preferred: RemoteTransport,
    ): Boolean {
        if (isAnyTransportReady(ep)) return true
        val btMgr = ep.bluetoothHidManager()
        val connMgr = ep.connectionManager()

        when (preferred) {
            RemoteTransport.BLUETOOTH -> {
                runCatching { btMgr.ensureRegisteredAndConnect() }
            }
            RemoteTransport.WIFI -> {
                val wifiState = connMgr.connectionState.value
                if (wifiState !is ConnectionState.Connecting &&
                    wifiState !is ConnectionState.Reconnecting
                ) {
                    runCatching { connMgr.retry() }
                }
            }
        }
        refreshAllWidgets(context)

        var elapsed = 0L
        while (elapsed < RECONNECT_TIMEOUT_MS) {
            if (isAnyTransportReady(ep)) return true
            delay(RECONNECT_POLL_MS)
            elapsed += RECONNECT_POLL_MS
        }
        return isAnyTransportReady(ep)
    }

    private suspend fun sendRoutedCommand(
        ep: JaasWidgetEntryPoint,
        preferred: RemoteTransport,
        command: RemoteCommand,
    ): CommandResult {
        val connMgr = ep.connectionManager()
        val btMgr = ep.bluetoothHidManager()
        val wifiConnected = connMgr.connectionState.value.isConnected
        val wifiProtocol = connMgr.activeProtocol.value
        val btReady = btMgr.state.value.isReadyForCommands
        val decision = DualTransportRouter.decide(
            category = CommandRouteCategory.TV_CONTROL_COMMAND,
            preferredTransport = preferred,
            wifiConnected = wifiConnected,
            wifiProtocol = wifiProtocol,
            bluetoothReady = btReady,
            hasActiveImeFocus = connMgr.imeState.value.isActive,
            command = command,
        )
        return when (decision) {
            is RouteDecision.UseBluetoothHid -> btMgr.sendCommand(command)
            is RouteDecision.UseWifi -> connMgr.sendCommand(command)
            is RouteDecision.Unavailable -> CommandResult.NotConnected(decision.reason)
        }
    }

    private suspend fun sendRoutedText(
        ep: JaasWidgetEntryPoint,
        preferred: RemoteTransport,
        text: String,
    ): CommandResult {
        val connMgr = ep.connectionManager()
        val btMgr = ep.bluetoothHidManager()
        val hasNonAscii = text.any { it.code > 0x7F }
        val category = if (hasNonAscii) CommandRouteCategory.UNICODE_IME_TEXT else CommandRouteCategory.ASCII_TEXT
        val decision = DualTransportRouter.decide(
            category = category,
            preferredTransport = preferred,
            wifiConnected = connMgr.connectionState.value.isConnected,
            wifiProtocol = connMgr.activeProtocol.value,
            bluetoothReady = btMgr.state.value.isReadyForCommands,
            hasActiveImeFocus = connMgr.imeState.value.isActive,
        )
        return when (decision) {
            is RouteDecision.UseBluetoothHid -> btMgr.sendText(text)
            is RouteDecision.UseWifi -> connMgr.sendImeText(text, replaceAll = false)
            is RouteDecision.Unavailable -> CommandResult.NotConnected(decision.reason)
        }
    }

    suspend fun handleConnectBroadcast(context: Context, @Suppress("UNUSED_PARAMETER") intent: Intent) {
        val ep = entryPoint(context)
        val preferred = getPreferredTransport(ep)
        val connected = ensureConnectedForWidget(context, ep, preferred)
        refreshAllWidgets(context)
        if (!connected) {
            openMainAppForReconnect(context)
        }
    }

    suspend fun handleCommandBroadcast(context: Context, intent: Intent) {
        val cmdName = intent.getStringExtra(EXTRA_COMMAND_NAME) ?: return
        val command = runCatching { RemoteCommand.valueOf(cmdName) }.getOrNull() ?: return
        val ep = entryPoint(context)
        val preferred = getPreferredTransport(ep)
        if (!isAnyTransportReady(ep)) {
            val connected = ensureConnectedForWidget(context, ep, preferred)
            if (!connected) {
                refreshAllWidgets(context)
                openMainAppForReconnect(context)
                return
            }
        }
        val result = sendRoutedCommand(ep, preferred, command)
        refreshAllWidgets(context)
        if (result is CommandResult.NotConnected) {
            openMainAppForReconnect(context)
        }
    }

    suspend fun handleMacroBroadcast(context: Context, intent: Intent) {
        val macroId = intent.getStringExtra(EXTRA_MACRO_ID) ?: return
        val ep = entryPoint(context)
        val profile = runCatching { ep.inputStudioRepository().activeProfileFlow.first() }.getOrNull()
        val macro = profile?.customButtons?.firstOrNull { it.id == macroId && it.isMacro }
        if (macro == null) {
            openMainAppForReconnect(context)
            return
        }
        val preferred = getPreferredTransport(ep)
        if (!isAnyTransportReady(ep)) {
            val connected = ensureConnectedForWidget(context, ep, preferred)
            if (!connected) {
                refreshAllWidgets(context)
                openMainAppForReconnect(context)
                return
            }
        }
        val outcome = MacroRunner.execute(
            steps = macro.macroSteps,
            isStillConnected = { isAnyTransportReady(ep) },
            onCommand = { cmd -> sendRoutedCommand(ep, preferred, cmd) },
            onSendText = { txt -> sendRoutedText(ep, preferred, txt) },
        )
        refreshAllWidgets(context)
        if (outcome is MacroExecutionResult.Cancelled) {
            openMainAppForReconnect(context)
        }
    }

    suspend fun handleLaunchAppBroadcast(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_APP_PACKAGE) ?: return
        val ep = entryPoint(context)
        val device = ep.tvRepository().selectedDevice.first()
        val installedApps = if (device != null) {
            ep.appLibraryRepository().observeApps(device.id).first()
        } else {
            emptyList()
        }
        val matched = if (pkg == com.example.jaasremote.domain.model.QuickTvAppShortcut.HOTSTAR.packageName) {
            com.example.jaasremote.domain.model.QuickTvAppShortcut.resolveHotstarPackage(installedApps)
        } else {
            installedApps.firstOrNull { it.packageName == pkg && it.isInstalled }
        }
        val res = ep.appLibraryRepository().launchQuickApp(
            tvDeviceId = device?.id,
            packageName = matched?.packageName ?: pkg,
            label = matched?.effectiveLabel ?: pkg,
            deepLinkUri = com.example.jaasremote.domain.model.QuickTvAppShortcut.deepLinkForPackage(
                matched?.packageName ?: pkg,
            ),
            launchActivity = matched?.launchActivity,
            connectionManager = ep.connectionManager(),
        )
        if (res.isFailure) {
            openMainAppForReconnect(context)
        }
        refreshAllWidgets(context)
    }

    fun openMainAppForReconnect(context: Context, target: String? = null) {
        runCatching {
            context.startActivity(
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_FROM_TILE_OR_WIDGET, true)
                    if (!target.isNullOrBlank()) {
                        putExtra(EXTRA_OPEN_TARGET, target)
                    }
                },
            )
        }
    }

    suspend fun loadAllInstalledApps(context: Context): List<TvAppItem> {
        val ep = entryPoint(context)
        val device = ep.tvRepository().selectedDevice.first() ?: return emptyList()
        return ep.appLibraryRepository().observeApps(device.id).first()
            .filter { it.isInstalled }
    }

    suspend fun loadFavoriteAppsForWidget(
        context: Context,
        config: WidgetInstanceConfig?,
        preloadedApps: List<TvAppItem>? = null,
    ): List<TvAppItem> {
        val all = preloadedApps ?: loadAllInstalledApps(context)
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
        val wifiState = ep.connectionManager().connectionState.value
        val btState = ep.bluetoothHidManager().state.value
        val preferred = getPreferredTransport(ep)
        val anyConnected = btState.isConnected || wifiState is ConnectionState.Connected
        val isLight = config?.appearance == WidgetAppearance.LIGHT
        val accent = parseAccentInt(config?.accentColorHex, isLight = isLight)
        val danger = Color.parseColor(if (isLight) "#DC2626" else "#F87171")
        val normalText = Color.parseColor(if (isLight) "#171923" else "#F4F6FA")
        val emptySlotColor = Color.parseColor(if (isLight) "#687080" else "#9CA3AF")

        val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
        val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val layoutStyle = WidgetLayoutPrefs.getLayoutStyle(context, appWidgetId)
        val bucket = WidgetSizingResolver.resolveBucket(minWidthDp, minHeightDp, layoutStyle, widgetType)

        val macros: List<InputCustomButton> = runCatching {
            ep.inputStudioRepository().activeProfileFlow.first().customButtons.filter { it.isMacro }
        }.getOrDefault(emptyList())

        val needApps = widgetType == WidgetType.FAVORITE_APPS ||
            config?.selectedButtons?.any { it.startsWith(WidgetShortcutItem.PREFIX_APP) } == true
        val installedApps = if (needApps) loadAllInstalledApps(context) else emptyList()

        val customShortcuts: List<WidgetShortcutItem> = config?.selectedButtons
            .orEmpty()
            .mapNotNull { token -> WidgetShortcutItem.resolve(token, macros, installedApps) }
            .take(WidgetShortcutItem.MAX_SHORTCUTS)

        val layoutId = when {
            bucket == WidgetSizeBucket.COMPACT_BAR -> R.layout.widget_compact_bar
            customShortcuts.isNotEmpty() || layoutStyle == WidgetLayoutStyle.SQUARE_GRID -> R.layout.widget_custom_grid
            widgetType == WidgetType.MINI_REMOTE || (bucket == WidgetSizeBucket.FULL && widgetType != WidgetType.FAVORITE_APPS) ->
                R.layout.widget_mini_remote
            widgetType == WidgetType.MEDIA_REMOTE -> R.layout.widget_media_remote
            widgetType == WidgetType.QUICK_CONTROL -> R.layout.widget_quick_control
            else -> R.layout.widget_favorite_apps
        }

        val views = RemoteViews(context.packageName, layoutId)
        val baseReq = (appWidgetId and 0x7FFF) * 100
        applyAppearance(views, config, widgetType, layoutResId = layoutId)
        applyDualConnectionStatus(
            views = views,
            wifiState = wifiState,
            btState = btState,
            preferredTransport = preferred,
            isLight = isLight,
            compactDotOnly = layoutId == R.layout.widget_compact_bar,
        )

        views.setOnClickPendingIntent(R.id.widget_title, openAppPendingIntent(context, baseReq + 1))
        val statusPending = if (anyConnected) {
            openAppPendingIntent(context, baseReq + 2)
        } else {
            connectPendingIntent(context, providerClass, appWidgetId, baseReq + 2)
        }
        views.setOnClickPendingIntent(R.id.widget_status, statusPending)

        when (layoutId) {
            R.layout.widget_compact_bar -> {
                val items = buildCompactItems(widgetType, customShortcuts, config, installedApps, macros)
                COMPACT_SLOT_IDS.forEachIndexed { idx, slotId ->
                    val item = items.getOrNull(idx)
                    if (item != null) {
                        views.setViewVisibility(slotId, View.VISIBLE)
                        bindShortcutSlot(context, views, slotId, item, providerClass, appWidgetId, baseReq + 10 + idx, accent, danger, normalText)
                    } else {
                        views.setViewVisibility(slotId, View.GONE)
                    }
                }
            }
            R.layout.widget_custom_grid -> {
                val items = buildGridItems(widgetType, customShortcuts, config, installedApps, macros)
                val cols = WidgetSizingResolver.columnsForWidth(minWidthDp, items.size)
                val rowsNeeded = if (items.isEmpty()) 0 else ((items.size + cols - 1) / cols).coerceAtMost(GRID_ROW_IDS.size)

                // Clear all rows and slots first
                GRID_ROW_IDS.forEach { views.setViewVisibility(it, View.GONE) }
                GRID_SLOT_IDS.forEach { views.setViewVisibility(it, View.GONE) }

                for (row in 0 until rowsNeeded) {
                    views.setViewVisibility(GRID_ROW_IDS[row], View.VISIBLE)
                    for (col in 0 until cols) {
                        val itemIndex = row * cols + col
                        val slotIndex = row * 3 + col
                        if (slotIndex >= GRID_SLOT_IDS.size) continue
                        val slotId = GRID_SLOT_IDS[slotIndex]
                        val item = items.getOrNull(itemIndex)
                        if (item != null) {
                            views.setViewVisibility(slotId, View.VISIBLE)
                            bindShortcutSlot(
                                context, views, slotId, item, providerClass, appWidgetId,
                                baseReq + 20 + itemIndex, accent, danger, normalText,
                            )
                        } else {
                            views.setViewVisibility(slotId, View.GONE)
                        }
                    }
                }
                if (items.isEmpty()) {
                    views.setViewVisibility(GRID_ROW_IDS[0], View.VISIBLE)
                    views.setViewVisibility(GRID_SLOT_IDS[0], View.VISIBLE)
                    views.setTextViewText(GRID_SLOT_IDS[0], "Open App")
                    views.setTextColor(GRID_SLOT_IDS[0], emptySlotColor)
                    views.setOnClickPendingIntent(GRID_SLOT_IDS[0], openAppPendingIntent(context, baseReq + 20))
                }
            }
            R.layout.widget_mini_remote -> {
                views.setTextColor(R.id.btn_ok, accent)
                views.setTextColor(R.id.btn_play_pause, accent)
                views.setTextColor(R.id.btn_power, danger)
                bindCommand(context, views, R.id.btn_power, providerClass, appWidgetId, RemoteCommand.POWER, baseReq + 10)
                bindCommand(context, views, R.id.btn_up, providerClass, appWidgetId, RemoteCommand.UP, baseReq + 11)
                bindCommand(context, views, R.id.btn_down, providerClass, appWidgetId, RemoteCommand.DOWN, baseReq + 12)
                bindCommand(context, views, R.id.btn_left, providerClass, appWidgetId, RemoteCommand.LEFT, baseReq + 13)
                bindCommand(context, views, R.id.btn_right, providerClass, appWidgetId, RemoteCommand.RIGHT, baseReq + 14)
                bindCommand(context, views, R.id.btn_ok, providerClass, appWidgetId, RemoteCommand.OK, baseReq + 15)
                bindCommand(context, views, R.id.btn_back, providerClass, appWidgetId, RemoteCommand.BACK, baseReq + 16)
                bindCommand(context, views, R.id.btn_home, providerClass, appWidgetId, RemoteCommand.HOME, baseReq + 17)
                bindCommand(context, views, R.id.btn_mute, providerClass, appWidgetId, RemoteCommand.MUTE, baseReq + 18)
                bindCommand(context, views, R.id.btn_vol_down, providerClass, appWidgetId, RemoteCommand.VOLUME_DOWN, baseReq + 19)
                bindCommand(context, views, R.id.btn_play_pause, providerClass, appWidgetId, RemoteCommand.PLAY_PAUSE, baseReq + 20)
                bindCommand(context, views, R.id.btn_vol_up, providerClass, appWidgetId, RemoteCommand.VOLUME_UP, baseReq + 21)
            }
            R.layout.widget_media_remote -> {
                views.setTextColor(R.id.btn_play_pause, accent)
                bindCommand(context, views, R.id.btn_prev, providerClass, appWidgetId, RemoteCommand.MEDIA_PREVIOUS, baseReq + 20)
                bindCommand(context, views, R.id.btn_play_pause, providerClass, appWidgetId, RemoteCommand.PLAY_PAUSE, baseReq + 21)
                bindCommand(context, views, R.id.btn_next, providerClass, appWidgetId, RemoteCommand.MEDIA_NEXT, baseReq + 22)
                bindCommand(context, views, R.id.btn_vol_down, providerClass, appWidgetId, RemoteCommand.VOLUME_DOWN, baseReq + 23)
                bindCommand(context, views, R.id.btn_mute, providerClass, appWidgetId, RemoteCommand.MUTE, baseReq + 24)
                bindCommand(context, views, R.id.btn_vol_up, providerClass, appWidgetId, RemoteCommand.VOLUME_UP, baseReq + 25)
            }
            R.layout.widget_quick_control -> {
                views.setTextColor(R.id.btn_power, danger)
                bindCommand(context, views, R.id.btn_power, providerClass, appWidgetId, RemoteCommand.POWER, baseReq + 30)
                bindCommand(context, views, R.id.btn_home, providerClass, appWidgetId, RemoteCommand.HOME, baseReq + 31)
                bindCommand(context, views, R.id.btn_back, providerClass, appWidgetId, RemoteCommand.BACK, baseReq + 32)
                bindCommand(context, views, R.id.btn_mute, providerClass, appWidgetId, RemoteCommand.MUTE, baseReq + 33)
            }
            R.layout.widget_favorite_apps -> {
                val favs = loadFavoriteAppsForWidget(context, config, preloadedApps = installedApps)
                val slotIds = listOf(R.id.btn_app_1, R.id.btn_app_2, R.id.btn_app_3, R.id.btn_app_4)
                slotIds.forEachIndexed { idx, btnId ->
                    val app = favs.getOrNull(idx)
                    if (app != null) {
                        views.setTextViewText(btnId, app.effectiveLabel.take(10))
                        views.setTextColor(btnId, accent)
                        views.setOnClickPendingIntent(
                            btnId,
                            launchAppPendingIntent(context, providerClass, appWidgetId, app.packageName, baseReq + 40 + idx),
                        )
                    } else {
                        views.setTextViewText(btnId, if (idx == 0 && favs.isEmpty()) "Open Apps" else "+")
                        views.setTextColor(btnId, emptySlotColor)
                        views.setOnClickPendingIntent(btnId, openTargetPendingIntent(context, "apps", baseReq + 40 + idx))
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

    private fun buildCompactItems(
        widgetType: WidgetType,
        customShortcuts: List<WidgetShortcutItem>,
        config: WidgetInstanceConfig?,
        installedApps: List<TvAppItem>,
        macros: List<InputCustomButton>,
    ): List<WidgetShortcutItem> {
        if (customShortcuts.isNotEmpty()) return customShortcuts.take(4)
        if (widgetType == WidgetType.FAVORITE_APPS) {
            val favs = selectFavoriteApps(config, installedApps)
            if (favs.isNotEmpty()) {
                return favs.take(4).map { app ->
                    WidgetShortcutItem(
                        token = "${WidgetShortcutItem.PREFIX_APP}${app.packageName}",
                        label = app.effectiveLabel,
                        shortLabel = app.effectiveLabel.take(8),
                        isAccent = true,
                    )
                }
            }
        }
        val defaults = WidgetShortcutItem.defaultTokensFor(widgetType)
            .ifEmpty { WidgetShortcutItem.defaultTokensFor(WidgetType.QUICK_CONTROL) }
        return defaults.mapNotNull { WidgetShortcutItem.resolve(it, macros, installedApps) }.take(4)
    }

    private fun buildGridItems(
        widgetType: WidgetType,
        customShortcuts: List<WidgetShortcutItem>,
        config: WidgetInstanceConfig?,
        installedApps: List<TvAppItem>,
        macros: List<InputCustomButton>,
    ): List<WidgetShortcutItem> {
        if (customShortcuts.isNotEmpty()) return customShortcuts
        if (widgetType == WidgetType.FAVORITE_APPS) {
            return selectFavoriteApps(config, installedApps).map { app ->
                WidgetShortcutItem(
                    token = "${WidgetShortcutItem.PREFIX_APP}${app.packageName}",
                    label = app.effectiveLabel,
                    shortLabel = app.effectiveLabel.take(9),
                    isAccent = true,
                )
            }
        }
        val fallbackTokens = WidgetShortcutItem.defaultTokensFor(widgetType).ifEmpty {
            listOf(
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.POWER.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.UP.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.BACK.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.LEFT.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.OK.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.RIGHT.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.HOME.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.DOWN.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.MUTE.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.VOLUME_DOWN.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.PLAY_PAUSE.name}",
                "${WidgetShortcutItem.PREFIX_CMD}${RemoteCommand.VOLUME_UP.name}",
            )
        }
        return fallbackTokens.mapNotNull { WidgetShortcutItem.resolve(it, macros, installedApps) }
    }

    private fun selectFavoriteApps(
        config: WidgetInstanceConfig?,
        installedApps: List<TvAppItem>,
    ): List<TvAppItem> {
        val selectedPkgs = config?.selectedAppPackages.orEmpty()
        return if (selectedPkgs.isNotEmpty()) {
            selectedPkgs.mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }.take(4)
        } else {
            installedApps.filter { it.isFavorite && !it.isHidden }
                .sortedBy { it.displayOrder }
                .take(4)
        }
    }

    private fun bindShortcutSlot(
        context: Context,
        views: RemoteViews,
        slotId: Int,
        item: WidgetShortcutItem,
        providerClass: Class<*>,
        appWidgetId: Int,
        requestCode: Int,
        accentColor: Int,
        dangerColor: Int,
        normalColor: Int,
    ) {
        views.setTextViewText(slotId, item.shortLabel)
        val textColor = when {
            item.isDanger -> dangerColor
            item.isAccent -> accentColor
            else -> normalColor
        }
        views.setTextColor(slotId, textColor)
        val pendingIntent = when {
            item.isCommand -> {
                val cmd = item.asRemoteCommand() ?: RemoteCommand.OK
                commandPendingIntent(context, providerClass, appWidgetId, cmd, requestCode)
            }
            item.isMacro -> macroPendingIntent(context, providerClass, appWidgetId, item.payload, requestCode)
            item.isApp -> launchAppPendingIntent(context, providerClass, appWidgetId, item.payload, requestCode)
            item.isNav -> openTargetPendingIntent(context, item.payload, requestCode)
            else -> openAppPendingIntent(context, requestCode)
        }
        views.setOnClickPendingIntent(slotId, pendingIntent)
    }

    private fun bindCommand(
        context: Context,
        views: RemoteViews,
        viewId: Int,
        providerClass: Class<*>,
        appWidgetId: Int,
        command: RemoteCommand,
        requestCode: Int,
    ) {
        views.setOnClickPendingIntent(
            viewId,
            commandPendingIntent(context, providerClass, appWidgetId, command, requestCode),
        )
    }
}
