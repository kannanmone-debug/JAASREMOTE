package com.jaas.remote.tvcompanion.service

import android.util.Base64
import com.jaas.remote.tvcompanion.apps.DiscoveredTvApp
import com.jaas.remote.tvcompanion.apps.TvAppCatalogSource
import com.jaas.remote.tvcompanion.protocol.CompanionProtocol
import com.jaas.remote.tvcompanion.security.PairedClientRecord
import com.jaas.remote.tvcompanion.security.PairingAuthManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure, deterministic authenticated request router for the TV Companion API v1.
 * Rejects unauthenticated calls, unsupported protocol versions, and invalid package names.
 */
class CompanionRequestHandler(
    private val deviceId: String,
    private val deviceName: String,
    private val modelName: String,
    private val certFingerprintHex: String,
    private val authManager: PairingAuthManager,
    private val catalogSource: TvAppCatalogSource,
    private val onPairedClientsChanged: (List<PairedClientRecord>) -> Unit,
    private val isServiceRunning: () -> Boolean = { true },
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    private var lastKnownPackages: Set<String> = emptySet()

    fun handleJson(rawRequest: String): String {
        val req = runCatching { JSONObject(rawRequest) }.getOrNull()
            ?: return errorJson(CompanionProtocol.ERR_INVALID_REQUEST, "Malformed JSON request.")

        val version = req.optInt("version", 0)
        if (version != CompanionProtocol.PROTOCOL_VERSION) {
            return errorJson(
                CompanionProtocol.ERR_UNSUPPORTED_VERSION,
                "Unsupported protocol version $version (expected ${CompanionProtocol.PROTOCOL_VERSION}).",
            )
        }

        val op = req.optString("op", "").trim()
        return when (op) {
            CompanionProtocol.OP_GET_PUBLIC_INFO -> handlePublicInfo()
            CompanionProtocol.OP_PAIR_REQUEST -> handlePairRequest(req)
            else -> {
                val token = req.optString("authToken", "")
                if (!authManager.isAuthorizedToken(token)) {
                    return errorJson(CompanionProtocol.ERR_UNAUTHORIZED, "Authentication required.")
                }
                handleAuthenticatedOp(op, req)
            }
        }
    }

    private fun handlePublicInfo(): String = okJson(
        JSONObject().apply {
            put("deviceId", deviceId)
            put("deviceName", deviceName)
            put("model", modelName)
            put("protocolVersion", CompanionProtocol.PROTOCOL_VERSION)
            put("certFingerprint", certFingerprintHex)
            put("running", isServiceRunning())
        },
    )

    private fun handlePairRequest(req: JSONObject): String {
        val code = req.optString("code", "")
        val clientId = req.optString("clientId", "")
        val clientName = req.optString("clientName", "JAAS Remote")

        val result = authManager.verifyAndPair(code, clientId, clientName)
        return if (result.isSuccess) {
            val (token, updatedList) = result.getOrThrow()
            onPairedClientsChanged(updatedList)
            okJson(
                JSONObject().apply {
                    put("paired", true)
                    put("authToken", token)
                    put("deviceId", deviceId)
                    put("deviceName", deviceName)
                    put("model", modelName)
                    put("certFingerprint", certFingerprintHex)
                },
            )
        } else {
            val codeErr = result.exceptionOrNull()?.message ?: CompanionProtocol.ERR_PAIRING_INVALID
            val msg = if (codeErr == CompanionProtocol.ERR_PAIRING_LOCKED) {
                "Pairing code locked after too many attempts. Generate a new code on TV."
            } else {
                "Invalid or expired 6-digit pairing code."
            }
            errorJson(codeErr, msg)
        }
    }

    private fun handleAuthenticatedOp(op: String, req: JSONObject): String = when (op) {
        CompanionProtocol.OP_GET_COMPANION_STATUS -> {
            val apps = catalogSource.getInstalledApps(forceRefresh = false)
            okJson(
                JSONObject().apply {
                    put("deviceId", deviceId)
                    put("deviceName", deviceName)
                    put("model", modelName)
                    put("running", isServiceRunning())
                    put("protocolVersion", CompanionProtocol.PROTOCOL_VERSION)
                    put("appCount", apps.size)
                    put("pairedCount", authManager.getPairedClients().size)
                    put("timestampMs", nowMs())
                },
            )
        }

        CompanionProtocol.OP_GET_INSTALLED_APPS -> {
            val apps = catalogSource.getInstalledApps(forceRefresh = false)
            lastKnownPackages = apps.map { it.packageName }.toSet()
            okJson(
                JSONObject().apply {
                    put("apps", encodeApps(apps))
                    put("refreshedAtMs", nowMs())
                },
            )
        }

        CompanionProtocol.OP_REFRESH_APP_LIST -> {
            val previous = lastKnownPackages
            val apps = catalogSource.getInstalledApps(forceRefresh = true)
            val current = apps.map { it.packageName }.toSet()
            val addedCount = if (previous.isEmpty()) 0 else (current - previous).size
            val removedCount = if (previous.isEmpty()) 0 else (previous - current).size
            lastKnownPackages = current
            okJson(
                JSONObject().apply {
                    put("apps", encodeApps(apps))
                    put("addedCount", addedCount)
                    put("removedCount", removedCount)
                    put("refreshedAtMs", nowMs())
                },
            )
        }

        CompanionProtocol.OP_GET_APP_DETAILS -> {
            val pkg = req.optString("packageName", "")
            if (!CompanionProtocol.isValidPackageName(pkg)) {
                return errorJson(CompanionProtocol.ERR_INVALID_PACKAGE, "Invalid package name.")
            }
            val app = catalogSource.getAppDetails(pkg)
                ?: return errorJson(CompanionProtocol.ERR_APP_NOT_FOUND, "App is not installed on this TV.")
            okJson(JSONObject().put("app", encodeApp(app)))
        }

        CompanionProtocol.OP_GET_APP_ICON -> {
            val pkg = req.optString("packageName", "")
            if (!CompanionProtocol.isValidPackageName(pkg)) {
                return errorJson(CompanionProtocol.ERR_INVALID_PACKAGE, "Invalid package name.")
            }
            val pngBytes = catalogSource.getAppIconPng(pkg)
                ?: return errorJson(CompanionProtocol.ERR_APP_NOT_FOUND, "Icon unavailable for $pkg.")
            val b64 = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
            okJson(
                JSONObject().apply {
                    put("packageName", pkg)
                    put("mimeType", "image/png")
                    put("iconBase64", b64)
                    put("sizeBytes", pngBytes.size)
                },
            )
        }

        CompanionProtocol.OP_LAUNCH_APP -> {
            val pkg = req.optString("packageName", "")
            if (!CompanionProtocol.isValidPackageName(pkg)) {
                return errorJson(CompanionProtocol.ERR_INVALID_PACKAGE, "Invalid package name.")
            }
            val expectedActivity = req.optString("launchActivity", "").takeIf { it.isNotBlank() }
            val launchRes = catalogSource.launchApp(pkg, expectedActivity)
            if (launchRes.isSuccess) {
                okJson(
                    JSONObject().apply {
                        put("launched", true)
                        put("packageName", pkg)
                        put("activity", launchRes.getOrNull().orEmpty())
                    },
                )
            } else {
                val err = launchRes.exceptionOrNull()?.message ?: CompanionProtocol.ERR_LAUNCH_FAILED
                val errCode = when (err) {
                    CompanionProtocol.ERR_INVALID_PACKAGE -> CompanionProtocol.ERR_INVALID_PACKAGE
                    CompanionProtocol.ERR_APP_NOT_FOUND -> CompanionProtocol.ERR_APP_NOT_FOUND
                    CompanionProtocol.ERR_APP_NOT_LAUNCHABLE -> CompanionProtocol.ERR_APP_NOT_LAUNCHABLE
                    else -> CompanionProtocol.ERR_LAUNCH_FAILED
                }
                errorJson(errCode, "Could not launch $pkg: $err")
            }
        }

        else -> errorJson(CompanionProtocol.ERR_UNKNOWN_OP, "Unknown operation: $op")
    }

    private fun encodeApps(apps: List<DiscoveredTvApp>): JSONArray = JSONArray().apply {
        apps.forEach { put(encodeApp(it)) }
    }

    private fun encodeApp(app: DiscoveredTvApp): JSONObject = JSONObject().apply {
        put("packageName", app.packageName)
        put("appName", app.appName)
        put("launchActivity", app.launchActivity)
        put("category", app.category)
        put("isSystemApp", app.isSystemApp)
        put("isInstalled", app.isInstalled)
        put("installedAtMs", app.installedAtMs)
        put("updatedAtMs", app.updatedAtMs)
        put("iconVersion", app.iconVersion)
    }

    private fun okJson(data: JSONObject): String = JSONObject().apply {
        put("version", CompanionProtocol.PROTOCOL_VERSION)
        put("ok", true)
        put("data", data)
    }.toString()

    private fun errorJson(code: String, message: String): String = JSONObject().apply {
        put("version", CompanionProtocol.PROTOCOL_VERSION)
        put("ok", false)
        put("errorCode", code)
        put("error", message)
    }.toString()
}
