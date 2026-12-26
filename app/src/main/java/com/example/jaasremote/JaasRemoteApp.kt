package com.example.jaasremote

import android.app.Application
import android.content.ComponentName
import android.service.quicksettings.TileService
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.tile.JaasQuickSettingsTileService
import com.example.jaasremote.widget.JaasWidgetHelper
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class JaasRemoteApp : Application() {

    @Inject lateinit var connectionManager: TvConnectionManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Keep home screen widgets and Samsung Quick Settings Tile accurately synced
        // with the real TvConnectionManager state without polling or extra sockets.
        appScope.launch {
            connectionManager.connectionState
                .map { Triple(it::class.simpleName, it.isConnected, (it as? ConnectionState.Connected)?.protocol?.name) }
                .distinctUntilChanged()
                .collect {
                    runCatching { JaasWidgetHelper.refreshAllWidgets(applicationContext) }
                    runCatching {
                        TileService.requestListeningState(
                            applicationContext,
                            ComponentName(applicationContext, JaasQuickSettingsTileService::class.java),
                        )
                    }
                }
        }
    }
}
