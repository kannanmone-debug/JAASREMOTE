package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.preferences.HydratedAppPreferences
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.TvDevice
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import javax.inject.Inject

/**
 * Cold-start hydration state emitted before the root Compose theme and navigation graph render.
 * [isPreferencesLoaded] starts `false` and flips to `true` only once the initial combined
 * DataStore + active profile emission completes (or after the safe 1500ms timeout fallback).
 */
data class MainStartupState(
    val isPreferencesLoaded: Boolean = false,
    val settings: AppSettings? = null,
    val accentColorHex: String? = null,
    val selectedDevice: TvDevice? = null,
    val canvasItems: List<RemoteCanvasItem> = emptyList(),
    val timedOut: Boolean = false,
)

internal const val PREFS_HYDRATION_TIMEOUT_MS = 1_500L

/**
 * Pure hydration flow builder combining the single-snapshot DataStore preferences flow with
 * the active profile flow (which provides `accentColorHex`), guarded by a [timeoutMs] fallback
 * so startup can never hang indefinitely.
 */
internal fun buildStartupHydrationFlow(
    hydratedPreferencesFlow: Flow<HydratedAppPreferences>,
    activeProfileFlow: Flow<RemoteProfile>,
    timeoutMs: Long = PREFS_HYDRATION_TIMEOUT_MS,
): Flow<MainStartupState> {
    val combinedHydrated: Flow<MainStartupState> = combine(
        hydratedPreferencesFlow,
        activeProfileFlow,
    ) { prefs, profile ->
        MainStartupState(
            isPreferencesLoaded = true,
            settings = prefs.settings,
            accentColorHex = profile.customization.accentColorHex,
            selectedDevice = prefs.selectedDevice,
            canvasItems = prefs.canvasItems,
            timedOut = false,
        )
    }

    val timeoutGuard: Flow<MainStartupState> = flow {
        delay(timeoutMs)
        emit(
            MainStartupState(
                isPreferencesLoaded = true,
                settings = AppSettings(),
                accentColorHex = null,
                selectedDevice = null,
                canvasItems = emptyList(),
                timedOut = true,
            ),
        )
    }

    return flow {
        val firstEvent = merge(
            combinedHydrated.take(1),
            timeoutGuard.take(1),
        ).first()
        emit(firstEvent)
        // Continue streaming live theme/profile/settings updates after initial hydration.
        combinedHydrated.collect { emit(it) }
    }
}

@HiltViewModel
class MainViewModel @Inject constructor(
    tvRepository: TvRepository,
    customizationRepository: CustomizationRepository,
) : ViewModel() {

    val startupState: StateFlow<MainStartupState> = buildStartupHydrationFlow(
        hydratedPreferencesFlow = tvRepository.hydratedPreferences,
        activeProfileFlow = customizationRepository.activeProfileFlow,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MainStartupState(isPreferencesLoaded = false),
    )
}
