package com.example.jaasremote.data.protocol.androidtv

import android.annotation.SuppressLint
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.data.security.ClientCertificateStore
import com.example.jaasremote.domain.connection.TvConnection
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.ConnectionState
import com.example.jaasremote.domain.model.ImeSessionState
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
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Android TV Remote Protocol v2 adapter.
 *  - Pairing endpoint: TCP port 6467 (TLS + pairingmessage.proto)
 *  - Control endpoint: TCP port 6466 (mutual TLS + remotemessage.proto)
 *
 * Key stability guarantees:
 *  - Negotiates the full feature mask (622 / 0x26E default) including KEY, POWER, VOLUME.
 *  - Tracks session generation so stale reader loops can NEVER tear down a newer session.
 *  - Keeps one healthy mTLS control socket alive across button presses (never reconnects per key).
 *  - Never logs private keys, certificates, or pairing secrets.
 */
@Singleton
class AndroidTvRemoteConnection private constructor(
    private val certificateStore: ClientCertificateStore,
    private val networkMonitor: NetworkMonitor?,
    private val logger: RemoteLogger,
    @Suppress("UNUSED_PARAMETER") marker: Boolean,
) : TvConnection {

    @Inject
    constructor(
        certificateStore: ClientCertificateStore,
        networkMonitor: NetworkMonitor,
        logger: RemoteLogger,
    ) : this(certificateStore, networkMonitor, logger, true)

    constructor(
        certificateStore: ClientCertificateStore,
        logger: RemoteLogger,
    ) : this(certificateStore, null, logger, false)

    override val protocol: ActiveProtocol = ActiveProtocol.ANDROID_TV_REMOTE_V2

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _imeState = MutableStateFlow(ImeSessionState())
    override val imeState: StateFlow<ImeSessionState> = _imeState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val pingCounter = AtomicInteger(100)
    private val sessionGenCounter = AtomicLong(0L)

    @Volatile private var currentSessionGen: Long = 0L
    @Volatile private var controlReady: Boolean = false
    @Volatile private var authenticated: Boolean = false
    @Volatile private var remoteSocket: SSLSocket? = null
    @Volatile private var remoteOutput: OutputStream? = null
    @Volatile private var readerJob: Job? = null
    @Volatile private var activeDevice: TvDevice? = null
    private val retriedHandshakeDeviceIds = ConcurrentHashMap.newKeySet<String>()

    // Pending pairing session held only while waiting for the user's 6-hex code
    @Volatile private var pairingSocket: SSLSocket? = null
    @Volatile private var pairingInput: InputStream? = null
    @Volatile private var pairingOutput: OutputStream? = null
    @Volatile private var pairingServerCert: X509Certificate? = null
    @Volatile private var pairingClientCert: X509Certificate? = null
    @Volatile private var pairingDevice: TvDevice? = null

    override fun isSessionReady(): Boolean {
        val s = remoteSocket
        val out = remoteOutput
        return controlReady &&
            authenticated &&
            s != null &&
            out != null &&
            !s.isClosed &&
            s.isConnected &&
            !s.isOutputShutdown
    }

    override suspend fun connect(device: TvDevice): Result<ActiveProtocol> = withContext(Dispatchers.IO) {
        val gen = sessionGenCounter.incrementAndGet()
        currentSessionGen = gen
        closeRemoteSocket()
        activeDevice = device
        authenticated = false
        controlReady = false

        _state.value = ConnectionState.Connecting(
            device = device,
            protocol = protocol,
            detail = "Establishing mTLS session on ${device.host}:${device.remotePort}…",
        )
        logger.d(TAG, "connect() gen=$gen host=${device.host}:${device.remotePort}")

        val identity = try {
            certificateStore.getOrCreateIdentity()
        } catch (e: Exception) {
            val msg = "Failed to load local TLS client certificate."
            logger.e(TAG, "cert load failed: $msg", e)
            if (currentSessionGen == gen) {
                _state.value = ConnectionState.Failed(device, msg, protocol)
            }
            return@withContext Result.failure(IllegalStateException(msg, e))
        }

        val hasPin = certificateStore.getTrustedServerFingerprint(device.id) != null
        val sslContext = buildSslContext(
            identity = identity,
            pinDeviceId = if (hasPin) device.id else null,
            captureServerCert = {},
        )

        try {
            val socket = sslContext.socketFactory.createSocket() as SSLSocket
            socket.tcpNoDelay = true
            socket.keepAlive = true
            networkMonitor?.bindSocketToWifi(socket)
            socket.connect(InetSocketAddress(device.host, device.remotePort), CONNECT_TIMEOUT_MS)
            socket.soTimeout = HANDSHAKE_TIMEOUT_MS
            socket.startHandshake()

            authenticated = true
            retriedHandshakeDeviceIds.remove(device.id)
            logger.d(TAG, "mTLS handshake authenticated gen=$gen pinPresent=$hasPin")

            val inp = socket.inputStream
            val out = socket.outputStream
            val startNs = System.nanoTime()

            // Send RemoteConfigure advertising full remote capabilities (622 = KEY|POWER|VOLUME|VOICE|AUDIO|APP_LINK)
            val configureMsg = AndroidTvRemoteCodec.encodeConfigure(
                featureMask = AndroidTvRemoteCodec.DEFAULT_FEATURE_MASK,
            )
            ProtoWireCodec.writeDelimitedMessage(out, configureMsg)
            logger.d(TAG, "TX RemoteConfigure mask=${AndroidTvRemoteCodec.DEFAULT_FEATURE_MASK} (0x${AndroidTvRemoteCodec.DEFAULT_FEATURE_MASK.toString(16)})")

            var configured = false
            var negotiatedMask = AndroidTvRemoteCodec.DEFAULT_FEATURE_MASK
            var setActiveSent = false
            var attempts = 0
            while (!configured && attempts < 6) {
                attempts++
                val incoming = AndroidTvRemoteCodec.decode(ProtoWireCodec.readDelimitedMessage(inp))
                when (incoming) {
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.Configure -> {
                        negotiatedMask = AndroidTvRemoteCodec.negotiateActiveMask(incoming.code1)
                        logger.d(TAG, "RX RemoteConfigure model=${incoming.model} tvMask=${incoming.code1} negotiated=$negotiatedMask")
                        ProtoWireCodec.writeDelimitedMessage(
                            out,
                            AndroidTvRemoteCodec.encodeSetActive(negotiatedMask),
                        )
                        setActiveSent = true
                        logger.d(TAG, "TX RemoteSetActive active=$negotiatedMask")
                        configured = true
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.SetActive -> {
                        logger.d(TAG, "RX RemoteSetActive active=${incoming.active}")
                        if (!setActiveSent) {
                            negotiatedMask = AndroidTvRemoteCodec.negotiateActiveMask(incoming.active)
                            ProtoWireCodec.writeDelimitedMessage(
                                out,
                                AndroidTvRemoteCodec.encodeSetActive(negotiatedMask),
                            )
                            setActiveSent = true
                            logger.d(TAG, "TX RemoteSetActive active=$negotiatedMask")
                        }
                        configured = true
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.PingRequest -> {
                        logger.d(TAG, "RX RemotePingRequest during handshake val1=${incoming.val1}")
                        ProtoWireCodec.writeDelimitedMessage(
                            out,
                            AndroidTvRemoteCodec.encodePingResponse(incoming.val1),
                        )
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.Start -> {
                        logger.d(TAG, "RX RemoteStart started=${incoming.started}")
                        if (!setActiveSent) {
                            ProtoWireCodec.writeDelimitedMessage(
                                out,
                                AndroidTvRemoteCodec.encodeSetActive(negotiatedMask),
                            )
                            setActiveSent = true
                        }
                        if (incoming.started) configured = true
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.RemoteError -> {
                        logger.w(TAG, "RX RemoteError value=${incoming.value} during handshake")
                        throw IllegalStateException("TV reported remote session error.")
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.ImeKeyInject -> {
                        val status = incoming.status
                        _imeState.value = _imeState.value.copy(
                            isActive = true,
                            packageName = incoming.packageName ?: _imeState.value.packageName,
                            fieldLabel = status?.label ?: _imeState.value.fieldLabel,
                            currentText = status?.value ?: _imeState.value.currentText,
                            fieldCounter = status?.counterField ?: _imeState.value.fieldCounter,
                            selectionStart = status?.start ?: 0,
                            selectionEnd = status?.end ?: 0,
                        )
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.ImeShowRequest -> {
                        val status = incoming.status
                        _imeState.value = _imeState.value.copy(
                            isActive = true,
                            fieldLabel = status?.label ?: _imeState.value.fieldLabel,
                            currentText = status?.value ?: _imeState.value.currentText,
                            fieldCounter = status?.counterField ?: _imeState.value.fieldCounter,
                            selectionStart = status?.start ?: 0,
                            selectionEnd = status?.end ?: 0,
                            fieldShowEventId = _imeState.value.fieldShowEventId + 1L,
                        )
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.ImeBatchEdit -> {
                        val lastEdit = incoming.edits.lastOrNull()?.imeObject
                        if (lastEdit != null) {
                            _imeState.value = _imeState.value.copy(
                                imeCounter = incoming.imeCounter,
                                fieldCounter = incoming.fieldCounter,
                                currentText = lastEdit.value,
                                selectionStart = lastEdit.start,
                                selectionEnd = lastEdit.end,
                            )
                        }
                    }
                    is AndroidTvRemoteCodec.ParsedRemoteMessage.Unknown -> {
                        logger.d(TAG, "RX unknown handshake message fields=${incoming.fieldNumbers}")
                    }
                }
            }

            if (!configured) {
                socket.close()
                throw IllegalStateException("TV did not complete Android TV Remote v2 configuration.")
            }

            if (currentSessionGen != gen) {
                socket.close()
                throw CancellationException("Superseded by newer connection attempt.")
            }

            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            // Bounded read timeout paired with heartbeat ping catches zombie sockets cleanly
            socket.soTimeout = SOCKET_SO_TIMEOUT_MS
            remoteSocket = socket
            remoteOutput = out
            controlReady = true

            _state.value = ConnectionState.Connected(
                device = device,
                protocol = protocol,
                verifiedAtMs = System.currentTimeMillis(),
                latencyMs = rttMs,
            )
            logger.d(TAG, "Control session READY gen=$gen rtt=${rttMs}ms mask=$negotiatedMask")
            startReaderLoop(gen, device, socket, inp, out)
            Result.success(protocol)
        } catch (ce: CancellationException) {
            if (currentSessionGen == gen) {
                closeRemoteSocket()
            }
            throw ce
        } catch (sslEx: SSLException) {
            if (currentSessionGen == gen) {
                closeRemoteSocket()
            }
            val alreadyPaired = device.isPaired || hasPin
            if (!alreadyPaired) {
                logger.w(TAG, "Unpaired TV mTLS handshake failed (${sslEx.javaClass.simpleName}) -> starting pairing on ${device.pairingPort}")
                startPairingSession(gen, device, identity)
            } else {
                val handshakeOnly = isHandshakeFailureAlert(sslEx)
                val alreadyRetriedHandshake = retriedHandshakeDeviceIds.contains(device.id)
                val shouldRePair = isExplicitCertRejection(sslEx, handshakeFailureRetried = alreadyRetriedHandshake)
                if (shouldRePair) {
                    retriedHandshakeDeviceIds.remove(device.id)
                    logger.w(TAG, "Explicit TLS cert rejection (${sslEx.message ?: sslEx.javaClass.simpleName}) -> starting pairing on ${device.pairingPort}")
                    startPairingSession(gen, device, identity)
                } else {
                    if (handshakeOnly) {
                        retriedHandshakeDeviceIds.add(device.id)
                    }
                    val detail = sslEx.message?.takeIf { it.isNotBlank() }
                        ?: sslEx.javaClass.simpleName
                    logger.w(TAG, "Transient SSLException on paired TV gen=$gen ($detail) -> retryable Failed (no re-pair)")
                    if (currentSessionGen == gen) {
                        _state.value = ConnectionState.Failed(
                            device = device,
                            message = "Connection interrupted ($detail). Retrying…",
                            protocolTried = protocol,
                        )
                    }
                    Result.failure(sslEx)
                }
            }
        } catch (e: Exception) {
            if (currentSessionGen == gen) {
                closeRemoteSocket()
                val msg = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach Android TV Remote v2 on port ${device.remotePort}."
                logger.w(TAG, "connect() failed gen=$gen: $msg")
                _state.value = ConnectionState.Failed(device, msg, protocol)
            }
            Result.failure(e)
        }
    }

    private suspend fun startPairingSession(
        gen: Long,
        device: TvDevice,
        identity: ClientCertificateStore.ClientTlsIdentity,
    ): Result<ActiveProtocol> {
        closePairingSocket()
        if (currentSessionGen == gen) {
            _state.value = ConnectionState.Connecting(
                device = device,
                protocol = protocol,
                detail = "Opening pairing session on ${device.host}:${device.pairingPort}…",
            )
        }
        return try {
            var capturedServerCert: X509Certificate? = null
            val sslContext = buildSslContext(
                identity = identity,
                pinDeviceId = null, // First-time pairing establishes the pin after secret verification
                captureServerCert = { capturedServerCert = it },
            )
            val socket = sslContext.socketFactory.createSocket() as SSLSocket
            socket.tcpNoDelay = true
            networkMonitor?.bindSocketToWifi(socket)
            socket.connect(InetSocketAddress(device.host, device.pairingPort), CONNECT_TIMEOUT_MS)
            socket.soTimeout = HANDSHAKE_TIMEOUT_MS
            socket.startHandshake()

            val serverCert = capturedServerCert
                ?: (socket.session.peerCertificates.firstOrNull() as? X509Certificate)
                ?: throw IllegalStateException("TV did not present a TLS certificate during pairing.")

            val inp = socket.inputStream
            val out = socket.outputStream

            ProtoWireCodec.writeDelimitedMessage(out, AndroidTvPairingCodec.encodePairingRequest())
            val reqAck = AndroidTvPairingCodec.decode(ProtoWireCodec.readDelimitedMessage(inp))
            if (reqAck.status != AndroidTvPairingCodec.STATUS_OK) {
                throw IllegalStateException("Pairing request rejected (status ${reqAck.status}).")
            }

            ProtoWireCodec.writeDelimitedMessage(out, AndroidTvPairingCodec.encodePairingOptions())
            val optionsAck = AndroidTvPairingCodec.decode(ProtoWireCodec.readDelimitedMessage(inp))
            if (optionsAck.status != AndroidTvPairingCodec.STATUS_OK) {
                throw IllegalStateException("Pairing options rejected (status ${optionsAck.status}).")
            }

            ProtoWireCodec.writeDelimitedMessage(out, AndroidTvPairingCodec.encodePairingConfiguration())
            val configAck = AndroidTvPairingCodec.decode(ProtoWireCodec.readDelimitedMessage(inp))
            if (configAck.status != AndroidTvPairingCodec.STATUS_OK) {
                throw IllegalStateException("Pairing configuration rejected (status ${configAck.status}).")
            }

            if (currentSessionGen != gen) {
                socket.close()
                throw CancellationException("Pairing superseded by newer attempt.")
            }

            pairingSocket = socket
            pairingInput = inp
            pairingOutput = out
            pairingServerCert = serverCert
            pairingClientCert = identity.certificate
            pairingDevice = device

            logger.d(TAG, "Pairing awaiting user 6-char code on ${device.host}:${device.pairingPort}")
            _state.value = ConnectionState.PairingRequired(
                device = device,
                reason = "Enter the 6-character code displayed on ${device.name}.",
            )
            Result.failure(PairingRequiredException("Pairing code required on TV screen."))
        } catch (ce: CancellationException) {
            closePairingSocket()
            throw ce
        } catch (e: Exception) {
            closePairingSocket()
            val msg = "Pairing unavailable on port ${device.pairingPort}: ${e.message ?: "connection refused"}"
            logger.w(TAG, msg)
            if (currentSessionGen == gen) {
                _state.value = ConnectionState.Failed(device, msg, protocol)
            }
            Result.failure(e)
        }
    }

    override suspend fun submitPairingCode(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        val device = pairingDevice ?: return@withContext Result.failure(
            IllegalStateException("No active pairing session."),
        )
        val out = pairingOutput ?: return@withContext Result.failure(
            IllegalStateException("Pairing session closed. Tap Retry to start again."),
        )
        val inp = pairingInput ?: return@withContext Result.failure(
            IllegalStateException("Pairing input stream closed."),
        )
        val clientKey = pairingClientCert?.publicKey as? RSAPublicKey
            ?: return@withContext Result.failure(IllegalStateException("Missing client RSA key."))
        val serverCert = pairingServerCert
            ?: return@withContext Result.failure(IllegalStateException("Missing TV certificate."))
        val serverKey = serverCert.publicKey as? RSAPublicKey
            ?: return@withContext Result.failure(IllegalStateException("Unsupported TV certificate key type."))

        // Security rule: never log pairing code or computed secret.
        val secretResult = AndroidTvPairingCodec.computeAndVerifySecret(code, clientKey, serverKey)
        if (secretResult.isFailure) {
            val errMsg = secretResult.exceptionOrNull()?.message ?: "Invalid pairing code."
            logger.w(TAG, "Pairing code local verification failed")
            _state.value = ConnectionState.PairingRequired(device, errMsg)
            return@withContext Result.failure(
                secretResult.exceptionOrNull() ?: IllegalStateException(errMsg),
            )
        }

        val pairingGen = sessionGenCounter.get()
        _state.value = ConnectionState.PairingInProgress(device, "Confirming code with TV…")
        return@withContext try {
            ProtoWireCodec.writeDelimitedMessage(
                out,
                AndroidTvPairingCodec.encodePairingSecret(secretResult.getOrThrow()),
            )
            val ack = AndroidTvPairingCodec.decode(ProtoWireCodec.readDelimitedMessage(inp))
            if (ack !is AndroidTvPairingCodec.ParsedPairingMessage.SecretAck ||
                ack.status != AndroidTvPairingCodec.STATUS_OK
            ) {
                throw IllegalStateException("TV rejected pairing secret (status ${ack.status}).")
            }

            if (sessionGenCounter.get() != pairingGen) {
                closePairingSocket()
                return@withContext Result.failure(CancellationException("Pairing superseded by newer session."))
            }

            // Persist pinned TV certificate fingerprint for future verified mTLS sessions.
            certificateStore.saveTrustedServerCert(device.id, serverCert)
            retriedHandshakeDeviceIds.remove(device.id)
            closePairingSocket()
            logger.d(TAG, "Pairing secret accepted & server cert pinned; opening control channel")

            val connectResult = connect(device)
            if (connectResult.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(
                    connectResult.exceptionOrNull()
                        ?: IllegalStateException("Paired, but control channel failed to open."),
                )
            }
        } catch (e: Exception) {
            closePairingSocket()
            val msg = e.message ?: "Pairing confirmation failed."
            logger.w(TAG, "Pairing confirmation failed: $msg")
            if (sessionGenCounter.get() == pairingGen) {
                _state.value = ConnectionState.Failed(device, msg, protocol)
            }
            Result.failure(e)
        }
    }

    override suspend fun cancelPairing() = withContext(Dispatchers.IO) {
        closePairingSocket()
        if (_state.value is ConnectionState.PairingRequired || _state.value is ConnectionState.PairingInProgress) {
            _state.value = ConnectionState.Disconnected
        }
    }

    override suspend fun sendCommand(command: RemoteCommand, action: KeyAction): CommandResult =
        withContext(Dispatchers.IO) {
            if (!isSessionReady()) {
                val reason = "controlReady=$controlReady authenticated=$authenticated socketOpen=${remoteSocket?.isClosed == false}"
                logger.w(TAG, "sendCommand(${command.label}) rejected: $reason")
                return@withContext CommandResult.NotConnected("Android TV Remote v2 control session not ready ($reason).")
            }

            val out = remoteOutput ?: return@withContext CommandResult.NotConnected(
                "Android TV Remote v2 output stream is null.",
            )
            val gen = currentSessionGen
            val keyCode = AndroidTvRemoteCodec.mapKeyCode(command)
            val dirName = AndroidTvRemoteCodec.directionName(action)

            writeMutex.withLock {
                try {
                    val startNs = System.nanoTime()
                    val payload = AndroidTvRemoteCodec.encodeKeyInject(command, action)
                    ProtoWireCodec.writeDelimitedMessage(out, payload)
                    val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    logger.d(
                        TAG,
                        "TX RemoteKeyInject gen=$gen button=${command.label} keyCode=$keyCode direction=$dirName bytes=${payload.size} write=OK rtt=${latencyMs}ms",
                    )
                    CommandResult.Success(latencyMs = latencyMs)
                } catch (e: Exception) {
                    logger.e(TAG, "TX RemoteKeyInject FAILED gen=$gen button=${command.label} keyCode=$keyCode: ${e.message}", e)
                    if (currentSessionGen == gen) {
                        val dev = activeDevice
                        closeRemoteSocket()
                        _state.value = ConnectionState.Failed(
                            device = dev,
                            message = "Control channel dropped: ${e.message ?: "socket closed"}",
                            protocolTried = protocol,
                        )
                    }
                    CommandResult.Error("Failed to send ${command.label}.", e)
                }
            }
        }

    override suspend fun requestImeFocus(): CommandResult = withContext(Dispatchers.IO) {
        if (!isSessionReady()) {
            return@withContext CommandResult.NotConnected("Android TV Remote v2 control session not ready.")
        }
        val out = remoteOutput ?: return@withContext CommandResult.NotConnected("Output stream unavailable.")
        val gen = currentSessionGen
        writeMutex.withLock {
            try {
                val payload = AndroidTvRemoteCodec.encodeImeShowRequest(true)
                ProtoWireCodec.writeDelimitedMessage(out, payload)
                logger.d(TAG, "TX RemoteImeShowRequest gen=$gen write=OK")
                CommandResult.Success()
            } catch (e: Exception) {
                logger.w(TAG, "TX RemoteImeShowRequest failed: ${e.message}")
                CommandResult.Error("Failed to request TV keyboard focus.", e)
            }
        }
    }

    override suspend fun sendAppLink(appLink: String): CommandResult = withContext(Dispatchers.IO) {
        val clean = appLink.trim()
        if (clean.isEmpty()) {
            return@withContext CommandResult.Error("App link URI is empty.")
        }
        if (!isSessionReady()) {
            return@withContext CommandResult.NotConnected("Android TV Remote v2 control session not ready.")
        }
        val out = remoteOutput ?: return@withContext CommandResult.NotConnected("Output stream unavailable.")
        val gen = currentSessionGen
        writeMutex.withLock {
            try {
                val payload = AndroidTvRemoteCodec.encodeAppLinkLaunch(clean)
                ProtoWireCodec.writeDelimitedMessage(out, payload)
                logger.d(TAG, "TX RemoteAppLinkLaunchRequest gen=$gen write=OK uri=$clean")
                CommandResult.Success()
            } catch (e: Exception) {
                logger.w(TAG, "TX RemoteAppLinkLaunchRequest failed: ${e.message}")
                CommandResult.Error("Failed to launch TV app via ATV v2.", e)
            }
        }
    }

    override suspend fun sendImeText(text: String, replaceAll: Boolean): CommandResult =
        withContext(Dispatchers.IO) {
            if (!isSessionReady()) {
                return@withContext CommandResult.NotConnected("Android TV Remote v2 control session not ready.")
            }
            val currentIme = _imeState.value
            if (!currentIme.isActive || currentIme.fieldCounter <= 0) {
                return@withContext CommandResult.UnsupportedText("Open a search box on your TV first, then type and send text.")
            }
            val out = remoteOutput ?: return@withContext CommandResult.NotConnected("Output stream unavailable.")
            val nextStart = if (replaceAll) 0 else currentIme.selectionStart.coerceAtLeast(0)
            val nextEnd = if (replaceAll) currentIme.currentText.length else currentIme.selectionEnd.coerceAtLeast(nextStart)
            val nextText = if (replaceAll) {
                text
            } else {
                val safeStart = nextStart.coerceIn(0, currentIme.currentText.length)
                val safeEnd = nextEnd.coerceIn(safeStart, currentIme.currentText.length)
                buildString {
                    append(currentIme.currentText.substring(0, safeStart))
                    append(text)
                    append(currentIme.currentText.substring(safeEnd))
                }
            }
            val gen = currentSessionGen
            val hasNonAscii = text.any { it.code > 127 }
            val nextImeCounter = currentIme.imeCounter + 1

            writeMutex.withLock {
                try {
                    val startNs = System.nanoTime()
                    _imeState.value = currentIme.copy(statusNote = "Sending text…")
                    val payload = AndroidTvRemoteCodec.encodeImeBatchEdit(
                        imeCounter = nextImeCounter,
                        fieldCounter = currentIme.fieldCounter,
                        text = nextText,
                        start = nextText.length,
                        end = nextText.length,
                        insertCursor = 1,
                    )
                    ProtoWireCodec.writeDelimitedMessage(out, payload)
                    val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                    _imeState.value = currentIme.copy(
                        currentText = nextText,
                        imeCounter = nextImeCounter,
                        selectionStart = nextText.length,
                        selectionEnd = nextText.length,
                        statusNote = "Text sent",
                    )
                    logger.d(
                        TAG,
                        "TX RemoteImeBatchEdit gen=$gen imeCounter=$nextImeCounter fieldCounter=${currentIme.fieldCounter} chars=${nextText.length} unicode=$hasNonAscii write=OK rtt=${latencyMs}ms",
                    )
                    CommandResult.Success(latencyMs = latencyMs)
                } catch (e: Exception) {
                    logger.e(TAG, "TX RemoteImeBatchEdit FAILED gen=$gen: ${e.message}", e)
                    if (currentSessionGen == gen) {
                        val dev = activeDevice
                        closeRemoteSocket()
                        _state.value = ConnectionState.Failed(
                            device = dev,
                            message = "Control channel dropped during text input: ${e.message ?: "socket closed"}",
                            protocolTried = protocol,
                        )
                    }
                    CommandResult.Error("Failed to send text to TV.", e)
                }
            }
        }

    override suspend fun ping(): Result<Long> = withContext(Dispatchers.IO) {
        if (!isSessionReady()) {
            return@withContext Result.failure(IllegalStateException("ATV v2 session not ready"))
        }
        val out = remoteOutput ?: return@withContext Result.failure(IllegalStateException("Disconnected"))
        writeMutex.withLock {
            try {
                val startNs = System.nanoTime()
                val pingId = pingCounter.getAndIncrement()
                ProtoWireCodec.writeDelimitedMessage(
                    out,
                    AndroidTvRemoteCodec.encodePingRequest(pingId),
                )
                val elapsed = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
                logger.d(TAG, "TX RemotePingRequest id=$pingId write=OK (${elapsed}ms)")
                Result.success(elapsed)
            } catch (e: Exception) {
                logger.w(TAG, "TX RemotePingRequest FAILED: ${e.message}")
                Result.failure(e)
            }
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        sessionGenCounter.incrementAndGet()
        closePairingSocket()
        closeRemoteSocket()
        _state.value = ConnectionState.Disconnected
    }

    private fun startReaderLoop(
        gen: Long,
        device: TvDevice,
        socket: SSLSocket,
        inp: InputStream,
        out: OutputStream,
    ) {
        readerJob?.cancel()
        readerJob = scope.launch {
            var consecutiveIdleTimeouts = 0
            try {
                while (isActive && currentSessionGen == gen && !socket.isClosed) {
                    val message = try {
                        val raw = ProtoWireCodec.readDelimitedMessage(inp)
                        consecutiveIdleTimeouts = 0
                        AndroidTvRemoteCodec.decode(raw)
                    } catch (_: SocketTimeoutException) {
                        consecutiveIdleTimeouts++
                        if (consecutiveIdleTimeouts >= MAX_IDLE_TIMEOUTS) {
                            throw SocketTimeoutException("TV stopped responding to keep-alive pings.")
                        }
                        val pingId = pingCounter.getAndIncrement()
                        writeMutex.withLock {
                            if (currentSessionGen == gen && remoteOutput === out && !socket.isClosed) {
                                ProtoWireCodec.writeDelimitedMessage(
                                    out,
                                    AndroidTvRemoteCodec.encodePingRequest(pingId),
                                )
                            }
                        }
                        logger.d(TAG, "Idle read timeout ($consecutiveIdleTimeouts/$MAX_IDLE_TIMEOUTS) -> TX heartbeat ping id=$pingId")
                        continue
                    }
                    when (message) {
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.PingRequest -> {
                            writeMutex.withLock {
                                if (currentSessionGen == gen && remoteOutput === out && !socket.isClosed) {
                                    ProtoWireCodec.writeDelimitedMessage(
                                        out,
                                        AndroidTvRemoteCodec.encodePingResponse(message.val1),
                                    )
                                }
                            }
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.SetActive -> {
                            logger.d(TAG, "RX RemoteSetActive gen=$gen active=${message.active}")
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.Start -> {
                            logger.d(TAG, "RX RemoteStart gen=$gen started=${message.started}")
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.ImeKeyInject -> {
                            val status = message.status
                            val hasField = (status?.counterField ?: 0) > 0
                            _imeState.value = _imeState.value.copy(
                                isActive = hasField || _imeState.value.isActive,
                                packageName = message.packageName ?: _imeState.value.packageName,
                                fieldLabel = status?.label ?: _imeState.value.fieldLabel,
                                currentText = status?.value ?: _imeState.value.currentText,
                                fieldCounter = status?.counterField ?: _imeState.value.fieldCounter,
                                selectionStart = status?.start ?: 0,
                                selectionEnd = status?.end ?: 0,
                                statusNote = if (hasField) "TV search active" else "Manual send ready",
                                fieldShowEventId = if (hasField) _imeState.value.fieldShowEventId + 1L else _imeState.value.fieldShowEventId,
                            )
                            logger.d(TAG, "RX RemoteImeKeyInject pkg=${message.packageName} fieldCounter=${status?.counterField} len=${status?.value?.length ?: 0}")
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.ImeShowRequest -> {
                            val status = message.status
                            val hasField = (status?.counterField ?: 0) > 0
                            _imeState.value = _imeState.value.copy(
                                isActive = true,
                                fieldLabel = status?.label ?: _imeState.value.fieldLabel,
                                currentText = status?.value ?: _imeState.value.currentText,
                                fieldCounter = status?.counterField ?: _imeState.value.fieldCounter,
                                selectionStart = status?.start ?: 0,
                                selectionEnd = status?.end ?: 0,
                                statusNote = if (hasField) "TV search active" else "Manual send ready",
                                fieldShowEventId = _imeState.value.fieldShowEventId + 1L,
                            )
                            logger.d(TAG, "RX RemoteImeShowRequest fieldCounter=${status?.counterField} label=${status?.label}")
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.ImeBatchEdit -> {
                            val lastEdit = message.edits.lastOrNull()?.imeObject
                            if (lastEdit != null) {
                                _imeState.value = _imeState.value.copy(
                                    imeCounter = message.imeCounter,
                                    fieldCounter = message.fieldCounter,
                                    currentText = lastEdit.value,
                                    selectionStart = lastEdit.start,
                                    selectionEnd = lastEdit.end,
                                )
                            }
                            logger.d(TAG, "RX RemoteImeBatchEdit imeCounter=${message.imeCounter} fieldCounter=${message.fieldCounter}")
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.RemoteError -> {
                            logger.w(TAG, "RX RemoteError gen=$gen value=${message.value}")
                            if (message.value && currentSessionGen == gen) {
                                _state.value = ConnectionState.Failed(
                                    device = device,
                                    message = "TV closed the session with a remote error.",
                                    protocolTried = protocol,
                                )
                                break
                            }
                        }
                        is AndroidTvRemoteCodec.ParsedRemoteMessage.Unknown -> {
                            logger.d(TAG, "RX unknown gen=$gen fields=${message.fieldNumbers}")
                        }
                        else -> Unit
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                // Only report disconnect if THIS generation is still the active session!
                if (currentSessionGen == gen && controlReady) {
                    logger.w(TAG, "Reader loop ended gen=$gen: ${e.javaClass.simpleName}: ${e.message}")
                    controlReady = false
                    _state.value = ConnectionState.Failed(
                        device = device,
                        message = "Disconnected from ${device.name}: ${e.message ?: "connection reset"}",
                        protocolTried = protocol,
                    )
                }
            } finally {
                if (currentSessionGen == gen && remoteSocket === socket) {
                    closeRemoteSocket()
                }
            }
        }
    }

    private fun closeRemoteSocket() {
        controlReady = false
        authenticated = false
        _imeState.value = ImeSessionState()
        readerJob?.cancel()
        readerJob = null
        runCatching { remoteOutput?.close() }
        runCatching { remoteSocket?.close() }
        remoteOutput = null
        remoteSocket = null
    }

    private fun closePairingSocket() {
        runCatching { pairingOutput?.close() }
        runCatching { pairingInput?.close() }
        runCatching { pairingSocket?.close() }
        pairingOutput = null
        pairingInput = null
        pairingSocket = null
        pairingServerCert = null
        pairingClientCert = null
        pairingDevice = null
    }

    @SuppressLint("CustomX509TrustManager")
    private fun buildSslContext(
        identity: ClientCertificateStore.ClientTlsIdentity,
        pinDeviceId: String?,
        captureServerCert: (X509Certificate) -> Unit,
    ): SSLContext {
        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setKeyEntry("client", identity.privateKey, CHAR_EMPTY, arrayOf(identity.certificate))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(keyStore, CHAR_EMPTY)
        }
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull()
                    ?: throw CertificateException("TV presented empty certificate chain.")
                captureServerCert(leaf)
                if (pinDeviceId != null && !certificateStore.matchesTrustedServerCert(pinDeviceId, leaf)) {
                    throw CertificateException("TV certificate changed; re-pairing required.")
                }
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    class PairingRequiredException(message: String) : Exception(message)

    companion object {
        private const val TAG = "ATVv2"
        private const val CONNECT_TIMEOUT_MS = 5000
        private const val HANDSHAKE_TIMEOUT_MS = 8000
        private const val SOCKET_SO_TIMEOUT_MS = 25_000
        private const val MAX_IDLE_TIMEOUTS = 3
        private val CHAR_EMPTY = CharArray(0)

        internal fun isHandshakeFailureAlert(sslEx: SSLException): Boolean {
            var cur: Throwable? = sslEx
            val visited = HashSet<Throwable>()
            while (cur != null && visited.add(cur)) {
                val msg = cur.message?.lowercase().orEmpty()
                if (msg.contains("handshake_failure")) return true
                cur = cur.cause
            }
            return false
        }

        /**
         * Returns `true` ONLY when the TV explicitly rejected the client certificate/trust.
         * Transient network/socket blips (`Connection reset by peer`, `Read error`,
         * `Connection closed by peer`, `SocketTimeoutException`, `Broken pipe`, `EOFException`)
         * return `false` so already-paired TVs silently auto-reconnect instead of forcing re-pairing.
         */
        internal fun isExplicitCertRejection(
            sslEx: SSLException,
            handshakeFailureRetried: Boolean = true,
        ): Boolean {
            var cur: Throwable? = sslEx
            val visited = HashSet<Throwable>()
            while (cur != null && visited.add(cur)) {
                val msg = cur.message?.lowercase().orEmpty()
                if (
                    msg.contains("certificate_unknown") ||
                    msg.contains("bad_certificate") ||
                    msg.contains("unknown_ca") ||
                    msg.contains("certificate_required") ||
                    msg.contains("access_denied") ||
                    msg.contains("certificate changed")
                ) {
                    return true
                }
                if (msg.contains("handshake_failure")) {
                    return handshakeFailureRetried
                }
                if (
                    cur is SocketTimeoutException ||
                    cur is EOFException ||
                    msg.contains("connection reset") ||
                    msg.contains("read error") ||
                    msg.contains("connection closed") ||
                    msg.contains("broken pipe") ||
                    msg.contains("unexpected end of stream") ||
                    msg.contains("software caused connection abort") ||
                    msg.contains("timed out") ||
                    msg.contains("timeout")
                ) {
                    return false
                }
                cur = cur.cause
            }
            return false
        }
    }
}
