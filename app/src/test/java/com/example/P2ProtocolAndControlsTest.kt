package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteCodec
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.data.protocol.androidtv.ProtoWireCodec
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ControlSessionReadiness
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TouchpadGesture
import com.example.jaasremote.domain.model.TouchpadGestureMath
import com.example.jaasremote.domain.model.TvDevice
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P2ProtocolAndControlsTest {

    private lateinit var context: Context
    private lateinit var prefsStore: JaasPreferencesStore
    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var fakeMiLink: FakeP2TvConnection
    private lateinit var fakeAtvV2: FakeP2TvConnection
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
            val caps = org.robolectric.shadows.ShadowNetworkCapabilities.newInstance()
            shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            shadowOf(cm).setNetworkCapabilities(activeNetwork, caps)
        }
        prefsStore = JaasPreferencesStore(context)
        networkMonitor = NetworkMonitor(context)
        fakeMiLink = FakeP2TvConnection(ActiveProtocol.MILINK)
        fakeAtvV2 = FakeP2TvConnection(ActiveProtocol.ANDROID_TV_REMOTE_V2)
        logger = RecordingLogger()
        manager = TvConnectionManager(
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtvV2,
            networkMonitor = networkMonitor,
            preferencesStore = prefsStore,
            logger = logger,
        )
    }

    private suspend fun establishAtvV2Session() {
        fakeMiLink.failConnect = true
        fakeAtvV2.requirePairingOnNextConnect = true
        manager.connect(miBox, resetBackoff = true, reason = "p2_test_setup")
        awaitCondition { manager.connectionState.value is ConnectionState.PairingRequired }
        val paired = manager.submitPairingCode("AABBCC")
        assertTrue(paired.isSuccess)
        awaitCondition { manager.snapshot.value.isReadyForCommands }
        fakeMiLink.connectAttempts.set(0)
        fakeAtvV2.connectAttempts.set(0)
    }

    @Test
    fun `IME batch edit round-trips ASCII, punctuation, spaces, and long text`() {
        val sample = "Search: Inception (2010) — 4K HDR! " + "word ".repeat(25).trim()
        val encoded = AndroidTvRemoteCodec.encodeImeBatchEdit(
            imeCounter = 7,
            fieldCounter = 3,
            text = sample,
            start = sample.length,
            end = sample.length,
            insertCursor = 1,
        )
        val decoded = AndroidTvRemoteCodec.decode(encoded) as AndroidTvRemoteCodec.ParsedRemoteMessage.ImeBatchEdit
        assertEquals(7, decoded.imeCounter)
        assertEquals(3, decoded.fieldCounter)
        assertEquals(1, decoded.edits.size)
        assertEquals(sample, decoded.edits.first().imeObject.value)
        assertEquals(sample.length, decoded.edits.first().imeObject.start)
        assertEquals(sample.length, decoded.edits.first().imeObject.end)
    }

    @Test
    fun `IME batch edit round-trips Unicode text (accents, emoji, Malayalam, CJK)`() {
        val unicodeText = "Café മലയാളം 日本語 🎬✨"
        val encoded = AndroidTvRemoteCodec.encodeImeBatchEdit(
            imeCounter = 2,
            fieldCounter = 1,
            text = unicodeText,
            start = unicodeText.length,
            end = unicodeText.length,
        )
        val decoded = AndroidTvRemoteCodec.decode(encoded) as AndroidTvRemoteCodec.ParsedRemoteMessage.ImeBatchEdit
        assertEquals(unicodeText, decoded.edits.single().imeObject.value)
    }

    @Test
    fun `IME key inject and show request decode package, label, and counters`() {
        val status = AndroidTvRemoteCodec.TextFieldStatusData(
            counterField = 5,
            value = "hello",
            start = 5,
            end = 5,
            int5 = 0,
            label = "Search YouTube",
        )
        val injectBytes = AndroidTvRemoteCodec.encodeImeKeyInject("com.google.android.youtube.tv", status)
        val decodedInject = AndroidTvRemoteCodec.decode(injectBytes) as AndroidTvRemoteCodec.ParsedRemoteMessage.ImeKeyInject
        assertEquals("com.google.android.youtube.tv", decodedInject.packageName)
        assertNotNull(decodedInject.status)
        assertEquals(5, decodedInject.status?.counterField)
        assertEquals("hello", decodedInject.status?.value)
        assertEquals("Search YouTube", decodedInject.status?.label)

        // Build RemoteImeShowRequest (field 22 -> field 2 TextFieldStatus)
        val showBytes = ProtoWireCodec.Writer().apply {
            writeMessageField(22) {
                writeMessageField(2) {
                    writeVarintField(1, 9)
                    writeStringField(2, "")
                    writeStringField(6, "Password")
                }
            }
        }.toByteArray()
        val decodedShow = AndroidTvRemoteCodec.decode(showBytes) as AndroidTvRemoteCodec.ParsedRemoteMessage.ImeShowRequest
        assertEquals(9, decodedShow.status?.counterField)
        assertEquals("Password", decodedShow.status?.label)
    }

    @Test
    fun `P2 media, edit, and numpad keycodes encode correctly including long press`() {
        val expectedCodes = mapOf(
            RemoteCommand.MEDIA_PLAY to 126,
            RemoteCommand.MEDIA_PAUSE to 127,
            RemoteCommand.PLAY_PAUSE to 85,
            RemoteCommand.MEDIA_STOP to 86,
            RemoteCommand.MEDIA_PREVIOUS to 88,
            RemoteCommand.MEDIA_NEXT to 87,
            RemoteCommand.MEDIA_REWIND to 89,
            RemoteCommand.MEDIA_FAST_FORWARD to 90,
            RemoteCommand.SPACE to 62,
            RemoteCommand.ENTER to 66,
            RemoteCommand.DEL to 67,
            RemoteCommand.NUM_0 to 7,
            RemoteCommand.NUM_1 to 8,
            RemoteCommand.NUM_2 to 9,
            RemoteCommand.NUM_3 to 10,
            RemoteCommand.NUM_4 to 11,
            RemoteCommand.NUM_5 to 12,
            RemoteCommand.NUM_6 to 13,
            RemoteCommand.NUM_7 to 14,
            RemoteCommand.NUM_8 to 15,
            RemoteCommand.NUM_9 to 16,
        )
        expectedCodes.forEach { (cmd, expectedKey) ->
            assertEquals("Keycode mismatch for $cmd", expectedKey, AndroidTvRemoteCodec.mapKeyCode(cmd))
        }

        // Verify Rewind and Fast Forward emit START_LONG(1) and END_LONG(2)
        listOf(RemoteCommand.MEDIA_REWIND, RemoteCommand.MEDIA_FAST_FORWARD).forEach { cmd ->
            val startBytes = AndroidTvRemoteCodec.encodeKeyInject(cmd, KeyAction.LONG_PRESS_START)
            val endBytes = AndroidTvRemoteCodec.encodeKeyInject(cmd, KeyAction.LONG_PRESS_END)
            val startSub = ProtoWireCodec.parseFields(ProtoWireCodec.parseFields(startBytes).first { it.number == 10 }.bytes)
            val endSub = ProtoWireCodec.parseFields(ProtoWireCodec.parseFields(endBytes).first { it.number == 10 }.bytes)
            assertEquals(cmd.androidKeyCode.toLong(), startSub.first { it.number == 1 }.varint)
            assertEquals(AndroidTvRemoteCodec.DIRECTION_START_LONG.toLong(), startSub.first { it.number == 2 }.varint)
            assertEquals(AndroidTvRemoteCodec.DIRECTION_END_LONG.toLong(), endSub.first { it.number == 2 }.varint)
        }
    }

    @Test
    fun `TouchpadGestureMath classifies swipes, rejects jitter, and scales with sensitivity`() {
        assertNull(TouchpadGestureMath.classifyStep(20f, 15f, sensitivity = 1.0f))
        assertEquals(TouchpadGesture.SWIPE_RIGHT, TouchpadGestureMath.classifyStep(100f, 10f, 1.0f))
        assertEquals(TouchpadGesture.SWIPE_LEFT, TouchpadGestureMath.classifyStep(-100f, 10f, 1.0f))
        assertEquals(TouchpadGesture.SWIPE_DOWN, TouchpadGestureMath.classifyStep(10f, 100f, 1.0f))
        assertEquals(TouchpadGesture.SWIPE_UP, TouchpadGestureMath.classifyStep(10f, -100f, 1.0f))

        // Higher sensitivity lowers threshold so a 50px move triggers
        assertNull(TouchpadGestureMath.classifyStep(50f, 0f, sensitivity = 1.0f))
        assertEquals(TouchpadGesture.SWIPE_RIGHT, TouchpadGestureMath.classifyStep(50f, 0f, sensitivity = 2.0f))

        // Sensitivity clamping protects bounds
        assertEquals(
            TouchpadGestureMath.thresholdForSensitivity(0.5f),
            TouchpadGestureMath.thresholdForSensitivity(0.01f),
            0.001f,
        )
        assertEquals(
            TouchpadGestureMath.thresholdForSensitivity(2.0f),
            TouchpadGestureMath.thresholdForSensitivity(10f),
            0.001f,
        )
    }

    @Test
    fun `IME session syncs, dispatches text, and never logs raw typed text`() = runBlocking {
        establishAtvV2Session()

        fakeAtvV2.emitIme(
            ImeSessionState(
                isActive = true,
                fieldLabel = "Search",
                packageName = "com.netflix.ninja",
                fieldCounter = 4,
            ),
        )
        awaitCondition { manager.imeState.value.isActive && manager.imeState.value.fieldLabel == "Search" }

        val secretInput = "SuperSecretPass123!😀"
        val res = manager.sendImeText(secretInput, replaceAll = true)
        assertTrue(res is CommandResult.Success)
        assertEquals(listOf(secretInput to true), fakeAtvV2.receivedTexts)
        assertTrue(logger.entries.none { it.contains(secretInput) })
        assertTrue(logger.entries.any { it.contains("unicode=true") })
        assertEquals(0, fakeMiLink.connectAttempts.get())
    }

    @Test
    fun `MiLink honestly rejects IME text with UnsupportedText without switching protocols`() = runBlocking {
        val miLinkDevice = miBox.copy(preferredProtocol = ProtocolType.MILINK)
        manager.connect(miLinkDevice, resetBackoff = true, reason = "milink_explicit")
        awaitCondition { manager.snapshot.value.isReadyForCommands }

        val result = manager.sendImeText("hello", replaceAll = true)
        assertTrue("Expected UnsupportedText, got $result", result is CommandResult.UnsupportedText)
        assertEquals(ActiveProtocol.MILINK, manager.snapshot.value.activeTransport)
        assertEquals(0, fakeAtvV2.connectAttempts.get())
    }

    @Test
    fun `Concurrent mixed D-Pad, media, and IME dispatches stay strictly serialized`() = runBlocking {
        establishAtvV2Session()
        fakeAtvV2.writeDelayMs = 15L

        val jobs = listOf(
            async { manager.sendCommand(RemoteCommand.UP, KeyAction.TAP) },
            async { manager.sendCommand(RemoteCommand.MEDIA_REWIND, KeyAction.LONG_PRESS_START) },
            async { manager.sendImeText("Matrix", replaceAll = true) },
            async { manager.sendCommand(RemoteCommand.MEDIA_REWIND, KeyAction.LONG_PRESS_END) },
            async { manager.sendCommand(RemoteCommand.NUM_4, KeyAction.TAP) },
            async { manager.sendCommand(RemoteCommand.ENTER, KeyAction.TAP) },
        )
        val results = jobs.awaitAll()
        assertTrue(results.all { it is CommandResult.Success })
        assertFalse("Concurrent socket write detected!", fakeAtvV2.concurrentWriteDetected)
        assertEquals(5, fakeAtvV2.receivedCommands.size)
        assertEquals(1, fakeAtvV2.receivedTexts.size)
    }

    @Test
    fun `Reconnect during active keyboard session resets IME state and stays sticky on ATV v2`() = runBlocking {
        establishAtvV2Session()
        fakeAtvV2.emitIme(ImeSessionState(isActive = true, fieldLabel = "Query", fieldCounter = 3))
        awaitCondition { manager.imeState.value.isActive }

        fakeAtvV2.simulateDisconnect("socket reset during typing")
        awaitCondition { manager.snapshot.value.controlReadiness != ControlSessionReadiness.READY }

        awaitCondition(timeoutMs = 3500L) {
            manager.snapshot.value.isReadyForCommands && fakeAtvV2.connectAttempts.get() >= 1
        }
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.activeTransport)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertFalse("Stale IME active flag must reset on reconnect", manager.imeState.value.isActive)
    }

    @Test
    fun `Connection loss during media playback marks BROKEN without switching to MiLink`() = runBlocking {
        establishAtvV2Session()
        fakeAtvV2.failNextCommand = true

        val res = manager.sendCommand(RemoteCommand.MEDIA_FAST_FORWARD, KeyAction.TAP)
        assertTrue(res is CommandResult.Error)
        assertEquals(ControlSessionReadiness.BROKEN, manager.snapshot.value.controlReadiness)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.stickyTransport)
    }

    @Test
    fun `Touchpad sensitivity preference persists in DataStore`() = runBlocking {
        prefsStore.setTouchpadSensitivity(1.6f)
        val saved = prefsStore.settingsFlow.first()
        assertEquals(1.6f, saved.touchpadSensitivity, 0.01f)
    }

    private suspend fun awaitCondition(timeoutMs: Long = 2000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(25)
        }
        assertTrue("Condition not met within ${timeoutMs}ms. Snapshot=${manager.snapshot.value}", predicate())
    }

    private class FakeP2TvConnection(
        override val protocol: ActiveProtocol,
    ) : TvConnection {
        private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        override val state: StateFlow<ConnectionState> = _state.asStateFlow()

        private val _imeState = MutableStateFlow(ImeSessionState())
        override val imeState: StateFlow<ImeSessionState> = _imeState.asStateFlow()

        val connectAttempts = AtomicInteger(0)
        val receivedCommands: MutableList<Pair<RemoteCommand, KeyAction>> =
            Collections.synchronizedList(mutableListOf())
        val receivedTexts: MutableList<Pair<String, Boolean>> =
            Collections.synchronizedList(mutableListOf())
        private val inFlightWrites = AtomicInteger(0)

        @Volatile var failConnect = false
        @Volatile var requirePairingOnNextConnect = false
        @Volatile var failNextCommand = false
        @Volatile var sessionReady = false
        @Volatile var writeDelayMs = 0L
        @Volatile var concurrentWriteDetected = false
        private var lastDevice: TvDevice? = null

        override fun isSessionReady(): Boolean = sessionReady && _state.value.isConnected

        fun emitIme(ime: ImeSessionState) {
            _imeState.value = ime
        }

        override suspend fun connect(device: TvDevice): Result<ActiveProtocol> {
            connectAttempts.incrementAndGet()
            lastDevice = device
            if (failConnect) {
                sessionReady = false
                _state.value = ConnectionState.Failed(device, "Refused", protocol)
                return Result.failure(IllegalStateException("Refused"))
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
                latencyMs = 4L,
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
                latencyMs = 4L,
            )
            return Result.success(Unit)
        }

        override suspend fun sendCommand(command: RemoteCommand, action: KeyAction): CommandResult {
            if (!isSessionReady()) return CommandResult.NotConnected("Not ready")
            if (failNextCommand) {
                failNextCommand = false
                sessionReady = false
                _imeState.value = ImeSessionState()
                return CommandResult.Error("Connection lost during command")
            }
            val active = inFlightWrites.incrementAndGet()
            if (active > 1) concurrentWriteDetected = true
            return try {
                if (writeDelayMs > 0) delay(writeDelayMs)
                receivedCommands.add(command to action)
                CommandResult.Success(latencyMs = 3L)
            } finally {
                inFlightWrites.decrementAndGet()
            }
        }

        override suspend fun sendImeText(text: String, replaceAll: Boolean): CommandResult {
            if (protocol == ActiveProtocol.MILINK) {
                return CommandResult.UnsupportedText("MiLink does not support direct text typing.")
            }
            if (!isSessionReady()) return CommandResult.NotConnected("Not ready")
            val active = inFlightWrites.incrementAndGet()
            if (active > 1) concurrentWriteDetected = true
            return try {
                if (writeDelayMs > 0) delay(writeDelayMs)
                receivedTexts.add(text to replaceAll)
                CommandResult.Success(latencyMs = 5L)
            } finally {
                inFlightWrites.decrementAndGet()
            }
        }

        override suspend fun ping(): Result<Long> =
            if (isSessionReady()) Result.success(3L) else Result.failure(IllegalStateException("Closed"))

        override suspend fun disconnect() {
            sessionReady = false
            _imeState.value = ImeSessionState()
            _state.value = ConnectionState.Disconnected
        }

        fun simulateDisconnect(reason: String) {
            sessionReady = false
            _imeState.value = ImeSessionState()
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
