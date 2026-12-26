package com.example.jaasremote.data.companion

import org.json.JSONArray
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetAddress
import java.security.MessageDigest

/**
 * Phone-side codec matching JAAS Remote TV Companion protocol v1.
 * Strict package validation prevents malformed or arbitrary package names.
 */
object CompanionProtocolCodec {
    const val PROTOCOL_VERSION = 1
    const val DEFAULT_PORT = 6490
    const val NSD_SERVICE_TYPE = "_jaascompanion._tcp."
    const val MAX_REQUEST_BYTES = 64 * 1024
    const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    const val MAX_ICON_BYTES = 64 * 1024
    const val MAX_PACKAGE_NAME_LENGTH = 180

    const val OP_GET_PUBLIC_INFO = "GET_PUBLIC_INFO"
    const val OP_PAIR_REQUEST = "PAIR_REQUEST"
    const val OP_GET_COMPANION_STATUS = "GET_COMPANION_STATUS"
    const val OP_GET_INSTALLED_APPS = "GET_INSTALLED_APPS"
    const val OP_GET_APP_DETAILS = "GET_APP_DETAILS"
    const val OP_GET_APP_ICON = "GET_APP_ICON"
    const val OP_LAUNCH_APP = "LAUNCH_APP"
    const val OP_REFRESH_APP_LIST = "REFRESH_APP_LIST"

    const val ERR_UNAUTHORIZED = "ERR_UNAUTHORIZED"

    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    data class RemoteTvAppRecord(
        val packageName: String,
        val appName: String,
        val launchActivity: String,
        val category: String,
        val isSystemApp: Boolean,
        val isInstalled: Boolean,
        val installedAtMs: Long,
        val updatedAtMs: Long,
        val iconVersion: Int,
    )

    data class AppDiffResult(
        val newlyInstalled: List<RemoteTvAppRecord>,
        val uninstalledPackages: List<String>,
    )

    fun isValidPackageName(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (packageName.length > MAX_PACKAGE_NAME_LENGTH) return false
        if (packageName.contains("..") || packageName.contains("/") || packageName.contains("\\")) return false
        return PACKAGE_NAME_REGEX.matches(packageName)
    }

    /** Accepts only private LAN, link-local, or loopback addresses — never public WAN hosts. */
    fun isLocalNetworkAddress(address: InetAddress?): Boolean {
        if (address == null) return false
        return address.isLoopbackAddress || address.isSiteLocalAddress || address.isLinkLocalAddress
    }

    fun buildRequestJson(
        op: String,
        authToken: String? = null,
        extras: (JSONObject.() -> Unit)? = null,
    ): String = JSONObject().apply {
        put("version", PROTOCOL_VERSION)
        put("op", op)
        if (!authToken.isNullOrBlank()) put("authToken", authToken)
        extras?.invoke(this)
    }.toString()

    fun parseAppsList(appsArray: JSONArray?): List<RemoteTvAppRecord> {
        if (appsArray == null) return emptyList()
        val seen = HashSet<String>()
        return buildList(appsArray.length()) {
            for (i in 0 until appsArray.length()) {
                val obj = appsArray.optJSONObject(i) ?: continue
                val pkg = obj.optString("packageName", "").trim()
                val activity = obj.optString("launchActivity", "").trim()
                if (!isValidPackageName(pkg) || activity.isBlank()) continue
                if (!seen.add(pkg)) continue
                add(
                    RemoteTvAppRecord(
                        packageName = pkg,
                        appName = obj.optString("appName", pkg).trim().ifBlank { pkg },
                        launchActivity = activity,
                        category = obj.optString("category", "Apps").ifBlank { "Apps" },
                        isSystemApp = obj.optBoolean("isSystemApp", false),
                        isInstalled = obj.optBoolean("isInstalled", true),
                        installedAtMs = obj.optLong("installedAtMs", 0L),
                        updatedAtMs = obj.optLong("updatedAtMs", 0L),
                        iconVersion = obj.optInt("iconVersion", 1).coerceAtLeast(1),
                    ),
                )
            }
        }
    }

    /** Computes newly installed and uninstalled packages comparing fresh TV scan vs cached packages. */
    fun computeAppDiff(
        cachedInstalledPackages: Set<String>,
        freshApps: List<RemoteTvAppRecord>,
    ): AppDiffResult {
        val freshPackages = freshApps.map { it.packageName }.toSet()
        val newlyInstalled = if (cachedInstalledPackages.isEmpty()) {
            emptyList()
        } else {
            freshApps.filter { it.packageName !in cachedInstalledPackages }
        }
        val uninstalled = if (cachedInstalledPackages.isEmpty()) {
            emptyList()
        } else {
            cachedInstalledPackages.filter { it !in freshPackages }
        }
        return AppDiffResult(newlyInstalled = newlyInstalled, uninstalledPackages = uninstalled)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            for (b in digest) append("%02x".format(b.toInt() and 0xFF))
        }
    }

    fun readFramedJson(input: DataInputStream, maxBytes: Int = MAX_RESPONSE_BYTES): String {
        val len = input.readInt()
        if (len <= 0 || len > maxBytes) {
            throw IOException("Invalid response frame size: $len")
        }
        val bytes = ByteArray(len)
        input.readFully(bytes)
        return bytes.toString(Charsets.UTF_8)
    }

    fun writeFramedJson(output: DataOutputStream, json: String, maxBytes: Int = MAX_REQUEST_BYTES) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        if (bytes.size > maxBytes) {
            throw IOException("Request exceeds max size (${bytes.size})")
        }
        output.writeInt(bytes.size)
        output.write(bytes)
        output.flush()
    }
}
