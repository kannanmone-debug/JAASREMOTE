package com.example.jaasremote.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Monitors local Wi-Fi / LAN availability changes so the Fast Reconnect Engine
 * can pause retries offline and reconnect immediately when Wi-Fi returns.
 */
@Singleton
class NetworkMonitor @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isWifiOrLanConnected = MutableStateFlow(checkCurrentlyConnected())
    val isWifiOrLanConnected: StateFlow<Boolean> = _isWifiOrLanConnected.asStateFlow()

    private val _networkEpoch = MutableStateFlow(0L)
    val networkEpoch: StateFlow<Long> = _networkEpoch.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = connectivityManager.getNetworkCapabilities(network)
            if (isLanCapable(caps)) {
                _isWifiOrLanConnected.value = true
                _networkEpoch.value = System.currentTimeMillis()
            }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val lan = isLanCapable(networkCapabilities) ||
                (network != connectivityManager.activeNetwork && checkCurrentlyConnected())
            if (lan != _isWifiOrLanConnected.value) {
                _isWifiOrLanConnected.value = lan
                if (lan) _networkEpoch.value = System.currentTimeMillis()
            }
        }

        override fun onLost(network: Network) {
            _isWifiOrLanConnected.value = checkCurrentlyConnected(excludedNetwork = network)
        }
    }

    init {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, callback)
        }
    }

    /**
     * Resolves an active Wi-Fi [Network] (or Ethernet fallback) so local TV sockets
     * can be explicitly bound and never accidentally routed over mobile data.
     */
    fun getActiveWifiNetwork(): Network? {
        return runCatching {
            val active = connectivityManager.activeNetwork
            val activeCaps = active?.let { connectivityManager.getNetworkCapabilities(it) }
            if (active != null && activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                return@runCatching active
            }
            @Suppress("DEPRECATION")
            val networks = connectivityManager.allNetworks
            networks.firstOrNull { net ->
                connectivityManager.getNetworkCapabilities(net)
                    ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            } ?: networks.firstOrNull { net ->
                connectivityManager.getNetworkCapabilities(net)
                    ?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            }
        }.getOrNull()
    }

    /** Binds [socket] to the active Wi-Fi/LAN network before connect() when available. */
    fun bindSocketToWifi(socket: Socket) {
        runCatching {
            getActiveWifiNetwork()?.bindSocket(socket)
        }
    }

    private fun checkCurrentlyConnected(excludedNetwork: Network? = null): Boolean {
        val active = connectivityManager.activeNetwork
        if (active != null) {
            if (active == excludedNetwork) return false
            val caps = connectivityManager.getNetworkCapabilities(active)
            if (isLanCapable(caps)) return true
            // When cellular is the default route, still detect a secondary local Wi-Fi AP.
            return if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
                val wifi = getActiveWifiNetwork()
                wifi != null && wifi != excludedNetwork
            } else {
                false
            }
        }
        val wifi = getActiveWifiNetwork()
        return wifi != null && wifi != excludedNetwork
    }

    private fun isLanCapable(caps: NetworkCapabilities?): Boolean {
        if (caps == null) return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
