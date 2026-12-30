package com.example

import android.content.Context
import android.content.ContextWrapper
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.bluetooth.AndroidBluetoothHidBackend
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidBackend
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidCallbacks
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidDiagnostics
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidFailureReason
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidManager
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.BluetoothHostInfo
import com.example.jaasremote.ui.screens.settings.shouldShowBtErrorBanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BluetoothHidHardeningTest {

    private lateinit var appContext: Context
    private lateinit var prefs: JaasPreferencesStore
    private lateinit var logger: RecordingLogger

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        prefs = JaasPreferencesStore(appContext)
        logger = RecordingLogger()
    }

    @Test
    fun `AndroidBluetoothHidBackend always uses applicationContext instead of wrapper context`() {
        val nonAppWrapper = object : ContextWrapper(appContext) {
            override fun getApplicationContext(): Context = appContext
        }
        val backend = AndroidBluetoothHidBackend(nonAppWrapper)
        assertSame(appContext, backend.resolvedContext)
        assertTrue(backend.resolvedContext !== nonAppWrapper)
    }

    @Test
    fun `runRegisterWithUnregisterRetry calls unregister once before retrying registerApp failure`() {
        var registerAttempts = 0
        var unregisterAttempts = 0
        val events = mutableListOf<String>()

        val outcome = BluetoothHidDiagnostics.runRegisterWithUnregisterRetry(
            register = {
                registerAttempts++
                events.add("register_$registerAttempts")
                registerAttempts == 2
            },
            unregister = {
                unregisterAttempts++
                events.add("unregister_$unregisterAttempts")
                true
            },
        )

        assertTrue(outcome.succeeded)
        assertTrue(outcome.retriedAfterUnregister)
        assertEquals(2, registerAttempts)
        assertEquals(1, unregisterAttempts)
        assertEquals(listOf("register_1", "unregister_1", "register_2"), events)
    }

    @Test
    fun `runRegisterWithUnregisterRetry preserves failure error when both attempts fail`() {
        val boom = IllegalStateException("binder busy")
        var unregisterAttempts = 0
        var registerAttempts = 0

        val outcome = BluetoothHidDiagnostics.runRegisterWithUnregisterRetry(
            register = {
                registerAttempts++
                if (registerAttempts == 1) false else throw boom
            },
            unregister = {
                unregisterAttempts++
                true
            },
        )

        assertFalse(outcome.succeeded)
        assertTrue(outcome.retriedAfterUnregister)
        assertEquals(2, registerAttempts)
        assertEquals(1, unregisterAttempts)
        assertSame(boom, outcome.error)
    }

    @Test
    fun `getProfileProxy retry closes stale proxy before each gentle backoff attempt and succeeds on 3rd try`() = runBlocking {
        assertEquals(listOf(600L, 1_200L), BluetoothHidManager.PROXY_RETRY_DELAYS_MS)

        val backend = ScriptedBluetoothHidBackend().apply {
            outcomes.addAll(
                listOf(
                    AttemptOutcome(false, BluetoothHidFailureReason.PROXY_REFUSED, BluetoothHidDiagnostics.MSG_PROXY_REFUSED, BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED),
                    AttemptOutcome(false, BluetoothHidFailureReason.PROXY_REFUSED, BluetoothHidDiagnostics.MSG_PROXY_REFUSED, BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED),
                    AttemptOutcome(true),
                ),
            )
        }
        val manager = BluetoothHidManager(backend, prefs, logger).apply {
            proxyRetryDelaysMs = listOf(10L, 20L)
        }

        val res = manager.registerHidDevice()
        assertTrue(res.isSuccess)
        assertEquals(3, backend.openAttempts)
        assertEquals(2, backend.closeProxyCalls)
        assertTrue(logger.warnings.any { it.contains("manufacturer=") && it.contains("sdk=") })
        manager.release()
    }

    @Test
    fun `async registerApp failure closes stale proxy, retries with backoff, and reports exact errorDetail`() = runBlocking {
        val backend = ScriptedBluetoothHidBackend().apply {
            outcomes.addAll(
                listOf(
                    AttemptOutcome(true),
                    AttemptOutcome(
                        false,
                        BluetoothHidFailureReason.REGISTER_APP_FAILED,
                        BluetoothHidDiagnostics.MSG_REGISTER_FAILED,
                        BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED,
                    ),
                ),
            )
        }
        val manager = BluetoothHidManager(backend, prefs, logger).apply {
            proxyRetryDelaysMs = listOf(15L)
        }

        assertTrue(manager.registerHidDevice().isSuccess)
        backend.callbacks?.onProxyConnected(true)
        backend.callbacks?.onRegistrationFailed(
            reason = BluetoothHidFailureReason.REGISTER_APP_FAILED,
            statusMessage = BluetoothHidDiagnostics.MSG_REGISTER_FAILED,
            errorDetail = BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED,
        )

        val deadline = System.currentTimeMillis() + 1_000L
        while (manager.state.value.status != BluetoothHidStatus.UNAVAILABLE_OEM &&
            System.currentTimeMillis() < deadline
        ) {
            delay(15L)
        }

        assertEquals(BluetoothHidStatus.UNAVAILABLE_OEM, manager.state.value.status)
        assertEquals(BluetoothHidDiagnostics.MSG_REGISTER_FAILED, manager.state.value.statusMessage)
        assertEquals(BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED, manager.state.value.errorDetail)
        assertTrue("Expected stale proxy cleanup before retry", backend.closeProxyCalls >= 2)
        assertEquals(2, backend.openAttempts)

        // refreshCapability() and onAppStatusChanged(false) must NOT wipe exact reason or flip to HID ready
        val refreshed = manager.refreshCapability(resetOemCache = false)
        assertEquals(BluetoothHidStatus.UNAVAILABLE_OEM, refreshed.status)
        assertEquals(BluetoothHidDiagnostics.MSG_REGISTER_FAILED, refreshed.statusMessage)
        assertEquals(BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED, refreshed.errorDetail)

        backend.callbacks?.onAppStatusChanged(registered = false, pluggedHost = null)
        assertEquals(BluetoothHidStatus.UNAVAILABLE_OEM, manager.state.value.status)
        assertEquals(BluetoothHidDiagnostics.MSG_REGISTER_FAILED, manager.state.value.statusMessage)
        assertEquals(BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED, manager.state.value.errorDetail)
        manager.release()
    }

    @Test
    fun `missing BLUETOOTH_CONNECT permission and disabled BT fail immediately with distinct details`() = runBlocking {
        val permBackend = ScriptedBluetoothHidBackend().apply {
            outcomes.add(
                AttemptOutcome(
                    false,
                    BluetoothHidFailureReason.PERMISSION_MISSING,
                    BluetoothHidDiagnostics.MSG_PERMISSION_MISSING,
                    BluetoothHidDiagnostics.DETAIL_PERMISSION_CONNECT,
                ),
            )
        }
        val permManager = BluetoothHidManager(permBackend, prefs, logger).apply {
            proxyRetryDelaysMs = listOf(10L, 20L)
        }
        val permRes = permManager.registerHidDevice()
        assertTrue(permRes.isFailure)
        assertEquals(1, permBackend.openAttempts)
        assertEquals(BluetoothHidStatus.PERMISSION_REQUIRED, permManager.state.value.status)
        assertEquals(BluetoothHidDiagnostics.DETAIL_PERMISSION_CONNECT, permManager.state.value.errorDetail)
        permManager.release()

        val btOffBackend = ScriptedBluetoothHidBackend().apply {
            outcomes.add(
                AttemptOutcome(
                    false,
                    BluetoothHidFailureReason.BLUETOOTH_DISABLED,
                    BluetoothHidDiagnostics.MSG_BT_DISABLED,
                    BluetoothHidDiagnostics.DETAIL_BT_DISABLED,
                ),
            )
        }
        val btOffManager = BluetoothHidManager(btOffBackend, prefs, logger).apply {
            proxyRetryDelaysMs = listOf(10L, 20L)
        }
        val btOffRes = btOffManager.registerHidDevice()
        assertTrue(btOffRes.isFailure)
        assertEquals(1, btOffBackend.openAttempts)
        assertEquals(BluetoothHidStatus.BLUETOOTH_DISABLED, btOffManager.state.value.status)
        assertEquals(BluetoothHidDiagnostics.DETAIL_BT_DISABLED, btOffManager.state.value.errorDetail)
        btOffManager.release()
    }

    @Test
    fun `distinct failure detail is reported when getProfileProxy stays refused after retries`() = runBlocking {
        val backend = ScriptedBluetoothHidBackend().apply {
            defaultOutcome = AttemptOutcome(
                false,
                BluetoothHidFailureReason.PROXY_REFUSED,
                BluetoothHidDiagnostics.MSG_PROXY_REFUSED,
                BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED,
            )
        }
        val manager = BluetoothHidManager(backend, prefs, logger).apply {
            proxyRetryDelaysMs = listOf(5L, 10L)
        }
        val res = manager.registerHidDevice()
        assertTrue(res.isFailure)
        assertEquals(3, backend.openAttempts)
        assertEquals(3, backend.closeProxyCalls)
        assertEquals(BluetoothHidStatus.UNAVAILABLE_OEM, manager.state.value.status)
        assertEquals(BluetoothHidDiagnostics.MSG_PROXY_REFUSED, manager.state.value.statusMessage)
        assertEquals(BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED, manager.state.value.errorDetail)
        assertTrue(logger.warnings.any { it.contains("getProfileProxy(HID_DEVICE)") && it.contains("model=") })
        manager.release()
    }

    @Test
    fun `AndroidBluetoothHidBackend dispatches callbacks on main executor`() {
        val backend = AndroidBluetoothHidBackend(appContext)
        assertEquals(ContextCompat.getMainExecutor(appContext), backend.resolvedCallbackExecutor)
    }

    @Test
    fun `REGISTER_TIMEOUT_MS is 15 seconds`() {
        assertEquals(15_000L, BluetoothHidManager.REGISTER_TIMEOUT_MS)
    }

    @Test
    fun `timeout at step 1 closes proxy, preserves exact errorDetail, and survives refreshCapability`() = runBlocking {
        val backend = ScriptedBluetoothHidBackend()
        val manager = BluetoothHidManager(backend, prefs, logger).apply {
            registerTimeoutMs = 40L
        }

        assertTrue(manager.registerHidDevice().isSuccess)
        val deadline = System.currentTimeMillis() + 1_000L
        while (manager.state.value.status == BluetoothHidStatus.REGISTERING &&
            System.currentTimeMillis() < deadline
        ) {
            delay(15L)
        }

        val timedOut = manager.state.value
        assertEquals(BluetoothHidStatus.IDLE, timedOut.status)
        assertNotEquals("HID ready", timedOut.statusMessage)
        assertTrue(
            "Expected timeout errorDetail to contain Step 1, got: ${timedOut.errorDetail}",
            timedOut.errorDetail?.contains(BluetoothHidDiagnostics.STEP_1_WAITING_PROXY) == true,
        )
        assertTrue("Expected closeProxy() on timeout", backend.closeProxyCalls >= 1)

        val refreshed = manager.refreshCapability(resetOemCache = false)
        assertEquals(BluetoothHidStatus.IDLE, refreshed.status)
        assertEquals(timedOut.statusMessage, refreshed.statusMessage)
        assertEquals(timedOut.errorDetail, refreshed.errorDetail)
        manager.release()
    }

    @Test
    fun `timeout after step 3 reports step 3 stalled stage`() = runBlocking {
        val backend = ScriptedBluetoothHidBackend()
        val manager = BluetoothHidManager(backend, prefs, logger).apply {
            registerTimeoutMs = 80L
        }

        assertTrue(manager.registerHidDevice().isSuccess)
        backend.callbacks?.onProxyConnected(true)
        backend.callbacks?.onRegistrationStep(BluetoothHidDiagnostics.STEP_3_REGISTER_RETURNED_TRUE)

        val deadline = System.currentTimeMillis() + 1_000L
        while (manager.state.value.status == BluetoothHidStatus.REGISTERING &&
            System.currentTimeMillis() < deadline
        ) {
            delay(15L)
        }

        val timedOut = manager.state.value
        assertEquals(BluetoothHidStatus.IDLE, timedOut.status)
        assertTrue(
            "Expected timeout errorDetail to contain Step 3, got: ${timedOut.errorDetail}",
            timedOut.errorDetail?.contains(BluetoothHidDiagnostics.STEP_3_REGISTER_RETURNED_TRUE) == true,
        )
        assertTrue("Expected closeProxy() on timeout", backend.closeProxyCalls >= 1)
        manager.release()
    }

    @Test
    fun `onAppStatusChanged false during registration records step 4 instead of resetting to HID ready`() = runBlocking {
        val backend = ScriptedBluetoothHidBackend()
        val manager = BluetoothHidManager(backend, prefs, logger).apply {
            registerTimeoutMs = 5_000L
        }

        assertTrue(manager.registerHidDevice().isSuccess)
        assertEquals(BluetoothHidStatus.REGISTERING, manager.state.value.status)

        backend.callbacks?.onAppStatusChanged(registered = false, pluggedHost = null)
        val after = manager.state.value
        assertNotEquals("HID ready", after.statusMessage)
        assertEquals(BluetoothHidDiagnostics.STEP_4_APP_UNREGISTERED, after.errorDetail)
        assertEquals(BluetoothHidDiagnostics.STEP_4_APP_UNREGISTERED, manager.lastRegisterStep)
        manager.release()
    }

    @Test
    fun `shouldShowBtErrorBanner covers UNAVAILABLE_OEM and non-blank errorDetail in IDLE or REGISTERED_DISCONNECTED`() {
        assertFalse(
            shouldShowBtErrorBanner(
                BluetoothHidState(
                    status = BluetoothHidStatus.IDLE,
                    errorDetail = null,
                ),
            ),
        )
        assertTrue(
            shouldShowBtErrorBanner(
                BluetoothHidState(
                    status = BluetoothHidStatus.UNAVAILABLE_OEM,
                    errorDetail = null,
                ),
            ),
        )
        assertTrue(
            shouldShowBtErrorBanner(
                BluetoothHidState(
                    status = BluetoothHidStatus.IDLE,
                    errorDetail = "Registration timed out after 15s (${BluetoothHidDiagnostics.STEP_1_WAITING_PROXY})",
                ),
            ),
        )
        assertTrue(
            shouldShowBtErrorBanner(
                BluetoothHidState(
                    status = BluetoothHidStatus.REGISTERED_DISCONNECTED,
                    errorDetail = "Registration timed out after 15s (${BluetoothHidDiagnostics.STEP_3_REGISTER_RETURNED_TRUE})",
                ),
            ),
        )
    }

    private data class AttemptOutcome(
        val success: Boolean,
        val reason: BluetoothHidFailureReason? = null,
        val statusMessage: String? = null,
        val detail: String? = null,
    )

    private class ScriptedBluetoothHidBackend : BluetoothHidBackend {
        override val apiLevel: Int = 35
        var callbacks: BluetoothHidCallbacks? = null
        var openAttempts = 0
        var closeProxyCalls = 0
        val outcomes = ArrayDeque<AttemptOutcome>()
        var defaultOutcome = AttemptOutcome(true)
        private var lastReason: BluetoothHidFailureReason? = null
        private var lastStatus: String? = null
        private var lastDetail: String? = null

        override fun hasBluetoothHardware(): Boolean = true
        override fun hasRequiredPermissions(): Boolean = true
        override fun requiredRuntimePermissions(): Array<String> = emptyArray()
        override fun isBluetoothEnabled(): Boolean = true
        override fun openProxyAndRegister(callbacks: BluetoothHidCallbacks): Boolean {
            this.callbacks = callbacks
            openAttempts++
            val outcome = if (outcomes.isNotEmpty()) outcomes.removeFirst() else defaultOutcome
            lastReason = outcome.reason
            lastStatus = outcome.statusMessage
            lastDetail = outcome.detail
            return outcome.success
        }
        override fun unregisterApp(): Boolean = true
        override fun closeProxy() {
            closeProxyCalls++
        }
        override fun connectHost(address: String): Boolean = true
        override fun disconnectHost(address: String): Boolean = true
        override fun getBondedHosts(): List<BluetoothHostInfo> = emptyList()
        override fun sendReport(address: String, reportId: Int, data: ByteArray): Boolean = true
        override fun startListeningSystemEvents(callbacks: BluetoothHidCallbacks) {
            this.callbacks = callbacks
        }
        override fun stopListeningSystemEvents() = Unit
        override fun getLastFailureReason(): BluetoothHidFailureReason? = lastReason
        override fun getLastFailureStatusMessage(): String? = lastStatus
        override fun getLastFailureDetail(): String? = lastDetail
    }

    private class RecordingLogger : RemoteLogger {
        val warnings = mutableListOf<String>()
        override fun d(tag: String, message: String) = Unit
        override fun w(tag: String, message: String) {
            warnings.add("$tag: $message")
        }
        override fun e(tag: String, message: String, throwable: Throwable?) {
            warnings.add("$tag: $message")
        }
    }
}
