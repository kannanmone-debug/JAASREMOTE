package com.example.jaasremote.ui.screens.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaasremote.domain.model.InputCustomAction
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.InputStudioProfile
import com.example.jaasremote.domain.model.KeyboardLayoutType
import com.example.jaasremote.domain.model.MacroStep
import com.example.jaasremote.domain.model.MacroStepAction
import com.example.jaasremote.domain.model.MacroTemplate
import com.example.jaasremote.domain.model.MacroTemplates
import com.example.jaasremote.domain.model.MouseModeType
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasTheme
import kotlin.math.roundToInt

private val KEY_COLOR_SWATCHES = listOf("#1F2430", "#1B2A4A", "#232030", "#16302B", "#30221A", "#FFFFFF")

@Composable
fun InputStudioSettingsScreen(
    onBack: () -> Unit,
    viewModel: InputStudioViewModel = hiltViewModel(),
) {
    val colors = JaasTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Profiles", "Keyboard", "Mouse", "Keys")
    val sortedCustomButtons by remember(uiState.activeProfile.customButtons) {
        derivedStateOf { uiState.activeProfile.customButtons.sortedBy { it.orderIndex } }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<InputStudioProfile?>(null) }
    var editButtonTarget by remember { mutableStateOf<InputCustomButton?>(null) }
    var showNewButtonDialog by remember { mutableStateOf(false) }
    var showNewMacroDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.buttonSurface)
                            .border(1.dp, colors.buttonBorder, CircleShape)
                            .testTag("studio_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Keyboard & Mouse Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Active: ${uiState.activeProfile.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent,
                        )
                    }
                    IconButton(
                        onClick = viewModel::restoreDefaults,
                        modifier = Modifier.size(48.dp).testTag("studio_restore_defaults"),
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = "Restore defaults", tint = colors.textSecondary)
                    }
                }

                // Equal-width segmented tab row (zero right-edge clipping at 360dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = idx == selectedTab
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.accent else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.accent else colors.buttonBorder, RoundedCornerShape(14.dp))
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("studio_tab_${if (label == "Keys") "custom_keys" else label.lowercase()}"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onAccent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Sticky Live Preview for Keyboard & Mouse Studio tabs
                if (selectedTab == 1) {
                    LiveKeycapPreviewCard(
                        profile = uiState.activeProfile,
                    )
                } else if (selectedTab == 2) {
                    LiveTrackpadPreviewCard(
                        profile = uiState.activeProfile,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (selectedTab) {
                        0 -> ProfilesTab(
                            profiles = uiState.profiles,
                            activeId = uiState.activeProfile.id,
                            onSelect = viewModel::selectProfile,
                            onCreate = { showCreateDialog = true },
                            onDuplicate = { p -> viewModel.duplicateProfile(p.id, "${p.name} Copy") },
                            onRename = { p -> renameTarget = p },
                            onSetDefault = { p -> viewModel.setDefaultProfile(p.id) },
                            onDelete = { p -> viewModel.deleteProfile(p.id) },
                        )

                        1 -> KeyboardTab(
                            profile = uiState.activeProfile,
                            onSelectLayout = viewModel::setKeyboardLayout,
                            onUpdate = viewModel::updateKeyboardConfig,
                        )

                        2 -> MouseTab(
                            profile = uiState.activeProfile,
                            onSelectMode = viewModel::setMouseMode,
                            onUpdate = viewModel::updateMouseConfig,
                        )

                        3 -> CustomKeysTab(
                            buttons = sortedCustomButtons,
                            onAdd = { showNewButtonDialog = true },
                            onAddMacro = { showNewMacroDialog = true },
                            onEdit = { editButtonTarget = it },
                            onRemove = viewModel::removeCustomButton,
                            onMoveUp = { viewModel.moveCustomButton(it.id, -1) },
                            onMoveDown = { viewModel.moveCustomButton(it.id, +1) },
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showCreateDialog) {
        NamePromptDialog(
            title = "New Input Profile",
            initialName = "My Setup",
            confirmLabel = "Create",
            onConfirm = { name ->
                showCreateDialog = false
                viewModel.createProfile(name)
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    renameTarget?.let { target ->
        NamePromptDialog(
            title = "Rename Profile",
            initialName = target.name,
            confirmLabel = "Save",
            onConfirm = { name ->
                renameTarget = null
                viewModel.renameProfile(target.id, name)
            },
            onDismiss = { renameTarget = null },
        )
    }

    if (showNewButtonDialog || showNewMacroDialog || editButtonTarget != null) {
        val defaultInitial = if (showNewMacroDialog) {
            InputCustomButton(
                id = "",
                label = MacroTemplates.MUTE_THEN_PAUSE.name,
                iconName = "Bolt",
                macroSteps = MacroTemplates.MUTE_THEN_PAUSE.steps,
            )
        } else {
            InputCustomButton(id = "", label = "New Button")
        }
        CustomButtonEditorDialog(
            initial = editButtonTarget ?: defaultInitial,
            apps = uiState.favoriteApps,
            startAsMacro = showNewMacroDialog || editButtonTarget?.isMacro == true,
            onSave = { btn ->
                showNewButtonDialog = false
                showNewMacroDialog = false
                editButtonTarget = null
                viewModel.addOrUpdateCustomButton(btn)
            },
            onDismiss = {
                showNewButtonDialog = false
                showNewMacroDialog = false
                editButtonTarget = null
            },
        )
    }
}

@Composable
private fun ProfilesTab(
    profiles: List<InputStudioProfile>,
    activeId: String,
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    onDuplicate: (InputStudioProfile) -> Unit,
    onRename: (InputStudioProfile) -> Unit,
    onSetDefault: (InputStudioProfile) -> Unit,
    onDelete: (InputStudioProfile) -> Unit,
) {
    val colors = JaasTheme.colors
    Button(
        onClick = onCreate,
        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_create_profile_button"),
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Create Custom Profile")
    }

    profiles.forEach { profile ->
        val selected = profile.id == activeId
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(if (selected) colors.accent.copy(alpha = 0.12f) else colors.surface)
                .border(1.2.dp, if (selected) colors.accent else colors.buttonBorder, RoundedCornerShape(18.dp))
                .clickable { onSelect(profile.id) }
                .padding(14.dp)
                .testTag("studio_profile_card_${profile.id}"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (profile.isBuiltIn) {
                            BadgePill("Built-in")
                        }
                        if (profile.isDefault) {
                            BadgePill("Default", accent = true)
                        }
                    }
                    Text(
                        text = "${profile.activeKeyboardLayout.shortLabel} · ${profile.activeMouseMode.shortLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = colors.accent)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { onDuplicate(profile) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = colors.textSecondary)
                }
                IconButton(onClick = { onRename(profile) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = colors.textSecondary)
                }
                IconButton(onClick = { onSetDefault(profile) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "Set default",
                        tint = if (profile.isDefault) colors.warning else colors.textSecondary,
                    )
                }
                if (!profile.isBuiltIn) {
                    IconButton(onClick = { onDelete(profile) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardTab(
    profile: InputStudioProfile,
    onSelectLayout: (KeyboardLayoutType) -> Unit,
    onUpdate: ((com.example.jaasremote.domain.model.KeyboardCustomizationConfig) -> com.example.jaasremote.domain.model.KeyboardCustomizationConfig) -> Unit,
) {
    val colors = JaasTheme.colors
    val cfg = profile.keyboardConfig.sanitized()
    var tintExpanded by remember { mutableStateOf(false) }
    var essentialsExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    StudioCard("Default Keyboard Layout") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KeyboardLayoutType.entries.forEach { layout ->
                val selected = layout == profile.activeKeyboardLayout
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) colors.accent else colors.surfaceElevated)
                        .border(1.dp, if (selected) colors.accent else colors.buttonBorder, RoundedCornerShape(12.dp))
                        .clickable { onSelectLayout(layout) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        layout.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.onAccent else colors.textPrimary,
                    )
                }
            }
        }
    }

    StudioAccordionCard(
        title = "Key Tint",
        subtitle = "Swatch ${cfg.keyColorHex}",
        icon = Icons.Rounded.Palette,
        expanded = tintExpanded,
        onToggle = { tintExpanded = !tintExpanded },
        testTag = "keyboard_tint_toggle",
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KEY_COLOR_SWATCHES.forEach { hex ->
                val swatchColor = parseAccentColor(hex) ?: colors.buttonSurface
                val selected = cfg.keyColorHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) colors.accent else colors.buttonBorder, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .clickable { onUpdate { it.copy(keyColorHex = hex) } },
                )
            }
        }
    }

    StudioAccordionCard(
        title = "Essential Controls",
        subtitle = "${cfg.keyHeightDp}dp height • ${cfg.fontSizeSp}sp • ${(cfg.transparency * 100).roundToInt()}% tint",
        icon = Icons.Rounded.Tune,
        expanded = essentialsExpanded,
        onToggle = { essentialsExpanded = !essentialsExpanded },
        testTag = "keyboard_essentials_toggle",
    ) {
        LabeledSlider("Key Height", "${cfg.keyHeightDp} dp", cfg.keyHeightDp.toFloat(), 36f..72f) { v ->
            onUpdate { it.copy(keyHeightDp = v.roundToInt()) }
        }
        LabeledSlider("Font Size", "${cfg.fontSizeSp} sp", cfg.fontSizeSp.toFloat(), 11f..24f) { v ->
            onUpdate { it.copy(fontSizeSp = v.roundToInt()) }
        }
        LabeledSlider("Transparency", "${(cfg.transparency * 100).roundToInt()}%", cfg.transparency, 0.35f..1.0f) { v ->
            onUpdate { it.copy(transparency = v) }
        }
    }

    StudioAccordionCard(
        title = "Advanced",
        subtitle = "${cfg.keySpacingDp}dp gap • ${cfg.cornerRadiusDp}dp rad • ${cfg.keyboardHeightDp}dp h",
        icon = Icons.Rounded.Tune,
        expanded = advancedExpanded,
        onToggle = { advancedExpanded = !advancedExpanded },
        testTag = "keyboard_advanced_toggle",
    ) {
        LabeledSlider("Key Spacing", "${cfg.keySpacingDp} dp", cfg.keySpacingDp.toFloat(), 2f..12f) { v ->
            onUpdate { it.copy(keySpacingDp = v.roundToInt()) }
        }
        LabeledSlider("Corner Radius", "${cfg.cornerRadiusDp} dp", cfg.cornerRadiusDp.toFloat(), 4f..24f) { v ->
            onUpdate { it.copy(cornerRadiusDp = v.roundToInt()) }
        }
        LabeledSlider("Keyboard Height", "${cfg.keyboardHeightDp} dp", cfg.keyboardHeightDp.toFloat(), 220f..480f) { v ->
            onUpdate { it.copy(keyboardHeightDp = v.roundToInt()) }
        }
        LabeledSlider("Icon Size Scale", "${String.format("%.1f", cfg.iconSizeScale)}x", cfg.iconSizeScale, 0.8f..1.4f) { v ->
            onUpdate { it.copy(iconSizeScale = v) }
        }
        LabeledSlider("Key Width Scale", "${String.format("%.2f", cfg.keyWidthScale)}x", cfg.keyWidthScale, 0.8f..1.35f) { v ->
            onUpdate { it.copy(keyWidthScale = v) }
        }
    }
}

@Composable
private fun MouseTab(
    profile: InputStudioProfile,
    onSelectMode: (MouseModeType) -> Unit,
    onUpdate: ((com.example.jaasremote.domain.model.MouseCustomizationConfig) -> com.example.jaasremote.domain.model.MouseCustomizationConfig) -> Unit,
) {
    val colors = JaasTheme.colors
    val cfg = profile.mouseConfig.sanitized()
    var essentialsExpanded by remember { mutableStateOf(false) }
    var gesturesExpanded by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(false) }

    val gestureSummary = buildList {
        if (cfg.leftHandedMode) add("Left-Hand")
        if (cfg.tapToClick) add("Tap")
        if (cfg.twoFingerScroll) add("2F Scroll")
        if (cfg.holdToDrag) add("Drag")
    }.ifEmpty { listOf("None") }.joinToString(" • ")

    StudioCard("Default Mouse Mode") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MouseModeType.entries.forEach { mode ->
                val selected = mode == profile.activeMouseMode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) colors.accent else colors.surfaceElevated)
                        .border(1.dp, if (selected) colors.accent else colors.buttonBorder, RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        mode.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.onAccent else colors.textPrimary,
                    )
                }
            }
        }
    }

    StudioAccordionCard(
        title = "Essential Controls",
        subtitle = "${String.format("%.1f", cfg.pointerSensitivity)}× ptr • ${String.format("%.1f", cfg.scrollSpeed)}× scroll • ${(cfg.pointerAcceleration * 100).roundToInt()}% accel",
        icon = Icons.Rounded.Mouse,
        expanded = essentialsExpanded,
        onToggle = { essentialsExpanded = !essentialsExpanded },
        testTag = "mouse_essentials_toggle",
    ) {
        LabeledSlider("Scroll Speed", "${String.format("%.2f", cfg.scrollSpeed)}x", cfg.scrollSpeed, 0.4f..2.5f) { v ->
            onUpdate { it.copy(scrollSpeed = v) }
        }
        LabeledSlider("Pointer Sensitivity", "${String.format("%.2f", cfg.pointerSensitivity)}x", cfg.pointerSensitivity, 0.4f..2.5f) { v ->
            onUpdate { it.copy(pointerSensitivity = v) }
        }
        LabeledSlider("Acceleration", "${(cfg.pointerAcceleration * 100).roundToInt()}%", cfg.pointerAcceleration, 0f..1f) { v ->
            onUpdate { it.copy(pointerAcceleration = v) }
        }
    }

    StudioAccordionCard(
        title = "Mouse Gestures",
        subtitle = gestureSummary,
        icon = Icons.Rounded.TouchApp,
        expanded = gesturesExpanded,
        onToggle = { gesturesExpanded = !gesturesExpanded },
        testTag = "mouse_gestures_toggle",
    ) {
        StudioToggle("Left-Handed Mode", cfg.leftHandedMode) { checked ->
            onUpdate { it.copy(leftHandedMode = checked) }
        }
        HorizontalDivider(color = colors.divider)
        StudioToggle("Tap to Click", cfg.tapToClick) { checked ->
            onUpdate { it.copy(tapToClick = checked) }
        }
        HorizontalDivider(color = colors.divider)
        StudioToggle("Two-Finger Scroll", cfg.twoFingerScroll) { checked ->
            onUpdate { it.copy(twoFingerScroll = checked) }
        }
        HorizontalDivider(color = colors.divider)
        StudioToggle("Hold-to-Drag", cfg.holdToDrag) { checked ->
            onUpdate { it.copy(holdToDrag = checked) }
        }
    }

    StudioAccordionCard(
        title = "Advanced",
        subtitle = "${(cfg.touchpadSizeFraction * 100).roundToInt()}% pad • ${cfg.clickAreaHeightDp}dp bar • ${cfg.buttonSpacingDp}dp gap",
        icon = Icons.Rounded.Tune,
        expanded = advancedExpanded,
        onToggle = { advancedExpanded = !advancedExpanded },
        testTag = "mouse_advanced_toggle",
    ) {
        LabeledSlider("Touchpad Size", "${(cfg.touchpadSizeFraction * 100).roundToInt()}%", cfg.touchpadSizeFraction, 0.40f..0.90f) { v ->
            onUpdate { it.copy(touchpadSizeFraction = v) }
        }
        LabeledSlider("Precision Scale", "${(cfg.precisionScale * 100).roundToInt()}%", cfg.precisionScale, 0.15f..0.70f) { v ->
            onUpdate { it.copy(precisionScale = v) }
        }
        LabeledSlider("Joystick Dead Zone", "${(cfg.joystickDeadZone * 100).roundToInt()}%", cfg.joystickDeadZone, 0.05f..0.40f) { v ->
            onUpdate { it.copy(joystickDeadZone = v) }
        }
        LabeledSlider("Click Area Height", "${cfg.clickAreaHeightDp} dp", cfg.clickAreaHeightDp.toFloat(), 48f..76f) { v ->
            onUpdate { it.copy(clickAreaHeightDp = v.roundToInt()) }
        }
        LabeledSlider("Button Spacing", "${cfg.buttonSpacingDp} dp", cfg.buttonSpacingDp.toFloat(), 4f..18f) { v ->
            onUpdate { it.copy(buttonSpacingDp = v.roundToInt()) }
        }
    }
}

