package com.example

import com.example.jaasremote.data.protocol.androidtv.AndroidTvPairingCodec
import com.example.jaasremote.data.protocol.androidtv.AndroidTvRemoteCodec
import com.example.jaasremote.data.protocol.androidtv.ProtoWireCodec
import com.example.jaasremote.data.protocol.milink.MiLinkPacketCodec
import com.example.jaasremote.data.security.X509CertGenerator
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.ui.screens.setup.SetupViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.interfaces.RSAPublicKey

class JaasProtocolUnitTest {

    @Test
    fun `milink key event encodes zeroed timestamps and roundtrips`() {
        val encoded = MiLinkPacketCodec.encodeKeyEvent(
            packetId = 42,
            keyCode = 23, // DPAD_CENTER / OK
            action = MiLinkPacketCodec.ACTION_DOWN,
            repeatCount = 0,
            metaState = 0,
        )
        val decoded = MiLinkPacketCodec.decodeFrame(encoded)
        assertNotNull(decoded)
        assertEquals(MiLinkPacketCodec.TYPE_COMMAND, decoded!!.type)
        assertEquals(MiLinkPacketCodec.CODE_SEND_KEY, decoded.code)
        assertEquals(42, decoded.getInt(MiLinkPacketCodec.TAG_PACKET_ID))
        assertEquals(23, decoded.getInt(MiLinkPacketCodec.TAG_KEY_CODE))
        assertEquals(0, decoded.getInt(MiLinkPacketCodec.TAG_ACTION))
        // Critical MiLink clock rule: downTime and eventTime MUST be 0L.
        assertEquals(0L, decoded.getLong(MiLinkPacketCodec.TAG_DOWN_TIME))
        assertEquals(0L, decoded.getLong(MiLinkPacketCodec.TAG_EVENT_TIME))
    }

    @Test
    fun `android tv remote codec encodes and decodes key inject and ping`() {
        val keyBytes = AndroidTvRemoteCodec.encodeKeyInject(RemoteCommand.VOLUME_UP, KeyAction.TAP)
        val fields = ProtoWireCodec.parseFields(keyBytes)
        assertEquals(10, fields.single().number)
        val inner = ProtoWireCodec.parseFields(fields.single().bytes)
        assertEquals(24L, inner.first { it.number == 1 }.varint)
        assertEquals(AndroidTvRemoteCodec.DIRECTION_SHORT.toLong(), inner.first { it.number == 2 }.varint)

        val pingBytes = AndroidTvRemoteCodec.encodePingRequest(777)
        val parsedPing = AndroidTvRemoteCodec.decode(pingBytes)
        assertTrue(parsedPing is AndroidTvRemoteCodec.ParsedRemoteMessage.PingRequest)
        assertEquals(777, (parsedPing as AndroidTvRemoteCodec.ParsedRemoteMessage.PingRequest).val1)
    }

    @Test
    fun `varint delimited framing roundtrips cleanly`() {
        val payload = AndroidTvPairingCodec.encodePairingRequest("atvremote", "JAAS Remote")
        val baos = ByteArrayOutputStream()
        ProtoWireCodec.writeDelimitedMessage(baos, payload)
        val read = ProtoWireCodec.readDelimitedMessage(ByteArrayInputStream(baos.toByteArray()))
        assertTrue(payload.contentEquals(read))
    }

    @Test
    fun `x509 self signed generator produces valid RSA 2048 certificate`() {
        val identity = X509CertGenerator.generateIdentity("JAAS Remote", "JAAS Local")
        identity.certificate.verify(identity.keyPair.public)
        val pub = identity.certificate.publicKey as RSAPublicKey
        assertEquals(2048, pub.modulus.bitLength())
        assertTrue(identity.certificate.subjectX500Principal.name.contains("JAAS Remote"))
    }

    @Test
    fun `pairing secret validator accepts matching hash and rejects wrong code`() {
        val clientId = X509CertGenerator.generateIdentity("Client", "JAAS")
        val serverId = X509CertGenerator.generateIdentity("Server", "TV")
        val cKey = clientId.certificate.publicKey as RSAPublicKey
        val sKey = serverId.certificate.publicKey as RSAPublicKey

        val suffix = byteArrayOf(0x3A.toByte(), 0x7C.toByte())
        val expected = MessageDigest.getInstance("SHA-256").apply {
            val cm = cKey.modulus.toByteArray().let { if (it.size > 1 && it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
            val ce = cKey.publicExponent.toByteArray().let { if (it.size > 1 && it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
            val sm = sKey.modulus.toByteArray().let { if (it.size > 1 && it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
            val se = sKey.publicExponent.toByteArray().let { if (it.size > 1 && it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
            update(cm)
            update(ce)
            update(sm)
            update(se)
            update(suffix)
        }.digest()

        val validCode = "%02X%02X%02X".format(
            expected[0].toInt() and 0xFF,
            suffix[0].toInt() and 0xFF,
            suffix[1].toInt() and 0xFF,
        )
        val ok = AndroidTvPairingCodec.computeAndVerifySecret(validCode, cKey, sKey)
        assertTrue(ok.isSuccess)
        assertTrue(expected.contentEquals(ok.getOrThrow()))

        val wrongFirstByte = ((expected[0].toInt() xor 0xFF) and 0xFF)
        val badCode = "%02X%02X%02X".format(wrongFirstByte, suffix[0].toInt() and 0xFF, suffix[1].toInt() and 0xFF)
        assertTrue(AndroidTvPairingCodec.computeAndVerifySecret(badCode, cKey, sKey).isFailure)
    }

    @Test
    fun `exponential backoff caps at 30 seconds`() {
        assertEquals(1_000L, TvConnectionManager.computeBackoffMs(1))
        assertEquals(2_000L, TvConnectionManager.computeBackoffMs(2))
        assertEquals(4_000L, TvConnectionManager.computeBackoffMs(3))
        assertEquals(8_000L, TvConnectionManager.computeBackoffMs(4))
        assertEquals(16_000L, TvConnectionManager.computeBackoffMs(5))
        assertEquals(30_000L, TvConnectionManager.computeBackoffMs(6))
        assertEquals(30_000L, TvConnectionManager.computeBackoffMs(10))
    }

    @Test
    fun `ipv4 validation accepts local addresses and rejects invalid strings`() {
        assertTrue(SetupViewModel.isValidIpv4("192.168.1.50"))
        assertTrue(SetupViewModel.isValidIpv4("10.0.0.12"))
        assertFalse(SetupViewModel.isValidIpv4("192.168.1.999"))
        assertFalse(SetupViewModel.isValidIpv4("192.168.1"))
        assertFalse(SetupViewModel.isValidIpv4("mib box"))
    }
}
