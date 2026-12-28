package com.example.jaasremote.data.repository

import com.example.jaasremote.data.db.InputProfileEntity
import com.example.jaasremote.data.db.InputStudioDao
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.domain.model.InputCustomAction
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.InputStudioProfile
import com.example.jaasremote.domain.model.KeyboardCustomizationConfig
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.MacroStep
import com.example.jaasremote.domain.model.MacroStepAction
import com.example.jaasremote.domain.model.MouseCustomizationConfig
import com.example.jaasremote.domain.model.MouseModeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room + DataStore repository for Keyboard & Mouse Studio profiles.
 * Protects built-in profiles from deletion while persisting full customization locally.
 */
@Singleton
class InputStudioRepository @Inject constructor(
    private val dao: InputStudioDao,
    private val preferencesStore: JaasPreferencesStore,
) {
    val profilesFlow: Flow<List<InputStudioProfile>> = dao.observeProfiles().map { list ->
        if (list.isEmpty()) InputStudioProfile.builtInDefaults()
        else list.map { it.toDomain() }
    }

    val activeProfileIdFlow: Flow<String> = preferencesStore.activeInputProfileIdFlow.distinctUntilChanged()

    val activeProfileFlow: Flow<InputStudioProfile> = combine(
        profilesFlow,
        activeProfileIdFlow,
    ) { profiles, activeId ->
        profiles.firstOrNull { it.id == activeId }
            ?: profiles.firstOrNull { it.isDefault }
            ?: profiles.first()
    }.distinctUntilChanged()

    suspend fun ensureBuiltInSeeded() = withContext(Dispatchers.IO) {
        if (dao.getProfileCount() == 0) {
            val now = System.currentTimeMillis()
            dao.insertIfAbsent(InputStudioProfile.builtInDefaults(now).map { it.toEntity() })
        }
    }

    suspend fun selectProfile(profileId: String) = withContext(Dispatchers.IO) {
        ensureBuiltInSeeded()
        if (dao.getProfileById(profileId) != null) {
            preferencesStore.setActiveInputProfileId(profileId)
        }
    }

    suspend fun saveProfile(profile: InputStudioProfile) = withContext(Dispatchers.IO) {
        ensureBuiltInSeeded()
        val sanitized = profile.copy(
            name = profile.name.trim().ifBlank { "Custom Input" }.take(40),
            keyboardConfig = profile.keyboardConfig.sanitized(),
            mouseConfig = profile.mouseConfig.sanitized(),
            customButtons = profile.customButtons
                .sortedBy { it.orderIndex }
                .mapIndexed { idx, btn ->
                    btn.copy(
                        orderIndex = idx,
                        macroSteps = btn.macroSteps
                            .take(MacroStep.MAX_STEPS)
                            .map { it.sanitized() },
                    )
                },
            updatedAtMs = System.currentTimeMillis(),
        )
        dao.upsertProfile(sanitized.toEntity())
    }

    suspend fun createProfile(
        name: String,
        base: InputStudioProfile? = null,
        selectImmediately: Boolean = true,
    ): InputStudioProfile = withContext(Dispatchers.IO) {
        ensureBuiltInSeeded()
        val source = base ?: InputStudioProfile.builtInDefaults().first()
        val created = source.copy(
            id = "input_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            name = name.trim().ifBlank { "Custom Studio" }.take(40),
            isDefault = false,
            isBuiltIn = false,
            updatedAtMs = System.currentTimeMillis(),
        )
        dao.upsertProfile(created.toEntity())
        if (selectImmediately) {
            preferencesStore.setActiveInputProfileId(created.id)
        }
        created
    }

    suspend fun duplicateProfile(sourceId: String, newName: String): InputStudioProfile? =
        withContext(Dispatchers.IO) {
            ensureBuiltInSeeded()
            val src = dao.getProfileById(sourceId)?.toDomain() ?: return@withContext null
            createProfile(newName.ifBlank { "${src.name} Copy" }, base = src, selectImmediately = true)
        }

    suspend fun renameProfile(profileId: String, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return@withContext
        val existing = dao.getProfileById(profileId) ?: return@withContext
        dao.upsertProfile(existing.copy(name = clean, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun setDefaultProfile(profileId: String) = withContext(Dispatchers.IO) {
        ensureBuiltInSeeded()
        if (dao.getProfileById(profileId) != null) {
            dao.setDefaultProfile(profileId)
        }
    }

    suspend fun deleteProfile(profileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        ensureBuiltInSeeded()
        val existing = dao.getProfileById(profileId)
            ?: return@withContext Result.failure(IllegalArgumentException("Profile not found."))
        if (existing.isBuiltIn) {
            return@withContext Result.failure(
                IllegalStateException("Built-in profiles are protected and cannot be deleted."),
            )
        }
        dao.deleteProfile(profileId)
        val remaining = dao.getProfilesOnce()
        val fallback = remaining.firstOrNull { it.isDefault } ?: remaining.firstOrNull()
        if (fallback != null) {
            if (existing.isDefault) dao.setDefaultProfile(fallback.id)
            preferencesStore.setActiveInputProfileId(fallback.id)
        }
        Result.success(Unit)
    }

    suspend fun restoreProfileDefaults(profileId: String) = withContext(Dispatchers.IO) {
        ensureBuiltInSeeded()
        val existing = dao.getProfileById(profileId)?.toDomain() ?: return@withContext
        val template = InputStudioProfile.builtInDefaults().firstOrNull { it.id == profileId }
            ?: InputStudioProfile.builtInDefaults().first()
        saveProfile(
            existing.copy(
                activeKeyboardLayout = template.activeKeyboardLayout,
                activeMouseMode = template.activeMouseMode,
                keyboardConfig = template.keyboardConfig,
                mouseConfig = template.mouseConfig,
                customButtons = template.customButtons,
            ),
        )
    }

    // --- JSON serialization helpers (org.json, zero extra deps) ---
    private fun InputStudioProfile.toEntity(): InputProfileEntity = InputProfileEntity(
        id = id,
        name = name,
        isDefault = isDefault,
        isBuiltIn = isBuiltIn,
        activeKeyboardLayout = activeKeyboardLayout.name,
        activeMouseMode = activeMouseMode.name,
        keyboardConfigJson = encodeKb(keyboardConfig),
        mouseConfigJson = encodeMouse(mouseConfig),
        customButtonsJson = encodeButtons(customButtons),
        updatedAtMs = updatedAtMs,
    )

    private fun InputProfileEntity.toDomain(): InputStudioProfile = InputStudioProfile(
        id = id,
        name = name,
        isDefault = isDefault,
        isBuiltIn = isBuiltIn,
        activeKeyboardLayout = runCatching { KeyboardLayoutType.valueOf(activeKeyboardLayout) }
            .getOrDefault(KeyboardLayoutType.FULL_QWERTY),
        activeMouseMode = runCatching { MouseModeType.valueOf(activeMouseMode) }
            .getOrDefault(MouseModeType.STANDARD_TOUCH),
        keyboardConfig = decodeKb(keyboardConfigJson),
        mouseConfig = decodeMouse(mouseConfigJson),
        customButtons = decodeButtons(customButtonsJson),
        updatedAtMs = updatedAtMs,
    )

    private fun encodeKb(c: KeyboardCustomizationConfig): String = JSONObject().apply {
        put("keyHeightDp", c.keyHeightDp)
        put("keyWidthScale", c.keyWidthScale.toDouble())
        put("keySpacingDp", c.keySpacingDp)
        put("fontSizeSp", c.fontSizeSp)
        put("cornerRadiusDp", c.cornerRadiusDp)
        put("transparency", c.transparency.toDouble())
        put("keyColorHex", c.keyColorHex)
        put("iconSizeScale", c.iconSizeScale.toDouble())
        put("keyboardHeightDp", c.keyboardHeightDp)
        put("preferLandscapeCompact", c.preferLandscapeCompact)
    }.toString()

    private fun decodeKb(json: String): KeyboardCustomizationConfig = runCatching {
        val o = JSONObject(json)
        KeyboardCustomizationConfig(
            keyHeightDp = o.optInt("keyHeightDp", 46),
            keyWidthScale = o.optDouble("keyWidthScale", 1.0).toFloat(),
            keySpacingDp = o.optInt("keySpacingDp", 4),
            fontSizeSp = o.optInt("fontSizeSp", 14),
            cornerRadiusDp = o.optInt("cornerRadiusDp", 10),
            transparency = o.optDouble("transparency", 0.90).toFloat(),
            keyColorHex = o.optString("keyColorHex", "#1F2430"),
            iconSizeScale = o.optDouble("iconSizeScale", 1.0).toFloat(),
            keyboardHeightDp = o.optInt("keyboardHeightDp", 310),
            preferLandscapeCompact = o.optBoolean("preferLandscapeCompact", false),
        ).sanitized()
    }.getOrDefault(KeyboardCustomizationConfig())

    private fun encodeMouse(c: MouseCustomizationConfig): String = JSONObject().apply {
        put("touchpadSizeFraction", c.touchpadSizeFraction.toDouble())
        put("pointerSensitivity", c.pointerSensitivity.toDouble())
        put("scrollSpeed", c.scrollSpeed.toDouble())
        put("clickAreaHeightDp", c.clickAreaHeightDp)
        put("buttonSpacingDp", c.buttonSpacingDp)
        put("pointerAcceleration", c.pointerAcceleration.toDouble())
        put("precisionScale", c.precisionScale.toDouble())
        put("joystickDeadZone", c.joystickDeadZone.toDouble())
        put("leftHandedMode", c.leftHandedMode)
        put("tapToClick", c.tapToClick)
        put("twoFingerScroll", c.twoFingerScroll)
        put("holdToDrag", c.holdToDrag)
    }.toString()

    private fun decodeMouse(json: String): MouseCustomizationConfig = runCatching {
        val o = JSONObject(json)
        MouseCustomizationConfig(
            touchpadSizeFraction = o.optDouble("touchpadSizeFraction", 0.65).toFloat(),
            pointerSensitivity = o.optDouble("pointerSensitivity", 1.1).toFloat(),
            scrollSpeed = o.optDouble("scrollSpeed", 1.0).toFloat(),
            clickAreaHeightDp = o.optInt("clickAreaHeightDp", 52),
            buttonSpacingDp = o.optInt("buttonSpacingDp", 8),
            pointerAcceleration = o.optDouble("pointerAcceleration", 0.35).toFloat(),
            precisionScale = o.optDouble("precisionScale", 0.35).toFloat(),
            joystickDeadZone = o.optDouble("joystickDeadZone", 0.16).toFloat(),
            leftHandedMode = o.optBoolean("leftHandedMode", false),
            tapToClick = o.optBoolean("tapToClick", true),
            twoFingerScroll = o.optBoolean("twoFingerScroll", true),
            holdToDrag = o.optBoolean("holdToDrag", true),
        ).sanitized()
    }.getOrDefault(MouseCustomizationConfig())

    private fun encodeButtons(list: List<InputCustomButton>): String {
        val arr = JSONArray()
        for (b in list) {
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("label", b.label)
                    put("iconName", b.iconName)
                    put("tapAction", b.tapAction.name)
                    put("longPressAction", b.longPressAction.name)
                    put("doubleTapAction", b.doubleTapAction.name)
                    b.targetAppPackage?.let { put("targetAppPackage", it) }
                    put("orderIndex", b.orderIndex)
                    if (b.macroSteps.isNotEmpty()) {
                        val stepsArr = JSONArray()
                        b.macroSteps.take(MacroStep.MAX_STEPS).forEach { rawStep ->
                            val step = rawStep.sanitized()
                            stepsArr.put(
                                JSONObject().apply {
                                    put("action", step.action.name)
                                    if (step.text.isNotEmpty()) put("text", step.text)
                                    put("delayAfterMs", step.delayAfterMs)
                                },
                            )
                        }
                        put("macroSteps", stepsArr)
                    }
                },
            )
        }
        return arr.toString()
    }

    private fun decodeButtons(json: String): List<InputCustomButton> = runCatching {
        val arr = JSONArray(json)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val steps = o.optJSONArray("macroSteps")?.let { stepsArr ->
                    buildList(stepsArr.length().coerceAtMost(MacroStep.MAX_STEPS)) {
                        for (s in 0 until stepsArr.length().coerceAtMost(MacroStep.MAX_STEPS)) {
                            val so = stepsArr.optJSONObject(s) ?: continue
                            val action = runCatching {
                                MacroStepAction.valueOf(so.optString("action"))
                            }.getOrNull() ?: continue
                            add(
                                MacroStep(
                                    action = action,
                                    text = so.optString("text", ""),
                                    delayAfterMs = so.optLong("delayAfterMs", MacroStep.DEFAULT_DELAY_MS),
                                ).sanitized(),
                            )
                        }
                    }
                }.orEmpty()
                add(
                    InputCustomButton(
                        id = o.optString("id", "cbtn_$i"),
                        label = o.optString("label", "Button"),
                        iconName = o.optString("iconName", "TouchApp"),
                        tapAction = runCatching { InputCustomAction.valueOf(o.optString("tapAction")) }
                            .getOrDefault(InputCustomAction.OK),
                        longPressAction = runCatching { InputCustomAction.valueOf(o.optString("longPressAction")) }
                            .getOrDefault(InputCustomAction.NONE),
                        doubleTapAction = runCatching { InputCustomAction.valueOf(o.optString("doubleTapAction")) }
                            .getOrDefault(InputCustomAction.NONE),
                        targetAppPackage = o.optString("targetAppPackage").takeIf { it.isNotBlank() },
                        orderIndex = o.optInt("orderIndex", i),
                        macroSteps = steps,
                    ),
                )
            }
        }
    }.getOrDefault(InputStudioProfile.defaultCustomMouseButtons())
}
