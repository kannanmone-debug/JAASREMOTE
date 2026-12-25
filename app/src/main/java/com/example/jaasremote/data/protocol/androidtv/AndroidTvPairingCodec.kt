package com.example.jaasremote.data.protocol.androidtv

import java.math.BigInteger
import java.security.MessageDigest
import java.security.interfaces.RSAPublicKey

/**
 * Android TV Remote Protocol v2 pairingmessage.proto encoder/decoder (TCP port 6467).
 *
 * Top-level PairingMessage field numbers:
 *  - 1: protocol_version (int32 = 2)
 *  - 2: status (enum: 200 = STATUS_OK)
 *  - 10: pairing_request (service_name = 1, client_name = 2)
 *  - 11: pairing_request_ack
 *  - 20: pairing_option (input_encodings = 1, output_encodings = 2, preferred_role = 3)
 *  - 30: pairing_configuration (encoding = 1, client_role = 2)
 *  - 31: pairing_configuration_ack
 *  - 40: pairing_secret (secret = 1 bytes)
 *  - 41: pairing_secret_ack
 */
object AndroidTvPairingCodec {

    const val PROTOCOL_VERSION = 2
    const val STATUS_OK = 200
    const val ENCODING_TYPE_HEXADECIMAL = 3
    const val ROLE_TYPE_INPUT = 1
    const val ROLE_TYPE_OUTPUT = 2
    const val HEX_SYMBOL_LENGTH = 6

    sealed class ParsedPairingMessage(val status: Int) {
        class RequestAck(status: Int) : ParsedPairingMessage(status)
        class Options(status: Int) : ParsedPairingMessage(status)
        class ConfigurationAck(status: Int) : ParsedPairingMessage(status)
        class SecretAck(status: Int) : ParsedPairingMessage(status)
        class Unknown(status: Int) : ParsedPairingMessage(status)
    }

    fun encodePairingRequest(
        serviceName: String = "atvremote",
        clientName: String = "JAAS Remote",
    ): ByteArray = ProtoWireCodec.Writer().apply {
        writeVarintField(1, PROTOCOL_VERSION)
        writeVarintField(2, STATUS_OK)
        writeMessageField(10) {
            writeStringField(1, serviceName)
            writeStringField(2, clientName)
        }
    }.toByteArray()

    fun encodePairingOptions(): ByteArray = ProtoWireCodec.Writer().apply {
        writeVarintField(1, PROTOCOL_VERSION)
        writeVarintField(2, STATUS_OK)
        writeMessageField(20) {
            // input_encodings: HEX, 6 symbols
            writeMessageField(1) {
                writeVarintField(1, ENCODING_TYPE_HEXADECIMAL)
                writeVarintField(2, HEX_SYMBOL_LENGTH)
            }
            writeVarintField(3, ROLE_TYPE_INPUT)
        }
    }.toByteArray()

    fun encodePairingConfiguration(): ByteArray = ProtoWireCodec.Writer().apply {
        writeVarintField(1, PROTOCOL_VERSION)
        writeVarintField(2, STATUS_OK)
        writeMessageField(30) {
            writeMessageField(1) {
                writeVarintField(1, ENCODING_TYPE_HEXADECIMAL)
                writeVarintField(2, HEX_SYMBOL_LENGTH)
            }
            writeVarintField(2, ROLE_TYPE_INPUT)
        }
    }.toByteArray()

    fun encodePairingSecret(secretBytes: ByteArray): ByteArray = ProtoWireCodec.Writer().apply {
        writeVarintField(1, PROTOCOL_VERSION)
        writeVarintField(2, STATUS_OK)
        writeMessageField(40) {
            writeBytesField(1, secretBytes)
        }
    }.toByteArray()

    fun decode(bytes: ByteArray): ParsedPairingMessage {
        val fields = ProtoWireCodec.parseFields(bytes)
        val status = fields.firstOrNull { it.number == 2 }?.varint?.toInt() ?: -1
        return when {
            fields.any { it.number == 11 } -> ParsedPairingMessage.RequestAck(status)
            fields.any { it.number == 20 } -> ParsedPairingMessage.Options(status)
            fields.any { it.number == 31 } -> ParsedPairingMessage.ConfigurationAck(status)
            fields.any { it.number == 41 } -> ParsedPairingMessage.SecretAck(status)
            else -> ParsedPairingMessage.Unknown(status)
        }
    }

    /**
     * Computes the Android TV Remote v2 SHA-256 pairing challenge secret:
     * SHA-256(clientModulus, clientExponent, serverModulus, serverExponent, code[2..5])
     *
     * Validates that hash[0] matches code[0..1] locally so typos are caught immediately.
     */
    fun computeAndVerifySecret(
        hexCode: String,
        clientPublicKey: RSAPublicKey,
        serverPublicKey: RSAPublicKey,
    ): Result<ByteArray> {
        val clean = hexCode.trim().uppercase()
        if (!clean.matches(Regex("^[0-9A-F]{6}$"))) {
            return Result.failure(IllegalArgumentException("Pairing code must be exactly 6 hex characters."))
        }
        val codeBytes = hexToBytes(clean)
        val digest = MessageDigest.getInstance("SHA-256").apply {
            update(clientPublicKey.modulus.toUnsignedBytes())
            update(clientPublicKey.publicExponent.toUnsignedBytes())
            update(serverPublicKey.modulus.toUnsignedBytes())
            update(serverPublicKey.publicExponent.toUnsignedBytes())
            update(codeBytes, 1, 2)
        }.digest()

        if (digest[0] != codeBytes[0]) {
            return Result.failure(IllegalArgumentException("Pairing code does not match the TV screen."))
        }
        return Result.success(digest)
    }

    fun isValidHexCode(input: String): Boolean =
        input.trim().matches(Regex("^[0-9a-fA-F]{6}$"))

    private fun BigInteger.toUnsignedBytes(): ByteArray {
        val raw = toByteArray()
        return if (raw.size > 1 && raw[0] == 0.toByte()) {
            raw.copyOfRange(1, raw.size)
        } else {
            raw
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = hex[i * 2].digitToInt(16)
            val lo = hex[i * 2 + 1].digitToInt(16)
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
