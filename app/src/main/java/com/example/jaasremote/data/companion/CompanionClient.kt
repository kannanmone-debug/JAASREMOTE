package com.example.jaasremote.data.companion

import android.annotation.SuppressLint
import android.os.Build
import android.util.Base64
import com.example.jaasremote.data.network.NetworkMonitor
import com.example.jaasremote.domain.diagnostics.RemoteLogger
import com.example.jaasremote.domain.model.CompanionCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Encrypted TLS client for JAAS Remote TV Companion API v1.
 * Pins the server certificate SHA-256 fingerprint captured during pairing.
 * Never logs auth tokens or pairing codes.
 */
@Singleton
class CompanionClient private constructor(
    private val networkMonitor: NetworkMonitor?,
    private val logger: RemoteLogger,
    @Suppress("UNUSED_PARAMETER") marker: Boolean,
) {
    @Inject
    constructor(
        networkMonitor: NetworkMonitor,
        logger: RemoteLogger,
    ) : this(networkMonitor, logger, true)

    constructor(logger: RemoteLogger) : this(null, logger, false)
    class UnauthorizedException(message: String) : Exception(message)
    class CertMismatchException(message: String) : CertificateException(message)

    data class StatusResult(
        val deviceId: String,
        val deviceName: String,
        val appCount: Int,
        val running: Boolean,
        val timestampMs: Long,
    )

    data class AppsResponse(
        val apps: List<CompanionProtocolCodec.RemoteTvAppRecord>,
        val refreshedAtMs: Long,
    )

    suspend fun pair(
        tvDeviceId: String,
        host: String,
        port: Int,
        pairingCode: String,
        clientId: String,
        clientName: String = Build.MODEL.orEmpty().ifBlank { "JAAS Remote Phone" },
    ): Result<CompanionCredential> = withContext(Dispatchers.IO) {
        var capturedFingerprint: String? = null
        runCatching {
            val req = CompanionProtocolCodec.buildRequestJson(CompanionProtocolCodec.OP_PAIR_REQUEST) {
                put("code", pairingCode.trim())
                put("clientId", clientId)
                put("clientName", clientName)
            }
            val resp = executeTlsRequest(
                host = host,
                port = port,
                pinnedFingerprintHex = null, // First-time pairing captures and pins the TV cert fingerprint
                onServerCertFingerprint = { capturedFingerprint = it },
                requestJson = req,
            )
            if (!resp.optBoolean("ok", false)) {
                throw IllegalStateException(resp.optString("error", "Pairing rejected."))
            }
            val data = resp.getJSONObject("data")
            val token = data.getString("authToken")
            val fingerprint = capturedFingerprint
                ?.takeIf { it.isNotBlank() }
                ?: data.optString("certFingerprint", "").takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("TV Companion certificate fingerprint unavailable.")
            logger.d(TAG, "Companion paired host=$host:$port device=${data.optString("deviceName")}")
            CompanionCredential(
                tvDeviceId = tvDeviceId,
                companionDeviceId = data.getString("deviceId"),
                deviceName = data.optString("deviceName", "Android TV"),
                host = host,
                port = port,
                authToken = token,
                certFingerprintHex = fingerprint,
                lastConnectedAtMs = System.currentTimeMillis(),
            )
        }
    }

    suspend fun getStatus(credential: CompanionCredential): Result<StatusResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = executeAuthenticated(credential, CompanionProtocolCodec.OP_GET_COMPANION_STATUS)
            val data = resp.getJSONObject("data")
            StatusResult(
                deviceId = data.optString("deviceId", credential.companionDeviceId),
                deviceName = data.optString("deviceName", credential.deviceName),
                appCount = data.optInt("appCount", 0),
                running = data.optBoolean("running", true),
                timestampMs = data.optLong("timestampMs", System.currentTimeMillis()),
            )
        }
    }

    suspend fun fetchApps(
        credential: CompanionCredential,
        forceRefresh: Boolean,
    ): Result<AppsResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val op = if (forceRefresh) CompanionProtocolCodec.OP_REFRESH_APP_LIST else CompanionProtocolCodec.OP_GET_INSTALLED_APPS
            val resp = executeAuthenticated(credential, op)
            val data = resp.getJSONObject("data")
            val apps = CompanionProtocolCodec.parseAppsList(data.optJSONArray("apps"))
            val refreshedAt = data.optLong("refreshedAtMs", System.currentTimeMillis())
            logger.d(TAG, "Fetched ${apps.size} apps from companion (forceRefresh=$forceRefresh)")
            AppsResponse(apps = apps, refreshedAtMs = refreshedAt)
        }
    }

    suspend fun fetchAppIconPng(
        credential: CompanionCredential,
        packageName: String,
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            if (!CompanionProtocolCodec.isValidPackageName(packageName)) {
                throw IllegalArgumentException("Invalid package name.")
            }
            val resp = executeAuthenticated(credential, CompanionProtocolCodec.OP_GET_APP_ICON) {
                put("packageName", packageName)
            }
            val data = resp.getJSONObject("data")
            val b64 = data.getString("iconBase64")
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            if (bytes.isEmpty() || bytes.size > CompanionProtocolCodec.MAX_ICON_BYTES) {
                throw IllegalStateException("Icon payload invalid or oversized.")
            }
            bytes
        }
    }

    suspend fun launchApp(
        credential: CompanionCredential,
        packageName: String,
        launchActivity: String? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!CompanionProtocolCodec.isValidPackageName(packageName)) {
                throw IllegalArgumentException("Invalid package name.")
            }
            val resp = executeAuthenticated(credential, CompanionProtocolCodec.OP_LAUNCH_APP) {
                put("packageName", packageName)
                if (!launchActivity.isNullOrBlank()) {
                    put("launchActivity", launchActivity)
                }
            }
            val data = resp.getJSONObject("data")
            if (!data.optBoolean("launched", false)) {
                throw IllegalStateException("TV did not confirm app launch.")
            }
            logger.d(TAG, "Companion launched $packageName")
            data.optString("activity", launchActivity.orEmpty())
        }
    }

    private fun executeAuthenticated(
        credential: CompanionCredential,
        op: String,
        extras: (JSONObject.() -> Unit)? = null,
    ): JSONObject {
        val req = CompanionProtocolCodec.buildRequestJson(op, credential.authToken, extras)
        val resp = executeTlsRequest(
            host = credential.host,
            port = credential.port,
            pinnedFingerprintHex = credential.certFingerprintHex.takeIf { it.isNotBlank() },
            onServerCertFingerprint = {},
            requestJson = req,
        )
        if (!resp.optBoolean("ok", false)) {
            val code = resp.optString("errorCode", "")
            val msg = resp.optString("error", "Companion request failed.")
            if (code == CompanionProtocolCodec.ERR_UNAUTHORIZED) {
                throw UnauthorizedException("Companion rejected saved token. Re-pair required.")
            }
            throw IllegalStateException(msg)
        }
        return resp
    }

    @SuppressLint("CustomX509TrustManager")
    private fun executeTlsRequest(
        host: String,
        port: Int,
        pinnedFingerprintHex: String?,
        onServerCertFingerprint: (String) -> Unit,
        requestJson: String,
    ): JSONObject {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull()
                    ?: throw CertificateException("TV Companion presented empty certificate.")
                val fp = CompanionProtocolCodec.sha256Hex(leaf.encoded)
                onServerCertFingerprint(fp)
                if (pinnedFingerprintHex != null && !fp.equals(pinnedFingerprintHex, ignoreCase = true)) {
                    throw CertMismatchException("TV Companion certificate changed; re-pair required.")
                }
            }
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
        val socket = sslContext.socketFactory.createSocket() as SSLSocket
        return socket.use { s ->
            s.tcpNoDelay = true
            networkMonitor?.bindSocketToWifi(s)
            s.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            if (!CompanionProtocolCodec.isLocalNetworkAddress(s.inetAddress)) {
                throw SecurityException("Companion connections are restricted to private local networks.")
            }
            s.soTimeout = READ_TIMEOUT_MS
            s.startHandshake()
            val out = DataOutputStream(BufferedOutputStream(s.outputStream))
            val inp = DataInputStream(BufferedInputStream(s.inputStream))
            CompanionProtocolCodec.writeFramedJson(out, requestJson)
            JSONObject(CompanionProtocolCodec.readFramedJson(inp))
        }
    }

    companion object {
        private const val TAG = "CompanionClient"
        private const val CONNECT_TIMEOUT_MS = 2_500
        private const val READ_TIMEOUT_MS = 8_000
    }
}
