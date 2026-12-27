package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.companion.CompanionProtocolCodec
import com.example.jaasremote.data.db.AppShortcutEntity
import com.example.jaasremote.data.db.CustomButtonEntity
import com.example.jaasremote.data.db.JaasDatabase
import com.example.jaasremote.data.db.RemoteProfileEntity
import com.example.jaasremote.data.db.TvAppCacheEntity
import com.example.jaasremote.data.db.WidgetConfigEntity
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.domain.connection.BluetoothCapabilityInspector
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ControlSessionReadiness
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.widget.JaasWidgetHelper
import com.example.jaasremote.widget.MiniRemoteWidgetProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.net.InetAddress
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P5FinalHardeningAndQaTest {

    private lateinit var context: Context
    private lateinit var cm: ConnectivityManager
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
        cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        setWifiOnline(true)
        prefsStore = JaasPreferencesStore(context)
        networkMonitor = NetworkMonitor(context)
        fakeMiLink = FakeTvConnection(ActiveProtocol.MILINK)
        fakeAtvV2 = FakeTvConnection(ActiveProtocol.ANDROID_TV_REMOTE_V2)
        logger = RecordingLogger()
        manager = TvConnectionManager(
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtvV2,
            networkMonitor = networkMonitor,
            preferencesStore = prefsStore,
            logger = logger,
        )
    }

    private fun setWifiOnline(online: Boolean) {
        val activeNetwork = cm.activeNetwork ?: return
        val caps = ShadowNetworkCapabilities.newInstance()
        if (online) {
            shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        }
        shadowOf(cm).setNetworkCapabilities(activeNetwork, caps)
        shadowOf(cm).networkCallbacks.forEach { cb ->
            if (online) {
                cb.onAvailable(activeNetwork)
                cb.onCapabilitiesChanged(activeNetwork, caps)
            } else {
                cb.onCapabilitiesChanged(activeNetwork, caps)
                cb.onLost(activeNetwork)
            }
        }
    }

    private suspend fun awaitCondition(timeoutMs: Long = 2500L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(20)
        }
        assertTrue("Condition not met within ${timeoutMs}ms. Snapshot=${manager.snapshot.value}", predicate())
    }

    private suspend fun establishHealthyAtvV2Session() {
        fakeMiLink.failConnect = true
        fakeAtvV2.requirePairingOnNextConnect = true

        manager.connect(miBox, resetBackoff = true, reason = "p5_setup")
        awaitCondition { manager.connectionState.value is ConnectionState.PairingRequired }

        val pairResult = manager.submitPairingCode("1234AB")
        assertTrue(pairResult.isSuccess)
        awaitCondition { manager.snapshot.value.isReadyForCommands }

        fakeMiLink.connectAttempts.set(0)
        fakeAtvV2.connectAttempts.set(0)
    }

    // 1. Bluetooth capability detection & runtime OEM verification for MIBOX4
    @Test
    fun `bluetooth inspector checks runtime OEM HID support and handles legacy API and missing hardware`() {
        val noHardware = BluetoothCapabilityInspector(
            apiLevelProvider = { 34 },
            bluetoothFeatureProvider = { false },
        ).assess("MIBOX4")
        assertFalse(noHardware.isSupportedForTarget)
        assertFalse(noHardware.phoneHasBluetoothHardware)
        assertEquals("Unavailable on this phone", noHardware.statusLabel)

        val api26 = BluetoothCapabilityInspector(
            apiLevelProvider = { 26 },
            bluetoothFeatureProvider = { true },
        ).assess("MIBOX4")
        assertFalse(api26.isSupportedForTarget)
        assertFalse(api26.phoneSupportsHidDeviceApi)
        assertEquals("Requires Android 9+ (API 28)", api26.statusLabel)

        val modernPhone = BluetoothCapabilityInspector(
            apiLevelProvider = { 35 },
            bluetoothFeatureProvider = { true },
        )
        assertTrue(modernPhone.isBluetoothSupported())

        val oemUnsupported = modernPhone.assess("MIBOX4", oemHidSupported = false)
        assertFalse(oemUnsupported.isSupportedForTarget)
        assertEquals("OEM HID unsupported", oemUnsupported.statusLabel)

        val oemVerified = modernPhone.assess("MIBOX4", oemHidSupported = true)
        assertTrue(oemVerified.isSupportedForTarget)
        assertTrue(oemVerified.phoneHasBluetoothHardware)
        assertTrue(oemVerified.phoneSupportsHidDeviceApi)
        assertTrue(oemVerified.targetSupportsThirdPartyHidRemote)
        assertEquals("HID ready", oemVerified.statusLabel)
    }

    // 2. Least-privilege API-aware Bluetooth HID permissions declared in app manifest
    @Test
    fun `manifest declares least-privilege bluetooth HID permissions and keeps backup and cleartext disabled`() {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val perms = pkgInfo.requestedPermissions.orEmpty().toSet()
        assertTrue(perms.contains("android.permission.BLUETOOTH_CONNECT"))
        assertTrue(perms.contains("android.permission.BLUETOOTH_ADVERTISE"))
        assertFalse("BLUETOOTH_SCAN must not be requested", perms.contains("android.permission.BLUETOOTH_SCAN"))
        assertFalse("Location must not be requested", perms.any { it.contains("LOCATION") })

        val appInfo = context.applicationInfo
        assertEquals(
            "android:allowBackup must be false",
            0,
            appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP,
        )
        assertEquals(
            "android:usesCleartextTraffic must be false",
            0,
            appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC,
        )
    }

    // 3. Transport priority, sticky ATV v2 preservation, and MiLink cooldown
    @Test
    fun `sticky ATV v2 stays pinned and MiLink cooldown skips redundant probes`() = runBlocking {
        establishHealthyAtvV2Session()
        val order = manager.buildProtocolOrder(miBox)
        assertEquals(listOf(fakeAtvV2), order)
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.stickyTransport)

        manager.connect(miBox, resetBackoff = true, reason = "redundant_check")
        delay(80)
        assertEquals(0, fakeMiLink.connectAttempts.get())
        assertEquals(0, fakeAtvV2.connectAttempts.get())
    }

    // 4. Wi-Fi disconnect tears down active session; Wi-Fi restore triggers reconnect
    @Test
    fun `wifi drop tears down session and wifi restore reconnects via sticky ATV v2`() = runBlocking {
        establishHealthyAtvV2Session()
        assertTrue(manager.snapshot.value.isReadyForCommands)

        setWifiOnline(false)
        awaitCondition {
            !manager.snapshot.value.isReadyForCommands &&
                manager.snapshot.value.controlReadiness == ControlSessionReadiness.BROKEN
        }
        assertTrue(fakeAtvV2.disconnectCount.get() >= 1)

        // Restore Wi-Fi and verify automatic reconnect prefers sticky ATV v2 without probing MiLink
        setWifiOnline(true)
        awaitCondition(timeoutMs = 3000L) {
            manager.snapshot.value.isReadyForCommands && fakeAtvV2.connectAttempts.get() >= 1
        }
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.activeTransport)
        assertEquals(0, fakeMiLink.connectAttempts.get())
    }

    // 5. Stale session callbacks from superseded adapter are ignored
    @Test
    fun `stale adapter failure emission after switching session does not clobber active session`() = runBlocking {
        fakeMiLink.failConnect = false
        val miLinkOnly = miBox.copy(preferredProtocol = ProtocolType.MILINK)
        manager.connect(miLinkOnly, resetBackoff = true, reason = "initial_milink")
        awaitCondition {
            manager.snapshot.value.isReadyForCommands &&
                manager.snapshot.value.activeTransport == ActiveProtocol.MILINK
        }

        // Explicitly switch to ATV v2
        val atvOnly = miBox.copy(preferredProtocol = ProtocolType.ANDROID_TV_REMOTE_V2)
        manager.connect(atvOnly, resetBackoff = true, reason = "user_switch", explicitProtocolSwitch = true)
        awaitCondition {
            manager.snapshot.value.isReadyForCommands &&
                manager.snapshot.value.activeTransport == ActiveProtocol.ANDROID_TV_REMOTE_V2
        }

        // Old MiLink emits a late failure — active ATV v2 session must remain healthy
        fakeMiLink.simulateDisconnect("late stale socket error")
        delay(100)
        assertTrue(manager.snapshot.value.isReadyForCommands)
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, manager.snapshot.value.activeTransport)
        assertEquals(ControlSessionReadiness.READY, manager.snapshot.value.controlReadiness)
    }

    // 6. Session cancellation: manual disconnect prevents racing connect() from committing
    @Test
    fun `manual disconnect cancels in-flight connect and discards late adapter success`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        fakeAtvV2.connectGate = gate
        val atvOnly = miBox.copy(preferredProtocol = ProtocolType.ANDROID_TV_REMOTE_V2)

        manager.connect(atvOnly, resetBackoff = true, reason = "slow_connect")
        awaitCondition { fakeAtvV2.connectAttempts.get() == 1 }

        manager.disconnect(manual = true)
        gate.complete(Unit)
        awaitCondition { fakeAtvV2.disconnectCount.get() >= 1 }

        assertFalse(manager.snapshot.value.isReadyForCommands)
        assertEquals(ConnectionState.Disconnected, manager.connectionState.value)
        assertTrue(fakeAtvV2.disconnectCount.get() >= 1)
    }

    // 7. Concurrent rapid button taps remain strictly serialized
    @Test
    fun `rapid concurrent commands serialize cleanly without socket write interleaving`() = runBlocking {
        establishHealthyAtvV2Session()
        fakeAtvV2.commandDelayMs = 10L

        val burst = listOf(
            RemoteCommand.UP, RemoteCommand.UP, RemoteCommand.RIGHT, RemoteCommand.OK,
            RemoteCommand.VOLUME_UP, RemoteCommand.VOLUME_DOWN, RemoteCommand.MUTE,
            RemoteCommand.PLAY_PAUSE, RemoteCommand.MEDIA_NEXT, RemoteCommand.BACK,
        )
        val results = burst.map { cmd -> async { manager.sendCommand(cmd, KeyAction.TAP) } }.awaitAll()
        assertTrue(results.all { it is CommandResult.Success })
        assertFalse("Concurrent writes detected!", fakeAtvV2.concurrentWriteDetected)
        assertEquals(burst.size, fakeAtvV2.receivedCommands.size)
        assertEquals(0, fakeMiLink.connectAttempts.get())
    }

    // 8. P5.4 command keycodes verification (Nav, Vol/Power, Media, Keyboard)
    @Test
    fun `all core P5_4 remote commands map to standard Android TV keycodes`() {
        val expectedKeycodes = mapOf(
            RemoteCommand.UP to 19,
            RemoteCommand.DOWN to 20,
            RemoteCommand.LEFT to 21,
            RemoteCommand.RIGHT to 22,
            RemoteCommand.OK to 23,
            RemoteCommand.BACK to 4,
            RemoteCommand.HOME to 3,
            RemoteCommand.MENU to 82,
            RemoteCommand.VOLUME_UP to 24,
            RemoteCommand.VOLUME_DOWN to 25,
            RemoteCommand.MUTE to 164,
            RemoteCommand.POWER to 26,
            RemoteCommand.PLAY_PAUSE to 85,
            RemoteCommand.MEDIA_STOP to 86,
            RemoteCommand.MEDIA_PREVIOUS to 88,
            RemoteCommand.MEDIA_NEXT to 87,
            RemoteCommand.MEDIA_REWIND to 89,
            RemoteCommand.MEDIA_FAST_FORWARD to 90,
            RemoteCommand.ENTER to 66,
            RemoteCommand.DEL to 67,
            RemoteCommand.SPACE to 62,
        )
        expectedKeycodes.forEach { (cmd, keycode) ->
            assertEquals("Unexpected keycode for $cmd", keycode, cmd.androidKeyCode)
        }
    }

    // 9. Security regression: LAN-only IP enforcement & strict package validation
    @Test
    fun `companion protocol codec enforces local-network addresses and strict package names`() {
        assertTrue(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("192.168.1.50")))
        assertTrue(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("10.0.0.2")))
        assertTrue(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("172.16.5.4")))
        assertTrue(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("127.0.0.1")))
        assertTrue(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("169.254.1.5")))

        assertFalse(CompanionProtocolCodec.isLocalNetworkAddress(null))
        assertFalse(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("8.8.8.8")))
        assertFalse(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("1.1.1.1")))
        assertFalse(CompanionProtocolCodec.isLocalNetworkAddress(InetAddress.getByName("203.0.113.10")))

        assertTrue(CompanionProtocolCodec.isValidPackageName("com.netflix.ninja"))
        assertTrue(CompanionProtocolCodec.isValidPackageName("com.google.android.youtube.tv"))
        assertFalse(CompanionProtocolCodec.isValidPackageName(""))
        assertFalse(CompanionProtocolCodec.isValidPackageName("../etc/passwd"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.bad/pkg"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.bad\\pkg"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.bad;rm -rf /"))
    }

    // 10. Widget broadcast guard rejects missing or inactive widget IDs safely
    @Test
    fun `widget provider ignores command and launch broadcasts without an active widget ID`() {
        val provider = MiniRemoteWidgetProvider()
        val missingIdIntent = Intent(JaasWidgetHelper.ACTION_SEND_COMMAND).apply {
            putExtra(JaasWidgetHelper.EXTRA_COMMAND_NAME, RemoteCommand.POWER.name)
        }
        val inactiveIdIntent = Intent(JaasWidgetHelper.ACTION_LAUNCH_APP).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 99999)
            putExtra(JaasWidgetHelper.EXTRA_APP_PACKAGE, "com.netflix.ninja")
        }
        // Must return cleanly without attempting Hilt/command execution or throwing.
        provider.onReceive(context, missingIdIntent)
        provider.onReceive(context, inactiveIdIntent)
    }

    // 11. Room v2 preserves P3 app cache + shortcuts alongside P4 profiles, buttons, and widgets
    @Test
    fun `room v2 database preserves P3 and P4 user data together cleanly`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, JaasDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val appDao = db.appShortcutDao()
            val customDao = db.customizationDao()

            appDao.upsertCachedApps(
                listOf(
                    TvAppCacheEntity(
                        tvDeviceId = miBox.id,
                        packageName = "com.netflix.ninja",
                        appName = "Netflix",
                        launchActivity = "com.netflix.ninja.MainActivity",
                        category = "Streaming",
                        isSystemApp = false,
                        isInstalled = true,
                        installedAtMs = 1000L,
                        updatedAtMs = 2000L,
                        iconVersion = 1,
                        lastSyncedAtMs = 3000L,
                        localIconPath = null,
                    ),
                ),
            )
            appDao.upsertShortcut(
                AppShortcutEntity(
                    tvDeviceId = miBox.id,
                    packageName = "com.netflix.ninja",
                    isFavorite = true,
                    displayOrder = 0,
                    customLabel = "Netflix 4K",
                ),
            )
            customDao.upsertProfile(
                RemoteProfileEntity(
                    id = "movie_night",
                    name = "Movie Night",
                    isDefault = true,
                    isBuiltIn = false,
                    uiStyle = "LIQUID_GLASS",
                    layoutPreset = "MEDIA",
                    hiddenButtonsCsv = "",
                    dpadEnabled = true,
                    navRowEnabled = true,
                    audioRowEnabled = true,
                    buttonSizeScale = 1.0f,
                    buttonSpacingDp = 12,
                    cornerRadiusDp = 18,
                    buttonTransparency = 0.85f,
                    glassBlurDp = 24,
                    glowIntensity = 0.6f,
                    backgroundStyle = "DARK_AMBIENT",
                    accentColorHex = "#22D3EE",
                    iconSizeScale = 1.0f,
                    showLabels = true,
                    dpadScale = 1.0f,
                    slotOrderCsv = "dpad,nav,audio",
                    updatedAtMs = 4000L,
                ),
            )
            customDao.upsertCustomButton(
                CustomButtonEntity(
                    id = "btn_netflix",
                    profileId = "movie_night",
                    name = "Netflix",
                    label = "NFX",
                    icon = "Tv",
                    colorHex = "#E50914",
                    sizeScale = 1.0f,
                    shape = "ROUNDED",
                    positionOrder = 0,
                    tapAction = "LAUNCH_APP",
                    tapAppPackage = "com.netflix.ninja",
                    longPressAction = "NONE",
                    longPressAppPackage = null,
                ),
            )
            customDao.upsertWidgetConfig(
                WidgetConfigEntity(
                    appWidgetId = 42,
                    widgetType = "MINI_REMOTE",
                    appearance = "GLASS",
                    accentColorHex = "#22D3EE",
                    selectedButtonsCsv = "UP,DOWN,OK",
                    selectedAppPackagesCsv = "com.netflix.ninja",
                    updatedAtMs = 5000L,
                ),
            )

            assertEquals(1, appDao.getCachedAppsOnce(miBox.id).size)
            assertEquals("Netflix 4K", appDao.getShortcut(miBox.id, "com.netflix.ninja")?.customLabel)
            assertNotNull(customDao.getProfileById("movie_night"))
            assertEquals(1, customDao.getCustomButtonsOnce("movie_night").size)
            assertEquals("GLASS", customDao.getWidgetConfig(42)?.appearance)
            assertEquals(1, appDao.observeCachedApps(miBox.id).first().size)
        } finally {
            db.close()
        }
    }

    private class FakeTvConnection(
        override val protocol: ActiveProtocol,
    ) : TvConnection {
        private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        override val state: StateFlow<ConnectionState> = _state.asStateFlow()

        val connectAttempts = AtomicInteger(0)
        val disconnectCount = AtomicInteger(0)
        val receivedCommands: MutableList<Pair<RemoteCommand, KeyAction>> =
            Collections.synchronizedList(mutableListOf())
        private val inFlightWrites = AtomicInteger(0)

        @Volatile var failConnect = false
        @Volatile var requirePairingOnNextConnect = false
        @Volatile var sessionReady = false
        @Volatile var commandDelayMs = 0L
        @Volatile var concurrentWriteDetected = false
        @Volatile var connectGate: CompletableDeferred<Unit>? = null
        private var lastDevice: TvDevice? = null

        override fun isSessionReady(): Boolean = sessionReady && _state.value.isConnected

        override suspend fun connect(device: TvDevice): Result<ActiveProtocol> {
            connectAttempts.incrementAndGet()
            lastDevice = device
            connectGate?.let { gate -> withContext(NonCancellable) { gate.await() } }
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
            disconnectCount.incrementAndGet()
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
