package com.example.jaasremote.ui.screens.settings

/**
 * Dedicated Settings routes so every sub-page has its own back-stack entry and pressing
 * either the top-left Back arrow or Android system Back pops exactly ONE level.
 */
enum class SettingsDestination(val route: String, val title: String) {
    ROOT("settings", "Settings"),
    TV_CONNECTION("settings/tv_connection", "TV Connection"),
    BLUETOOTH_REMOTE("settings/bluetooth_remote", "Bluetooth Remote"),
    THEMES_BACKGROUND("settings/themes_background", "Themes & Background"),
    CONTROLS_HAPTICS("settings/controls_haptics", "Controls & Haptics"),
}

/**
 * Pure deterministic single-step back-stack model mirroring the Settings `NavHost` graph.
 * Never skips parent pages when popping.
 */
class SettingsBackStack(
    initial: SettingsDestination = SettingsDestination.ROOT,
) {
    private val stack = ArrayDeque<SettingsDestination>().apply { addLast(initial) }

    val current: SettingsDestination
        get() = stack.last()

    val depth: Int
        get() = stack.size

    val canPopInsideSettings: Boolean
        get() = stack.size > 1

    fun entries(): List<SettingsDestination> = stack.toList()

    fun navigate(destination: SettingsDestination) {
        if (stack.last() == destination) return
        if (destination == SettingsDestination.ROOT) {
            stack.clear()
            stack.addLast(SettingsDestination.ROOT)
        } else {
            stack.addLast(destination)
        }
    }

    /**
     * Pops exactly ONE destination level.
     * Returns the new current destination inside Settings, or `null` when popping from ROOT
     * (meaning navigation exits back to the parent Remote screen).
     */
    fun popSingleStep(): SettingsDestination? {
        if (stack.size <= 1) return null
        stack.removeLast()
        return stack.last()
    }
}
