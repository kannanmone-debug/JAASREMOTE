package com.example.jaasremote.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.KeyFactory
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Securely persists the app's Android TV Remote v2 client TLS identity using
 * Android Keystore AES-256-GCM envelope encryption in noBackupFilesDir.
 * Private keys are never written in plaintext or logged.
 */
@Singleton
class ClientCertificateStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val certDir: File by lazy {
        File(context.noBackupFilesDir, "jaas_tls").apply { mkdirs() }
    }
    private val certFile: File by lazy { File(certDir, "client_cert.der") }
    private val keyCipherFile: File by lazy { File(certDir, "client_key.enc") }
    private val keyIvFile: File by lazy { File(certDir, "client_key.iv") }
    private val pinDir: File by lazy { File(certDir, "pins").apply { mkdirs() } }

    private val lock = Any()

    data class ClientTlsIdentity(
        val privateKey: PrivateKey,
        val certificate: X509Certificate,
    )

    fun getOrCreateIdentity(): ClientTlsIdentity = synchronized(lock) {
        loadExistingIdentity()?.let { return it }
        val generated = X509CertGenerator.generateIdentity(
            commonName = "JAAS Remote",
            organization = "JAAS Local",
        )
        persistIdentity(generated.keyPair.private, generated.certificate)
        ClientTlsIdentity(generated.keyPair.private, generated.certificate)
    }

    fun saveTrustedServerCert(deviceId: String, serverCert: X509Certificate) = synchronized(lock) {
        val fingerprint = sha256Hex(serverCert.encoded)
        pinFileFor(deviceId).writeText(fingerprint, Charsets.UTF_8)
    }

    fun getTrustedServerFingerprint(deviceId: String): String? = synchronized(lock) {
        val file = pinFileFor(deviceId)
        if (!file.exists()) return null
        return file.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
    }

    fun clearTrustedServerCert(deviceId: String) = synchronized(lock) {
        val file = pinFileFor(deviceId)
        if (file.exists()) file.delete()
    }

    fun matchesTrustedServerCert(deviceId: String, serverCert: X509Certificate): Boolean {
        val pinned = getTrustedServerFingerprint(deviceId) ?: return false
        return pinned.equals(sha256Hex(serverCert.encoded), ignoreCase = true)
    }

    private fun pinFileFor(deviceId: String): File {
        val safeName = sha256Hex(deviceId.toByteArray(Charsets.UTF_8)).take(24)
        return File(pinDir, "$safeName.pin")
    }

    private fun loadExistingIdentity(): ClientTlsIdentity? {
        if (!certFile.exists() || !keyCipherFile.exists() || !keyIvFile.exists()) return null
        return runCatching {
            val certBytes = certFile.readBytes()
            val cert = CertificateFactory.getInstance("X.509")
                .generateCertificate(certBytes.inputStream()) as X509Certificate
            val iv = keyIvFile.readBytes()
            val encryptedKey = keyCipherFile.readBytes()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
            val pkcs8 = cipher.doFinal(encryptedKey)
            val privateKey = KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(pkcs8))
            // Zero decrypted buffer quickly
            pkcs8.fill(0)
            ClientTlsIdentity(privateKey = privateKey, certificate = cert)
        }.getOrNull()
    }

    private fun persistIdentity(privateKey: PrivateKey, certificate: X509Certificate) {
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
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "jaas_remote_tls_master_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return buildString(digest.size * 2) {
                for (b in digest) {
                    append("%02x".format(b.toInt() and 0xFF))
                }
            }
        }
    }
}
