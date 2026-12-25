package com.jaas.remote.tvcompanion.protocol

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetAddress
import java.security.MessageDigest

/**
 * Shared local network protocol constants, framing, and strict validation helpers
 * for JAAS Remote TV Companion (version 1).
 */
object CompanionProtocol {
    const val PROTOCOL_VERSION = 1
    const val DEFAULT_PORT = 6490
    const val NSD_SERVICE_TYPE = "_jaascompanion._tcp."
    const val NSD_SERVICE_NAME = "JAAS-TV-Companion"

    const val MAX_REQUEST_BYTES = 64 * 1024 // 64 KB
    const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024 // 2 MB
    const val MAX_ICON_BYTES = 64 * 1024 // 64 KB PNG
    const val MAX_PACKAGE_NAME_LENGTH = 180

    // Public (unauthenticated) operations allowed only for initial pairing
    const val OP_GET_PUBLIC_INFO = "GET_PUBLIC_INFO"
    const val OP_PAIR_REQUEST = "PAIR_REQUEST"

    // Authenticated operations requiring a valid random Bearer token
    const val OP_GET_COMPANION_STATUS = "GET_COMPANION_STATUS"
    const val OP_GET_INSTALLED_APPS = "GET_INSTALLED_APPS"
    const val OP_GET_APP_DETAILS = "GET_APP_DETAILS"
    const val OP_GET_APP_ICON = "GET_APP_ICON"
    const val OP_LAUNCH_APP = "LAUNCH_APP"
    const val OP_REFRESH_APP_LIST = "REFRESH_APP_LIST"

    // Structured error codes
    const val ERR_INVALID_REQUEST = "ERR_INVALID_REQUEST"
    const val ERR_UNSUPPORTED_VERSION = "ERR_UNSUPPORTED_VERSION"
    const val ERR_UNAUTHORIZED = "ERR_UNAUTHORIZED"
    const val ERR_INVALID_PACKAGE = "ERR_INVALID_PACKAGE"
    const val ERR_APP_NOT_FOUND = "ERR_APP_NOT_FOUND"
    const val ERR_APP_NOT_LAUNCHABLE = "ERR_APP_NOT_LAUNCHABLE"
    const val ERR_LAUNCH_FAILED = "ERR_LAUNCH_FAILED"
    const val ERR_PAIRING_LOCKED = "ERR_PAIRING_LOCKED"
    const val ERR_PAIRING_INVALID = "ERR_PAIRING_INVALID"
    const val ERR_UNKNOWN_OP = "ERR_UNKNOWN_OP"
    const val ERR_INTERNAL = "ERR_INTERNAL"

    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")
    private val PAIRING_CODE_REGEX = Regex("^[0-9]{6}$")

    fun isValidPackageName(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (packageName.length > MAX_PACKAGE_NAME_LENGTH) return false
        if (packageName.contains("..") || packageName.contains("/") || packageName.contains("\\")) return false
        return PACKAGE_NAME_REGEX.matches(packageName)
    }

    fun isValidPairingCode(code: String?): Boolean =
        code != null && PAIRING_CODE_REGEX.matches(code.trim())

    /** Accepts only private LAN, link-local, or loopback addresses — never public WAN callers. */
    fun isLocalNetworkAddress(address: InetAddress?): Boolean {
        if (address == null) return false
        return address.isLoopbackAddress || address.isSiteLocalAddress || address.isLinkLocalAddress
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) append("%02x".format(b.toInt() and 0xFF))
        }
    }

    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    fun readFramedJson(input: DataInputStream, maxBytes: Int = MAX_REQUEST_BYTES): String {
        val length = input.readInt()
        if (length <= 0 || length > maxBytes) {
            throw IOException("Invalid frame length: $length")
        }
        val payload = ByteArray(length)
        input.readFully(payload)
        return payload.toString(Charsets.UTF_8)
    }

    fun writeFramedJson(output: DataOutputStream, json: String, maxBytes: Int = MAX_RESPONSE_BYTES) {
        val payload = json.toByteArray(Charsets.UTF_8)
        if (payload.size > maxBytes) {
            throw IOException("Response exceeds maximum frame size (${payload.size} > $maxBytes)")
        }
        output.writeInt(payload.size)
        output.write(payload)
        output.flush()
    }
}
