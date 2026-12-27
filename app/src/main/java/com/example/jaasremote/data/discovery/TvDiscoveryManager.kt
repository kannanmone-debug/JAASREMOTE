package com.example.jaasremote.data.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.jaasremote.domain.model.DiscoveredDevice
import com.example.jaasremote.domain.model.TvDevice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Discovers compatible Android TV & Xiaomi Mi Box 4K devices on the local Wi-Fi network.
 * Combines:
 *  1. mDNS / NSD (`_androidtvremote2._tcp.`) — standard Android TV Remote v2 broadcast.
 *  2. Bounded parallel TCP port probe for MiLink (6091) and ATV v2 (6466/6467) on the local /24 subnet.
 *
 * Scans run strictly on demand from the TV Setup screen and stop cleanly to preserve battery.
 */
@Singleton
class TvDiscoveryManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _devices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var scanJob: Job? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private val activeListeners = mutableListOf<NsdManager.DiscoveryListener>()

    fun startScan() {
        stopScan()
        _devices.value = emptyList()
        _isScanning.value = true

        acquireMulticastLock()
        startNsdDiscovery("_androidtvremote2._tcp.")

        scanJob = scope.launch {
            try {
                // Bounded quick probe of the local /24 subnet for MiLink (6091) & ATV v2 (6466/6467)
                probeLocalSubnet()
                // Keep NSD listener alive briefly for late mDNS responses
                delay(NSD_EXTRA_LISTEN_MS)
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                stopScanInternal()
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        stopScanInternal()
    }

    private fun stopScanInternal() {
        synchronized(activeListeners) {
            for (listener in activeListeners) {
                runCatching { nsdManager.stopServiceDiscovery(listener) }
            }
            activeListeners.clear()
        }
        releaseMulticastLock()
        _isScanning.value = false
    }

    private fun startNsdDiscovery(serviceType: String) {
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                resolveService(serviceInfo)
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { nsdManager.stopServiceDiscovery(this) }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        synchronized(activeListeners) { activeListeners.add(listener) }
        runCatching {
            nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveService(serviceInfo: NsdServiceInfo) {
        runCatching {
            nsdManager.resolveService(
                serviceInfo,
                object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        val host = resolved.host?.hostAddress ?: return
                        if (host.contains(':')) return // Prefer IPv4 on local LAN
                        val cleanName = resolved.serviceName
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: "Android TV ($host)"
                        val model = if (cleanName.contains("Mi Box", ignoreCase = true) ||
                            cleanName.contains("MIBOX", ignoreCase = true)
                        ) "MIBOX4" else "Android TV"

                        scope.launch {
                            val miLinkOpen = isPortOpen(host, TvDevice.DEFAULT_MILINK_PORT, PROBE_TIMEOUT_MS)
                            addOrMergeDevice(
                                DiscoveredDevice(
                                    id = "tv_$host",
                                    name = cleanName,
                                    host = host,
                                    model = model,
                                    supportsMiLink = miLinkOpen,
                                    supportsAndroidTvRemoteV2 = true,
                                    source = "mDNS",
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    private suspend fun probeLocalSubnet() = coroutineScope {
        val localIp = findLocalIpv4Address() ?: return@coroutineScope
        val prefix = localIp.substringBeforeLast('.', missingDelimiterValue = "")
        if (prefix.isEmpty()) return@coroutineScope

        val semaphore = Semaphore(MAX_CONCURRENT_PROBES)
        (1..254).map { hostOctet ->
            async(Dispatchers.IO) {
                val ip = "$prefix.$hostOctet"
                if (ip == localIp) return@async
                semaphore.withPermit {
                    val miLink = isPortOpen(ip, TvDevice.DEFAULT_MILINK_PORT, PROBE_TIMEOUT_MS)
                    val atvRemote = isPortOpen(ip, TvDevice.DEFAULT_REMOTE_PORT, PROBE_TIMEOUT_MS)
                    val atvPair = if (!atvRemote) {
                        isPortOpen(ip, TvDevice.DEFAULT_PAIRING_PORT, PROBE_TIMEOUT_MS)
                    } else false

                    if (miLink || atvRemote || atvPair) {
                        val defaultName = if (miLink) "Xiaomi Mi Box / TV ($ip)" else "Android TV ($ip)"
                        val defaultModel = if (miLink) "MIBOX4" else "Android TV"
                        addOrMergeDevice(
                            DiscoveredDevice(
                                id = "tv_$ip",
                                name = defaultName,
                                host = ip,
                                model = defaultModel,
                                supportsMiLink = miLink,
                                supportsAndroidTvRemoteV2 = atvRemote || atvPair,
                                source = "LAN probe",
                            ),
                        )
                    }
                }
            }
        }.awaitAll()
    }

    private fun addOrMergeDevice(incoming: DiscoveredDevice) {
        _devices.update { current ->
            val existingIdx = current.indexOfFirst { it.host == incoming.host }
            if (existingIdx >= 0) {
                val old = current[existingIdx]
                val merged = old.copy(
                    name = if (old.source == "mDNS") old.name else incoming.name,
                    supportsMiLink = old.supportsMiLink || incoming.supportsMiLink,
                    supportsAndroidTvRemoteV2 =
                        old.supportsAndroidTvRemoteV2 || incoming.supportsAndroidTvRemoteV2,
                    source = if (old.source == incoming.source) old.source else "${old.source} + ${incoming.source}",
                )
                current.toMutableList().apply { set(existingIdx, merged) }
            } else {
                current + incoming
            }
        }
    }

    suspend fun probePorts(host: String): PortProbeResult = withContext(Dispatchers.IO) {
        val miLink = isPortOpen(host, TvDevice.DEFAULT_MILINK_PORT, TEST_PROBE_TIMEOUT_MS)
        val atvRemote = isPortOpen(host, TvDevice.DEFAULT_REMOTE_PORT, TEST_PROBE_TIMEOUT_MS)
        val atvPairing = isPortOpen(host, TvDevice.DEFAULT_PAIRING_PORT, TEST_PROBE_TIMEOUT_MS)
        PortProbeResult(
            host = host,
            miLinkOpen = miLink,
            atvRemoteOpen = atvRemote,
            atvPairingOpen = atvPairing,
        )
    }

    data class PortProbeResult(
        val host: String,
        val miLinkOpen: Boolean,
        val atvRemoteOpen: Boolean,
        val atvPairingOpen: Boolean,
    ) {
        val isAnyOpen: Boolean get() = miLinkOpen || atvRemoteOpen || atvPairingOpen
        fun summary(): String = buildList {
            if (miLinkOpen) add("MiLink :6091")
            if (atvRemoteOpen) add("ATV Remote :6466")
            if (atvPairingOpen) add("ATV Pairing :6467")
        }.joinToString(" · ").ifEmpty { "No compatible remote ports responded" }
    }

    /**
     * Runs a fast, bounded mDNS/NSD lookup for [device] to detect if DHCP assigned a new IP.
     * Returns the refreshed IPv4 address if found and different from [device.host], else null.
     */
    @Suppress("DEPRECATION")
    suspend fun findUpdatedHostForDevice(device: TvDevice, timeoutMs: Long = 2_200L): String? =
        withContext(Dispatchers.IO) {
            val foundHost = kotlinx.coroutines.CompletableDeferred<String?>()
            val normalizedTarget = device.name.trim().lowercase()
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    foundHost.complete(null)
                }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (foundHost.isCompleted) return
                    runCatching {
                        nsdManager.resolveService(
                            serviceInfo,
                            object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                                override fun onServiceResolved(resolved: NsdServiceInfo) {
                                    val host = resolved.host?.hostAddress ?: return
                                    if (host.contains(':') || host == device.host) return
                                    val svcName = resolved.serviceName?.trim()?.lowercase().orEmpty()
                                    val nameMatches = normalizedTarget.isNotBlank() && (
                                        svcName.contains(normalizedTarget) ||
                                            normalizedTarget.contains(svcName) ||
                                            (normalizedTarget.contains("mi box") && svcName.contains("mi box")) ||
                                            (normalizedTarget.contains("mibox") && svcName.contains("mibox"))
                                        )
                                    if (nameMatches && !foundHost.isCompleted) {
                                        foundHost.complete(host)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            acquireMulticastLock()
            val started = runCatching {
                nsdManager.discoverServices("_androidtvremote2._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
            }.isSuccess
            try {
                if (!started) null else kotlinx.coroutines.withTimeoutOrNull(timeoutMs) { foundHost.await() }
            } finally {
                if (started) runCatching { nsdManager.stopServiceDiscovery(listener) }
                if (!_isScanning.value) releaseMulticastLock()
            }
        }

    private fun isPortOpen(host: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun findLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val nif = interfaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager.createMulticastLock("jaas_remote_mdns").apply {
                    setReferenceCounted(false)
                }
            }
            multicastLock?.acquire()
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    companion object {
        private const val MAX_CONCURRENT_PROBES = 32
        private const val PROBE_TIMEOUT_MS = 280
        private const val TEST_PROBE_TIMEOUT_MS = 1200
        private const val NSD_EXTRA_LISTEN_MS = 2500L
    }
}
