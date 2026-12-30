package com.example.jaasremote.domain.model

/**
 * Known TV app visual fallback category used when no real cached PNG icon is available on disk yet.
 * Avoids showing a generic TV monitor icon for recognizable streaming/system apps.
 */
enum class TvAppFallbackKind {
    YOUTUBE,
    NETFLIX,
    PRIME_VIDEO,
    HOTSTAR,
    SONYLIV,
    PLAY_STORE,
    FILE_MANAGER,
    JAAS_APP,
    SETTINGS,
    INPUT,
    MONOGRAM,
}

/**
 * Pure, testable matcher connecting `APP:*` shortcut actions, built-in presets, and labels
 * to the real cached [TvAppItem] icons discovered by `:tvcompanion` and stored in `AppIconCache`.
 */
object TvAppIconResolver {

    const val ACTION_APP_PREFIX = "APP:"

    private data class KnownAppRule(
        val kind: TvAppFallbackKind,
        val aliases: Set<String>,
        val packageTokens: List<String>,
        val labelTokens: List<String>,
        val excludedTokens: List<String> = emptyList(),
        val defaultColorHex: String,
    )

    private val KNOWN_RULES: List<KnownAppRule> = listOf(
        KnownAppRule(
            kind = TvAppFallbackKind.YOUTUBE,
            aliases = setOf("youtube", "yt"),
            packageTokens = listOf("com.google.android.youtube.tv", "youtube.tv", "youtube"),
            labelTokens = listOf("youtube"),
            excludedTokens = listOf("music", "kids"),
            defaultColorHex = "#EF4444",
        ),
        KnownAppRule(
            kind = TvAppFallbackKind.NETFLIX,
            aliases = setOf("netflix"),
            packageTokens = listOf("com.netflix.ninja", "netflix"),
            labelTokens = listOf("netflix"),
            defaultColorHex = "#E50914",
        ),
        KnownAppRule(
            kind = TvAppFallbackKind.PRIME_VIDEO,
            aliases = setOf("prime", "primevideo", "prime video", "amazon"),
            packageTokens = listOf("com.amazon.amazonvideo.livingroom", "amazonvideo", "primevideo", "com.amazon.avod"),
            labelTokens = listOf("prime video", "amazon prime"),
            defaultColorHex = "#00A8E1",
        ),
        KnownAppRule(
            kind = TvAppFallbackKind.HOTSTAR,
            aliases = setOf("hotstar", "jiohotstar", "disneyhotstar"),
            packageTokens = listOf("in.startv.hotstar", "jiohotstar", "hotstar"),
            labelTokens = listOf("jiohotstar", "hotstar"),
            defaultColorHex = "#2563EB",
        ),
        KnownAppRule(
            kind = TvAppFallbackKind.SONYLIV,
            aliases = setOf("sonyliv", "sony liv", "sony"),
            packageTokens = listOf("com.sonyliv", "sonyliv", "sony.liv"),
            labelTokens = listOf("sonyliv", "sony liv"),
            defaultColorHex = "#4F46E5",
        ),
        KnownAppRule(
            kind = TvAppFallbackKind.PLAY_STORE,
            aliases = setOf("playstore", "play store", "play"),
            packageTokens = listOf("com.android.vending"),
            labelTokens = listOf("play store", "google play"),
            defaultColorHex = "#0F9D58",
        ),
        KnownAppRule(
            kind = TvAppFallbackKind.FILE_MANAGER,
            aliases = setOf("filemanager", "file manager", "files"),
            packageTokens = listOf("filemanager", "com.alphainventor.filemanager", "file.manager"),
            labelTokens = listOf("file manager"),
            defaultColorHex = "#F59E0B",
        ),
    )

    /** Extracts the raw package name or shortcut alias from an `APP:*` action string. */
    fun extractPackageOrAlias(action: String): String? {
        val trimmed = action.trim()
        if (!trimmed.startsWith(ACTION_APP_PREFIX, ignoreCase = true)) return null
        return trimmed.substring(ACTION_APP_PREFIX.length).trim().takeIf { it.isNotEmpty() }
    }

    /** True for built-in TV Settings or Input controls that should keep crisp system icons. */
    fun isSystemShortcutAction(action: String, label: String = "", id: String = ""): Boolean {
        val normalizedId = id.trim().lowercase()
        val normalizedLabel = label.trim().lowercase()
        val pkg = (extractPackageOrAlias(action) ?: action.trim()).lowercase()
        return normalizedId == "settings" ||
            normalizedId == "tv_settings" ||
            normalizedId == "inp" ||
            normalizedId == "input_source" ||
            pkg == "com.android.tv.settings" ||
            normalizedLabel == "tv settings" ||
            normalizedLabel == "input" ||
            normalizedLabel == "input source"
    }

    /** True specifically for Input source buttons so they render a crisp input icon. */
    fun isInputShortcut(action: String, label: String = "", id: String = ""): Boolean {
        val normalizedId = id.trim().lowercase()
        val normalizedLabel = label.trim().lowercase()
        val normalizedAction = action.trim().lowercase()
        return normalizedId == "inp" ||
            normalizedId == "input_source" ||
            normalizedLabel == "input" ||
            normalizedLabel == "input source" ||
            normalizedAction == "app:input"
    }

    /** True for non-system `APP:*` buttons that should render the real TV app icon. */
    fun isAppShortcutAction(action: String, label: String = "", id: String = ""): Boolean {
        if (extractPackageOrAlias(action) == null) return false
        return !isSystemShortcutAction(action = action, label = label, id = id)
    }

