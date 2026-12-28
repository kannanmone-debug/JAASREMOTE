package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteCodec
import com.example.jaasremote.data.protocol.androidtv.ProtoWireCodec
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.QuickAppShortcutsPrefs
import com.example.jaasremote.domain.model.QuickAppsStripConfig
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.RemoteTransport
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.widget.WidgetShortcutItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
}
