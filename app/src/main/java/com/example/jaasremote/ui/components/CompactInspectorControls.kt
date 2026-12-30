package com.example.jaasremote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JaasTheme

val INSPECTOR_CONTROL_HEIGHT = 34.dp
val INSPECTOR_ICON_SIZE = 32.dp
val INSPECTOR_GAP = 6.dp
val INSPECTOR_CARD_PAD = 8.dp
val INSPECTOR_CORNER = RoundedCornerShape(10.dp)

data class InspectorDropdownGroup<T>(
    val title: String,
    val items: List<T>,
)

/**
 * Compact 34.dp dropdown trigger pill used across all Split-Screen Inspector tabs
 * so multi-option pickers take minimal vertical space without horizontal scroll clipping.
 */
@Composable
fun <T> InspectorDropdownField(
    label: String,
    valueText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    selectedOption: T?,
    accent: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dropdownTagPrefix: String? = null,
) {
    val groups = remember(options) { listOf(InspectorDropdownGroup(title = "", items = options)) }
    InspectorGroupedDropdownField(
        label = label,
        valueText = valueText,
        groups = groups,
        optionLabel = optionLabel,
        selectedOption = selectedOption,
        accent = accent,
        onSelect = onSelect,
        modifier = modifier,
        enabled = enabled,
        dropdownTagPrefix = dropdownTagPrefix,
    )
}

@Composable
fun <T> InspectorGroupedDropdownField(
    label: String,
    valueText: String,
    groups: List<InspectorDropdownGroup<T>>,
    optionLabel: (T) -> String,
    selectedOption: T?,
    accent: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dropdownTagPrefix: String? = null,
) {
    val colors = JaasTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(INSPECTOR_CONTROL_HEIGHT)
                .alpha(if (enabled) 1f else 0.45f)
                .clip(INSPECTOR_CORNER)
                .background(colors.buttonSurface.copy(alpha = if (colors.isDark) 0.92f else 0.98f))
                .border(
                    width = 1.dp,
                    color = if (expanded) accent.copy(alpha = 0.72f) else colors.buttonBorder.copy(alpha = 0.85f),
                    shape = INSPECTOR_CORNER,
                )
                .clickable(enabled = enabled, role = Role.DropdownList) { expanded = true }
                .padding(start = 9.dp, end = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (label.isNotEmpty()) {
                    Text(
                        text = "$label: ",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Choose $label",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .heightIn(max = 320.dp)
                .background(colors.surface),
        ) {
            groups.forEachIndexed { groupIndex, group ->
                if (group.items.isEmpty()) return@forEachIndexed
                if (groupIndex > 0) {
                    HorizontalDivider(
                        color = colors.buttonBorder.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
                if (group.title.isNotEmpty()) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                group.items.forEach { option ->
                    val optLabel = optionLabel(option)
                    val isSelected = option == selectedOption
                    val itemTag = if (dropdownTagPrefix != null) {
                        val suffix = (option as? Enum<*>)?.name?.lowercase()
                            ?: optLabel.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                        Modifier.testTag("${dropdownTagPrefix}_$suffix")
                    } else {
                        Modifier
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = optLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelect(option)
                        },
                        modifier = itemTag.height(38.dp),
                    )
                }
            }
        }
    }
}

/** Compact 34.dp pill chip for Inspector rows (single line, crisp 12.sp text). */
@Composable
fun InspectorChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    tintOverride: Color? = null,
) {
    val colors = JaasTheme.colors
    val contentColor = when {
        tintOverride != null && !selected -> tintOverride
        selected -> accent
        else -> colors.textPrimary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(INSPECTOR_CONTROL_HEIGHT)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(INSPECTOR_CORNER)
            .background(
                if (selected) accent.copy(alpha = 0.20f)
                else colors.buttonSurface.copy(alpha = if (colors.isDark) 0.90f else 0.96f),
            )
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.80f) else colors.buttonBorder.copy(alpha = 0.80f),
                shape = INSPECTOR_CORNER,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Compact 34.dp segmented control for 2–4 mutually exclusive options. */
@Composable
fun <T> InspectorSegmentedToggle(
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    accent: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    optionTag: ((T) -> String)? = null,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(INSPECTOR_CONTROL_HEIGHT)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(INSPECTOR_CORNER)
            .background(colors.buttonSurface.copy(alpha = if (colors.isDark) 0.86f else 0.94f))
            .border(1.dp, colors.buttonBorder.copy(alpha = 0.80f), INSPECTOR_CORNER)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            val tagMod = optionTag?.let { Modifier.testTag(it(option)) } ?: Modifier
            Box(
                contentAlignment = Alignment.Center,
                modifier = tagMod
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
                    .then(
                        if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                        else Modifier,
                    )
                    .clickable(enabled = enabled, role = Role.Tab) { onSelect(option) }
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = optionLabel(option),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) accent else colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Compact 32.dp circular/rounded icon action button for Inspector rows and nudge cluster. */
@Composable
fun InspectorIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    accent: Color = tint,
    circular: Boolean = false,
) {
    val colors = JaasTheme.colors
    val shape = if (circular) CircleShape else RoundedCornerShape(9.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(INSPECTOR_ICON_SIZE)
            .alpha(if (enabled) 1f else 0.40f)
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.20f)
                else colors.buttonSurface.copy(alpha = if (colors.isDark) 0.90f else 0.96f),
            )
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.75f) else colors.buttonBorder.copy(alpha = 0.80f),
                shape = shape,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) accent else tint,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Compact 34.dp inline stepper (`−  Row X  +`) matching the dropdown pill aesthetic. */
@Composable
fun InspectorRowStepper(
    displayText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    accent: Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .height(INSPECTOR_CONTROL_HEIGHT)
            .clip(INSPECTOR_CORNER)
            .background(colors.buttonSurface.copy(alpha = if (colors.isDark) 0.92f else 0.98f))
            .border(1.dp, colors.buttonBorder.copy(alpha = 0.85f), INSPECTOR_CORNER)
            .padding(horizontal = 2.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .alpha(if (canDecrement) 1f else 0.35f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = canDecrement, role = Role.Button, onClick = onDecrement)
                .testTag("bar_row_decrement"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Previous row",
                tint = colors.textPrimary,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .alpha(if (canIncrement) 1f else 0.35f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = canIncrement, role = Role.Button, onClick = onIncrement)
                .testTag("bar_row_increment"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Next row",
                tint = colors.textPrimary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

/**
 * Renders text rotated `-90°` while swapping measured width and height in layout so
 * vertical button labels read cleanly bottom-to-top without clipping inside narrow columns.
 */
@Composable
fun RotatedVerticalLabel(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Medium,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = fontSize),
        fontWeight = fontWeight,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .layout { measurable, constraints ->
                val rotatedConstraints = constraints.copy(
                    minWidth = 0,
                    minHeight = 0,
                    maxWidth = constraints.maxHeight,
                    maxHeight = constraints.maxWidth,
                )
                val placeable = measurable.measure(rotatedConstraints)
                val width = placeable.height.coerceIn(constraints.minWidth, constraints.maxWidth)
                val height = placeable.width.coerceIn(constraints.minHeight, constraints.maxHeight)
                layout(width, height) {
                    placeable.place(
                        x = (width - placeable.width) / 2,
                        y = (height - placeable.height) / 2,
                    )
                }
            }
            .graphicsLayer {
                rotationZ = -90f
            },
    )
}
