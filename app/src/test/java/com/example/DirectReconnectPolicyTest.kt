package com.example

import com.example.jaasremote.domain.connection.DirectReconnectPolicy
import com.example.jaasremote.domain.model.TvDevice
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectReconnectPolicyTest {

    private val pairedTv = TvDevice(
        id = "bnj-1",
        name = "BNJ",
        host = "192.168.1.251",
        isPaired = true,
    )

    private val unpairedTv = TvDevice(
        id = "new-tv",
        name = "Living Room TV",
        host = "192.168.1.99",
        isPaired = false,
    )

    @Test
    fun `already paired devices skip system association on launch resume and retry`() {
        assertTrue(
            DirectReconnectPolicy.shouldSkipSystemAssociation(
                device = pairedTv,
                hasSavedCompanionCred = false,
                explicitAddDeviceTap = false,
            ),
        )
        assertTrue(
            DirectReconnectPolicy.shouldSkipSystemAssociation(
                device = unpairedTv,
                hasSavedCompanionCred = true,
                explicitAddDeviceTap = false,
            ),
        )
        assertTrue(
            DirectReconnectPolicy.shouldSkipSystemAssociation(
                device = unpairedTv,
                hasSavedCompanionCred = false,
                systemAssociatedNames = setOf("Living Room TV"),
                explicitAddDeviceTap = false,
            ),
        )
    }

    @Test
    fun `explicit add device tap allows association flow`() {
        assertFalse(
            DirectReconnectPolicy.shouldSkipSystemAssociation(
                device = pairedTv,
                hasSavedCompanionCred = true,
                explicitAddDeviceTap = true,
            ),
        )
    }

    @Test
    fun `single flight connect prevents duplicate resume cancels while allowing manual retry`() {
        assertTrue(
            DirectReconnectPolicy.shouldSkipRedundantConnect(
                sameDevice = true,
                isReady = true,
                isConnectInFlight = false,
                isManualRetry = false,
                isExplicitProtocolSwitch = false,
            ),
        )
        assertTrue(
            DirectReconnectPolicy.shouldSkipRedundantConnect(
                sameDevice = true,
                isReady = false,
                isConnectInFlight = true,
                isManualRetry = false,
                isExplicitProtocolSwitch = false,
            ),
        )
        assertFalse(
            DirectReconnectPolicy.shouldSkipRedundantConnect(
                sameDevice = true,
                isReady = false,
                isConnectInFlight = true,
                isManualRetry = true,
                isExplicitProtocolSwitch = false,
            ),
        )
        assertFalse(
            DirectReconnectPolicy.shouldSkipRedundantConnect(
                sameDevice = true,
                isReady = true,
                isConnectInFlight = false,
                isManualRetry = false,
                isExplicitProtocolSwitch = true,
            ),
        )
    }

    @Test
    fun `companion nsd fallback is blocked on passive resume and auth errors`() {
        assertFalse(
            DirectReconnectPolicy.shouldTriggerCompanionNsdFallback(
                allowNsdFallback = false,
                isAuthOrCertError = false,
                isTransientUnreachable = true,
            ),
        )
        assertFalse(
            DirectReconnectPolicy.shouldTriggerCompanionNsdFallback(
                allowNsdFallback = true,
                isAuthOrCertError = true,
                isTransientUnreachable = true,
            ),
        )
        assertTrue(
            DirectReconnectPolicy.shouldTriggerCompanionNsdFallback(
                allowNsdFallback = true,
                isAuthOrCertError = false,
                isTransientUnreachable = true,
            ),
        )
    }

    @Test
    fun `isTimeoutOrUnreachableError distinguishes transient network failures from auth or cert errors`() {
        assertTrue(DirectReconnectPolicy.isTimeoutOrUnreachableError(java.net.SocketTimeoutException("connect timed out")))
        assertTrue(DirectReconnectPolicy.isTimeoutOrUnreachableError(java.net.ConnectException("ECONNREFUSED")))
        assertTrue(DirectReconnectPolicy.isTimeoutOrUnreachableError(IllegalStateException("wrapper", java.net.NoRouteToHostException("No route to host"))))
        assertFalse(DirectReconnectPolicy.isTimeoutOrUnreachableError(IllegalStateException("HTTP 401 Unauthorized")))
        assertFalse(DirectReconnectPolicy.isTimeoutOrUnreachableError(javax.net.ssl.SSLHandshakeException("Certificate pin mismatch")))
        assertFalse(DirectReconnectPolicy.isTimeoutOrUnreachableError(null))
    }
}
