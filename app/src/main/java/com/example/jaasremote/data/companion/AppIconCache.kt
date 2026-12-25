package com.example.jaasremote.data.companion

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Disk PNG icon cache keyed by hashed TV device ID, hashed package name, and icon version.
 * Uses strict base-directory confinement to avoid any path traversal risk.
 */
@Singleton
class AppIconCache @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val baseDir: File by lazy {
        File(context.cacheDir, "tv_app_icons").apply { mkdirs() }
    }

    fun getIconFileIfExists(tvDeviceId: String, packageName: String, iconVersion: Int): File? {
        val target = resolveIconFile(tvDeviceId, packageName, iconVersion) ?: return null
        return target.takeIf { it.exists() && it.length() > 0L }
    }

    fun saveIconPng(tvDeviceId: String, packageName: String, iconVersion: Int, pngBytes: ByteArray): File? {
        if (pngBytes.isEmpty() || pngBytes.size > CompanionProtocolCodec.MAX_ICON_BYTES) return null
        val target = resolveIconFile(tvDeviceId, packageName, iconVersion) ?: return null
        target.parentFile?.mkdirs()
        // Delete older cached icon versions for this package
        val pkgPrefix = packageHash(packageName) + "_"
        target.parentFile?.listFiles()?.forEach { old ->
            if (old.name.startsWith(pkgPrefix) && old.name != target.name) {
                old.delete()
            }
        }
        target.writeBytes(pngBytes)
        return target
    }

    fun clearForDevice(tvDeviceId: String) {
        val tvHash = CompanionProtocolCodec.sha256Hex(tvDeviceId.toByteArray(Charsets.UTF_8)).take(16)
        val deviceDir = File(baseDir, tvHash)
        if (deviceDir.exists() && deviceDir.canonicalPath.startsWith(baseDir.canonicalPath + File.separator)) {
            deviceDir.deleteRecursively()
        }
    }

    private fun resolveIconFile(tvDeviceId: String, packageName: String, iconVersion: Int): File? {
        val tvHash = CompanionProtocolCodec.sha256Hex(tvDeviceId.toByteArray(Charsets.UTF_8)).take(16)
        val fileName = "${packageHash(packageName)}_v${iconVersion.coerceAtLeast(1)}.png"
        val candidate = File(File(baseDir, tvHash), fileName)
        val baseCanonical = baseDir.canonicalPath + File.separator
        return candidate.takeIf { it.canonicalPath.startsWith(baseCanonical) }
    }

    private fun packageHash(packageName: String): String =
        CompanionProtocolCodec.sha256Hex(packageName.toByteArray(Charsets.UTF_8)).take(20)
}
