package com.example.jaasremote.data.protocol.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Independent native Bluetooth HID Device transport manager.
 *
 * Strictly decoupled from Wi-Fi transports (MiLink / ATV v2):
 *  - Never touches Wi-Fi sockets or disconnects a healthy Wi-Fi session.
 *  - Never stores pairing secrets manually (Android OS owns bonding keys).
 *  - Guards against duplicate HID registrations, stale callbacks, and overlapping reports.
 */
@Singleton
class BluetoothHidManager(
    private val backend: BluetoothHidBackend,
    private val preferencesStore: JaasPreferencesStore,
    private val logger: RemoteLogger,
) : BluetoothHidCallbacks {

    @Inject
    constructor(
        @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
        preferencesStore: JaasPreferencesStore,
        logger: RemoteLogger,
    ) : this(
        backend = AndroidBluetoothHidBackend(context),
        preferencesStore = preferencesStore,
        logger = logger,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleMutex = Mutex()
    private val reportMutex = Mutex()
    private val sessionGen = AtomicLong(0L)

    private val _state = MutableStateFlow(BluetoothHidState())
    val state: StateFlow<BluetoothHidState> = _state.asStateFlow()

    @Volatile private var activeGeneration: Long = 0L
    @Volatile private var lastHostAddress: String? = null
    @Volatile private var lastHostName: String? = null
    @Volatile private var activeButtonsMask: Int = HidMouseButton.NONE
    @Volatile private var activeModifiersMask: Int = HidKeyModifier.NONE
    @Volatile private var receiverStarted: Boolean = false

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
                        oemHidSupported = it.oemHidSupported ?: settings.btHidAvailable,
                    )
                }
            }
        }
    }

    fun requiredPermissions(): Array<String> = backend.requiredRuntimePermissions()

    /** Strictly read-only capability check. Requests ZERO permissions. */
    fun refreshCapability(): BluetoothHidState {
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
            current.isRegistered -> BluetoothHidStatus.REGISTERED_DISCONNECTED
            else -> BluetoothHidStatus.IDLE
        }

        val message = when (nextStatus) {
            BluetoothHidStatus.NO_HARDWARE ->
                "No Bluetooth adapter detected on this phone."
            BluetoothHidStatus.UNSUPPORTED_API ->
                "Bluetooth HID Remote requires Android 9+ (API 28). This phone runs API $api."
            BluetoothHidStatus.UNAVAILABLE_OEM ->
                "This phone's Bluetooth stack did not expose the HID Device profile at runtime."
            BluetoothHidStatus.PERMISSION_REQUIRED ->
                "Grant Bluetooth Connect & Advertise permissions to pair as a TV remote."
            BluetoothHidStatus.BLUETOOTH_DISABLED ->
                "Turn on Bluetooth to register JAAS Remote as a Bluetooth input device."
            BluetoothHidStatus.IDLE ->
                "Ready to register JAAS Remote as a Bluetooth keyboard, mouse & TV remote."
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
            errorDetail = if (nextStatus == BluetoothHidStatus.ERROR) current.errorDetail else null,
        )
        _state.value = updated

        if (hasHw && hasHidApi && !receiverStarted) {
            backend.startListeningSystemEvents(this)
            receiverStarted = true
        }
        return updated
    }

    /** Registers JAAS Remote with Android's BluetoothHidDevice profile without duplicating registrations. */
    suspend fun registerHidDevice(): Result<Unit> = lifecycleMutex.withLock {
        val snap = refreshCapability()
        if (!snap.hasBluetoothHardware) {
            return Result.failure(IllegalStateException("No Bluetooth hardware available."))
        }
        if (!snap.supportsHidApi) {
            return Result.failure(IllegalStateException("Bluetooth HID requires Android 9+ (API 28)."))
        }
        if (!snap.hasPermissions) {
            return Result.failure(SecurityException("Bluetooth permissions are required."))
        }
        if (!snap.isBluetoothEnabled) {
            return Result.failure(IllegalStateException("Bluetooth is turned off."))
        }
        if (snap.isRegistered || snap.status == BluetoothHidStatus.REGISTERING) {
            logger.d(TAG, "Skipping duplicate HID registration (status=${snap.status})")
            return Result.success(Unit)
        }

        activeGeneration = sessionGen.incrementAndGet()
        _state.update {
            it.copy(
                status = BluetoothHidStatus.REGISTERING,
                statusMessage = "Registering JAAS Remote HID profile…",
                errorDetail = null,
            )
        }
        val started = backend.openProxyAndRegister(this)
        if (!started) {
            logger.w(TAG, "OEM Bluetooth stack refused getProfileProxy(HID_DEVICE)")
            persistAvailability(false)
            _state.update {
                it.copy(
                    status = BluetoothHidStatus.UNAVAILABLE_OEM,
                    oemHidSupported = false,
                    isRegistered = false,
                    statusMessage = "OEM Bluetooth stack does not support HID Device mode.",
                    errorDetail = "getProfileProxy(HID_DEVICE) returned false",
                )
            }
            return Result.failure(UnsupportedOperationException("OEM Bluetooth HID profile unavailable."))
        }
        return Result.success(Unit)
    }

    suspend fun unregisterHidDevice() = lifecycleMutex.withLock {
        activeGeneration = sessionGen.incrementAndGet()
        releaseAllKeysAndButtons()
        runCatching { backend.unregisterApp() }
        runCatching { backend.closeProxy() }
        _state.update {
            it.copy(
                status = if (it.isBluetoothEnabled && it.hasPermissions && it.supportsHidApi) {
                    BluetoothHidStatus.IDLE
                } else {
                    it.status
                },
                isRegistered = false,
                connectedHost = null,
                statusMessage = "Bluetooth HID unregistered.",
            )
        }
    }

    suspend fun connectToHost(address: String): Result<Unit> = lifecycleMutex.withLock {
        val snap = _state.value
        if (!snap.isRegistered) {
            return Result.failure(IllegalStateException("Register JAAS Remote as a HID device first."))
        }
        if (!snap.hasPermissions) {
            return Result.failure(SecurityException("Bluetooth permissions are required."))
        }
        val targetHost = snap.pairedHosts.firstOrNull { it.address.equals(address, ignoreCase = true) }
        _state.update {
            it.copy(
                status = BluetoothHidStatus.CONNECTING,
                statusMessage = "Connecting to ${targetHost?.name ?: address}…",
                errorDetail = null,
            )
        }
        val ok = backend.connectHost(address)
        if (!ok) {
            _state.update {
                it.copy(
                    status = BluetoothHidStatus.REGISTERED_DISCONNECTED,
                    statusMessage = "Could not initiate connection. Connect from TV → Remotes & Accessories.",
                    errorDetail = "BluetoothHidDevice.connect() returned false",
                )
            }
            return Result.failure(IllegalStateException("Bluetooth host connect request rejected."))
        }
        return Result.success(Unit)
    }

    suspend fun reconnectLastHost(): Result<Unit> {
        val addr = lastHostAddress ?: _state.value.lastHostAddress
            ?: return Result.failure(IllegalStateException("No previously paired Bluetooth host found."))
        if (!_state.value.isRegistered) {
            val reg = registerHidDevice()
            if (reg.isFailure) return reg
        }
        return connectToHost(addr)
    }

    suspend fun disconnectHost() = lifecycleMutex.withLock {
        val host = _state.value.connectedHost ?: return@withLock
        releaseAllKeysAndButtons()
        _state.update {
            it.copy(
                status = BluetoothHidStatus.DISCONNECTING,
                statusMessage = "Disconnecting from ${host.name}…",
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
                statusMessage = if (granted) {
                    "Phone is discoverable. On Mi Box go to Remotes & Accessories → Add accessory."
                } else {
                    "Discoverability cancelled. You can enable it anytime to pair."
                },
            )
        }
    }

    // --- Shared Input Command & Report Dispatch ---

    suspend fun sendCommand(command: RemoteCommand, action: KeyAction = KeyAction.TAP): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth HID is not connected to a TV host.")
        }
        val press = BluetoothHidReports.encodeCommandPress(command)
            ?: return CommandResult.Unsupported(command, "Bluetooth HID")

        return reportMutex.withLock {
            when (action) {
                KeyAction.TAP -> {
                    val sentPress = backend.sendReport(host.address, press.reportId, press.data)
                    if (!sentPress) {
                        return@withLock CommandResult.Error("Bluetooth HID report failed for ${command.label}.")
                    }
                    delay(18L)
                    val release = BluetoothHidReports.releaseReportFor(press.reportId)
                    backend.sendReport(host.address, release.reportId, release.data)
                    CommandResult.Success()
                }
                KeyAction.LONG_PRESS_START -> {
                    val sent = backend.sendReport(host.address, press.reportId, press.data)
                    if (sent) CommandResult.Success() else CommandResult.Error("Bluetooth HID hold failed.")
                }
                KeyAction.LONG_PRESS_END -> {
                    val release = BluetoothHidReports.releaseReportFor(press.reportId)
                    val sent = backend.sendReport(host.address, release.reportId, release.data)
                    if (sent) CommandResult.Success() else CommandResult.Error("Bluetooth HID release failed.")
                }
            }
        }
    }

    suspend fun sendMouseMove(dx: Int, dy: Int, wheel: Int = 0): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth HID is not connected.")
        }
        val report = BluetoothHidReports.encodeMouseReport(
            buttons = activeButtonsMask,
            dx = dx,
            dy = dy,
            wheel = wheel,
        )
        return reportMutex.withLock {
            val ok = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, report)
            if (ok) CommandResult.Success() else CommandResult.Error("Mouse report send failed.")
        }
    }

    suspend fun sendMouseClick(button: Int = HidMouseButton.LEFT): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth HID is not connected.")
        }
        return reportMutex.withLock {
            val downReport = BluetoothHidReports.encodeMouseReport(buttons = button)
            val sentDown = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, downReport)
            if (!sentDown) return@withLock CommandResult.Error("Mouse click failed.")
            delay(20L)
            val upReport = BluetoothHidReports.encodeMouseReport(buttons = HidMouseButton.NONE)
            backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, upReport)
            activeButtonsMask = HidMouseButton.NONE
            CommandResult.Success()
        }
    }

    suspend fun setMouseButtonHeld(button: Int, held: Boolean): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth HID is not connected.")
        }
        activeButtonsMask = if (held) activeButtonsMask or button else activeButtonsMask and button.inv()
        val report = BluetoothHidReports.encodeMouseReport(buttons = activeButtonsMask)
        return reportMutex.withLock {
            val ok = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_MOUSE, report)
            if (ok) CommandResult.Success() else CommandResult.Error("Mouse button state failed.")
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
            return CommandResult.NotConnected("Bluetooth HID is not connected.")
        }
        return reportMutex.withLock {
            val press = BluetoothHidReports.encodeKeyboardReport(modifiers = modifiers, keyUsage = usage)
            when (action) {
                KeyAction.TAP -> {
                    if (!backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, press)) {
                        return@withLock CommandResult.Error("Keyboard HID report failed.")
                    }
                    delay(16L)
                    backend.sendReport(
                        host.address,
                        BluetoothHidReports.REPORT_ID_KEYBOARD,
                        BluetoothHidReports.KEYBOARD_RELEASE,
                    )
                    CommandResult.Success()
                }
                KeyAction.LONG_PRESS_START -> {
                    if (backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, press)) {
                        CommandResult.Success()
                    } else {
                        CommandResult.Error("Keyboard HID press failed.")
                    }
                }
                KeyAction.LONG_PRESS_END -> {
                    if (backend.sendReport(
                            host.address,
                            BluetoothHidReports.REPORT_ID_KEYBOARD,
                            BluetoothHidReports.KEYBOARD_RELEASE,
                        )
                    ) {
                        CommandResult.Success()
                    } else {
                        CommandResult.Error("Keyboard HID release failed.")
                    }
                }
            }
        }
    }

    /**
     * Safe ASCII text typing strategy over standard USB HID keyboard scancodes.
     * Honestly refuses non-ASCII characters (like Malayalam) rather than dropping them silently
     * or pretending Unicode was delivered.
     */
    suspend fun sendText(text: String): CommandResult {
        val host = _state.value.connectedHost
        if (!_state.value.isReadyForCommands || host == null) {
            return CommandResult.NotConnected("Bluetooth HID is not connected to a TV host.")
        }
        if (text.isEmpty()) return CommandResult.Success()
        val plan = BluetoothHidReports.planTextEncoding(text)
        if (plan.strokes.isEmpty() && plan.hasUnsupported) {
            return CommandResult.UnsupportedText(
                "Bluetooth HID keyboard only supports ASCII characters. Switch to Wi-Fi ATV v2 for Malayalam / Unicode text.",
            )
        }
        return reportMutex.withLock {
            for (stroke in plan.strokes) {
                val down = BluetoothHidReports.encodeKeyboardReport(stroke.modifiers, stroke.keyUsage)
                val ok = backend.sendReport(host.address, BluetoothHidReports.REPORT_ID_KEYBOARD, down)
                if (!ok) {
                    return@withLock CommandResult.Error("Bluetooth HID text delivery interrupted.")
                }
                delay(12L)
                backend.sendReport(
                    host.address,
                    BluetoothHidReports.REPORT_ID_KEYBOARD,
                    BluetoothHidReports.KEYBOARD_RELEASE,
                )
                delay(10L)
            }
            if (plan.hasUnsupported) {
                CommandResult.UnsupportedText(
                    "Sent ASCII text only. Non-ASCII characters (e.g. Malayalam) need Wi-Fi ATV v2 IME.",
                )
            } else {
                CommandResult.Success()
            }
        }
    }

    /** Immediately emits zero release reports for keyboard, consumer, and mouse to prevent stuck keys or modifiers. */
    fun releaseAllKeysAndButtons() {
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
        activeGeneration = sessionGen.incrementAndGet()
        releaseAllKeysAndButtons()
        runCatching { backend.unregisterApp() }
        runCatching { backend.closeProxy() }
        if (receiverStarted) {
            backend.stopListeningSystemEvents()
            receiverStarted = false
        }
    }

    // --- BluetoothHidCallbacks ---

    override fun onProxyConnected(supported: Boolean) {
        logger.d(TAG, "HID proxy connected supported=$supported")
        persistAvailability(supported)
        _state.update {
            it.copy(
                oemHidSupported = supported,
                status = if (supported) it.status else BluetoothHidStatus.UNAVAILABLE_OEM,
                statusMessage = if (supported) {
                    "HID Device profile ready. Finishing registration…"
                } else {
                    "This phone's Bluetooth stack does not support HID Device mode."
                },
            )
        }
    }

    override fun onProxyDisconnected() {
        logger.w(TAG, "HID proxy disconnected")
        activeButtonsMask = HidMouseButton.NONE
        _state.update {
            it.copy(
                isRegistered = false,
                connectedHost = null,
                status = if (it.isBluetoothEnabled) {
                    BluetoothHidStatus.IDLE
                } else {
                    BluetoothHidStatus.BLUETOOTH_DISABLED
                },
                statusMessage = "Bluetooth HID service disconnected.",
            )
        }
    }

    override fun onAppStatusChanged(registered: Boolean, pluggedHost: BluetoothHostInfo?) {
        logger.d(TAG, "onAppStatusChanged registered=$registered host=${pluggedHost?.name}")
        if (registered) {
            persistAvailability(true)
            val bonded = backend.getBondedHosts()
            _state.update {
                it.copy(
                    oemHidSupported = true,
                    isRegistered = true,
                    pairedHosts = bonded,
                    status = if (it.isConnected) {
                        BluetoothHidStatus.CONNECTED
                    } else {
                        BluetoothHidStatus.REGISTERED_DISCONNECTED
                    },
                    statusMessage = if (it.isConnected) {
                        "Connected to ${it.connectedHost?.name}"
                    } else {
                        "JAAS Remote registered. Pair or connect from Mi Box → Remotes & Accessories."
                    },
                    errorDetail = null,
                )
            }
        } else {
            _state.update {
                it.copy(
                    isRegistered = false,
                    connectedHost = null,
                    status = if (it.oemHidSupported == false) {
                        BluetoothHidStatus.UNAVAILABLE_OEM
                    } else {
                        BluetoothHidStatus.IDLE
                    },
                    statusMessage = "Bluetooth HID app is not registered.",
                )
            }
        }
    }

    override fun onConnectionStateChanged(host: BluetoothHostInfo, state: Int) {
        logger.d(TAG, "onConnectionStateChanged host=${host.name} state=$state")
        val bonded = backend.getBondedHosts()
        when (state) {
            BluetoothProfile.STATE_CONNECTED -> {
                lastHostAddress = host.address
                lastHostName = host.name
                scope.launch {
                    preferencesStore.setLastBtHost(host.address, host.name)
                }
                _state.update {
                    it.copy(
                        status = BluetoothHidStatus.CONNECTED,
                        connectedHost = host.copy(isConnected = true),
                        pairedHosts = bonded,
                        lastHostAddress = host.address,
                        lastHostName = host.name,
                        statusMessage = "Connected to ${host.name} via Bluetooth HID.",
                        errorDetail = null,
                    )
                }
            }
            BluetoothProfile.STATE_CONNECTING -> {
                _state.update {
                    it.copy(
                        status = BluetoothHidStatus.CONNECTING,
                        pairedHosts = bonded,
                        statusMessage = "Connecting to ${host.name}…",
                    )
                }
            }
            BluetoothProfile.STATE_DISCONNECTING -> {
                activeButtonsMask = HidMouseButton.NONE
                _state.update {
                    it.copy(
                        status = BluetoothHidStatus.DISCONNECTING,
                        statusMessage = "Disconnecting from ${host.name}…",
                    )
                }
            }
            BluetoothProfile.STATE_DISCONNECTED -> {
                activeButtonsMask = HidMouseButton.NONE
                _state.update {
                    it.copy(
                        status = if (it.isRegistered) {
                            BluetoothHidStatus.REGISTERED_DISCONNECTED
                        } else {
                            BluetoothHidStatus.IDLE
                        },
                        connectedHost = null,
                        pairedHosts = bonded,
                        statusMessage = if (it.isRegistered) {
                            "Disconnected from ${host.name}. Ready to reconnect."
                        } else {
                            "Bluetooth HID disconnected."
                        },
                    )
                }
            }
        }
    }

    override fun onAdapterStateChanged(enabled: Boolean) {
        logger.d(TAG, "onAdapterStateChanged enabled=$enabled")
        if (!enabled) {
            activeButtonsMask = HidMouseButton.NONE
            _state.update {
                it.copy(
                    isBluetoothEnabled = false,
                    isRegistered = false,
                    isDiscoverable = false,
                    connectedHost = null,
                    pairedHosts = emptyList(),
                    status = BluetoothHidStatus.BLUETOOTH_DISABLED,
                    statusMessage = "Bluetooth was turned off.",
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
                    BluetoothDevice.BOND_BONDED -> "Paired with ${host.name}. Ready to connect."
                    BluetoothDevice.BOND_NONE -> "Pairing cancelled or removed for ${host.name}."
                    else -> it.statusMessage
                },
            )
        }
    }

    private fun persistAvailability(available: Boolean) {
        scope.launch {
            preferencesStore.setBtHidAvailable(available)
        }
    }

    companion object {
        private const val TAG = "BtHidMgr"
    }
}
