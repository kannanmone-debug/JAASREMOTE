package com.example.jaasremote.domain.model

/**
 * Authoritative separated connection dimensions.
 * Never collapse transport availability, pairing, authentication, control readiness,
 * active transport, and command delivery into one shared Boolean.
 */
enum class TransportAvailability {
    UNKNOWN,
    AVAILABLE,
    UNAVAILABLE,
    COOLDOWN,
}

enum class PairingStatus {
    UNPAIRED,
    PAIRING_REQUIRED,
    PAIRING_IN_PROGRESS,
    PAIRED,
}

enum class AuthStatus {
    UNAUTHENTICATED,
    AUTHENTICATED,
    AUTH_FAILED,
}

enum class ControlSessionReadiness {
    NOT_READY,
    INITIALIZING,
    READY,
    BROKEN,
}

enum class CommandDeliveryStatus {
    IDLE,
    SENT,
    FAILED,
    REJECTED,
}

/**
 * Single source of truth describing the current TV connection session.
 */
data class ConnectionSnapshot(
    val device: TvDevice? = null,
    val activeTransport: ActiveProtocol? = null,
    val stickyTransport: ActiveProtocol? = null,
    val miLinkAvailability: TransportAvailability = TransportAvailability.UNKNOWN,
    val atvV2Availability: TransportAvailability = TransportAvailability.UNKNOWN,
    val pairingStatus: PairingStatus = PairingStatus.UNPAIRED,
    val authStatus: AuthStatus = AuthStatus.UNAUTHENTICATED,
    val controlReadiness: ControlSessionReadiness = ControlSessionReadiness.NOT_READY,
    val lastCommandStatus: CommandDeliveryStatus = CommandDeliveryStatus.IDLE,
    val lastCommandSummary: String? = null,
    val lastSwitchReason: String? = null,
    val lastErrorReason: String? = null,
    val sessionGeneration: Long = 0L,
    val verifiedAtMs: Long = 0L,
    val latencyMs: Long? = null,
    val reconnectAttempt: Int = 0,
    val nextRetryInMs: Long = 0L,
) {
    val isReadyForCommands: Boolean
        get() = activeTransport != null &&
            authStatus == AuthStatus.AUTHENTICATED &&
            controlReadiness == ControlSessionReadiness.READY
}
