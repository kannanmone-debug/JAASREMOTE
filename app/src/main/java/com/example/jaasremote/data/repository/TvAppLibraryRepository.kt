package com.example.jaasremote.data.repository

import com.example.jaasremote.data.companion.AppIconCache
import com.example.jaasremote.data.companion.CompanionClient
import com.example.jaasremote.data.companion.CompanionCredentialStore
import com.example.jaasremote.data.companion.CompanionDiscoveryManager
import com.example.jaasremote.data.companion.CompanionProtocolCodec
import com.example.jaasremote.data.db.AppShortcutDao
import com.example.jaasremote.data.db.AppShortcutEntity
import com.example.jaasremote.data.db.TvAppCacheEntity
import com.example.jaasremote.domain.connection.DirectReconnectPolicy
import com.example.jaasremote.domain.connection.TvConnectionManager
import com.example.jaasremote.domain.model.ActiveProtocol
import com.example.jaasremote.domain.model.AppShortcutCustomizationExtension
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.CompanionConnectionStatus
import com.example.jaasremote.domain.model.CompanionCredential
import com.example.jaasremote.domain.model.CompanionState
import com.example.jaasremote.domain.model.DiscoveredCompanion
import com.example.jaasremote.domain.model.KeyAction
import com.example.jaasremote.domain.model.QuickTvAppShortcut
import com.example.jaasremote.domain.model.RemoteCommand
import com.example.jaasremote.domain.model.TvAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for TV-installed apps, offline Room cache, icon caching,
 * favourite/hidden shortcut management, and authenticated TV Companion operations.
 *
 * Never substitutes hardcoded app lists. Implements [AppShortcutCustomizationExtension]
 * as a clean P4 hook (without P4 UI).
 */
