package com.example.jaasremote.ui.screens.customize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.jaasremote.domain.model.CustomButtonAction
import com.example.jaasremote.domain.model.CustomButtonDefinition
import com.example.jaasremote.domain.model.CustomButtonIcon
import com.example.jaasremote.domain.model.CustomButtonShape
import com.example.jaasremote.domain.model.RemoteCustomizationConfig
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.jaasremote.ui.components.resolveCustomButtonIcon
import com.example.ui.theme.JaasTheme

/**
 * Full Custom Button Builder dialog supporting real transport actions + P3 Favourite App launches,
 * icon/color/shape/size customization, single tap & long-press actions, and safe delete confirmation.
 */
@Composable
fun CustomButtonEditorDialog(
    profileId: String,
    existing: CustomButtonDefinition?,
    favoriteApps: List<TvAppItem>,
    onSave: (CustomButtonDefinition) -> Unit,
    onDelete: ((CustomButtonDefinition) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = JaasTheme.colors
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var label by rememberSaveable { mutableStateOf(existing?.label ?: "") }
    var selectedIcon by remember { mutableStateOf(existing?.icon ?: CustomButtonIcon.BOLT) }
    var selectedColorHex by rememberSaveable { mutableStateOf(existing?.colorHex ?: "#22D3EE") }
    var selectedShape by remember { mutableStateOf(existing?.shape ?: CustomButtonShape.ROUNDED) }
    var sizeScale by remember { mutableFloatStateOf(existing?.sizeScale ?: 1.0f) }
    var tapAction by remember { mutableStateOf(existing?.tapAction ?: CustomButtonAction.MENU) }
    var tapAppPkg by rememberSaveable { mutableStateOf(existing?.tapAppPackage) }
    var longAction by remember { mutableStateOf(existing?.longPressAction ?: CustomButtonAction.NONE) }
    var longAppPkg by rememberSaveable { mutableStateOf(existing?.longPressAppPackage) }
    var confirmDelete by remember { mutableStateOf(false) }

    val accentColor = JaasTheme.resolveAccent(selectedColorHex, colors.accent)
    val onAccentColor = JaasTheme.onColor(accentColor)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = if (existing == null) "Create Custom Button" else "Edit Custom Button",
                color = colors.textPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Button Name") },
                    placeholder = { Text("e.g. TV Menu") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = colors.buttonBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = accentColor,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("custom_btn_name_input"),
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(18) },
                    label = { Text("Short Label (optional)") },
                    placeholder = { Text("Menu") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = colors.buttonBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = accentColor,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("custom_btn_label_input"),
                )

                // Shape selector
                Text("Shape", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CustomButtonShape.entries.forEach { shape ->
                        val active = selectedShape == shape
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) {
                                        if (colors.isDark) accentColor.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.14f)
                                    } else {
                                        colors.surfaceElevated
                                    },
                                )
                                .border(1.dp, if (active) accentColor else colors.buttonBorder, RoundedCornerShape(14.dp))
                                .clickable { selectedShape = shape },
                        ) {
                            Text(shape.label, style = MaterialTheme.typography.labelMedium, color = if (active) accentColor else colors.textPrimary)
                        }
                    }
                }

                // Icon picker row
                Text("Icon", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CustomButtonIcon.entries.forEach { icon ->
                        val active = selectedIcon == icon
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) {
                                        if (colors.isDark) accentColor.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.14f)
                                    } else {
                                        colors.surfaceElevated
                                    },
                                )
                                .border(1.dp, if (active) accentColor else colors.buttonBorder, RoundedCornerShape(14.dp))
                                .clickable { selectedIcon = icon },
                        ) {
                            Icon(
                                imageVector = resolveCustomButtonIcon(icon),
                                contentDescription = icon.label,
                                tint = if (active) accentColor else colors.textPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Accent color presets
                Text("Color", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RemoteCustomizationConfig.ACCENT_PRESETS.forEach { (_, hex) ->
                        val swatch = parseAccentColor(hex)
                        val active = selectedColorHex.equals(hex, ignoreCase = true)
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
                                .clickable { selectedColorHex = hex },
                        )
                    }
                }

                // Size slider
                Text(
                    text = "Button Size (${(sizeScale * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Slider(
                    value = sizeScale,
                    onValueChange = { sizeScale = it },
                    valueRange = 0.85f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = colors.divider,
                    ),
                )

                // Single Tap Action
                ActionDropdownPicker(
                    title = "Single Tap Action",
                    selected = tapAction,
                    includeNone = false,
                    onSelect = { action ->
                        tapAction = action
                        if (action != CustomButtonAction.LAUNCH_FAVORITE_APP) tapAppPkg = null
                        else if (tapAppPkg == null) tapAppPkg = favoriteApps.firstOrNull()?.packageName
                    },
                )
                if (tapAction == CustomButtonAction.LAUNCH_FAVORITE_APP) {
                    FavoriteAppDropdownPicker(
                        title = "App to Launch (Tap)",
                        apps = favoriteApps,
                        selectedPackage = tapAppPkg,
                        onSelect = { tapAppPkg = it },
                    )
                }

                // Long Press Action
                ActionDropdownPicker(
                    title = "Long Press Action",
                    selected = longAction,
                    includeNone = true,
                    onSelect = { action ->
                        longAction = action
                        if (action != CustomButtonAction.LAUNCH_FAVORITE_APP) longAppPkg = null
                        else if (longAppPkg == null) longAppPkg = favoriteApps.firstOrNull()?.packageName
                    },
                )
                if (longAction == CustomButtonAction.LAUNCH_FAVORITE_APP) {
                    FavoriteAppDropdownPicker(
                        title = "App to Launch (Hold)",
                        apps = favoriteApps,
                        selectedPackage = longAppPkg,
                        onSelect = { longAppPkg = it },
                    )
                }

                if (existing != null && onDelete != null) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("custom_btn_delete_trigger"),
                    ) {
                        Text("Delete Custom Button")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved = CustomButtonDefinition(
                        id = existing?.id.orEmpty(),
                        profileId = profileId,
                        name = name.trim().ifBlank { tapAction.label },
                        label = label.trim(),
                        icon = selectedIcon,
                        colorHex = selectedColorHex,
                        sizeScale = sizeScale,
                        shape = selectedShape,
                        positionOrder = existing?.positionOrder ?: -1,
                        tapAction = tapAction,
                        tapAppPackage = tapAppPkg,
                        longPressAction = longAction,
                        longPressAppPackage = longAppPkg,
                    )
                    onSave(saved)
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = onAccentColor),
                modifier = Modifier.testTag("custom_btn_save_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (confirmDelete && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.surface,
            title = { Text("Delete \"${existing.name}\"?", color = colors.textPrimary) },
            text = { Text("This removes your custom button from this profile. Built-in remote controls are never affected.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ActionDropdownPicker(
    title: String,
    selected: CustomButtonAction,
    includeNone: Boolean,
    onSelect: (CustomButtonAction) -> Unit,
) {
    val colors = JaasTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val options = remember(includeNone) {
        CustomButtonAction.entries.filter { includeNone || it != CustomButtonAction.NONE }
    }
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(selected.label, color = colors.textPrimary)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.surface,
            ) {
                options.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.label, color = colors.textPrimary) },
                        onClick = {
                            onSelect(action)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteAppDropdownPicker(
    title: String,
    apps: List<TvAppItem>,
    selectedPackage: String?,
    onSelect: (String) -> Unit,
) {
    val colors = JaasTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val currentLabel = apps.firstOrNull { it.packageName == selectedPackage }?.effectiveLabel
        ?: if (apps.isEmpty()) "No TV apps cached yet" else "Choose an app"
    Column {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        Spacer(Modifier.height(4.dp))
        Box {
            OutlinedButton(
                onClick = { if (apps.isNotEmpty()) expanded = true },
                enabled = apps.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(currentLabel, color = colors.textPrimary)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = colors.surface,
            ) {
                apps.forEach { app ->
                    DropdownMenuItem(
                        text = { Text(app.effectiveLabel, color = colors.textPrimary) },
                        onClick = {
                            onSelect(app.packageName)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
