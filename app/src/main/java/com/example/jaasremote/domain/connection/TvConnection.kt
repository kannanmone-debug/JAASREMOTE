package com.example.jaasremote.domain.connection

import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Protocol-agnostic TV connection adapter contract.
 * UI layers interact only through TvConnectionManager and never depend on
 * Xiaomi MiLink or Android TV Remote v2 internals directly.
 */
interface TvConnection {
    val protocol: ActiveProtocol
    val state: StateFlow<ConnectionState>

    /** Live IME text-field status reported by the connected TV (empty/inactive if unsupported). */
    val imeState: StateFlow<ImeSessionState>
        get() = EMPTY_IME_STATE

    /** True ONLY when authentication AND the control channel are actively open and ready. */
    fun isSessionReady(): Boolean = state.value.isConnected

    /** Attempts to open and verify a live connection to [device]. */
    suspend fun connect(device: TvDevice): Result<ActiveProtocol>

    /** Dispatches a single remote command using protocol-specific framing. */
    suspend fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult

    /** Sends real UTF-8 text via IME protocol messages (or returns UnsupportedText honestly). */
    suspend fun sendImeText(text: String, replaceAll: Boolean = false): CommandResult =
        CommandResult.UnsupportedText("${protocol.displayName} does not support IME text injection.")

    /** Requests IME focus / keyboard input session from the TV. */
    suspend fun requestImeFocus(): CommandResult =
        CommandResult.UnsupportedText("${protocol.displayName} does not support IME focus requests.")

    /** Launches an app or deep-link URI over the control channel if supported (ATV v2 field 90). */
    suspend fun sendAppLink(appLink: String): CommandResult =
        CommandResult.UnsupportedText("${protocol.displayName} does not support app-link launching.")

    /** Sends a keep-alive/health ping and returns measured round-trip latency in ms if supported. */
    suspend fun ping(): Result<Long>

    /** Submits a 6-character pairing code if this protocol supports pairing. */
    suspend fun submitPairingCode(code: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("${protocol.displayName} does not use pairing codes."))

    /** Cancels any pending pairing session. */
    suspend fun cancelPairing() {}

    /** Cleanly closes active sockets and releases resources. */
    suspend fun disconnect()

    companion object {
        val EMPTY_IME_STATE: StateFlow<ImeSessionState> = MutableStateFlow(ImeSessionState())
    }
}
