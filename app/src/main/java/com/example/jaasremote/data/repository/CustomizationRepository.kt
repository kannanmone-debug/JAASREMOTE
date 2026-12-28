package com.example.jaasremote.data.repository

import com.example.jaasremote.data.db.CustomButtonEntity
import com.example.jaasremote.data.db.CustomizationDao
import com.example.jaasremote.data.db.RemoteProfileEntity
import com.example.jaasremote.data.db.WidgetConfigEntity
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.CustomButtonAction
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.CustomButtonIcon
import com.example.jaasremote.domain.model.CustomButtonShape
import com.example.jaasremote.domain.model.RemoteBackgroundStyle
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteLayoutPreset
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.RemoteSectionSlot
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.domain.model.WidgetAppearance
import com.example.jaasremote.domain.model.WidgetInstanceConfig
import com.example.jaasremote.domain.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for P4 remote customization, profiles, custom buttons,
 * drag-and-drop section ordering, and home screen widget configurations.
 *
 * Switching profiles never modifies or interrupts the active TV connection.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class CustomizationRepository @Inject constructor(
    private val dao: CustomizationDao,
    private val preferencesStore: JaasPreferencesStore,
) {
    val profilesFlow: Flow<List<RemoteProfile>> = dao.observeProfiles().map { list ->
        if (list.isEmpty()) RemoteProfile.builtInDefaults()
        else list.map { it.toDomain() }
    }

    val activeProfileIdFlow: Flow<String> = preferencesStore.settingsFlow
        .map { it.activeProfileId }
        .distinctUntilChanged()

    val activeProfileFlow: Flow<RemoteProfile> = combine(
        profilesFlow,
        activeProfileIdFlow,
    ) { profiles, activeId ->
        profiles.firstOrNull { it.id == activeId }
            ?: profiles.firstOrNull { it.isDefault }
            ?: profiles.first()
    }.distinctUntilChanged()

    val activeCustomButtonsFlow: Flow<List<CustomButtonDefinition>> = activeProfileFlow
        .map { it.id }
        .distinctUntilChanged()
        .flatMapLatest { profileId ->
            observeCustomButtons(profileId)
        }

    fun observeCustomButtons(profileId: String): Flow<List<CustomButtonDefinition>> =
        dao.observeCustomButtons(profileId).map { rows -> rows.map { it.toDomain() } }

    suspend fun ensureBuiltInProfilesSeeded() = withContext(Dispatchers.IO) {
        if (dao.getProfileCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertProfilesIfAbsent(RemoteProfile.builtInDefaults(now).map { it.toEntity() })
        }
    }

    suspend fun selectProfile(profileId: String) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val profile = dao.getProfileById(profileId)?.toDomain() ?: return@withContext
        preferencesStore.setActiveProfileId(profile.id)
        preferencesStore.setUiStyle(profile.uiStyle)
    }

    suspend fun updateProfile(profile: RemoteProfile) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val sanitized = profile.copy(
            name = profile.name.trim().ifBlank { "Custom Remote" }.take(40),
            customization = profile.customization.sanitized(),
            slotOrder = RemoteSectionSlot.sanitizeOrder(profile.slotOrder),
            updatedAtMs = System.currentTimeMillis(),
        )
        dao.upsertProfile(sanitized.toEntity())
    }

    suspend fun updateActiveCustomization(
        transform: (RemoteProfile) -> RemoteProfile,
    ) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val activeId = dao.getProfilesOnce().let { list ->
            val prefId = runCatching {
                preferencesStore.settingsFlow.firstOrNull()?.activeProfileId
            }.getOrNull()
            list.firstOrNull { it.id == prefId }?.id
                ?: list.firstOrNull { it.isDefault }?.id
                ?: list.firstOrNull()?.id
        } ?: return@withContext
        val active = dao.getProfileById(activeId)?.toDomain() ?: return@withContext
        val updated = transform(active)
        updateProfile(updated)
    }

    suspend fun updateSpecificProfileCustomization(
        profileId: String,
        transform: (RemoteProfile) -> RemoteProfile,
    ) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val target = dao.getProfileById(profileId)?.toDomain() ?: return@withContext
        val updated = transform(target)
        updateProfile(updated)
        if (updated.uiStyle != target.uiStyle) {
            preferencesStore.setUiStyle(updated.uiStyle)
        }
    }

    suspend fun createProfile(
        name: String,
        baseProfile: RemoteProfile? = null,
        selectImmediately: Boolean = true,
    ): RemoteProfile = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val now = System.currentTimeMillis()
        val source = baseProfile ?: RemoteProfile.builtInDefaults(now).first()
        val newProfile = source.copy(
            id = "profile_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            name = name.trim().ifBlank { "Custom Profile" }.take(40),
            isDefault = false,
            isBuiltIn = false,
            updatedAtMs = now,
        )
        dao.upsertProfile(newProfile.toEntity())
        if (baseProfile != null) {
            val copiedButtons = dao.getCustomButtonsOnce(baseProfile.id).map { btn ->
                btn.copy(
                    id = "btn_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                    profileId = newProfile.id,
                )
            }
            if (copiedButtons.isNotEmpty()) {
                dao.upsertCustomButtons(copiedButtons)
            }
        }
        if (selectImmediately) {
            preferencesStore.setActiveProfileId(newProfile.id)
            preferencesStore.setUiStyle(newProfile.uiStyle)
        }
        newProfile
    }

    suspend fun duplicateProfile(sourceId: String, newName: String): RemoteProfile? = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val source = dao.getProfileById(sourceId)?.toDomain() ?: return@withContext null
        createProfile(newName.ifBlank { "${source.name} Copy" }, baseProfile = source, selectImmediately = true)
    }

    suspend fun renameProfile(profileId: String, newName: String) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return@withContext
        val existing = dao.getProfileById(profileId) ?: return@withContext
        dao.upsertProfile(existing.copy(name = clean, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun setDefaultProfile(profileId: String) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        if (dao.getProfileById(profileId) != null) {
            dao.setDefaultProfile(profileId)
        }
    }

    /** Prevents accidental deletion of the last remaining profile or default built-in Standard profile. */
    suspend fun deleteProfile(profileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val target = dao.getProfileById(profileId)
            ?: return@withContext Result.failure(IllegalArgumentException("Profile not found."))
        if (target.id == RemoteProfile.ID_STANDARD) {
            return@withContext Result.failure(IllegalStateException("Standard Remote is a built-in default and cannot be deleted."))
        }
        val all = dao.getProfilesOnce()
        if (all.size <= 1) {
            return@withContext Result.failure(IllegalStateException("At least one profile must remain."))
        }
        dao.deleteProfileWithButtons(profileId)
        val fallback = all.firstOrNull { it.id != profileId && it.isDefault }
            ?: all.first { it.id != profileId }
        if (target.isDefault) {
            dao.setDefaultProfile(fallback.id)
        }
        preferencesStore.setActiveProfileId(fallback.id)
        preferencesStore.setUiStyle(runCatching { UiStyle.valueOf(fallback.uiStyle) }.getOrDefault(UiStyle.CLASSIC))
        Result.success(Unit)
    }

    suspend fun restoreProfileToDefault(profileId: String) = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val existing = dao.getProfileById(profileId)?.toDomain() ?: return@withContext
        val template = RemoteProfile.builtInDefaults().firstOrNull { it.id == profileId }
            ?: RemoteProfile.builtInDefaults().first()
        val restored = existing.copy(
            uiStyle = template.uiStyle,
            customization = template.customization,
            slotOrder = template.slotOrder,
            updatedAtMs = System.currentTimeMillis(),
        )
        dao.upsertProfile(restored.toEntity())
        preferencesStore.setUiStyle(template.uiStyle)
    }

    // --- Custom Buttons CRUD ---
    suspend fun saveCustomButton(button: CustomButtonDefinition): CustomButtonDefinition = withContext(Dispatchers.IO) {
        ensureBuiltInProfilesSeeded()
        val cleanId = button.id.ifBlank { "btn_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val order = if (button.positionOrder < 0) {
            dao.getMaxButtonOrder(button.profileId) + 1
        } else {
            button.positionOrder
        }
        val normalized = button.copy(
            id = cleanId,
            name = button.name.trim().ifBlank { button.tapAction.label }.take(32),
            label = button.label.trim().take(18),
            sizeScale = button.sizeScale.coerceIn(0.8f, 1.4f),
            positionOrder = order,
        )
        dao.upsertCustomButton(normalized.toEntity())
        normalized
    }

    suspend fun duplicateCustomButton(buttonId: String, profileId: String): CustomButtonDefinition? = withContext(Dispatchers.IO) {
        val source = dao.getCustomButtonsOnce(profileId).firstOrNull { it.id == buttonId }?.toDomain()
            ?: return@withContext null
        saveCustomButton(
            source.copy(
                id = "",
                name = "${source.name} Copy".take(32),
                positionOrder = dao.getMaxButtonOrder(profileId) + 1,
            ),
        )
    }

    suspend fun deleteCustomButton(buttonId: String) = withContext(Dispatchers.IO) {
        dao.deleteCustomButton(buttonId)
    }

    suspend fun resetCustomButtons(profileId: String) = withContext(Dispatchers.IO) {
        dao.deleteAllCustomButtonsForProfile(profileId)
    }

    suspend fun reorderCustomButtons(profileId: String, orderedIds: List<String>) = withContext(Dispatchers.IO) {
        dao.reorderCustomButtons(profileId, orderedIds)
    }

    // --- Home Screen Widget Configuration ---
    suspend fun getWidgetConfig(appWidgetId: Int): WidgetInstanceConfig? = withContext(Dispatchers.IO) {
        dao.getWidgetConfig(appWidgetId)?.toDomain()
    }

    suspend fun saveWidgetConfig(config: WidgetInstanceConfig) = withContext(Dispatchers.IO) {
        dao.upsertWidgetConfig(
            WidgetConfigEntity(
                appWidgetId = config.appWidgetId,
                widgetType = config.widgetType.name,
                appearance = config.appearance.name,
                accentColorHex = config.accentColorHex,
                selectedButtonsCsv = config.selectedButtons.joinToString(","),
                selectedAppPackagesCsv = config.selectedAppPackages.joinToString(","),
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteWidgetConfig(appWidgetId: Int) = withContext(Dispatchers.IO) {
        dao.deleteWidgetConfig(appWidgetId)
    }

    // --- Entity Mappers ---
    private fun RemoteProfile.toEntity(): RemoteProfileEntity = RemoteProfileEntity(
        id = id,
        name = name,
        isDefault = isDefault,
        isBuiltIn = isBuiltIn,
        uiStyle = uiStyle.name,
        layoutPreset = customization.layoutPreset.name,
        hiddenButtonsCsv = customization.hiddenButtons.joinToString(",") { it.name },
        dpadEnabled = customization.dpadEnabled,
        navRowEnabled = customization.navRowEnabled,
        audioRowEnabled = customization.audioRowEnabled,
        buttonSizeScale = customization.buttonSizeScale,
        buttonSpacingDp = customization.buttonSpacingDp,
        cornerRadiusDp = customization.cornerRadiusDp,
        buttonTransparency = customization.buttonTransparency,
        glassBlurDp = customization.glassBlurDp,
        glowIntensity = customization.glowIntensity,
        backgroundStyle = customization.backgroundStyle.name,
        accentColorHex = customization.accentColorHex,
        iconSizeScale = customization.iconSizeScale,
        showLabels = customization.showLabels,
        dpadScale = customization.dpadScale,
        slotOrderCsv = RemoteSectionSlot.sanitizeOrder(slotOrder).joinToString(","),
        updatedAtMs = updatedAtMs,
    )

    private fun RemoteProfileEntity.toDomain(): RemoteProfile {
        val hidden = hiddenButtonsCsv.split(",")
            .mapNotNull { raw -> raw.trim().takeIf { it.isNotEmpty() }?.let { runCatching { BuiltInButtonId.valueOf(it) }.getOrNull() } }
            .toSet()
        val order = RemoteSectionSlot.sanitizeOrder(slotOrderCsv.split(",").map { it.trim() })
        return RemoteProfile(
            id = id,
            name = name,
            isDefault = isDefault,
            isBuiltIn = isBuiltIn,
            uiStyle = runCatching { UiStyle.valueOf(uiStyle) }.getOrDefault(UiStyle.CLASSIC),
            customization = RemoteCustomizationConfig(
                layoutPreset = runCatching { RemoteLayoutPreset.valueOf(layoutPreset) }.getOrDefault(RemoteLayoutPreset.CLASSIC),
                hiddenButtons = hidden,
                dpadEnabled = dpadEnabled,
                navRowEnabled = navRowEnabled,
                audioRowEnabled = audioRowEnabled,
                buttonSizeScale = buttonSizeScale,
                buttonSpacingDp = buttonSpacingDp,
                cornerRadiusDp = cornerRadiusDp,
                buttonTransparency = buttonTransparency,
                glassBlurDp = glassBlurDp,
                glowIntensity = glowIntensity,
                backgroundStyle = runCatching { RemoteBackgroundStyle.valueOf(backgroundStyle) }.getOrDefault(RemoteBackgroundStyle.AMOLED_BLACK),
                accentColorHex = accentColorHex,
                iconSizeScale = iconSizeScale,
                showLabels = showLabels,
                dpadScale = dpadScale,
            ).sanitized(),
            slotOrder = order,
            updatedAtMs = updatedAtMs,
        )
    }

    private fun CustomButtonDefinition.toEntity(): CustomButtonEntity = CustomButtonEntity(
        id = id,
        profileId = profileId,
        name = name,
        label = label,
        icon = icon.name,
        colorHex = colorHex,
        sizeScale = sizeScale,
        shape = shape.name,
        positionOrder = positionOrder,
        tapAction = tapAction.name,
        tapAppPackage = tapAppPackage,
        longPressAction = longPressAction.name,
        longPressAppPackage = longPressAppPackage,
    )

    private fun CustomButtonEntity.toDomain(): CustomButtonDefinition = CustomButtonDefinition(
        id = id,
        profileId = profileId,
        name = name,
        label = label,
        icon = runCatching { CustomButtonIcon.valueOf(icon) }.getOrDefault(CustomButtonIcon.BOLT),
        colorHex = colorHex,
        sizeScale = sizeScale,
        shape = runCatching { CustomButtonShape.valueOf(shape) }.getOrDefault(CustomButtonShape.ROUNDED),
        positionOrder = positionOrder,
        tapAction = runCatching { CustomButtonAction.valueOf(tapAction) }.getOrDefault(CustomButtonAction.MENU),
        tapAppPackage = tapAppPackage,
        longPressAction = runCatching { CustomButtonAction.valueOf(longPressAction) }.getOrDefault(CustomButtonAction.NONE),
        longPressAppPackage = longPressAppPackage,
    )

    private fun WidgetConfigEntity.toDomain(): WidgetInstanceConfig = WidgetInstanceConfig(
        appWidgetId = appWidgetId,
        widgetType = runCatching { WidgetType.valueOf(widgetType) }.getOrDefault(WidgetType.MINI_REMOTE),
        appearance = runCatching { WidgetAppearance.valueOf(appearance) }.getOrDefault(WidgetAppearance.DARK),
        accentColorHex = accentColorHex,
        selectedButtons = selectedButtonsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        selectedAppPackages = selectedAppPackagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
    )
}
