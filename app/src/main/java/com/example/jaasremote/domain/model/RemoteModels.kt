package com.example.jaasremote.domain.model

enum class RemoteCommand(
    val label: String,
    val androidKeyCode: Int,
    val supportsLongPress: Boolean = false,
    val supportsRepeat: Boolean = false,
) {
    // P1 Core Navigation & Audio
    POWER("Power", 26, supportsLongPress = true),
    UP("Up", 19, supportsLongPress = true, supportsRepeat = true),
    DOWN("Down", 20, supportsLongPress = true, supportsRepeat = true),
    LEFT("Left", 21, supportsLongPress = true, supportsRepeat = true),
    RIGHT("Right", 22, supportsLongPress = true, supportsRepeat = true),
    OK("OK", 23, supportsLongPress = true),
    BACK("Back", 4, supportsLongPress = true),
    HOME("Home", 3, supportsLongPress = true),
    MENU("Menu", 82, supportsLongPress = true),
    VOLUME_UP("Volume Up", 24, supportsLongPress = true, supportsRepeat = true),
    VOLUME_DOWN("Volume Down", 25, supportsLongPress = true, supportsRepeat = true),
    MUTE("Mute", 164),
    PLAY_PAUSE("Play / Pause", 85),
    VOICE("Voice", 231),
    SETTINGS("Settings", 176),

    // P2 Advanced Media Controls
    MEDIA_PLAY("Play", 126),
    MEDIA_PAUSE("Pause", 127),
    MEDIA_STOP("Stop", 86),
    MEDIA_REWIND("Rewind", 89, supportsLongPress = true, supportsRepeat = true),
    MEDIA_FAST_FORWARD("Fast Forward", 90, supportsLongPress = true, supportsRepeat = true),
    MEDIA_PREVIOUS("Previous", 88),
    MEDIA_NEXT("Next", 87),

    // P2 Editing & Keyboard Keys
    SPACE("Space", 62, supportsRepeat = true),
    ENTER("Enter", 66),
    DEL("Backspace", 67, supportsRepeat = true),

    // P2 Number Pad Keys
    NUM_0("0", 7),
    NUM_1("1", 8),
    NUM_2("2", 9),
    NUM_3("3", 10),
    NUM_4("4", 11),
    NUM_5("5", 12),
    NUM_6("6", 13),
    NUM_7("7", 14),
    NUM_8("8", 15),
    NUM_9("9", 16),
}

enum class KeyAction {
    TAP,
    LONG_PRESS_START,
    LONG_PRESS_END,
}

sealed class CommandResult {
    data class Success(val latencyMs: Long? = null) : CommandResult()
    data class Unsupported(val command: RemoteCommand, val protocolName: String) : CommandResult()
    data class UnsupportedText(val reason: String) : CommandResult()
    data class NotConnected(val reason: String) : CommandResult()
    data class Error(val message: String, val cause: Throwable? = null) : CommandResult()
}

sealed class ConnectionState {
    data object Disconnected : ConnectionState()

    data class Connecting(
        val device: TvDevice,
        val protocol: ActiveProtocol,
        val detail: String = "Opening socket…",
    ) : ConnectionState()

    data class Connected(
        val device: TvDevice,
        val protocol: ActiveProtocol,
        val verifiedAtMs: Long,
        val latencyMs: Long? = null,
    ) : ConnectionState()

    data class Reconnecting(
        val device: TvDevice,
        val attempt: Int,
        val nextRetryInMs: Long,
        val lastError: String? = null,
    ) : ConnectionState()

    data class PairingRequired(
        val device: TvDevice,
        val reason: String = "Enter the 6-character code shown on your TV.",
    ) : ConnectionState()

    data class PairingInProgress(
        val device: TvDevice,
        val statusMessage: String = "Verifying pairing code…",
    ) : ConnectionState()

    data class Failed(
        val device: TvDevice?,
        val message: String,
        val protocolTried: ActiveProtocol? = null,
        val canRetry: Boolean = true,
    ) : ConnectionState()

    val isConnected: Boolean get() = this is Connected
}
