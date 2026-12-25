package com.example.jaasremote.data.companion

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.jaasremote.domain.model.CompanionCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores paired TV Companion tokens and pinned server cert fingerprints encrypted with
 * Android Keystore AES-256-GCM in noBackupFilesDir. Tokens are never stored in plaintext or logged.
 */
@Singleton
class CompanionCredentialStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dir: File by lazy {
        File(context.noBackupFilesDir, "jaas_companion_creds").apply { mkdirs() }
    }
    private val clientIdFile: File by lazy { File(dir, "phone_client_id.txt") }
    private val lock = Any()

    fun getOrCreateClientId(): String = synchronized(lock) {
        if (clientIdFile.exists()) {
            val existing = clientIdFile.readText(Charsets.UTF_8).trim()
            if (existing.isNotEmpty()) return existing
        }
        val created = "jaas_phone_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        clientIdFile.writeText(created, Charsets.UTF_8)
        created
    }

    fun saveCredential(credential: CompanionCredential) = synchronized(lock) {
        val json = JSONObject().apply {
            put("tvDeviceId", credential.tvDeviceId)
            put("companionDeviceId", credential.companionDeviceId)
            put("deviceName", credential.deviceName)
            put("host", credential.host)
            put("port", credential.port)
            put("authToken", credential.authToken)
            put("certFingerprintHex", credential.certFingerprintHex)
            put("lastConnectedAtMs", credential.lastConnectedAtMs)
        }.toString().toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val encrypted = cipher.doFinal(json)
        json.fill(0)

        ivFileFor(credential.tvDeviceId).writeBytes(cipher.iv)
        encFileFor(credential.tvDeviceId).writeBytes(encrypted)
    }

    fun loadCredential(tvDeviceId: String): CompanionCredential? = synchronized(lock) {
        val encFile = encFileFor(tvDeviceId)
        val ivFile = ivFileFor(tvDeviceId)
        if (!encFile.exists() || !ivFile.exists()) return null
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateMasterKey(),
                GCMParameterSpec(128, ivFile.readBytes()),
            )
            val plainBytes = cipher.doFinal(encFile.readBytes())
            val obj = JSONObject(plainBytes.toString(Charsets.UTF_8))
            plainBytes.fill(0)
            CompanionCredential(
                tvDeviceId = obj.getString("tvDeviceId"),
                companionDeviceId = obj.getString("companionDeviceId"),
                deviceName = obj.optString("deviceName", "Android TV"),
                host = obj.getString("host"),
                port = obj.optInt("port", CompanionProtocolCodec.DEFAULT_PORT),
                authToken = obj.getString("authToken"),
                certFingerprintHex = obj.getString("certFingerprintHex"),
                lastConnectedAtMs = obj.optLong("lastConnectedAtMs", 0L),
            )
        }.getOrNull()
    }

    fun updateLastConnected(tvDeviceId: String, timestampMs: Long) {
        val existing = loadCredential(tvDeviceId) ?: return
        saveCredential(existing.copy(lastConnectedAtMs = timestampMs))
    }

    fun deleteCredential(tvDeviceId: String) = synchronized(lock) {
        encFileFor(tvDeviceId).delete()
        ivFileFor(tvDeviceId).delete()
    }

    private fun encFileFor(tvDeviceId: String): File {
        val hash = CompanionProtocolCodec.sha256Hex(tvDeviceId.toByteArray(Charsets.UTF_8)).take(24)
        return File(dir, "$hash.enc")
    }

    private fun ivFileFor(tvDeviceId: String): File {
        val hash = CompanionProtocolCodec.sha256Hex(tvDeviceId.toByteArray(Charsets.UTF_8)).take(24)
        return File(dir, "$hash.iv")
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
        private const val KEY_ALIAS = "jaas_companion_cred_master_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
