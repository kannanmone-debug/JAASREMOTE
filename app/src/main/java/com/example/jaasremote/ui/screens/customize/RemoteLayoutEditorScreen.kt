package com.example.jaasremote.ui.screens.customize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jaasremote.domain.model.BuiltInButtonId
import com.example.jaasremote.domain.model.RemoteProfile
import com.example.jaasremote.domain.model.RemoteSectionSlot
import com.example.ui.theme.JaasTheme
import kotlin.math.roundToInt

/**
 * Interactive P4.3 Drag & Drop Remote Layout Editor.
 * Long-press any row to drag and reorder sections smoothly without overlapping controls.
 * Supports resizing D-Pad/buttons, hiding/showing groups, adding custom buttons,
 * previewing, cancelling, saving, and restoring defaults.
 */
@Composable
fun RemoteLayoutEditorScreen(
    onDone: () -> Unit,
    viewModel: RemoteCustomizationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = JaasTheme.colors
    val profile = uiState.activeProfile
    val accent = JaasTheme.resolveAccent(profile.customization.accentColorHex, colors.accent)
    val onAccent = JaasTheme.onColor(accent)

    var draftOrder by remember(profile.id, profile.updatedAtMs) {
        mutableStateOf(RemoteSectionSlot.sanitizeOrder(profile.slotOrder))
    }
    var draftConfig by remember(profile.id, profile.updatedAtMs) {
        mutableStateOf(profile.customization)
    }
    var draftButtonIds by remember(profile.id, uiState.customButtons) {
        mutableStateOf(uiState.customButtons.map { it.id })
    }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var showAddButton by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }

    val rowStepPx = with(LocalDensity.current) { 78.dp.toPx() }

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
                .widthIn(max = 620.dp)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Editor Top Bar (Cancel · Title · Save)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onDone,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.buttonSurface)
                        .border(1.dp, colors.buttonBorder, CircleShape)
                        .testTag("editor_cancel_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel editing", tint = colors.textPrimary)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Layout Editor", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Hold & drag handles to reorder · ${profile.name}", style = MaterialTheme.typography.labelSmall, color = accent)
                }
                Button(
                    onClick = {
                        viewModel.saveLayoutEditorDraft(draftOrder, draftConfig, draftButtonIds)
                        onDone()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.height(48.dp).testTag("editor_save_button"),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save")
                }
            }

            // Resize Quick Presets (S / M / L)
            val cardShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!colors.isDark) {
                            Modifier.shadow(elevation = 4.dp, shape = cardShape, ambientColor = colors.shadow, spotColor = colors.shadow)
                        } else {
                            Modifier
                        },
                    )
                    .clip(cardShape)
                    .background(colors.surface)
                    .border(1.dp, colors.buttonBorder, cardShape)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Button Size", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("S" to 0.88f, "M" to 1.0f, "L" to 1.18f).forEach { (label, scale) ->
                        val active = kotlin.math.abs(draftConfig.buttonSizeScale - scale) < 0.05f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) {
                                        if (colors.isDark) accent.copy(alpha = 0.22f) else colors.accentContainer
                                    } else {
                                        colors.surfaceElevated
                                    },
                                )
                                .border(1.dp, if (active) accent else colors.buttonBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    draftConfig = draftConfig.copy(
                                        buttonSizeScale = scale,
                                        dpadScale = scale.coerceIn(0.85f, 1.14f),
                                    )
                                },
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) accent else colors.textPrimary)
                        }
                    }
                }
            }

            // Scrollable Draggable Section Slots
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                draftOrder.forEachIndexed { index, key ->
                    val slot = RemoteSectionSlot.entries.firstOrNull { it.key == key } ?: return@forEachIndexed
                    val isDragging = draggingKey == key
                    val isHidden = when (slot) {
                        RemoteSectionSlot.KEYBOARD -> BuiltInButtonId.KEYBOARD_BAR in draftConfig.hiddenButtons
                        RemoteSectionSlot.FAVORITES -> BuiltInButtonId.FAVORITES_STRIP in draftConfig.hiddenButtons
                        RemoteSectionSlot.DPAD -> !draftConfig.dpadEnabled
                        RemoteSectionSlot.NAV_ROW -> !draftConfig.navRowEnabled
                        RemoteSectionSlot.AUDIO_ROW -> !draftConfig.audioRowEnabled
                        RemoteSectionSlot.CUSTOM_BUTTONS -> false
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .offset { IntOffset(0, if (isDragging) dragOffsetY.roundToInt() else 0) }
                            .then(
                                if (!colors.isDark) {
                                    Modifier.shadow(
                                        elevation = if (isDragging) 10.dp else 3.dp,
                                        shape = cardShape,
                                        ambientColor = colors.shadow,
                                        spotColor = colors.shadow,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clip(cardShape)
                            .background(
                                if (isDragging) {
                                    if (colors.isDark) accent.copy(alpha = 0.16f) else colors.accentContainer
                                } else {
                                    colors.surface
                                },
                            )
                            .border(
                                width = if (isDragging) 1.5.dp else 1.dp,
                                color = if (isDragging) accent else colors.buttonBorder,
                                shape = cardShape,
                            )
                            .pointerInput(key, draftOrder) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingKey = key
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        draggingKey = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingKey = null
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val currentIdx = draftOrder.indexOf(key)
                                        if (dragOffsetY > rowStepPx && currentIdx < draftOrder.lastIndex) {
                                            val updated = draftOrder.toMutableList()
                                            val moved = updated.removeAt(currentIdx)
                                            updated.add(currentIdx + 1, moved)
                                            draftOrder = updated
                                            dragOffsetY -= rowStepPx
                                        } else if (dragOffsetY < -rowStepPx && currentIdx > 0) {
                                            val updated = draftOrder.toMutableList()
                                            val moved = updated.removeAt(currentIdx)
                                            updated.add(currentIdx - 1, moved)
                                            draftOrder = updated
                                            dragOffsetY += rowStepPx
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("editor_slot_${slot.key.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Drag to reorder ${slot.label}",
                            tint = if (isDragging) accent else colors.textSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slot.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isHidden) colors.textSecondary else colors.textPrimary,
                            )
                            Text(
                                text = when (slot) {
                                    RemoteSectionSlot.CUSTOM_BUTTONS -> "${uiState.customButtons.size} custom button(s)"
                                    else -> if (isHidden) "Hidden" else "Visible"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isHidden) colors.error else accent,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val updated = draftOrder.toMutableList()
                                    val moved = updated.removeAt(index)
                                    updated.add(index - 1, moved)
                                    draftOrder = updated
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (index < draftOrder.lastIndex) {
                                    val updated = draftOrder.toMutableList()
                                    val moved = updated.removeAt(index)
                                    updated.add(index + 1, moved)
                                    draftOrder = updated
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        if (slot != RemoteSectionSlot.CUSTOM_BUTTONS) {
                            IconButton(
                                onClick = {
                                    draftConfig = when (slot) {
                                        RemoteSectionSlot.KEYBOARD -> {
                                            val next = draftConfig.hiddenButtons.toMutableSet()
                                            if (BuiltInButtonId.KEYBOARD_BAR in next) next.remove(BuiltInButtonId.KEYBOARD_BAR)
                                            else next.add(BuiltInButtonId.KEYBOARD_BAR)
                                            draftConfig.copy(hiddenButtons = next)
                                        }
                                        RemoteSectionSlot.FAVORITES -> {
                                            val next = draftConfig.hiddenButtons.toMutableSet()
                                            if (BuiltInButtonId.FAVORITES_STRIP in next) next.remove(BuiltInButtonId.FAVORITES_STRIP)
                                            else next.add(BuiltInButtonId.FAVORITES_STRIP)
                                            draftConfig.copy(hiddenButtons = next)
                                        }
                                        RemoteSectionSlot.DPAD -> draftConfig.copy(dpadEnabled = !draftConfig.dpadEnabled)
                                        RemoteSectionSlot.NAV_ROW -> draftConfig.copy(navRowEnabled = !draftConfig.navRowEnabled)
                                        RemoteSectionSlot.AUDIO_ROW -> draftConfig.copy(audioRowEnabled = !draftConfig.audioRowEnabled)
                                        RemoteSectionSlot.CUSTOM_BUTTONS -> draftConfig
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isHidden) "Show ${slot.label}" else "Hide ${slot.label}",
                                    tint = if (isHidden) colors.textSecondary else accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { confirmRestore = true },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("editor_restore_button"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Defaults")
                }
                Button(
                    onClick = { showAddButton = true },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.buttonSurface, contentColor = colors.textPrimary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.buttonBorder),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("editor_add_custom_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Custom Btn")
                }
            }
        }
    }

    if (showAddButton) {
        CustomButtonEditorDialog(
            profileId = profile.id,
            existing = null,
            favoriteApps = uiState.tvApps,
            onSave = { btn ->
                viewModel.saveCustomButton(btn)
                showAddButton = false
            },
            onDismiss = { showAddButton = false },
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            containerColor = colors.surface,
            title = { Text("Restore Default Layout?", color = colors.textPrimary) },
            text = { Text("Built-in controls will return to their default order, visibility, and size.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRestore = false
                        val def = RemoteProfile.builtInDefaults().firstOrNull { it.id == profile.id }
                            ?: RemoteProfile.builtInDefaults().first()
                        draftOrder = def.slotOrder
                        draftConfig = def.customization
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text("Cancel") }
            },
        )
    }
}
