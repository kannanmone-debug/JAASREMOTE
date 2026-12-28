package com.jaas.remote.tvcompanion.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import com.jaas.remote.tvcompanion.protocol.CompanionProtocol
import java.io.ByteArrayOutputStream

data class DiscoveredTvApp(
    val packageName: String,
    val appName: String,
    val launchActivity: String,
    val category: String,
    val isSystemApp: Boolean,
    val isInstalled: Boolean = true,
    val installedAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val iconVersion: Int = 1,
)

/**
 * Pure filter helper exposed for JVM unit testing so non-launchable background services
 * and duplicate Leanback/Launcher entries are always handled cleanly.
 */
object TvAppFilter {
    fun normalizeAndDeduplicate(
        rawEntries: List<DiscoveredTvApp>,
        excludedPackage: String,
    ): List<DiscoveredTvApp> {
        val byPackage = LinkedHashMap<String, DiscoveredTvApp>()
        for (entry in rawEntries) {
            if (entry.packageName == excludedPackage) continue
            if (!CompanionProtocol.isValidPackageName(entry.packageName)) continue
            if (entry.launchActivity.isBlank()) continue
            if (!byPackage.containsKey(entry.packageName)) {
                byPackage[entry.packageName] = entry
            }
        }
        return byPackage.values.sortedBy { it.appName.lowercase() }
    }

    fun categoryLabel(category: Int): String = when (category) {
        ApplicationInfo.CATEGORY_VIDEO -> "Video"
        ApplicationInfo.CATEGORY_AUDIO -> "Audio"
        ApplicationInfo.CATEGORY_GAME -> "Games"
        ApplicationInfo.CATEGORY_NEWS -> "News"
        ApplicationInfo.CATEGORY_SOCIAL -> "Social"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
        ApplicationInfo.CATEGORY_IMAGE -> "Photos"
        ApplicationInfo.CATEGORY_MAPS -> "Maps"
        else -> "Apps"
    }
}

interface TvAppCatalogSource {
    fun getInstalledApps(forceRefresh: Boolean = false): List<DiscoveredTvApp>
    fun getAppDetails(packageName: String): DiscoveredTvApp?
    fun getAppIconPng(packageName: String): ByteArray?
    fun launchApp(packageName: String, expectedActivity: String? = null): Result<String>
}

/**
 * Real Android TV PackageManager app discovery & validated launcher.
 * Queries CATEGORY_LEANBACK_LAUNCHER first (native Android TV apps), then
 * ACTION_MAIN + CATEGORY_LAUNCHER (sideloaded/standard apps with valid launch UI).
 */
