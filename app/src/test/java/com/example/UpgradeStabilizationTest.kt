package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.network.WakeOnLan
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.data.security.ClientCertificateStore
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvDevice
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.util.Collections

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpgradeStabilizationTest {

    private lateinit var context: Context
    private lateinit var prefsStore: JaasPreferencesStore
    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var fakeMiLink: StubTvConnection
    private lateinit var fakeAtvV2: StubTvConnection
    private lateinit var logger: NoOpLogger
    private lateinit var manager: TvConnectionManager

    private val tv = TvDevice(
        id = "tv_192.168.1.6",
        name = "Mi Box 4K",
        host = "192.168.1.6",
        model = "MIBOX4",
        preferredProtocol = ProtocolType.ANDROID_TV_REMOTE_V2,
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
        fakeMiLink = StubTvConnection(ActiveProtocol.MILINK)
        fakeAtvV2 = StubTvConnection(ActiveProtocol.ANDROID_TV_REMOTE_V2)
        logger = NoOpLogger()
        manager = TvConnectionManager(
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtvV2,
            networkMonitor = networkMonitor,
            preferencesStore = prefsStore,
            logger = logger,
        )
    }

    @Test
    fun `MILINK_COOLDOWN_MS is 30 seconds`() {
        assertEquals(30_000L, TvConnectionManager.MILINK_COOLDOWN_MS)
    }

    @Test
    fun `AndroidTvRemoteConnection submitPairingCode fails gracefully without null crash`() = runBlocking {
        val certStore = ClientCertificateStore(context)
        val conn = AndroidTvRemoteConnection(certStore, NoOpLogger())

        val invalidResult = conn.submitPairingCode("ZZ")
        assertTrue(invalidResult.isFailure)
        assertNotNull(invalidResult.exceptionOrNull()?.message)

        val noSessionResult = conn.submitPairingCode("A1B2C3")
        assertTrue(noSessionResult.isFailure)
        assertNotNull(noSessionResult.exceptionOrNull()?.message)
    }

    @Test
    fun `WakeOnLan parses MAC formats and builds valid 102-byte magic packet`() {
        val colon = WakeOnLan.parseMacBytes("AA:BB:CC:DD:EE:FF")
        val dash = WakeOnLan.parseMacBytes("aa-bb-cc-dd-ee-ff")
        assertNotNull(colon)
        assertArrayEquals(colon, dash)
        assertNull(WakeOnLan.parseMacBytes(null))
        assertNull(WakeOnLan.parseMacBytes("not-a-mac"))
        assertNull(WakeOnLan.parseMacBytes("AA:BB:CC:DD"))

        val packet = WakeOnLan.buildMagicPacket("AA:BB:CC:DD:EE:FF")
        assertNotNull(packet)
        assertEquals(102, packet!!.size)
        for (i in 0 until 6) {
            assertEquals(0xFF.toByte(), packet[i])
        }
        for (rep in 0 until 16) {
            val offset = 6 + rep * 6
            assertArrayEquals(colon, packet.copyOfRange(offset, offset + 6))
        }
        assertNull(WakeOnLan.buildMagicPacket(null))
    }

    @Test
    fun `TvDevice persistence in JaasPreferencesStore`() = runBlocking {
        prefsStore.upsertDevice(tv, select = true)
        val saved = prefsStore.devicesFlow.first().first { it.id == tv.id }
        assertEquals(tv.id, saved.id)
    }

    private class StubTvConnection(override val protocol: ActiveProtocol) : TvConnection {
        private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        override val state: StateFlow<ConnectionState> = _state.asStateFlow()

        override fun isSessionReady(): Boolean = _state.value is ConnectionState.Connected

        override suspend fun connect(device: TvDevice): Result<ActiveProtocol> {
            _state.value = ConnectionState.Connected(
                device = device,
                protocol = protocol,
                verifiedAtMs = System.currentTimeMillis(),
                latencyMs = 8L,
            )
            return Result.success(protocol)
        }

        override suspend fun sendCommand(command: RemoteCommand, action: KeyAction): CommandResult =
            CommandResult.Success(latencyMs = 4L)

        override suspend fun ping(): Result<Long> = Result.success(5L)

        override suspend fun disconnect() {
            _state.value = ConnectionState.Disconnected
        }
    }

    private class NoOpLogger : RemoteLogger {
        override fun d(tag: String, message: String) {}
        override fun w(tag: String, message: String) {}
        override fun e(tag: String, message: String, throwable: Throwable?) {}
    }
}
