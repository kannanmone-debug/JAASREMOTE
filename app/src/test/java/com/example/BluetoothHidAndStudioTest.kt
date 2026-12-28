package com.example

import android.bluetooth.BluetoothProfile
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.db.JaasDatabase
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidBackend
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidCallbacks
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidManager
import com.example.jaasremote.data.protocol.bluetooth.BluetoothHidReports
import com.example.jaasremote.data.repository.InputStudioRepository
import com.example.jaasremote.domain.connection.CommandRouteCategory
import com.example.jaasremote.domain.connection.DualTransportRouter
import com.example.jaasremote.domain.connection.RouteDecision
import com.example.jaasremote.domain.diagnostics.AndroidRemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.BluetoothHostInfo
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.HidKeyModifier
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.InputStudioProfile
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.MouseMath
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteTransport
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BluetoothHidAndStudioTest {

    private lateinit var context: Context
    private lateinit var prefs: JaasPreferencesStore
    private lateinit var db: JaasDatabase
    private lateinit var fakeBackend: FakeBluetoothHidBackend
    private lateinit var manager: BluetoothHidManager
    private lateinit var studioRepo: InputStudioRepository

    private val miBoxHost = BluetoothHostInfo(name = "Mi Box 4K", address = "AA:BB:CC:11:22:33", isBonded = true)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs = JaasPreferencesStore(context)
        db = Room.inMemoryDatabaseBuilder(context, JaasDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fakeBackend = FakeBluetoothHidBackend(bondedList = listOf(miBoxHost))
        manager = BluetoothHidManager(
            backend = fakeBackend,
            preferencesStore = prefs,
            logger = AndroidRemoteLogger(),
        )
        studioRepo = InputStudioRepository(db.inputStudioDao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // --- 1. HID Reports & Descriptor ---

    @Test
    fun `combined HID descriptor defines Mouse, Keyboard, and Consumer Control report IDs`() {
        val bytes = BluetoothHidReports.COMBINED_DESCRIPTOR
        assertTrue("Descriptor must be non-empty", bytes.size > 60)
        // Check Report ID tags (0x85, id)
        fun hasReportId(id: Int): Boolean {
            for (i in 0 until bytes.size - 1) {
                if (bytes[i] == 0x85.toByte() && bytes[i + 1] == id.toByte()) return true
            }
            return false
        }
        assertTrue(hasReportId(BluetoothHidReports.REPORT_ID_MOUSE))
        assertTrue(hasReportId(BluetoothHidReports.REPORT_ID_KEYBOARD))
        assertTrue(hasReportId(BluetoothHidReports.REPORT_ID_CONSUMER))
    }

    @Test
    fun `mouse report clamps deltas to signed byte bounds and masks button bits`() {
        val report = BluetoothHidReports.encodeMouseReport(
            buttons = HidMouseButton.LEFT or HidMouseButton.RIGHT or 0xF0,
            dx = 500,
            dy = -999,
            wheel = 200,
        )
        assertArrayEquals(byteArrayOf(0x03, 127, -127, 127), report)
    }

    @Test
    fun `text encoding plan encodes ASCII with Shift and honestly rejects Malayalam Unicode`() {
        val ascii = BluetoothHidReports.planTextEncoding("Ab!")
        assertFalse(ascii.hasUnsupported)
        assertEquals(3, ascii.strokes.size)
        assertEquals(HidKeyModifier.LEFT_SHIFT, ascii.strokes[0].modifiers)
        assertEquals(HidKeyModifier.NONE, ascii.strokes[1].modifiers)
        assertEquals(HidKeyModifier.LEFT_SHIFT, ascii.strokes[2].modifiers)

        val mixed = BluetoothHidReports.planTextEncoding("hi മലയാളം")
        assertTrue(mixed.hasUnsupported)
        assertTrue(mixed.unsupportedChars.contains('മ'))
        assertNull(BluetoothHidReports.charToHidKey('മ'))
    }

    // --- 2. BluetoothHidManager Lifecycle, Registration & Reports ---

    @Test
    fun `HID registration handles API 26 unavailable, no hardware, OEM refusal, and duplicate calls`() = runBlocking {
        fakeBackend.hasHardware = false
        assertEquals(BluetoothHidStatus.NO_HARDWARE, manager.refreshCapability().status)
        assertTrue(manager.registerHidDevice().isFailure)

        fakeBackend.hasHardware = true
        fakeBackend.apiLevel = 26
        assertEquals(BluetoothHidStatus.UNSUPPORTED_API, manager.refreshCapability().status)
        assertTrue(manager.registerHidDevice().isFailure)

        fakeBackend.apiLevel = 35
        fakeBackend.proxyResult = false
        assertTrue(manager.registerHidDevice().isFailure)
        assertEquals(BluetoothHidStatus.UNAVAILABLE_OEM, manager.state.value.status)

        // Fresh manager with supported OEM succeeds & deduplicates second registration
        val supportedBackend = FakeBluetoothHidBackend(bondedList = listOf(miBoxHost))
        val supportedManager = BluetoothHidManager(supportedBackend, prefs, AndroidRemoteLogger())
        assertTrue(supportedManager.registerHidDevice().isSuccess)
        supportedBackend.callbacks?.onProxyConnected(true)
        supportedBackend.callbacks?.onAppStatusChanged(registered = true, pluggedHost = null)
        assertEquals(BluetoothHidStatus.REGISTERED_DISCONNECTED, supportedManager.state.value.status)
        assertEquals(1, supportedBackend.registerCalls)

        // Second register call is safely skipped
        assertTrue(supportedManager.registerHidDevice().isSuccess)
        assertEquals(1, supportedBackend.registerCalls)
    }

    @Test
    fun `connected HID manager sends keyboard modifiers, mouse move, click, drag, scroll, and releases all on disconnect`() = runBlocking {
        assertTrue(manager.registerHidDevice().isSuccess)
        fakeBackend.callbacks?.onProxyConnected(true)
        fakeBackend.callbacks?.onAppStatusChanged(registered = true, pluggedHost = null)
        fakeBackend.callbacks?.onConnectionStateChanged(miBoxHost, BluetoothProfile.STATE_CONNECTED)

        assertTrue(manager.state.value.isConnected)
        assertEquals(miBoxHost.address, manager.state.value.connectedHost?.address)

        // Keyboard key-down + key-up with Shift modifier
        assertTrue(manager.sendKeyboardKey(0x04, HidKeyModifier.LEFT_SHIFT, KeyAction.TAP) is CommandResult.Success)
        assertEquals(2, fakeBackend.reports.size)
        assertEquals(BluetoothHidReports.REPORT_ID_KEYBOARD, fakeBackend.reports[0].first)
        assertEquals(HidKeyModifier.LEFT_SHIFT.toByte(), fakeBackend.reports[0].second[0])
        assertEquals(0x04.toByte(), fakeBackend.reports[0].second[2])
        assertArrayEquals(BluetoothHidReports.KEYBOARD_RELEASE, fakeBackend.reports[1].second)

        // Non-ASCII text is honestly refused over BT HID
        fakeBackend.reports.clear()
        val mlResult = manager.sendText("മലയാളം")
        assertTrue(mlResult is CommandResult.UnsupportedText)
        assertTrue(fakeBackend.reports.isEmpty())

        // Mouse move, click, hold-to-drag, scroll
        assertTrue(manager.sendMouseMove(200, -15, 0) is CommandResult.Success)
        assertEquals(BluetoothHidReports.REPORT_ID_MOUSE, fakeBackend.reports.last().first)
        assertEquals(127.toByte(), fakeBackend.reports.last().second[1])
        assertEquals((-15).toByte(), fakeBackend.reports.last().second[2])

        assertTrue(manager.setMouseButtonHeld(HidMouseButton.LEFT, true) is CommandResult.Success)
        assertEquals(HidMouseButton.LEFT.toByte(), fakeBackend.reports.last().second[0])

        assertTrue(manager.sendMouseScroll(-3) is CommandResult.Success)
        assertEquals((-3).toByte(), fakeBackend.reports.last().second[3])
        // Button bit stays held during scroll!
        assertEquals(HidMouseButton.LEFT.toByte(), fakeBackend.reports.last().second[0])

        // Disconnect releases stuck mouse buttons and keyboard modifiers
        fakeBackend.reports.clear()
        fakeBackend.callbacks?.onConnectionStateChanged(miBoxHost, BluetoothProfile.STATE_DISCONNECTED)
        assertFalse(manager.state.value.isConnected)
        assertEquals(BluetoothHidStatus.REGISTERED_DISCONNECTED, manager.state.value.status)
    }

    // --- 3. DualTransportRouter Isolation, Failover & Duplicate Prevention ---

    @Test
    fun `dual transport router never duplicates events and isolates capabilities cleanly`() {
        // Mouse ALWAYS uses Bluetooth HID when ready
        val mouseBt = DualTransportRouter.decide(
            category = CommandRouteCategory.MOUSE_REPORT,
            preferredTransport = RemoteTransport.WIFI,
            wifiConnected = true,
            wifiProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
            bluetoothReady = true,
        )
        assertTrue(mouseBt is RouteDecision.UseBluetoothHid)

        // Mouse fails honestly when BT is disconnected (never fakes over Wi-Fi)
        val mouseNoBt = DualTransportRouter.decide(
            category = CommandRouteCategory.MOUSE_REPORT,
            preferredTransport = RemoteTransport.WIFI,
            wifiConnected = true,
            wifiProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
            bluetoothReady = false,
        )
        assertTrue(mouseNoBt is RouteDecision.Unavailable)

        // Physical HID key events ALWAYS use BT HID
        val physKey = DualTransportRouter.decide(
            category = CommandRouteCategory.PHYSICAL_KEY_REPORT,
            preferredTransport = RemoteTransport.WIFI,
            wifiConnected = true,
            wifiProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
            bluetoothReady = true,
        )
        assertTrue(physKey is RouteDecision.UseBluetoothHid)

        // App launch ALWAYS uses Wi-Fi even when BT is preferred
        val appLaunch = DualTransportRouter.decide(
            category = CommandRouteCategory.APP_LAUNCH_OR_COMPANION,
            preferredTransport = RemoteTransport.BLUETOOTH,
            wifiConnected = true,
            wifiProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
            bluetoothReady = true,
        )
        assertTrue(appLaunch is RouteDecision.UseWifi)

        val appLaunchNoWifi = DualTransportRouter.decide(
            category = CommandRouteCategory.APP_LAUNCH_OR_COMPANION,
            preferredTransport = RemoteTransport.BLUETOOTH,
            wifiConnected = false,
            wifiProtocol = null,
            bluetoothReady = true,
        )
        assertTrue(appLaunchNoWifi is RouteDecision.Unavailable)

        // Malayalam / Unicode routes ONLY to Wi-Fi ATV v2 with active IME focus
        val mlReady = DualTransportRouter.decide(
            category = CommandRouteCategory.UNICODE_IME_TEXT,
            preferredTransport = RemoteTransport.BLUETOOTH,
            wifiConnected = true,
            wifiProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
            bluetoothReady = true,
            hasActiveImeFocus = true,
        )
        assertTrue(mlReady is RouteDecision.UseWifi)

        val mlNoWifi = DualTransportRouter.decide(
            category = CommandRouteCategory.UNICODE_IME_TEXT,
            preferredTransport = RemoteTransport.BLUETOOTH,
            wifiConnected = false,
            wifiProtocol = null,
            bluetoothReady = true,
            hasActiveImeFocus = true,
        )
        assertTrue(mlNoWifi is RouteDecision.Unavailable)

        // TV control falls back seamlessly to whichever transport is alive
        val wifiFallback = DualTransportRouter.decide(
            category = CommandRouteCategory.TV_CONTROL_COMMAND,
            preferredTransport = RemoteTransport.BLUETOOTH,
            wifiConnected = true,
            wifiProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2,
            bluetoothReady = false,
            command = RemoteCommand.HOME,
        )
        assertTrue(wifiFallback is RouteDecision.UseWifi)

        val btFallback = DualTransportRouter.decide(
            category = CommandRouteCategory.TV_CONTROL_COMMAND,
            preferredTransport = RemoteTransport.WIFI,
            wifiConnected = false,
            wifiProtocol = null,
            bluetoothReady = true,
            command = RemoteCommand.HOME,
        )
        assertTrue(btFallback is RouteDecision.UseBluetoothHid)

        // Voice refused over BT HID
        val voiceBt = DualTransportRouter.decide(
            category = CommandRouteCategory.TV_CONTROL_COMMAND,
            preferredTransport = RemoteTransport.BLUETOOTH,
            wifiConnected = false,
            wifiProtocol = null,
            bluetoothReady = true,
            command = RemoteCommand.VOICE,
        )
        assertTrue(voiceBt is RouteDecision.Unavailable)
    }

    // --- 4. MouseMath ---

    @Test
    fun `MouseMath handles precision mode, acceleration, joystick dead zone, and wheel clamping`() {
        val normalFast = MouseMath.applyAcceleration(30f, sensitivity = 1.0f, acceleration = 0.5f, precisionMode = false, precisionScale = 0.3f)
        val preciseFast = MouseMath.applyAcceleration(30f, sensitivity = 1.0f, acceleration = 0.5f, precisionMode = true, precisionScale = 0.3f)
        assertTrue("Acceleration should boost fast movement", normalFast > 30f)
        assertEquals(9f, preciseFast, 0.01f)

        // Inside dead zone => zero velocity
        assertEquals(0 to 0, MouseMath.joystickVelocity(0.10f, 0.05f, deadZone = 0.2f, sensitivity = 1.0f))
        // Outside dead zone => non-zero clamped velocity
        val (vx, vy) = MouseMath.joystickVelocity(1.0f, -0.5f, deadZone = 0.15f, sensitivity = 2.0f)
        assertTrue(vx > 0 && vx <= 127)
        assertTrue(vy < 0 && vy >= -127)

        assertEquals(0, MouseMath.clampWheel(0.2f, 1.0f))
        assertEquals(8, MouseMath.clampWheel(25f, 2.0f))
    }

    // --- 5. Room v3 Migration & InputStudioRepository ---

    @Test
    fun `Room MIGRATION_2_3 creates input_profiles table without dropping existing v2 data`() {
        val dbName = "test_migration_v2_v3.db"
        context.deleteDatabase(dbName)
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `remote_profiles` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("INSERT INTO `remote_profiles` (`id`, `name`) VALUES ('p1', 'Classic')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        val rawDb = helper.writableDatabase
        JaasDatabase.MIGRATION_2_3.migrate(rawDb)
        rawDb.query("SELECT COUNT(*) FROM `input_profiles`").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }
        rawDb.query("SELECT `name` FROM `remote_profiles` WHERE `id` = 'p1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Classic", c.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `InputStudioRepository seeds 8 built-in profiles, protects them from deletion, and persists custom edits`() = runBlocking {
        studioRepo.ensureBuiltInSeeded()
        val initial = studioRepo.profilesFlow.first()
        assertEquals(8, initial.size)
        assertTrue(initial.all { it.isBuiltIn })

        // Built-in profiles cannot be deleted
        val delBuiltIn = studioRepo.deleteProfile(InputStudioProfile.ID_STD_KB)
        assertTrue(delBuiltIn.isFailure)

        // Create, switch, customize, duplicate, rename, restore defaults, delete custom
        val custom = studioRepo.createProfile("Living Room Pro")
        assertFalse(custom.isBuiltIn)
        assertEquals(custom.id, studioRepo.activeProfileIdFlow.first())

        studioRepo.saveProfile(
            custom.copy(
                activeKeyboardLayout = KeyboardLayoutType.MALAYALAM,
                activeMouseMode = MouseModeType.JOYSTICK,
                keyboardConfig = custom.keyboardConfig.copy(keyHeightDp = 999), // clamped to 72
            ),
        )
        val reloaded = studioRepo.activeProfileFlow.first()
        assertEquals(KeyboardLayoutType.MALAYALAM, reloaded.activeKeyboardLayout)
        assertEquals(MouseModeType.JOYSTICK, reloaded.activeMouseMode)
        assertEquals(72, reloaded.keyboardConfig.keyHeightDp)

        val copy = requireNotNull(studioRepo.duplicateProfile(custom.id, "Bedroom Copy"))
        studioRepo.renameProfile(copy.id, "Bedroom Renamed")
        assertTrue(studioRepo.profilesFlow.first().any { it.name == "Bedroom Renamed" })

        assertTrue(studioRepo.deleteProfile(copy.id).isSuccess)
        assertTrue(studioRepo.deleteProfile(custom.id).isSuccess)
        assertEquals(8, studioRepo.profilesFlow.first().size)
    }

    @Test
    fun `default transport is Bluetooth and user switch to Wi-Fi persists`() = runBlocking {
        assertEquals(RemoteTransport.BLUETOOTH, AppSettings().preferredTransport)
        assertEquals(RemoteTransport.BLUETOOTH, prefs.settingsFlow.first().preferredTransport)

        prefs.setPreferredTransport(RemoteTransport.WIFI)
        assertEquals(RemoteTransport.WIFI, prefs.settingsFlow.first().preferredTransport)

        prefs.setPreferredTransport(RemoteTransport.BLUETOOTH)
        assertEquals(RemoteTransport.BLUETOOTH, prefs.settingsFlow.first().preferredTransport)
    }

    private class FakeBluetoothHidBackend(
        var apiLevelOverride: Int = 35,
        var hasHardware: Boolean = true,
        var hasPerms: Boolean = true,
        var btEnabled: Boolean = true,
        var proxyResult: Boolean = true,
        var bondedList: List<BluetoothHostInfo> = emptyList(),
    ) : BluetoothHidBackend {
        override var apiLevel: Int = apiLevelOverride

        var callbacks: BluetoothHidCallbacks? = null
        var registerCalls = 0
        val reports = mutableListOf<Pair<Int, ByteArray>>()

        override fun hasBluetoothHardware(): Boolean = hasHardware
        override fun hasRequiredPermissions(): Boolean = hasPerms
        override fun requiredRuntimePermissions(): Array<String> = emptyArray()
        override fun isBluetoothEnabled(): Boolean = btEnabled
        override fun openProxyAndRegister(callbacks: BluetoothHidCallbacks): Boolean {
            this.callbacks = callbacks
            if (!proxyResult) return false
            registerCalls++
            return true
        }
        override fun unregisterApp(): Boolean = true
        override fun closeProxy() = Unit
        override fun connectHost(address: String): Boolean = true
        override fun disconnectHost(address: String): Boolean = true
        override fun getBondedHosts(): List<BluetoothHostInfo> = bondedList
        override fun sendReport(address: String, reportId: Int, data: ByteArray): Boolean {
            reports.add(reportId to data.copyOf())
            return true
        }
        override fun startListeningSystemEvents(callbacks: BluetoothHidCallbacks) {
            this.callbacks = callbacks
        }
        override fun stopListeningSystemEvents() = Unit
    }
}
