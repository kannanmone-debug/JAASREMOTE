package com.jaas.remote.tvcompanion.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.jaas.remote.tvcompanion.CompanionMainActivity
import com.jaas.remote.tvcompanion.R
import com.jaas.remote.tvcompanion.apps.TvAppDiscoveryProvider
import com.jaas.remote.tvcompanion.protocol.CompanionProtocol
import com.jaas.remote.tvcompanion.security.CompanionSecurityStore
import com.jaas.remote.tvcompanion.security.PairedClientRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface

data class CompanionUiSnapshot(
    val isRunning: Boolean = false,
    val ipAddress: String = "Unavailable",
    val port: Int = CompanionProtocol.DEFAULT_PORT,
    val deviceName: String = "Android TV",
    val pairingCode: String = "------",
    val pairingLocked: Boolean = false,
    val pairedClients: List<PairedClientRecord> = emptyList(),
    val discoveredAppCount: Int = 0,
    val statusMessage: String? = null,
    val lastError: String? = null,
)

/**
 * Explicitly user-controlled foreground service that exposes the authenticated
 * JAAS Remote TV Companion API on local Wi-Fi and advertises via NSD/mDNS.
 */
class CompanionForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var securityStore: CompanionSecurityStore
    private lateinit var appDiscovery: TvAppDiscoveryProvider
    private var tlsServer: CompanionTlsServer? = null
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    override fun onCreate() {
        super.onCreate()
        securityStore = CompanionSecurityStore(applicationContext)
        appDiscovery = TvAppDiscoveryProvider(applicationContext)
        createNotificationChannel()
        activeInstance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCompanionAndSelf()
                return START_NOT_STICKY
            }
            ACTION_REGENERATE_CODE -> {
                val state = securityStore.authManager.regeneratePairingCode()
                _snapshot.update {
                    it.copy(
                        pairingCode = state.code,
                        pairingLocked = false,
                        statusMessage = "Generated a new 6-digit pairing code.",
                    )
                }
                return START_STICKY
            }
            ACTION_REFRESH_APPS -> {
                scope.launch { refreshAppsInternal() }
                return START_STICKY
            }
            ACTION_UNPAIR_ALL -> {
                val cleared = securityStore.authManager.unpairAll()
                securityStore.persistPairedClients(cleared)
                _snapshot.update {
                    it.copy(
                        pairedClients = cleared,
                        statusMessage = "All paired phones removed.",
                    )
                }
                return START_STICKY
            }
        }

        startAsForeground()
        startServerIfNeeded()
        return START_STICKY
    }

    override fun onDestroy() {
        stopServerAndNsd()
        scope.cancel()
        if (activeInstance === this) activeInstance = null
        _snapshot.update { it.copy(isRunning = false, statusMessage = "Service stopped.") }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAsForeground() {
        val notification = buildNotification(CompanionProtocol.DEFAULT_PORT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startServerIfNeeded() {
        if (tlsServer?.isRunning == true) return
        scope.launch {
            val identity = securityStore.getOrCreateTlsIdentity()
            val deviceId = securityStore.getDeviceId()
            val deviceName = securityStore.getDeviceName()
            val modelName = Build.MODEL.orEmpty().ifBlank { "Android TV" }

            val handler = CompanionRequestHandler(
                deviceId = deviceId,
                deviceName = deviceName,
                modelName = modelName,
                certFingerprintHex = identity.fingerprintHex,
                authManager = securityStore.authManager,
                catalogSource = appDiscovery,
                onPairedClientsChanged = { updated ->
                    securityStore.persistPairedClients(updated)
                    val nextCode = securityStore.authManager.getActivePairingCode()
                    _snapshot.update {
                        it.copy(
                            pairedClients = updated,
                            pairingCode = nextCode.code,
                            pairingLocked = nextCode.isLocked,
                            statusMessage = "Phone paired successfully.",
                        )
                    }
                },
                isServiceRunning = { tlsServer?.isRunning == true },
            )

            val server = CompanionTlsServer(
                privateKey = identity.privateKey,
                certificate = identity.certificate,
                handler = handler,
                port = CompanionProtocol.DEFAULT_PORT,
            )
            val result = server.start()
            if (result.isSuccess) {
                val boundPort = result.getOrThrow()
                tlsServer = server
                registerNsd(boundPort, deviceName)
                val apps = appDiscovery.getInstalledApps(forceRefresh = true)
                val codeState = securityStore.authManager.getActivePairingCode()
                _snapshot.value = CompanionUiSnapshot(
                    isRunning = true,
                    ipAddress = findLocalIpv4Address(),
                    port = boundPort,
                    deviceName = deviceName,
                    pairingCode = codeState.code,
                    pairingLocked = codeState.isLocked,
                    pairedClients = securityStore.authManager.getPairedClients(),
                    discoveredAppCount = apps.size,
                    statusMessage = "Listening on local Wi-Fi.",
                    lastError = null,
                )
            } else {
                val msg = result.exceptionOrNull()?.message ?: "Could not start local TLS listener."
                _snapshot.update {
                    it.copy(isRunning = false, lastError = msg)
                }
                stopCompanionAndSelf()
            }
        }
    }

    private fun refreshAppsInternal() {
        val apps = appDiscovery.getInstalledApps(forceRefresh = true)
        _snapshot.update {
            it.copy(
                discoveredAppCount = apps.size,
                statusMessage = "Discovered ${apps.size} launchable TV apps.",
            )
        }
    }

    private fun registerNsd(port: Int, deviceName: String) {
        unregisterNsd()
        runCatching {
            val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("jaas_companion_nsd")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            val nsd = getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = nsd
            val info = NsdServiceInfo().apply {
                serviceName = "${CompanionProtocol.NSD_SERVICE_NAME}-${deviceName.take(18).replace(" ", "-")}"
                serviceType = CompanionProtocol.NSD_SERVICE_TYPE
                setPort(port)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    setAttribute("v", CompanionProtocol.PROTOCOL_VERSION.toString())
                    setAttribute("name", deviceName.take(32))
                    setAttribute("model", Build.MODEL.orEmpty().take(24))
                }
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) {}
                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}
            }
            registrationListener = listener
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsd() {
        runCatching {
            registrationListener?.let { listener ->
                nsdManager?.unregisterService(listener)
            }
        }
        registrationListener = null
        runCatching { multicastLock?.release() }
        multicastLock = null
    }

    private fun stopServerAndNsd() {
        unregisterNsd()
        tlsServer?.stop()
        tlsServer = null
    }

    private fun stopCompanionAndSelf() {
        stopServerAndNsd()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.service_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.service_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(port: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, CompanionMainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, CompanionForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_companion_icon)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text, port))
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.action_stop_service), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "jaas_companion_service"
        private const val NOTIFICATION_ID = 6490

        const val ACTION_START = "com.jaas.remote.tvcompanion.START"
        const val ACTION_STOP = "com.jaas.remote.tvcompanion.STOP"
        const val ACTION_REGENERATE_CODE = "com.jaas.remote.tvcompanion.REGENERATE_CODE"
        const val ACTION_REFRESH_APPS = "com.jaas.remote.tvcompanion.REFRESH_APPS"
        const val ACTION_UNPAIR_ALL = "com.jaas.remote.tvcompanion.UNPAIR_ALL"

        private val _snapshot = MutableStateFlow(CompanionUiSnapshot())
        val snapshot: StateFlow<CompanionUiSnapshot> = _snapshot.asStateFlow()

        @Volatile private var activeInstance: CompanionForegroundService? = null

        fun findLocalIpv4Address(): String = runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching "Unavailable"
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return@runCatching addr.hostAddress ?: continue
                    }
                }
            }
            "Unavailable"
        }.getOrDefault("Unavailable")

        fun start(context: Context) {
            val intent = Intent(context, CompanionForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, CompanionForegroundService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