@Composable
private fun CustomKeysTab(
    buttons: List<InputCustomButton>,
    onAdd: () -> Unit,
    onAddMacro: () -> Unit,
    onEdit: (InputCustomButton) -> Unit,
    onRemove: (String) -> Unit,
    onMoveUp: (InputCustomButton) -> Unit,
    onMoveDown: (InputCustomButton) -> Unit,
) {
    val colors = JaasTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onAdd,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            modifier = Modifier.weight(1f).height(48.dp).testTag("studio_add_custom_btn"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Key", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onAddMacro,
            modifier = Modifier.weight(1f).height(48.dp).testTag("studio_add_macro_btn"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Macro", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    buttons.forEachIndexed { idx, btn ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.buttonBorder, RoundedCornerShape(16.dp))
                .clickable { onEdit(btn) }
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        btn.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (btn.isMacro) {
                        BadgePill("${btn.macroSteps.size} steps", accent = true)
                    }
                }
                Text(
                    text = if (btn.isMacro) {
                        "Macro: ${btn.macroSummary()}"
                    } else {
                        "Tap: ${btn.tapAction.label}" +
                            (if (btn.longPressAction != InputCustomAction.NONE) " · Hold: ${btn.longPressAction.label}" else "") +
                            (if (btn.doubleTapAction != InputCustomAction.NONE) " · 2x: ${btn.doubleTapAction.label}" else "")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { onMoveUp(btn) }, enabled = idx > 0, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.textSecondary)
            }
            IconButton(onClick = { onMoveDown(btn) }, enabled = idx < buttons.lastIndex, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.textSecondary)
            }
            IconButton(onClick = { onRemove(btn.id) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error)
            }
        }
    }
}

