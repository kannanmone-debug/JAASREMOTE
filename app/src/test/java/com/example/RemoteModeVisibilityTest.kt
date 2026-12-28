package com.example

import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.RemoteMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RemoteModeVisibilityTest {

    @Test
    fun `default settings hide media and numpad tabs and keep remote keys touch`() {
        val defaults = AppSettings()
        assertFalse(defaults.showMediaTab)
        assertFalse(defaults.showNumpadTab)
        assertEquals(
            listOf(RemoteMode.REMOTE, RemoteMode.KEYBOARD, RemoteMode.TOUCHPAD),
            RemoteMode.visibleModes(defaults.showMediaTab, defaults.showNumpadTab),
        )
    }

    @Test
    fun `toggles cleanly restore media and numpad tabs individually or together`() {
        assertEquals(
            listOf(RemoteMode.REMOTE, RemoteMode.KEYBOARD, RemoteMode.TOUCHPAD, RemoteMode.MEDIA),
            RemoteMode.visibleModes(showMediaTab = true, showNumpadTab = false),
        )
        assertEquals(
            listOf(RemoteMode.REMOTE, RemoteMode.KEYBOARD, RemoteMode.TOUCHPAD, RemoteMode.NUMPAD),
            RemoteMode.visibleModes(showMediaTab = false, showNumpadTab = true),
        )
        assertEquals(
            RemoteMode.entries,
            RemoteMode.visibleModes(showMediaTab = true, showNumpadTab = true),
        )
    }

    @Test
    fun `hidden media or numpad active tab gracefully falls back to remote`() {
        assertEquals(RemoteMode.REMOTE, RemoteMode.resolveVisibleMode(RemoteMode.MEDIA, false, false))
        assertEquals(RemoteMode.REMOTE, RemoteMode.resolveVisibleMode(RemoteMode.NUMPAD, false, false))
        assertEquals(RemoteMode.MEDIA, RemoteMode.resolveVisibleMode(RemoteMode.MEDIA, true, false))
        assertEquals(RemoteMode.NUMPAD, RemoteMode.resolveVisibleMode(RemoteMode.NUMPAD, false, true))
        assertEquals(RemoteMode.KEYBOARD, RemoteMode.resolveVisibleMode(RemoteMode.KEYBOARD, false, false))
        assertEquals(RemoteMode.TOUCHPAD, RemoteMode.resolveVisibleMode(RemoteMode.TOUCHPAD, false, false))
    }
}
