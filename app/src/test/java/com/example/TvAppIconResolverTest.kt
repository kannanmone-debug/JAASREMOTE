package com.example

import com.example.jaasremote.domain.model.TvAppFallbackKind
import com.example.jaasremote.domain.model.TvAppIconResolver
import com.example.jaasremote.domain.model.TvAppItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TvAppIconResolverTest {

    private val installed = listOf(
        tvApp("com.google.android.youtube.tv", "YouTube", "/cache/yt.png"),
        tvApp("com.google.android.youtube.tvmusic", "YouTube Music", "/cache/ytmusic.png"),
        tvApp("com.netflix.ninja", "Netflix", "/cache/netflix.png"),
        tvApp("com.amazon.amazonvideo.livingroom", "Prime Video", "/cache/prime.png"),
        tvApp("in.startv.hotstar.dplus", "JioHotstar", "/cache/hotstar.png"),
        tvApp("com.sonyliv", "Sony LIV", "/cache/sonyliv.png"),
        tvApp("com.jaas.play.tv", "JAAS PLAY TV", "/cache/jaas_play.png"),
        tvApp("com.example.noicon", "No Icon App", null),
    )

    @Test
    fun `matches built-in APP shortcuts and aliases to real cached TV app PNG paths`() {
        assertEquals(
            "/cache/yt.png",
            TvAppIconResolver.resolveCachedIconPath("APP:YOUTUBE", "YouTube", installed),
        )
        assertEquals(
            "/cache/yt.png",
            TvAppIconResolver.resolveCachedIconPath("APP:com.google.android.youtube.tv", "YouTube", installed),
        )
        assertEquals(
            "/cache/netflix.png",
            TvAppIconResolver.resolveCachedIconPath("APP:NETFLIX", "Netflix", installed),
        )
        assertEquals(
            "/cache/prime.png",
            TvAppIconResolver.resolveCachedIconPath("APP:PRIME", "Prime Video", installed),
        )
        assertEquals(
            "/cache/hotstar.png",
            TvAppIconResolver.resolveCachedIconPath("APP:in.startv.hotstar", "JioHotstar", installed),
        )
        assertEquals(
            "/cache/sonyliv.png",
            TvAppIconResolver.resolveCachedIconPath("APP:SONYLIV", "Sony LIV", installed),
        )
        assertEquals(
            "/cache/jaas_play.png",
            TvAppIconResolver.resolveCachedIconPath("APP:com.jaas.play.tv", "JAAS PLAY TV", installed),
        )
    }

    @Test
    fun `prefers entry with cached icon and excludes YouTube Music when matching YouTube`() {
        val mixed = listOf(
            tvApp("com.google.android.youtube.tvmusic", "YouTube Music", "/cache/ytmusic.png"),
            tvApp("com.google.android.youtube.tv", "YouTube", null),
            tvApp("com.google.android.youtube.tv.alt", "YouTube TV", "/cache/yt_alt.png"),
        )
        assertEquals(
            "/cache/yt_alt.png",
            TvAppIconResolver.resolveCachedIconPath("APP:YOUTUBE", "YouTube", mixed),
        )
    }

    @Test
    fun `returns null cached path when icon file is missing and picks clean brand fallback kind`() {
        assertNull(TvAppIconResolver.resolveCachedIconPath("APP:com.example.noicon", "No Icon App", installed))
        assertNull(TvAppIconResolver.resolveCachedIconPath("APP:com.unknown.app", "Unknown", installed))

        assertEquals(TvAppFallbackKind.YOUTUBE, TvAppIconResolver.resolveFallbackKind("APP:YOUTUBE", "YouTube"))
        assertEquals(TvAppFallbackKind.NETFLIX, TvAppIconResolver.resolveFallbackKind("APP:com.netflix.ninja", "Netflix"))
        assertEquals(TvAppFallbackKind.PRIME_VIDEO, TvAppIconResolver.resolveFallbackKind("APP:PRIME", "Prime Video"))
        assertEquals(TvAppFallbackKind.HOTSTAR, TvAppIconResolver.resolveFallbackKind("APP:in.startv.hotstar", "JioHotstar"))
        assertEquals(TvAppFallbackKind.SONYLIV, TvAppIconResolver.resolveFallbackKind("APP:SONYLIV", "Sony LIV"))
        assertEquals(TvAppFallbackKind.PLAY_STORE, TvAppIconResolver.resolveFallbackKind("APP:com.android.vending", "Play Store"))
        assertEquals(TvAppFallbackKind.FILE_MANAGER, TvAppIconResolver.resolveFallbackKind("APP:com.alphainventor.filemanager", "File Manager +"))
        assertEquals(TvAppFallbackKind.JAAS_APP, TvAppIconResolver.resolveFallbackKind("APP:com.jaas.share", "JAAS SHARE"))
        assertEquals(TvAppFallbackKind.MONOGRAM, TvAppIconResolver.resolveFallbackKind("APP:com.example.noicon", "No Icon App"))
        assertEquals("NI", TvAppIconResolver.monogramForLabel("No Icon App"))
    }

    @Test
    fun `keeps TV Settings and Input as system shortcuts instead of app icon badges`() {
        assertTrue(TvAppIconResolver.isSystemShortcutAction("APP:com.android.tv.settings", "TV Settings", "tv_settings"))
        assertTrue(TvAppIconResolver.isSystemShortcutAction("APP:com.android.tv.settings", "Input", "input_source"))
        assertFalse(TvAppIconResolver.isAppShortcutAction("APP:com.android.tv.settings", "TV Settings", "settings"))
        assertTrue(TvAppIconResolver.isInputShortcut("APP:com.android.tv.settings", "Input", "inp"))
        assertEquals(TvAppFallbackKind.SETTINGS, TvAppIconResolver.resolveFallbackKind("APP:com.android.tv.settings", "TV Settings", "settings"))
        assertEquals(TvAppFallbackKind.INPUT, TvAppIconResolver.resolveFallbackKind("APP:com.android.tv.settings", "Input", "inp"))
    }

    private fun tvApp(
        packageName: String,
        label: String,
        localIconPath: String?,
    ) = TvAppItem(
        tvDeviceId = "tv-1",
        packageName = packageName,
        appName = label,
        launchActivity = "",
        category = "TV",
        isSystemApp = false,
        isInstalled = true,
        localIconPath = localIconPath,
    )
}