@Composable
private fun StudioCard(title: String, content: @Composable () -> Unit) {
    val colors = JaasTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val colors = JaasTheme.colors
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = colors.accent)
        }
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun LiveKeycapPreviewCard(profile: InputStudioProfile) {
    val colors = JaasTheme.colors
    val cfg = profile.keyboardConfig.sanitized()
    val customFill = if (!colors.isDark && cfg.keyColorHex.equals("#1F2430", ignoreCase = true)) {
        null
    } else {
        parseAccentColor(cfg.keyColorHex, colors.buttonSurface)
    }
    val keyFill = (customFill ?: colors.buttonSurface).copy(alpha = cfg.transparency)
    val keyFg = customFill?.let { JaasTheme.onColor(it) } ?: colors.textPrimary
    val radius = cfg.cornerRadiusDp.dp
    val shape = RoundedCornerShape(radius)
    val spacing = (cfg.keySpacingDp * if (cfg.keyWidthScale > 1.0f) {
        (1.0f - (cfg.keyWidthScale - 1.0f) * 1.1f).coerceIn(0.45f, 1.0f)
    } else 1.0f).coerceIn(2f, 14f).dp
    val keyHeight = (cfg.keyHeightDp * 0.86f).coerceIn(32f, 58f).dp
    val iconSize = (19f * cfg.iconSizeScale).coerceIn(14f, 28f).dp
    val widthFrac = cfg.keyWidthScale.coerceIn(0.82f, 1.0f)
    val cardHeight = (78f + (cfg.keyboardHeightDp - 220) * 0.14f).coerceIn(78f, 118f).dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("studio_live_keyboard_preview"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Live Keycap Preview",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Text(
                text = "${profile.activeKeyboardLayout.shortLabel} • ${cfg.keyHeightDp}dp",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = cardHeight - 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(widthFrac),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("Q" to 1f, "W" to 1f, "Space" to 1.9f).forEach { (lbl, w) ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(w)
                            .height(keyHeight)
                            .clip(shape)
                            .background(keyFill)
                            .border(1.dp, colors.buttonBorder, shape),
                    ) {
                        Text(
                            text = lbl,
                            fontSize = (if (lbl == "Space") cfg.fontSizeSp * 0.85f else cfg.fontSizeSp.toFloat()).sp,
                            fontWeight = FontWeight.Medium,
                            color = keyFg,
                            maxLines = 1,
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(keyHeight)
                        .clip(shape)
                        .background(colors.accent)
                        .border(1.dp, colors.accent, shape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveTrackpadPreviewCard(profile: InputStudioProfile) {
    val colors = JaasTheme.colors
    val cfg = profile.mouseConfig.sanitized()
    val padHeight = (46f + 38f * ((cfg.touchpadSizeFraction - 0.40f) / 0.50f).coerceIn(0f, 1f)).dp
    val clickBarHeight = (cfg.clickAreaHeightDp * 0.60f).coerceIn(28f, 44f).dp
    val gap = (cfg.buttonSpacingDp * 0.60f).coerceIn(3f, 12f).dp
    val leftLabel = if (cfg.leftHandedMode) "Right" else "Left"
    val rightLabel = if (cfg.leftHandedMode) "Left" else "Right"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("studio_live_mouse_preview"),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Live Trackpad & Click Preview",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Text(
                text = "${profile.activeMouseMode.shortLabel} • ${String.format("%.1f", cfg.pointerSensitivity)}×",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(padHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceElevated)
                .border(1.dp, colors.buttonBorder, RoundedCornerShape(14.dp)),
        ) {
            Text(
                text = buildList {
                    if (cfg.tapToClick) add("Tap")
                    if (cfg.twoFingerScroll) add("2F Scroll")
                    if (cfg.holdToDrag) add("Drag")
                }.ifEmpty { listOf("Trackpad") }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            listOf(leftLabel to 1.2f, "Mid" to 0.8f, rightLabel to 1.2f).forEach { (lbl, w) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(w)
                        .height(clickBarHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.buttonSurface)
                        .border(1.dp, colors.buttonBorder, RoundedCornerShape(10.dp)),
                ) {
                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StudioAccordionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val colors = JaasTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(20.dp))
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (expanded) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (expanded) colors.accent else colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!expanded) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.textSecondary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(color = colors.divider)
                content()
            }
        }
    }
}

@Composable
private fun StudioToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onChange(!checked) },
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                checkedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun BadgePill(text: String, accent: Boolean = false) {
    val colors = JaasTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (accent) colors.accent.copy(alpha = 0.2f) else colors.surfaceElevated)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = if (accent) colors.accent else colors.textSecondary)
    }
}

