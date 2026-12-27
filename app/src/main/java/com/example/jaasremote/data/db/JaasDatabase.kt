package com.example.jaasremote.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        TvAppCacheEntity::class,
        AppShortcutEntity::class,
        RemoteProfileEntity::class,
        CustomButtonEntity::class,
        WidgetConfigEntity::class,
        InputProfileEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class JaasDatabase : RoomDatabase() {
    abstract fun appShortcutDao(): AppShortcutDao
    abstract fun customizationDao(): CustomizationDao
    abstract fun inputStudioDao(): InputStudioDao

    companion object {
        /** Safe additive migration preserving all existing P1/P2/P3 cached TV apps and shortcuts. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `remote_profiles` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `uiStyle` TEXT NOT NULL,
                        `layoutPreset` TEXT NOT NULL,
                        `hiddenButtonsCsv` TEXT NOT NULL,
                        `dpadEnabled` INTEGER NOT NULL,
                        `navRowEnabled` INTEGER NOT NULL,
                        `audioRowEnabled` INTEGER NOT NULL,
                        `buttonSizeScale` REAL NOT NULL,
                        `buttonSpacingDp` INTEGER NOT NULL,
                        `cornerRadiusDp` INTEGER NOT NULL,
                        `buttonTransparency` REAL NOT NULL,
                        `glassBlurDp` INTEGER NOT NULL,
                        `glowIntensity` REAL NOT NULL,
                        `backgroundStyle` TEXT NOT NULL,
                        `accentColorHex` TEXT NOT NULL,
                        `iconSizeScale` REAL NOT NULL,
                        `showLabels` INTEGER NOT NULL,
                        `dpadScale` REAL NOT NULL,
                        `slotOrderCsv` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_buttons` (
                        `id` TEXT NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `icon` TEXT NOT NULL,
                        `colorHex` TEXT NOT NULL,
                        `sizeScale` REAL NOT NULL,
                        `shape` TEXT NOT NULL,
                        `positionOrder` INTEGER NOT NULL,
                        `tapAction` TEXT NOT NULL,
                        `tapAppPackage` TEXT,
                        `longPressAction` TEXT NOT NULL,
                        `longPressAppPackage` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_custom_buttons_profileId_positionOrder` ON `custom_buttons` (`profileId`, `positionOrder`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `widget_configs` (
                        `appWidgetId` INTEGER NOT NULL,
                        `widgetType` TEXT NOT NULL,
                        `appearance` TEXT NOT NULL,
                        `accentColorHex` TEXT NOT NULL,
                        `selectedButtonsCsv` TEXT NOT NULL,
                        `selectedAppPackagesCsv` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`appWidgetId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        /** Safe additive migration introducing Keyboard & Mouse Studio profiles while preserving all P1–P5 data. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `input_profiles` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `activeKeyboardLayout` TEXT NOT NULL,
                        `activeMouseMode` TEXT NOT NULL,
                        `keyboardConfigJson` TEXT NOT NULL,
                        `mouseConfigJson` TEXT NOT NULL,
                        `customButtonsJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideJaasDatabase(@ApplicationContext context: Context): JaasDatabase =
        Room.databaseBuilder(
            context,
            JaasDatabase::class.java,
            "jaas_remote_local.db",
        ).addMigrations(JaasDatabase.MIGRATION_1_2, JaasDatabase.MIGRATION_2_3).build()

    @Provides
    fun provideAppShortcutDao(db: JaasDatabase): AppShortcutDao = db.appShortcutDao()

    @Provides
    fun provideCustomizationDao(db: JaasDatabase): CustomizationDao = db.customizationDao()

    @Provides
    fun provideInputStudioDao(db: JaasDatabase): InputStudioDao = db.inputStudioDao()
}
