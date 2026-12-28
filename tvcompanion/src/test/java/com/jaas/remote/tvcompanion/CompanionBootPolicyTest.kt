package com.jaas.remote.tvcompanion

import android.content.Intent
import com.jaas.remote.tvcompanion.service.CompanionBootPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanionBootPolicyTest {

    @Test
    fun bootCompleted_startsOnlyWhenEnabledOrPaired() {
        assertTrue(
            CompanionBootPolicy.shouldStartService(
                action = Intent.ACTION_BOOT_COMPLETED,
                isUserUnlocked = true,
                wasServiceEnabled = true,
                pairedClientCount = 0,
            ),
        )
        assertTrue(
            CompanionBootPolicy.shouldStartService(
                action = Intent.ACTION_BOOT_COMPLETED,
                isUserUnlocked = true,
                wasServiceEnabled = false,
                pairedClientCount = 1,
            ),
        )
        assertFalse(
            CompanionBootPolicy.shouldStartService(
                action = Intent.ACTION_BOOT_COMPLETED,
                isUserUnlocked = true,
                wasServiceEnabled = false,
                pairedClientCount = 0,
            ),
        )
    }

    @Test
    fun lockedBootCompleted_waitsForUserUnlock() {
        assertFalse(
            CompanionBootPolicy.shouldStartService(
                action = Intent.ACTION_LOCKED_BOOT_COMPLETED,
                isUserUnlocked = false,
                wasServiceEnabled = true,
                pairedClientCount = 2,
            ),
        )
        assertTrue(
            CompanionBootPolicy.shouldStartService(
                action = Intent.ACTION_LOCKED_BOOT_COMPLETED,
                isUserUnlocked = true,
                wasServiceEnabled = true,
                pairedClientCount = 0,
            ),
        )
    }

    @Test
    fun packageReplaced_restartsWhenEnabledOrPaired_andIgnoresUnknownActions() {
        assertTrue(
            CompanionBootPolicy.shouldStartService(
                action = Intent.ACTION_MY_PACKAGE_REPLACED,
                isUserUnlocked = true,
                wasServiceEnabled = false,
                pairedClientCount = 1,
            ),
        )
        assertFalse(
            CompanionBootPolicy.shouldStartService(
                action = "com.example.UNRELATED",
                isUserUnlocked = true,
                wasServiceEnabled = true,
                pairedClientCount = 3,
            ),
        )
    }
}