    /**
     * Resolves the best matching installed [TvAppItem] for an `APP:*` action, raw package name,
     * or built-in shortcut label (preferring entries with a cached `localIconPath`).
     */
    fun resolveMatchedApp(
        actionOrPackage: String,
        label: String = "",
        installedApps: List<TvAppItem>,
    ): TvAppItem? {
        if (installedApps.isEmpty()) return null
        val rawKey = (extractPackageOrAlias(actionOrPackage) ?: actionOrPackage).trim()
        val normalizedKey = rawKey.lowercase()
        val normalizedLabel = label.trim().lowercase()

        // 1. Exact package match (case-insensitive)
        val exactMatches = installedApps.filter { it.packageName.equals(rawKey, ignoreCase = true) }
        exactMatches.firstOrNull { !it.localIconPath.isNullOrBlank() }?.let { return it }
        exactMatches.firstOrNull()?.let { return it }

        // 2. Known brand/preset alias match (handles YouTube, Netflix, Prime, JioHotstar, Sony LIV, etc.)
        val matchedRule = findKnownRule(normalizedKey, normalizedLabel)
        if (matchedRule != null) {
            val brandMatches = installedApps.filter { app ->
                val pkg = app.packageName.lowercase()
                val appLabel = app.effectiveLabel.lowercase()
                val excluded = matchedRule.excludedTokens.any { token ->
                    pkg.contains(token) || appLabel.contains(token)
                }
                if (excluded) {
                    false
                } else {
                    matchedRule.packageTokens.any { pkg.contains(it) } ||
                        matchedRule.labelTokens.any { appLabel.contains(it) }
                }
            }
            // Prefer TV package match with a real cached icon path
            brandMatches
                .sortedWith(
                    compareByDescending<TvAppItem> { !it.localIconPath.isNullOrBlank() }
                        .thenByDescending { app ->
                            val pkg = app.packageName.lowercase()
                            matchedRule.packageTokens.indexOfFirst { pkg.contains(it) }
                                .let { if (it >= 0) matchedRule.packageTokens.size - it else 0 }
                        },
                )
                .firstOrNull()
                ?.let { return it }
        }

        // 3. Exact label fallback (for custom renamed buttons matching an installed app name)
        if (normalizedLabel.length >= 2 && normalizedLabel != "app") {
            val labelMatches = installedApps.filter {
                it.effectiveLabel.trim().equals(label.trim(), ignoreCase = true) ||
                    it.appName.trim().equals(label.trim(), ignoreCase = true)
            }
            labelMatches.firstOrNull { !it.localIconPath.isNullOrBlank() }?.let { return it }
            labelMatches.firstOrNull()?.let { return it }
        }

        return null
    }

    /** Returns the cached disk PNG path for an app or built-in shortcut, or null if absent. */
    fun resolveCachedIconPath(
        actionOrPackage: String,
        label: String = "",
        installedApps: List<TvAppItem>,
    ): String? {
        return resolveMatchedApp(actionOrPackage, label, installedApps)
            ?.localIconPath
            ?.takeIf { it.isNotBlank() }
    }

    /** Resolves a crisp brand/category fallback icon kind when no cached PNG exists on disk. */
    fun resolveFallbackKind(
        actionOrPackage: String,
        label: String = "",
        id: String = "",
    ): TvAppFallbackKind {
        if (isInputShortcut(actionOrPackage, label, id)) return TvAppFallbackKind.INPUT
        if (isSystemShortcutAction(actionOrPackage, label, id)) return TvAppFallbackKind.SETTINGS

        val rawKey = (extractPackageOrAlias(actionOrPackage) ?: actionOrPackage).trim().lowercase()
        val normalizedLabel = label.trim().lowercase()

        findKnownRule(rawKey, normalizedLabel)?.let { return it.kind }

        if (rawKey.contains("jaas") || normalizedLabel.contains("jaas")) {
            return TvAppFallbackKind.JAAS_APP
        }
        return TvAppFallbackKind.MONOGRAM
    }

    /** Returns the recognizable brand accent color hex for a known app fallback badge. */
    fun defaultBrandColorHex(kind: TvAppFallbackKind): String? =
        KNOWN_RULES.firstOrNull { it.kind == kind }?.defaultColorHex
            ?: when (kind) {
                TvAppFallbackKind.YOUTUBE -> "#EF4444"
                TvAppFallbackKind.NETFLIX -> "#E50914"
                TvAppFallbackKind.PRIME_VIDEO -> "#00A8E1"
                TvAppFallbackKind.HOTSTAR -> "#2563EB"
                TvAppFallbackKind.SONYLIV -> "#4F46E5"
                TvAppFallbackKind.PLAY_STORE -> "#0F9D58"
                TvAppFallbackKind.FILE_MANAGER -> "#F59E0B"
                TvAppFallbackKind.JAAS_APP -> "#22D3EE"
                TvAppFallbackKind.SETTINGS, TvAppFallbackKind.INPUT -> "#64748B"
                TvAppFallbackKind.MONOGRAM -> null
            }

    /** Generates a clean 1–2 character monogram for unknown apps without a cached PNG. */
    fun monogramForLabel(label: String): String =
        label.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "?" }

    private fun findKnownRule(normalizedKey: String, normalizedLabel: String): KnownAppRule? {
        return KNOWN_RULES.firstOrNull { rule ->
            normalizedKey in rule.aliases ||
                rule.packageTokens.any { normalizedKey.contains(it) } ||
                rule.labelTokens.any { normalizedLabel.contains(it) }
        }
    }
}
