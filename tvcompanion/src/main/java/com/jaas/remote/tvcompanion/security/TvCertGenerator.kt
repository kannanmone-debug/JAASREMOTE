package com.jaas.remote.tvcompanion.security

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

/**
 * Pure Kotlin DER-encoded X.509 v3 self-signed certificate builder for the local TV Companion TLS listener.
 */
object TvCertGenerator {

    private val OID_SHA256_WITH_RSA = intArrayOf(1, 2, 840, 113549, 1, 1, 11)
    private val OID_COMMON_NAME = intArrayOf(2, 5, 4, 3)
    private val OID_ORGANIZATION = intArrayOf(2, 5, 4, 10)
    private val OID_BASIC_CONSTRAINTS = intArrayOf(2, 5, 29, 19)
    private val OID_EXTENDED_KEY_USAGE = intArrayOf(2, 5, 29, 37)
    private val OID_SERVER_AUTH = intArrayOf(1, 3, 6, 1, 5, 5, 7, 3, 1)

    data class GeneratedIdentity(
        val keyPair: KeyPair,
        val certificate: X509Certificate,
    )

    fun generateIdentity(
        commonName: String = "JAAS TV Companion",
        organization: String = "JAAS Local",
        validityYears: Int = 10,
    ): GeneratedIdentity {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(2048)
        val keyPair = generator.generateKeyPair()

        val now = Date()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.time = now
        cal.add(Calendar.MINUTE, -5)
        val notBefore = cal.time
        cal.time = now
        cal.add(Calendar.YEAR, validityYears)
        val notAfter = cal.time

        val serialBytes = ByteArray(16)
        Random.nextBytes(serialBytes)
        serialBytes[0] = (serialBytes[0].toInt() and 0x7F).toByte()
        if (serialBytes[0] == 0.toByte()) serialBytes[0] = 0x01
        val serial = BigInteger(1, serialBytes)

        val nameDer = derName(commonName, organization)
        val sigAlgId = derAlgorithmIdentifier(OID_SHA256_WITH_RSA)

        val tbsContent = ByteArrayOutputStream().apply {
            write(derTagged(0xA0, derInteger(BigInteger.valueOf(2))))
            write(derInteger(serial))
            write(sigAlgId)
            write(nameDer)
            write(derSequence(derUtcOrGenTime(notBefore), derUtcOrGenTime(notAfter)))
            write(nameDer)
            write(keyPair.public.encoded)
            val basicConstraints = derExtension(OID_BASIC_CONSTRAINTS, false, derSequence())
            val extKeyUsage = derExtension(OID_EXTENDED_KEY_USAGE, false, derSequence(derOid(OID_SERVER_AUTH)))
            write(derTagged(0xA3, derSequence(basicConstraints, extKeyUsage)))
        }.toByteArray()

        val tbsCertificate = derSequence(tbsContent)
        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(keyPair.private)
        signer.update(tbsCertificate)
        val certDer = derSequence(tbsCertificate, sigAlgId, derBitString(signer.sign()))

        val certificate = CertificateFactory.getInstance("X.509")
            .generateCertificate(certDer.inputStream()) as X509Certificate
        return GeneratedIdentity(keyPair = keyPair, certificate = certificate)
    }

    private fun derName(cn: String, org: String): ByteArray = derSequence(
        derSet(derSequence(derOid(OID_ORGANIZATION), derUtf8String(org))),
        derSet(derSequence(derOid(OID_COMMON_NAME), derUtf8String(cn))),
    )

    private fun derExtension(oid: IntArray, critical: Boolean, value: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(derOid(oid))
        if (critical) out.write(byteArrayOf(0x01, 0x01, 0xFF.toByte()))
        out.write(derOctetString(value))
        return derSequence(out.toByteArray())
    }

    private fun derAlgorithmIdentifier(oid: IntArray): ByteArray =
        derSequence(derOid(oid), byteArrayOf(0x05, 0x00))

    private fun derUtcOrGenTime(date: Date): ByteArray {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = date }
        return if (cal.get(Calendar.YEAR) in 1950..2049) {
            val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTagged(0x17, fmt.format(date).toByteArray(Charsets.US_ASCII))
        } else {
            val fmt = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            derTagged(0x18, fmt.format(date).toByteArray(Charsets.US_ASCII))
        }
    }

    private fun derInteger(value: BigInteger): ByteArray = derTagged(0x02, value.toByteArray())

    private fun derBitString(bytes: ByteArray): ByteArray {
        val payload = ByteArray(bytes.size + 1)
        System.arraycopy(bytes, 0, payload, 1, bytes.size)
        return derTagged(0x03, payload)
    }

    private fun derOctetString(bytes: ByteArray): ByteArray = derTagged(0x04, bytes)

    private fun derUtf8String(value: String): ByteArray =
        derTagged(0x0C, value.toByteArray(Charsets.UTF_8))

    private fun derOid(oid: IntArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(oid[0] * 40 + oid[1])
        for (i in 2 until oid.size) {
            var v = oid[i]
            if (v == 0) {
                out.write(0)
            } else {
                val buf = ByteArray(5)
                var pos = 0
                while (v > 0) {
                    buf[pos++] = (v and 0x7F).toByte()
                    v = v ushr 7
                }
                for (j in pos - 1 downTo 0) {
                    val b = buf[j].toInt() and 0x7F
                    out.write(if (j > 0) b or 0x80 else b)
                }
            }
        }
        return derTagged(0x06, out.toByteArray())
    }

    private fun derSequence(vararg elements: ByteArray): ByteArray = derTagged(0x30, concat(*elements))
    private fun derSet(vararg elements: ByteArray): ByteArray = derTagged(0x31, concat(*elements))

    private fun derTagged(tag: Int, content: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        write(tag)
        val len = content.size
        when {
            len < 0x80 -> write(len)
            len <= 0xFF -> { write(0x81); write(len) }
            len <= 0xFFFF -> { write(0x82); write((len ushr 8) and 0xFF); write(len and 0xFF) }
            else -> { write(0x83); write((len ushr 16) and 0xFF); write((len ushr 8) and 0xFF); write(len and 0xFF) }
        }
        write(content)
    }.toByteArray()

    private fun concat(vararg arrays: ByteArray): ByteArray = ByteArrayOutputStream().apply {
        for (a in arrays) write(a)
    }.toByteArray()
}
