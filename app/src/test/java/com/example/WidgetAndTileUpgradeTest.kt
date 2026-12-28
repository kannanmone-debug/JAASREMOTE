package com.example

import android.content.Context
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.BluetoothHostInfo
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.MacroStep
import com.example.jaasremote.domain.model.MacroStepAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.WidgetAppearance
import com.example.jaasremote.domain.model.WidgetInstanceConfig
import com.example.jaasremote.domain.model.WidgetType
import com.example.jaasremote.tile.QuickSettingsTileStatusResolver
import com.example.jaasremote.widget.JaasWidgetHelper
import com.example.jaasremote.widget.WidgetLayoutPrefs
import com.example.jaasremote.widget.WidgetLayoutStyle
import com.example.jaasremote.widget.WidgetShortcutItem
import com.example.jaasremote.widget.WidgetSizeBucket
import com.example.jaasremote.widget.WidgetSizingResolver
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
@Config(sdk = [34])
class WidgetAndTileUpgradeTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun quickSettingsTileStatusResolver_handlesDualTransportsHonestly() {
        val dev = TvDevice(id = "tv1", name = "Mi Box 4K", host = "192.168.1.10")
        val wifiConnected = ConnectionState.Connected(dev, ActiveProtocol.ANDROID_TV_REMOTE_V2, verifiedAtMs = 1L)

        val btActive = QuickSettingsTileStatusResolver.resolve(
            wifiState = ConnectionState.Disconnected,
            btConnected = true,
            btConnecting = false,
            preferredTransport = RemoteTransport.BLUETOOTH,
        )
        assertTrue(btActive.isActive)
        assertEquals("Connected • BT", btActive.subtitle)

        val wifiActive = QuickSettingsTileStatusResolver.resolve(
            wifiState = wifiConnected,
            btConnected = false,
            btConnecting = false,
            preferredTransport = RemoteTransport.WIFI,
        )
        assertTrue(wifiActive.isActive)
        assertEquals("Connected • Wi-Fi", wifiActive.subtitle)

        val bothConnectedPrefWifi = QuickSettingsTileStatusResolver.resolve(
            wifiState = wifiConnected,
            btConnected = true,
            btConnecting = false,
            preferredTransport = RemoteTransport.WIFI,
        )
        assertTrue(bothConnectedPrefWifi.isActive)
        assertEquals("Connected • Wi-Fi", bothConnectedPrefWifi.subtitle)

        val connecting = QuickSettingsTileStatusResolver.resolve(
            wifiState = ConnectionState.Disconnected,
            btConnected = false,
            btConnecting = true,
            preferredTransport = RemoteTransport.BLUETOOTH,
        )
        assertFalse(connecting.isActive)
        assertEquals("Connecting…", connecting.subtitle)