@Singleton
class TvAppLibraryRepository @Inject constructor(
    private val dao: AppShortcutDao,
    private val credentialStore: CompanionCredentialStore,
    private val companionClient: CompanionClient,
    private val discoveryManager: CompanionDiscoveryManager,
    private val iconCache: AppIconCache,
) : AppShortcutCustomizationExtension {

    private val _companionState = MutableStateFlow(CompanionState())
    val companionState: StateFlow<CompanionState> = _companionState.asStateFlow()

    val discoveredCompanions: StateFlow<List<DiscoveredCompanion>> = discoveryManager.companions
    val isDiscoveringCompanions: StateFlow<Boolean> = discoveryManager.isScanning

    // Prevent repetitive background scans on every screen open
    @Volatile private var lastAutoSyncAtMs: Long = 0L
    @Volatile private var lastAutoSyncDeviceId: String? = null
    @Volatile private var lastIconFetchAtMs: Long = 0L
    @Volatile private var lastIconFetchDeviceId: String? = null
    private val syncMutex = Mutex()

    fun startCompanionDiscovery() = discoveryManager.startScan()
    fun stopCompanionDiscovery() = discoveryManager.stopScan()

    fun observeApps(tvDeviceId: String?): Flow<List<TvAppItem>> {
        if (tvDeviceId.isNullOrBlank()) return flowOf(emptyList())
        return combine(
            dao.observeCachedApps(tvDeviceId),
            dao.observeShortcuts(tvDeviceId),
        ) { cached, shortcuts ->
            val shortcutByPkg = shortcuts.associateBy { it.packageName }
            val merged = mutableListOf<TvAppItem>()

            for (app in cached) {
                val sc = shortcutByPkg[app.packageName]
                merged += TvAppItem(
                    tvDeviceId = tvDeviceId,
                    packageName = app.packageName,
                    appName = app.appName,
                    launchActivity = app.launchActivity,
                    category = app.category,
                    isSystemApp = app.isSystemApp,
                    isInstalled = app.isInstalled,
                    installedAtMs = app.installedAtMs,
                    updatedAtMs = app.updatedAtMs,
                    iconVersion = app.iconVersion,
                    localIconPath = app.localIconPath,
                    isFavorite = sc?.isFavorite ?: false,
                    displayOrder = sc?.displayOrder ?: Int.MAX_VALUE,
                    isHidden = sc?.isHidden ?: false,
                    isManual = sc?.isManual ?: false,
                    customLabel = sc?.customLabel,
                    customIconUri = sc?.customIconUri,
                    accentColorHex = sc?.accentColorHex,
                )
            }

            // Include advanced manual package shortcuts not yet seen in companion scan
            val cachedSet = cached.map { it.packageName }.toSet()
            for (sc in shortcuts) {
                if (sc.isManual && sc.packageName !in cachedSet) {
                    merged += TvAppItem(
                        tvDeviceId = tvDeviceId,
                        packageName = sc.packageName,
                        appName = sc.manualLabel?.takeIf { it.isNotBlank() } ?: sc.packageName,
                        launchActivity = "",
                        category = "Manual",
                        isSystemApp = false,
                        isInstalled = true,
                        isFavorite = sc.isFavorite,
                        displayOrder = sc.displayOrder,
                        isHidden = sc.isHidden,
                        isManual = true,
                        customLabel = sc.customLabel,
                        customIconUri = sc.customIconUri,
                        accentColorHex = sc.accentColorHex,
                    )
                }
            }
            merged
        }
    }

    fun loadCompanionState(tvDeviceId: String?) {
        if (tvDeviceId.isNullOrBlank()) {
            _companionState.value = CompanionState(status = CompanionConnectionStatus.NOT_PAIRED)
            return
        }
        val cred = credentialStore.loadCredential(tvDeviceId)
        if (cred == null) {
            _companionState.value = CompanionState(status = CompanionConnectionStatus.NOT_PAIRED)
        } else {
            _companionState.value = _companionState.value.copy(
                status = if (_companionState.value.status == CompanionConnectionStatus.CONNECTED &&
                    _companionState.value.host == cred.host
                ) {
                    CompanionConnectionStatus.CONNECTED
                } else {
                    CompanionConnectionStatus.DISCONNECTED
                },
                deviceName = cred.deviceName,
                host = cred.host,
                port = cred.port,
                isPaired = true,
                lastConnectedAtMs = cred.lastConnectedAtMs,
            )
        }
    }

    /** Auto-syncs only if paired and stale (> 2 minutes) to avoid redundant Wi-Fi scanning. */
    suspend fun autoSyncIfStale(
        tvDeviceId: String?,
        hostHint: String? = null,
        allowNsdFallback: Boolean = false,
    ) {
        if (tvDeviceId.isNullOrBlank()) return
        if (syncMutex.isLocked) return
        val cred = credentialStore.loadCredential(tvDeviceId) ?: run {
            loadCompanionState(tvDeviceId)
            return
        }
        val now = System.currentTimeMillis()
        if (lastAutoSyncDeviceId == tvDeviceId && now - lastAutoSyncAtMs < AUTO_SYNC_COOLDOWN_MS) {
            return
        }
        val targetCred = if (!hostHint.isNullOrBlank() && hostHint != cred.host) {
            cred.copy(host = hostHint).also { credentialStore.saveCredential(it) }
        } else {
            cred
        }
        syncApps(
            tvDeviceId = tvDeviceId,
            forceRefresh = false,
            overrideHost = targetCred.host,
            allowNsdFallback = allowNsdFallback,
        )
    }

    suspend fun pairCompanion(
        tvDeviceId: String,
        host: String,
        port: Int,
        pairingCode: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        _companionState.update {
            it.copy(
                status = CompanionConnectionStatus.CONNECTING,
                host = host,
                port = port,
                errorMessage = null,
            )
        }
        val res = companionClient.pair(
            tvDeviceId = tvDeviceId,
            host = host.trim(),
            port = port,
            pairingCode = pairingCode.trim(),
            clientId = credentialStore.getOrCreateClientId(),
        )
        if (res.isSuccess) {
            val cred = res.getOrThrow()
            credentialStore.saveCredential(cred)
            _companionState.value = CompanionState(
                status = CompanionConnectionStatus.CONNECTED,
                deviceName = cred.deviceName,
                host = cred.host,
                port = cred.port,
                isPaired = true,
                isAuthenticated = true,
                lastConnectedAtMs = cred.lastConnectedAtMs,
            )
            // Immediately retrieve real installed TV apps after pairing
            syncApps(tvDeviceId, forceRefresh = true)
            Result.success(Unit)
        } else {
            val msg = res.exceptionOrNull()?.message ?: "Pairing failed."
            _companionState.update {
                it.copy(
                    status = CompanionConnectionStatus.ERROR,
                    errorMessage = msg,
                )
            }
            Result.failure(res.exceptionOrNull() ?: IllegalStateException(msg))
        }
    }

    suspend fun syncApps(
        tvDeviceId: String,
        forceRefresh: Boolean,
        overrideHost: String? = null,
        allowNsdFallback: Boolean = forceRefresh,
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!syncMutex.tryLock()) {
            return@withContext Result.success(dao.getCachedAppsOnce(tvDeviceId).count { it.isInstalled })
        }
        try {
        val loadedCred = credentialStore.loadCredential(tvDeviceId)
        if (loadedCred == null) {
            _companionState.value = CompanionState(status = CompanionConnectionStatus.NOT_PAIRED)
            return@withContext Result.failure(IllegalStateException("TV Companion is not paired yet."))
        }
        var cred = loadedCred
        if (!overrideHost.isNullOrBlank() && overrideHost != cred.host) {
            cred = cred.copy(host = overrideHost)
            credentialStore.saveCredential(cred)
        }

        _companionState.update {
            it.copy(
                status = CompanionConnectionStatus.CONNECTING,
                deviceName = cred.deviceName,
                host = cred.host,
                port = cred.port,
                isPaired = true,
                errorMessage = null,
            )
        }

        var response = companionClient.fetchApps(cred, forceRefresh)
        val shouldFallback = response.isFailure && DirectReconnectPolicy.shouldTriggerCompanionNsdFallback(
            allowNsdFallback = allowNsdFallback,
            isAuthOrCertError = isAuthOrCertError(response.exceptionOrNull()),
            isTransientUnreachable = DirectReconnectPolicy.isTimeoutOrUnreachableError(response.exceptionOrNull()),
        )
        if (shouldFallback) {
            val rediscovered = discoveryManager.refreshScanAndFindHost(
                preferredDeviceName = cred.deviceName,
                currentHost = cred.host,
            )
            if (rediscovered != null && (rediscovered.host != cred.host || rediscovered.port != cred.port)) {
                cred = cred.copy(host = rediscovered.host, port = rediscovered.port)
                credentialStore.saveCredential(cred)
                response = companionClient.fetchApps(cred, forceRefresh)
            }
        }
        if (response.isFailure) {
            val ex = response.exceptionOrNull()
            val needsRepair = isAuthOrCertError(ex)
            _companionState.update {
                it.copy(
                    status = if (needsRepair) CompanionConnectionStatus.UNAUTHORIZED else CompanionConnectionStatus.DISCONNECTED,
                    isAuthenticated = false,
                    errorMessage = if (needsRepair) {
                        ex?.message ?: "TV Companion requires re-pairing."
                    } else {
                        "TV Companion temporarily unreachable. Saved pairing preserved."
                    },
                )
            }
            return@withContext Result.failure(ex ?: IllegalStateException("Companion not reachable."))
        }

        val appsResp = response.getOrThrow()
        val now = appsResp.refreshedAtMs
        val existingCached = dao.getCachedAppsOnce(tvDeviceId)
        val existingByPkg = existingCached.associateBy { it.packageName }
        val previouslyInstalled = existingCached.filter { it.isInstalled }.map { it.packageName }.toSet()

        val diff = CompanionProtocolCodec.computeAppDiff(previouslyInstalled, appsResp.apps)

        val entities = appsResp.apps.map { remote ->
            val cached = existingByPkg[remote.packageName]
            val existingIcon = iconCache.getIconFileIfExists(tvDeviceId, remote.packageName, remote.iconVersion)
            TvAppCacheEntity(
                tvDeviceId = tvDeviceId,
                packageName = remote.packageName,
                appName = remote.appName,
                launchActivity = remote.launchActivity,
                category = remote.category,
                isSystemApp = remote.isSystemApp,
                isInstalled = true,
                installedAtMs = remote.installedAtMs,
                updatedAtMs = remote.updatedAtMs,
                iconVersion = remote.iconVersion,
                lastSyncedAtMs = now,
                localIconPath = existingIcon?.absolutePath ?: cached?.localIconPath,
            )
        }

        if (entities.isNotEmpty()) {
            dao.upsertCachedApps(entities)
        }
        if (diff.uninstalledPackages.isNotEmpty()) {
            dao.markAppsUninstalled(tvDeviceId, diff.uninstalledPackages, now)
        }

        credentialStore.updateLastConnected(tvDeviceId, now)
        lastAutoSyncAtMs = now
        lastAutoSyncDeviceId = tvDeviceId

        val diffText = when {
            diff.newlyInstalled.isEmpty() && diff.uninstalledPackages.isEmpty() -> null
            else -> buildString {
                if (diff.newlyInstalled.isNotEmpty()) append("+${diff.newlyInstalled.size} new")
                if (diff.newlyInstalled.isNotEmpty() && diff.uninstalledPackages.isNotEmpty()) append(" · ")
                if (diff.uninstalledPackages.isNotEmpty()) append("${diff.uninstalledPackages.size} removed")
            }
        }

        _companionState.value = CompanionState(
            status = CompanionConnectionStatus.CONNECTED,
            deviceName = cred.deviceName,
            host = cred.host,
            port = cred.port,
            isPaired = true,
            isAuthenticated = true,
            lastConnectedAtMs = now,
            lastRefreshedAtMs = now,
            appCount = appsResp.apps.size,
            lastDiffSummary = diffText,
            errorMessage = null,
        )

        // Fetch missing/updated icons sequentially off the main thread without blocking list display
        downloadMissingIcons(tvDeviceId, cred, appsResp.apps)
        Result.success(appsResp.apps.size)
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun downloadMissingIcons(
        tvDeviceId: String,
        credential: com.example.jaasremote.domain.model.CompanionCredential,
        apps: List<CompanionProtocolCodec.RemoteTvAppRecord>,
    ) {
        for (app in apps) {
            if (iconCache.getIconFileIfExists(tvDeviceId, app.packageName, app.iconVersion) != null) continue
            val iconBytes = companionClient.fetchAppIconPng(credential, app.packageName).getOrNull() ?: continue
            val savedFile = iconCache.saveIconPng(tvDeviceId, app.packageName, app.iconVersion, iconBytes)
            if (savedFile != null) {
                dao.updateIconPath(tvDeviceId, app.packageName, savedFile.absolutePath)
            }
        }
    }

    /**
     * Lightweight background trigger that fetches any missing/deleted TV app PNG icons
     * via the already-paired Companion without blocking UI rendering or spamming the network.
     */
    suspend fun ensureMissingIconsFetched(tvDeviceId: String?) = withContext(Dispatchers.IO) {
        if (tvDeviceId.isNullOrBlank()) return@withContext
        val now = System.currentTimeMillis()
        if (lastIconFetchDeviceId == tvDeviceId && now - lastIconFetchAtMs < ICON_FETCH_COOLDOWN_MS) {
            return@withContext
        }
        val cred = credentialStore.loadCredential(tvDeviceId) ?: return@withContext
        if (!syncMutex.tryLock()) return@withContext
        try {
            lastIconFetchDeviceId = tvDeviceId
            lastIconFetchAtMs = now
            val missing = dao.getCachedAppsOnce(tvDeviceId).filter { cached ->
                cached.isInstalled &&
                    iconCache.getIconFileIfExists(tvDeviceId, cached.packageName, cached.iconVersion) == null
            }
            for (app in missing) {
                val iconBytes = companionClient.fetchAppIconPng(cred, app.packageName).getOrNull() ?: continue
                val savedFile = iconCache.saveIconPng(tvDeviceId, app.packageName, app.iconVersion, iconBytes)
                if (savedFile != null) {
                    dao.updateIconPath(tvDeviceId, app.packageName, savedFile.absolutePath)
                }
            }
        } finally {
            syncMutex.unlock()
        }
    }

    suspend fun launchApp(tvDeviceId: String, app: TvAppItem): Result<Unit> = withContext(Dispatchers.IO) {
        if (!app.isInstalled) {
            return@withContext Result.failure(IllegalStateException("${app.effectiveLabel} is no longer installed on the TV."))
        }
        var cred = credentialStore.loadCredential(tvDeviceId)
            ?: return@withContext Result.failure(IllegalStateException("TV Companion is not paired yet."))
        var res = companionClient.launchApp(
            credential = cred,
            packageName = app.packageName,
            launchActivity = app.launchActivity.takeIf { it.isNotBlank() },
        )
        val shouldRediscoverLaunch = res.isFailure && DirectReconnectPolicy.shouldTriggerCompanionNsdFallback(
            allowNsdFallback = true,
            isAuthOrCertError = isAuthOrCertError(res.exceptionOrNull()),
            isTransientUnreachable = DirectReconnectPolicy.isTimeoutOrUnreachableError(res.exceptionOrNull()),
        )
        if (shouldRediscoverLaunch) {
            val rediscovered = discoveryManager.refreshScanAndFindHost(
                preferredDeviceName = cred.deviceName,
                currentHost = cred.host,
            )
            if (rediscovered != null && (rediscovered.host != cred.host || rediscovered.port != cred.port)) {
                cred = cred.copy(host = rediscovered.host, port = rediscovered.port)
                credentialStore.saveCredential(cred)
                res = companionClient.launchApp(
                    credential = cred,
                    packageName = app.packageName,
                    launchActivity = app.launchActivity.takeIf { it.isNotBlank() },
                )
            }
        }
        if (res.isSuccess) {
            credentialStore.updateLastConnected(tvDeviceId, System.currentTimeMillis())
            _companionState.update {
                it.copy(
                    status = CompanionConnectionStatus.CONNECTED,
                    host = cred.host,
                    port = cred.port,
                    isAuthenticated = true,
                    lastConnectedAtMs = System.currentTimeMillis(),
                )
            }
            Result.success(Unit)
        } else {
            val ex = res.exceptionOrNull()
            if (isAuthOrCertError(ex)) {
                _companionState.update {
                    it.copy(
                        status = CompanionConnectionStatus.UNAUTHORIZED,
                        isAuthenticated = false,
                        errorMessage = ex?.message,
                    )
                }
            } else {
                _companionState.update {
                    it.copy(
                        status = CompanionConnectionStatus.DISCONNECTED,
                        isAuthenticated = false,
                    )
                }
            }
            Result.failure(ex ?: IllegalStateException("Launch failed."))
        }
    }

    /**
     * Launches a quick TV app shortcut cleanly via:
     *  1. Authenticated TV Companion (with silent _jaascompanion._tcp. NSD rediscovery on timeout/DHCP change),
     *  2. Android TV Remote v2 deep-link launch (`RemoteAppLinkLaunchRequest`) when Wi-Fi ATV v2 is connected
     *     (works even when Bluetooth is the preferred transport for keys),
     *  3. Returns concise hint `"Connect Wi-Fi to launch TV apps"` only if neither path is reachable.
     */
    suspend fun launchQuickApp(
        tvDeviceId: String?,
        packageName: String,
        label: String,
        deepLinkUri: String? = null,
        launchActivity: String? = null,
        connectionManager: TvConnectionManager,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cred = tvDeviceId?.let { credentialStore.loadCredential(it) }
        var companionError: String? = null
        if (cred != null) {
            var activeCred: CompanionCredential = cred
            var compRes = companionClient.launchApp(
                credential = activeCred,
                packageName = packageName,
                launchActivity = launchActivity?.takeIf { it.isNotBlank() },
            )
            val wifiAlreadyConnectedToSavedHost = connectionManager.connectionState.value.let { st ->
                st is com.example.jaasremote.domain.model.ConnectionState.Connected && st.device.host == activeCred.host
            }
            val shouldRediscoverQuick = compRes.isFailure &&
                !wifiAlreadyConnectedToSavedHost &&
                DirectReconnectPolicy.shouldTriggerCompanionNsdFallback(
                    allowNsdFallback = true,
                    isAuthOrCertError = isAuthOrCertError(compRes.exceptionOrNull()),
                    isTransientUnreachable = DirectReconnectPolicy.isTimeoutOrUnreachableError(compRes.exceptionOrNull()),
                )
            if (shouldRediscoverQuick) {
                val rediscovered = discoveryManager.refreshScanAndFindHost(
                    preferredDeviceName = activeCred.deviceName,
                    currentHost = activeCred.host,
                )
                if (rediscovered != null && (rediscovered.host != activeCred.host || rediscovered.port != activeCred.port)) {
                    activeCred = activeCred.copy(host = rediscovered.host, port = rediscovered.port)
                    credentialStore.saveCredential(activeCred)
                    compRes = companionClient.launchApp(
                        credential = activeCred,
                        packageName = packageName,
                        launchActivity = launchActivity?.takeIf { it.isNotBlank() },
                    )
                }
            }
            if (compRes.isSuccess) {
                tvDeviceId.let { credentialStore.updateLastConnected(it, System.currentTimeMillis()) }
                _companionState.update {
                    it.copy(
                        status = CompanionConnectionStatus.CONNECTED,
                        host = activeCred.host,
                        port = activeCred.port,
                        isAuthenticated = true,
                        lastConnectedAtMs = System.currentTimeMillis(),
                    )
                }
                return@withContext Result.success(Unit)
            }
            val ex = compRes.exceptionOrNull()
            companionError = ex?.message?.takeIf { it.isNotBlank() } ?: "TV Companion launch failed"
            if (isAuthOrCertError(ex)) {
                _companionState.update {
                    it.copy(
                        status = CompanionConnectionStatus.UNAUTHORIZED,
                        isAuthenticated = false,
                        errorMessage = ex?.message,
                    )
                }
            }
        }

        // Fallback to ATV v2 (works even when Bluetooth is active!)
        val isWifiConnected = connectionManager.connectionState.value.isConnected
        val activeProto = connectionManager.activeProtocol.value
        val isSettingsTarget = packageName == QuickTvAppShortcut.TV_SETTINGS.packageName
        var atvError: String? = null
        if (isWifiConnected) {
            if (isSettingsTarget) {
                val keyRes = connectionManager.sendCommand(RemoteCommand.SETTINGS, KeyAction.TAP)
                if (keyRes is CommandResult.Success) {
                    return@withContext Result.success(Unit)
                }
                atvError = describeCommandFailure(keyRes)
            } else if (activeProto == ActiveProtocol.ANDROID_TV_REMOTE_V2) {
                val uri = QuickTvAppShortcut.deepLinkForPackage(packageName, deepLinkUri)
                val linkRes = connectionManager.sendAppLink(uri)
                if (linkRes is CommandResult.Success) {
                    return@withContext Result.success(Unit)
                }
                atvError = describeCommandFailure(linkRes)
            } else {
                atvError = "ATV v2 unavailable (${activeProto?.shortLabel ?: "unknown"})"
            }
            runCatching {
                android.util.Log.w(
                    "TvAppLibraryRepo",
                    "launchQuickApp failed pkg=$packageName proto=${activeProto?.name} companion=$companionError atv=$atvError",
                )
            }
            val reason = atvError ?: companionError ?: "update TV Companion"
            val prefix = if (isSettingsTarget) "Settings launch failed" else "$label launch failed"
            return@withContext Result.failure(IllegalStateException("$prefix: $reason"))
        }

        Result.failure(IllegalStateException(QuickTvAppShortcut.MSG_CONNECT_WIFI_TO_LAUNCH))
    }

    private fun describeCommandFailure(res: CommandResult): String = when (res) {
        is CommandResult.Error -> res.message
        is CommandResult.NotConnected -> res.reason
        is CommandResult.Unsupported -> "${res.command.label} unsupported on ${res.protocolName}"
        is CommandResult.UnsupportedText -> res.reason
        is CommandResult.Success -> "ok"
    }

    private fun isAuthOrCertError(ex: Throwable?): Boolean {
        var cur = ex
        while (cur != null) {
            if (cur is CompanionClient.UnauthorizedException ||
                cur is CompanionClient.CertMismatchException
            ) {
                return true
            }
            cur = cur.cause
        }
        return false
    }

    suspend fun toggleFavorite(tvDeviceId: String, packageName: String) {
        val existing = dao.getShortcut(tvDeviceId, packageName)
        if (existing != null) {
            val nextFav = !existing.isFavorite
            val nextOrder = if (nextFav) dao.getMaxFavoriteOrder(tvDeviceId) + 1 else existing.displayOrder
            dao.upsertShortcut(existing.copy(isFavorite = nextFav, displayOrder = nextOrder))
        } else {
            val nextOrder = dao.getMaxFavoriteOrder(tvDeviceId) + 1
            dao.upsertShortcut(
                AppShortcutEntity(
                    tvDeviceId = tvDeviceId,
                    packageName = packageName,
                    isFavorite = true,
                    displayOrder = nextOrder,
                ),
            )
        }
    }

    suspend fun setHidden(tvDeviceId: String, packageName: String, hidden: Boolean) {
        val existing = dao.getShortcut(tvDeviceId, packageName)
        if (existing != null) {
            dao.upsertShortcut(
                existing.copy(
                    isHidden = hidden,
                    isFavorite = if (hidden) false else existing.isFavorite,
                ),
            )
        } else {
            dao.upsertShortcut(
                AppShortcutEntity(
                    tvDeviceId = tvDeviceId,
                    packageName = packageName,
                    isHidden = hidden,
                ),
            )
        }
    }

    suspend fun moveFavorite(tvDeviceId: String, orderedFavoritePackages: List<String>, packageName: String, delta: Int) {
        val idx = orderedFavoritePackages.indexOf(packageName)
        val target = idx + delta
        if (idx < 0 || target !in orderedFavoritePackages.indices) return
        val mutable = orderedFavoritePackages.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(target, item)
        dao.replaceFavoriteOrder(tvDeviceId, mutable)
    }

    suspend fun addManualShortcut(tvDeviceId: String, rawPackageName: String, label: String): Result<Unit> {
        val pkg = rawPackageName.trim()
        if (!CompanionProtocolCodec.isValidPackageName(pkg)) {
            return Result.failure(IllegalArgumentException("Enter a valid Android package name (e.g. com.google.android.youtube.tv)."))
        }
        val existing = dao.getShortcut(tvDeviceId, pkg)
        val nextOrder = existing?.displayOrder ?: (dao.getMaxFavoriteOrder(tvDeviceId) + 1)
        dao.upsertShortcut(
            (existing ?: AppShortcutEntity(tvDeviceId = tvDeviceId, packageName = pkg)).copy(
                isFavorite = true,
                isHidden = false,
                isManual = true,
                manualLabel = label.trim().ifBlank { pkg },
                displayOrder = nextOrder,
            ),
        )
        return Result.success(Unit)
    }

    fun disconnectCompanion() {
        _companionState.update {
            it.copy(
                status = if (it.isPaired) CompanionConnectionStatus.DISCONNECTED else CompanionConnectionStatus.NOT_PAIRED,
                isAuthenticated = false,
            )
        }
    }

    suspend fun forgetCompanion(tvDeviceId: String) {
        credentialStore.deleteCredential(tvDeviceId)
        iconCache.clearForDevice(tvDeviceId)
        dao.clearCacheForDevice(tvDeviceId)
        lastAutoSyncAtMs = 0L
        lastAutoSyncDeviceId = null
        _companionState.value = CompanionState(status = CompanionConnectionStatus.NOT_PAIRED)
    }

    // --- P4 Extension Points (ready for P4 customization without building P4 UI now) ---
    override suspend fun setCustomLabel(tvDeviceId: String, packageName: String, label: String?) {
        val existing = dao.getShortcut(tvDeviceId, packageName)
            ?: AppShortcutEntity(tvDeviceId = tvDeviceId, packageName = packageName)
        dao.upsertShortcut(existing.copy(customLabel = label))
    }

    override suspend fun setCustomIconUri(tvDeviceId: String, packageName: String, uri: String?) {
        val existing = dao.getShortcut(tvDeviceId, packageName)
            ?: AppShortcutEntity(tvDeviceId = tvDeviceId, packageName = packageName)
        dao.upsertShortcut(existing.copy(customIconUri = uri))
    }

    override suspend fun setAccentColorHex(tvDeviceId: String, packageName: String, colorHex: String?) {
        val existing = dao.getShortcut(tvDeviceId, packageName)
            ?: AppShortcutEntity(tvDeviceId = tvDeviceId, packageName = packageName)
        dao.upsertShortcut(existing.copy(accentColorHex = colorHex))
    }

    override suspend fun exportShortcutsSnapshot(tvDeviceId: String): String {
        val arr = JSONArray()
        dao.getCachedAppsOnce(tvDeviceId).forEach { app ->
            val sc = dao.getShortcut(tvDeviceId, app.packageName) ?: return@forEach
            arr.put(
                JSONObject().apply {
                    put("packageName", sc.packageName)
                    put("isFavorite", sc.isFavorite)
                    put("displayOrder", sc.displayOrder)
                    put("isHidden", sc.isHidden)
                    sc.customLabel?.let { put("customLabel", it) }
                    sc.accentColorHex?.let { put("accentColorHex", it) }
                },
            )
        }
        return arr.toString()
    }

    companion object {
        private const val AUTO_SYNC_COOLDOWN_MS = 2 * 60_000L
        private const val ICON_FETCH_COOLDOWN_MS = 60_000L
    }
}
