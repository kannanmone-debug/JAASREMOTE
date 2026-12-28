package com.example

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.db.CustomButtonEntity
import com.example.jaasremote.data.db.CustomizationDao
import com.example.jaasremote.data.db.JaasDatabase
import com.example.jaasremote.data.db.WidgetConfigEntity
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.CustomButtonAction
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.CustomButtonIcon
import com.example.jaasremote.domain.model.CustomButtonShape
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.LiquidGlassOpticTokens
import com.example.jaasremote.domain.model.RemoteBackgroundStyle
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSectionSlot
import com.example.jaasremote.domain.model.TvDevice
import com.example.jaasremote.domain.model.WidgetAppearance
import com.example.jaasremote.domain.model.WidgetInstanceConfig
import com.example.jaasremote.domain.model.WidgetType
import com.example.jaasremote.tile.JaasQuickSettingsTileService
import com.example.jaasremote.widget.JaasWidgetHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
class P4CustomizationAndWidgetsTest {

    private lateinit var context: Context
    private lateinit var db: JaasDatabase
    private lateinit var dao: CustomizationDao
    private lateinit var prefs: JaasPreferencesStore
    private lateinit var repo: CustomizationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, JaasDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.customizationDao()
        prefs = JaasPreferencesStore(context)
        repo = CustomizationRepository(dao, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun migration1To2_preservesP3Data_andMatchesRoomV2Schema() = runTest {
        val dbName = "test_migration_v1_to_v2.db"
        context.deleteDatabase(dbName)

        // Create authentic v1 SQLite database containing P3 tables and rows
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                sqLiteDb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tv_apps_cache` (
                        `tvDeviceId` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `launchActivity` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isSystemApp` INTEGER NOT NULL,
                        `isInstalled` INTEGER NOT NULL,
                        `installedAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `iconVersion` INTEGER NOT NULL,
                        `lastSyncedAtMs` INTEGER NOT NULL,
                        `localIconPath` TEXT,
                        PRIMARY KEY(`tvDeviceId`, `packageName`)
                    )
                    """.trimIndent(),
                )
                sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_tv_apps_cache_tvDeviceId` ON `tv_apps_cache` (`tvDeviceId`)")
                sqLiteDb.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_shortcuts` (
                        `tvDeviceId` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `displayOrder` INTEGER NOT NULL,
                        `isHidden` INTEGER NOT NULL,
                        `isManual` INTEGER NOT NULL,
                        `manualLabel` TEXT,
                        `addedAtMs` INTEGER NOT NULL,
                        `customLabel` TEXT,
                        `customIconUri` TEXT,
                        `accentColorHex` TEXT,
                        PRIMARY KEY(`tvDeviceId`, `packageName`)
                    )
                    """.trimIndent(),
                )
                sqLiteDb.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_app_shortcuts_tvDeviceId_isFavorite_displayOrder` ON `app_shortcuts` (`tvDeviceId`, `isFavorite`, `displayOrder`)",
                )
                sqLiteDb.execSQL(
                    """
                    INSERT INTO `tv_apps_cache`
                    VALUES ('mibox4_1', 'com.google.android.youtube.tv', 'YouTube', 'Main', 'Video', 0, 1, 10, 20, 1, 30, NULL)
                    """.trimIndent(),
                )
                sqLiteDb.execSQL(
                    """
                    INSERT INTO `app_shortcuts`
                    VALUES ('mibox4_1', 'com.google.android.youtube.tv', 1, 0, 0, 0, NULL, 100, 'My YT', NULL, '#22D3EE')
                    """.trimIndent(),
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build(),
        )
        helper.writableDatabase.close()
        helper.close()

        // Reopen with Room v3 and explicit MIGRATION_1_2 + MIGRATION_2_3 (no destructive fallback)
        val migratedDb = Room.databaseBuilder(context, JaasDatabase::class.java, dbName)
            .addMigrations(JaasDatabase.MIGRATION_1_2, JaasDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val cachedApps = migratedDb.appShortcutDao().getCachedAppsOnce("mibox4_1")
            assertEquals(1, cachedApps.size)
            assertEquals("YouTube", cachedApps.first().appName)

            val shortcut = requireNotNull(migratedDb.appShortcutDao().getShortcut("mibox4_1", "com.google.android.youtube.tv"))
            assertTrue(shortcut.isFavorite)
            assertEquals("My YT", shortcut.customLabel)
            assertEquals("#22D3EE", shortcut.accentColorHex)

            // Verify all three P4 tables work immediately after migration
            val migratedDao = migratedDb.customizationDao()
            assertEquals(0, migratedDao.getProfileCount())
            migratedDao.insertProfilesIfAbsent(
                RemoteProfile.builtInDefaults(1000L).map {
                    com.example.jaasremote.data.db.RemoteProfileEntity(
                        id = it.id,
                        name = it.name,
                        isDefault = it.isDefault,
                        isBuiltIn = it.isBuiltIn,
                        uiStyle = it.uiStyle.name,
                        layoutPreset = it.customization.layoutPreset.name,
                        hiddenButtonsCsv = "",
                        dpadEnabled = it.customization.dpadEnabled,
                        navRowEnabled = it.customization.navRowEnabled,
                        audioRowEnabled = it.customization.audioRowEnabled,
                        buttonSizeScale = it.customization.buttonSizeScale,
                        buttonSpacingDp = it.customization.buttonSpacingDp,
                        cornerRadiusDp = it.customization.cornerRadiusDp,
                        buttonTransparency = it.customization.buttonTransparency,
                        glassBlurDp = it.customization.glassBlurDp,
                        glowIntensity = it.customization.glowIntensity,
                        backgroundStyle = it.customization.backgroundStyle.name,
                        accentColorHex = it.customization.accentColorHex,
                        iconSizeScale = it.customization.iconSizeScale,
                        showLabels = it.customization.showLabels,
                        dpadScale = it.customization.dpadScale,
                        slotOrderCsv = it.slotOrder.joinToString(","),
                        updatedAtMs = it.updatedAtMs,
                    )
                },
            )
            assertEquals(4, migratedDao.getProfileCount())

            migratedDao.upsertCustomButton(
                CustomButtonEntity(
                    id = "btn_mig_1",
                    profileId = RemoteProfile.ID_STANDARD,
                    name = "Menu",
                    label = "Menu",
                    icon = CustomButtonIcon.MENU.name,
                    colorHex = "#22D3EE",
                    sizeScale = 1.0f,
                    shape = CustomButtonShape.ROUNDED.name,
                    positionOrder = 0,
                    tapAction = CustomButtonAction.MENU.name,
                    tapAppPackage = null,
                    longPressAction = CustomButtonAction.NONE.name,
                    longPressAppPackage = null,
                ),
            )
            assertEquals(1, migratedDao.getCustomButtonsOnce(RemoteProfile.ID_STANDARD).size)

            migratedDao.upsertWidgetConfig(
                WidgetConfigEntity(
                    appWidgetId = 42,
                    widgetType = WidgetType.MINI_REMOTE.name,
                    appearance = WidgetAppearance.GLASS.name,
                    accentColorHex = "#34D399",
                    selectedButtonsCsv = "",
                    selectedAppPackagesCsv = "",
                    updatedAtMs = 5000L,
                ),
            )
            assertEquals("GLASS", migratedDao.getWidgetConfig(42)?.appearance)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun profileLifecycle_seedsBuiltIns_duplicatesRenamesAndProtectsStandardProfile() = runTest {
        repo.ensureBuiltInProfilesSeeded()
        val seeded = repo.profilesFlow.first()
        assertEquals(4, seeded.size)
        assertTrue(seeded.any { it.id == RemoteProfile.ID_STANDARD && it.isDefault })
        assertTrue(seeded.any { it.id == RemoteProfile.ID_COMPACT })
        assertTrue(seeded.any { it.id == RemoteProfile.ID_MEDIA })
        assertTrue(seeded.any { it.id == RemoteProfile.ID_CUSTOM })

        // Standard built-in profile must be protected from deletion
        val deleteStdResult = repo.deleteProfile(RemoteProfile.ID_STANDARD)
        assertTrue(deleteStdResult.isFailure)

        // Add a custom button to Standard, duplicate it, rename copy, set default, then delete copy
        repo.saveCustomButton(
            CustomButtonDefinition(
                id = "btn_std_1",
                profileId = RemoteProfile.ID_STANDARD,
                name = "TV Menu",
                label = "Menu",
                tapAction = CustomButtonAction.MENU,
                positionOrder = 0,
            ),
        )
        val duplicated = requireNotNull(repo.duplicateProfile(RemoteProfile.ID_STANDARD, "Living Room Copy"))
        assertFalse(duplicated.isBuiltIn)
        assertEquals(1, dao.getCustomButtonsOnce(duplicated.id).size)

        repo.renameProfile(duplicated.id, "Bedroom Night")
        assertEquals("Bedroom Night", dao.getProfileById(duplicated.id)?.name)

        repo.setDefaultProfile(duplicated.id)
        assertTrue(dao.getProfileById(duplicated.id)?.isDefault == true)
        assertFalse(dao.getProfileById(RemoteProfile.ID_STANDARD)?.isDefault == true)

        // Deleting duplicated default profile deletes its buttons and promotes fallback default
        val deleteDupResult = repo.deleteProfile(duplicated.id)
        assertTrue(deleteDupResult.isSuccess)
        assertNull(dao.getProfileById(duplicated.id))
        assertTrue(dao.getCustomButtonsOnce(duplicated.id).isEmpty())
        assertTrue(dao.getProfilesOnce().any { it.isDefault })
    }

    @Test
    fun customButtonLifecycle_crudDuplicateReorderReset_andRealMenuKeycode() = runTest {
        assertEquals(82, RemoteCommand.MENU.androidKeyCode)
        assertEquals(RemoteCommand.MENU, CustomButtonAction.MENU.remoteCommand)
        assertTrue(CustomButtonAction.LAUNCH_FAVORITE_APP.isLaunchApp)

        val pId = RemoteProfile.ID_STANDARD
        val b1 = repo.saveCustomButton(
            CustomButtonDefinition(
                id = "",
                profileId = pId,
                name = "Menu",
                label = "Menu",
                icon = CustomButtonIcon.MENU,
                colorHex = "#22D3EE",
                sizeScale = 1.9f, // clamped to 1.4f
                positionOrder = -1,
                tapAction = CustomButtonAction.MENU,
            ),
        )
        assertEquals(1.4f, b1.sizeScale, 0.001f)
        assertEquals(0, b1.positionOrder)

        val b2 = repo.saveCustomButton(
            CustomButtonDefinition(
                id = "",
                profileId = pId,
                name = "YouTube",
                label = "YT",
                icon = CustomButtonIcon.TV,
                positionOrder = -1,
                tapAction = CustomButtonAction.LAUNCH_FAVORITE_APP,
                tapAppPackage = "com.google.android.youtube.tv",
            ),
        )
        assertEquals(1, b2.positionOrder)

        val b3 = requireNotNull(repo.duplicateCustomButton(b1.id, pId))
        assertEquals(2, b3.positionOrder)

        // Reorder: b3, b2, b1
        repo.reorderCustomButtons(pId, listOf(b3.id, b2.id, b1.id))
        val reordered = repo.observeCustomButtons(pId).first()
        assertEquals(listOf(b3.id, b2.id, b1.id), reordered.map { it.id })

        repo.deleteCustomButton(b2.id)
        assertEquals(2, repo.observeCustomButtons(pId).first().size)

        repo.resetCustomButtons(pId)
        assertTrue(repo.observeCustomButtons(pId).first().isEmpty())
    }

    @Test
    fun customizationConfig_sanitizesBounds_andEnforcesVisibilityToggles() {
        val raw = RemoteCustomizationConfig(
            hiddenButtons = setOf(BuiltInButtonId.VOICE, BuiltInButtonId.POWER),
            dpadEnabled = false,
            navRowEnabled = true,
            audioRowEnabled = false,
            buttonSizeScale = 3.0f,
            buttonSpacingDp = 1,
            cornerRadiusDp = 99,
            buttonTransparency = 0.02f,
            glassBlurDp = 100,
            glowIntensity = -5f,
            iconSizeScale = 0.2f,
            dpadScale = 4.0f,
        )
        val clamped = raw.sanitized()
        assertEquals(1.30f, clamped.buttonSizeScale, 0.001f)
        assertEquals(6, clamped.buttonSpacingDp)
        assertEquals(32, clamped.cornerRadiusDp)
        assertEquals(0.15f, clamped.buttonTransparency, 0.001f)
        assertEquals(36, clamped.glassBlurDp)
        assertEquals(0f, clamped.glowIntensity, 0.001f)
        assertEquals(0.80f, clamped.iconSizeScale, 0.001f)
        assertEquals(1.20f, clamped.dpadScale, 0.001f)

        assertFalse(clamped.isVisible(BuiltInButtonId.POWER))
        assertFalse(clamped.isVisible(BuiltInButtonId.VOICE))
        assertFalse(clamped.isVisible(BuiltInButtonId.DPAD))
        assertFalse(clamped.isVisible(BuiltInButtonId.VOLUME_ROCKER))
        assertFalse(clamped.isVisible(BuiltInButtonId.MUTE))
        assertTrue(clamped.isVisible(BuiltInButtonId.BACK))
        assertTrue(clamped.isVisible(BuiltInButtonId.HOME))
    }

    @Test
    fun sectionSlotOrder_deduplicatesFiltersUnknown_andPreservesCustomOrder() {
        val custom = listOf(
            RemoteSectionSlot.DPAD.key,
            "UNKNOWN_SLOT",
            RemoteSectionSlot.FAVORITES.key,
            RemoteSectionSlot.DPAD.key,
        )
        val sanitized = RemoteSectionSlot.sanitizeOrder(custom)
        assertEquals(RemoteSectionSlot.entries.size, sanitized.size)
        assertEquals(RemoteSectionSlot.DPAD.key, sanitized[0])
        assertEquals(RemoteSectionSlot.FAVORITES.key, sanitized[1])
        assertFalse(sanitized.contains("UNKNOWN_SLOT"))
        assertTrue(sanitized.contains(RemoteSectionSlot.AUDIO_ROW.key))
        assertTrue(sanitized.contains(RemoteSectionSlot.NAV_ROW.key))
    }

    @Test
    fun widgetConfigPersistence_savesUpdatesReadsAndDeletes() = runTest {
        val cfg = WidgetInstanceConfig(
            appWidgetId = 101,
            widgetType = WidgetType.FAVORITE_APPS,
            appearance = WidgetAppearance.GLASS,
            accentColorHex = "#8B5CF6",
            selectedButtons = listOf("POWER", "HOME"),
            selectedAppPackages = listOf("com.google.android.youtube.tv", "com.netflix.ninja"),
        )
        repo.saveWidgetConfig(cfg)
        val loaded = requireNotNull(repo.getWidgetConfig(101))
        assertEquals(WidgetType.FAVORITE_APPS, loaded.widgetType)
        assertEquals(WidgetAppearance.GLASS, loaded.appearance)
        assertEquals("#8B5CF6", loaded.accentColorHex)
        assertEquals(listOf("com.google.android.youtube.tv", "com.netflix.ninja"), loaded.selectedAppPackages)

        repo.deleteWidgetConfig(101)
        assertNull(repo.getWidgetConfig(101))
    }

    @Test
    fun widgetRenderer_appliesAppearancesAndHonestConnectionStatus() {
        val views = RemoteViews(context.packageName, R.layout.widget_mini_remote)
        JaasWidgetHelper.applyAppearance(
            views,
            WidgetInstanceConfig(1, WidgetType.MINI_REMOTE, WidgetAppearance.LIGHT, "#3B82F6"),
        )
        JaasWidgetHelper.applyConnectionStatus(views, ConnectionState.Disconnected)
        val inflatedDisconnected = views.apply(context, null)
        val statusText = inflatedDisconnected.findViewById<android.widget.TextView>(R.id.widget_status)
        assertEquals("Disconnected · Tap to open", statusText.text.toString())

        val testDevice = TvDevice(id = "mibox4_1", name = "Mi Box 4K", host = "192.168.1.50")
        JaasWidgetHelper.applyConnectionStatus(
            views,
            ConnectionState.Connected(testDevice, ActiveProtocol.ANDROID_TV_REMOTE_V2, verifiedAtMs = 12345L),
        )
        val inflatedConnected = views.apply(context, null)
        val connectedText = inflatedConnected.findViewById<android.widget.TextView>(R.id.widget_status)
        assertEquals("Connected · ${ActiveProtocol.ANDROID_TV_REMOTE_V2.shortLabel}", connectedText.text.toString())
    }

    @Test
    fun quickSettingsTileAndAccentFallback_behaveSafely() {
        val tile = JaasQuickSettingsTileService()
        assertNotNull(tile)
        assertEquals(Color.parseColor("#22D3EE"), JaasWidgetHelper.parseAccentInt("not-a-color"))
        assertEquals(Color.parseColor("#34D399"), JaasWidgetHelper.parseAccentInt("#34D399"))
    }

    @Test
    fun liquidGlassOpticTokens_respectBoundsAndScaleWithOpticSliders() {
        val low = LiquidGlassOpticTokens.compute(
            transparency = 0.15f,
            glassBlurDp = 8,
            glowIntensity = 0f,
            isDark = true,
            pressed = false,
        )
        val high = LiquidGlassOpticTokens.compute(
            transparency = 0.90f,
            glassBlurDp = 36,
            glowIntensity = 1.0f,
            isDark = true,
            pressed = false,
        )
        val pressed = LiquidGlassOpticTokens.compute(
            transparency = 0.50f,
            glassBlurDp = 22,
            glowIntensity = 0.45f,
            isDark = false,
            pressed = true,
        )
        assertTrue(high.fillTopAlpha > low.fillTopAlpha)
        assertTrue(high.rimTopAlpha > low.rimTopAlpha)
        assertTrue(high.upperSheenAlpha > low.upperSheenAlpha)
        assertTrue(high.ambientGlowAlpha > low.ambientGlowAlpha)
        assertTrue(pressed.fillTopAlpha in 0f..1f)
        assertTrue(pressed.rimTopAlpha in 0f..1f)
    }

    @Test
    fun remoteGridEngine_wiresVisibilityEffectiveGapAndButtonDpadScaling() {
        val baseItems = RemoteGridEngine.itemsForModel(
            model = RemoteScreenModel.REAL_TV_REMOTE,
            installedApps = emptyList(),
            isGlassStyle = true,
        )
        val hiddenCfg = RemoteCustomizationConfig(
            dpadEnabled = false,
            navRowEnabled = false,
            audioRowEnabled = false,
            hiddenButtons = setOf(BuiltInButtonId.POWER),
            buttonSpacingDp = 18,
            buttonSizeScale = 1.25f,
            dpadScale = 0.85f,
        )
        val filtered = RemoteGridEngine.applyCustomizationVisibility(baseItems, hiddenCfg)
        assertTrue(filtered.filter { it.action == "CMD:POWER" || RemoteGridEngine.isDpadOrPad(it) }.all { it.isHidden })
        assertTrue(filtered.filter { it.action == "CMD:BACK" || it.action == "CMD:HOME" }.all { it.isHidden })

        val normalGap = RemoteGridEngine.effectiveGridGapDp(GridSpacingPreset.NORMAL, RemoteCustomizationConfig(buttonSpacingDp = 10))
        val widerGap = RemoteGridEngine.effectiveGridGapDp(GridSpacingPreset.NORMAL, RemoteCustomizationConfig(buttonSpacingDp = 18))
        assertTrue(widerGap > normalGap)

        val defaultHeights = RemoteGridEngine.computeRowHeightsDp(baseItems, normalGap, buttonSizeScale = 1.0f, dpadScale = 1.0f)
        val scaledHeights = RemoteGridEngine.computeRowHeightsDp(baseItems, normalGap, buttonSizeScale = 1.25f, dpadScale = 1.18f)
        assertTrue(scaledHeights.sum() > defaultHeights.sum())
    }

    @Test
    fun backgroundStyles_exposeThreeStopPalettes_andActiveCustomizationUpdatesSelectedProfile() = runTest {
        RemoteBackgroundStyle.entries.forEach { style ->
            assertEquals(3, style.backdropColors().size)
        }

        repo.ensureBuiltInProfilesSeeded()
        repo.selectProfile(RemoteProfile.ID_COMPACT)
        repo.updateActiveCustomization { profile ->
            profile.copy(
                customization = profile.customization.copy(
                    buttonSizeScale = 1.18f,
                    dpadScale = 0.86f,
                    glowIntensity = 0.82f,
                    backgroundStyle = RemoteBackgroundStyle.MIDNIGHT_BLUE,
                    accentColorHex = "#34D399",
                ),
            )
        }

        val reloadedCompact = requireNotNull(repo.profilesFlow.first().firstOrNull { it.id == RemoteProfile.ID_COMPACT })
        assertEquals(1.18f, reloadedCompact.customization.buttonSizeScale, 0.001f)
        assertEquals(0.86f, reloadedCompact.customization.dpadScale, 0.001f)
        assertEquals(0.82f, reloadedCompact.customization.glowIntensity, 0.001f)
        assertEquals(RemoteBackgroundStyle.MIDNIGHT_BLUE, reloadedCompact.customization.backgroundStyle)
        assertEquals("#34D399", reloadedCompact.customization.accentColorHex)
    }
}