        val disconnected = QuickSettingsTileStatusResolver.resolve(
            wifiState = ConnectionState.Disconnected,
            btConnected = false,
            btConnecting = false,
            preferredTransport = RemoteTransport.BLUETOOTH,
        )
        assertFalse(disconnected.isActive)
        assertEquals("Disconnected", disconnected.subtitle)
    }

    @Test
    fun widgetSizingResolver_adaptsToLauncherDimensionsAndStyleOverrides() {
        assertEquals(
            WidgetSizeBucket.COMPACT_BAR,
            WidgetSizingResolver.resolveBucket(220, 72, WidgetLayoutStyle.AUTO, WidgetType.MINI_REMOTE),
        )
        assertEquals(
            WidgetSizeBucket.FULL,
            WidgetSizingResolver.resolveBucket(190, 220, WidgetLayoutStyle.AUTO, WidgetType.MEDIA_REMOTE),
        )
        assertEquals(
            WidgetSizeBucket.MEDIUM,
            WidgetSizingResolver.resolveBucket(240, 130, WidgetLayoutStyle.AUTO, WidgetType.MEDIA_REMOTE),
        )
        assertEquals(
            WidgetSizeBucket.COMPACT_BAR,
            WidgetSizingResolver.resolveBucket(240, 280, WidgetLayoutStyle.COMPACT_BAR, WidgetType.MINI_REMOTE),
        )
        assertEquals(
            WidgetSizeBucket.FULL,
            WidgetSizingResolver.resolveBucket(110, 80, WidgetLayoutStyle.FULL_REMOTE, WidgetType.QUICK_CONTROL),
        )
        assertEquals(
            WidgetSizeBucket.MEDIUM,
            WidgetSizingResolver.resolveBucket(250, 280, WidgetLayoutStyle.SQUARE_GRID, WidgetType.MINI_REMOTE),
        )

        assertEquals(2, WidgetSizingResolver.columnsForWidth(140, 6))
        assertEquals(3, WidgetSizingResolver.columnsForWidth(220, 6))
        assertEquals(4, WidgetSizingResolver.columnsForWidth(280, 4))
    }

    @Test
    fun widgetShortcutItem_resolvesBuiltInLegacyMacroAndAppTokens() {
        val macro = InputCustomButton(
            id = "movie_night",
            label = "Movie Night",
            macroSteps = listOf(
                MacroStep(action = MacroStepAction.HOME, delayAfterMs = 200L),
                MacroStep(action = MacroStepAction.MUTE, delayAfterMs = 150L),
            ),
        )
        val app = TvAppItem(
            tvDeviceId = "tv1",
            packageName = "com.google.android.youtube.tv",
            appName = "YouTube",
            launchActivity = "com.google.android.apps.youtube.tv.activity.ShellActivity",
            category = "Video",
            isSystemApp = false,
            isInstalled = true,
            isFavorite = true,
        )

        val power = WidgetShortcutItem.resolve("CMD:POWER")
        assertNotNull(power)
        assertEquals(RemoteCommand.POWER, power?.asRemoteCommand())

        val keyboard = WidgetShortcutItem.resolve("NAV:keyboard")
        assertNotNull(keyboard)
        assertTrue(keyboard?.isNav == true)

        val legacyHome = WidgetShortcutItem.resolve("HOME")
        assertNotNull(legacyHome)
        assertEquals(RemoteCommand.HOME, legacyHome?.asRemoteCommand())

        val resolvedMacro = WidgetShortcutItem.resolve("MACRO:movie_night", macros = listOf(macro))
        assertNotNull(resolvedMacro)
        assertTrue(resolvedMacro?.isMacro == true)
        assertEquals("Movie Night", resolvedMacro?.label)

        val resolvedApp = WidgetShortcutItem.resolve("APP:com.google.android.youtube.tv", apps = listOf(app))
        assertNotNull(resolvedApp)
        assertTrue(resolvedApp?.isApp == true)
        assertEquals("YouTube", resolvedApp?.label)

        assertNull(WidgetShortcutItem.resolve("UNKNOWN:xyz"))
    }

    @Test
    fun widgetLayoutPrefs_persistsAndCleansUpPerWidgetId() {
        assertEquals(WidgetLayoutStyle.AUTO, WidgetLayoutPrefs.getLayoutStyle(context, 901))
        WidgetLayoutPrefs.setLayoutStyle(context, 901, WidgetLayoutStyle.SQUARE_GRID)
        assertEquals(WidgetLayoutStyle.SQUARE_GRID, WidgetLayoutPrefs.getLayoutStyle(context, 901))
        WidgetLayoutPrefs.remove(context, 901)
        assertEquals(WidgetLayoutStyle.AUTO, WidgetLayoutPrefs.getLayoutStyle(context, 901))
    }

    @Test
    fun allSixWidgetLayouts_inflateAndApplyAppearanceAndDualStatus() {
        val layouts = listOf(
            R.layout.widget_mini_remote to WidgetType.MINI_REMOTE,
            R.layout.widget_media_remote to WidgetType.MEDIA_REMOTE,
            R.layout.widget_quick_control to WidgetType.QUICK_CONTROL,
            R.layout.widget_favorite_apps to WidgetType.FAVORITE_APPS,
            R.layout.widget_compact_bar to WidgetType.QUICK_CONTROL,
            R.layout.widget_custom_grid to WidgetType.MINI_REMOTE,
        )
        val btConnected = BluetoothHidState(
            status = BluetoothHidStatus.CONNECTED,
            isRegistered = true,
            connectedHost = BluetoothHostInfo(
                address = "AA:BB:CC:DD:EE:FF",
                name = "Mi Box 4K",
                isConnected = true,
                isBonded = true,
            ),
        )

        layouts.forEach { (layoutRes, type) ->
            val views = RemoteViews(context.packageName, layoutRes)
            JaasWidgetHelper.applyAppearance(
                views = views,
                config = WidgetInstanceConfig(7, type, WidgetAppearance.GLASS, "#8B5CF6"),
                widgetType = type,
                layoutResId = layoutRes,
            )
            JaasWidgetHelper.applyDualConnectionStatus(
                views = views,
                wifiState = ConnectionState.Disconnected,
                btState = btConnected,
                preferredTransport = RemoteTransport.BLUETOOTH,
                isLight = false,
                compactDotOnly = layoutRes == R.layout.widget_compact_bar,
            )
            val inflated = views.apply(context, null)
            val statusView = inflated.findViewById<TextView>(R.id.widget_status)
            assertNotNull("Expected widget_status in layout $layoutRes", statusView)
            assertEquals("BT Connected", statusView.text.toString())
        }
    }
}
