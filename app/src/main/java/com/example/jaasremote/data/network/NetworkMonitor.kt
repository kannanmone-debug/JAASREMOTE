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
            val lan = isLanCapable(networkCapabilities)
            if (lan != _isWifiOrLanConnected.value) {
                _isWifiOrLanConnected.value = lan
                if (lan) _networkEpoch.value = System.currentTimeMillis()
            }
        }

        override fun onLost(network: Network) {
            _isWifiOrLanConnected.value = checkCurrentlyConnected()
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

    private fun checkCurrentlyConnected(): Boolean {
        val active = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
        return isLanCapable(caps)
    }

    private fun isLanCapable(caps: NetworkCapabilities?): Boolean {
        if (caps == null) return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}