class TvAppDiscoveryProvider(
    private val context: Context,
) : TvAppCatalogSource {

    private val lock = Any()
    private var cachedApps: List<DiscoveredTvApp> = emptyList()

    override fun getInstalledApps(forceRefresh: Boolean): List<DiscoveredTvApp> = synchronized(lock) {
        if (!forceRefresh && cachedApps.isNotEmpty()) {
            return cachedApps
        }
        val pm = context.packageManager
        val collected = mutableListOf<DiscoveredTvApp>()

        // 1. Android TV native Leanback apps
        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        queryActivities(pm, leanbackIntent).forEach { resolve ->
            resolve.activityInfo?.let { info ->
                buildRecord(pm, info.packageName, info.name, info.applicationInfo)?.let(collected::add)
            }
        }

        // 2. Standard launchable apps (e.g., sideloaded tools)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        queryActivities(pm, launcherIntent).forEach { resolve ->
            resolve.activityInfo?.let { info ->
                buildRecord(pm, info.packageName, info.name, info.applicationInfo)?.let(collected::add)
            }
        }

        cachedApps = TvAppFilter.normalizeAndDeduplicate(
            rawEntries = collected,
            excludedPackage = context.packageName,
        )
        cachedApps
    }

    override fun getAppDetails(packageName: String): DiscoveredTvApp? {
        if (!CompanionProtocol.isValidPackageName(packageName)) return null
        return getInstalledApps(forceRefresh = false).firstOrNull { it.packageName == packageName }
            ?: getInstalledApps(forceRefresh = true).firstOrNull { it.packageName == packageName }
    }

    override fun getAppIconPng(packageName: String): ByteArray? {
        if (!CompanionProtocol.isValidPackageName(packageName)) return null
        val app = getAppDetails(packageName) ?: return null
        return runCatching {
            val pm = context.packageManager
            val drawable: Drawable = runCatching {
                pm.getActivityIcon(ComponentName(app.packageName, app.launchActivity))
            }.getOrElse {
                pm.getApplicationIcon(app.packageName)
            }
            encodeDrawableToBoundedPng(drawable)
        }.getOrNull()
    }

    override fun launchApp(packageName: String, expectedActivity: String?): Result<String> {
        if (!CompanionProtocol.isValidPackageName(packageName)) {
            return Result.failure(IllegalArgumentException(CompanionProtocol.ERR_INVALID_PACKAGE))
        }
        // Special-case TV Settings & sub-pages: Android TV Settings often lacks a Leanback
        // launch intent on Mi Box / Android TV devices, so launch via Settings Intent actions first
        // and fall back to com.android.tv.settings.MainSettings.
        launchSettingsIntent(packageName)?.let { return it }

        val app = getAppDetails(packageName)
            ?: return Result.failure(NoSuchElementException(CompanionProtocol.ERR_APP_NOT_FOUND))

        val pm = context.packageManager
        val launchIntent = pm.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: pm.getLaunchIntentForPackage(app.packageName)
            ?: return Result.failure(IllegalStateException(CompanionProtocol.ERR_APP_NOT_LAUNCHABLE))

        // Strict verification: if caller specified an activity, ensure it matches the discovered activity.
        if (!expectedActivity.isNullOrBlank() && expectedActivity != app.launchActivity) {
            return Result.failure(SecurityException(CompanionProtocol.ERR_APP_NOT_LAUNCHABLE))
        }

        val resolvedComponent = launchIntent.resolveActivity(pm)
            ?: return Result.failure(IllegalStateException(CompanionProtocol.ERR_APP_NOT_LAUNCHABLE))

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(launchIntent)
            Result.success(resolvedComponent.className)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: CompanionProtocol.ERR_LAUNCH_FAILED, e))
        }
    }

    @Suppress("DEPRECATION")
    private fun queryActivities(pm: PackageManager, intent: Intent) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(intent, 0)
        }

    @Suppress("DEPRECATION")
    private fun buildRecord(
        pm: PackageManager,
        packageName: String,
        activityName: String,
        appInfo: ApplicationInfo?,
    ): DiscoveredTvApp? {
        if (appInfo == null) return null
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                pm.getPackageInfo(packageName, 0)
            }
        }.getOrNull() ?: return null

        val label = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
            .getOrDefault(packageName)
            .ifBlank { packageName }
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val categoryInt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) appInfo.category else -1
        val iconVersion = (pkgInfo.lastUpdateTime % 100_000L).toInt().coerceAtLeast(1)

        return DiscoveredTvApp(
            packageName = packageName,
            appName = label,
            launchActivity = activityName,
            category = TvAppFilter.categoryLabel(categoryInt),
            isSystemApp = isSystem,
            isInstalled = true,
            installedAtMs = pkgInfo.firstInstallTime,
            updatedAtMs = pkgInfo.lastUpdateTime,
            iconVersion = iconVersion,
        )
    }

    private fun encodeDrawableToBoundedPng(drawable: Drawable): ByteArray? {
        var sizePx = ICON_MAX_PX
        while (sizePx >= 48) {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            bitmap.recycle()
            val bytes = out.toByteArray()
            if (bytes.size <= CompanionProtocol.MAX_ICON_BYTES) {
                return bytes
            }
            sizePx -= 16
        }
        return null
    }

    internal fun launchSettingsIntent(
        packageName: String,
        startActivityFn: (Intent) -> Unit = { context.startActivity(it) },
    ): Result<String>? {
        val settingsAction = settingsActionForPackage(packageName) ?: return null
        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        val settingsIntent = Intent(settingsAction).addFlags(flags)
        return try {
            startActivityFn(settingsIntent)
            Result.success(settingsAction)
        } catch (primaryError: Exception) {
            val fallbackComponent = ComponentName(PKG_TV_SETTINGS, MAIN_SETTINGS_ACTIVITY)
            val fallbackIntent = Intent().setComponent(fallbackComponent).addFlags(flags)
            try {
                startActivityFn(fallbackIntent)
                Result.success(fallbackComponent.className)
            } catch (fallbackError: Exception) {
                Result.failure(
                    IllegalStateException(
                        fallbackError.message ?: primaryError.message ?: CompanionProtocol.ERR_LAUNCH_FAILED,
                        fallbackError,
                    ),
                )
            }
        }
    }

    companion object {
        private const val ICON_MAX_PX = 96
        const val PKG_TV_SETTINGS = "com.android.tv.settings"
        const val MAIN_SETTINGS_ACTIVITY = "com.android.tv.settings.MainSettings"
        const val ALIAS_SETTINGS_WIFI = "settings.wifi"
        const val ALIAS_SETTINGS_BLUETOOTH = "settings.bluetooth"
        const val ALIAS_SETTINGS_DISPLAY = "settings.display"

        fun settingsActionForPackage(packageName: String): String? = when (packageName) {
            PKG_TV_SETTINGS -> Settings.ACTION_SETTINGS
            ALIAS_SETTINGS_WIFI -> Settings.ACTION_WIFI_SETTINGS
            ALIAS_SETTINGS_BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
            ALIAS_SETTINGS_DISPLAY -> Settings.ACTION_DISPLAY_SETTINGS
            else -> null
        }
    }
}
