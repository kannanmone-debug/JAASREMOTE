package com.example.jaasremote.domain.connection

import com.example.jaasremote.domain.model.TvDevice

/**
 * Pure policy enforcing silent direct reconnect for already-paired TVs.
 *
 * Guarantees:
 *  - Already-paired devices (saved host + credentials or existing system association)
 *    never trigger a system device-picker / CompanionDeviceManager.associate() dialog
 *    on launch, resume, transport toggle, or Retry.
 *  - Automatic launch/resume triggers never cancel an already in-flight direct connect
 *    to the same TV (prevents Retry / Connect flicker).
 *  - `_jaascompanion._tcp.` NSD rediscovery only runs when direct TCP connect fails on an
 *    explicit sync/launch — never passively on every resume.
 */
object DirectReconnectPolicy {

    fun shouldSkipSystemAssociation(
        device: TvDevice?,
        hasSavedCompanionCred: Boolean,
        systemAssociatedNames: Set<String> = emptySet(),
        explicitAddDeviceTap: Boolean = false,
    ): Boolean {
        if (explicitAddDeviceTap) return false
        if (device == null) return true
        if (device.isPaired && device.host.isNotBlank()) return true
        if (hasSavedCompanionCred) return true
        return systemAssociatedNames.any {
            it.equals(device.name, ignoreCase = true) ||
                it.equals(device.host, ignoreCase = true) ||
                it.equals(device.id, ignoreCase = true)
        }
    }

    fun shouldSkipRedundantConnect(
        sameDevice: Boolean,
        isReady: Boolean,
        isConnectInFlight: Boolean,
        isManualRetry: Boolean,
        isExplicitProtocolSwitch: Boolean,
    ): Boolean {
        if (isExplicitProtocolSwitch) return false
        if (sameDevice && isReady) return true
        if (sameDevice && isConnectInFlight && !isManualRetry) return true
        return false
    }

    fun shouldTriggerCompanionNsdFallback(
        allowNsdFallback: Boolean,
        isAuthOrCertError: Boolean,
        isTransientUnreachable: Boolean,
    ): Boolean {
        if (!allowNsdFallback) return false
        if (isAuthOrCertError) return false
        return isTransientUnreachable
    }

    /**
     * True only when an exception chain represents a host/port timeout or unreachable network
     * condition (e.g. DHCP IP change), never for auth, certificate, validation, or server rejection errors.
     */
    fun isTimeoutOrUnreachableError(error: Throwable?): Boolean {
        var cur = error
        while (cur != null) {
            when (cur) {
                is java.net.SocketTimeoutException,
                is java.net.ConnectException,
                is java.net.NoRouteToHostException,
                is java.net.UnknownHostException,
                -> return true
            }
            val msg = cur.message?.lowercase().orEmpty()
            if (msg.contains("timed out") ||
                msg.contains("timeout") ||
                msg.contains("unreachable") ||
                msg.contains("econnrefused") ||
                msg.contains("ehostunreach") ||
                msg.contains("enetunreach") ||
                msg.contains("connection refused") ||
                msg.contains("failed to connect")
            ) {
                return true
            }
            cur = cur.cause
        }
        return false
    }
}
