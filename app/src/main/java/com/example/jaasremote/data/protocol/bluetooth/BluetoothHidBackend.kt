package com.example.jaasremote.data.protocol.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.jaasremote.domain.model.BluetoothHostInfo
import java.util.concurrent.Executor

/** Specific reason for a Bluetooth HID setup or registration failure. */
enum class BluetoothHidFailureReason {
    PERMISSION_MISSING,
    BLUETOOTH_DISABLED,
    NO_HARDWARE,
    UNSUPPORTED_API,
    PROXY_REFUSED,
    REGISTER_APP_FAILED,
    UNSUPPORTED_PROFILE,
}

/** Shared human-readable diagnostics for Bluetooth HID failures. */
object BluetoothHidDiagnostics {
    const val MSG_PERMISSION_MISSING = "Permission needed"
    const val MSG_BT_DISABLED = "Bluetooth off"
    const val MSG_PROXY_REFUSED = "BT profile refused"
    const val MSG_REGISTER_FAILED = "HID register rejected"
    const val MSG_UNSUPPORTED_PROFILE = "HID profile unsupported"

    const val DETAIL_PERMISSION_CONNECT = "Missing BLUETOOTH_CONNECT permission"
    const val DETAIL_PERMISSION_ADVERTISE = "Missing BLUETOOTH_ADVERTISE permission"
    const val DETAIL_BT_DISABLED = "Bluetooth is turned off"
    const val DETAIL_NO_ADAPTER = "Bluetooth adapter unavailable"
    const val DETAIL_API_UNSUPPORTED = "Android 9+ (API 28) required for Bluetooth HID"
    const val DETAIL_PROXY_REFUSED =
        "getProfileProxy(HID_DEVICE) returned false (OEM stack refused or another HID app holds the slot)"
    const val DETAIL_REGISTER_FAILED =
        "registerApp() returned false (already registered or rejected by BT stack)"
    const val DETAIL_UNSUPPORTED_PROFILE =
        "HID_DEVICE profile proxy returned an unsupported implementation"

    const val STEP_1_WAITING_PROXY = "Step 1: Waiting for getProfileProxy onServiceConnected"
    const val STEP_2_SERVICE_CONNECTED = "Step 2: onServiceConnected fired — calling registerApp()"
    const val STEP_3_REGISTER_RETURNED_TRUE = "Step 3: registerApp() returned true — waiting for onAppStatusChanged"
    const val STEP_4_APP_UNREGISTERED = "Step 4: onAppStatusChanged(registered=false)"

    fun deviceInfo(): String =
        "manufacturer=${Build.MANUFACTURER} model=${Build.MODEL} sdk=${Build.VERSION.SDK_INT}"

    data class RegisterRetryOutcome(
        val succeeded: Boolean,
        val retriedAfterUnregister: Boolean,
        val error: Throwable? = null,
    )

    /**
     * Runs `register()`. If it returns `false` or throws, invokes `unregister()` once
     * to clear any stale registration on the Bluetooth stack and retries `register()` once.
     */
    internal fun runRegisterWithUnregisterRetry(
        register: () -> Boolean,
        unregister: () -> Boolean,
        onBeforeRetry: (Throwable?) -> Unit = {},
    ): RegisterRetryOutcome {
        var firstError: Throwable? = null
        val firstOk = runCatching { register() }
            .onFailure { firstError = it }
            .getOrDefault(false)
        if (firstOk) {
            return RegisterRetryOutcome(succeeded = true, retriedAfterUnregister = false)
        }

        onBeforeRetry(firstError)
        runCatching { unregister() }

        var secondError: Throwable? = null
        val secondOk = runCatching { register() }
            .onFailure { secondError = it }
            .getOrDefault(false)
        return RegisterRetryOutcome(
            succeeded = secondOk,
            retriedAfterUnregister = true,
            error = if (secondOk) null else (secondError ?: firstError),
        )
    }
}

