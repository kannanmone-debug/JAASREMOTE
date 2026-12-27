package com.example.jaasremote.data.network

object WakeOnLan {

    fun parseMacBytes(macStr: String?): ByteArray? {
        if (macStr.isNullOrBlank()) return null
        val cleaned = macStr.trim().replace("-", ":")
        val parts = cleaned.split(":")
        if (parts.size != 6) return null
        val bytes = ByteArray(6)
        for (i in 0 until 6) {
            val part = parts[i]
            if (part.length != 2) return null
            val value = part.toIntOrNull(16) ?: return null
            if (value !in 0..255) return null
            bytes[i] = value.toByte()
        }
        return bytes
    }

    fun buildMagicPacket(macStr: String?): ByteArray? {
        val macBytes = parseMacBytes(macStr) ?: return null
        val packet = ByteArray(6 + 16 * 6)
        for (i in 0 until 6) {
            packet[i] = 0xFF.toByte()
        }
        for (rep in 0 until 16) {
            val offset = 6 + rep * 6
            System.arraycopy(macBytes, 0, packet, offset, 6)
        }
        return packet
    }
}
