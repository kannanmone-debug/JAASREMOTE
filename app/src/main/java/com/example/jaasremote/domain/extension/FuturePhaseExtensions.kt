package com.example.jaasremote.domain.extension

import com.example.jaasremote.domain.model.CommandResult
import kotlinx.coroutines.flow.Flow

/**
 * Clean extension contracts reserved for upcoming phases (P2–P5).
 * P1 keeps these interfaces decoupled so future features plug in without
 * rewriting the connection engine or remote screens.
 */

/** P2 — Full Remote Controls, Keyboard, Touchpad, Media Controls, Number Pad. */
interface KeyboardExtension {
    suspend fun sendText(text: String): CommandResult
    suspend fun sendBackspace(): CommandResult
    suspend fun sendEnter(): CommandResult
}

interface TouchpadExtension {
    suspend fun movePointer(dx: Float, dy: Float): CommandResult
    suspend fun tap(): CommandResult
}

interface MediaExtension {
    suspend fun rewind(): CommandResult
    suspend fun fastForward(): CommandResult
    suspend fun previousTrack(): CommandResult
    suspend fun nextTrack(): CommandResult
}

/** P3 — TV Installed Apps Detection, App Shortcuts, Favourite Apps. */
interface AppShortcutsExtension {
    fun observeInstalledApps(): Flow<List<InstalledTvApp>>
    suspend fun launchApp(packageName: String): CommandResult
}

data class InstalledTvApp(
    val packageName: String,
    val label: String,
    val isFavorite: Boolean = false,
)

/** P4 — UI Customization, Custom Button Builder, Widgets, Quick Settings Tile. */
interface CustomizationExtension {
    suspend fun exportLayoutJson(): String
    suspend fun importLayoutJson(json: String): Boolean
}

/** P5 — Bluetooth HID Fallback. */
interface BluetoothFallbackExtension {
    fun isBluetoothSupported(): Boolean
}
