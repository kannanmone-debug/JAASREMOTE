package com.example.jaasremote.widget

import android.content.Context
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.WidgetType

/** Per-widget layout preset persisted in SharedPreferences (no Room schema change). */
enum class WidgetLayoutStyle(val label: String) {
    AUTO("Auto"),
    COMPACT_BAR("Compact Bar"),
    SQUARE_GRID("Square Grid"),
    FULL_REMOTE("Full Remote"),
}

/** Represents a single user-selectable shortcut placed on a home-screen widget. */
data class WidgetShortcutItem(
    val token: String,
    val label: String,
    val shortLabel: String = label,
    val isAccent: Boolean = false,
    val isDanger: Boolean = false,
) {
    val isCommand: Boolean get() = token.startsWith(PREFIX_CMD)
    val isNav: Boolean get() = token.startsWith(PREFIX_NAV)
    val isMacro: Boolean get() = token.startsWith(PREFIX_MACRO)
    val isApp: Boolean get() = token.startsWith(PREFIX_APP)

    val payload: String
        get() = token.substringAfter(":", "")

    fun asRemoteCommand(): RemoteCommand? =
        if (isCommand) runCatching { RemoteCommand.valueOf(payload) }.getOrNull() else null

    companion object {
        const val PREFIX_CMD = "CMD:"
        const val PREFIX_NAV = "NAV:"
        const val PREFIX_MACRO = "MACRO:"
        const val PREFIX_APP = "APP:"
        const val MAX_SHORTCUTS = 12

        val BUILT_IN_SHORTCUTS: List<WidgetShortcutItem> = listOf(
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.POWER.name}", "Power", "⏻", isDanger = true),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.UP.name}", "Up", "▲"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.DOWN.name}", "Down", "▼"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.LEFT.name}", "Left", "◀"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.RIGHT.name}", "Right", "▶"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.OK.name}", "OK", "OK", isAccent = true),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.BACK.name}", "Back", "Back"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.HOME.name}", "Home", "Home"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.MUTE.name}", "Mute", "Mute"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.VOLUME_DOWN.name}", "Vol −", "Vol −"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.VOLUME_UP.name}", "Vol +", "Vol +"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.PLAY_PAUSE.name}", "Play/Pause", "⏯", isAccent = true),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.MEDIA_PREVIOUS.name}", "Prev", "⏮"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.MEDIA_NEXT.name}", "Next", "⏭"),
            WidgetShortcutItem("${PREFIX_NAV}keyboard", "Keyboard", "Keys"),
            WidgetShortcutItem("${PREFIX_NAV}apps", "TV Apps", "Apps"),
            WidgetShortcutItem("${PREFIX_CMD}${RemoteCommand.MENU.name}", "Input/Menu", "Menu"),
        )

        /** Built-in real-TV-remote Quick TV App shortcuts available even before Companion sync. */
        val QUICK_APP_SHORTCUTS: List<WidgetShortcutItem> = listOf(
            WidgetShortcutItem("${PREFIX_APP}${QuickTvAppShortcut.YOUTUBE.packageName}", "YouTube", "YouTube", isAccent = true),
            WidgetShortcutItem("${PREFIX_APP}${QuickTvAppShortcut.NETFLIX.packageName}", "Netflix", "Netflix", isDanger = true),
            WidgetShortcutItem("${PREFIX_APP}${QuickTvAppShortcut.PRIME_VIDEO.packageName}", "Prime Video", "Prime", isAccent = true),
            WidgetShortcutItem("${PREFIX_APP}${QuickTvAppShortcut.HOTSTAR.packageName}", "Hotstar / JioHotstar", "Hotstar", isAccent = true),
            WidgetShortcutItem("${PREFIX_APP}${QuickTvAppShortcut.TV_SETTINGS.packageName}", "TV Settings", "Settings"),
            WidgetShortcutItem("${PREFIX_NAV}apps", "All Apps", "Apps"),
        )

        fun resolve(
            token: String,
            macros: List<InputCustomButton> = emptyList(),
            apps: List<TvAppItem> = emptyList(),
        ): WidgetShortcutItem? {
            BUILT_IN_SHORTCUTS.firstOrNull { it.token == token }?.let { return it }
            QUICK_APP_SHORTCUTS.firstOrNull { it.token == token }?.let { preset ->
                if (preset.isApp) {
                    val matched = if (preset.payload == QuickTvAppShortcut.HOTSTAR.packageName) {
                        QuickTvAppShortcut.resolveHotstarPackage(apps)
                    } else {
                        apps.firstOrNull { it.packageName == preset.payload }
                    }
                    if (matched != null) {
                        return preset.copy(
                            label = matched.effectiveLabel,
                            shortLabel = matched.effectiveLabel.take(9),
                        )
                    }
                }
                return preset
            }
            // Accept legacy raw RemoteCommand names stored in selectedButtonsCsv (e.g. "POWER", "HOME")
            val normalizedCmd = runCatching { RemoteCommand.valueOf(token) }.getOrNull()
            if (normalizedCmd != null) {
                BUILT_IN_SHORTCUTS.firstOrNull { it.token == "$PREFIX_CMD${normalizedCmd.name}" }
                    ?.let { return it }
            }
            if (token.startsWith(PREFIX_MACRO)) {
                val id = token.removePrefix(PREFIX_MACRO)
                val macro = macros.firstOrNull { it.id == id } ?: return null
                return WidgetShortcutItem(
                    token = token,
                    label = macro.label,
                    shortLabel = macro.label.take(9),
                    isAccent = true,
                )
            }
            if (token.startsWith(PREFIX_APP)) {
                val pkg = token.removePrefix(PREFIX_APP)
                val app = apps.firstOrNull { it.packageName == pkg } ?: return null
                return WidgetShortcutItem(
                    token = token,
                    label = app.effectiveLabel,
                    shortLabel = app.effectiveLabel.take(9),
                    isAccent = true,
                )
            }
            return null
        }

        fun defaultTokensFor(type: WidgetType): List<String> = when (type) {
            WidgetType.MINI_REMOTE -> emptyList()
            WidgetType.MEDIA_REMOTE -> listOf(
                "${PREFIX_CMD}${RemoteCommand.MEDIA_PREVIOUS.name}",
                "${PREFIX_CMD}${RemoteCommand.PLAY_PAUSE.name}",
                "${PREFIX_CMD}${RemoteCommand.MEDIA_NEXT.name}",
                "${PREFIX_CMD}${RemoteCommand.VOLUME_DOWN.name}",
                "${PREFIX_CMD}${RemoteCommand.MUTE.name}",
                "${PREFIX_CMD}${RemoteCommand.VOLUME_UP.name}",
            )
            WidgetType.QUICK_CONTROL -> listOf(
                "${PREFIX_CMD}${RemoteCommand.POWER.name}",
                "${PREFIX_CMD}${RemoteCommand.HOME.name}",
                "${PREFIX_CMD}${RemoteCommand.BACK.name}",
                "${PREFIX_CMD}${RemoteCommand.MUTE.name}",
            )
            WidgetType.FAVORITE_APPS -> emptyList()
        }
    }
}

