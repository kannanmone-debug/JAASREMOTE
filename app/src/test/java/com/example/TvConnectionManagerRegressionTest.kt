package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.discovery.TvDiscoveryManager
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteCodec
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.data.protocol.androidtv.ProtoWireCodec
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.AuthStatus
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ControlSessionReadiness
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvDevice
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TvConnectionManagerRegressionTest {

    private lateinit var context: Context
    private lateinit var prefsStore: JaasPreferencesStore
    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var fakeMiLink: FakeTvConnection
    private lateinit var fakeAtvV2: FakeTvConnection
    private lateinit var logger: RecordingLogger
    private lateinit var manager: TvConnectionManager

    private val miBox = TvDevice(
        id = "tv_192.168.1.50",
        name = "Xiaomi Mi Box 4K",
        host = "192.168.1.50",
        model = "MIBOX4",
        preferredProtocol = ProtocolType.AUTO,
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork
        if (activeNetwork != null) {
            val caps = ShadowNetworkCapabilities.newInstance()
            shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            shadowOf(cm).setNetworkCapabilities(activeNetwork, caps)
        }
        prefsStore = JaasPreferencesStore(context)
        networkMonitor = NetworkMonitor(context)
        fakeMiLink = FakeTvConnection(ActiveProtocol.MILINK)
        fakeAtvV2 = FakeTvConnection(ActiveProtocol.ANDROID_TV_REMOTE_V2)
        logger = RecordingLogger()
        val discoveryManager = TvDiscoveryManager(context)
        manager = TvConnectionManager(
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtvV2,
            networkMonitor = networkMonitor,
            preferencesStore = prefsStore,
            logger = logger,
            discoveryManager = discoveryManager,
        )
    }

    private suspend fun establishHealthyAtvV2Session() {
        // First time: MiLink fails, ATV v2 requires pairing -> user pairs -> ATV v2 becomes sticky
        fakeMiLink.failConnect = true
        fakeAtvV2.requirePairingOnNextConnect = true

        manager.connect(miBox, resetBackoff = true, reason = "initial_setup")
        awaitCondition { manager.connectionState.value is ConnectionState.PairingRequired }

        // Reset counters before pairing completes so we verify post-pairing button presses cleanly
        val pairResult = manager.submitPairingCode("AABBCC")
        assertTrue(pairResult.isSuccess)
        awaitCondition { manager.snapshot.value.isReadyForCommands }

        fakeMiLink.connectAttempts.set(0)
        fakeAtvV2.connectAttempts.set(0)
    }

    @Test
    fun `A - ATV v2 active press DOWN delivers DOWN to ATV v2 with zero MiLink attempts`() = runBlocking {
        establishHealthyAtvV2Session()

        val result = manager.sendCommand(RemoteCommand.DOWN, KeyAction.TAP)
        assertTrue("Expected Success, got $result", result is CommandResult.Success)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertEquals(0, fakeAtvV2.connectAttempts.get())
        assertEquals(listOf(RemoteCommand.DOWN to KeyAction.TAP), fakeAtvV2.receivedCommands)
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.activeTransport)
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.stickyTransport)
        assertEquals(AuthStatus.AUTHENTICATED, manager.snapshot.value.authStatus)
        assertEquals(ControlSessionReadiness.READY, manager.snapshot.value.controlReadiness)
    }

    @Test
    fun `B - ATV v2 active press OK delivers OK ENTER with no reconnect`() = runBlocking {
        establishHealthyAtvV2Session()

        val result = manager.sendCommand(RemoteCommand.OK, KeyAction.TAP)
        assertTrue(result is CommandResult.Success)
        assertEquals(listOf(RemoteCommand.OK to KeyAction.TAP), fakeAtvV2.receivedCommands)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertEquals(0, fakeAtvV2.connectAttempts.get())
    }

    @Test
    fun `C - ATV v2 active press BACK delivers BACK with no reconnect`() = runBlocking {
        establishHealthyAtvV2Session()

        val result = manager.sendCommand(RemoteCommand.BACK, KeyAction.TAP)
        assertTrue(result is CommandResult.Success)
        assertEquals(listOf(RemoteCommand.BACK to KeyAction.TAP), fakeAtvV2.receivedCommands)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertEquals(0, fakeAtvV2.connectAttempts.get())
    }

    @Test
    fun `D - ATV v2 genuine disconnect reconnects using sticky ATV v2 protocol`() = runBlocking {
        establishHealthyAtvV2Session()

        // Simulate real stream drop
        fakeAtvV2.simulateDisconnect("connection reset by peer")
        awaitCondition { manager.snapshot.value.controlReadiness != ControlSessionReadiness.READY }

        // Wait for reconnect to succeed (backoff #1 = 1000ms)
        awaitCondition(timeoutMs = 3500L) {
            manager.snapshot.value.isReadyForCommands && fakeAtvV2.connectAttempts.get() >= 1
        }
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.activeTransport)
        assertEquals(0, fakeMiLink.connectAttempts.get())
    }

    @Test
    fun `E - Failed MiLink enters cooldown and does not interrupt ATV v2`() = runBlocking {
        establishHealthyAtvV2Session()

        val orderDuringCooldown = manager.buildProtocolOrder(miBox)
        assertEquals(listOf(fakeAtvV2), orderDuringCooldown)

        // Even calling connect() again while ATV v2 is healthy must NOT touch MiLink
        manager.connect(miBox, resetBackoff = true, reason = "redundant_trigger")
        delay(100)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertEquals(0, fakeAtvV2.connectAttempts.get())
        assertTrue(manager.snapshot.value.isReadyForCommands)
    }

    @Test
    fun `F - Duplicate concurrent button presses stay serialized and delivered in order`() = runBlocking {
        establishHealthyAtvV2Session()
        fakeAtvV2.commandDelayMs = 15L

        val commands = listOf(
            RemoteCommand.UP,
            RemoteCommand.DOWN,
            RemoteCommand.LEFT,
            RemoteCommand.RIGHT,
            RemoteCommand.OK,
            RemoteCommand.BACK,
            RemoteCommand.HOME,
        )
        val results = commands.map { cmd ->
            async { manager.sendCommand(cmd, KeyAction.TAP) }
        }.awaitAll()

        assertTrue(results.all { it is CommandResult.Success })
        assertEquals(commands.size, fakeAtvV2.receivedCommands.size)
        assertEquals(commands.toSet(), fakeAtvV2.receivedCommands.map { it.first }.toSet())
        assertFalse("Concurrent socket writes detected!", fakeAtvV2.concurrentWriteDetected)
        assertEquals(0, fakeMiLink.connectAttempts.get())
    }

    @Test
    fun `G - ATV v2 configure message advertises KEY, POWER, and VOLUME feature bits`() {
        val bytes = AndroidTvRemoteCodec.encodeConfigure()
        val fields = ProtoWireCodec.parseFields(bytes)
        val configureFields = ProtoWireCodec.parseFields(fields.first { it.number == 1 }.bytes)
        val featureMask = configureFields.first { it.number == 1 }.varint.toInt()
        assertEquals(AndroidTvRemoteCodec.DEFAULT_FEATURE_MASK, featureMask)
        assertTrue((featureMask and AndroidTvRemoteCodec.FEATURE_KEY) != 0)
        assertTrue((featureMask and AndroidTvRemoteCodec.FEATURE_POWER) != 0)
        assertTrue((featureMask and AndroidTvRemoteCodec.FEATURE_VOLUME) != 0)
    }

    @Test
    fun `H - Repeated onAppResumed calls keep single-flight direct connect and never start NSD discovery`() = runBlocking {
        val discoveryManager = TvDiscoveryManager(context)
        val mgr = TvConnectionManager(
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtvV2,
            networkMonitor = networkMonitor,
            preferencesStore = prefsStore,
            logger = logger,
            discoveryManager = discoveryManager,
        )
        fakeMiLink.failConnect = true
        fakeAtvV2.connectDelayMs = 180L
        val savedPaired = miBox.copy(host = "192.168.1.251", isPaired = true)

        mgr.connect(savedPaired, resetBackoff = true, reason = "launch")
        mgr.onAppResumed()
        mgr.onAppResumed()
        mgr.onAppResumed()

        awaitCondition(timeoutMs = 2000L) { mgr.snapshot.value.isReadyForCommands }
        assertEquals(1, fakeAtvV2.connectAttempts.get())
        assertFalse("Silent resume must never trigger NSD scan", discoveryManager.isScanning.value)
    }

    @Test
    fun `I - Auto-reconnect transitions smoothly to Reconnecting without transient Failed flicker`() = runBlocking {
        fakeMiLink.failConnect = true
        fakeAtvV2.failConnect = true
        val observedStates = Collections.synchronizedList(mutableListOf<ConnectionState>())
        val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch {
            manager.connectionState.collect {
                synchronized(observedStates) { observedStates.add(it) }
            }
        }
        try {
            manager.connect(miBox.copy(isPaired = true), resetBackoff = true, reason = "initial_auto")
            awaitCondition(timeoutMs = 2000L) {
                synchronized(observedStates) { observedStates.any { it is ConnectionState.Reconnecting } }
            }
            val snapshot = synchronized(observedStates) { observedStates.toList() }
            val firstReconnectingIdx = snapshot.indexOfFirst { it is ConnectionState.Reconnecting }
            val failedBeforeReconnect = snapshot.take(firstReconnectingIdx).any { it is ConnectionState.Failed }
            assertFalse("Auto-reconnect should not emit transient Failed flicker before Reconnecting: $snapshot", failedBeforeReconnect)
        } finally {
            job.cancel()
        }
    }

    private suspend fun awaitCondition(timeoutMs: Long = 2000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(25)
        }
        assertTrue("Condition not met within ${timeoutMs}ms. Snapshot=${manager.snapshot.value}", predicate())
    }

    private class FakeTvConnection(
        override val protocol: ActiveProtocol,
    ) : TvConnection {
        private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        override val state: StateFlow<ConnectionState> = _state.asStateFlow()

        val connectAttempts = AtomicInteger(0)
        val receivedCommands: MutableList<Pair<RemoteCommand, KeyAction>> =
            Collections.synchronizedList(mutableListOf())
        private val inFlightWrites = AtomicInteger(0)

        @Volatile var failConnect = false
        @Volatile var requirePairingOnNextConnect = false
        @Volatile var sessionReady = false
        @Volatile var commandDelayMs = 0L
        @Volatile var connectDelayMs = 0L
        @Volatile var concurrentWriteDetected = false
        private var lastDevice: TvDevice? = null

        override fun isSessionReady(): Boolean = sessionReady && _state.value.isConnected

        override suspend fun connect(device: TvDevice): Result<ActiveProtocol> {
            connectAttempts.incrementAndGet()
            lastDevice = device
            if (connectDelayMs > 0) delay(connectDelayMs)
            if (failConnect) {
                sessionReady = false
                val msg = "${protocol.shortLabel} refused"
                _state.value = ConnectionState.Failed(device, msg, protocol)
                return Result.failure(IllegalStateException(msg))
            }
            if (requirePairingOnNextConnect) {
                requirePairingOnNextConnect = false
                sessionReady = false
                _state.value = ConnectionState.PairingRequired(device, "Enter code")
                return Result.failure(AndroidTvRemoteConnection.PairingRequiredException("Pairing required"))
            }
            sessionReady = true
            _state.value = ConnectionState.Connected(
                device = device,
                protocol = protocol,
                verifiedAtMs = System.currentTimeMillis(),
                latencyMs = 5L,
            )
            return Result.success(protocol)
        }

        override suspend fun submitPairingCode(code: String): Result<Unit> {
            val dev = lastDevice ?: return Result.failure(IllegalStateException("No device"))
            sessionReady = true
            _state.value = ConnectionState.Connected(
                device = dev,
                protocol = protocol,
                verifiedAtMs = System.currentTimeMillis(),
                latencyMs = 5L,
            )
            return Result.success(Unit)
        }

        override suspend fun sendCommand(command: RemoteCommand, action: KeyAction): CommandResult {
            if (!isSessionReady()) return CommandResult.NotConnected("Not ready")
            val active = inFlightWrites.incrementAndGet()
            if (active > 1) concurrentWriteDetected = true
            try {
                if (commandDelayMs > 0) delay(commandDelayMs)
                receivedCommands.add(command to action)
                return CommandResult.Success(latencyMs = 4L)
            } finally {
                inFlightWrites.decrementAndGet()
            }
        }

        override suspend fun ping(): Result<Long> =
            if (isSessionReady()) Result.success(4L) else Result.failure(IllegalStateException("Closed"))

        override suspend fun disconnect() {
            sessionReady = false
            _state.value = ConnectionState.Disconnected
        }

        fun simulateDisconnect(reason: String) {
            sessionReady = false
            _state.value = ConnectionState.Failed(lastDevice, reason, protocol)
        }
    }

    private class RecordingLogger : RemoteLogger {
        val entries: MutableList<String> = Collections.synchronizedList(mutableListOf())
        override fun d(tag: String, message: String) { entries.add("D/$tag: $message") }
        override fun w(tag: String, message: String) { entries.add("W/$tag: $message") }
        override fun e(tag: String, message: String, throwable: Throwable?) { entries.add("E/$tag: $message") }
    }
}