/** Callback events emitted by the native BluetoothHidDevice profile layer. */
interface BluetoothHidCallbacks {
    fun onProxyConnected(supported: Boolean)
    fun onProxyDisconnected()
    fun onAppStatusChanged(registered: Boolean, pluggedHost: BluetoothHostInfo?)
    fun onConnectionStateChanged(host: BluetoothHostInfo, state: Int)
    fun onAdapterStateChanged(enabled: Boolean)
    fun onBondStateChanged(host: BluetoothHostInfo, bondState: Int)
    fun onRegistrationFailed(
        reason: BluetoothHidFailureReason,
        statusMessage: String,
        errorDetail: String,
    ) {}
    fun onRegistrationStep(step: String) {}
}

/**
 * Thin platform abstraction around Android's official `BluetoothHidDevice` API.
 * Allows deterministic Robolectric testing without mocking away real protocol or state-machine logic.
 */
interface BluetoothHidBackend {
    val apiLevel: Int
    fun hasBluetoothHardware(): Boolean
    fun hasRequiredPermissions(): Boolean
    fun requiredRuntimePermissions(): Array<String>
    fun isBluetoothEnabled(): Boolean
    fun openProxyAndRegister(callbacks: BluetoothHidCallbacks): Boolean
    fun unregisterApp(): Boolean
    fun closeProxy()
    fun connectHost(address: String): Boolean
    fun disconnectHost(address: String): Boolean
    fun getBondedHosts(): List<BluetoothHostInfo>
    fun getConnectedHosts(): List<BluetoothHostInfo> = emptyList()
    fun sendReport(address: String, reportId: Int, data: ByteArray): Boolean
    fun startListeningSystemEvents(callbacks: BluetoothHidCallbacks)
    fun stopListeningSystemEvents()
    fun getLastFailureReason(): BluetoothHidFailureReason? = null
    fun getLastFailureStatusMessage(): String? = null
    fun getLastFailureDetail(): String? = null
}

/**
 * Real Android platform backend using ONLY official Android APIs:
 *  - [BluetoothHidDevice]
 *  - [BluetoothHidDeviceAppSdpSettings]
 *  - [BluetoothHidDevice.Callback]
 *  - [BluetoothProfile.HID_DEVICE]
 *
 * Strictly zero BLE GATT or RFCOMM substitutes.
 */
