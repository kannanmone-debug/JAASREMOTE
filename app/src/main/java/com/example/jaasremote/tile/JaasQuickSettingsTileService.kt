package com.example.jaasremote.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.widget.JaasWidgetHelper

/**
 * Samsung Quick Settings Panel / Android Quick Settings TileService.
 * Reports true TV connection state (Connected / Connecting / Disconnected) and acts
 * as a fast entry point directly into JAAS Remote using the user's previously active profile.
 */
class JaasQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val entry = runCatching { JaasWidgetHelper.entryPoint(applicationContext) }.getOrNull()
        val connMgr = entry?.connectionManager()
        val state = connMgr?.connectionState?.value ?: ConnectionState.Disconnected

        if (state !is ConnectionState.Connected &&
            state !is ConnectionState.Connecting &&
            connMgr != null
        ) {
            runCatching { connMgr.retry() }
            qsTile?.let { tile ->
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Connecting…"
                }
                tile.updateTile()
            }
            return
        }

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
        val state = runCatching {
            JaasWidgetHelper.entryPoint(applicationContext).connectionManager().connectionState.value
        }.getOrDefault(ConnectionState.Disconnected)

        tile.label = "JAAS Remote"
        when (state) {
            is ConnectionState.Connected -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Connected · ${state.protocol.shortLabel}"
                }
            }
            is ConnectionState.Connecting,
            is ConnectionState.Reconnecting -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Connecting…"
                }
            }
            else -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Disconnected"
                }
            }
        }
        tile.updateTile()
    }

    companion object {
        private const val TILE_REQUEST_CODE = 7401
    }
}
