package com.example.jaasremote.ui.screens.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.AppLibraryFilter
import com.example.jaasremote.domain.model.AppLibrarySort
import com.example.jaasremote.domain.model.AppLibraryViewMode
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.CompanionState
import com.example.jaasremote.domain.model.DiscoveredCompanion
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.TvDevice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppLibraryUiState(
    val settings: AppSettings = AppSettings(),
    val selectedDevice: TvDevice? = null,
    val companionState: CompanionState = CompanionState(),
    val discoveredCompanions: List<DiscoveredCompanion> = emptyList(),
    val isDiscoveringCompanions: Boolean = false,
    val allApps: List<TvAppItem> = emptyList(),
    val visibleApps: List<TvAppItem> = emptyList(),
    val searchQuery: String = "",
    val filter: AppLibraryFilter = AppLibraryFilter.ALL,
    val sort: AppLibrarySort = AppLibrarySort.ALPHABETICAL,
    val viewMode: AppLibraryViewMode = AppLibraryViewMode.GRID,
    val isRefreshing: Boolean = false,
    val launchingPackage: String? = null,
    val isPairing: Boolean = false,
    val pairingError: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppLibraryViewModel @Inject constructor(
    private val tvRepository: TvRepository,
    private val appLibraryRepository: TvAppLibraryRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _filter = MutableStateFlow(AppLibraryFilter.ALL)
    private val _sort = MutableStateFlow(AppLibrarySort.ALPHABETICAL)
    private val _viewMode = MutableStateFlow(AppLibraryViewMode.GRID)
    private val _isRefreshing = MutableStateFlow(false)
    private val _launchingPackage = MutableStateFlow<String?>(null)
    private val _isPairing = MutableStateFlow(false)
    private val _pairingError = MutableStateFlow<String?>(null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val appsFlow = tvRepository.selectedDevice.flatMapLatest { device ->
        appLibraryRepository.loadCompanionState(device?.id)
        appLibraryRepository.observeApps(device?.id)
    }

    private data class QueryParams(
        val query: String,
        val filter: AppLibraryFilter,
        val sort: AppLibrarySort,
        val viewMode: AppLibraryViewMode,
    )

    private val queryFlow = combine(_searchQuery, _filter, _sort, _viewMode, ::QueryParams)

    private data class StatusParams(
        val isRefreshing: Boolean,
        val launchingPkg: String?,
        val isPairing: Boolean,
        val pairingError: String?,
    )

    private val statusFlow = combine(_isRefreshing, _launchingPackage, _isPairing, _pairingError, ::StatusParams)

    val uiState: StateFlow<AppLibraryUiState> = combine(
        tvRepository.settings,
        tvRepository.selectedDevice,
        appLibraryRepository.companionState,
        appsFlow,
        queryFlow,
    ) { settings, device, companion, apps, query ->
        AppLibraryUiState(
            settings = settings,
            selectedDevice = device,
            companionState = companion,
            allApps = apps,
            visibleApps = filterAndSortApps(apps, query.query, query.filter, query.sort),
            searchQuery = query.query,
            filter = query.filter,
            sort = query.sort,
            viewMode = query.viewMode,
        )
    }.combine(statusFlow) { state, st ->
        state.copy(
            isRefreshing = st.isRefreshing,
            launchingPackage = st.launchingPkg,
            isPairing = st.isPairing,
            pairingError = st.pairingError,
        )
    }.combine(
        combine(
            appLibraryRepository.discoveredCompanions,
            appLibraryRepository.isDiscoveringCompanions,
        ) { list, scanning -> list to scanning },
    ) { state, (discovered, scanning) ->
        state.copy(
            discoveredCompanions = discovered,
            isDiscoveringCompanions = scanning,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppLibraryUiState(),
    )

    init {
        viewModelScope.launch {
            tvRepository.selectedDevice.collect { device ->
                if (device != null) {
                    appLibraryRepository.autoSyncIfStale(device.id, hostHint = device.host)
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: AppLibraryFilter) {
        _filter.value = filter
    }

    fun setSort(sort: AppLibrarySort) {
        _sort.value = sort
    }

    fun toggleViewMode() {
        _viewMode.value = if (_viewMode.value == AppLibraryViewMode.GRID) {
            AppLibraryViewMode.LIST
        } else {
            AppLibraryViewMode.GRID
        }
    }

    fun startCompanionScan() {
        appLibraryRepository.startCompanionDiscovery()
    }

    fun stopCompanionScan() {
        appLibraryRepository.stopCompanionDiscovery()
    }

    fun refreshApps(forceRefresh: Boolean = true) {
        val device = uiState.value.selectedDevice ?: run {
            _messages.tryEmit("Select or add a TV first.")
            return
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            val res = appLibraryRepository.syncApps(device.id, forceRefresh = forceRefresh)
            _isRefreshing.value = false
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                val diff = uiState.value.companionState.lastDiffSummary
                _messages.tryEmit(
                    if (!diff.isNullOrBlank()) "Synced $count TV apps ($diff)."
                    else "Synced $count TV apps.",
                )
            } else {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Could not reach TV Companion.")
            }
        }
    }

    fun pairCompanion(host: String, port: Int, pairingCode: String, onSuccess: () -> Unit) {
        val device = uiState.value.selectedDevice ?: run {
            _pairingError.value = "Add or select your TV first."
            return
        }
        viewModelScope.launch {
            _isPairing.value = true
            _pairingError.value = null
            val res = appLibraryRepository.pairCompanion(
                tvDeviceId = device.id,
                host = host,
                port = port,
                pairingCode = pairingCode,
            )
            _isPairing.value = false
            if (res.isSuccess) {
                appLibraryRepository.stopCompanionDiscovery()
                _messages.tryEmit("TV Companion paired and synced.")
                onSuccess()
            } else {
                _pairingError.value = res.exceptionOrNull()?.message ?: "Pairing failed."
            }
        }
    }

    fun clearPairingError() {
        _pairingError.value = null
    }

    fun disconnectCompanion() {
        appLibraryRepository.disconnectCompanion()
        _messages.tryEmit("Disconnected from TV Companion.")
    }

    fun forgetCompanion() {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            appLibraryRepository.forgetCompanion(device.id)
            _messages.tryEmit("Forgot TV Companion and cleared cached app list.")
        }
    }

    fun launchApp(app: TvAppItem) {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            _launchingPackage.value = app.packageName
            val res = appLibraryRepository.launchApp(device.id, app)
            _launchingPackage.value = null
            if (res.isSuccess) {
                _messages.tryEmit("Launched ${app.effectiveLabel} on TV.")
            } else {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Could not launch ${app.effectiveLabel}.")
            }
        }
    }

    fun toggleFavorite(app: TvAppItem) {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            appLibraryRepository.toggleFavorite(device.id, app.packageName)
        }
    }

    fun setHidden(app: TvAppItem, hidden: Boolean) {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            appLibraryRepository.setHidden(device.id, app.packageName, hidden)
            _messages.tryEmit(if (hidden) "Hid ${app.effectiveLabel}." else "Restored ${app.effectiveLabel}.")
        }
    }

    fun moveFavorite(app: TvAppItem, delta: Int) {
        val device = uiState.value.selectedDevice ?: return
        val ordered = uiState.value.allApps
            .filter { it.isFavorite && !it.isHidden }
            .sortedBy { it.displayOrder }
            .map { it.packageName }
        viewModelScope.launch {
            appLibraryRepository.moveFavorite(device.id, ordered, app.packageName, delta)
        }
    }

    fun addManualShortcut(packageName: String, label: String, onDone: () -> Unit) {
        val device = uiState.value.selectedDevice ?: return
        viewModelScope.launch {
            val res = appLibraryRepository.addManualShortcut(device.id, packageName, label)
            if (res.isSuccess) {
                _messages.tryEmit("Added manual shortcut.")
                onDone()
            } else {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Invalid package name.")
            }
        }
    }

    private fun filterAndSortApps(
        apps: List<TvAppItem>,
        query: String,
        filter: AppLibraryFilter,
        sort: AppLibrarySort,
    ): List<TvAppItem> {
        val q = query.trim().lowercase()
        val filtered = apps.filter { item ->
            val matchesFilter = when (filter) {
                AppLibraryFilter.ALL -> !item.isHidden
                AppLibraryFilter.FAVORITES -> item.isFavorite && !item.isHidden
                AppLibraryFilter.HIDDEN -> item.isHidden
            }
            val matchesQuery = q.isEmpty() ||
                item.effectiveLabel.lowercase().contains(q) ||
                item.packageName.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
        return when {
            filter == AppLibraryFilter.FAVORITES -> filtered.sortedWith(
                compareBy<TvAppItem> { it.displayOrder }.thenBy { it.effectiveLabel.lowercase() },
            )
            sort == AppLibrarySort.RECENTLY_ADDED -> filtered.sortedWith(
                compareByDescending<TvAppItem> { it.installedAtMs }.thenBy { it.effectiveLabel.lowercase() },
            )
            else -> filtered.sortedBy { it.effectiveLabel.lowercase() }
        }
    }
}
