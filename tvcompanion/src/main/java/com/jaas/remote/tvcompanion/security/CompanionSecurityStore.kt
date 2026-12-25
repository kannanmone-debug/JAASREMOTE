package com.jaas.remote.tvcompanion.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.jaas.remote.tvcompanion.protocol.CompanionProtocol
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyFactory
import java.security.KeyStore
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class PairedClientRecord(
    val clientId: String,
    val clientName: String,
    val tokenHashHex: String,
    val pairedAtMs: Long,
)

data class PairingCodeState(
    val code: String,
    val expiresAtMs: Long,
    val failedAttempts: Int = 0,
    val isLocked: Boolean = false,
)

/**
 * Pure, testable pairing-code and token verifier shared by Android storage and unit tests.
 * Never logs raw pairing codes or Bearer tokens.
 */
class PairingAuthManager(
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val random: SecureRandom = SecureRandom(),
) {
    private val lock = Any()
    private var currentCode: PairingCodeState = generateNewCodeLocked()
    private val pairedClients = LinkedHashMap<String, PairedClientRecord>()

    fun loadInitialClients(records: List<PairedClientRecord>) = synchronized(lock) {
        pairedClients.clear()
        records.forEach { pairedClients[it.clientId] = it }
    }

    fun getPairedClients(): List<PairedClientRecord> = synchronized(lock) {
        pairedClients.values.toList()
    }

    fun getActivePairingCode(): PairingCodeState = synchronized(lock) {
        if (nowMs() >= currentCode.expiresAtMs) {
            currentCode = generateNewCodeLocked()
        }
        currentCode
    }

    fun regeneratePairingCode(): PairingCodeState = synchronized(lock) {
        currentCode = generateNewCodeLocked()
        currentCode
    }

    /**
     * Validates a 6-digit pairing code in constant time with 5-attempt lockout protection.
     * On success, generates a 32-byte cryptographically random token and returns it ONCE,
     * while retaining only its SHA-256 hash.
     */
    fun verifyAndPair(
        submittedCode: String,
        clientId: String,
        clientName: String,
    ): Result<Pair<String, List<PairedClientRecord>>> = synchronized(lock) {
        if (nowMs() >= currentCode.expiresAtMs) {
            currentCode = generateNewCodeLocked()
            return Result.failure(IllegalStateException(CompanionProtocol.ERR_PAIRING_INVALID))
        }
        if (currentCode.isLocked) {
            return Result.failure(IllegalStateException(CompanionProtocol.ERR_PAIRING_LOCKED))
        }
        val cleanCode = submittedCode.trim()
        val match = CompanionProtocol.isValidPairingCode(cleanCode) &&
            CompanionProtocol.constantTimeEquals(cleanCode, currentCode.code)

        if (!match) {
            val attempts = currentCode.failedAttempts + 1
            currentCode = currentCode.copy(
                failedAttempts = attempts,
                isLocked = attempts >= MAX_FAILED_ATTEMPTS,
            )
            return Result.failure(
                IllegalStateException(
                    if (currentCode.isLocked) CompanionProtocol.ERR_PAIRING_LOCKED
                    else CompanionProtocol.ERR_PAIRING_INVALID,
                ),
            )
        }

        val tokenBytes = ByteArray(32).also { random.nextBytes(it) }
        val rawToken = Base64.encodeToString(tokenBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        tokenBytes.fill(0)
        val tokenHash = CompanionProtocol.sha256Hex(rawToken.toByteArray(Charsets.UTF_8))
        val safeClientId = clientId.trim().take(80).ifBlank { UUID.randomUUID().toString() }
        val safeClientName = clientName.trim().take(64).ifBlank { "JAAS Remote Phone" }

        pairedClients[safeClientId] = PairedClientRecord(
            clientId = safeClientId,
            clientName = safeClientName,
            tokenHashHex = tokenHash,
            pairedAtMs = nowMs(),
        )
        // Rotate code immediately after successful pairing so it cannot be reused
        currentCode = generateNewCodeLocked()
        return Result.success(rawToken to pairedClients.values.toList())
    }

    fun isAuthorizedToken(rawToken: String?): Boolean = synchronized(lock) {
        if (rawToken.isNullOrBlank() || rawToken.length > 256) return false
        val candidateHash = CompanionProtocol.sha256Hex(rawToken.toByteArray(Charsets.UTF_8))
        var authorized = false
        for (client in pairedClients.values) {
            if (CompanionProtocol.constantTimeEquals(candidateHash, client.tokenHashHex)) {
                authorized = true
            }
        }
        authorized
    }

    fun unpairAll(): List<PairedClientRecord> = synchronized(lock) {
        pairedClients.clear()
        emptyList()
    }

    private fun generateNewCodeLocked(): PairingCodeState {
        val number = random.nextInt(1_000_000)
        return PairingCodeState(
            code = "%06d".format(number),
            expiresAtMs = nowMs() + CODE_TTL_MS,
            failedAttempts = 0,
            isLocked = false,
        )
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        const val CODE_TTL_MS = 5 * 60_000L
    }
}

/**
 * Android Keystore AES-256-GCM envelope storage for the TV Companion's TLS identity,
 * stable device ID, and SHA-256 hashes of paired client tokens.
 */
class CompanionSecurityStore(private val context: Context) {

    data class TlsIdentity(
        val privateKey: PrivateKey,
        val certificate: X509Certificate,
        val fingerprintHex: String,
    )

    private val dir: File by lazy {
        File(context.noBackupFilesDir, "companion_sec").apply { mkdirs() }
    }
    private val certFile: File by lazy { File(dir, "server_cert.der") }
    private val keyCipherFile: File by lazy { File(dir, "server_key.enc") }
    private val keyIvFile: File by lazy { File(dir, "server_key.iv") }
    private val clientsFile: File by lazy { File(dir, "paired_clients.json") }
    private val deviceIdFile: File by lazy { File(dir, "device_id.txt") }

    val authManager = PairingAuthManager().also { manager ->
        manager.loadInitialClients(readPairedClients())
    }

    fun getDeviceId(): String {
        if (deviceIdFile.exists()) {
            val existing = deviceIdFile.readText(Charsets.UTF_8).trim()
            if (existing.isNotEmpty()) return existing
        }
        val generated = "jaas_tv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        deviceIdFile.writeText(generated, Charsets.UTF_8)
        return generated
    }

    fun getDeviceName(): String {
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.contains("MIBOX4", ignoreCase = true) -> "Xiaomi Mi Box 4K"
            model.isNotBlank() -> model
            else -> "Android TV"
        }
    }

    fun getOrCreateTlsIdentity(): TlsIdentity {
        loadTlsIdentity()?.let { return it }
        val generated = TvCertGenerator.generateIdentity(commonName = getDeviceName())
        persistTlsIdentity(generated.keyPair.private, generated.certificate)
        return TlsIdentity(
            privateKey = generated.keyPair.private,
            certificate = generated.certificate,
            fingerprintHex = CompanionProtocol.sha256Hex(generated.certificate.encoded),
        )
    }

    fun persistPairedClients(records: List<PairedClientRecord>) {
        val arr = JSONArray()
        for (r in records) {
            arr.put(
                JSONObject().apply {
                    put("clientId", r.clientId)
                    put("clientName", r.clientName)
                    put("tokenHashHex", r.tokenHashHex)
                    put("pairedAtMs", r.pairedAtMs)
                },
            )
        }
        clientsFile.writeText(arr.toString(), Charsets.UTF_8)
    }

    private fun readPairedClients(): List<PairedClientRecord> {
        if (!clientsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(clientsFile.readText(Charsets.UTF_8))
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        PairedClientRecord(
                            clientId = obj.getString("clientId"),
                            clientName = obj.optString("clientName", "JAAS Remote Phone"),
                            tokenHashHex = obj.getString("tokenHashHex"),
                            pairedAtMs = obj.optLong("pairedAtMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun loadTlsIdentity(): TlsIdentity? {
        if (!certFile.exists() || !keyCipherFile.exists() || !keyIvFile.exists()) return null
        return runCatching {
            val certBytes = certFile.readBytes()
            val cert = CertificateFactory.getInstance("X.509")
                .generateCertificate(certBytes.inputStream()) as X509Certificate
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateMasterKey(),
                GCMParameterSpec(128, keyIvFile.readBytes()),
            )
            val pkcs8 = cipher.doFinal(keyCipherFile.readBytes())
            val privateKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(pkcs8))
            pkcs8.fill(0)
            TlsIdentity(
                privateKey = privateKey,
                certificate = cert,
                fingerprintHex = CompanionProtocol.sha256Hex(cert.encoded),
            )
        }.getOrNull()
    }

    private fun persistTlsIdentity(privateKey: PrivateKey, certificate: X509Certificate) {
        val pkcs8 = privateKey.encoded
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val encrypted = cipher.doFinal(pkcs8)
        pkcs8.fill(0)
        keyIvFile.writeBytes(cipher.iv)
        keyCipherFile.writeBytes(encrypted)
        certFile.writeBytes(certificate.encoded)
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "jaas_tv_companion_master_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
