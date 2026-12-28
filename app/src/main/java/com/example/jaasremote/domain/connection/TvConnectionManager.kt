package com.example.jaasremote.domain.connection

import com.example.jaasremote.data.discovery.TvDiscoveryManager
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.AuthStatus
import com.example.jaasremote.domain.model.CommandDeliveryStatus
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionSnapshot
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ControlSessionReadiness
import com.example.jaasremote.domain.model.ImeSessionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.PairingStatus
import com.example.jaasremote.domain.model.ProtocolType
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TransportAvailability
import com.example.jaasremote.domain.model.TvDevice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.math.min

/**
 * Single authoritative Connection Engine & Fast Reconnect State Machine.
 *
 * Root-fix guarantees (P1 Final):
 *  1. Single source of truth: [snapshot] cleanly separates transport availability,
 *     pairing status, authentication status, control readiness, active transport,
 *     and command delivery status.
 *  2. Sticky Active Protocol: once ATV v2 pairing + control initialization succeed,
 *     ATV v2 stays pinned for the device session and persists across reconnects.
 *     MiLink is NEVER attempted while ATV v2 is healthy, and failed MiLink probes
 *     enter a 5-minute cooldown so they cannot interrupt ATV v2.
 *  3. Pure button dispatch: [sendCommand] NEVER runs discovery, NEVER opens pairing,
 *     NEVER switches transport, and NEVER calls connect() on a ready session.
 *  4. Single-owner reconnect: [sessionGeneration] + [reconnectMutex] prevent
 *     competing reconnect loops or stale socket errors from clobbering active sessions.
 */
