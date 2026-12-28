package com.jaas.remote.tvcompanion.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager
import androidx.core.content.ContextCompat
import com.jaas.remote.tvcompanion.security.CompanionSecurityStore

/** Pure decision helper so boot auto-start logic can be cleanly unit-tested. */
object CompanionBootPolicy {
    val SUPPORTED_ACTIONS: Set<String> = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_LOCKED_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
    )

    fun shouldStartService(
        action: String?,
        isUserUnlocked: Boolean,
        wasServiceEnabled: Boolean,
        pairedClientCount: Int,
    ): Boolean {
        if (action == null || action !in SUPPORTED_ACTIONS) return false
        // Wait for CE unlock before accessing AndroidKeyStore / paired_clients.json
        if (action == Intent.ACTION_LOCKED_BOOT_COMPLETED && !isUserUnlocked) return false
        return wasServiceEnabled || pairedClientCount > 0
    }
}

/**
 * Automatically restarts [CompanionForegroundService] after TV reboot, locked boot unlock,
 * or APK upgrade whenever the user previously enabled the service or has >= 1 paired phone.
 * Preserves paired tokens and TLS certificate identity without requiring re-pairing.
 */
class CompanionBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in CompanionBootPolicy.SUPPORTED_ACTIONS) return

        val unlocked = isDeviceUserUnlocked(context)
        val wasEnabled = CompanionForegroundService.isAutoStartEnabled(context)
        val pairedCount = if (unlocked) {
            runCatching {
                CompanionSecurityStore(context.applicationContext).authManager.getPairedClients().size
            }.getOrDefault(0)
        } else {
            0
        }

        if (!CompanionBootPolicy.shouldStartService(action, unlocked, wasEnabled, pairedCount)) {
            return
        }

        runCatching {
            val serviceIntent = Intent(context.applicationContext, CompanionForegroundService::class.java).apply {
                this.action = CompanionForegroundService.ACTION_START
            }
            ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
        }
    }

    private fun isDeviceUserUnlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return true
        val um = context.getSystemService(Context.USER_SERVICE) as? UserManager ?: return true
        return um.isUserUnlocked
    }
}
