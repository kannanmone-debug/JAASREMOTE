package com.example

import com.example.jaasremote.data.preferences.HydratedAppPreferences
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.AppThemeMode
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.ThemeButtonFinish
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.ui.screens.remote.RemoteUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StartupHydrationTest {

    @Test
    fun `initial startup and remote ui states start unloaded`() {
        val startup = MainStartupState()
        assertFalse(startup.isPreferencesLoaded)
        assertNull(startup.settings)
        assertNull(startup.accentColorHex)

        val remote = RemoteUiState()
        assertFalse(remote.isPreferencesLoaded)
        assertEquals(1_500L, PREFS_HYDRATION_TIMEOUT_MS)
    }

    @Test
    fun `isPreferencesLoaded flips true only after both DataStore snapshot and active profile emit`() = runTest {
        val prefsFlow = MutableSharedFlow<HydratedAppPreferences>(replay = 0)
        val profileFlow = MutableSharedFlow<RemoteProfile>(replay = 0)

        val stateFlow = buildStartupHydrationFlow(
            hydratedPreferencesFlow = prefsFlow,
            activeProfileFlow = profileFlow,
            timeoutMs = PREFS_HYDRATION_TIMEOUT_MS,
        ).stateIn(
            scope = backgroundScope,
            started = SharingStarted.Eagerly,
            initialValue = MainStartupState(isPreferencesLoaded = false),
        )

        runCurrent()
        assertFalse(stateFlow.value.isPreferencesLoaded)

        val savedDevice = TvDevice(id = "tv-1", name = "Living Room TV", host = "192.168.1.50")
        val savedLayout = listOf(
            RemoteCanvasItem(
                id = "btn_power",
                label = "Power",
                action = "CMD:POWER",
                iconKey = "power",
                row = 0,
                col = 0,
            ),
        )
        val savedSettings = AppSettings(
            selectedDeviceId = savedDevice.id,
            uiStyle = UiStyle.CLASSIC,
            themeMode = AppThemeMode.DARK,
            remoteSurfaceTheme = RemoteSurfaceTheme.FLAT_DARK,
            customBackground = CustomBackgroundConfig(
                mode = RemoteBackgroundMode.CUSTOM_COLOR,
                colorHex = "#10141C",
            ),
        )
        val savedProfile = RemoteProfile.builtInDefaults().first().copy(
            customization = RemoteCustomizationConfig(accentColorHex = "#FF6B35"),
        )

        // Emitting DataStore alone must keep isPreferencesLoaded = false so accent never flashes.
        prefsFlow.emit(
            HydratedAppPreferences(
                settings = savedSettings,
                devices = listOf(savedDevice),
                selectedDevice = savedDevice,
                canvasItems = savedLayout,
            ),
        )
        runCurrent()
        assertFalse(stateFlow.value.isPreferencesLoaded)

        // Once active profile emits, hydration completes atomically with every saved preference.
        profileFlow.emit(savedProfile)
        runCurrent()

        val loaded = stateFlow.value
        assertTrue(loaded.isPreferencesLoaded)
        assertFalse(loaded.timedOut)
        assertNotNull(loaded.settings)
        assertEquals(UiStyle.CLASSIC, loaded.settings?.uiStyle)
        assertEquals(AppThemeMode.DARK, loaded.settings?.themeMode)
        assertEquals(RemoteSurfaceTheme.FLAT_DARK, loaded.settings?.remoteSurfaceTheme)
        assertEquals(ThemeButtonFinish.PLAIN_FLAT, loaded.settings?.remoteSurfaceTheme?.buttonFinish)
        assertEquals("#10141C", loaded.settings?.customBackground?.colorHex)
        assertEquals("#FF6B35", loaded.accentColorHex)
        assertEquals(savedDevice, loaded.selectedDevice)
        assertEquals(savedLayout, loaded.canvasItems)
    }

    @Test
    fun `timeout fallback flips isPreferencesLoaded true after 1500ms if storage hangs`() = runTest {
        val prefsFlow = MutableSharedFlow<HydratedAppPreferences>(replay = 0)
        val profileFlow = MutableSharedFlow<RemoteProfile>(replay = 0)

        val stateFlow = buildStartupHydrationFlow(
            hydratedPreferencesFlow = prefsFlow,
            activeProfileFlow = profileFlow,
            timeoutMs = PREFS_HYDRATION_TIMEOUT_MS,
        ).stateIn(
            scope = backgroundScope,
            started = SharingStarted.Eagerly,
            initialValue = MainStartupState(isPreferencesLoaded = false),
        )

        runCurrent()
        assertFalse(stateFlow.value.isPreferencesLoaded)

        advanceTimeBy(1_499L)
        runCurrent()
        assertFalse(stateFlow.value.isPreferencesLoaded)

        advanceTimeBy(1L)
        runCurrent()
        assertTrue(stateFlow.value.isPreferencesLoaded)
        assertTrue(stateFlow.value.timedOut)
        assertNotNull(stateFlow.value.settings)
    }
}
