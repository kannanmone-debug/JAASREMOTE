package com.example.jaasremote.domain.connection

import android.view.KeyEvent
import com.example.jaasremote.domain.model.RemoteCommand

/**
 * Pure interception rules for mapping phone hardware volume buttons to TV volume commands.
 * Keeps OS media volume untouched whenever the toggle is off, disconnected, or away from Remote.
 */
object HardwareVolumeKeyHandler {

    fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN

    fun canIntercept(
        usePhoneVolumeKeys: Boolean,
        isAppForeground: Boolean,
        isOnRemoteScreen: Boolean,
        isTvConnected: Boolean,
    ): Boolean = usePhoneVolumeKeys && isAppForeground && isOnRemoteScreen && isTvConnected

    /**
     * Returns the TV command to send on [KeyEvent.ACTION_DOWN], or null if this event
     * should not dispatch a command.
     */
    fun resolveCommand(
        keyCode: Int,
        action: Int,
        usePhoneVolumeKeys: Boolean,
        isAppForeground: Boolean,
        isOnRemoteScreen: Boolean,
        isTvConnected: Boolean,
    ): RemoteCommand? {
        if (action != KeyEvent.ACTION_DOWN) return null
        if (!canIntercept(usePhoneVolumeKeys, isAppForeground, isOnRemoteScreen, isTvConnected)) {
            return null
        }
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> RemoteCommand.VOLUME_UP
            KeyEvent.KEYCODE_VOLUME_DOWN -> RemoteCommand.VOLUME_DOWN
            else -> null
        }
    }

    /**
     * Consumes both ACTION_DOWN and ACTION_UP while interception is active so Android
     * never adjusts phone media volume on key release.
     */
    fun shouldConsumeEvent(
        keyCode: Int,
        action: Int,
        usePhoneVolumeKeys: Boolean,
        isAppForeground: Boolean,
        isOnRemoteScreen: Boolean,
        isTvConnected: Boolean,
    ): Boolean {
        if (!isVolumeKey(keyCode)) return false
        if (!canIntercept(usePhoneVolumeKeys, isAppForeground, isOnRemoteScreen, isTvConnected)) {
            return false
        }
        return action == KeyEvent.ACTION_DOWN || action == KeyEvent.ACTION_UP
    }
}
