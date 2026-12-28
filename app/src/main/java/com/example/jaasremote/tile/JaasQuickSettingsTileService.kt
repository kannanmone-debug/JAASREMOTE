package com.example.jaasremote.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.widget.JaasWidgetHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Pure tile state resolver so Quick Settings tile logic is directly unit-testable. */
object QuickSettingsTileStatusResolver {
    data class TileSnapshot(val isActive: Boolean, val subtitle: String)

    fun resolve(
        wifiState: ConnectionState,
        btConnected: Boolean,
        btConnecting: Boolean,
        preferredTransport: RemoteTransport,
    ): TileSnapshot {
        val wifiConnected = wifiState is ConnectionState.Connected
        val wifiConnecting = wifiState is ConnectionState.Connecting ||
            wifiState is ConnectionState.Reconnecting
        return when {
            btConnected && preferredTransport == RemoteTransport.BLUETOOTH ->
                TileSnapshot(isActive = true, subtitle = "Connected • BT")
            wifiConnected && preferredTransport == RemoteTransport.WIFI ->
                TileSnapshot(isActive = true, subtitle = "Connected • Wi-Fi")
            btConnected ->
                TileSnapshot(isActive = true, subtitle = "Connected • BT")
            wifiConnected ->
                TileSnapshot(isActive = true, subtitle = "Connected • Wi-Fi")
            btConnecting || wifiConnecting ->
                TileSnapshot(isActive = false, subtitle = "Connecting…")
            else ->
                TileSnapshot(isActive = false, subtitle = "Disconnected")
        }
    }
}

/**
 * Samsung Quick Settings Panel / Android Quick Settings TileService.
 * Reflects both Bluetooth HID and Wi-Fi connection states, triggers reconnect on the
 * active/default transport, and always launches JAAS Remote immediately on tap.
 */
class JaasQuickSettingsTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val entry = runCatching { JaasWidgetHelper.entryPoint(applicationContext) }.getOrNull()
        val connMgr = entry?.connectionManager()
        val btMgr = entry?.bluetoothHidManager()
        val wifiState = connMgr?.connectionState?.value ?: ConnectionState.Disconnected
        val btConnected = btMgr?.state?.value?.isConnected == true

        // Update tile feedback immediately before collapsing the shade
        qsTile?.let { tile ->
            tile.label = "JAAS Remote"
            when {
                btConnected -> {
                    tile.state = Tile.STATE_ACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Connected • BT"
                    }
                }
                wifiState is ConnectionState.Connected -> {
                    tile.state = Tile.STATE_ACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Connected • Wi-Fi"
                    }
                }
                else -> {
                    tile.state = Tile.STATE_INACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = "Connecting…"
                    }
                }
            }
            tile.updateTile()
        }

        // Trigger reconnect on the active/default transport (Bluetooth default or Wi-Fi)
        if (entry != null) {
            scope.launch {
                val preferred = runCatching {
                    entry.tvRepository().settings.first().preferredTransport
                }.getOrDefault(RemoteTransport.BLUETOOTH)

                when (preferred) {
                    RemoteTransport.BLUETOOTH -> {
                        if (!btConnected) {
                            runCatching { btMgr?.ensureRegisteredAndConnect() }
                        }
                    }
                    RemoteTransport.WIFI -> {
                        if (wifiState !is ConnectionState.Connected &&
                            wifiState !is ConnectionState.Connecting
                        ) {
                            runCatching { connMgr?.retry() }
                        }
                    }
                }
            }
        }

        // Always launch MainActivity immediately via startActivityAndCollapse
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(JaasWidgetHelper.EXTRA_FROM_TILE_OR_WIDGET, true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                TILE_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            @SuppressLint("StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val entry = runCatching { JaasWidgetHelper.entryPoint(applicationContext) }.getOrNull()
        val wifiState = entry?.connectionManager()?.connectionState?.value ?: ConnectionState.Disconnected
        val btState = entry?.bluetoothHidManager()?.state?.value
        val btConnected = btState?.isConnected == true
        val btConnecting = btState?.status?.name?.let {
            it == "CONNECTING" || it == "REGISTERING"
        } ?: false

        val snapshot = QuickSettingsTileStatusResolver.resolve(
            wifiState = wifiState,
            btConnected = btConnected,
            btConnecting = btConnecting,
            preferredTransport = RemoteTransport.BLUETOOTH,
        )

        tile.label = "JAAS Remote"
        tile.state = if (snapshot.isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = snapshot.subtitle
        }
        tile.updateTile()

        // Refine subtitle using persisted preferredTransport asynchronously
        if (entry != null) {
            scope.launch {
                val preferred = runCatching {
                    entry.tvRepository().settings.first().preferredTransport
                }.getOrDefault(RemoteTransport.BLUETOOTH)
                val updated = QuickSettingsTileStatusResolver.resolve(
                    wifiState = entry.connectionManager().connectionState.value,
                    btConnected = entry.bluetoothHidManager().state.value.isConnected,
                    btConnecting = entry.bluetoothHidManager().state.value.status.name.let {
                        it == "CONNECTING" || it == "REGISTERING"
                    },
                    preferredTransport = preferred,
                )
                qsTile?.let { t ->
                    t.label = "JAAS Remote"
                    t.state = if (updated.isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        t.subtitle = updated.subtitle
                    }
                    t.updateTile()
                }
            }
        }
    }

    companion object {
        private const val TILE_REQUEST_CODE = 7401
    }
}
