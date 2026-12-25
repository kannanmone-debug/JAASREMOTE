package com.example.jaasremote.data.security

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
 * Pure Kotlin DER-encoded X.509 v3 self-signed certificate builder (RSA-2048 + SHA256withRSA).
 * Zero external crypto library dependencies and works identically on Android API 24–37 and JVM tests.
 */
object X509CertGenerator {

    private val OID_RSA_ENCRYPTION = intArrayOf(1, 2, 840, 113549, 1, 1, 1)
    private val OID_SHA256_WITH_RSA = intArrayOf(1, 2, 840, 113549, 1, 1, 11)
    private val OID_COMMON_NAME = intArrayOf(2, 5, 4, 3)
    private val OID_ORGANIZATION = intArrayOf(2, 5, 4, 10)
    private val OID_BASIC_CONSTRAINTS = intArrayOf(2, 5, 29, 19)
    private val OID_EXTENDED_KEY_USAGE = intArrayOf(2, 5, 29, 37)
    private val OID_CLIENT_AUTH = intArrayOf(1, 3, 6, 1, 5, 5, 7, 3, 2)

    data class GeneratedIdentity(
        val keyPair: KeyPair,
        val certificate: X509Certificate,
    )

    fun generateIdentity(
        commonName: String = "JAAS Remote",
        organization: String = "JAAS",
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
            // version [0] EXPLICIT INTEGER v3 (2)
            write(derTagged(0xA0, derInteger(BigInteger.valueOf(2))))
            // serialNumber
            write(derInteger(serial))
            // signature AlgorithmIdentifier
            write(sigAlgId)
            // issuer
            write(nameDer)
            // validity
            write(derSequence(derUtcOrGenTime(notBefore), derUtcOrGenTime(notAfter)))
            // subject
            write(nameDer)
            // subjectPublicKeyInfo (already DER-encoded by JDK)
            write(keyPair.public.encoded)
            // extensions [3] EXPLICIT SEQUENCE
            val basicConstraints = derExtension(
                oid = OID_BASIC_CONSTRAINTS,
                critical = false,
                value = derSequence(),
            )
            val extKeyUsage = derExtension(
                oid = OID_EXTENDED_KEY_USAGE,
                critical = false,
                value = derSequence(derOid(OID_CLIENT_AUTH)),
            )
            write(derTagged(0xA3, derSequence(basicConstraints, extKeyUsage)))
        }.toByteArray()

        val tbsCertificate = derSequence(tbsContent)

        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(keyPair.private)
        signer.update(tbsCertificate)
        val signatureBytes = signer.sign()

        val certDer = derSequence(
            tbsCertificate,
            sigAlgId,
            derBitString(signatureBytes),
        )

        val certFactory = CertificateFactory.getInstance("X.509")
        val certificate = certFactory.generateCertificate(certDer.inputStream()) as X509Certificate
        return GeneratedIdentity(keyPair = keyPair, certificate = certificate)
    }

    private fun derName(cn: String, org: String): ByteArray {
        val orgAttr = derSet(derSequence(derOid(OID_ORGANIZATION), derUtf8String(org)))
        val cnAttr = derSet(derSequence(derOid(OID_COMMON_NAME), derUtf8String(cn)))
        return derSequence(orgAttr, cnAttr)
    }

    private fun derExtension(oid: IntArray, critical: Boolean, value: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(derOid(oid))
        if (critical) {
            out.write(byteArrayOf(0x01, 0x01, 0xFF.toByte()))
        }
        out.write(derOctetString(value))
        return derSequence(out.toByteArray())
    }

    private fun derAlgorithmIdentifier(oid: IntArray): ByteArray =
        derSequence(derOid(oid), byteArrayOf(0x05, 0x00)) // OID + ASN.1 NULL

    private fun derUtcOrGenTime(date: Date): ByteArray {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.time = date
        val year = cal.get(Calendar.YEAR)
        return if (year in 1950..2049) {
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
        payload[0] = 0 // zero unused bits
        System.arraycopy(bytes, 0, payload, 1, bytes.size)
        return derTagged(0x03, payload)
    }

    private fun derOctetString(bytes: ByteArray): ByteArray = derTagged(0x04, bytes)

    private fun derUtf8String(value: String): ByteArray =
        derTagged(0x0C, value.toByteArray(Charsets.UTF_8))

    private fun derOid(oid: IntArray): ByteArray {
        require(oid.size >= 2)
        val out = ByteArrayOutputStream()
        out.write(oid[0] * 40 + oid[1])
        for (i in 2 until oid.size) {
            encodeBase128(out, oid[i])
        }
        return derTagged(0x06, out.toByteArray())
    }

    private fun encodeBase128(out: ByteArrayOutputStream, value: Int) {
        if (value == 0) {
            out.write(0)
            return
        }
        val buf = ByteArray(5)
        var pos = 0
        var v = value
        while (v > 0) {
            buf[pos++] = (v and 0x7F).toByte()
            v = v ushr 7
        }
        for (i in pos - 1 downTo 0) {
            val b = buf[i].toInt() and 0x7F
            out.write(if (i > 0) b or 0x80 else b)
        }
    }

    private fun derSequence(vararg elements: ByteArray): ByteArray =
        derTagged(0x30, concat(*elements))

    private fun derSet(vararg elements: ByteArray): ByteArray =
        derTagged(0x31, concat(*elements))

    private fun derTagged(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        writeLength(out, content.size)
        out.write(content)
        return out.toByteArray()
    }

    private fun writeLength(out: ByteArrayOutputStream, length: Int) {
        when {
            length < 0x80 -> out.write(length)
            length <= 0xFF -> {
                out.write(0x81)
                out.write(length)
            }
            length <= 0xFFFF -> {
                out.write(0x82)
                out.write((length ushr 8) and 0xFF)
                out.write(length and 0xFF)
            }
            else -> {
                out.write(0x83)
                out.write((length ushr 16) and 0xFF)
                out.write((length ushr 8) and 0xFF)
                out.write(length and 0xFF)
            }
        }
    }

    private fun concat(vararg arrays: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        for (a in arrays) out.write(a)
        return out.toByteArray()
    }

    @Suppress("unused")
    private val unusedOidRef = OID_RSA_ENCRYPTION
}