@Singleton
class TvConnectionManager private constructor(
    private val miLinkConnection: TvConnection,
    private val androidTvRemoteConnection: TvConnection,
    private val networkMonitor: NetworkMonitor,
    private val preferencesStore: JaasPreferencesStore,
    private val discoveryManager: TvDiscoveryManager?,
    private val logger: RemoteLogger,
    @Suppress("UNUSED_PARAMETER") marker: Boolean,
) {
    @Inject
    constructor(
        @Named("milink") miLinkConnection: TvConnection,
        @Named("atvv2") androidTvRemoteConnection: TvConnection,
        networkMonitor: NetworkMonitor,
        preferencesStore: JaasPreferencesStore,
        discoveryManager: TvDiscoveryManager,
        logger: RemoteLogger,
    ) : this(
        miLinkConnection = miLinkConnection,
        androidTvRemoteConnection = androidTvRemoteConnection,
        networkMonitor = networkMonitor,
        preferencesStore = preferencesStore,
        discoveryManager = discoveryManager,
        logger = logger,
        marker = true,
    )

    constructor(
        miLinkConnection: TvConnection,
        androidTvRemoteConnection: TvConnection,
        networkMonitor: NetworkMonitor,
        preferencesStore: JaasPreferencesStore,
        logger: RemoteLogger,
        discoveryManager: TvDiscoveryManager? = null,
    ) : this(
        miLinkConnection = miLinkConnection,
        androidTvRemoteConnection = androidTvRemoteConnection,
        networkMonitor = networkMonitor,
        preferencesStore = preferencesStore,
        discoveryManager = discoveryManager,
        logger = logger,
        marker = false,
    )
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(ConnectionSnapshot())
    val snapshot: StateFlow<ConnectionSnapshot> = _snapshot.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _activeProtocol = MutableStateFlow<ActiveProtocol?>(null)
    val activeProtocol: StateFlow<ActiveProtocol?> = _activeProtocol.asStateFlow()

    private val _imeState = MutableStateFlow(ImeSessionState())
    val imeState: StateFlow<ImeSessionState> = _imeState.asStateFlow()

    private val commandMutex = Mutex()
    private val lifecycleMutex = Mutex()
    private val connectLock = Any()
    private val sessionGenCounter = AtomicLong(0L)

    @Volatile private var activeConnection: TvConnection? = null
    @Volatile private var targetDevice: TvDevice? = null
    @Volatile private var stickyProtocol: ActiveProtocol? = null
    @Volatile private var autoReconnectEnabled: Boolean = true
    @Volatile private var manuallyDisconnected: Boolean = false
    @Volatile private var miLinkCooldownUntilMs: Long = 0L
    @Volatile private var lastAutoConnectFailureMs: Long = 0L
    @Volatile private var lastResumeCheckMs: Long = 0L

    private var connectJob: Job? = null
    private var reconnectJob: Job? = null
    private var adapterObserverJob: Job? = null
    private var imeObserverJob: Job? = null
    private var retryAttempt: Int = 0

    // Testable clock hook
    @Volatile internal var nowMs: () -> Long = { System.currentTimeMillis() }

    init {
        scope.launch {
            preferencesStore.settingsFlow.collectLatest { settings ->
                autoReconnectEnabled = settings.autoReconnect
            }
        }
        // React to Wi-Fi coming back online immediately
        scope.launch {
            var lastEpoch = networkMonitor.networkEpoch.value
            networkMonitor.networkEpoch.collect { epoch ->
                if (epoch != lastEpoch && epoch > 0L) {
                    lastEpoch = epoch
                    val dev = targetDevice
                    val current = _snapshot.value
                    if (dev != null && !manuallyDisconnected && autoReconnectEnabled &&
                        !current.isReadyForCommands &&
                        current.pairingStatus != PairingStatus.PAIRING_REQUIRED &&
                        current.pairingStatus != PairingStatus.PAIRING_IN_PROGRESS
                    ) {
                        logger.d(TAG, "Wi-Fi restored -> triggering reconnect (sticky=$stickyProtocol)")
                        retryAttempt = 0
                        connect(dev, resetBackoff = true, reason = "wifi_restored")
                    }
                }
            }
        }
        // React to Wi-Fi dropping offline
        scope.launch {
            networkMonitor.isWifiOrLanConnected.collect { isOnline ->
                val dev = targetDevice
                if (!isOnline && dev != null) {
                    val wasActive = _snapshot.value.isReadyForCommands ||
                        connectJob?.isActive == true ||
                        reconnectJob?.isActive == true
                    if (wasActive) {
                        logger.w(TAG, "Wi-Fi lost -> cancelling in-flight attempts and tearing down session for ${dev.name}")
                        sessionGenCounter.incrementAndGet()
                        connectJob?.cancel()
                        reconnectJob?.cancel()
                        tearDownSession("wifi_lost")
                        _snapshot.update {
                            it.copy(
                                controlReadiness = ControlSessionReadiness.BROKEN,
                                authStatus = AuthStatus.UNAUTHENTICATED,
                                lastErrorReason = "Wi-Fi disconnected. Will reconnect automatically.",
                            )
                        }
                        _connectionState.value = ConnectionState.Failed(
                            device = dev,
                            message = "Wi-Fi disconnected. Will reconnect automatically.",
                            protocolTried = stickyProtocol,
                        )
                    }
                }
            }
        }
    }

    /**
     * Initiates an asynchronous, verified connection to [device].
     * Respects explicit user protocol preferences and sticky active protocol.
     */
    fun connect(
        device: TvDevice,
        resetBackoff: Boolean = true,
        reason: String = "manual_or_initial",
        explicitProtocolSwitch: Boolean = false,
    ) = synchronized(connectLock) {
        val currentDev = targetDevice
        val sameDevice = currentDev?.id == device.id && currentDev.host == device.host
        val isManualRetry = reason == "manual_retry"
        val isReady = _snapshot.value.isReadyForCommands && activeConnection?.isSessionReady() == true
        val isInFlight = connectJob?.isActive == true
        if (explicitProtocolSwitch) {
            logger.d(TAG, "Explicit protocol switch requested -> ${device.preferredProtocol}")
            stickyProtocol = when (device.preferredProtocol) {
                ProtocolType.MILINK -> ActiveProtocol.MILINK
                ProtocolType.ANDROID_TV_REMOTE_V2 -> ActiveProtocol.ANDROID_TV_REMOTE_V2
                ProtocolType.AUTO -> stickyProtocol
            }
            miLinkCooldownUntilMs = 0L
        } else if (
            DirectReconnectPolicy.shouldSkipRedundantConnect(
                sameDevice = sameDevice,
                isReady = isReady,
                isConnectInFlight = isInFlight,
                isManualRetry = isManualRetry,
                isExplicitProtocolSwitch = false,
            )
        ) {
            // Never interrupt a healthy session OR an in-flight direct connect with duplicate resume calls.
            logger.d(TAG, "Skipping redundant connect($reason): ready=$isReady inFlight=$isInFlight")
            return@synchronized
        } else if (!sameDevice) {
            // Switching to a different TV resets per-device sticky memory and cooldown.
            stickyProtocol = device.lastConnectedProtocol
                ?: if (device.isPaired) ActiveProtocol.ANDROID_TV_REMOTE_V2 else null
            miLinkCooldownUntilMs = 0L
            lastAutoConnectFailureMs = 0L
        } else if (stickyProtocol == null) {
            stickyProtocol = device.lastConnectedProtocol
                ?: if (device.isPaired) ActiveProtocol.ANDROID_TV_REMOTE_V2 else null
        }

        manuallyDisconnected = false
        targetDevice = device
        if (resetBackoff) retryAttempt = 0
        reconnectJob?.cancel()
        connectJob?.cancel()

        val gen = sessionGenCounter.incrementAndGet()
        logger.d(TAG, "connect() gen=$gen device=${device.name} (${device.host}) pref=${device.preferredProtocol} sticky=$stickyProtocol reason=$reason")
        connectJob = scope.launch {
            performConnect(gen, device, reason)
        }
    }

    /** Called by MainActivity / RemoteHostScreen on ON_RESUME (debounced for single-flight direct reconnect). */
    fun onAppResumed() {
        val dev = targetDevice ?: return
        if (manuallyDisconnected) return
        val snap = _snapshot.value
        if (snap.pairingStatus == PairingStatus.PAIRING_REQUIRED ||
            snap.pairingStatus == PairingStatus.PAIRING_IN_PROGRESS
        ) {
            return
        }

        val now = nowMs()
        if (lastResumeCheckMs > 0L && (now - lastResumeCheckMs) in 0L until RESUME_DEBOUNCE_MS) {
            logger.d(TAG, "onAppResumed() skipped: debounced duplicate lifecycle event")
            return
        }
        lastResumeCheckMs = now

        val gen = sessionGenCounter.get()
        // Avoid cancelling or duplicating a direct connect or backoff cycle that is already in progress.
        if (connectJob?.isActive == true || reconnectJob?.isActive == true) {
            logger.d(TAG, "onAppResumed() skipped: connect/reconnect already in flight")
            return
        }
        val sinceFail = now - lastAutoConnectFailureMs
        if (!snap.isReadyForCommands && lastAutoConnectFailureMs > 0L && sinceFail in 0L until RESUME_RETRY_COOLDOWN_MS) {
            logger.d(TAG, "onAppResumed() skipped: cooldown active (${sinceFail}ms)")
            return
        }
        scope.launch {
            val conn = activeConnection
            if (snap.isReadyForCommands && conn != null && conn.isSessionReady()) {
                val pingResult = conn.ping()
                if (sessionGenCounter.get() != gen || activeConnection !== conn) return@launch
                if (pingResult.isSuccess) {
                    logger.d(TAG, "onAppResumed() healthy ${conn.protocol.shortLabel} session confirmed via ping")
                    return@launch
                }
                logger.w(TAG, "onAppResumed() ping failed on ${conn.protocol.shortLabel}: ${pingResult.exceptionOrNull()?.message}")
                if (autoReconnectEnabled && !manuallyDisconnected && connectJob?.isActive != true) {
                    connect(dev, resetBackoff = true, reason = "resume_ping_failed")
                }
            } else if (autoReconnectEnabled && !manuallyDisconnected &&
                sessionGenCounter.get() == gen &&
                connectJob?.isActive != true &&
                reconnectJob?.isActive != true &&
                networkMonitor.isWifiOrLanConnected.value
            ) {
                connect(dev, resetBackoff = true, reason = "resume_not_ready")
            }
        }
    }

    /**
     * Called by MainActivity on onStop() (non-config change).
     * Releases stale/idle Wi-Fi sockets cleanly so zombie TCP sessions never persist in background,
     * while preserving manual/auto-reconnect intent for onResume().
     */
    fun onAppStopped() {
        val snap = _snapshot.value
        if (snap.pairingStatus == PairingStatus.PAIRING_REQUIRED ||
            snap.pairingStatus == PairingStatus.PAIRING_IN_PROGRESS
        ) {
            return
        }
        reconnectJob?.cancel()
        reconnectJob = null
        val isIdleOrBroken = !snap.isReadyForCommands || activeConnection?.isSessionReady() != true
        if (isIdleOrBroken) {
            sessionGenCounter.incrementAndGet()
            connectJob?.cancel()
            connectJob = null
            scope.launch {
                tearDownSession("app_stopped_release_idle")
            }
        }
    }

    /** Called by MainActivity on onDestroy() (non-config change) to guarantee full socket teardown. */
    fun onAppDestroyed() {
        sessionGenCounter.incrementAndGet()
        connectJob?.cancel()
        connectJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        scope.launch {
            tearDownSession("app_destroyed")
            runCatching { miLinkConnection.disconnect() }
            runCatching { androidTvRemoteConnection.disconnect() }
        }
    }

    /** Called once on app launch after reading saved preferences asynchronously. */
    fun autoConnectIfConfigured(device: TvDevice?) {
        scope.launch {
            val settings = preferencesStore.settingsFlow.first()
            autoReconnectEnabled = settings.autoReconnect
            if (device != null) {
                if (stickyProtocol == null) {
                    stickyProtocol = device.lastConnectedProtocol
                        ?: if (device.isPaired) ActiveProtocol.ANDROID_TV_REMOTE_V2 else null
                }
                if (settings.autoConnect && !manuallyDisconnected) {
                    if (!_snapshot.value.isReadyForCommands && connectJob?.isActive != true) {
                        connect(device, resetBackoff = true, reason = "auto_connect_launch")
                    }
                } else {
                    targetDevice = device
                    _snapshot.update { it.copy(device = device, stickyTransport = stickyProtocol) }
                }
            }
        }
    }

    fun retry() {
        val dev = targetDevice ?: return
        manuallyDisconnected = false
        retryAttempt = 0
        connect(dev, resetBackoff = true, reason = "manual_retry")
    }

    suspend fun submitPairingCode(code: String): Result<Unit> {
        val dev = targetDevice ?: return Result.failure(IllegalStateException("No TV selected."))
        val pairingGen = sessionGenCounter.get()
        _snapshot.update {
            it.copy(
                device = dev,
                activeTransport = ActiveProtocol.ANDROID_TV_REMOTE_V2,
                pairingStatus = PairingStatus.PAIRING_IN_PROGRESS,
                controlReadiness = ControlSessionReadiness.INITIALIZING,
            )
        }
        val result = androidTvRemoteConnection.submitPairingCode(code)
        if (sessionGenCounter.get() != pairingGen || manuallyDisconnected) {
            return Result.failure(CancellationException("Pairing cancelled or superseded by a newer session."))
        }
        if (result.isSuccess) {
            val gen = sessionGenCounter.incrementAndGet()
            lifecycleMutex.withLock {
                if (sessionGenCounter.get() != gen || manuallyDisconnected) {
                    runCatching { androidTvRemoteConnection.disconnect() }
                    return@withLock
                }
                commitReadySessionLocked(
                    gen = gen,
                    adapter = androidTvRemoteConnection,
                    device = dev,
                    switchReason = "pairing_succeeded_sticky_atv_v2",
                    markPaired = true,
                )
            }
        } else {
            val err = result.exceptionOrNull()?.message ?: "Pairing failed."
            _snapshot.update {
                it.copy(
                    pairingStatus = PairingStatus.PAIRING_REQUIRED,
                    lastErrorReason = err,
                )
            }
        }
        return result
    }

    suspend fun cancelPairing() {
        androidTvRemoteConnection.cancelPairing()
        _snapshot.update {
            it.copy(
                pairingStatus = PairingStatus.UNPAIRED,
                controlReadiness = ControlSessionReadiness.NOT_READY,
            )
        }
    }

    /**
     * Pure command dispatch path:
     *  - NEVER runs discovery
     *  - NEVER triggers pairing
     *  - NEVER switches transport
     *  - NEVER calls connect() on a ready session
     */
    suspend fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult {
        val snap = _snapshot.value
        val conn = activeConnection

        logger.d(
            TAG,
            "Button pressed=${command.label} action=$action activeTransport=${conn?.protocol?.shortLabel ?: "NONE"} sticky=$stickyProtocol controlReadiness=${snap.controlReadiness} auth=${snap.authStatus}",
        )

        if (conn == null) {
            val msg = "Not connected to a TV yet."
            logger.w(TAG, "Command rejected (${command.label}): activeConnection is null")
            _snapshot.update {
                it.copy(
                    lastCommandStatus = CommandDeliveryStatus.REJECTED,
                    lastCommandSummary = msg,
                )
            }
            return CommandResult.NotConnected(msg)
        }

        val adapterReady = conn.isSessionReady()
        if (!snap.isReadyForCommands || !adapterReady) {
            // Reconcile state only if the adapter IS actually ready right after pairing/connect
            if (adapterReady && conn.state.value is ConnectionState.Connected) {
                val dev = targetDevice
                if (dev != null) {
                    val gen = snap.sessionGeneration.takeIf { it > 0 } ?: sessionGenCounter.incrementAndGet()
                    lifecycleMutex.withLock {
                        commitReadySessionLocked(
                            gen = gen,
                            adapter = conn,
                            device = dev,
                            switchReason = "reconciled_verified_ready_session",
                            markPaired = conn.protocol == ActiveProtocol.ANDROID_TV_REMOTE_V2,
                        )
                    }
                }
            } else {
                val reason = "readiness=${snap.controlReadiness} auth=${snap.authStatus} adapterReady=$adapterReady"
                logger.w(TAG, "Verification failure (${command.label}): $reason")
                _snapshot.update {
                    it.copy(
                        lastCommandStatus = CommandDeliveryStatus.REJECTED,
                        lastCommandSummary = "Connection is not verified yet ($reason).",
                    )
                }
                return CommandResult.NotConnected("Connection is not verified yet.")
            }
        }

        val dispatchGen = sessionGenCounter.get()
        return commandMutex.withLock {
            if (activeConnection !== conn || !conn.isSessionReady() || sessionGenCounter.get() != dispatchGen) {
                val msg = "Session changed before ${command.label} could be sent."
                return@withLock CommandResult.NotConnected(msg)
            }
            val result = conn.sendCommand(command, action)
            val stillCurrent = activeConnection === conn && sessionGenCounter.get() == dispatchGen
            when (result) {
                is CommandResult.Success -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            lastCommandStatus = CommandDeliveryStatus.SENT,
                            lastCommandSummary = "${command.label} sent via ${conn.protocol.shortLabel}",
                            latencyMs = result.latencyMs ?: it.latencyMs,
                        )
                    }
                }
                is CommandResult.Unsupported -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            lastCommandStatus = CommandDeliveryStatus.REJECTED,
                            lastCommandSummary = "${command.label} unsupported on ${conn.protocol.shortLabel}",
                        )
                    }
                }
                is CommandResult.UnsupportedText -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            lastCommandStatus = CommandDeliveryStatus.REJECTED,
                            lastCommandSummary = result.reason,
                        )
                    }
                }
                is CommandResult.NotConnected -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            controlReadiness = ControlSessionReadiness.BROKEN,
                            lastCommandStatus = CommandDeliveryStatus.FAILED,
                            lastCommandSummary = result.reason,
                            lastErrorReason = result.reason,
                        )
                    }
                }
                is CommandResult.Error -> if (stillCurrent) {
                    logger.w(TAG, "Command write failed on ${conn.protocol.shortLabel}: ${result.message}")
                    _snapshot.update {
                        it.copy(
                            controlReadiness = ControlSessionReadiness.BROKEN,
                            lastCommandStatus = CommandDeliveryStatus.FAILED,
                            lastCommandSummary = result.message,
                            lastErrorReason = result.message,
                        )
                    }
                    if (autoReconnectEnabled && !manuallyDisconnected) {
                        targetDevice?.let {
                            scheduleReconnect(it, result.message, reason = "socket_write_error")
                        }
                    }
                }
            }
            result
        }
    }

    /**
     * Pure IME text dispatch path serialized behind [commandMutex].
     * Never triggers discovery, pairing, or MiLink reconnects.
     * Logs character count and unicode flag only (never raw user text).
     */
    suspend fun sendImeText(text: String, replaceAll: Boolean = false): CommandResult {
        val snap = _snapshot.value
        val conn = activeConnection
        val hasUnicode = text.any { it.code > 127 }

        logger.d(
            TAG,
            "IME send chars=${text.length} replaceAll=$replaceAll unicode=$hasUnicode activeTransport=${conn?.protocol?.shortLabel ?: "NONE"} readiness=${snap.controlReadiness}",
        )

        if (conn == null) {
            val msg = "Not connected to a TV yet."
            _snapshot.update {
                it.copy(
                    lastCommandStatus = CommandDeliveryStatus.REJECTED,
                    lastCommandSummary = msg,
                )
            }
            return CommandResult.NotConnected(msg)
        }

        val adapterReady = conn.isSessionReady()
        if (!snap.isReadyForCommands || !adapterReady) {
            if (adapterReady && conn.state.value is ConnectionState.Connected) {
                val dev = targetDevice
                if (dev != null) {
                    val gen = snap.sessionGeneration.takeIf { it > 0 } ?: sessionGenCounter.incrementAndGet()
                    lifecycleMutex.withLock {
                        commitReadySessionLocked(
                            gen = gen,
                            adapter = conn,
                            device = dev,
                            switchReason = "reconciled_verified_ready_session_ime",
                            markPaired = conn.protocol == ActiveProtocol.ANDROID_TV_REMOTE_V2,
                        )
                    }
                }
            } else {
                val msg = "Connection is not verified yet."
                _snapshot.update {
                    it.copy(
                        lastCommandStatus = CommandDeliveryStatus.REJECTED,
                        lastCommandSummary = msg,
                    )
                }
                return CommandResult.NotConnected(msg)
            }
        }

        val dispatchGen = sessionGenCounter.get()
        return commandMutex.withLock {
            if (activeConnection !== conn || !conn.isSessionReady() || sessionGenCounter.get() != dispatchGen) {
                return@withLock CommandResult.NotConnected("Session changed before text could be sent.")
            }
            val result = conn.sendImeText(text, replaceAll)
            val stillCurrent = activeConnection === conn && sessionGenCounter.get() == dispatchGen
            when (result) {
                is CommandResult.Success -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            lastCommandStatus = CommandDeliveryStatus.SENT,
                            lastCommandSummary = "Text (${text.length} chars) sent via ${conn.protocol.shortLabel}",
                            latencyMs = result.latencyMs ?: it.latencyMs,
                        )
                    }
                }
                is CommandResult.UnsupportedText -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            lastCommandStatus = CommandDeliveryStatus.REJECTED,
                            lastCommandSummary = result.reason,
                        )
                    }
                }
                is CommandResult.Unsupported -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            lastCommandStatus = CommandDeliveryStatus.REJECTED,
                            lastCommandSummary = "Text input unsupported on ${conn.protocol.shortLabel}",
                        )
                    }
                }
                is CommandResult.NotConnected -> if (stillCurrent) {
                    _snapshot.update {
                        it.copy(
                            controlReadiness = ControlSessionReadiness.BROKEN,
                            lastCommandStatus = CommandDeliveryStatus.FAILED,
                            lastCommandSummary = result.reason,
                            lastErrorReason = result.reason,
                        )
                    }
                }
                is CommandResult.Error -> if (stillCurrent) {
                    logger.w(TAG, "IME write failed on ${conn.protocol.shortLabel}: ${result.message}")
                    _snapshot.update {
                        it.copy(
                            controlReadiness = ControlSessionReadiness.BROKEN,
                            lastCommandStatus = CommandDeliveryStatus.FAILED,
                            lastCommandSummary = result.message,
                            lastErrorReason = result.message,
                        )
                    }
                    if (autoReconnectEnabled && !manuallyDisconnected) {
                        targetDevice?.let {
                            scheduleReconnect(it, result.message, reason = "ime_write_error")
                        }
                    }
                }
            }
            result
        }
    }

    suspend fun requestImeFocus(): CommandResult {
        val conn = activeConnection ?: return CommandResult.NotConnected("Not connected to a TV.")
        return conn.requestImeFocus()
    }

    suspend fun sendAppLink(appLink: String): CommandResult {
        val conn = activeConnection ?: return CommandResult.NotConnected("Connect Wi-Fi to launch TV apps")
        if (!_snapshot.value.isReadyForCommands || !conn.isSessionReady()) {
            return CommandResult.NotConnected("Connect Wi-Fi to launch TV apps")
        }
        return conn.sendAppLink(appLink)
    }

    suspend fun disconnect(manual: Boolean = true) {
        manuallyDisconnected = manual
        sessionGenCounter.incrementAndGet()
        connectJob?.cancel()
        reconnectJob?.cancel()
        tearDownSession(if (manual) "manual_disconnect" else "system_disconnect")
        _snapshot.update {
            it.copy(
                activeTransport = null,
                authStatus = AuthStatus.UNAUTHENTICATED,
                controlReadiness = ControlSessionReadiness.NOT_READY,
                reconnectAttempt = 0,
                nextRetryInMs = 0L,
            )
        }
        _connectionState.value = ConnectionState.Disconnected
    }

    suspend fun forgetDevice(deviceId: String) {
        if (targetDevice?.id == deviceId) {
            disconnect(manual = true)
            targetDevice = null
            stickyProtocol = null
            miLinkCooldownUntilMs = 0L
            _snapshot.value = ConnectionSnapshot()
        }
    }

    suspend fun testActiveConnection(): Result<Long> {
        val conn = activeConnection ?: return Result.failure(IllegalStateException("Not connected."))
        return conn.ping()
    }

    /**
     * Authoritative protocol selection policy with Sticky Active Protocol + MiLink cooldown.
     * Exposed internally for regression testing.
     */
    internal fun buildProtocolOrder(device: TvDevice): List<TvConnection> {
        val now = nowMs()
        val miLinkCoolingDown = now < miLinkCooldownUntilMs

        return when (device.preferredProtocol) {
            ProtocolType.MILINK -> listOf(miLinkConnection)
            ProtocolType.ANDROID_TV_REMOTE_V2 -> listOf(androidTvRemoteConnection)
            ProtocolType.AUTO -> {
                val preferAtvV2 = stickyProtocol == ActiveProtocol.ANDROID_TV_REMOTE_V2 ||
                    device.lastConnectedProtocol == ActiveProtocol.ANDROID_TV_REMOTE_V2 ||
                    device.isPaired

                when {
                    preferAtvV2 -> {
                        if (miLinkCoolingDown) {
                            listOf(androidTvRemoteConnection)
                        } else {
                            // Always try sticky ATV v2 first; MiLink only as fallback if ATV v2 is unreachable.
                            listOf(androidTvRemoteConnection, miLinkConnection)
                        }
                    }
                    stickyProtocol == ActiveProtocol.MILINK -> {
                        listOf(miLinkConnection, androidTvRemoteConnection)
                    }
                    miLinkCoolingDown -> {
                        listOf(androidTvRemoteConnection)
                    }
                    else -> {
                        // First-time AUTO discovery: try MiLink once, then fall back to ATV v2.
                        listOf(miLinkConnection, androidTvRemoteConnection)
                    }
                }
            }
        }
    }

    private suspend fun performConnect(gen: Long, device: TvDevice, reason: String) {
        if (sessionGenCounter.get() != gen) return

        if (!networkMonitor.isWifiOrLanConnected.value) {
            val msg = "No Wi-Fi connection. Connect phone and TV to the same Wi-Fi."
            _snapshot.update {
                it.copy(
                    device = device,
                    controlReadiness = ControlSessionReadiness.NOT_READY,
                    lastErrorReason = msg,
                )
            }
            _connectionState.value = ConnectionState.Failed(device, msg, stickyProtocol)
            return
        }

        tearDownSession("before_connect:$reason")

        val protocolOrder = buildProtocolOrder(device)
        logger.d(
            TAG,
            "Protocol order gen=$gen reason=$reason -> ${protocolOrder.joinToString { it.protocol.shortLabel }} (sticky=$stickyProtocol miLinkCooldown=${nowMs() < miLinkCooldownUntilMs})",
        )

        var lastError: String? = null
        var lastProtocol: ActiveProtocol? = null

        for (adapter in protocolOrder) {
            if (sessionGenCounter.get() != gen) return
            lastProtocol = adapter.protocol

            _snapshot.update {
                it.copy(
                    device = device,
                    activeTransport = adapter.protocol,
                    stickyTransport = stickyProtocol,
                    authStatus = AuthStatus.UNAUTHENTICATED,
                    controlReadiness = ControlSessionReadiness.INITIALIZING,
                    lastSwitchReason = reason,
                    sessionGeneration = gen,
                )
            }
            _connectionState.value = ConnectionState.Connecting(
                device = device,
                protocol = adapter.protocol,
                detail = if (adapter.protocol == ActiveProtocol.MILINK) {
                    "Trying Xiaomi MiLink (TCP ${device.miLinkPort})…"
                } else {
                    "Connecting via Android TV Remote v2 (TLS ${device.remotePort})…"
                },
            )

            val result = try {
                adapter.connect(device)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Result.failure(e)
            }

            if (sessionGenCounter.get() != gen || manuallyDisconnected) {
                if (result.isSuccess) {
                    logger.d(TAG, "Closing superseded adapter after late connect success gen=$gen")
                    runCatching { adapter.disconnect() }
                }
                return
            }

            if (result.isSuccess) {
                lifecycleMutex.withLock {
                    if (sessionGenCounter.get() != gen || manuallyDisconnected) {
                        logger.d(TAG, "Discarding superseded connect success gen=$gen")
                        runCatching { adapter.disconnect() }
                        return@withLock
                    }
                    commitReadySessionLocked(
                        gen = gen,
                        adapter = adapter,
                        device = device,
                        switchReason = reason,
                        markPaired = adapter.protocol == ActiveProtocol.ANDROID_TV_REMOTE_V2,
                    )
                }
                return
            }

            val ex = result.exceptionOrNull()
            if (ex is AndroidTvRemoteConnection.PairingRequiredException ||
                adapter.state.value is ConnectionState.PairingRequired
            ) {
                // Pin ATV v2 so pairing is never interrupted by MiLink.
                stickyProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2
                activeConnection = adapter
                _activeProtocol.value = adapter.protocol
                _snapshot.update {
                    it.copy(
                        device = device,
                        activeTransport = adapter.protocol,
                        stickyTransport = ActiveProtocol.ANDROID_TV_REMOTE_V2,
                        atvV2Availability = TransportAvailability.AVAILABLE,
                        pairingStatus = PairingStatus.PAIRING_REQUIRED,
                        authStatus = AuthStatus.UNAUTHENTICATED,
                        controlReadiness = ControlSessionReadiness.NOT_READY,
                        sessionGeneration = gen,
                        lastSwitchReason = "pairing_required_on_atv_v2",
                    )
                }
                _connectionState.value = adapter.state.value
                logger.d(TAG, "Pairing required on ATV v2 -> sticky transport pinned to ATV v2")
                return
            }

            // Record transport availability + apply cooldown to failed MiLink attempts
            val errMsg = ex?.message ?: "${adapter.protocol.shortLabel} unavailable."
            lastError = errMsg
            if (adapter.protocol == ActiveProtocol.MILINK) {
                miLinkCooldownUntilMs = nowMs() + MILINK_COOLDOWN_MS
                _snapshot.update {
                    it.copy(
                        miLinkAvailability = TransportAvailability.COOLDOWN,
                        lastSwitchReason = "milink_failed_cooldown_5m",
                        lastErrorReason = errMsg,
                    )
                }
                logger.w(TAG, "MiLink failed ($errMsg) -> cooldown active for ${MILINK_COOLDOWN_MS / 1000}s")
            } else {
                _snapshot.update {
                    it.copy(
                        atvV2Availability = TransportAvailability.UNAVAILABLE,
                        lastErrorReason = errMsg,
                    )
                }
                logger.w(TAG, "ATV v2 connect failed: $errMsg")
            }
        }

        val finalError = lastError ?: "Unable to connect to ${device.name}."
        lastAutoConnectFailureMs = nowMs()
        val willScheduleAutoReconnect =
            sessionGenCounter.get() == gen &&
                autoReconnectEnabled &&
                !manuallyDisconnected &&
                retryAttempt < MAX_AUTO_RETRIES
        _snapshot.update {
            it.copy(
                device = device,
                activeTransport = null,
                authStatus = AuthStatus.UNAUTHENTICATED,
                controlReadiness = if (willScheduleAutoReconnect) ControlSessionReadiness.NOT_READY else ControlSessionReadiness.BROKEN,
                lastErrorReason = finalError,
            )
        }
        if (willScheduleAutoReconnect) {
            scheduleReconnect(device, finalError, reason = "all_attempts_failed")
        } else {
            _connectionState.value = ConnectionState.Failed(
                device = device,
                message = finalError,
                protocolTried = lastProtocol,
                canRetry = true,
            )
        }
    }

    private suspend fun tryRefreshDeviceIp(device: TvDevice): TvDevice? {
        val dm = discoveryManager ?: return null
        if (!networkMonitor.isWifiOrLanConnected.value) return null
        val newHost = runCatching { dm.findUpdatedHostForDevice(device) }.getOrNull() ?: return null
        if (newHost.isBlank() || newHost == device.host) return null
        logger.d(TAG, "mDNS refreshed IP for ${device.name}: ${device.host} -> $newHost")
        preferencesStore.updateDeviceHost(device.id, newHost)
        val updated = device.copy(host = newHost)
        targetDevice = updated
        _snapshot.update { it.copy(device = updated, lastSwitchReason = "mdns_ip_refreshed") }
        return updated
    }

    private suspend fun commitReadySessionLocked(
        gen: Long,
        adapter: TvConnection,
        device: TvDevice,
        switchReason: String,
        markPaired: Boolean,
    ) {
        retryAttempt = 0
        reconnectJob?.cancel()
        activeConnection = adapter
        stickyProtocol = adapter.protocol
        _activeProtocol.value = adapter.protocol

        val connectedState = adapter.state.value as? ConnectionState.Connected
        val verifiedAt = connectedState?.verifiedAtMs ?: nowMs()
        val latency = connectedState?.latencyMs

        _snapshot.update {
            it.copy(
                device = device,
                activeTransport = adapter.protocol,
                stickyTransport = adapter.protocol,
                miLinkAvailability = if (adapter.protocol == ActiveProtocol.MILINK) {
                    TransportAvailability.AVAILABLE
                } else it.miLinkAvailability,
                atvV2Availability = if (adapter.protocol == ActiveProtocol.ANDROID_TV_REMOTE_V2) {
                    TransportAvailability.AVAILABLE
                } else it.atvV2Availability,
                pairingStatus = if (markPaired) PairingStatus.PAIRED else it.pairingStatus,
                authStatus = AuthStatus.AUTHENTICATED,
                controlReadiness = ControlSessionReadiness.READY,
                lastSwitchReason = switchReason,
                lastErrorReason = null,
                sessionGeneration = gen,
                verifiedAtMs = verifiedAt,
                latencyMs = latency,
                reconnectAttempt = 0,
                nextRetryInMs = 0L,
            )
        }
        _connectionState.value = connectedState ?: ConnectionState.Connected(
            device = device,
            protocol = adapter.protocol,
            verifiedAtMs = verifiedAt,
            latencyMs = latency,
        )

        preferencesStore.markDeviceConnected(
            deviceId = device.id,
            protocol = adapter.protocol,
            isPaired = if (markPaired) true else null,
        )
        logger.d(TAG, "Committed READY session gen=$gen active=${adapter.protocol.shortLabel} sticky=$stickyProtocol reason=$switchReason")
        observeAdapter(gen, adapter, device)
    }

    private fun observeAdapter(gen: Long, adapter: TvConnection, device: TvDevice) {
        adapterObserverJob?.cancel()
        imeObserverJob?.cancel()
        _imeState.value = adapter.imeState.value
        imeObserverJob = scope.launch {
            adapter.imeState.collect { ime ->
                if (activeConnection !== adapter || sessionGenCounter.get() != gen) return@collect
                _imeState.value = ime
            }
        }
        adapterObserverJob = scope.launch {
            adapter.state.collect { st ->
                // Ignore emissions from stale/superseded adapters or generations!
                if (activeConnection !== adapter || sessionGenCounter.get() != gen) return@collect

                when (st) {
                    is ConnectionState.Connected -> {
                        _snapshot.update {
                            it.copy(
                                authStatus = AuthStatus.AUTHENTICATED,
                                controlReadiness = ControlSessionReadiness.READY,
                                verifiedAtMs = st.verifiedAtMs,
                                latencyMs = st.latencyMs ?: it.latencyMs,
                                lastErrorReason = null,
                            )
                        }
                        _connectionState.value = st
                    }
                    is ConnectionState.Failed -> {
                        logger.w(TAG, "Adapter ${adapter.protocol.shortLabel} reported FAILED gen=$gen: ${st.message}")
                        val willAutoRetry = autoReconnectEnabled && !manuallyDisconnected && retryAttempt < MAX_AUTO_RETRIES
                        _snapshot.update {
                            it.copy(
                                controlReadiness = ControlSessionReadiness.BROKEN,
                                lastErrorReason = st.message,
                            )
                        }
                        if (willAutoRetry) {
                            scheduleReconnect(device, st.message, reason = "adapter_stream_failed")
                        } else {
                            _connectionState.value = st
                        }
                    }
                    else -> {
                        _connectionState.value = st
                    }
                }
            }
        }
    }

    private fun scheduleReconnect(device: TvDevice, lastError: String?, reason: String) {
        if (reconnectJob?.isActive == true) {
            logger.d(TAG, "Reconnect already scheduled; ignoring duplicate trigger ($reason)")
            return
        }
        if (retryAttempt >= MAX_AUTO_RETRIES) return
        val scheduledGen = sessionGenCounter.get()

        reconnectJob = scope.launch {
            retryAttempt++
            val backoffMs = computeBackoffMs(retryAttempt)
            logger.d(TAG, "Scheduling reconnect #$retryAttempt in ${backoffMs}ms sticky=$stickyProtocol reason=$reason")
            _snapshot.update {
                it.copy(
                    controlReadiness = ControlSessionReadiness.NOT_READY,
                    reconnectAttempt = retryAttempt,
                    nextRetryInMs = backoffMs,
                    lastErrorReason = lastError,
                    lastSwitchReason = "reconnect:$reason",
                )
            }
            _connectionState.value = ConnectionState.Reconnecting(
                device = device,
                attempt = retryAttempt,
                nextRetryInMs = backoffMs,
                lastError = lastError,
            )
            delay(backoffMs)
            if (!manuallyDisconnected && autoReconnectEnabled && sessionGenCounter.get() == scheduledGen) {
                val refreshed = if (retryAttempt >= 3) tryRefreshDeviceIp(device) ?: device else device
                if (!manuallyDisconnected && autoReconnectEnabled && sessionGenCounter.get() == scheduledGen) {
                    val nextGen = sessionGenCounter.incrementAndGet()
                    performConnect(nextGen, refreshed, reason = "backoff_retry_$reason")
                }
            }
        }
    }

    private suspend fun tearDownSession(reason: String) {
        adapterObserverJob?.cancel()
        adapterObserverJob = null
        imeObserverJob?.cancel()
        imeObserverJob = null
        _imeState.value = ImeSessionState()
        val prev = activeConnection
        activeConnection = null
        _activeProtocol.value = null
        if (prev != null) {
            logger.d(TAG, "Tearing down ${prev.protocol.shortLabel} session (reason=$reason)")
            runCatching { prev.disconnect() }
        }
    }

    companion object {
        private const val TAG = "ConnMgr"
        const val MAX_AUTO_RETRIES = 6
        const val MILINK_COOLDOWN_MS = 30_000L
        private const val RESUME_DEBOUNCE_MS = 1_000L
        private const val RESUME_RETRY_COOLDOWN_MS = 3_000L
        private const val BASE_BACKOFF_MS = 1_000L
        private const val MAX_BACKOFF_MS = 30_000L

        /** Pure helper exposed for unit testing exponential backoff schedule. */
        fun computeBackoffMs(attempt: Int): Long {
            val safeAttempt = attempt.coerceIn(1, 10)
            val exp = 1L shl (safeAttempt - 1)
            return min(BASE_BACKOFF_MS * exp, MAX_BACKOFF_MS)
        }
    }
}
