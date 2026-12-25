package com.example.jaasremote.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppShortcutDao {

    @Query("SELECT * FROM tv_apps_cache WHERE tvDeviceId = :tvDeviceId ORDER BY appName COLLATE NOCASE ASC")
    fun observeCachedApps(tvDeviceId: String): Flow<List<TvAppCacheEntity>>

    @Query("SELECT * FROM tv_apps_cache WHERE tvDeviceId = :tvDeviceId")
    suspend fun getCachedAppsOnce(tvDeviceId: String): List<TvAppCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedApps(apps: List<TvAppCacheEntity>)

    @Query("UPDATE tv_apps_cache SET isInstalled = 0, lastSyncedAtMs = :syncedAtMs WHERE tvDeviceId = :tvDeviceId AND packageName IN (:packageNames)")
    suspend fun markAppsUninstalled(tvDeviceId: String, packageNames: List<String>, syncedAtMs: Long)

    @Query("UPDATE tv_apps_cache SET localIconPath = :iconPath WHERE tvDeviceId = :tvDeviceId AND packageName = :packageName")
    suspend fun updateIconPath(tvDeviceId: String, packageName: String, iconPath: String)

    @Query("SELECT * FROM app_shortcuts WHERE tvDeviceId = :tvDeviceId ORDER BY displayOrder ASC, addedAtMs ASC")
    fun observeShortcuts(tvDeviceId: String): Flow<List<AppShortcutEntity>>

    @Query("SELECT * FROM app_shortcuts WHERE tvDeviceId = :tvDeviceId AND packageName = :packageName LIMIT 1")
    suspend fun getShortcut(tvDeviceId: String, packageName: String): AppShortcutEntity?

    @Query("SELECT COALESCE(MAX(displayOrder), -1) FROM app_shortcuts WHERE tvDeviceId = :tvDeviceId AND isFavorite = 1")
    suspend fun getMaxFavoriteOrder(tvDeviceId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortcut(shortcut: AppShortcutEntity)

    @Query("UPDATE app_shortcuts SET displayOrder = :order WHERE tvDeviceId = :tvDeviceId AND packageName = :packageName")
    suspend fun updateShortcutOrder(tvDeviceId: String, packageName: String, order: Int)

    @Query("DELETE FROM app_shortcuts WHERE tvDeviceId = :tvDeviceId AND packageName = :packageName")
    suspend fun deleteShortcut(tvDeviceId: String, packageName: String)

    @Transaction
    suspend fun replaceFavoriteOrder(tvDeviceId: String, orderedPackages: List<String>) {
        orderedPackages.forEachIndexed { index, pkg ->
            updateShortcutOrder(tvDeviceId, pkg, index)
        }
    }

    @Query("DELETE FROM tv_apps_cache WHERE tvDeviceId = :tvDeviceId")
    suspend fun clearCacheForDevice(tvDeviceId: String)
}
