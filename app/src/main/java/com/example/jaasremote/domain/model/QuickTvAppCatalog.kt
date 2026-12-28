package com.example.jaasremote.domain.model

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Built-in and user-customizable Quick TV App shortcut entry shown on the Remote screen
 * and offered in WidgetConfigActivity.
 *
 * Launching routes through authenticated TV Companion first, falling back seamlessly to
 * Android TV Remote v2 deep-link launch (`RemoteAppLinkLaunchRequest`) when Wi-Fi ATV v2
 * is connected — even if Bluetooth is the preferred transport for keys.
 */
data class QuickTvAppShortcut(
    val id: String,
    val label: String,
    val packageName: String,
    val deepLinkUri: String? = null,
    val colorHex: String = "#22D3EE",
    val isBuiltIn: Boolean = false,
) {
    val isAllApps: Boolean get() = packageName == PKG_ALL_APPS

    companion object {
        const val PKG_ALL_APPS = "__all_apps__"
        const val MSG_CONNECT_WIFI_TO_LAUNCH = "Connect Wi-Fi to launch TV apps"

        val YOUTUBE = QuickTvAppShortcut(
            id = "preset_youtube",
            label = "YouTube",
            packageName = "com.google.android.youtube.tv",
            deepLinkUri = "https://www.youtube.com/tv",
            colorHex = "#EF4444",
            isBuiltIn = true,
        )
        val NETFLIX = QuickTvAppShortcut(
            id = "preset_netflix",
            label = "Netflix",
            packageName = "com.netflix.ninja",
            deepLinkUri = "nflx://www.netflix.com/browse",
            colorHex = "#E50914",
            isBuiltIn = true,
        )
        val PRIME_VIDEO = QuickTvAppShortcut(
            id = "preset_prime",
            label = "Prime Video",
            packageName = "com.amazon.amazonvideo.livingroom",
            deepLinkUri = "https://app.primevideo.com",
            colorHex = "#00A8E1",
            isBuiltIn = true,
        )
        val HOTSTAR = QuickTvAppShortcut(
            id = "preset_hotstar",
            label = "Hotstar",
            packageName = "in.startv.hotstar",
            deepLinkUri = "https://www.hotstar.com",
            colorHex = "#2563EB",
            isBuiltIn = true,
        )
        val TV_SETTINGS = QuickTvAppShortcut(
            id = "preset_settings",
            label = "TV Settings",
            packageName = "com.android.tv.settings",
            deepLinkUri = "android-app://com.android.tv.settings",
            colorHex = "#64748B",
            isBuiltIn = true,
        )
        val ALL_APPS = QuickTvAppShortcut(
            id = "preset_all_apps",
            label = "All Apps",
            packageName = PKG_ALL_APPS,
            deepLinkUri = null,
            colorHex = "#22D3EE",
            isBuiltIn = true,
        )

        val DEFAULT_PRESETS: List<QuickTvAppShortcut> = listOf(
            YOUTUBE,
            NETFLIX,
            PRIME_VIDEO,
            HOTSTAR,
            TV_SETTINGS,
        )

        val ALL_PRESETS_WITH_LIBRARY: List<QuickTvAppShortcut> = DEFAULT_PRESETS + ALL_APPS

        /** Resolves a best-effort deep link URI for ATV v2 `RemoteAppLinkLaunchRequest`. */
        fun deepLinkForPackage(packageName: String, overrideUri: String? = null): String {
            if (!overrideUri.isNullOrBlank()) return overrideUri
            DEFAULT_PRESETS.firstOrNull { it.packageName == packageName }
                ?.deepLinkUri
                ?.let { return it }
            // Match JioHotstar / Hotstar package variants cleanly
            if (packageName.contains("hotstar", ignoreCase = true) ||
                packageName.contains("jiohotstar", ignoreCase = true)
            ) {
                return "https://www.hotstar.com"
            }
            return "android-app://$packageName"
        }

        /**
         * Resolves the Hotstar / JioHotstar preset to the actual installed Companion package
         * if its package differs on the user's TV (e.g. JioHotstar regional variant).
         */
        fun resolveHotstarPackage(installedApps: List<TvAppItem>): TvAppItem? =
            installedApps.firstOrNull {
                it.isInstalled && (
                    it.packageName.equals(HOTSTAR.packageName, ignoreCase = true) ||
                        it.packageName.contains("hotstar", ignoreCase = true) ||
                        it.effectiveLabel.contains("hotstar", ignoreCase = true)
                    )
            }

        /** Builds the final ordered list shown in the Remote quick strip. */
        fun resolveStripShortcuts(
            config: QuickAppsStripConfig,
            installedApps: List<TvAppItem>,
        ): List<QuickTvAppShortcut> {
            val installedByPkg = installedApps.filter { it.isInstalled }.associateBy { it.packageName }
            val hidden = config.hiddenPackages
            val result = mutableListOf<QuickTvAppShortcut>()

            fun addIfVisible(item: QuickTvAppShortcut) {
                if (item.packageName in hidden) return
                if (result.any { it.packageName == item.packageName }) return
                result += item
            }

            if (config.pinnedPackages.isEmpty()) {
                DEFAULT_PRESETS.forEach { preset ->
                    val resolvedApp = if (preset.packageName == HOTSTAR.packageName) {
                        resolveHotstarPackage(installedApps)
                    } else {
                        installedByPkg[preset.packageName]
                    }
                    if (resolvedApp != null) {
                        addIfVisible(
                            preset.copy(
                                label = resolvedApp.effectiveLabel.takeIf { it.isNotBlank() } ?: preset.label,
                                packageName = resolvedApp.packageName,
                            ),
                        )
                    } else {
                        addIfVisible(preset)
                    }
                }
                installedApps
                    .filter { it.isInstalled && it.isFavorite && !it.isHidden }
                    .sortedBy { it.displayOrder }
                    .forEach { fav ->
                        addIfVisible(
                            QuickTvAppShortcut(
                                id = "app_${fav.packageName}",
                                label = fav.effectiveLabel,
                                packageName = fav.packageName,
                                deepLinkUri = deepLinkForPackage(fav.packageName),
                                colorHex = fav.accentColorHex ?: "#22D3EE",
                                isBuiltIn = false,
                            ),
                        )
                    }
            } else {
                config.pinnedPackages.forEach { pkg ->
                    val preset = DEFAULT_PRESETS.firstOrNull { it.packageName == pkg }
                    val installed = installedByPkg[pkg]
                    val resolved = when {
                        preset != null && preset.packageName == HOTSTAR.packageName && installed == null -> {
                            val hs = resolveHotstarPackage(installedApps)
                            if (hs != null) {
                                preset.copy(label = hs.effectiveLabel, packageName = hs.packageName)
                            } else {
                                preset
                            }
                        }
                        preset != null -> preset.copy(
                            label = installed?.effectiveLabel?.takeIf { it.isNotBlank() } ?: preset.label,
                        )
                        installed != null -> QuickTvAppShortcut(
                            id = "app_${installed.packageName}",
                            label = installed.effectiveLabel,
                            packageName = installed.packageName,
                            deepLinkUri = deepLinkForPackage(installed.packageName),
                            colorHex = installed.accentColorHex ?: "#22D3EE",
                            isBuiltIn = false,
                        )
                        else -> QuickTvAppShortcut(
                            id = "custom_$pkg",
                            label = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                            packageName = pkg,
                            deepLinkUri = deepLinkForPackage(pkg),
                            isBuiltIn = false,
                        )
                    }
                    addIfVisible(resolved)
                }
            }
            return result
        }
    }
}

