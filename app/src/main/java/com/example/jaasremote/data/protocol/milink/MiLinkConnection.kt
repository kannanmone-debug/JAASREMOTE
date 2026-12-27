package com.example.jaasremote.data.protocol.milink

import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvDevice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Primary connection adapter targeting Xiaomi MiLink service (`com.mitv.milinkservice`)
 * on TCP port 6091. No ADB, no Developer Options, no pairing prompt when supported.
 */
@Singleton
class MiLinkConnection private constructor(
    private val networkMonitor: NetworkMonitor?,
    private val logger: RemoteLogger,
    @Suppress("UNUSED_PARAMETER") marker: Boolean,
) : TvConnection {

    @Inject
    constructor(
        networkMonitor: NetworkMonitor,
        logger: RemoteLogger,
    ) : this(networkMonitor, logger, true)

    constructor(logger: RemoteLogger) : this(null, logger, false)

    override val protocol: ActiveProtocol = ActiveProtocol.MILINK

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ioMutex = Mutex()
    private val packetIdGen = AtomicInteger(1)
    private val sessionGenCounter = AtomicLong(0L)

    @Volatile private var currentSessionGen: Long = 0L
    @Volatile private var controlReady: Boolean = false
    @Volatile private var socket: Socket? = null
    private var output: BufferedOutputStream? = null
    private var input: DataInputStream? = null
    private var activeDevice: TvDevice? = null
    private var monitorJob: Job? = null

    override fun isSessionReady(): Boolean {
        val s = socket
        return controlReady &&
            s != null &&
            output != null &&
            !s.isClosed &&
            s.isConnected &&
            !s.isOutputShutdown
    }

    override suspend fun connect(device: TvDevice): Result<ActiveProtocol> = withContext(Dispatchers.IO) {
        val gen = sessionGenCounter.incrementAndGet()
        currentSessionGen = gen
        ioMutex.withLock {
            closeSocketLocked()
            activeDevice = device
            _state.value = ConnectionState.Connecting(
                device = device,
                protocol = protocol,
                detail = "Probing MiLink on ${device.host}:${device.miLinkPort}…",
            )
            logger.d(TAG, "connect() gen=$gen host=${device.host}:${device.miLinkPort}")

            try {
                val newSocket = Socket()
                newSocket.tcpNoDelay = true
                newSocket.keepAlive = true
                networkMonitor?.bindSocketToWifi(newSocket)
                newSocket.connect(InetSocketAddress(device.host, device.miLinkPort), CONNECT_TIMEOUT_MS)
                newSocket.soTimeout = PROBE_TIMEOUT_MS

                val out = BufferedOutputStream(newSocket.getOutputStream())
                val inp = DataInputStream(newSocket.getInputStream())

                val startNs = System.nanoTime()
                val probeId = packetIdGen.getAndIncrement()
                val probeFrame = MiLinkPacketCodec.encodeHeartbeat(probeId)
                out.write(probeFrame)
                out.flush()

                val ack = try {
                    MiLinkPacketCodec.readFrame(inp)
                } catch (e: SocketTimeoutException) {
                    newSocket.close()
                    val msg = "MiLink port ${device.miLinkPort} is open, but TV did not answer the protocol probe."
                    logger.w(TAG, "probe timeout gen=$gen: $msg")
                    if (currentSessionGen == gen) {
                        _state.value = ConnectionState.Failed(device, msg, protocol)
                    }
                    return@withContext Result.failure(IllegalStateException(msg, e))
                }

                if (ack == null || ack.type != MiLinkPacketCodec.TYPE_COMMAND) {
                    newSocket.close()
                    val msg = "Port ${device.miLinkPort} returned an unrecognized MiLink response."
                    logger.w(TAG, "probe invalid gen=$gen: $msg")
                    if (currentSessionGen == gen) {
                        _state.value = ConnectionState.Failed(device, msg, protocol)
                    }
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                if (currentSessionGen != gen) {
                    newSocket.close()
                    throw CancellationException("Superseded by newer attempt.")
                }

                val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                newSocket.soTimeout = READ_TIMEOUT_MS
                socket = newSocket
                output = out
                input = inp
                controlReady = true

                _state.value = ConnectionState.Connected(
                    device = device,
                    protocol = protocol,
                    verifiedAtMs = System.currentTimeMillis(),
                    latencyMs = rttMs,
                )
                logger.d(TAG, "MiLink READY gen=$gen rtt=${rttMs}ms")
                startSocketMonitor(gen, device)
                Result.success(protocol)
            } catch (ce: CancellationException) {
                if (currentSessionGen == gen) closeSocketLocked()
                throw ce
            } catch (e: Exception) {
                if (currentSessionGen == gen) {
                    closeSocketLocked()
                    val msg = e.message?.takeIf { it.isNotBlank() }
                        ?: "MiLink port ${device.miLinkPort} unreachable."
                    logger.w(TAG, "connect() failed gen=$gen: $msg")
                    _state.value = ConnectionState.Failed(device, msg, protocol)
                }
                Result.failure(e)
            }
        }
    }

    override suspend fun sendCommand(command: RemoteCommand, action: KeyAction): CommandResult =
        withContext(Dispatchers.IO) {
            if (command == RemoteCommand.VOICE) {
                return@withContext CommandResult.Unsupported(command, protocol.displayName)
            }

            ioMutex.withLock {
                if (!isSessionReady()) {
                    return@withContext CommandResult.NotConnected("MiLink control session is not ready.")
                }
                val out = output ?: return@withContext CommandResult.NotConnected("MiLink socket is closed.")
                val inp = input ?: return@withContext CommandResult.NotConnected("MiLink input stream is closed.")

                val gen = currentSessionGen
                val keyCode = mapMiLinkKeyCode(command)
                val startNs = System.nanoTime()
                try {
                    when (action) {
                        KeyAction.TAP -> {
                            sendKeyFrameLocked(out, keyCode, MiLinkPacketCodec.ACTION_DOWN, 0, 0)
                            sendKeyFrameLocked(out, keyCode, MiLinkPacketCodec.ACTION_UP, 0, 0)
                            logger.d(TAG, "TX MiLink key=${command.label} code=$keyCode seq=DOWN->UP write=OK")
                        }
                        KeyAction.LONG_PRESS_START -> {
                            sendKeyFrameLocked(out, keyCode, MiLinkPacketCodec.ACTION_DOWN, 1, MiLinkPacketCodec.FLAG_LONG_PRESS)
                            logger.d(TAG, "TX MiLink key=${command.label} code=$keyCode seq=DOWN(LONG) write=OK")
                        }
                        KeyAction.LONG_PRESS_END -> {
                            sendKeyFrameLocked(out, keyCode, MiLinkPacketCodec.ACTION_UP, 0, 0)
                            logger.d(TAG, "TX MiLink key=${command.label} code=$keyCode seq=UP(LONG) write=OK")
                        }
                    }

                    val latencyMs = runCatching {
                        val s = socket
                        val oldTimeout = s?.soTimeout ?: READ_TIMEOUT_MS
                        s?.soTimeout = ACK_WAIT_TIMEOUT_MS
                        val frame = try {
                            MiLinkPacketCodec.readFrame(inp)
                        } finally {
                            s?.soTimeout = oldTimeout
                        }
                        if (frame != null && frame.type == MiLinkPacketCodec.TYPE_COMMAND) {
                            ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                        } else null
                    }.getOrNull()

                    CommandResult.Success(latencyMs = latencyMs)
                } catch (e: Exception) {
                    if (currentSessionGen == gen) {
                        val dev = activeDevice
                        closeSocketLocked()
                        _state.value = ConnectionState.Failed(
                            device = dev,
                            message = "MiLink socket disconnected: ${e.message ?: "I/O error"}",
                            protocolTried = protocol,
                        )
                    }
                    logger.e(TAG, "TX MiLink FAILED key=${command.label}: ${e.message}", e)
                    CommandResult.Error("Failed to send ${command.label} over MiLink.", e)
                }
            }
        }

    override suspend fun ping(): Result<Long> = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (!isSessionReady()) return@withContext Result.failure(IllegalStateException("MiLink disconnected"))
            val out = output ?: return@withContext Result.failure(IllegalStateException("MiLink disconnected"))
            val inp = input ?: return@withContext Result.failure(IllegalStateException("MiLink disconnected"))
            val s = socket ?: return@withContext Result.failure(IllegalStateException("MiLink disconnected"))
            val gen = currentSessionGen

            return@withContext try {
                val startNs = System.nanoTime()
                val oldTimeout = s.soTimeout
                s.soTimeout = PROBE_TIMEOUT_MS
                try {
                    val id = packetIdGen.getAndIncrement()
                    out.write(MiLinkPacketCodec.encodeHeartbeat(id))
                    out.flush()
                    val frame = MiLinkPacketCodec.readFrame(inp)
                        ?: return@withContext Result.failure(IllegalStateException("EOF from MiLink"))
                    if (frame.type != MiLinkPacketCodec.TYPE_COMMAND) {
                        return@withContext Result.failure(IllegalStateException("Unexpected MiLink frame"))
                    }
                    val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    val dev = activeDevice
                    if (dev != null && currentSessionGen == gen) {
                        _state.value = ConnectionState.Connected(
                            device = dev,
                            protocol = protocol,
                            verifiedAtMs = System.currentTimeMillis(),
                            latencyMs = rttMs,
                        )
                    }
                    Result.success(rttMs)
                } finally {
                    s.soTimeout = oldTimeout
                }
            } catch (e: Exception) {
                if (currentSessionGen == gen) {
                    val dev = activeDevice
                    closeSocketLocked()
                    _state.value = ConnectionState.Failed(
                        device = dev,
                        message = "MiLink heartbeat lost.",
                        protocolTried = protocol,
                    )
                }
                Result.failure(e)
            }
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        sessionGenCounter.incrementAndGet()
        monitorJob?.cancel()
        monitorJob = null
        ioMutex.withLock {
            closeSocketLocked()
            _state.value = ConnectionState.Disconnected
        }
    }

    private fun startSocketMonitor(gen: Long, device: TvDevice) {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            while (isActive && currentSessionGen == gen) {
                val s = socket ?: break
                if (s.isClosed || !s.isConnected || s.isInputShutdown || s.isOutputShutdown) {
                    if (currentSessionGen == gen && controlReady) {
                        controlReady = false
                        _state.value = ConnectionState.Failed(
                            device = device,
                            message = "MiLink socket closed by TV.",
                            protocolTried = protocol,
                        )
                    }
                    break
                }
                kotlinx.coroutines.delay(HEARTBEAT_INTERVAL_MS)
                if (currentSessionGen == gen && isSessionReady()) {
                    val result = ping()
                    if (result.isFailure) break
                }
            }
        }
    }

    private fun sendKeyFrameLocked(
        out: BufferedOutputStream,
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        flags: Int,
    ) {
        val frame = MiLinkPacketCodec.encodeKeyEvent(
            packetId = packetIdGen.getAndIncrement(),
            keyCode = keyCode,
            action = action,
            repeatCount = repeatCount,
            metaState = 0,
            flags = flags,
        )
        out.write(frame)
        out.flush()
    }

    private fun closeSocketLocked() {
        controlReady = false
        runCatching { output?.close() }
        runCatching { input?.close() }
        runCatching { socket?.close() }
        output = null
        input = null
        socket = null
    }

    private fun mapMiLinkKeyCode(command: RemoteCommand): Int = command.androidKeyCode

    companion object {
        private const val TAG = "MiLink"
        private const val CONNECT_TIMEOUT_MS = 4000
        private const val PROBE_TIMEOUT_MS = 1500
        private const val ACK_WAIT_TIMEOUT_MS = 250
        private const val READ_TIMEOUT_MS = 5000
        private const val HEARTBEAT_INTERVAL_MS = 15_000L
    }
}