class AndroidBluetoothHidBackend(
    context: Context,
) : BluetoothHidBackend {

    private val appContext: Context = context.applicationContext ?: context
    internal val resolvedContext: Context get() = appContext

    override val apiLevel: Int
        get() = Build.VERSION.SDK_INT

    private val bluetoothManager: BluetoothManager?
        get() = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val callbackExecutor: Executor = ContextCompat.getMainExecutor(appContext)
    internal val resolvedCallbackExecutor: Executor get() = callbackExecutor

    @Volatile private var hidDeviceProxy: BluetoothHidDevice? = null
    @Volatile private var proxyGeneration: Long = 0L
    @Volatile private var serviceListener: BluetoothProfile.ServiceListener? = null
    @Volatile private var systemReceiver: BroadcastReceiver? = null
    @Volatile private var lastFailureReason: BluetoothHidFailureReason? = null
    @Volatile private var lastFailureStatusMessage: String? = null
    @Volatile private var lastFailureDetail: String? = null

    override fun getLastFailureReason(): BluetoothHidFailureReason? = lastFailureReason
    override fun getLastFailureStatusMessage(): String? = lastFailureStatusMessage
    override fun getLastFailureDetail(): String? = lastFailureDetail

    private fun recordFailure(
        reason: BluetoothHidFailureReason,
        statusMessage: String,
        detail: String,
    ) {
        lastFailureReason = reason
        lastFailureStatusMessage = statusMessage
        lastFailureDetail = detail
        Log.w(TAG, "$detail [${BluetoothHidDiagnostics.deviceInfo()}]")
    }

    private fun clearFailure() {
        lastFailureReason = null
        lastFailureStatusMessage = null
        lastFailureDetail = null
    }

    override fun hasBluetoothHardware(): Boolean {
        return appContext.packageManager?.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) == true &&
            bluetoothAdapter != null
    }

    override fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                android.Manifest.permission.BLUETOOTH_CONNECT,
                android.Manifest.permission.BLUETOOTH_ADVERTISE,
            )
        } else {
            emptyArray()
        }
    }

    private fun missingPermissionDetail(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        if (ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.BLUETOOTH_CONNECT,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return BluetoothHidDiagnostics.DETAIL_PERMISSION_CONNECT
        }
        if (ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.BLUETOOTH_ADVERTISE,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return BluetoothHidDiagnostics.DETAIL_PERMISSION_ADVERTISE
        }
        return null
    }

    override fun hasRequiredPermissions(): Boolean {
        val perms = requiredRuntimePermissions()
        if (perms.isEmpty()) return true
        return perms.all { perm ->
            ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun isBluetoothEnabled(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        return runCatching { adapter.isEnabled }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    override fun openProxyAndRegister(callbacks: BluetoothHidCallbacks): Boolean {
        clearFailure()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            recordFailure(
                BluetoothHidFailureReason.UNSUPPORTED_API,
                "Android 9+ required",
                BluetoothHidDiagnostics.DETAIL_API_UNSUPPORTED,
            )
            return false
        }
        missingPermissionDetail()?.let { detail ->
            recordFailure(
                BluetoothHidFailureReason.PERMISSION_MISSING,
                BluetoothHidDiagnostics.MSG_PERMISSION_MISSING,
                detail,
            )
            return false
        }
        val adapter = bluetoothAdapter
        if (adapter == null) {
            recordFailure(
                BluetoothHidFailureReason.NO_HARDWARE,
                "No Bluetooth",
                BluetoothHidDiagnostics.DETAIL_NO_ADAPTER,
            )
            return false
        }
        if (!runCatching { adapter.isEnabled }.getOrDefault(false)) {
            recordFailure(
                BluetoothHidFailureReason.BLUETOOTH_DISABLED,
                BluetoothHidDiagnostics.MSG_BT_DISABLED,
                BluetoothHidDiagnostics.DETAIL_BT_DISABLED,
            )
            return false
        }

        val gen = ++proxyGeneration
        val existingProxy = hidDeviceProxy
        if (existingProxy != null) {
            callbacks.onRegistrationStep(BluetoothHidDiagnostics.STEP_2_SERVICE_CONNECTED)
            val ok = registerAppOnProxy(existingProxy, callbacks, gen)
            if (!ok) {
                releaseProxyInstance(adapter, existingProxy)
            }
            return ok
        }

        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (gen != proxyGeneration) {
                    runCatching { adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy) }
                    return
                }
                if (profile != BluetoothProfile.HID_DEVICE) return
                val hid = proxy as? BluetoothHidDevice
                if (hid == null) {
                    runCatching { adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy) }
                    recordFailure(
                        BluetoothHidFailureReason.UNSUPPORTED_PROFILE,
                        BluetoothHidDiagnostics.MSG_UNSUPPORTED_PROFILE,
                        BluetoothHidDiagnostics.DETAIL_UNSUPPORTED_PROFILE,
                    )
                    callbacks.onProxyConnected(false)
                    return
                }
                hidDeviceProxy = hid
                callbacks.onProxyConnected(true)
                callbacks.onRegistrationStep(BluetoothHidDiagnostics.STEP_2_SERVICE_CONNECTED)
                val ok = registerAppOnProxy(hid, callbacks, gen)
                if (!ok) {
                    val reason = lastFailureReason ?: BluetoothHidFailureReason.REGISTER_APP_FAILED
                    val statusMsg = lastFailureStatusMessage ?: BluetoothHidDiagnostics.MSG_REGISTER_FAILED
                    val detail = lastFailureDetail ?: BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED
                    releaseProxyInstance(adapter, hid)
                    callbacks.onRegistrationFailed(reason, statusMsg, detail)
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (gen != proxyGeneration) return
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDeviceProxy = null
                    callbacks.onProxyDisconnected()
                }
            }
        }
        serviceListener = listener
        val requested = runCatching {
            adapter.getProfileProxy(appContext, listener, BluetoothProfile.HID_DEVICE)
        }.onFailure { err ->
            recordFailure(
                BluetoothHidFailureReason.PROXY_REFUSED,
                BluetoothHidDiagnostics.MSG_PROXY_REFUSED,
                "${BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED}: ${err.message}",
            )
        }.getOrDefault(false)
        if (!requested && lastFailureReason == null) {
            recordFailure(
                BluetoothHidFailureReason.PROXY_REFUSED,
                BluetoothHidDiagnostics.MSG_PROXY_REFUSED,
                BluetoothHidDiagnostics.DETAIL_PROXY_REFUSED,
            )
        }
        return requested
    }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("MissingPermission")
    private fun registerAppOnProxy(
        hid: BluetoothHidDevice,
        callbacks: BluetoothHidCallbacks,
        gen: Long,
    ): Boolean {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "JAAS Remote",
            "Bluetooth HID Remote, Keyboard & Mouse",
            "JAAS",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            BluetoothHidReports.COMBINED_DESCRIPTOR,
        )
        val hidCallback = object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                if (gen != proxyGeneration) return
                val host = pluggedDevice?.toHostInfo(isConnected = false)
                callbacks.onAppStatusChanged(registered, host)
            }

            override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
                if (gen != proxyGeneration || device == null) return
                val host = device.toHostInfo(isConnected = state == BluetoothProfile.STATE_CONNECTED)
                callbacks.onConnectionStateChanged(host, state)
            }

            override fun onGetReport(device: BluetoothDevice?, type: Byte, id: Byte, bufferSize: Int) {
                if (gen != proxyGeneration || device == null) return
                val reply = BluetoothHidReports.releaseReportFor(id.toInt() and 0xFF)
                runCatching {
                    hid.replyReport(device, type, id, reply.data)
                }.onFailure { err ->
                    Log.w(TAG, "replyReport failed id=${id.toInt()}: ${err.message}")
                }
            }

            override fun onSetReport(device: BluetoothDevice?, type: Byte, id: Byte, data: ByteArray?) {
                if (gen != proxyGeneration) return
                Log.d(TAG, "onSetReport type=$type id=${id.toInt()} len=${data?.size ?: 0}")
            }

            override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) {
                if (gen != proxyGeneration) return
                Log.d(TAG, "onSetProtocol protocol=$protocol")
            }

            override fun onVirtualCableUnplug(device: BluetoothDevice?) {
                if (gen != proxyGeneration || device == null) return
                callbacks.onConnectionStateChanged(
                    device.toHostInfo(isConnected = false),
                    BluetoothProfile.STATE_DISCONNECTED,
                )
            }
        }
        val outcome = BluetoothHidDiagnostics.runRegisterWithUnregisterRetry(
            register = { hid.registerApp(sdp, null, null, callbackExecutor, hidCallback) },
            unregister = { hid.unregisterApp() },
            onBeforeRetry = { firstError ->
                Log.w(
                    TAG,
                    "registerApp() attempt 1 failed (${firstError?.message ?: "returned false"}); " +
                        "calling unregisterApp() before retrying [${BluetoothHidDiagnostics.deviceInfo()}]",
                )
            },
        )
        if (outcome.succeeded) {
            clearFailure()
            callbacks.onRegistrationStep(BluetoothHidDiagnostics.STEP_3_REGISTER_RETURNED_TRUE)
            return true
        }

        val errSuffix = outcome.error?.message?.let { ": $it" }.orEmpty()
        recordFailure(
            BluetoothHidFailureReason.REGISTER_APP_FAILED,
            BluetoothHidDiagnostics.MSG_REGISTER_FAILED,
            "${BluetoothHidDiagnostics.DETAIL_REGISTER_FAILED}$errSuffix",
        )
        return false
    }

    @SuppressLint("MissingPermission")
    override fun unregisterApp(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (!hasRequiredPermissions()) return false
        val hid = hidDeviceProxy ?: return true
        return runCatching { hid.unregisterApp() }.getOrDefault(false)
    }

    private fun releaseProxyInstance(adapter: BluetoothAdapter?, hid: BluetoothHidDevice) {
        if (hidDeviceProxy === hid) {
            hidDeviceProxy = null
        }
        serviceListener = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
            }
        }
    }

    override fun closeProxy() {
        proxyGeneration++
        val hid = hidDeviceProxy
        hidDeviceProxy = null
        serviceListener = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && hid != null) {
            runCatching {
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hid)
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun connectHost(address: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (!hasRequiredPermissions()) return false
        val hid = hidDeviceProxy ?: return false
        val device = findDevice(address) ?: return false
        return runCatching { hid.connect(device) }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    override fun disconnectHost(address: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (!hasRequiredPermissions()) return false
        val hid = hidDeviceProxy ?: return false
        val device = findDevice(address) ?: return false
        return runCatching { hid.disconnect(device) }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    override fun getBondedHosts(): List<BluetoothHostInfo> {
        if (!hasRequiredPermissions()) return emptyList()
        val adapter = bluetoothAdapter ?: return emptyList()
        val connectedSet = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { hidDeviceProxy?.connectedDevices.orEmpty().map { it.address }.toSet() }
                .getOrDefault(emptySet())
        } else {
            emptySet()
        }
        return runCatching {
            adapter.bondedDevices.orEmpty().map { dev ->
                dev.toHostInfo(isConnected = dev.address in connectedSet)
            }.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    override fun getConnectedHosts(): List<BluetoothHostInfo> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return emptyList()
        if (!hasRequiredPermissions()) return emptyList()
        val hid = hidDeviceProxy ?: return emptyList()
        return runCatching {
            hid.connectedDevices.orEmpty().map { it.toHostInfo(isConnected = true) }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    override fun sendReport(address: String, reportId: Int, data: ByteArray): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        if (!hasRequiredPermissions()) return false
        val hid = hidDeviceProxy
        if (hid == null) {
            Log.w(TAG, "sendReport($reportId) skipped: hidDeviceProxy is null")
            return false
        }
        val connectedDevice = runCatching {
            val connected = hid.connectedDevices.orEmpty()
            connected.firstOrNull { it.address.equals(address, ignoreCase = true) }
                ?: connected.firstOrNull()
        }.getOrNull()
        val device = connectedDevice ?: findDevice(address)
        if (device == null) {
            Log.w(TAG, "sendReport($reportId) skipped: host device not found for $address")
            return false
        }
        val sent = runCatching { hid.sendReport(device, reportId, data) }
            .onFailure { err -> Log.w(TAG, "sendReport($reportId) threw: ${err.message}") }
            .getOrDefault(false)
        if (!sent) {
            Log.w(TAG, "hid.sendReport(id=$reportId, len=${data.size}, dev=${device.address}) returned false")
        }
        return sent
    }

    override fun startListeningSystemEvents(callbacks: BluetoothHidCallbacks) {
        if (systemReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            @SuppressLint("MissingPermission")
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothAdapter.ACTION_STATE_CHANGED -> {
                        val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                        when (btState) {
                            BluetoothAdapter.STATE_ON -> callbacks.onAdapterStateChanged(true)
                            BluetoothAdapter.STATE_OFF, BluetoothAdapter.STATE_TURNING_OFF ->
                                callbacks.onAdapterStateChanged(false)
                        }
                    }
                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        if (!hasRequiredPermissions()) return
                        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        } ?: return
                        val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                        callbacks.onBondStateChanged(device.toHostInfo(isConnected = false), bondState)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(receiver, filter)
            }
            systemReceiver = receiver
        }
    }

    override fun stopListeningSystemEvents() {
        val receiver = systemReceiver ?: return
        systemReceiver = null
        runCatching { appContext.unregisterReceiver(receiver) }
    }

    private fun findDevice(address: String): BluetoothDevice? {
        val adapter = bluetoothAdapter ?: return null
        return runCatching {
            adapter.bondedDevices.orEmpty().firstOrNull { it.address.equals(address, ignoreCase = true) }
                ?: adapter.getRemoteDevice(address)
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.toHostInfo(isConnected: Boolean): BluetoothHostInfo {
        val safeName = runCatching { name }.getOrNull().orEmpty().ifBlank { "Bluetooth TV" }
        val safeBonded = runCatching { bondState == BluetoothDevice.BOND_BONDED }.getOrDefault(false)
        return BluetoothHostInfo(
            address = address,
            name = safeName,
            isConnected = isConnected,
            isBonded = safeBonded,
        )
    }

    companion object {
        private const val TAG = "AndroidBtHid"
    }
}
