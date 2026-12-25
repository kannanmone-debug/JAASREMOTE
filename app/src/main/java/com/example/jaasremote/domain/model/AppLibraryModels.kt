package com.example.jaasremote.domain.model

/**
 * Domain representation of a real TV-installed app combined with Room user shortcut metadata.
 * Nullable customization fields reserve clean compatibility for P4 without implementing P4 UI.
 */
data class TvAppItem(
    val tvDeviceId: String,
    val packageName: String,
    val appName: String,
    val launchActivity: String,
    val category: String,
    val isSystemApp: Boolean,
    val isInstalled: Boolean,
    val installedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val iconVersion: Int = 1,
    val localIconPath: String? = null,
    val isFavorite: Boolean = false,
    val displayOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val isManual: Boolean = false,
    // P4 extension points (reserved nullable metadata)
    val customLabel: String? = null,
    val customIconUri: String? = null,
    val accentColorHex: String? = null,
) {
    val effectiveLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: appName
}

enum class AppLibraryFilter(val label: String) {
    ALL("All Apps"),
    FAVORITES("Favourites"),
    HIDDEN("Hidden"),
}

enum class AppLibrarySort(val label: String) {
    ALPHABETICAL("A–Z"),
    RECENTLY_ADDED("Recently Added"),
}

enum class AppLibraryViewMode {
    GRID,
    LIST,
}

enum class CompanionConnectionStatus {
    NOT_PAIRED,
    DISCONNECTED,
    DISCOVERING,
    CONNECTING,
    CONNECTED,
    UNAUTHORIZED,
    ERROR,
}

data class DiscoveredCompanion(
    val serviceName: String,
    val deviceName: String,
    val host: String,
    val port: Int,
    val model: String = "Android TV",
)

data class CompanionCredential(
    val tvDeviceId: String,
    val companionDeviceId: String,
    val deviceName: String,
    val host: String,
    val port: Int,
    val authToken: String,
    val certFingerprintHex: String,
    val lastConnectedAtMs: Long = 0L,
)

data class CompanionState(
    val status: CompanionConnectionStatus = CompanionConnectionStatus.NOT_PAIRED,
    val deviceName: String? = null,
    val host: String? = null,
    val port: Int = 6490,
    val isPaired: Boolean = false,
    val isAuthenticated: Boolean = false,
    val lastConnectedAtMs: Long = 0L,
    val lastRefreshedAtMs: Long = 0L,
    val appCount: Int = 0,
    val lastDiffSummary: String? = null,
    val errorMessage: String? = null,
)

/**
 * Clean P4 extension contract reserved for custom app names, icons, colours,
 * drag-and-drop shortcut builder, home screen widgets, and Quick Settings Tile.
 */
interface AppShortcutCustomizationExtension {
    suspend fun setCustomLabel(tvDeviceId: String, packageName: String, label: String?)
    suspend fun setCustomIconUri(tvDeviceId: String, packageName: String, uri: String?)
    suspend fun setAccentColorHex(tvDeviceId: String, packageName: String, colorHex: String?)
    suspend fun exportShortcutsSnapshot(tvDeviceId: String): String
}
