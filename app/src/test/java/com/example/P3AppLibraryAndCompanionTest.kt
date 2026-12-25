package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.companion.AppIconCache
import com.example.jaasremote.data.companion.CompanionProtocolCodec
import com.example.jaasremote.data.db.AppShortcutDao
import com.example.jaasremote.data.db.AppShortcutEntity
import com.example.jaasremote.data.db.JaasDatabase
import com.example.jaasremote.data.db.TvAppCacheEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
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
class P3AppLibraryAndCompanionTest {

    private lateinit var context: Context
    private lateinit var db: JaasDatabase
    private lateinit var dao: AppShortcutDao
    private val tvId = "mibox4_living_room"

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, JaasDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.appShortcutDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun packageNameValidation_acceptsRealPackages_rejectsMalformedAndTraversal() {
        assertTrue(CompanionProtocolCodec.isValidPackageName("com.google.android.youtube.tv"))
        assertTrue(CompanionProtocolCodec.isValidPackageName("org.videolan.vlc"))
        assertTrue(CompanionProtocolCodec.isValidPackageName("com.example.app_1"))

        assertFalse(CompanionProtocolCodec.isValidPackageName(""))
        assertFalse(CompanionProtocolCodec.isValidPackageName("singleword"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("../etc/passwd"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.foo..bar"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.foo/bar"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.foo\\bar"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com.foo;rm -rf /"))
        assertFalse(CompanionProtocolCodec.isValidPackageName("com." + "a".repeat(200)))
    }

    @Test
    fun parseAppsList_filtersInvalidAndDuplicates() {
        val arr = JSONArray().apply {
            put(JSONObject().apply {
                put("packageName", "com.google.android.youtube.tv")
                put("appName", "YouTube")
                put("launchActivity", "com.google.android.apps.youtube.tv.activity.ShellActivity")
                put("category", "Video")
                put("isSystemApp", false)
                put("iconVersion", 2)
            })
            // Duplicate package should be ignored
            put(JSONObject().apply {
                put("packageName", "com.google.android.youtube.tv")
                put("appName", "YouTube Duplicate")
                put("launchActivity", "com.example.Other")
            })
            // Missing launchActivity should be ignored
            put(JSONObject().apply {
                put("packageName", "com.background.service")
                put("appName", "Background Service")
                put("launchActivity", "")
            })
            // Invalid package name should be ignored
            put(JSONObject().apply {
                put("packageName", "../bad/pkg")
                put("appName", "Bad")
                put("launchActivity", "Main")
            })
        }

        val parsed = CompanionProtocolCodec.parseAppsList(arr)
        assertEquals(1, parsed.size)
        assertEquals("com.google.android.youtube.tv", parsed[0].packageName)
        assertEquals("YouTube", parsed[0].appName)
        assertEquals(2, parsed[0].iconVersion)
    }

    @Test
    fun computeAppDiff_detectsNewAndUninstalledApps() {
        val previous = setOf("com.netflix.ninja", "com.spotify.tv.android")
        val fresh = listOf(
            CompanionProtocolCodec.RemoteTvAppRecord(
                packageName = "com.netflix.ninja",
                appName = "Netflix",
                launchActivity = "Main",
                category = "Video",
                isSystemApp = false,
                isInstalled = true,
                installedAtMs = 1L,
                updatedAtMs = 1L,
                iconVersion = 1,
            ),
            CompanionProtocolCodec.RemoteTvAppRecord(
                packageName = "org.videolan.vlc",
                appName = "VLC",
                launchActivity = "Main",
                category = "Video",
                isSystemApp = false,
                isInstalled = true,
                installedAtMs = 2L,
                updatedAtMs = 2L,
                iconVersion = 1,
            ),
        )

        val diff = CompanionProtocolCodec.computeAppDiff(previous, fresh)
        assertEquals(listOf("org.videolan.vlc"), diff.newlyInstalled.map { it.packageName })
        assertEquals(listOf("com.spotify.tv.android"), diff.uninstalledPackages)
    }

    @Test
    fun roomPersistence_preventsDuplicates_savesFavoritesHiddenAndOrdering() = runTest {
        dao.upsertCachedApps(
            listOf(
                TvAppCacheEntity(tvId, "com.netflix.ninja", "Netflix", "Main", "Video", false, true, 100L, 100L, 1, 500L, null),
                TvAppCacheEntity(tvId, "com.netflix.ninja", "Netflix Updated", "Main2", "Video", false, true, 100L, 200L, 2, 600L, null),
                TvAppCacheEntity(tvId, "org.videolan.vlc", "VLC", "Main", "Video", false, true, 150L, 150L, 1, 600L, null),
            ),
        )

        val cached = dao.observeCachedApps(tvId).first()
        assertEquals(2, cached.size)
        assertEquals("Netflix Updated", cached.first { it.packageName == "com.netflix.ninja" }.appName)

        dao.upsertShortcut(AppShortcutEntity(tvId, "com.netflix.ninja", isFavorite = true, displayOrder = 0))
        dao.upsertShortcut(AppShortcutEntity(tvId, "org.videolan.vlc", isFavorite = true, displayOrder = 1))
        dao.upsertShortcut(AppShortcutEntity(tvId, "com.hidden.tool", isHidden = true, isManual = true, manualLabel = "Tool"))

        dao.replaceFavoriteOrder(tvId, listOf("org.videolan.vlc", "com.netflix.ninja"))

        val shortcuts = dao.observeShortcuts(tvId).first().associateBy { it.packageName }
        assertEquals(0, shortcuts["org.videolan.vlc"]?.displayOrder)
        assertEquals(1, shortcuts["com.netflix.ninja"]?.displayOrder)
        assertTrue(shortcuts["com.hidden.tool"]?.isHidden == true)
        assertTrue(shortcuts["com.hidden.tool"]?.isManual == true)
    }

    @Test
    fun roomPersistence_marksUninstalledWhileKeepingOfflineCacheAndP4MetadataSlots() = runTest {
        dao.upsertCachedApps(
            listOf(
                TvAppCacheEntity(tvId, "com.demo.stream", "StreamApp", "Main", "Video", false, true, 10L, 10L, 1, 100L, null),
            ),
        )
        dao.upsertShortcut(
            AppShortcutEntity(
                tvDeviceId = tvId,
                packageName = "com.demo.stream",
                isFavorite = true,
                customLabel = "Living Room Stream",
                customIconUri = "content://custom/icon.png",
                accentColorHex = "#00E5FF",
            ),
        )

        dao.markAppsUninstalled(tvId, listOf("com.demo.stream"), syncedAtMs = 999L)

        val cached = dao.getCachedAppsOnce(tvId)
        assertEquals(1, cached.size)
        assertFalse(cached.first().isInstalled)

        val sc = dao.getShortcut(tvId, "com.demo.stream")
        assertNotNull(sc)
        assertEquals("Living Room Stream", sc?.customLabel)
        assertEquals("content://custom/icon.png", sc?.customIconUri)
        assertEquals("#00E5FF", sc?.accentColorHex)
    }

    @Test
    fun iconCache_storesBoundedPng_replacesOldVersion_andConfinesPaths() {
        val cache = AppIconCache(context)
        val tinyPng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

        val savedV1 = cache.saveIconPng(tvId, "com.netflix.ninja", 1, tinyPng)
        assertNotNull(savedV1)
        assertTrue(savedV1!!.exists())

        val savedV2 = cache.saveIconPng(tvId, "com.netflix.ninja", 2, tinyPng)
        assertNotNull(savedV2)
        assertTrue(savedV2!!.exists())
        assertFalse("Old version file should be pruned", savedV1.exists())

        // Oversized payload (> 64 KB) must be rejected
        val oversized = ByteArray(CompanionProtocolCodec.MAX_ICON_BYTES + 1) { 1 }
        assertNull(cache.saveIconPng(tvId, "com.huge.icon", 1, oversized))

        // Path traversal input is safely hashed and strictly confined inside cache root
        val traversalSaved = cache.saveIconPng("../../evil", "../pkg", 1, tinyPng)
        assertNotNull(traversalSaved)
        assertTrue(traversalSaved!!.canonicalPath.startsWith(context.cacheDir.canonicalPath))

        cache.clearForDevice(tvId)
        assertNull(cache.getIconFileIfExists(tvId, "com.netflix.ninja", 2))
    }
}
