package com.example.jaasremote.data.protocol.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.BluetoothHidState
import com.example.jaasremote.domain.model.BluetoothHidStatus
import com.example.jaasremote.domain.model.BluetoothHostInfo
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.HidKeyModifier
import com.example.jaasremote.domain.model.HidMouseButton
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Independent native Bluetooth HID Device transport manager.
 *
 * Includes:
 *  - Atomic 1-tap `ensureRegisteredAndConnect()` flow (eliminates the 2–3 tap bug).
 *  - Foreground `connectedDevice` service keep-alive so the HID proxy survives backgrounding.
 *  - Dedicated 125 Hz (8ms) background mouse report thread with delta coalescing.
 *  - Idle wake-up pulse after prolonged inactivity to wake Bluetooth sniff mode before input.
 */
@Singleton
class BluetoothHidManager private constructor(
    private val backend: BluetoothHidBackend,
    private val preferencesStore: JaasPreferencesStore,
    private val logger: RemoteLogger,
    private val appContext: Context?,
    private val useMouseThread: Boolean,
) : BluetoothHidCallbacks {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        preferencesStore: JaasPreferencesStore,
        logger: RemoteLogger,
    ) : this(
        backend = AndroidBluetoothHidBackend(context),
        preferencesStore = preferencesStore,
        logger = logger,
        appContext = context.applicationContext,
        useMouseThread = true,
    )

    constructor(
        backend: BluetoothHidBackend,
        preferencesStore: JaasPreferencesStore,
        logger: RemoteLogger,
    ) : this(
        backend = backend,
        preferencesStore = preferencesStore,
        logger = logger,
        appContext = null,
        useMouseThread = false,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleMutex = Mutex()
    private val reportMutex = Mutex()
    private val sessionGen = AtomicLong(0L)

    // Dedicated background 125 Hz (8ms) coalescing mouse report dispatcher
    private val pendingMouseDx = AtomicInteger(0)
    private val pendingMouseDy = AtomicInteger(0)
    private val pendingMouseWheel = AtomicInteger(0)
    private var mouseExecutor: ScheduledExecutorService? = null

    private val _state = MutableStateFlow(BluetoothHidState())
    val state: StateFlow<BluetoothHidState> = _state.asStateFlow()

    @Volatile private var activeGeneration: Long = 0L
    @Volatile private var lastHostAddress: String? = null
    @Volatile private var lastHostName: String? = null
    @Volatile private var pendingConnectHostAddress: String? = null
    @Volatile private var activeButtonsMask: Int = HidMouseButton.NONE
    @Volatile private var activeModifiersMask: Int = HidKeyModifier.NONE
    @Volatile private var receiverStarted: Boolean = false
    @Volatile private var lastReportSentMs: Long = 0L
    private var autoConnectRetryJob: Job? = null
    private var registerRetryJob: Job? = null
    private var registerWatchdogJob: Job? = null
    private var connectWatchdogJob: Job? = null
    @Volatile private var asyncRegisterRetryIndex: Int = 0
    @Volatile private var registerTargetHostForUi: String? = null
    @Volatile internal var lastRegisterStep: String = BluetoothHidDiagnostics.STEP_1_WAITING_PROXY

    internal var proxyRetryDelayMs: Long = PROXY_RETRY_DELAY_MS
    internal var proxyRetryDelaysMs: List<Long>? = null
    internal var registerTimeoutMs: Long = REGISTER_TIMEOUT_MS
    internal var connectTimeoutMs: Long = CONNECT_TIMEOUT_MS

    private fun retryScheduleMs(): List<Long> =
        proxyRetryDelaysMs ?: listOf(proxyRetryDelayMs, proxyRetryDelayMs * 2L)

    init {
        refreshCapability()
        scope.launch {
            preferencesStore.settingsFlow.collectLatest { settings ->
                lastHostAddress = settings.lastBtHostAddress
                lastHostName = settings.lastBtHostName
                _state.update {
                    it.copy(
                        lastHostAddress = settings.lastBtHostAddress,
                        lastHostName = settings.lastBtHostName,
                        // Only seed positive availability from prefs so a transient binder refusal
                        // can never permanently lock out Bluetooth HID across restarts.
                        oemHidSupported = it.oemHidSupported ?: settings.btHidAvailable?.takeIf { ok -> ok },
                    )
                }
            }
        }
        if (useMouseThread) {
            startMouseReportThread()
        }
    }

    private fun startMouseReportThread() {
        if (mouseExecutor != null) return
        val executor = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "jaas-hid-mouse-125hz").apply { isDaemon = true }
        }
        mouseExecutor = executor
        executor.scheduleAtFixedRate(
            { flushPendingMouseDelta() },
            MOUSE_REPORT_INTERVAL_MS,
            MOUSE_REPORT_INTERVAL_MS,
            TimeUnit.MILLISECONDS,
        )
    }

    private fun flushPendingMouseDelta() {
        val snap = _state.value
        val host = snap.connectedHost ?: return
        if (!snap.isReadyForCommands) return
        if (!reportMutex.tryLock()) return
        try {
            val rawDx = pendingMouseDx.getAndSet(0)
            val rawDy = pendingMouseDy.getAndSet(0)
            val rawWheel = pendingMouseWheel.getAndSet(0)
            if (rawDx == 0 && rawDy == 0 && rawWheel == 0) return

            val sendDx = rawDx.coerceIn(-127, 127)
            val sendDy = rawDy.coerceIn(-127, 127)
            val sendWheel = rawWheel.coerceIn(-127, 127)
            if (rawDx != sendDx) pendingMouseDx.addAndGet(rawDx - sendDx)
            if (rawDy != sendDy) pendingMouseDy.addAndGet(rawDy - sendDy)
            if (rawWheel != sendWheel) pendingMouseWheel.addAndGet(rawWheel - sendWheel)

            val now = System.currentTimeMillis()
            if (shouldSendWakePulse(now)) {
                val wake = BluetoothHidReports.encodeMouseReport(buttons = activeButtonsMask)
                val wakeOk = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, wake)
                if (!wakeOk) {
                    logger.w(TAG, "HID mouse wake pulse returned false for ${host.address}")
                }
                runCatching { Thread.sleep(WAKE_PULSE_SETTLE_MS) }
            }

            if (sendDx != 0 || sendDy != 0) {
                val moveReport = BluetoothHidReports.encodeMouseReport(
                    buttons = activeButtonsMask,
                    dx = sendDx,
                    dy = sendDy,
                    wheel = 0,
                )
                val moveOk = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, moveReport)
                if (moveOk) {
                    lastReportSentMs = System.currentTimeMillis()
                } else {
                    logger.w(TAG, "HID mouse move sendReport failed (dx=$sendDx, dy=$sendDy, btn=$activeButtonsMask)")
                }
            }

            if (sendWheel != 0) {
                val wheelReport = BluetoothHidReports.encodeMouseReport(
                    buttons = activeButtonsMask,
                    dx = 0,
                    dy = 0,
                    wheel = sendWheel,
                )
                val wheelOk = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, wheelReport)
                if (wheelOk) {
                    lastReportSentMs = System.currentTimeMillis()
                } else {
                    logger.w(TAG, "HID mouse scroll sendReport failed (wheel=$sendWheel)")
                }
            }
        } finally {
            reportMutex.unlock()
        }
    }

    /** Queues relative mouse movement/scroll onto the 60 Hz background thread (non-blocking). */
    fun enqueueMouseMove(dx: Int, dy: Int, wheel: Int = 0) {
        if (!useMouseThread) {
            scope.launch { sendMouseMove(dx, dy, wheel) }
            return
        }
        if (dx != 0) pendingMouseDx.addAndGet(dx)
        if (dy != 0) pendingMouseDy.addAndGet(dy)
        if (wheel != 0) pendingMouseWheel.addAndGet(wheel)
    }

    fun requiredPermissions(): Array<String> = backend.requiredRuntimePermissions()

    /** Strictly read-only capability check. Requests ZERO permissions. */
    fun refreshCapability(resetOemCache: Boolean = false): BluetoothHidState {
        if (resetOemCache) {
            clearUnavailableCache()
        }
        val api = backend.apiLevel
        val hasHw = backend.hasBluetoothHardware()
        val hasHidApi = api >= Build.VERSION_CODES.P
        val hasPerms = hasHw && hasHidApi && backend.hasRequiredPermissions()
        val btEnabled = hasHw && (!hasHidApi || !hasPerms || backend.isBluetoothEnabled())

        val current = _state.value
        val nextStatus = when {
            !hasHw -> BluetoothHidStatus.NO_HARDWARE
            !hasHidApi -> BluetoothHidStatus.UNSUPPORTED_API
            current.oemHidSupported == false -> BluetoothHidStatus.UNAVAILABLE_OEM
            !hasPerms -> BluetoothHidStatus.PERMISSION_REQUIRED
            !btEnabled -> BluetoothHidStatus.BLUETOOTH_DISABLED
            current.isConnected -> BluetoothHidStatus.CONNECTED
            current.status == BluetoothHidStatus.CONNECTING || current.status == BluetoothHidStatus.REGISTERING ->
                current.status
            current.isRegistered -> BluetoothHidStatus.REGISTERED_DISCONNECTED
            else -> BluetoothHidStatus.IDLE
        }

        val message = when (nextStatus) {
            BluetoothHidStatus.NO_HARDWARE -> "No Bluetooth"
            BluetoothHidStatus.UNSUPPORTED_API -> "Android 9+ required"
            BluetoothHidStatus.UNAVAILABLE_OEM -> current.statusMessage.takeIf {
                it.isNotBlank() && it != "HID ready"
            } ?: BluetoothHidDiagnostics.MSG_PROXY_REFUSED
            BluetoothHidStatus.PERMISSION_REQUIRED -> "Permission needed"
            BluetoothHidStatus.BLUETOOTH_DISABLED -> "Bluetooth off"
            BluetoothHidStatus.IDLE -> if (!current.errorDetail.isNullOrBlank() && current.statusMessage.isNotBlank()) {
                current.statusMessage
            } else {
                "HID ready"
            }
            else -> current.statusMessage
        }

        val bonded = if (hasHw && hasHidApi && hasPerms && btEnabled) {
            backend.getBondedHosts()
        } else {
            emptyList()
        }

        val updated = current.copy(
            status = nextStatus,
            apiLevel = api,
            hasBluetoothHardware = hasHw,
            supportsHidApi = hasHidApi,
            isBluetoothEnabled = btEnabled,
            hasPermissions = hasPerms,
            pairedHosts = bonded,
            statusMessage = message,
            errorDetail = when (nextStatus) {
                BluetoothHidStatus.CONNECTED,
                BluetoothHidStatus.REGISTERING,
                BluetoothHidStatus.CONNECTING -> null
                BluetoothHidStatus.PERMISSION_REQUIRED ->
                    current.errorDetail ?: BluetoothHidDiagnostics.DETAIL_PERMISSION_CONNECT
                BluetoothHidStatus.BLUETOOTH_DISABLED ->
                    current.errorDetail ?: BluetoothHidDiagnostics.DETAIL_BT_DISABLED
                else -> current.errorDetail
            },
        )
        _state.value = updated

        if (hasHw && hasHidApi && !receiverStarted) {
            backend.startListeningSystemEvents(this)
            receiverStarted = true
        }
        return updated
    }

    /**
     * Atomic 1-tap connect flow:
     *  1. Persists `pendingConnectHostAddress`.
     *  2. Binds proxy & registers HID app if not yet registered.
     *  3. Automatically connects inside `onAppStatusChanged(registered = true)` with 2 backoff retries.
     */
    suspend fun ensureRegisteredAndConnect(
        targetHostAddress: String? = lastHostAddress ?: _state.value.lastHostAddress,
    ): Result<Unit> {
        // Always clear any cached UNAVAILABLE_OEM refusal so user-triggered connects re-probe fresh.
        val snap = refreshCapability(resetOemCache = true)
        if (!snap.hasBluetoothHardware) {
            return Result.failure(IllegalStateException("No Bluetooth"))
        }
        if (!snap.supportsHidApi) {
            return Result.failure(IllegalStateException("Android 9+ required"))
        }
        if (!snap.hasPermissions) {
            return Result.failure(SecurityException("Permission needed"))
        }
        if (!snap.isBluetoothEnabled) {
            return Result.failure(IllegalStateException("Bluetooth off"))
        }

        val resolvedTarget = targetHostAddress?.takeIf { it.isNotBlank() }
            ?: lastHostAddress?.takeIf { it.isNotBlank() }
            ?: snap.lastHostAddress?.takeIf { it.isNotBlank() }
            ?: snap.pairedHosts.firstOrNull()?.address

        pendingConnectHostAddress = resolvedTarget

        if (snap.isConnected && (resolvedTarget == null || snap.connectedHost?.address.equals(resolvedTarget, ignoreCase = true))) {
            pendingConnectHostAddress = null
            return Result.success(Unit)
        }

        if (snap.isRegistered) {
            return if (resolvedTarget != null) {
                connectHostWithBackoff(resolvedTarget)
            } else {
                Result.success(Unit)
            }
        }

        // Reflect Connecting… immediately when a target host is queued for 1-tap connect
        val regResult = registerHidDeviceInternal(targetHostForUi = resolvedTarget)
        if (regResult.isFailure) {
            pendingConnectHostAddress = null
        }
        return regResult
    }

    /** Registers JAAS Remote with Android's BluetoothHidDevice profile without duplicating registrations. */
    suspend fun registerHidDevice(): Result<Unit> = registerHidDeviceInternal(targetHostForUi = null)

    private suspend fun registerHidDeviceInternal(targetHostForUi: String?): Result<Unit> = lifecycleMutex.withLock {
        val snap = refreshCapability(resetOemCache = true)
        if (!snap.hasBluetoothHardware) {
            val detail = BluetoothHidDiagnostics.DETAIL_NO_ADAPTER
            logger.w(TAG, "$detail [${BluetoothHidDiagnostics.deviceInfo()}]")
            _state.update { it.copy(errorDetail = detail) }
            return Result.failure(IllegalStateException("No Bluetooth"))
        }
        if (!snap.supportsHidApi) {
            val detail = BluetoothHidDiagnostics.DETAIL_API_UNSUPPORTED
            logger.w(TAG, "$detail [${BluetoothHidDiagnostics.deviceInfo()}]")
            _state.update { it.copy(errorDetail = detail) }
            return Result.failure(IllegalStateException("Android 9+ required"))
        }
        if (!snap.hasPermissions) {
            val detail = BluetoothHidDiagnostics.DETAIL_PERMISSION_CONNECT
            logger.w(TAG, "$detail [${BluetoothHidDiagnostics.deviceInfo()}]")
            _state.update { it.copy(errorDetail = detail) }
            return Result.failure(SecurityException(detail))
        }
        if (!snap.isBluetoothEnabled) {
            val detail = BluetoothHidDiagnostics.DETAIL_BT_DISABLED
            logger.w(TAG, "$detail [${BluetoothHidDiagnostics.deviceInfo()}]")
            _state.update { it.copy(errorDetail = detail) }
            return Result.failure(IllegalStateException(detail))
        }
        if (snap.isRegistered || snap.status == BluetoothHidStatus.REGISTERING) {
            logger.d(TAG, "Skipping duplicate HID registration (status=${snap.status})")
            return Result.success(Unit)
        }

        registerRetryJob?.cancel()
        registerRetryJob = null
        asyncRegisterRetryIndex = 0
        registerTargetHostForUi = targetHostForUi
        lastRegisterStep = BluetoothHidDiagnostics.STEP_1_WAITING_PROXY

        val gen = sessionGen.incrementAndGet()
        activeGeneration = gen
        appContext?.let {
            BluetoothHidService.start(
                context = it,
                statusText = if (targetHostForUi != null) "Connecting…" else "HID standby",
            )
        }
        _state.update {
            it.copy(
                status = if (targetHostForUi != null) BluetoothHidStatus.CONNECTING else BluetoothHidStatus.REGISTERING,
                statusMessage = if (targetHostForUi != null) "Connecting…" else "Registering…",
                errorDetail = null,
            )
        }

        val backoffDelays = retryScheduleMs()
        var started = backend.openProxyAndRegister(this)
        var attemptIndex = 0
        while (!started) {
            val reason = backend.getLastFailureReason()
            val statusMsg = backend.getLastFailureStatusMessage()
            val detail = backend.getLastFailureDetail() ?: BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED

            // Do not waste backoff cycles on deterministic preflight blockers
            if (reason == BluetoothHidFailureReason.PERMISSION_MISSING ||
                reason == BluetoothHidFailureReason.BLUETOOTH_DISABLED
            ) {
                logger.w(TAG, "HID registration blocked: $detail [${BluetoothHidDiagnostics.deviceInfo()}]")
                cancelWatchdogs()
                runCatching { backend.closeProxy() }
                appContext?.let { BluetoothHidService.stop(it) }
                val targetStatus = if (reason == BluetoothHidFailureReason.PERMISSION_MISSING) {
                    BluetoothHidStatus.PERMISSION_REQUIRED
                } else {
                    BluetoothHidStatus.BLUETOOTH_DISABLED
                }
                _state.update {
                    it.copy(
                        status = targetStatus,
                        isRegistered = false,
                        hasPermissions = if (reason == BluetoothHidFailureReason.PERMISSION_MISSING) false else it.hasPermissions,
                        isBluetoothEnabled = if (reason == BluetoothHidFailureReason.BLUETOOTH_DISABLED) false else it.isBluetoothEnabled,
                        statusMessage = statusMsg ?: targetStatus.displayLabel,
                        errorDetail = detail,
                    )
                }
                return Result.failure(
                    if (reason == BluetoothHidFailureReason.PERMISSION_MISSING) {
                        SecurityException(detail)
                    } else {
                        IllegalStateException(detail)
                    },
                )
            }

            if (attemptIndex >= backoffDelays.size) break
            val waitMs = backoffDelays[attemptIndex]
            attemptIndex++
            logger.w(
                TAG,
                "HID open/register attempt $attemptIndex failed: $detail; " +
                    "closing stale proxy and retrying after ${waitMs}ms [${BluetoothHidDiagnostics.deviceInfo()}]",
            )
            runCatching { backend.closeProxy() }
            delay(waitMs)
            if (activeGeneration != gen) {
                return Result.failure(IllegalStateException("Registration cancelled"))
            }
            started = backend.openProxyAndRegister(this)
        }

        if (!started) {
            val reason = backend.getLastFailureReason() ?: BluetoothHidFailureReason.PROXY_REFUSED
            val finalStatusMsg = backend.getLastFailureStatusMessage()
                ?: if (reason == BluetoothHidFailureReason.REGISTER_APP_FAILED) {
                    BluetoothHidDiagnostics.MSG_REGISTER_FAILED
                } else {
                    BluetoothHidDiagnostics.MSG_PROXY_REFUSED
                }
            val finalDetail = backend.getLastFailureDetail()
                ?: if (reason == BluetoothHidFailureReason.REGISTER_APP_FAILED) {
                    BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED
                } else {
                    BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED
                }
            logger.w(
                TAG,
                "Bluetooth HID unavailable after retries: $finalDetail [${BluetoothHidDiagnostics.deviceInfo()}]",
            )
            cancelWatchdogs()
            runCatching { backend.closeProxy() }
            appContext?.let { BluetoothHidService.stop(it) }
            _state.update {
                it.copy(
                    status = BluetoothHidStatus.UNAVAILABLE_OEM,
                    oemHidSupported = false,
                    isRegistered = false,
                    statusMessage = finalStatusMsg,
                    errorDetail = finalDetail,
                )
            }
            return Result.failure(UnsupportedOperationException(finalDetail))
        }
        startRegisterWatchdog(gen)
        return Result.success(Unit)
    }

    suspend fun unregisterHidDevice() = lifecycleMutex.withLock {
        registerRetryJob?.cancel()
        registerRetryJob = null
        autoConnectRetryJob?.cancel()
        cancelWatchdogs()
        pendingConnectHostAddress = null
        registerTargetHostForUi = null
        asyncRegisterRetryIndex = 0
        activeGeneration = sessionGen.incrementAndGet()
        releaseAllKeysAndButtons()
        runCatching { backend.unregisterApp() }
        runCatching { backend.closeProxy() }
        appContext?.let { BluetoothHidService.stop(it) }
        _state.update {
            it.copy(
                status = if (it.isBluetoothEnabled && it.hasPermissions && it.supportsHidApi) {
                    BluetoothHidStatus.IDLE
                } else {
                    it.status
                },
                isRegistered = false,
                connectedHost = null,
                statusMessage = "HID ready",
                errorDetail = null,
            )
        }
    }

    suspend fun connectToHost(address: String): Result<Unit> = lifecycleMutex.withLock {
        val snap = _state.value
        if (!snap.isRegistered) {
            pendingConnectHostAddress = address
            // Unlock path: caller should use ensureRegisteredAndConnect; return clear failure if invoked directly while unregistered
            return Result.failure(IllegalStateException("Register HID first"))
        }
        if (!snap.hasPermissions) {
            return Result.failure(SecurityException("Permission needed"))
        }
        pendingConnectHostAddress = address
        val targetHost = snap.pairedHosts.firstOrNull { it.address.equals(address, ignoreCase = true) }
        _state.update {
            it.copy(
                status = BluetoothHidStatus.CONNECTING,
                statusMessage = "Connecting…",
                errorDetail = null,
            )
        }
        val ok = backend.connectHost(address)
        if (!ok) {
            connectWatchdogJob?.cancel()
            _state.update {
                it.copy(
                    status = BluetoothHidStatus.REGISTERED_DISCONNECTED,
                    statusMessage = "Connect from TV settings",
                    errorDetail = "connect() returned false",
                )
            }
            return Result.failure(IllegalStateException("Connect request rejected"))
        }
        startConnectWatchdog(activeGeneration)
        appContext?.let {
            BluetoothHidService.start(
                context = it,
                hostName = targetHost?.name,
                statusText = "Connecting…",
            )
        }
        return Result.success(Unit)
    }

    private suspend fun connectHostWithBackoff(address: String): Result<Unit> {
        val first = connectToHost(address)
        if (first.isSuccess) return first

        autoConnectRetryJob?.cancel()
        val gen = activeGeneration
        autoConnectRetryJob = scope.launch {
            for (delayMs in CONNECT_BACKOFF_DELAYS_MS) {
                delay(delayMs)
                if (activeGeneration != gen) return@launch
                if (_state.value.isConnected || !_state.value.isRegistered) return@launch
                val pending = pendingConnectHostAddress ?: return@launch
                val res = connectToHost(pending)
                if (res.isSuccess) return@launch
            }
            if (_state.value.connectedHost == null) {
                pendingConnectHostAddress = null
            }
        }
        return first
    }

    suspend fun reconnectLastHost(): Result<Unit> {
        val addr = lastHostAddress ?: _state.value.lastHostAddress
            ?: return Result.failure(IllegalStateException("No paired host"))
        return ensureRegisteredAndConnect(addr)
    }

    suspend fun disconnectHost() = lifecycleMutex.withLock {
        autoConnectRetryJob?.cancel()
        connectWatchdogJob?.cancel()
        pendingConnectHostAddress = null
        val host = _state.value.connectedHost ?: return@withLock
        releaseAllKeysAndButtons()
        _state.update {
            it.copy(
                status = BluetoothHidStatus.DISCONNECTING,
                statusMessage = "Disconnecting…",
            )
        }
        runCatching { backend.disconnectHost(host.address) }
    }

    fun refreshBondedHosts() {
        val snap = _state.value
        if (!snap.hasPermissions || !snap.hasBluetoothHardware) return
        val hosts = backend.getBondedHosts()
        _state.update { it.copy(pairedHosts = hosts) }
    }

    fun buildDiscoverableIntent(durationSeconds: Int = 120): Intent {
        return Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, durationSeconds.coerceIn(60, 300))
        }
    }

    fun onDiscoverableResult(granted: Boolean) {
        _state.update {
            it.copy(
                isDiscoverable = granted,
                statusMessage = if (granted) "Discoverable" else "Cancelled",
            )
        }
    }

    // --- Idle Wake-Up Pulse Helper ---

    private fun shouldSendWakePulse(nowMs: Long): Boolean {
        val last = lastReportSentMs
        return last > 0L && (nowMs - last) > IDLE_WAKE_THRESHOLD_MS
    }

    private suspend fun sendWakePulseIfIdle(address: String) {
        if (shouldSendWakePulse(System.currentTimeMillis())) {
            val wake = BluetoothHidReports.encodeMouseReport(buttons = activeButtonsMask)
            backend.sendReport(address, BluetoothHidReports.REPORT_ID_MOUSE, wake)
            delay(WAKE_PULSE_SETTLE_MS)
        }
    }

    // --- Shared Input Command & Report Dispatch ---

    suspend fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth not connected.")
        }
        val press = BluetoothHidReports.encodeCommandPress(command)
            ?: return CommandResult.Unsupported(command, "Bluetooth HID")

        return reportMutex.withLock {
            sendWakePulseIfIdle(host.address)
            when (action) {
                KeyAction.TAP -> {
                    val sentPress = backend.sendReport(host.address, press.reportId, press.data)
                    if (!sentPress) {
                        return@withLock CommandResult.Error("HID report failed for ${command.label}.")
                    }
                    delay(18L)
                    val release = BluetoothHidReports.releaseReportFor(press.reportId)
                    backend.sendReport(host.address, release.reportId, release.data)
                    lastReportSentMs = System.currentTimeMillis()
                    CommandResult.Success()
                }
                KeyAction.LONG_PRESS_START -> {
                    val sent = backend.sendReport(host.address, press.reportId, press.data)
                    if (sent) {
                        lastReportSentMs = System.currentTimeMillis()
                        CommandResult.Success()
                    } else {
                        CommandResult.Error("HID hold failed.")
                    }
                }
                KeyAction.LONG_PRESS_END -> {
                    val release = BluetoothHidReports.releaseReportFor(press.reportId)
                    val sent = backend.sendReport(host.address, release.reportId, release.data)
                    if (sent) {
                        lastReportSentMs = System.currentTimeMillis()
                        CommandResult.Success()
                    } else {
                        CommandResult.Error("HID release failed.")
                    }
                }
            }
        }
    }

    suspend fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth not connected.")
        }
        return reportMutex.withLock {
            sendWakePulseIfIdle(host.address)
            val report = BluetoothHidReports.encodeMouseReport(
                buttons = activeButtonsMask,
                dx = dx,
                dy = dy,
                wheel = wheel,
            )
            val ok = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, report)
            if (ok) {
                lastReportSentMs = System.currentTimeMillis()
                CommandResult.Success()
            } else {
                logger.w(TAG, "sendMouseMove failed (dx=$dx, dy=$dy, wheel=$wheel)")
                CommandResult.Error("Mouse report failed.")
            }
        }
    }

    suspend fun sendMouseClick(button: Int = HidMouseButton.LEFT): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth not connected.")
        }
        return reportMutex.withLock {
            sendWakePulseIfIdle(host.address)
            val priorButtons = activeButtonsMask
            val downMask = priorButtons or button
            activeButtonsMask = downMask
            var sentDown = false
            try {
                val downReport = BluetoothHidReports.encodeMouseReport(buttons = downMask)
                sentDown = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, downReport)
                if (!sentDown) {
                    logger.w(TAG, "sendMouseClick DOWN failed for button=$button")
                    return@withLock CommandResult.Error("Mouse click failed.")
                }
                delay(CLICK_HOLD_DELAY_MS)
                CommandResult.Success()
            } finally {
                val releaseMask = priorButtons and button.inv()
                activeButtonsMask = releaseMask
                if (sentDown) {
                    val upReport = BluetoothHidReports.encodeMouseReport(buttons = releaseMask)
                    val sentUp = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, upReport)
                    if (!sentUp) {
                        logger.w(TAG, "sendMouseClick UP failed for button=$button")
                    }
                    lastReportSentMs = System.currentTimeMillis()
                }
            }
        }
    }

    suspend fun setMouseButtonHeld(button: Int, held: Boolean): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            if (!held) activeButtonsMask = activeButtonsMask and button.inv()
            return CommandResult.NotConnected("Bluetooth not connected.")
        }
        return reportMutex.withLock {
            sendWakePulseIfIdle(host.address)
            activeButtonsMask = if (held) activeButtonsMask or button else activeButtonsMask and button.inv()
            val report = BluetoothHidReports.encodeMouseReport(buttons = activeButtonsMask)
            val ok = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, report)
            if (ok) {
                lastReportSentMs = System.currentTimeMillis()
                CommandResult.Success()
            } else {
                logger.w(TAG, "setMouseButtonHeld failed (button=$button, held=$held)")
                CommandResult.Error("Mouse button failed.")
            }
        }
    }

    suspend fun sendMouseScroll(wheelDelta: Int): CommandResult =
        sendMouseMove(dx = 0, dy = 0, wheel = wheelDelta)

    suspend fun sendKeyboardKey(
        usage: Int,
        modifiers: Int = HidKeyModifier.NONE,
        action: KeyAction = KeyAction.TAP,
    ): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth not connected.")
        }
        return reportMutex.withLock {
            sendWakePulseIfIdle(host.address)
            val press = BluetoothHidReports.encodeKeyboardReport(modifiers = modifiers, keyUsage = usage)
            when (action) {
                KeyAction.TAP -> {
                    if (!backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, press)) {
                        return@withLock CommandResult.Error("Keyboard HID failed.")
                    }
                    delay(16L)
                    backend.sendReport(
                        host.address,
                        BluetoothHidReports.REPORT_ID_KEYBOARD,
                        BluetoothHidReports.KEYBOARD_RELEASE,
                    )
                    lastReportSentMs = System.currentTimeMillis()
                    CommandResult.Success()
                }
                KeyAction.LONG_PRESS_START -> {
                    if (backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, press)) {
                        lastReportSentMs = System.currentTimeMillis()
                        CommandResult.Success()
                    } else {
                        CommandResult.Error("Keyboard HID failed.")
                    }
                }
                KeyAction.LONG_PRESS_END -> {
                    if (backend.sendReport(
                            host.address,
                            BluetoothHidReports.REPORT_ID_KEYBOARD,
                            BluetoothHidReports.KEYBOARD_RELEASE,
                        )
                    ) {
                        lastReportSentMs = System.currentTimeMillis()
                        CommandResult.Success()
                    } else {
                        CommandResult.Error("Keyboard release failed.")
                    }
                }
            }
        }
    }

    suspend fun sendText(text: String): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth not connected.")
        }
        if (text.isEmpty()) return CommandResult.Success()
        val plan = BluetoothHidReports.planTextEncoding(text)
        if (plan.strokes.isEmpty() && plan.hasUnsupported) {
            return CommandResult.UnsupportedText(
                "Bluetooth HID supports ASCII only. Use Wi-Fi for Unicode.",
            )
        }
        return reportMutex.withLock {
            sendWakePulseIfIdle(host.address)
            for (stroke in plan.strokes) {
                val down = BluetoothHidReports.encodeKeyboardReport(stroke.modifiers, stroke.keyUsage)
                val ok = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, down)
                if (!ok) {
                    return@withLock CommandResult.Error("HID text interrupted.")
                }
                delay(12L)
                backend.sendReport(
                    host.address,
                    BluetoothHidReports.REPORT_ID_KEYBOARD,
                    BluetoothHidReports.KEYBOARD_RELEASE,
                )
                delay(10L)
            }
            lastReportSentMs = System.currentTimeMillis()
            if (plan.hasUnsupported) {
                CommandResult.UnsupportedText("ASCII sent. Use Wi-Fi for Unicode.")
            } else {
                CommandResult.Success()
            }
        }
    }

    /** Immediately emits zero release reports for keyboard, consumer, and mouse to prevent stuck keys or modifiers. */
    fun releaseAllKeysAndButtons() {
        pendingMouseDx.set(0)
        pendingMouseDy.set(0)
        pendingMouseWheel.set(0)
        val host = _state.value.connectedHost
        activeButtonsMask = HidMouseButton.NONE
        activeModifiersMask = HidKeyModifier.NONE
        if (host != null && _state.value.isRegistered) {
            runCatching {
                backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, BluetoothHidReports.KEYBOARD_RELEASE)
                backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_CONSUMER, BluetoothHidReports.CONSUMER_RELEASE)
                backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, BluetoothHidReports.encodeMouseReport())
            }
        }
    }

    fun release() {
        registerRetryJob?.cancel()
        registerRetryJob = null
        autoConnectRetryJob?.cancel()
        cancelWatchdogs()
        pendingConnectHostAddress = null
        activeGeneration = sessionGen.incrementAndGet()
        mouseExecutor?.shutdownNow()
        mouseExecutor = null
        releaseAllKeysAndButtons()
        runCatching { backend.unregisterApp() }
        runCatching { backend.closeProxy() }
        appContext?.let { BluetoothHidService.stop(it) }
        if (receiverStarted) {
            backend.stopListeningSystemEvents()
            receiverStarted = false
        }
    }

    // --- BluetoothHidCallbacks ---

    override fun onRegistrationStep(step: String) {
        lastRegisterStep = step
        logger.d(TAG, "HID registration progress: $step")
    }

    override fun onProxyConnected(supported: Boolean) {
        logger.d(TAG, "HID proxy connected supported=$supported")
        if (supported) {
            lastRegisterStep = BluetoothHidDiagnostics.STEP_2_SERVICE_CONNECTED
            persistAvailability(true)
        } else {
            // Do NOT permanently persist false — a binder reset or restart should re-probe fresh.
            persistAvailability(null)
            cancelWatchdogs()
            registerRetryJob?.cancel()
            registerRetryJob = null
            val detail = backend.getLastFailureDetail() ?: BluetoothHidDiagnostics.DETAIL_UNSUPPORTED_PROFILE
            val msg = backend.getLastFailureStatusMessage() ?: BluetoothHidDiagnostics.MSG_UNSUPPORTED_PROFILE
            logger.w(TAG, "HID proxy unsupported: $detail [${BluetoothHidDiagnostics.deviceInfo()}]")
            _state.update {
                it.copy(
                    oemHidSupported = false,
                    status = BluetoothHidStatus.UNAVAILABLE_OEM,
                    statusMessage = msg,
                    errorDetail = detail,
                )
            }
            pendingConnectHostAddress = null
            appContext?.let { BluetoothHidService.stop(it) }
            return
        }
        _state.update {
            it.copy(
                oemHidSupported = true,
                statusMessage = if (pendingConnectHostAddress != null) "Connecting…" else "Registering…",
            )
        }
    }

    override fun onRegistrationFailed(
        reason: BluetoothHidFailureReason,
        statusMessage: String,
        errorDetail: String,
    ) {
        registerWatchdogJob?.cancel()
        val gen = activeGeneration
        logger.w(
            TAG,
            "onRegistrationFailed reason=$reason detail=$errorDetail [${BluetoothHidDiagnostics.deviceInfo()}]",
        )
        runCatching { backend.closeProxy() }

        val schedule = retryScheduleMs()
        val retryIndex = asyncRegisterRetryIndex
        if (reason == BluetoothHidFailureReason.REGISTER_APP_FAILED && retryIndex < schedule.size) {
            asyncRegisterRetryIndex = retryIndex + 1
            val waitMs = schedule[retryIndex]
            logger.w(
                TAG,
                "Retrying HID proxy+register after async registerApp() failure (attempt ${retryIndex + 1}/${schedule.size}, wait=${waitMs}ms)",
            )
            registerRetryJob?.cancel()
            registerRetryJob = scope.launch {
                delay(waitMs)
                if (activeGeneration != gen) return@launch
                lifecycleMutex.withLock {
                    if (activeGeneration != gen) return@withLock
                    val started = backend.openProxyAndRegister(this@BluetoothHidManager)
                    if (!started) {
                        val fallbackMsg = backend.getLastFailureStatusMessage() ?: statusMessage
                        val fallbackDetail = backend.getLastFailureDetail() ?: errorDetail
                        logger.w(
                            TAG,
                            "Retry after registerApp() failure failed: $fallbackDetail [${BluetoothHidDiagnostics.deviceInfo()}]",
                        )
                        runCatching { backend.closeProxy() }
                        pendingConnectHostAddress = null
                        appContext?.let { BluetoothHidService.stop(it) }
                        _state.update {
                            it.copy(
                                oemHidSupported = false,
                                isRegistered = false,
                                status = BluetoothHidStatus.UNAVAILABLE_OEM,
                                statusMessage = fallbackMsg,
                                errorDetail = fallbackDetail,
                            )
                        }
                    } else {
                        startRegisterWatchdog(gen)
                    }
                }
            }
            return
        }

        registerRetryJob?.cancel()
        registerRetryJob = null
        pendingConnectHostAddress = null
        appContext?.let { BluetoothHidService.stop(it) }
        _state.update {
            it.copy(
                oemHidSupported = false,
                isRegistered = false,
                connectedHost = null,
                status = BluetoothHidStatus.UNAVAILABLE_OEM,
                statusMessage = statusMessage,
                errorDetail = errorDetail,
            )
        }
    }

    override fun onProxyDisconnected() {
        logger.w(TAG, "HID proxy disconnected")
        autoConnectRetryJob?.cancel()
        cancelWatchdogs()
        activeButtonsMask = HidMouseButton.NONE
        appContext?.let { BluetoothHidService.stop(it) }
        _state.update {
            it.copy(
                isRegistered = false,
                connectedHost = null,
                status = if (it.isBluetoothEnabled) {
                    BluetoothHidStatus.IDLE
                } else {
                    BluetoothHidStatus.BLUETOOTH_DISABLED
                },
                statusMessage = "HID disconnected",
            )
        }
    }

    override fun onAppStatusChanged(registered: Boolean, pluggedHost: BluetoothHostInfo?) {
        logger.d(TAG, "onAppStatusChanged registered=$registered host=${pluggedHost?.name} pending=$pendingConnectHostAddress")
        registerWatchdogJob?.cancel()
        if (registered) {
            persistAvailability(true)
            val bonded = backend.getBondedHosts()
            val alreadyConnected = backend.getConnectedHosts().firstOrNull()
            val pending = pendingConnectHostAddress ?: lastHostAddress?.takeIf { pluggedHost != null }
            _state.update {
                val effectiveConnected = it.connectedHost ?: alreadyConnected
                it.copy(
                    oemHidSupported = true,
                    isRegistered = true,
                    connectedHost = effectiveConnected,
                    pairedHosts = bonded,
                    status = when {
                        effectiveConnected != null -> BluetoothHidStatus.CONNECTED
                        pendingConnectHostAddress != null -> BluetoothHidStatus.CONNECTING
                        else -> BluetoothHidStatus.REGISTERED_DISCONNECTED
                    },
                    statusMessage = when {
                        effectiveConnected != null -> "Connected · ${effectiveConnected.name}"
                        pendingConnectHostAddress != null -> "Connecting…"
                        else -> "Standby"
                    },
                    errorDetail = null,
                )
            }
            if (alreadyConnected != null) {
                pendingConnectHostAddress = null
                lastHostAddress = alreadyConnected.address
                lastHostName = alreadyConnected.name
            }
            // Automatically connect to pendingConnectHostAddress after registration completes!
            val targetAddr = pendingConnectHostAddress
            if (!targetAddr.isNullOrBlank() && !_state.value.isConnected) {
                val gen = activeGeneration
                autoConnectRetryJob?.cancel()
                autoConnectRetryJob = scope.launch {
                    val attempts = listOf(0L) + CONNECT_BACKOFF_DELAYS_MS
                    for (waitMs in attempts) {
                        if (waitMs > 0L) delay(waitMs)
                        if (activeGeneration != gen) return@launch
                        if (_state.value.isConnected || !_state.value.isRegistered) return@launch
                        val addr = pendingConnectHostAddress ?: return@launch
                        val ok = backend.connectHost(addr)
                        if (ok) {
                            logger.d(TAG, "Auto-connect initiated after HID registration to $addr")
                            startConnectWatchdog(gen)
                            return@launch
                        }
                        logger.w(TAG, "Auto-connect attempt rejected for $addr (wait=${waitMs}ms)")
                    }
                    if (!_state.value.isConnected) {
                        pendingConnectHostAddress = null
                        _state.update {
                            it.copy(
                                status = BluetoothHidStatus.REGISTERED_DISCONNECTED,
                                statusMessage = "Standby",
                            )
                        }
                    }
                }
            } else if (pending == null && !_state.value.isConnected) {
                appContext?.let {
                    BluetoothHidService.start(it, statusText = "Standby")
                }
            }
        } else {
            lastRegisterStep = BluetoothHidDiagnostics.STEP_4_APP_UNREGISTERED
            autoConnectRetryJob?.cancel()
            connectWatchdogJob?.cancel()
            appContext?.let { BluetoothHidService.stop(it) }
            _state.update {
                val stalledDuringRegister = it.status == BluetoothHidStatus.REGISTERING ||
                    it.status == BluetoothHidStatus.CONNECTING
                val preserveFailure = it.oemHidSupported == false || it.errorDetail != null
                it.copy(
                    isRegistered = false,
                    connectedHost = null,
                    status = if (it.oemHidSupported == false) {
                        BluetoothHidStatus.UNAVAILABLE_OEM
                    } else {
                        BluetoothHidStatus.IDLE
                    },
                    statusMessage = when {
                        preserveFailure -> it.statusMessage
                        stalledDuringRegister -> "HID registration stopped"
                        else -> "HID ready"
                    },
                    errorDetail = when {
                        preserveFailure -> it.errorDetail
                        stalledDuringRegister -> BluetoothHidDiagnostics.STEP_4_APP_UNREGISTERED
                        else -> null
                    },
                )
            }
        }
    }

    override fun onConnectionStateChanged(host: BluetoothHostInfo, state: Int) {
        logger.d(TAG, "onConnectionStateChanged host=${host.name} state=$state")
        val bonded = backend.getBondedHosts()
        when (state) {
            BluetoothProfile.STATE_CONNECTED -> {
                autoConnectRetryJob?.cancel()
                connectWatchdogJob?.cancel()
                pendingConnectHostAddress = null
                lastHostAddress = host.address
                lastHostName = host.name
                lastReportSentMs = 0L // No wake pulse needed right after initial connect
                scope.launch {
                    preferencesStore.setLastBtHost(host.address, host.name)
                }
                appContext?.let {
                    BluetoothHidService.start(
                        context = it,
                        hostName = host.name,
                        statusText = "Connected · ${host.name}",
                    )
                }
                _state.update {
                    it.copy(
                        status = BluetoothHidStatus.CONNECTED,
                        connectedHost = host.copy(isConnected = true),
                        pairedHosts = bonded,
                        lastHostAddress = host.address,
                        lastHostName = host.name,
                        statusMessage = "Connected · ${host.name}",
                        errorDetail = null,
                    )
                }
            }
            BluetoothProfile.STATE_CONNECTING -> {
                _state.update {
                    it.copy(
                        status = BluetoothHidStatus.CONNECTING,
                        pairedHosts = bonded,
                        statusMessage = "Connecting…",
                    )
                }
            }
            BluetoothProfile.STATE_DISCONNECTING -> {
                activeButtonsMask = HidMouseButton.NONE
                _state.update {
                    it.copy(
                        status = BluetoothHidStatus.DISCONNECTING,
                        statusMessage = "Disconnecting…",
                    )
                }
            }
            BluetoothProfile.STATE_DISCONNECTED -> {
                connectWatchdogJob?.cancel()
                activeButtonsMask = HidMouseButton.NONE
                lastReportSentMs = 0L
                _state.update {
                    it.copy(
                        status = if (it.isRegistered) {
                            BluetoothHidStatus.REGISTERED_DISCONNECTED
                        } else {
                            BluetoothHidStatus.IDLE
                        },
                        connectedHost = null,
                        pairedHosts = bonded,
                        statusMessage = if (it.isRegistered) "Standby" else "HID ready",
                    )
                }
            }
        }
    }

    override fun onAdapterStateChanged(enabled: Boolean) {
        logger.d(TAG, "onAdapterStateChanged enabled=$enabled")
        if (!enabled) {
            registerRetryJob?.cancel()
            registerRetryJob = null
            autoConnectRetryJob?.cancel()
            cancelWatchdogs()
            pendingConnectHostAddress = null
            activeButtonsMask = HidMouseButton.NONE
            lastReportSentMs = 0L
            appContext?.let { BluetoothHidService.stop(it) }
            _state.update {
                it.copy(
                    isBluetoothEnabled = false,
                    isRegistered = false,
                    isDiscoverable = false,
                    connectedHost = null,
                    pairedHosts = emptyList(),
                    status = BluetoothHidStatus.BLUETOOTH_DISABLED,
                    statusMessage = "Bluetooth off",
                    errorDetail = BluetoothHidDiagnostics.DETAIL_BT_DISABLED,
                )
            }
        } else {
            refreshCapability()
        }
    }

    override fun onBondStateChanged(host: BluetoothHostInfo, bondState: Int) {
        logger.d(TAG, "onBondStateChanged host=${host.name} bondState=$bondState")
        if (bondState == BluetoothDevice.BOND_BONDED) {
            scope.launch {
                preferencesStore.setLastBtHost(host.address, host.name)
            }
        }
        val hosts = backend.getBondedHosts()
        _state.update {
            it.copy(
                pairedHosts = hosts,
                statusMessage = when (bondState) {
                    BluetoothDevice.BOND_BONDED -> "Paired · ${host.name}"
                    BluetoothDevice.BOND_NONE -> "Unpaired · ${host.name}"
                    else -> it.statusMessage
                },
            )
        }
    }

    private fun clearUnavailableCache() {
        if (_state.value.oemHidSupported == false) {
            _state.update { it.copy(oemHidSupported = null, errorDetail = null) }
            persistAvailability(null)
        }
    }

    private fun cancelWatchdogs() {
        registerWatchdogJob?.cancel()
        registerWatchdogJob = null
        connectWatchdogJob?.cancel()
        connectWatchdogJob = null
    }

    private fun startRegisterWatchdog(gen: Long) {
        registerWatchdogJob?.cancel()
        registerWatchdogJob = scope.launch {
            delay(registerTimeoutMs)
            if (activeGeneration != gen) return@launch
            val snap = _state.value
            if (!snap.isRegistered && (snap.status == BluetoothHidStatus.REGISTERING || snap.status == BluetoothHidStatus.CONNECTING)) {
                val step = lastRegisterStep
                val detail = "Registration timed out after ${registerTimeoutMs / 1000L}s ($step)"
                logger.w(TAG, "HID registration timed out after ${registerTimeoutMs}ms (gen=$gen, $step) [${BluetoothHidDiagnostics.deviceInfo()}]")
                pendingConnectHostAddress = null
                activeGeneration = sessionGen.incrementAndGet()
                runCatching { backend.closeProxy() }
                appContext?.let { BluetoothHidService.stop(it) }
                _state.update {
                    it.copy(
                        status = if (it.isBluetoothEnabled && it.hasPermissions && it.supportsHidApi) {
                            BluetoothHidStatus.IDLE
                        } else {
                            it.status
                        },
                        isRegistered = false,
                        connectedHost = null,
                        statusMessage = "BT stack busy — tap retry",
                        errorDetail = detail,
                    )
                }
            }
        }
    }

    private fun startConnectWatchdog(gen: Long) {
        connectWatchdogJob?.cancel()
        connectWatchdogJob = scope.launch {
            delay(connectTimeoutMs)
            if (activeGeneration != gen) return@launch
            val snap = _state.value
            if (snap.status == BluetoothHidStatus.CONNECTING && !snap.isConnected) {
                logger.w(TAG, "HID connect timed out after ${connectTimeoutMs}ms (gen=$gen, target=$pendingConnectHostAddress)")
                pendingConnectHostAddress = null
                _state.update {
                    it.copy(
                        status = if (it.isRegistered) BluetoothHidStatus.REGISTERED_DISCONNECTED else BluetoothHidStatus.IDLE,
                        connectedHost = null,
                        statusMessage = "Timeout — re-pair TV if needed",
                        errorDetail = "Connect timed out after ${connectTimeoutMs / 1000L}s",
                    )
                }
            }
        }
    }

    private fun persistAvailability(available: Boolean?) {
        scope.launch {
            preferencesStore.setBtHidAvailable(available)
        }
    }

    companion object {
        private const val TAG = "BtHidMgr"
        const val MOUSE_REPORT_INTERVAL_MS = 16L // ~60 Hz BT HID mouse dispatch
        const val CLICK_HOLD_DELAY_MS = 40L
        const val IDLE_WAKE_THRESHOLD_MS = 2_500L
        const val WAKE_PULSE_SETTLE_MS = 12L
        const val PROXY_RETRY_DELAY_MS = 600L
        const val PROXY_SECOND_RETRY_DELAY_MS = 1_200L
        val PROXY_RETRY_DELAYS_MS = listOf(PROXY_RETRY_DELAY_MS, PROXY_SECOND_RETRY_DELAY_MS)
        const val REGISTER_TIMEOUT_MS = 15_000L
        const val CONNECT_TIMEOUT_MS = 10_000L
        val CONNECT_BACKOFF_DELAYS_MS = listOf(800L, 1_800L)
    }
}
