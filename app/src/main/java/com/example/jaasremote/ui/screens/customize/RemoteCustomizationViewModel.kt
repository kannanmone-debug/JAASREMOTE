package com.example.jaasremote.ui.screens.customize

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jaasremote.data.repository.CustomizationRepository
import com.example.jaasremote.data.repository.TvAppLibraryRepository
import com.example.jaasremote.data.repository.TvRepository
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.RemoteBackgroundStyle
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteLayoutPreset
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.UiStyle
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
import javax.inject.Inject

data class CustomizationUiState(
    val profiles: List<RemoteProfile> = RemoteProfile.builtInDefaults(),
    val activeProfile: RemoteProfile = RemoteProfile.builtInDefaults().first(),
    val customButtons: List<CustomButtonDefinition> = emptyList(),
    val tvApps: List<TvAppItem> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RemoteCustomizationViewModel @Inject constructor(
    private val customizationRepository: CustomizationRepository,
    private val appLibraryRepository: TvAppLibraryRepository,
    private val tvRepository: TvRepository,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val tvAppsFlow = tvRepository.selectedDevice
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> appLibraryRepository.observeApps(id) }
        .map { apps -> apps.filter { it.isInstalled }.sortedBy { it.effectiveLabel.lowercase() } }

    val uiState: StateFlow<CustomizationUiState> = combine(
        customizationRepository.profilesFlow,
        customizationRepository.activeProfileFlow,
        customizationRepository.activeCustomButtonsFlow,
        tvAppsFlow,
    ) { profiles, active, buttons, apps ->
        CustomizationUiState(
            profiles = profiles,
            activeProfile = active,
            customButtons = buttons,
            tvApps = apps,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomizationUiState(),
    )

    init {
        viewModelScope.launch {
            customizationRepository.ensureBuiltInProfilesSeeded()
        }
    }

    // --- Profile Management (never disconnects TV) ---
    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            customizationRepository.selectProfile(profileId)
            _messages.tryEmit("Switched profile without interrupting your TV connection.")
        }
    }

    fun createProfile(name: String, copyCurrent: Boolean) {
        viewModelScope.launch {
            val base = if (copyCurrent) uiState.value.activeProfile else null
            customizationRepository.createProfile(name, baseProfile = base, selectImmediately = true)
            _messages.tryEmit("Profile created.")
        }
    }

    fun duplicateProfile(sourceId: String, newName: String) {
        viewModelScope.launch {
            customizationRepository.duplicateProfile(sourceId, newName)
            _messages.tryEmit("Profile duplicated.")
        }
    }

    fun renameProfile(profileId: String, newName: String) {
        viewModelScope.launch {
            customizationRepository.renameProfile(profileId, newName)
        }
    }

    fun setDefaultProfile(profileId: String) {
        viewModelScope.launch {
            customizationRepository.setDefaultProfile(profileId)
            _messages.tryEmit("Default profile updated.")
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            val res = customizationRepository.deleteProfile(profileId)
            if (res.isFailure) {
                _messages.tryEmit(res.exceptionOrNull()?.message ?: "Could not delete profile.")
            } else {
                _messages.tryEmit("Profile deleted.")
            }
        }
    }

    // --- Visual & Layout Customization ---
    fun applyLayoutPreset(preset: RemoteLayoutPreset) {
        val currentId = uiState.value.activeProfile.id
        viewModelScope.launch {
            customizationRepository.updateSpecificProfileCustomization(currentId) { profile ->
                val base = RemoteCustomizationConfig.forPreset(preset)
                profile.copy(
                    customization = base.copy(
                        accentColorHex = profile.customization.accentColorHex,
                        backgroundStyle = profile.customization.backgroundStyle,
                        buttonTransparency = profile.customization.buttonTransparency,
                        glassBlurDp = profile.customization.glassBlurDp,
                        glowIntensity = profile.customization.glowIntensity,
                    ),
                )
            }
        }
    }

    fun setUiStyle(style: UiStyle) {
        val currentId = uiState.value.activeProfile.id
        viewModelScope.launch {
            customizationRepository.updateSpecificProfileCustomization(currentId) { profile ->
                profile.copy(
                    uiStyle = style,
                    customization = profile.customization.copy(
                        backgroundStyle = if (style == UiStyle.LIQUID_GLASS &&
                            profile.customization.backgroundStyle == RemoteBackgroundStyle.AMOLED_BLACK
                        ) RemoteBackgroundStyle.AURORA_GLASS else profile.customization.backgroundStyle,
                    ),
                )
            }
        }
    }

    fun updateCustomization(transform: (RemoteCustomizationConfig) -> RemoteCustomizationConfig) {
        val currentId = uiState.value.activeProfile.id
        viewModelScope.launch {
            customizationRepository.updateSpecificProfileCustomization(currentId) { profile ->
                profile.copy(customization = transform(profile.customization).sanitized())
            }
        }
    }

    fun toggleButtonVisibility(id: BuiltInButtonId) {
        updateCustomization { cfg ->
            val next = cfg.hiddenButtons.toMutableSet()
            if (id in next) next.remove(id) else next.add(id)
            cfg.copy(hiddenButtons = next, layoutPreset = RemoteLayoutPreset.CUSTOM)
        }
    }

    fun saveLayoutEditorDraft(
        slotOrder: List<String>,
        customization: RemoteCustomizationConfig,
        customButtonOrder: List<String>,
    ) {
        val current = uiState.value.activeProfile
        viewModelScope.launch {
            customizationRepository.updateProfile(
                current.copy(
                    slotOrder = slotOrder,
                    customization = customization.copy(layoutPreset = RemoteLayoutPreset.CUSTOM).sanitized(),
                ),
            )
            customizationRepository.reorderCustomButtons(current.id, customButtonOrder)
            _messages.tryEmit("Layout saved.")
        }
    }

    fun restoreDefaultLayout() {
        val currentId = uiState.value.activeProfile.id
        viewModelScope.launch {
            customizationRepository.restoreProfileToDefault(currentId)
            _messages.tryEmit("Restored default layout.")
        }
    }

    // --- Custom Buttons CRUD ---
    fun saveCustomButton(button: CustomButtonDefinition) {
        viewModelScope.launch {
            customizationRepository.saveCustomButton(button)
            _messages.tryEmit("Custom button saved.")
        }
    }

    fun duplicateCustomButton(button: CustomButtonDefinition) {
        viewModelScope.launch {
            customizationRepository.duplicateCustomButton(button.id, button.profileId)
            _messages.tryEmit("Button duplicated.")
        }
    }

    fun deleteCustomButton(button: CustomButtonDefinition) {
        viewModelScope.launch {
            customizationRepository.deleteCustomButton(button.id)
            _messages.tryEmit("Custom button deleted.")
        }
    }

    fun resetCustomButtons() {
        val currentId = uiState.value.activeProfile.id
        viewModelScope.launch {
            customizationRepository.resetCustomButtons(currentId)
            _messages.tryEmit("Custom buttons reset.")
        }
    }

    fun moveCustomButton(buttonId: String, delta: Int) {
        val current = uiState.value.customButtons.map { it.id }.toMutableList()
        val idx = current.indexOf(buttonId)
        val target = idx + delta
        if (idx < 0 || target !in current.indices) return
        val item = current.removeAt(idx)
        current.add(target, item)
        viewModelScope.launch {
            customizationRepository.reorderCustomButtons(uiState.value.activeProfile.id, current)
        }
    }
}
