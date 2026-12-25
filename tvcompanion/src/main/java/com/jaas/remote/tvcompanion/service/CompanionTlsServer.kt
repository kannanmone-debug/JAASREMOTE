package com.jaas.remote.tvcompanion.service

import com.jaas.remote.tvcompanion.protocol.CompanionProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

/**
 * Encrypted local-only TLS server listening on TCP port 6490.
 * Accepts connections strictly from private LAN / link-local / loopback addresses.
 */
class CompanionTlsServer(
    private val privateKey: PrivateKey,
    private val certificate: X509Certificate,
    private val handler: CompanionRequestHandler,
    private val port: Int = CompanionProtocol.DEFAULT_PORT,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: SSLServerSocket? = null
    private var acceptJob: Job? = null

    val isRunning: Boolean get() = serverSocket?.isClosed == false

    fun start(): Result<Int> = runCatching {
        stop()
        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setKeyEntry("server", privateKey, CharArray(0), arrayOf(certificate))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(keyStore, CharArray(0))
        }
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, null, SecureRandom())
        }
        val ss = sslContext.serverSocketFactory.createServerSocket() as SSLServerSocket
        ss.reuseAddress = true
        ss.bind(InetSocketAddress(port), 16)
        serverSocket = ss

        acceptJob = scope.launch {
            while (isActive && !ss.isClosed) {
                val client = try {
                    ss.accept() as SSLSocket
                } catch (_: Exception) {
                    break
                }
                if (!CompanionProtocol.isLocalNetworkAddress(client.inetAddress)) {
                    runCatching { client.close() }
                    continue
                }
                launch { handleClient(client) }
            }
        }
        ss.localPort
    }

    private fun handleClient(socket: SSLSocket) {
        try {
            socket.soTimeout = CLIENT_TIMEOUT_MS
            socket.tcpNoDelay = true
            val input = DataInputStream(BufferedInputStream(socket.inputStream))
            val output = DataOutputStream(BufferedOutputStream(socket.outputStream))
            while (!socket.isClosed) {
                val requestJson = try {
                    CompanionProtocol.readFramedJson(input)
                } catch (_: Exception) {
                    break
                }
                val responseJson = runCatching {
                    handler.handleJson(requestJson)
                }.getOrElse {
                    """{"version":${CompanionProtocol.PROTOCOL_VERSION},"ok":false,"errorCode":"${CompanionProtocol.ERR_INTERNAL}","error":"Request processing error."}"""
                }
                CompanionProtocol.writeFramedJson(output, responseJson)
            }
        } catch (_: Exception) {
            // Client disconnected or handshake failed; close silently without logging sensitive data.
        } finally {
            runCatching { socket.close() }
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    companion object {
        private const val CLIENT_TIMEOUT_MS = 15_000
    }
}