/** Pure launcher-dimension bucket resolver for responsive home-screen resizing. */
enum class WidgetSizeBucket {
    COMPACT_BAR, // Tiny height (< 95dp) or very narrow strip
    MEDIUM,      // Standard 2-row media/grid height
    FULL,        // Tall/large remote (>= 185dp tall and >= 145dp wide)
}

object WidgetSizingResolver {
    fun resolveBucket(
        minWidthDp: Int,
        minHeightDp: Int,
        style: WidgetLayoutStyle,
        widgetType: WidgetType,
    ): WidgetSizeBucket {
        if (style == WidgetLayoutStyle.COMPACT_BAR) return WidgetSizeBucket.COMPACT_BAR
        if (style == WidgetLayoutStyle.FULL_REMOTE) return WidgetSizeBucket.FULL
        if (style == WidgetLayoutStyle.SQUARE_GRID) return WidgetSizeBucket.MEDIUM
        // AUTO mode adapts smoothly to launcher drag handles
        if (minHeightDp in 1..95) return WidgetSizeBucket.COMPACT_BAR
        if (widgetType == WidgetType.MINI_REMOTE && (minHeightDp == 0 || minHeightDp >= 175)) {
            return WidgetSizeBucket.FULL
        }
        return if (minHeightDp >= 210 && minWidthDp >= 150) {
            WidgetSizeBucket.FULL
        } else {
            WidgetSizeBucket.MEDIUM
        }
    }

    fun columnsForWidth(minWidthDp: Int, itemCount: Int): Int {
        if (itemCount <= 1) return 1
        return when {
            minWidthDp in 1..155 -> 2.coerceAtMost(itemCount)
            itemCount == 4 && minWidthDp >= 250 -> 4
            itemCount == 2 -> 2
            else -> 3.coerceAtMost(itemCount)
        }
    }
}

/** Lightweight SharedPreferences store for per-widget layout style (zero Room migration needed). */
object WidgetLayoutPrefs {
    private const val PREFS_NAME = "jaas_widget_layout_prefs"
    private fun key(appWidgetId: Int) = "layout_style_$appWidgetId"

    fun getLayoutStyle(context: Context, appWidgetId: Int): WidgetLayoutStyle {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key(appWidgetId), null)
            ?: return WidgetLayoutStyle.AUTO
        return runCatching { WidgetLayoutStyle.valueOf(raw) }.getOrDefault(WidgetLayoutStyle.AUTO)
    }

    fun setLayoutStyle(context: Context, appWidgetId: Int, style: WidgetLayoutStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key(appWidgetId), style.name)
            .apply()
    }

    fun remove(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key(appWidgetId))
            .apply()
    }
}
