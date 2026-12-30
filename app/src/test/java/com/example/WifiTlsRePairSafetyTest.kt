package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteConnection
import com.example.jaasremote.data.security.ClientCertificateStore
import com.example.jaasremote.data.security.X509CertGenerator
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.EOFException
import java.io.File
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WifiTlsRePairSafetyTest {

    private lateinit var appContext: Context
    private lateinit var tlsDir: File

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        tlsDir = File(appContext.noBackupFilesDir, "jaas_tls")
        if (tlsDir.exists()) {
            tlsDir.deleteRecursively()
        }
    }

    @Test
    fun `isExplicitCertRejection returns false for transient SSL and socket errors`() {
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Connection reset by peer")))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Read error: ssl=0x0: I/O error")))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Connection closed by peer")))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Broken pipe")))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Software caused connection abort")))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("SSL wrap", SocketTimeoutException("Read timed out"))))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Stream ended", EOFException("EOF"))))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException(null as String?)))
        assertFalse(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Unexpected TLS error")))
    }

    @Test
    fun `isExplicitCertRejection returns true only for explicit TLS cert rejections`() {
        assertTrue(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("SSLV3_ALERT_CERTIFICATE_UNKNOWN")))
        assertTrue(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("TLSV1_ALERT_BAD_CERTIFICATE")))
        assertTrue(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("TLSV1_ALERT_UNKNOWN_CA")))
        assertTrue(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("TLSV13_ALERT_CERTIFICATE_REQUIRED")))
        assertTrue(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("TLSV1_ALERT_ACCESS_DENIED")))
        assertTrue(AndroidTvRemoteConnection.isExplicitCertRejection(SSLException("Pinned server certificate changed")))
    }

    @Test
    fun `handshake_failure requires one retry before treating as explicit rejection`() {
        val handshakeFailure = SSLException("SSLV3_ALERT_HANDSHAKE_FAILURE")
        assertTrue(AndroidTvRemoteConnection.isHandshakeFailureAlert(handshakeFailure))
        assertFalse(
            AndroidTvRemoteConnection.isExplicitCertRejection(
                sslEx = handshakeFailure,
                handshakeFailureRetried = false,
            ),
        )
        assertTrue(
            AndroidTvRemoteConnection.isExplicitCertRejection(
                sslEx = handshakeFailure,
                handshakeFailureRetried = true,
            ),
        )
    }

    @Test
    fun `getOrCreateIdentity retries once and never overwrites existing files on persistent load failure`() {
        tlsDir.mkdirs()
        val certBytes = byteArrayOf(1, 2, 3, 4, 5)
        val keyBytes = byteArrayOf(6, 7, 8, 9, 10)
        val ivBytes = byteArrayOf(11, 12, 13, 14, 15)
        val certFile = File(tlsDir, "client_cert.der").apply { writeBytes(certBytes) }
        val keyFile = File(tlsDir, "client_key.enc").apply { writeBytes(keyBytes) }
        val ivFile = File(tlsDir, "client_key.iv").apply { writeBytes(ivBytes) }

        var attempts = 0
        val store = ClientCertificateStore(appContext).apply {
            retryDelayMs = 1L
            identityLoaderOverride = {
                attempts++
                throw RuntimeException("keystore transient failure #$attempts")
            }
        }

        try {
            store.getOrCreateIdentity()
            fail("Expected IllegalStateException preserving existing files")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message?.contains("existing files preserved") == true)
        }

        assertEquals(2, attempts)
        assertArrayEquals(certBytes, certFile.readBytes())
        assertArrayEquals(keyBytes, keyFile.readBytes())
        assertArrayEquals(ivBytes, ivFile.readBytes())
    }

    @Test
    fun `getOrCreateIdentity recovers on single retry after transient failure without touching files`() {
        tlsDir.mkdirs()
        val certBytes = byteArrayOf(21, 22, 23)
        val keyBytes = byteArrayOf(24, 25, 26)
        val ivBytes = byteArrayOf(27, 28, 29)
        val certFile = File(tlsDir, "client_cert.der").apply { writeBytes(certBytes) }
        val keyFile = File(tlsDir, "client_key.enc").apply { writeBytes(keyBytes) }
        val ivFile = File(tlsDir, "client_key.iv").apply { writeBytes(ivBytes) }

        val generated = X509CertGenerator.generateIdentity("JAAS Test", "JAAS Local")
        val recoveredIdentity = ClientCertificateStore.ClientTlsIdentity(
            privateKey = generated.keyPair.private,
            certificate = generated.certificate,
        )

        var attempts = 0
        val store = ClientCertificateStore(appContext).apply {
            retryDelayMs = 1L
            identityLoaderOverride = {
                attempts++
                if (attempts == 1) throw RuntimeException("transient keystore lock") else recoveredIdentity
            }
        }

        val result = store.getOrCreateIdentity()
        assertEquals(2, attempts)
        assertSame(recoveredIdentity, result)
        assertArrayEquals(certBytes, certFile.readBytes())
        assertArrayEquals(keyBytes, keyFile.readBytes())
        assertArrayEquals(ivBytes, ivFile.readBytes())
    }
}
