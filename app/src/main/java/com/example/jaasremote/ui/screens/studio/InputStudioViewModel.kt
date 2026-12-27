package com.example.jaasremote.ui.screens.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.InputStudioRepository
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.InputCustomAction
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.InputStudioProfile
import com.example.jaasremote.domain.model.KeyboardCustomizationConfig
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.MouseCustomizationConfig
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.domain.model.TvAppItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class InputStudioUiState(
    val profiles: List<InputStudioProfile> = InputStudioProfile.builtInDefaults(),
    val activeProfile: InputStudioProfile = InputStudioProfile.builtInDefaults().first(),
    val favoriteApps: List<TvAppItem> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InputStudioViewModel @Inject constructor(
    private val studioRepository: InputStudioRepository,
    private val tvRepository: TvRepository,
    private val appLibraryRepository: TvAppLibraryRepository,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val favoriteAppsFlow = tvRepository.selectedDevice
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> appLibraryRepository.observeApps(id) }
        .map { apps -> apps.filter { it.isInstalled && !it.isHidden }.sortedBy { it.effectiveLabel.lowercase() } }

    val uiState: StateFlow<InputStudioUiState> = combine(
        studioRepository.profilesFlow,
        studioRepository.activeProfileFlow,
        favoriteAppsFlow,
    ) { profiles, active, apps ->
        InputStudioUiState(
            profiles = profiles,
            activeProfile = active,
            favoriteApps = apps,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InputStudioUiState(),
    )

    init {
        viewModelScope.launch {
            studioRepository.ensureBuiltInSeeded()
        }
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            studioRepository.selectProfile(profileId)
        }
    }

    fun createProfile(name: String) {
        viewModelScope.launch {
            val created = studioRepository.createProfile(name, base = uiState.value.activeProfile)
            _messages.tryEmit("Created profile \"${created.name}\".")
        }
    }

    fun duplicateProfile(profileId: String, newName: String) {
        viewModelScope.launch {
            val copy = studioRepository.duplicateProfile(profileId, newName)
            if (copy != null) _messages.tryEmit("Duplicated as \"${copy.name}\".")
        }
    }

    fun renameProfile(profileId: String, newName: String) {
        viewModelScope.launch {
            studioRepository.renameProfile(profileId, newName)
        }
    }

    fun setDefaultProfile(profileId: String) {
        viewModelScope.launch {
            studioRepository.setDefaultProfile(profileId)
            _messages.tryEmit("Default profile updated.")
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            val res = studioRepository.deleteProfile(profileId)
            if (res.isSuccess) {
                _messages.tryEmit("Profile deleted.")
            } else {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Cannot delete this profile.")
            }
        }
    }

    fun restoreDefaults() {
        viewModelScope.launch {
            studioRepository.restoreProfileDefaults(uiState.value.activeProfile.id)
            _messages.tryEmit("Restored profile defaults.")
        }
    }

    fun setKeyboardLayout(layout: KeyboardLayoutType) {
        updateActiveProfile { it.copy(activeKeyboardLayout = layout) }
    }

    fun setMouseMode(mode: MouseModeType) {
        updateActiveProfile { it.copy(activeMouseMode = mode) }
    }

    fun updateKeyboardConfig(transform: (KeyboardCustomizationConfig) -> KeyboardCustomizationConfig) {
        updateActiveProfile { it.copy(keyboardConfig = transform(it.keyboardConfig).sanitized()) }
    }

    fun updateMouseConfig(transform: (MouseCustomizationConfig) -> MouseCustomizationConfig) {
        updateActiveProfile { it.copy(mouseConfig = transform(it.mouseConfig).sanitized()) }
    }

    fun addOrUpdateCustomButton(button: InputCustomButton) {
        updateActiveProfile { profile ->
            val exists = profile.customButtons.any { it.id == button.id }
            val updated = if (exists) {
                profile.customButtons.map { if (it.id == button.id) button else it }
            } else {
                profile.customButtons + button.copy(
                    id = button.id.ifBlank { "cbtn_${UUID.randomUUID().toString().take(8)}" },
                    orderIndex = profile.customButtons.size,
                )
            }
            profile.copy(customButtons = updated.sortedBy { it.orderIndex }.mapIndexed { i, b -> b.copy(orderIndex = i) })
        }
    }

    fun removeCustomButton(buttonId: String) {
        updateActiveProfile { profile ->
            profile.copy(
                customButtons = profile.customButtons
                    .filterNot { it.id == buttonId }
                    .mapIndexed { i, b -> b.copy(orderIndex = i) },
            )
        }
    }

    fun moveCustomButton(buttonId: String, direction: Int) {
        updateActiveProfile { profile ->
            val sorted = profile.customButtons.sortedBy { it.orderIndex }.toMutableList()
            val index = sorted.indexOfFirst { it.id == buttonId }
            val target = index + direction
            if (index == -1 || target !in sorted.indices) return@updateActiveProfile profile
            val item = sorted.removeAt(index)
            sorted.add(target, item)
            profile.copy(customButtons = sorted.mapIndexed { i, b -> b.copy(orderIndex = i) })
        }
    }

    private fun updateActiveProfile(transform: (InputStudioProfile) -> InputStudioProfile) {
        viewModelScope.launch {
            val current = uiState.value.activeProfile
            studioRepository.saveProfile(transform(current))
        }
    }
}
