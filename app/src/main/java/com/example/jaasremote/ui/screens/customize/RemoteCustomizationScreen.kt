package com.example.jaasremote.ui.screens.customize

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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.RemoteBackgroundStyle
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.RemoteLayoutPreset
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.UiStyle
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.jaasremote.ui.components.iosLiquidGlassSurface
import com.example.jaasremote.ui.components.remoteAppearanceSurface
import com.example.jaasremote.ui.components.resolveCustomButtonIcon
import com.example.ui.theme.JaasExtendedColors
import com.example.ui.theme.JaasTheme
import kotlin.math.roundToInt

@Composable
fun RemoteCustomizationScreen(
    onBack: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    viewModel: RemoteCustomizationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val colors = JaasTheme.colors
    val profile = uiState.activeProfile
    val cfg = profile.customization.sanitized()
    val accent = JaasTheme.resolveAccent(cfg.accentColorHex, colors.accent)
    val onAccent = JaasTheme.onColor(accent)
    val classicStyleLabel = if (colors.isDark) "Classic AMOLED" else "Classic"
    val accentName = RemoteCustomizationConfig.ACCENT_PRESETS
        .firstOrNull { it.second.equals(cfg.accentColorHex, ignoreCase = true) }
        ?.first ?: cfg.accentColorHex

    // All 7 accordion sections collapsed by default for clean, scannable hierarchy
    var profilesExpanded by remember { mutableStateOf(false) }
    var themePresetExpanded by remember { mutableStateOf(false) }
    var backgroundExpanded by remember { mutableStateOf(false) }
    var dimensionsExpanded by remember { mutableStateOf(false) }
    var visibilityExpanded by remember { mutableStateOf(false) }
    var customButtonsExpanded by remember { mutableStateOf(false) }
    var quickTileExpanded by remember { mutableStateOf(false) }

    var showCreateProfile by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RemoteProfile?>(null) }
    var deleteProfileTarget by remember { mutableStateOf<RemoteProfile?>(null) }
    var editingButton by remember { mutableStateOf<CustomButtonDefinition?>(null) }
    var showNewButtonDialog by remember { mutableStateOf(false) }
    var deleteButtonTarget by remember { mutableStateOf<CustomButtonDefinition?>(null) }
    var confirmResetLayout by remember { mutableStateOf(false) }
    var confirmResetButtons by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.surface,
                    contentColor = colors.textPrimary,
                    actionColor = accent,
                    shape = RoundedCornerShape(16.dp),
                )
            }
        },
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
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            .testTag("customize_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_nav),
                            tint = colors.textPrimary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.p4_customize_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onOpenLayoutEditor,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_layout_editor_button"),
                    ) {
                        Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Layout", maxLines = 1)
                    }
                }

                // === STICKY LIVE REMOTE PREVIEW (reflects every slider, toggle, background, and accent live) ===
                LiveRemotePreviewCard(
                    profile = profile,
                    cfg = cfg,
                    customButtonCount = uiState.customButtons.size,
                    accent = accent,
                    onAccent = onAccent,
                    colors = colors,
                )

                // === SCROLLABLE ACCORDION STACK ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. Remote Profiles
                    CustomizeAccordionCard(
                        title = "Remote Profiles",
                        subtitle = "${profile.name} • ${if (profile.uiStyle == UiStyle.LIQUID_GLASS) "Liquid Glass" else classicStyleLabel}",
                        icon = Icons.Rounded.SettingsRemote,
                        accent = accent,
                        expanded = profilesExpanded,
                        onToggle = { profilesExpanded = !profilesExpanded },
                        testTag = "accordion_remote_profiles",
                    ) {
                        uiState.profiles.forEachIndexed { idx, p ->
                            val isActive = p.id == profile.id
                            var menuExpanded by remember(p.id) { mutableStateOf(false) }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isActive) {
                                            if (colors.isDark) accent.copy(alpha = 0.14f) else colors.accentContainer.copy(alpha = 0.7f)
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable { viewModel.selectProfile(p.id) }
                                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                    .testTag("profile_row_${p.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.SettingsRemote,
                                    contentDescription = null,
                                    tint = if (isActive) accent else colors.textSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (p.isDefault) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = "Default",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (p.uiStyle == UiStyle.LIQUID_GLASS) "Liquid Glass" else classicStyleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) accent else colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }

                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("profile_menu_${p.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Profile options",
                                            tint = colors.textSecondary,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Set as Default") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = if (p.isDefault) accent else colors.textSecondary,
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.setDefaultProfile(p.id)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Duplicate") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.duplicateProfile(p.id, "${p.name} Copy")
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Rename") },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Edit, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                renameTarget = p
                                            },
                                        )
                                        if (p.id != RemoteProfile.ID_STANDARD) {
                                            DropdownMenuItem(
                                                text = { Text("Delete", color = colors.error) },
                                                leadingIcon = {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.error)
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    deleteProfileTarget = p
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < uiState.profiles.lastIndex) HorizontalDivider(color = colors.divider)
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { showCreateProfile = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_profile_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Profile")
                        }
                    }

                    // 2. Theme & Layout Preset
                    CustomizeAccordionCard(
                        title = "Theme & Layout Preset",
                        subtitle = "${if (profile.uiStyle == UiStyle.LIQUID_GLASS) "Liquid Glass" else "Classic"} • ${cfg.layoutPreset.label}",
                        icon = Icons.Rounded.Palette,
                        accent = accent,
                        expanded = themePresetExpanded,
                        onToggle = { themePresetExpanded = !themePresetExpanded },
                        testTag = "accordion_theme_preset",
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            SelectableChip(
                                label = classicStyleLabel,
                                selected = profile.uiStyle == UiStyle.CLASSIC,
                                accent = accent,
                                onClick = { viewModel.setUiStyle(UiStyle.CLASSIC) },
                                modifier = Modifier.weight(1f),
                            )
                            SelectableChip(
                                label = "Liquid Glass",
                                selected = profile.uiStyle == UiStyle.LIQUID_GLASS,
                                accent = accent,
                                onClick = { viewModel.setUiStyle(UiStyle.LIQUID_GLASS) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RemoteLayoutPreset.entries.forEach { preset ->
                                SelectableChip(
                                    label = preset.label,
                                    selected = cfg.layoutPreset == preset,
                                    accent = accent,
                                    onClick = { viewModel.applyLayoutPreset(preset) },
                                    modifier = Modifier.testTag("preset_${preset.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    // 3. Background & Accent Color
                    CustomizeAccordionCard(
                        title = "Background & Accent Color",
                        subtitle = "${cfg.backgroundStyle.label} • $accentName",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = accent,
                        expanded = backgroundExpanded,
                        onToggle = { backgroundExpanded = !backgroundExpanded },
                        testTag = "accordion_background_accent",
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RemoteBackgroundStyle.entries.forEach { bg ->
                                SelectableChip(
                                    label = bg.label,
                                    selected = cfg.backgroundStyle == bg,
                                    accent = accent,
                                    onClick = { viewModel.updateCustomization { it.copy(backgroundStyle = bg) } },
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RemoteCustomizationConfig.ACCENT_PRESETS.forEach { (name, hex) ->
                                val swatch = parseAccentColor(hex)
                                val active = cfg.accentColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) (if (colors.isDark) Color.White else colors.textPrimary) else colors.buttonBorder,
                                            shape = CircleShape,
                                        )
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .clickable { viewModel.updateCustomization { it.copy(accentColorHex = hex) } }
                                        .testTag("accent_${name.lowercase()}"),
                                )
                            }
                        }
                    }

                    // 4. Dimensions & Liquid Glass Optics
                    CustomizeAccordionCard(
                        title = "Dimensions & Liquid Glass Optics",
                        subtitle = "${(cfg.buttonSizeScale * 100).toInt()}% size • ${cfg.buttonSpacingDp}dp gap • ${(cfg.buttonTransparency * 100).toInt()}% tint",
                        icon = Icons.Rounded.Tune,
                        accent = accent,
                        expanded = dimensionsExpanded,
                        onToggle = { dimensionsExpanded = !dimensionsExpanded },
                        testTag = "accordion_dimensions_optics",
                    ) {
                        TuneSlider(
                            label = "Button Size",
                            valueText = "${(cfg.buttonSizeScale * 100).toInt()}%",
                            value = cfg.buttonSizeScale,
                            range = 0.80f..1.30f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(buttonSizeScale = v) } },
                        )
                        TuneSlider(
                            label = "D-Pad Scale",
                            valueText = "${(cfg.dpadScale * 100).toInt()}%",
                            value = cfg.dpadScale,
                            range = 0.80f..1.20f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(dpadScale = v) } },
                        )
                        TuneSlider(
                            label = "Button Spacing",
                            valueText = "${cfg.buttonSpacingDp} dp",
                            value = cfg.buttonSpacingDp.toFloat(),
                            range = 6f..20f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(buttonSpacingDp = v.toInt()) } },
                        )
                        TuneSlider(
                            label = "Corner Radius",
                            valueText = "${cfg.cornerRadiusDp} dp",
                            value = cfg.cornerRadiusDp.toFloat(),
                            range = 8f..32f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(cornerRadiusDp = v.toInt()) } },
                        )
                        TuneSlider(
                            label = "Icon Size",
                            valueText = "${(cfg.iconSizeScale * 100).toInt()}%",
                            value = cfg.iconSizeScale,
                            range = 0.80f..1.30f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(iconSizeScale = v) } },
                        )
                        TuneSlider(
                            label = "Glass Transparency",
                            valueText = "${(cfg.buttonTransparency * 100).toInt()}%",
                            value = cfg.buttonTransparency,
                            range = 0.15f..0.90f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(buttonTransparency = v) } },
                        )
                        TuneSlider(
                            label = "Glass Blur Intensity",
                            valueText = "${cfg.glassBlurDp} dp",
                            value = cfg.glassBlurDp.toFloat(),
                            range = 8f..36f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(glassBlurDp = v.toInt()) } },
                        )
                        TuneSlider(
                            label = "Button Glow Intensity",
                            valueText = "${(cfg.glowIntensity * 100).toInt()}%",
                            value = cfg.glowIntensity,
                            range = 0f..1f,
                            accent = accent,
                            onValueChange = { v -> viewModel.updateCustomization { it.copy(glowIntensity = v) } },
                        )
                        ToggleLine(
                            label = "Show Button Labels",
                            checked = cfg.showLabels,
                            accent = accent,
                            onCheckedChange = { checked -> viewModel.updateCustomization { it.copy(showLabels = checked) } },
                        )
                    }

                    // 5. Button Groups & Visibility
                    val visibleCount = BuiltInButtonId.entries.count { cfg.isVisible(it) }
                    CustomizeAccordionCard(
                        title = "Button Groups & Visibility",
                        subtitle = "$visibleCount/${BuiltInButtonId.entries.size} visible",
                        icon = Icons.Rounded.Visibility,
                        accent = accent,
                        expanded = visibilityExpanded,
                        onToggle = { visibilityExpanded = !visibilityExpanded },
                        testTag = "accordion_button_visibility",
                    ) {
                        ToggleLine(
                            label = "D-Pad Wheel Group",
                            checked = cfg.dpadEnabled,
                            accent = accent,
                            onCheckedChange = { v -> viewModel.updateCustomization { it.copy(dpadEnabled = v, layoutPreset = RemoteLayoutPreset.CUSTOM) } },
                        )
                        ToggleLine(
                            label = "Navigation Row (Back · Home · Voice)",
                            checked = cfg.navRowEnabled,
                            accent = accent,
                            onCheckedChange = { v -> viewModel.updateCustomization { it.copy(navRowEnabled = v, layoutPreset = RemoteLayoutPreset.CUSTOM) } },
                        )
                        ToggleLine(
                            label = "Audio Row (Mute · Play · Volume)",
                            checked = cfg.audioRowEnabled,
                            accent = accent,
                            onCheckedChange = { v -> viewModel.updateCustomization { it.copy(audioRowEnabled = v, layoutPreset = RemoteLayoutPreset.CUSTOM) } },
                        )
                        HorizontalDivider(color = colors.divider)
                        BuiltInButtonId.entries.forEach { btnId ->
                            ToggleLine(
                                label = btnId.label,
                                checked = btnId !in cfg.hiddenButtons,
                                accent = accent,
                                onCheckedChange = { viewModel.toggleButtonVisibility(btnId) },
                            )
                        }
                    }

                    // 6. Custom Buttons
                    CustomizeAccordionCard(
                        title = "Custom Buttons",
                        subtitle = "${uiState.customButtons.size} custom",
                        icon = Icons.Rounded.Gamepad,
                        accent = accent,
                        expanded = customButtonsExpanded,
                        onToggle = { customButtonsExpanded = !customButtonsExpanded },
                        testTag = "accordion_custom_buttons",
                    ) {
                        if (uiState.customButtons.isEmpty()) {
                            Text(
                                "Create custom shortcut buttons wired directly to real TV actions or Favourite Apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        } else {
                            uiState.customButtons.forEachIndexed { idx, btn ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    val btnColor = JaasTheme.resolveAccent(btn.colorHex, accent)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(btnColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
                                            .border(1.dp, btnColor.copy(alpha = 0.55f), CircleShape),
                                    ) {
                                        Icon(resolveCustomButtonIcon(btn.icon), contentDescription = null, tint = btnColor, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(btn.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "Tap: ${btn.tapAction.label}" + if (btn.longPressAction.name != "NONE") " · Hold: ${btn.longPressAction.label}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { viewModel.moveCustomButton(btn.id, -1) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.moveCustomButton(btn.id, 1) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.duplicateCustomButton(btn) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { editingButton = btn }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleteButtonTarget = btn }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < uiState.customButtons.lastIndex) HorizontalDivider(color = colors.divider)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showNewButtonDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_custom_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Button")
                            }
                            if (uiState.customButtons.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { confirmResetButtons = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Reset")
                                }
                            }
                        }
                    }

                    // 7. Samsung Quick Settings Tile
                    CustomizeAccordionCard(
                        title = "Samsung Quick Settings Tile",
                        subtitle = "Quick Panel shortcut",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = accent,
                        expanded = quickTileExpanded,
                        onToggle = { quickTileExpanded = !quickTileExpanded },
                        testTag = "accordion_quick_tile",
                    ) {
                        Text(
                            stringResource(R.string.p4_tile_instructions),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }

                    // Restore Default Layout CTA
                    OutlinedButton(
                        onClick = { confirmResetLayout = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restore_default_layout_button"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Restore Default Layout for ${profile.name}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showCreateProfile) {
        ProfileNameDialog(
            title = "New Remote Profile",
            initialName = "",
            showCopyToggle = true,
            onConfirm = { name, copyCurrent ->
                showCreateProfile = false
                viewModel.createProfile(name, copyCurrent)
            },
            onDismiss = { showCreateProfile = false },
        )
    }

    renameTarget?.let { target ->
        ProfileNameDialog(
            title = "Rename Profile",
            initialName = target.name,
            showCopyToggle = false,
            onConfirm = { name, _ ->
                renameTarget = null
                viewModel.renameProfile(target.id, name)
            },
            onDismiss = { renameTarget = null },
        )
    }

    deleteProfileTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteProfileTarget = null },
            containerColor = colors.surface,
            title = { Text("Delete \"${target.name}\"?", color = colors.textPrimary) },
            text = { Text("This deletes the profile and its custom buttons. Your TV connection and P3 App Library stay untouched.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        deleteProfileTarget = null
                        viewModel.deleteProfile(target.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteProfileTarget = null }) { Text("Cancel") }
            },
        )
    }

    if (showNewButtonDialog || editingButton != null) {
        CustomButtonEditorDialog(
            profileId = profile.id,
            existing = editingButton,
            favoriteApps = uiState.tvApps,
            onSave = { btn ->
                viewModel.saveCustomButton(btn)
                showNewButtonDialog = false
                editingButton = null
            },
            onDelete = if (editingButton != null) { btn ->
                viewModel.deleteCustomButton(btn)
                editingButton = null
            } else null,
            onDismiss = {
                showNewButtonDialog = false
                editingButton = null
            },
        )
    }

    deleteButtonTarget?.let { btn ->
        AlertDialog(
            onDismissRequest = { deleteButtonTarget = null },
            containerColor = colors.surface,
            title = { Text("Delete \"${btn.name}\"?", color = colors.textPrimary) },
            text = { Text("Remove this custom button from ${profile.name}?", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        deleteButtonTarget = null
                        viewModel.deleteCustomButton(btn)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteButtonTarget = null }) { Text("Cancel") }
            },
        )
    }

    if (confirmResetLayout) {
        AlertDialog(
            onDismissRequest = { confirmResetLayout = false },
            containerColor = colors.surface,
            title = { Text("Restore Default Layout?", color = colors.textPrimary) },
            text = { Text("All built-in button visibility, order, sizing, and optics for \"${profile.name}\" will reset to defaults.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmResetLayout = false
                        viewModel.restoreDefaultLayout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetLayout = false }) { Text("Cancel") }
            },
        )
    }

    if (confirmResetButtons) {
        AlertDialog(
            onDismissRequest = { confirmResetButtons = false },
            containerColor = colors.surface,
            title = { Text("Reset Custom Buttons?", color = colors.textPrimary) },
            text = { Text("Remove all custom buttons created in \"${profile.name}\"?", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmResetButtons = false
                        viewModel.resetCustomButtons()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) { Text("Reset All") }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetButtons = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun LiveRemotePreviewCard(
    profile: RemoteProfile,
    cfg: RemoteCustomizationConfig,
    customButtonCount: Int,
    accent: Color,
    onAccent: Color,
    colors: JaasExtendedColors,
) {
    val isGlass = profile.uiStyle == UiStyle.LIQUID_GLASS
    val corner = (cfg.cornerRadiusDp * 0.45f).coerceIn(4f, 16f).dp
    val pillShape = RoundedCornerShape(corner)
    val gap = (cfg.buttonSpacingDp * 0.42f).coerceIn(3f, 9f).dp
    val iconSize = (14f * cfg.iconSizeScale).coerceIn(11f, 20f).dp
    val pillHeight = (26f * cfg.buttonSizeScale).coerceIn(21f, 35f).dp
    val dpadDiameter = (92f * cfg.dpadScale).coerceIn(72f, 112f).dp
    val cardShape = RoundedCornerShape(22.dp)

    val bgBrush = if (colors.isDark) {
        Brush.verticalGradient(colors = cfg.backgroundStyle.backdropColors())
    } else {
        Brush.verticalGradient(listOf(colors.background, colors.surfaceElevated))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(192.dp)
            .then(
                if (!colors.isDark) {
                    Modifier.shadow(4.dp, cardShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                } else {
                    Modifier
                },
            )
            .clip(cardShape)
            .background(bgBrush)
            .border(1.dp, colors.buttonBorder, cardShape)
            .testTag("live_remote_preview"),
    ) {
        // Subtle ambient glow halo reflecting glowIntensity & accent
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = (0.06f + 0.24f * cfg.glowIntensity).coerceIn(0.04f, 0.36f)),
                            Color.Transparent,
                        ),
                        center = Offset(520f, 180f),
                        radius = 460f,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Power + Live badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (cfg.isVisible(BuiltInButtonId.POWER)) {
                    PreviewMiniControl(
                        shape = CircleShape,
                        isGlass = isGlass,
                        cfg = cfg,
                        accent = colors.error,
                        tint = colors.error.copy(alpha = 0.20f),
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(iconSize),
                        )
                    }
                } else {
                    Spacer(Modifier.size(28.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = "${profile.name} • ${if (isGlass) "3D Glass" else "Classic"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Main mini remote controls + live D-Pad
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    // Keyboard + Apps row
                    if (cfg.isVisible(BuiltInButtonId.KEYBOARD_BAR) || cfg.isVisible(BuiltInButtonId.FAVORITES_STRIP)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            if (cfg.isVisible(BuiltInButtonId.KEYBOARD_BAR)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(pillHeight),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(iconSize * 0.9f))
                                        if (cfg.showLabels) {
                                            Text("Keys", fontSize = 10.sp, color = colors.textPrimary, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            if (cfg.isVisible(BuiltInButtonId.FAVORITES_STRIP)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(pillHeight),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.9f))
                                        if (cfg.showLabels) {
                                            Text("Apps", fontSize = 10.sp, color = colors.textPrimary, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Nav Row (Back, Home, Voice)
                    if (cfg.navRowEnabled && (cfg.isVisible(BuiltInButtonId.BACK) || cfg.isVisible(BuiltInButtonId.HOME) || cfg.isVisible(BuiltInButtonId.VOICE))) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            if (cfg.isVisible(BuiltInButtonId.BACK)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier.weight(1f).height(pillHeight),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(iconSize * 0.85f))
                                }
                            }
                            if (cfg.isVisible(BuiltInButtonId.HOME)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier.weight(1f).height(pillHeight),
                                ) {
                                    Icon(Icons.Rounded.Home, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(iconSize * 0.85f))
                                }
                            }
                            if (cfg.isVisible(BuiltInButtonId.VOICE)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier.weight(1f).height(pillHeight),
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = accent, modifier = Modifier.size(iconSize * 0.85f))
                                }
                            }
                        }
                    }

                    // Audio Row (Mute, Play/Pause, Volume)
                    if (cfg.audioRowEnabled && (cfg.isVisible(BuiltInButtonId.MUTE) || cfg.isVisible(BuiltInButtonId.PLAY_PAUSE) || cfg.isVisible(BuiltInButtonId.VOLUME_ROCKER))) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            if (cfg.isVisible(BuiltInButtonId.MUTE)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier.weight(1f).height(pillHeight),
                                ) {
                                    Icon(Icons.Rounded.VolumeOff, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(iconSize * 0.85f))
                                }
                            }
                            if (cfg.isVisible(BuiltInButtonId.PLAY_PAUSE)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier.weight(1f).height(pillHeight),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(iconSize * 0.85f))
                                }
                            }
                            if (cfg.isVisible(BuiltInButtonId.VOLUME_ROCKER)) {
                                PreviewMiniControl(
                                    shape = pillShape,
                                    isGlass = isGlass,
                                    cfg = cfg,
                                    accent = accent,
                                    modifier = Modifier.weight(1.3f).height(pillHeight),
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(iconSize * 0.85f))
                                }
                            }
                        }
                    }

                    if (customButtonCount > 0) {
                        Text(
                            text = "+$customButtonCount custom shortcut${if (customButtonCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                        )
                    }
                }

                // Miniature D-Pad Wheel
                if (cfg.isVisible(BuiltInButtonId.DPAD)) {
                    PreviewMiniControl(
                        shape = CircleShape,
                        isGlass = isGlass,
                        cfg = cfg,
                        accent = accent,
                        modifier = Modifier.size(dpadDiameter),
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(iconSize * 0.85f).align(Alignment.TopCenter),
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(iconSize * 0.85f).align(Alignment.CenterStart),
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(iconSize * 0.85f).align(Alignment.CenterEnd),
                            )
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(iconSize * 0.85f).align(Alignment.BottomCenter),
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size((dpadDiameter.value * 0.34f).dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .align(Alignment.Center),
                            ) {
                                Text(
                                    text = "OK",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onAccent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniControl(
    shape: Shape,
    isGlass: Boolean,
    cfg: RemoteCustomizationConfig,
    accent: Color,
    tint: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = JaasTheme.colors
    val boxMod = modifier.remoteAppearanceSurface(
        appearance = if (isGlass) com.example.jaasremote.domain.model.RemoteCanvasAppearance.LIQUID_GLASS
        else com.example.jaasremote.domain.model.RemoteCanvasAppearance.SOLID,
        shape = shape,
        uiStyle = if (isGlass) UiStyle.LIQUID_GLASS else UiStyle.CLASSIC,
        customization = cfg,
        accentColor = accent,
        tintOverride = tint,
        borderWidth = 1.dp,
    )
    Box(contentAlignment = Alignment.Center, modifier = boxMod) {
        content()
    }
}

@Composable
private fun CustomizeAccordionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    val colors = JaasTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!colors.isDark) {
                    Modifier.shadow(3.dp, shape, ambientColor = colors.shadow, spotColor = colors.shadow)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.buttonBorder, shape)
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
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (expanded) accent.copy(alpha = 0.14f) else colors.surfaceElevated),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (expanded) accent else colors.textPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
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
private fun SelectableChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) {
                    if (colors.isDark) accent.copy(alpha = 0.20f) else colors.accentContainer
                } else {
                    colors.surfaceElevated
                },
            )
            .border(1.dp, if (selected) accent else colors.buttonBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TuneSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    val colors = JaasTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = colors.divider,
            ),
        )
    }
}

@Composable
private fun ToggleLine(
    label: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                checkedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    initialName: String,
    showCopyToggle: Boolean,
    onConfirm: (name: String, copyCurrent: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JaasTheme.colors
    var name by rememberSaveable { mutableStateOf(initialName) }
    var copyCurrent by rememberSaveable { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(title, color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Profile name") },
                    placeholder = { Text("e.g. Movie Night") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.buttonBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                )
                if (showCopyToggle) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { copyCurrent = !copyCurrent },
                    ) {
                        Text("Copy active profile layout", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Switch(
                            checked = copyCurrent,
                            onCheckedChange = { copyCurrent = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accent,
                                checkedBorderColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim().ifBlank { "Custom Profile" }, copyCurrent) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
