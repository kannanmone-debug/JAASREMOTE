package com.example.jaasremote.data.db

import androidx.room.Entity
import androidx.room.Index

/**
 * Offline cache of real apps retrieved from the paired JAAS Remote TV Companion.
 * Composite primary key (tvDeviceId, packageName) guarantees zero duplicate records.
 */
@Entity(
    tableName = "tv_apps_cache",
    primaryKeys = ["tvDeviceId", "packageName"],
    indices = [Index(value = ["tvDeviceId"])],
)
data class TvAppCacheEntity(
    val tvDeviceId: String,
    val packageName: String,
    val appName: String,
    val launchActivity: String,
    val category: String,
    val isSystemApp: Boolean,
    val isInstalled: Boolean,
    val installedAtMs: Long,
    val updatedAtMs: Long,
    val iconVersion: Int,
    val lastSyncedAtMs: Long,
    val localIconPath: String?,
)

/**
 * Persistent user-authored shortcut metadata stored strictly in Room.
 * Avoids duplicating app metadata that belongs in [TvAppCacheEntity].
 * Nullable columns at the bottom reserve clean schema slots for P4 customization.
 */
@Entity(
    tableName = "app_shortcuts",
    primaryKeys = ["tvDeviceId", "packageName"],
    indices = [Index(value = ["tvDeviceId", "isFavorite", "displayOrder"])],
)
data class AppShortcutEntity(
    val tvDeviceId: String,
    val packageName: String,
    val isFavorite: Boolean = false,
    val displayOrder: Int = 0,
    val isHidden: Boolean = false,
    val isManual: Boolean = false,
    val manualLabel: String? = null,
    val addedAtMs: Long = System.currentTimeMillis(),
    // P4 reserved extension columns
    val customLabel: String? = null,
    val customIconUri: String? = null,
    val accentColorHex: String? = null,
)