@Composable
private fun NamePromptDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Profile Name") },
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun CustomButtonEditorDialog(
    initial: InputCustomButton,
    apps: List<TvAppItem>,
    startAsMacro: Boolean = initial.isMacro,
    onSave: (InputCustomButton) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JaasTheme.colors
    var label by remember(initial) { mutableStateOf(initial.label) }
    var isMacroMode by remember(initial, startAsMacro) { mutableStateOf(startAsMacro || initial.isMacro) }
    var tapAction by remember(initial) { mutableStateOf(initial.tapAction) }
    var longAction by remember(initial) { mutableStateOf(initial.longPressAction) }
    var doubleAction by remember(initial) { mutableStateOf(initial.doubleTapAction) }
    var appPkg by remember(initial) { mutableStateOf(initial.targetAppPackage) }
    var macroSteps by remember(initial) {
        mutableStateOf(
            if (initial.isMacro) initial.macroSteps else MacroTemplates.MUTE_THEN_PAUSE.steps,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initial.id.isBlank() && isMacroMode -> "New Macro"
                    initial.id.isBlank() -> "Add Custom Key"
                    isMacroMode -> "Edit Macro"
                    else -> "Edit Custom Key"
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text("Label") },
                    modifier = Modifier.fillMaxWidth().testTag("custom_key_label_input"),
                )

                // Single Key vs Macro (2–5 steps) toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(false to "Single Key", true to "Macro (2–5)").forEach { (macro, text) ->
                        val active = isMacroMode == macro
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accent else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.accent else colors.buttonBorder, RoundedCornerShape(12.dp))
                                .clickable { isMacroMode = macro }
                                .padding(horizontal = 8.dp)
                                .testTag(if (macro) "custom_mode_macro" else "custom_mode_single"),
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.onAccent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (!isMacroMode) {
                    ActionPickerDropdown("Single Tap", tapAction) { tapAction = it }
                    ActionPickerDropdown("Long Press", longAction) { longAction = it }
                    ActionPickerDropdown("Double Tap", doubleAction) { doubleAction = it }
                    if (tapAction.isLaunchApp || longAction.isLaunchApp || doubleAction.isLaunchApp) {
                        AppPickerDropdown(apps, appPkg) { appPkg = it }
                    }
                } else {
                    Text(
                        text = "Quick Templates",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MacroTemplates.ALL.forEachIndexed { idx, template: MacroTemplate ->
                            OutlinedButton(
                                onClick = {
                                    macroSteps = template.steps
                                    if (label.isBlank() || label == "New Button" || MacroTemplates.ALL.any { it.name == label }) {
                                        label = template.name
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("macro_template_$idx"),
                            ) {
                                Text(
                                    text = template.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.divider)

                    macroSteps.forEachIndexed { index, step ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.buttonBorder, RoundedCornerShape(14.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Step ${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accent,
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val copy = macroSteps.toMutableList()
                                                val item = copy.removeAt(index)
                                                copy.add(index - 1, item)
                                                macroSteps = copy
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move step up", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (index < macroSteps.lastIndex) {
                                                val copy = macroSteps.toMutableList()
                                                val item = copy.removeAt(index)
                                                copy.add(index + 1, item)
                                                macroSteps = copy
                                            }
                                        },
                                        enabled = index < macroSteps.lastIndex,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move step down", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (macroSteps.size > MacroStep.MIN_STEPS) {
                                                macroSteps = macroSteps.toMutableList().also { it.removeAt(index) }
                                            }
                                        },
                                        enabled = macroSteps.size > MacroStep.MIN_STEPS,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove step", tint = colors.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            MacroActionPickerDropdown(
                                selected = step.action,
                                onSelect = { newAction ->
                                    macroSteps = macroSteps.toMutableList().also {
                                        it[index] = step.copy(
                                            action = newAction,
                                            text = if (newAction.isText) step.text else "",
                                        )
                                    }
                                },
                            )

                            if (step.action.isText) {
                                OutlinedTextField(
                                    value = step.text,
                                    onValueChange = { txt ->
                                        macroSteps = macroSteps.toMutableList().also {
                                            it[index] = step.copy(text = txt.take(80))
                                        }
                                    },
                                    singleLine = true,
                                    label = { Text("Text to send") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            if (index < macroSteps.lastIndex) {
                                LabeledSlider(
                                    label = "Delay after step",
                                    valueText = "${step.delayAfterMs} ms",
                                    value = step.delayAfterMs.toFloat(),
                                    range = MacroStep.MIN_DELAY_MS.toFloat()..MacroStep.MAX_DELAY_MS.toFloat(),
                                ) { raw ->
                                    val snapped = ((raw / 50f).roundToInt() * 50L)
                                        .coerceIn(MacroStep.MIN_DELAY_MS, MacroStep.MAX_DELAY_MS)
                                    macroSteps = macroSteps.toMutableList().also {
                                        it[index] = step.copy(delayAfterMs = snapped)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (macroSteps.size < MacroStep.MAX_STEPS) {
                                macroSteps = macroSteps + MacroStep(
                                    action = MacroStepAction.OK,
                                    delayAfterMs = MacroStep.DEFAULT_DELAY_MS,
                                )
                            }
                        },
                        enabled = macroSteps.size < MacroStep.MAX_STEPS,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("macro_add_step_btn"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Step (${macroSteps.size}/${MacroStep.MAX_STEPS})")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isMacroMode || macroSteps.size in MacroStep.MIN_STEPS..MacroStep.MAX_STEPS,
                onClick = {
                    val savedSteps = if (isMacroMode) {
                        macroSteps.take(MacroStep.MAX_STEPS).map { it.sanitized() }
                    } else {
                        emptyList()
                    }
                    onSave(
                        initial.copy(
                            label = label.trim().ifBlank { if (isMacroMode) "Macro" else "Custom" },
                            tapAction = tapAction,
                            longPressAction = longAction,
                            doubleTapAction = doubleAction,
                            targetAppPackage = appPkg,
                            macroSteps = savedSteps,
                        ),
                    )
                },
                modifier = Modifier.testTag("custom_key_save_btn"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun MacroActionPickerDropdown(
    selected: MacroStepAction,
    onSelect: (MacroStepAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)) {
            Text("Action: ${selected.label}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MacroStepAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        expanded = false
                        onSelect(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun ActionPickerDropdown(
    label: String,
    selected: InputCustomAction,
    onSelect: (InputCustomAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$label: ${selected.label}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            InputCustomAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        expanded = false
                        onSelect(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun AppPickerDropdown(
    apps: List<TvAppItem>,
    selectedPkg: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = apps.firstOrNull { it.packageName == selectedPkg }?.effectiveLabel ?: "Select TV App"
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("App: $selectedLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            apps.forEach { app ->
                DropdownMenuItem(
                    text = { Text(app.effectiveLabel) },
                    onClick = {
                        expanded = false
                        onSelect(app.packageName)
                    },
                )
            }
        }
    }
}
