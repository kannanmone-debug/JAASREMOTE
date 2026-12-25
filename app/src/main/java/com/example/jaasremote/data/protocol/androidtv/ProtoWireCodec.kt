package com.example.jaasremote.data.protocol.androidtv

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream

/**
 * Lightweight, zero-dependency Protobuf wire-format encoder/decoder
 * plus varint length-prefixed framing used by Android TV Remote Protocol v2 (6466/6467).
 */
object ProtoWireCodec {
    const val WIRE_VARINT = 0
    const val WIRE_FIXED64 = 1
    const val WIRE_LENGTH_DELIMITED = 2
    const val WIRE_FIXED32 = 5

    private const val MAX_MESSAGE_BYTES = 128 * 1024

    class Writer {
        private val out = ByteArrayOutputStream()

        fun writeVarintField(fieldNumber: Int, value: Long) {
            writeTag(fieldNumber, WIRE_VARINT)
            writeRawVarint(value)
        }

        fun writeVarintField(fieldNumber: Int, value: Int) {
            writeVarintField(fieldNumber, value.toLong())
        }

        fun writeBytesField(fieldNumber: Int, bytes: ByteArray) {
            writeTag(fieldNumber, WIRE_LENGTH_DELIMITED)
            writeRawVarint(bytes.size.toLong())
            out.write(bytes)
        }

        fun writeStringField(fieldNumber: Int, value: String) {
            writeBytesField(fieldNumber, value.toByteArray(Charsets.UTF_8))
        }

        fun writeMessageField(fieldNumber: Int, builder: Writer.() -> Unit) {
            val nested = Writer().apply(builder).toByteArray()
            writeBytesField(fieldNumber, nested)
        }

        fun toByteArray(): ByteArray = out.toByteArray()

        private fun writeTag(fieldNumber: Int, wireType: Int) {
            writeRawVarint(((fieldNumber shl 3) or wireType).toLong())
        }

        private fun writeRawVarint(initial: Long) {
            var v = initial
            while ((v and 0x7FL.inv()) != 0L) {
                out.write(((v and 0x7FL) or 0x80L).toInt())
                v = v ushr 7
            }
            out.write((v and 0x7FL).toInt())
        }
    }

    data class Field(
        val number: Int,
        val wireType: Int,
        val varint: Long = 0L,
        val bytes: ByteArray = ByteArray(0),
    )

    fun parseFields(data: ByteArray): List<Field> {
        val result = mutableListOf<Field>()
        var pos = 0
        while (pos < data.size) {
            val (tag, nextPos) = readVarint(data, pos)
            pos = nextPos
            val fieldNumber = (tag ushr 3).toInt()
            val wireType = (tag and 0x07L).toInt()
            when (wireType) {
                WIRE_VARINT -> {
                    val (v, p) = readVarint(data, pos)
                    pos = p
                    result.add(Field(fieldNumber, wireType, varint = v))
                }
                WIRE_LENGTH_DELIMITED -> {
                    val (len, p) = readVarint(data, pos)
                    val safeLen = len.toInt()
                    require(safeLen >= 0 && p + safeLen <= data.size) { "Truncated length-delimited field" }
                    val slice = data.copyOfRange(p, p + safeLen)
                    pos = p + safeLen
                    result.add(Field(fieldNumber, wireType, bytes = slice))
                }
                WIRE_FIXED64 -> {
                    require(pos + 8 <= data.size) { "Truncated fixed64 field" }
                    val slice = data.copyOfRange(pos, pos + 8)
                    pos += 8
                    result.add(Field(fieldNumber, wireType, bytes = slice))
                }
                WIRE_FIXED32 -> {
                    require(pos + 4 <= data.size) { "Truncated fixed32 field" }
                    val slice = data.copyOfRange(pos, pos + 4)
                    pos += 4
                    result.add(Field(fieldNumber, wireType, bytes = slice))
                }
                else -> throw IllegalArgumentException("Unsupported protobuf wire type: $wireType")
            }
        }
        return result
    }

    fun writeDelimitedMessage(output: OutputStream, payload: ByteArray) {
        val lenOut = ByteArrayOutputStream(5)
        var v = payload.size
        while ((v and 0x7F.inv()) != 0) {
            lenOut.write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        lenOut.write(v and 0x7F)
        output.write(lenOut.toByteArray())
        output.write(payload)
        output.flush()
    }

    fun readDelimitedMessage(input: InputStream): ByteArray {
        val length = readStreamVarint(input)
        require(length in 0..MAX_MESSAGE_BYTES) { "Invalid framed message length: $length" }
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(buf, offset, length - offset)
            if (read < 0) throw EOFException("Stream ended while reading Android TV message")
            offset += read
        }
        return buf
    }

    private fun readVarint(data: ByteArray, start: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < data.size && shift <= 63) {
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b.toLong() and 0x7FL) shl shift)
            if ((b and 0x80) == 0) {
                return result to pos
            }
            shift += 7
        }
        throw IllegalArgumentException("Malformed varint")
    }

    private fun readStreamVarint(input: InputStream): Int {
        var result = 0
        var shift = 0
        while (shift < 32) {
            val b = input.read()
            if (b < 0) throw EOFException("Stream closed before frame length")
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) return result
            shift += 7
        }
        throw IllegalArgumentException("Malformed stream varint length")
    }
}