/** User preference snapshot for the Remote quick TV app shortcut strip (no Room migration). */
data class QuickAppsStripConfig(
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
)

object QuickAppShortcutsPrefs {
    private const val PREFS_NAME = "jaas_quick_app_shortcuts"
    private const val KEY_PINNED = "pinned_packages_json"
    private const val KEY_HIDDEN = "hidden_packages_json"

    fun load(context: Context): QuickAppsStripConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pinned = decodeStringList(prefs.getString(KEY_PINNED, null))
        val hidden = decodeStringList(prefs.getString(KEY_HIDDEN, null)).toSet()
        return QuickAppsStripConfig(pinnedPackages = pinned, hiddenPackages = hidden)
    }

    fun save(context: Context, config: QuickAppsStripConfig) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PINNED, JSONArray(config.pinnedPackages.distinct()).toString())
            .putString(KEY_HIDDEN, JSONArray(config.hiddenPackages.toList()).toString())
            .apply()
    }

    fun resetDefaults(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PINNED)
            .remove(KEY_HIDDEN)
            .apply()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }
}

/** Keeps unused org.json import clean? We use JSONArray; tiny helper for pure serialization tests. */
internal object QuickAppsJsonCodec {
    fun encodeConfig(config: QuickAppsStripConfig): String = JSONObject().apply {
        put("pinned", JSONArray(config.pinnedPackages))
        put("hidden", JSONArray(config.hiddenPackages.toList()))
    }.toString()

    fun decodeConfig(json: String): QuickAppsStripConfig = runCatching {
        val obj = JSONObject(json)
        val pinnedArr = obj.optJSONArray("pinned") ?: JSONArray()
        val hiddenArr = obj.optJSONArray("hidden") ?: JSONArray()
        QuickAppsStripConfig(
            pinnedPackages = List(pinnedArr.length()) { pinnedArr.optString(it) }.filter { it.isNotBlank() },
            hiddenPackages = List(hiddenArr.length()) { hiddenArr.optString(it) }.filter { it.isNotBlank() }.toSet(),
        )
    }.getOrDefault(QuickAppsStripConfig())
}
