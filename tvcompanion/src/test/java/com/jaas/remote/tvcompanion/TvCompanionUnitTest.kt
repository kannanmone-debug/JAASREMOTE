package com.jaas.remote.tvcompanion

import com.jaas.remote.tvcompanion.apps.DiscoveredTvApp
import com.jaas.remote.tvcompanion.apps.TvAppCatalogSource
import com.jaas.remote.tvcompanion.apps.TvAppFilter
import com.jaas.remote.tvcompanion.protocol.CompanionProtocol
import com.jaas.remote.tvcompanion.security.PairingAuthManager
import com.jaas.remote.tvcompanion.service.CompanionRequestHandler
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TvCompanionUnitTest {

    private class FakeCatalogSource(
        var apps: List<DiscoveredTvApp>,
        private val launchResult: (String, String?) -> Result<String> = { pkg, _ -> Result.success("$pkg.MainActivity") },
    ) : TvAppCatalogSource {
        override fun getInstalledApps(forceRefresh: Boolean): List<DiscoveredTvApp> = apps
        override fun getAppDetails(packageName: String): DiscoveredTvApp? = apps.firstOrNull { it.packageName == packageName }
        override fun getAppIconPng(packageName: String): ByteArray? =
            if (apps.any { it.packageName == packageName }) byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47) else null
        override fun launchApp(packageName: String, expectedActivity: String?): Result<String> =
            launchResult(packageName, expectedActivity)
    }

    @Test
    fun appFilter_deduplicatesExcludesSelfAndDropsNonLaunchable() {
        val raw = listOf(
            DiscoveredTvApp("com.netflix.ninja", "Netflix", "Main", "Video", false),
            DiscoveredTvApp("com.netflix.ninja", "Netflix Launcher", "Launcher", "Video", false),
            DiscoveredTvApp("com.jaas.remote.tvcompanion", "Companion", "Main", "Apps", false),
            DiscoveredTvApp("com.background.only", "BG Service", "", "Apps", true),
            DiscoveredTvApp("bad/pkg", "Bad", "Main", "Apps", false),
            DiscoveredTvApp("org.videolan.vlc", "VLC", "Start", "Video", false),
        )

        val cleaned = TvAppFilter.normalizeAndDeduplicate(raw, excludedPackage = "com.jaas.remote.tvcompanion")
        assertEquals(listOf("Netflix", "VLC"), cleaned.map { it.appName })
    }

    @Test
    fun localNetworkCheck_allowsPrivateLan_rejectsPublicWan() {
        assertTrue(CompanionProtocol.isLocalNetworkAddress(InetAddress.getByName("127.0.0.1")))
        assertTrue(CompanionProtocol.isLocalNetworkAddress(InetAddress.getByName("192.168.1.42")))
        assertTrue(CompanionProtocol.isLocalNetworkAddress(InetAddress.getByName("10.0.0.5")))
        assertFalse(CompanionProtocol.isLocalNetworkAddress(InetAddress.getByName("8.8.8.8")))
        assertFalse(CompanionProtocol.isLocalNetworkAddress(InetAddress.getByName("1.1.1.1")))
    }

    @Test
    fun pairingAuthManager_rotatesCode_storesOnlyHash_andLocksAfterFiveFailures() {
        var now = 1_000L
        val auth = PairingAuthManager(nowMs = { now })
        val firstCode = auth.getActivePairingCode().code

        // Wrong code increments failures and locks on 5th attempt
        repeat(PairingAuthManager.MAX_FAILED_ATTEMPTS - 1) {
            val r = auth.verifyAndPair("000000", "phone1", "Phone")
            assertTrue(r.isFailure)
            assertEquals(CompanionProtocol.ERR_PAIRING_INVALID, r.exceptionOrNull()?.message)
        }
        val fifth = auth.verifyAndPair("000000", "phone1", "Phone")
        assertEquals(CompanionProtocol.ERR_PAIRING_LOCKED, fifth.exceptionOrNull()?.message)

        // Even the real code fails while locked
        assertEquals(CompanionProtocol.ERR_PAIRING_LOCKED, auth.verifyAndPair(firstCode, "phone1", "Phone").exceptionOrNull()?.message)

        // Regenerate unlocks and lets pairing succeed once, then rotates code
        val freshCode = auth.regeneratePairingCode().code
        val ok = auth.verifyAndPair(freshCode, "phone1", "Phone")
        assertTrue(ok.isSuccess)
        val (rawToken, records) = ok.getOrThrow()
        assertTrue(auth.isAuthorizedToken(rawToken))
        assertFalse("Raw token must never be stored in client record", records.first().tokenHashHex == rawToken)
        assertEquals(CompanionProtocol.sha256Hex(rawToken.toByteArray(Charsets.UTF_8)), records.first().tokenHashHex)
        assertNotEquals(freshCode, auth.getActivePairingCode().code)

        // Expiration rotates the code automatically
        val beforeExpiry = auth.getActivePairingCode().code
        now += PairingAuthManager.CODE_TTL_MS + 10L
        val expiredRes = auth.verifyAndPair(beforeExpiry, "phone2", "Phone 2")
        assertTrue(expiredRes.isFailure)
    }

    @Test
    fun requestHandler_enforcesAuthAndVersion_andServesAllSixOperations() {
        val auth = PairingAuthManager()
        val catalog = FakeCatalogSource(
            apps = listOf(
                DiscoveredTvApp("com.netflix.ninja", "Netflix", "com.netflix.ninja.Main", "Video", false),
                DiscoveredTvApp("org.videolan.vlc", "VLC", "org.videolan.vlc.Start", "Video", false),
            ),
        )
        val handler = CompanionRequestHandler(
            deviceId = "tv_1",
            deviceName = "Xiaomi Mi Box 4K",
            modelName = "MIBOX4",
            certFingerprintHex = "abcd1234",
            authManager = auth,
            catalogSource = catalog,
            onPairedClientsChanged = {},
        )

        // Unsupported version rejected
        val badVer = JSONObject(handler.handleJson("""{"version":99,"op":"GET_PUBLIC_INFO"}"""))
        assertFalse(badVer.getBoolean("ok"))
        assertEquals(CompanionProtocol.ERR_UNSUPPORTED_VERSION, badVer.getString("errorCode"))

        // Unauthenticated call to protected op rejected
        val unauth = JSONObject(handler.handleJson("""{"version":1,"op":"GET_INSTALLED_APPS"}"""))
        assertFalse(unauth.getBoolean("ok"))
        assertEquals(CompanionProtocol.ERR_UNAUTHORIZED, unauth.getString("errorCode"))

        // Public info succeeds
        val pub = JSONObject(handler.handleJson("""{"version":1,"op":"GET_PUBLIC_INFO"}"""))
        assertTrue(pub.getBoolean("ok"))
        assertEquals("MIBOX4", pub.getJSONObject("data").getString("model"))

        // Pair with valid code
        val code = auth.getActivePairingCode().code
        val pair = JSONObject(handler.handleJson("""{"version":1,"op":"PAIR_REQUEST","code":"$code","clientId":"p1","clientName":"Pixel"}"""))
        assertTrue(pair.getBoolean("ok"))
        val token = pair.getJSONObject("data").getString("authToken")

        // 1. GET_COMPANION_STATUS
        val status = JSONObject(handler.handleJson("""{"version":1,"op":"GET_COMPANION_STATUS","authToken":"$token"}"""))
        assertTrue(status.getBoolean("ok"))
        assertEquals(2, status.getJSONObject("data").getInt("appCount"))

        // 2. GET_INSTALLED_APPS
        val list = JSONObject(handler.handleJson("""{"version":1,"op":"GET_INSTALLED_APPS","authToken":"$token"}"""))
        assertTrue(list.getBoolean("ok"))
        assertEquals(2, list.getJSONObject("data").getJSONArray("apps").length())

        // 3. REFRESH_APP_LIST reports newly added app
        catalog.apps = catalog.apps + DiscoveredTvApp("com.spotify.tv.android", "Spotify", "Main", "Audio", false)
        val refreshed = JSONObject(handler.handleJson("""{"version":1,"op":"REFRESH_APP_LIST","authToken":"$token"}"""))
        assertTrue(refreshed.getBoolean("ok"))
        assertEquals(1, refreshed.getJSONObject("data").getInt("addedCount"))

        // 4. GET_APP_DETAILS
        val details = JSONObject(handler.handleJson("""{"version":1,"op":"GET_APP_DETAILS","authToken":"$token","packageName":"org.videolan.vlc"}"""))
        assertTrue(details.getBoolean("ok"))
        assertEquals("VLC", details.getJSONObject("data").getJSONObject("app").getString("appName"))

        // 5. GET_APP_ICON
        val icon = JSONObject(handler.handleJson("""{"version":1,"op":"GET_APP_ICON","authToken":"$token","packageName":"org.videolan.vlc"}"""))
        assertTrue(icon.getBoolean("ok"))
        assertEquals("image/png", icon.getJSONObject("data").getString("mimeType"))

        // 6. LAUNCH_APP rejects bad package and launches valid one
        val badLaunch = JSONObject(handler.handleJson("""{"version":1,"op":"LAUNCH_APP","authToken":"$token","packageName":"../bad"}"""))
        assertFalse(badLaunch.getBoolean("ok"))
        assertEquals(CompanionProtocol.ERR_INVALID_PACKAGE, badLaunch.getString("errorCode"))

        val okLaunch = JSONObject(handler.handleJson("""{"version":1,"op":"LAUNCH_APP","authToken":"$token","packageName":"org.videolan.vlc","launchActivity":"org.videolan.vlc.Start"}"""))
        assertTrue(okLaunch.getBoolean("ok"))
        assertTrue(okLaunch.getJSONObject("data").getBoolean("launched"))
    }
}
