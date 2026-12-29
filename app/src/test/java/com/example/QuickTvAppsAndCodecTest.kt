package com.example

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.companion.AppIconCache
import com.example.jaasremote.data.companion.CompanionClient
import com.example.jaasremote.data.companion.CompanionCredentialStore
import com.example.jaasremote.data.companion.CompanionDiscoveryManager
import com.example.jaasremote.data.db.AppShortcutDao
import com.example.jaasremote.data.db.AppShortcutEntity
import com.example.jaasremote.data.db.TvAppCacheEntity
import com.example.jaasremote.data.discovery.TvDiscoveryManager
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteCodec
import com.example.jaasremote.data.protocol.androidtv.ProtoWireCodec
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidReports
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.QuickAppShortcutsPrefs
import com.example.jaasremote.domain.model.QuickAppsStripConfig
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.widget.WidgetShortcutItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuickTvAppsAndCodecTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QuickAppShortcutsPrefs.resetDefaults(context)
    }

    @Test
    fun appSettings_defaultsToBluetoothTransport() {
        assertEquals(RemoteTransport.BLUETOOTH, AppSettings().preferredTransport)
    }

    @Test
    fun encodeAppLinkLaunch_encodesField90AndUtf8Uri() {
        val uri = "https://www.youtube.com/tv"
        val encoded = AndroidTvRemoteCodec.encodeAppLinkLaunch(uri)
        val topFields = ProtoWireCodec.parseFields(encoded)
        assertEquals(1, topFields.size)
        assertEquals(90, topFields.first().number)
        val subFields = ProtoWireCodec.parseFields(topFields.first().bytes)
        assertEquals(1, subFields.first().number)
        assertEquals(uri, subFields.first().bytes.toString(Charsets.UTF_8))
    }

    @Test
    fun quickTvAppShortcut_resolvesDefaultsHotstarVariantReorderAndHide() {
        val jioHotstar = TvAppItem(
            tvDeviceId = "tv1",
            packageName = "com.jio.hotstar.tv",
            appName = "JioHotstar",
            launchActivity = "com.jio.hotstar.tv.MainActivity",
            category = "Video",
            isSystemApp = false,
            isInstalled = true,
        )
        val defaults = QuickTvAppShortcut.resolveStripShortcuts(
            config = QuickAppsStripConfig(),
            installedApps = listOf(jioHotstar),
        )
        assertEquals(5, defaults.size)
        assertEquals(QuickTvAppShortcut.YOUTUBE.packageName, defaults[0].packageName)
        assertEquals(QuickTvAppShortcut.NETFLIX.packageName, defaults[1].packageName)
        assertEquals(QuickTvAppShortcut.PRIME_VIDEO.packageName, defaults[2].packageName)
        assertEquals("com.jio.hotstar.tv", defaults[3].packageName)
        assertEquals("JioHotstar", defaults[3].label)
        assertEquals(QuickTvAppShortcut.TV_SETTINGS.packageName, defaults[4].packageName)

        val custom = QuickAppsStripConfig(
            pinnedPackages = listOf(
                QuickTvAppShortcut.TV_SETTINGS.packageName,
                QuickTvAppShortcut.NETFLIX.packageName,
            ),
            hiddenPackages = setOf(QuickTvAppShortcut.YOUTUBE.packageName),
        )
        val resolvedCustom = QuickTvAppShortcut.resolveStripShortcuts(custom, listOf(jioHotstar))
        assertEquals(
            listOf(QuickTvAppShortcut.TV_SETTINGS.packageName, QuickTvAppShortcut.NETFLIX.packageName),
            resolvedCustom.map { it.packageName },
        )
    }

    @Test
    fun quickAppShortcutsPrefs_savesLoadsAndResets() {
        val cfg = QuickAppsStripConfig(
            pinnedPackages = listOf("com.netflix.ninja", "com.android.tv.settings"),
            hiddenPackages = setOf("com.amazon.amazonvideo.livingroom"),
        )
        QuickAppShortcutsPrefs.save(context, cfg)
        val loaded = QuickAppShortcutsPrefs.load(context)
        assertEquals(cfg.pinnedPackages, loaded.pinnedPackages)
        assertEquals(cfg.hiddenPackages, loaded.hiddenPackages)

        QuickAppShortcutsPrefs.resetDefaults(context)
        val afterReset = QuickAppShortcutsPrefs.load(context)
        assertTrue(afterReset.pinnedPackages.isEmpty())
        assertTrue(afterReset.hiddenPackages.isEmpty())
    }

    @Test
    fun widgetShortcutCatalog_resolvesAllQuickTvAppPresetsWithoutCompanionSync() {
        assertEquals(6, WidgetShortcutItem.QUICK_APP_SHORTCUTS.size)
        WidgetShortcutItem.QUICK_APP_SHORTCUTS.forEach { preset ->
            val resolved = WidgetShortcutItem.resolve(preset.token)
            assertNotNull("Expected preset ${preset.label} to resolve offline", resolved)
        }
    }

    @Test
    fun settingsCommand_mapsToAndroidKeycodeSettings176_onAtvV2_andNullOnBluetoothHid() {
        assertEquals(KeyEvent.KEYCODE_SETTINGS, RemoteCommand.SETTINGS.androidKeyCode)
        assertEquals(176, AndroidTvRemoteCodec.mapKeyCode(RemoteCommand.SETTINGS))

        val encoded = AndroidTvRemoteCodec.encodeKeyInject(RemoteCommand.SETTINGS, KeyAction.TAP)
        val topFields = ProtoWireCodec.parseFields(encoded)
        assertEquals(10, topFields.first().number)
        val inner = ProtoWireCodec.parseFields(topFields.first().bytes)
        assertEquals(176L, inner.first { it.number == 1 }.varint)
        assertEquals(AndroidTvRemoteCodec.DIRECTION_SHORT.toLong(), inner.first { it.number == 2 }.varint)

        assertNull(BluetoothHidReports.encodeCommandPress(RemoteCommand.SETTINGS))
    }

    @Test
    fun launchQuickApp_tvSettings_sendsAtvV2KeycodeSettings176_insteadOfDeepLink() = runBlocking {
        // Mark Wi-Fi active in Robolectric so TvConnectionManager permits connecting
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        cm.activeNetwork?.let { network ->
            val caps = ShadowNetworkCapabilities.newInstance()
            shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            shadowOf(cm).setNetworkCapabilities(network, caps)
        }

        val logger = object : RemoteLogger {
            override fun d(tag: String, message: String) {}
            override fun w(tag: String, message: String) {}
            override fun e(tag: String, message: String, throwable: Throwable?) {}
        }
        val fakeAtv = FakeAtvV2Connection()
        val fakeMiLink = FakeAtvV2Connection(ActiveProtocol.MILINK, failConnect = true)
        val connectionManager = TvConnectionManager(
            networkMonitor = NetworkMonitor(context),
            discoveryManager = TvDiscoveryManager(context),
            preferencesStore = JaasPreferencesStore(context),
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtv,
            logger = logger,
        )
        val miBox = TvDevice(
            id = "tv_mibox",
            name = "Xiaomi Mi Box 4K",
            host = "192.168.1.50",
            model = "MIBOX4",
            preferredProtocol = ProtocolType.ANDROID_TV_REMOTE_V2,
        )
        connectionManager.connect(miBox)
        val deadline = System.currentTimeMillis() + 3_000L
        while (!connectionManager.snapshot.value.isReadyForCommands && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(20L)
        }
        assertTrue("Expected fake ATV v2 connection to be connected", connectionManager.connectionState.value.isConnected)
        assertEquals(ActiveProtocol.ANDROID_TV_REMOTE_V2, connectionManager.activeProtocol.value)

        val repo = TvAppLibraryRepository(
            dao = NoOpAppShortcutDao(),
            credentialStore = CompanionCredentialStore(context),
            companionClient = CompanionClient(logger),
            discoveryManager = CompanionDiscoveryManager(context),
            iconCache = AppIconCache(context),
        )

        // TV Settings with no paired Companion must send KEYCODE_SETTINGS (176), NEVER android-app://com.android.tv.settings
        val settingsRes = repo.launchQuickApp(
            tvDeviceId = null,
            packageName = QuickTvAppShortcut.TV_SETTINGS.packageName,
            label = "TV Settings",
            deepLinkUri = "android-app://com.android.tv.settings",
            connectionManager = connectionManager,
        )
        assertTrue("Expected TV Settings launch via ATV v2 KEYCODE_SETTINGS to succeed", settingsRes.isSuccess)
        assertEquals(listOf(RemoteCommand.SETTINGS to KeyAction.TAP), fakeAtv.sentCommands)
        assertTrue("Must NOT send android-app://com.android.tv.settings deep link", fakeAtv.sentAppLinks.isEmpty())

        // Regular apps (YouTube) must still use ATV v2 deep-link launch
        val ytRes = repo.launchQuickApp(
            tvDeviceId = null,
            packageName = QuickTvAppShortcut.YOUTUBE.packageName,
            label = "YouTube",
            deepLinkUri = QuickTvAppShortcut.YOUTUBE.deepLinkUri,
            connectionManager = connectionManager,
        )
        assertTrue(ytRes.isSuccess)
        assertEquals(listOf("https://www.youtube.com/tv"), fakeAtv.sentAppLinks)
        assertEquals(1, fakeAtv.sentCommands.size)
    }

    @Test
    fun launchQuickApp_tvSettings_whenWifiConnectedAndLaunchFails_neverShowsConnectWifiMessage() = runBlocking {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        cm.activeNetwork?.let { network ->
            val caps = ShadowNetworkCapabilities.newInstance()
            shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            shadowOf(cm).setNetworkCapabilities(network, caps)
        }
        val logger = object : RemoteLogger {
            override fun d(tag: String, message: String) {}
            override fun w(tag: String, message: String) {}
            override fun e(tag: String, message: String, throwable: Throwable?) {}
        }
        val fakeAtv = FakeAtvV2Connection().apply {
            nextCommandResult = CommandResult.Error("Key rejected by TV")
        }
        val fakeMiLink = FakeAtvV2Connection(ActiveProtocol.MILINK, failConnect = true)
        val connectionManager = TvConnectionManager(
            networkMonitor = NetworkMonitor(context),
            discoveryManager = TvDiscoveryManager(context),
            preferencesStore = JaasPreferencesStore(context),
            miLinkConnection = fakeMiLink,
            androidTvRemoteConnection = fakeAtv,
            logger = logger,
        )
        val miBox = TvDevice(
            id = "tv_mibox_err",
            name = "Xiaomi Mi Box 4K",
            host = "192.168.1.50",
            model = "MIBOX4",
            preferredProtocol = ProtocolType.ANDROID_TV_REMOTE_V2,
        )
        connectionManager.connect(miBox)
        val deadline = System.currentTimeMillis() + 3_000L
        while (!connectionManager.snapshot.value.isReadyForCommands && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(20L)
        }
        assertTrue(connectionManager.connectionState.value.isConnected)

        val repo = TvAppLibraryRepository(
            dao = NoOpAppShortcutDao(),
            credentialStore = CompanionCredentialStore(context),
            companionClient = CompanionClient(logger),
            discoveryManager = CompanionDiscoveryManager(context),
            iconCache = AppIconCache(context),
        )
        val res = repo.launchQuickApp(
            tvDeviceId = null,
            packageName = QuickTvAppShortcut.TV_SETTINGS.packageName,
            label = "TV Settings",
            connectionManager = connectionManager,
        )
        assertTrue(res.isFailure)
        val msg = res.exceptionOrNull()?.message.orEmpty()
        assertTrue("Must NEVER show Connect Wi-Fi hint while connected, got: $msg", msg != QuickTvAppShortcut.MSG_CONNECT_WIFI_TO_LAUNCH)
        assertTrue("Expected real failure reason in message, got: $msg", msg.contains("Key rejected by TV"))
    }

    private class FakeAtvV2Connection(
        override val protocol: ActiveProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
        private val failConnect: Boolean = false,
    ) : TvConnection {
        private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        override val state: StateFlow<ConnectionState> = _state.asStateFlow()
        val sentCommands = mutableListOf<Pair<RemoteCommand, KeyAction>>()
        val sentAppLinks = mutableListOf<String>()
        var nextCommandResult: CommandResult = CommandResult.Success(3L)
        private var ready = false

        override fun isSessionReady(): Boolean = ready && _state.value.isConnected

        override suspend fun connect(device: TvDevice): Result<ActiveProtocol> {
            if (failConnect) {
                return Result.failure(IllegalStateException("Unavailable"))
            }
            ready = true
            _state.value = ConnectionState.Connected(device, protocol, System.currentTimeMillis(), 3L)
            return Result.success(protocol)
        }

        override suspend fun sendCommand(command: RemoteCommand, action: KeyAction): CommandResult {
            sentCommands.add(command to action)
            return nextCommandResult
        }

        override suspend fun sendAppLink(appLink: String): CommandResult {
            sentAppLinks.add(appLink)
            return CommandResult.Success(3L)
        }

        override suspend fun ping(): Result<Long> = Result.success(3L)
        override suspend fun disconnect() {
            ready = false
            _state.value = ConnectionState.Disconnected
        }
    }

    private class NoOpAppShortcutDao : AppShortcutDao {
        override fun observeCachedApps(tvDeviceId: String): Flow<List<TvAppCacheEntity>> = flowOf(emptyList())
        override suspend fun getCachedAppsOnce(tvDeviceId: String): List<TvAppCacheEntity> = emptyList()
        override suspend fun upsertCachedApps(apps: List<TvAppCacheEntity>) {}
        override suspend fun markAppsUninstalled(tvDeviceId: String, packageNames: List<String>, syncedAtMs: Long) {}
        override suspend fun updateIconPath(tvDeviceId: String, packageName: String, iconPath: String) {}
        override fun observeShortcuts(tvDeviceId: String): Flow<List<AppShortcutEntity>> = flowOf(emptyList())
        override suspend fun getShortcut(tvDeviceId: String, packageName: String): AppShortcutEntity? = null
        override suspend fun getMaxFavoriteOrder(tvDeviceId: String): Int = -1
        override suspend fun upsertShortcut(shortcut: AppShortcutEntity) {}
        override suspend fun updateShortcutOrder(tvDeviceId: String, packageName: String, order: Int) {}
        override suspend fun deleteShortcut(tvDeviceId: String, packageName: String) {}
        override suspend fun clearCacheForDevice(tvDeviceId: String) {}
    }
}
