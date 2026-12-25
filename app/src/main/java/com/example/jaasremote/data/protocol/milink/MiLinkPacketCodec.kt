package com.example.jaasremote.data.protocol.milink

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Xiaomi MiLink (com.mitv.milinkservice) TCP port 6091 binary TLV frame codec.
 *
 * Frame layout:
 *  - Header: [type: 1 byte] [code: 1 byte] [payloadLength: 2 bytes BE]
 *  - Payload: sequence of TLV entries [tag: 1 byte] [length: 2 bytes BE] [value: N bytes]
 *
 * Important:
 *  - `downTime` and `eventTime` MUST remain 0L so the TV stamps events using its own
 *    input clock rather than stalling waiting for a future client uptime.
 *  - Server replies with response frames (type = 4, code = 2) echoing packet id for ACK/RTT.
 */
object MiLinkPacketCodec {

    const val TYPE_COMMAND: Byte = 0x04
    const val CODE_SEND_KEY: Byte = 0x01
    const val CODE_ACK: Byte = 0x02
    const val CODE_HEARTBEAT: Byte = 0x03

    const val TAG_PACKET_ID: Byte = 0x01
    const val TAG_ACTION: Byte = 0x02
    const val TAG_KEY_CODE: Byte = 0x03
    const val TAG_REPEAT_COUNT: Byte = 0x04
    const val TAG_META_STATE: Byte = 0x05
    const val TAG_DOWN_TIME: Byte = 0x06
    const val TAG_EVENT_TIME: Byte = 0x07
    const val TAG_FLAGS: Byte = 0x08
    const val TAG_STATUS: Byte = 0x09

    const val ACTION_DOWN = 0
    const val ACTION_UP = 1
    const val FLAG_LONG_PRESS = 0x80

    private const val MAX_FRAME_SIZE = 16 * 1024

    data class MiLinkFrame(
        val type: Byte,
        val code: Byte,
        val tlvs: Map<Byte, ByteArray>,
    ) {
        fun getInt(tag: Byte): Int? {
            val bytes = tlvs[tag] ?: return null
            if (bytes.size != 4) return null
            return ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN).int
        }

        fun getLong(tag: Byte): Long? {
            val bytes = tlvs[tag] ?: return null
            if (bytes.size != 8) return null
            return ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN).long
        }
    }

    fun encodeKeyEvent(
        packetId: Int,
        keyCode: Int,
        action: Int,
        repeatCount: Int = 0,
        metaState: Int = 0,
        flags: Int = 0,
    ): ByteArray {
        val payload = ByteArrayOutputStream().apply {
            writeTlvInt(TAG_PACKET_ID, packetId)
            writeTlvInt(TAG_ACTION, action)
            writeTlvInt(TAG_KEY_CODE, keyCode)
            writeTlvInt(TAG_REPEAT_COUNT, repeatCount)
            writeTlvInt(TAG_META_STATE, metaState)
            // CRITICAL: Always send 0L so the TV uses its own monotonic clock.
            writeTlvLong(TAG_DOWN_TIME, 0L)
            writeTlvLong(TAG_EVENT_TIME, 0L)
            if (flags != 0) {
                writeTlvInt(TAG_FLAGS, flags)
            }
        }.toByteArray()

        return wrapFrame(TYPE_COMMAND, CODE_SEND_KEY, payload)
    }

    fun encodeHeartbeat(packetId: Int): ByteArray {
        val payload = ByteArrayOutputStream().apply {
            writeTlvInt(TAG_PACKET_ID, packetId)
        }.toByteArray()
        return wrapFrame(TYPE_COMMAND, CODE_HEARTBEAT, payload)
    }

    fun decodeFrame(bytes: ByteArray): MiLinkFrame? {
        if (bytes.size < 4) return null
        val type = bytes[0]
        val code = bytes[1]
        val payloadLength = ((bytes[2].toInt() and 0xFF) shl 8) or (bytes[3].toInt() and 0xFF)
        if (payloadLength < 0 || payloadLength > MAX_FRAME_SIZE || 4 + payloadLength > bytes.size) {
            return null
        }
        val tlvs = parseTlvs(bytes, offset = 4, length = payloadLength) ?: return null
        return MiLinkFrame(type = type, code = code, tlvs = tlvs)
    }

    fun readFrame(input: DataInputStream): MiLinkFrame? {
        val header = ByteArray(4)
        input.readFully(header)
        val type = header[0]
        val code = header[1]
        val payloadLength = ((header[2].toInt() and 0xFF) shl 8) or (header[3].toInt() and 0xFF)
        if (payloadLength < 0 || payloadLength > MAX_FRAME_SIZE) {
            return null
        }
        val payload = ByteArray(payloadLength)
        if (payloadLength > 0) {
            input.readFully(payload)
        }
        val tlvs = parseTlvs(payload, offset = 0, length = payloadLength) ?: return null
        return MiLinkFrame(type = type, code = code, tlvs = tlvs)
    }

    private fun wrapFrame(type: Byte, code: Byte, payload: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(4 + payload.size)
        out.write(type.toInt())
        out.write(code.toInt())
        out.write((payload.size ushr 8) and 0xFF)
        out.write(payload.size and 0xFF)
        out.write(payload)
        return out.toByteArray()
    }

    private fun ByteArrayOutputStream.writeTlvInt(tag: Byte, value: Int) {
        write(tag.toInt())
        write(0x00)
        write(0x04)
        val bytes = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()
        write(bytes)
    }

    private fun ByteArrayOutputStream.writeTlvLong(tag: Byte, value: Long) {
        write(tag.toInt())
        write(0x00)
        write(0x08)
        val bytes = ByteBuffer.allocate(8).order(ByteOrder.BIG_ENDIAN).putLong(value).array()
        write(bytes)
    }

    private fun parseTlvs(data: ByteArray, offset: Int, length: Int): Map<Byte, ByteArray>? {
        val map = LinkedHashMap<Byte, ByteArray>()
        var pos = offset
        val end = offset + length
        while (pos < end) {
            if (pos + 3 > end) return null
            val tag = data[pos]
            val valueLen = ((data[pos + 1].toInt() and 0xFF) shl 8) or (data[pos + 2].toInt() and 0xFF)
            pos += 3
            if (pos + valueLen > end) return null
            map[tag] = data.copyOfRange(pos, pos + valueLen)
            pos += valueLen
        }
        return map
    }
}
