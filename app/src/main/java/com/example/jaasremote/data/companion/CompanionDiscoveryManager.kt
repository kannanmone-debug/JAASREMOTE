package com.example.jaasremote.data.companion

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.jaasremote.domain.model.DiscoveredCompanion
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Discovers JAAS Remote TV Companion instances on the local Wi-Fi network via NSD/mDNS.
 */
@Singleton
class CompanionDiscoveryManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _companions = MutableStateFlow<List<DiscoveredCompanion>>(emptyList())
    val companions: StateFlow<List<DiscoveredCompanion>> = _companions.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var nsdManager: NsdManager? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    fun startScan() {
        if (_isScanning.value) return
        _companions.value = emptyList()
        runCatching {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("jaas_remote_companion_nsd")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = manager

            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String?) {
                    _isScanning.value = true
                }

                override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                    if (serviceInfo == null) return
                    resolveService(manager, serviceInfo)
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo?) {
                    val name = serviceInfo?.serviceName ?: return
                    _companions.update { list -> list.filterNot { it.serviceName == name } }
                }

                override fun onDiscoveryStopped(serviceType: String?) {
                    _isScanning.value = false
                }

                override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                    _isScanning.value = false
                }

                override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                    _isScanning.value = false
                }
            }
            discoveryListener = listener
            manager.discoverServices(
                CompanionProtocolCodec.NSD_SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                listener,
            )
        }.onFailure {
            _isScanning.value = false
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveService(manager: NsdManager, info: NsdServiceInfo) {
        runCatching {
            manager.resolveService(
                info,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {}

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo?) {
                        val resolved = serviceInfo ?: return
                        val host = resolved.host?.hostAddress ?: return
                        val displayName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            resolved.attributes["name"]?.toString(Charsets.UTF_8)
                        } else {
                            null
                        } ?: resolved.serviceName
                        val model = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            resolved.attributes["model"]?.toString(Charsets.UTF_8)
                        } else {
                            null
                        } ?: "Android TV"

                        val item = DiscoveredCompanion(
                            serviceName = resolved.serviceName,
                            deviceName = displayName,
                            host = host,
                            port = resolved.port.takeIf { it in 1..65535 } ?: CompanionProtocolCodec.DEFAULT_PORT,
                            model = model,
                        )
                        _companions.update { list ->
                            val filtered = list.filterNot { it.host == item.host && it.port == item.port }
                            filtered + item
                        }
                    }
                },
            )
        }
    }

    fun stopScan() {
        runCatching {
            discoveryListener?.let { listener ->
                nsdManager?.stopServiceDiscovery(listener)
            }
        }
        discoveryListener = null
        runCatching { multicastLock?.release() }
        multicastLock = null
        _isScanning.value = false
    }

    /**
     * Triggers a short _jaascompanion._tcp. NSD refresh to pick up DHCP IP changes
     * after TV reboot or standby without disturbing saved credentials.
     */
    suspend fun refreshScanAndFindHost(
        preferredDeviceName: String?,
        currentHost: String?,
        timeoutMs: Long = 2_600L,
    ): DiscoveredCompanion? {
        stopScan()
        startScan()
        try {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                val found = _companions.value
                val byName = preferredDeviceName
                    ?.takeIf { it.isNotBlank() }
                    ?.let { target ->
                        found.firstOrNull {
                            it.deviceName.equals(target, ignoreCase = true) ||
                                it.serviceName.contains(target.replace(" ", "-"), ignoreCase = true)
                        }
                    }
                if (byName != null) {
                    return byName
                }
                if (found.size == 1 && found.first().host != currentHost) {
                    return found.first()
                }
                if (found.isNotEmpty() && currentHost != null && found.any { it.host == currentHost }) {
                    return found.first { it.host == currentHost }
                }
                kotlinx.coroutines.delay(150L)
            }
            return _companions.value.firstOrNull { candidate ->
                preferredDeviceName.isNullOrBlank() ||
                    candidate.deviceName.equals(preferredDeviceName, ignoreCase = true)
            } ?: _companions.value.singleOrNull()
        } finally {
            stopScan()
        }
    }
}
