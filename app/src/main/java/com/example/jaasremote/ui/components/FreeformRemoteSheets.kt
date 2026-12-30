package com.example.jaasremote.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.jaasremote.data.preferences.CustomBackgroundImageHelper
import com.example.jaasremote.domain.model.BarPlacement
import com.example.jaasremote.domain.model.BarShapeOption
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.GradientDirection
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.ModeBarSize
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.ModeTabDisplayStyle
import com.example.jaasremote.domain.model.PhotoScaleMode
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.ThemeCategory
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TransportBarSize
import com.example.jaasremote.domain.model.TvAppIconResolver
import com.example.jaasremote.domain.model.TvAppItem
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.JaasTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/** Maps a persisted iconKey string to a Material Rounded vector icon. */
fun canvasIconForKey(iconKey: String): ImageVector = when (iconKey) {
    "keyboard" -> Icons.Rounded.Keyboard
    "apps" -> Icons.Rounded.Apps
    "play" -> Icons.Rounded.PlayArrow
    "pause" -> Icons.Rounded.Pause
    "play_pause" -> Icons.Rounded.PlayArrow
    "stop" -> Icons.Rounded.Stop
    "rewind" -> Icons.Rounded.FastRewind
    "ff" -> Icons.Rounded.FastForward
    "prev" -> Icons.Rounded.SkipPrevious
    "next" -> Icons.Rounded.SkipNext
    "movie" -> Icons.Rounded.Movie
    "settings" -> Icons.Rounded.Settings
    "back" -> Icons.AutoMirrored.Rounded.ArrowBack
    "home" -> Icons.Rounded.Home
    "mic" -> Icons.Rounded.Mic
    "mute" -> Icons.AutoMirrored.Rounded.VolumeMute
    "vol_up" -> Icons.AutoMirrored.Rounded.VolumeUp
    "vol_down" -> Icons.AutoMirrored.Rounded.VolumeDown
    "vol_rocker" -> Icons.AutoMirrored.Rounded.VolumeUp
    "ch_rocker" -> Icons.Rounded.Tv
    "power" -> Icons.Rounded.PowerSettingsNew
    "menu" -> Icons.Rounded.Menu
    "info" -> Icons.Rounded.Info
    "ok" -> Icons.Rounded.RadioButtonChecked
    "dpad" -> Icons.Rounded.Gamepad
    "mouse" -> Icons.Rounded.Mouse
    "media" -> Icons.Rounded.Movie
    "numpad" -> Icons.Rounded.Dialpad
    "macro" -> Icons.Rounded.Bolt
    "bluetooth" -> Icons.Rounded.Bluetooth
    "wifi" -> Icons.Rounded.Wifi
    "status" -> Icons.Rounded.RadioButtonChecked
    "remote" -> Icons.Rounded.Tv
    "touch" -> Icons.Rounded.TouchApp
    else -> Icons.Rounded.Tv
}

/**
 * Single-home Theme & Custom Background picker used by `Themes & Background` in Settings.
 */
@Composable
fun ThemeAndBackgroundPicker(
    selectedTheme: RemoteSurfaceTheme,
    onSelectTheme: (RemoteSurfaceTheme) -> Unit,
    customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    onCustomBackgroundChange: (CustomBackgroundConfig) -> Unit = {},
    onClearCustomBackground: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeCategory by remember(selectedTheme) { mutableStateOf(selectedTheme.category) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = CustomBackgroundImageHelper.savePickedPhoto(context, uri)
                if (!path.isNullOrBlank()) {
                    onCustomBackgroundChange(
                        customBackground.copy(
                            mode = RemoteBackgroundMode.CUSTOM_PHOTO,
                            photoPath = path,
                            photoRotationDeg = 0,
                            photoZoom = 1.0f,
                        ),
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Color Palette selector: Material You | Flat / Solid | Gradient (keeps ThemeCategory enum untouched)
        val paletteGroups = remember {
            listOf(
                Triple("material_you", "Material You", listOf(ThemeCategory.DYNAMIC)),
                Triple("solid", "Flat / Solid", listOf(ThemeCategory.LIGHT, ThemeCategory.DARK)),
                Triple("gradient", "Gradient", listOf(ThemeCategory.GRADIENT)),
            )
        }
        var activePaletteKey by remember(selectedTheme) {
            mutableStateOf(
                when {
                    selectedTheme == RemoteSurfaceTheme.FLAT_MATERIAL -> "solid"
                    selectedTheme.category == ThemeCategory.DYNAMIC -> "material_you"
                    selectedTheme.category == ThemeCategory.LIGHT || selectedTheme.category == ThemeCategory.DARK -> "solid"
                    else -> "gradient"
                },
            )
        }
        Text(
            text = "Color Palette",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            paletteGroups.forEach { (key, label, cats) ->
                val isCatSelected = key == activePaletteKey
                val hasActiveThemeInGroup = selectedTheme.category in cats ||
                    (key == "solid" && selectedTheme == RemoteSurfaceTheme.FLAT_MATERIAL)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .jaasSpringPress()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isCatSelected) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
                        .border(
                            1.dp,
                            when {
                                isCatSelected -> colors.accent
                                hasActiveThemeInGroup -> colors.accent.copy(alpha = 0.5f)
                                else -> colors.buttonBorder
                            },
                            RoundedCornerShape(14.dp),
                        )
                        .clickable { activePaletteKey = key }
                        .padding(horizontal = 8.dp)
                        .testTag("theme_cat_$key"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isCatSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isCatSelected) colors.accent else colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        val activeCats = remember(activePaletteKey) {
            paletteGroups.firstOrNull { it.first == activePaletteKey }?.third ?: listOf(activeCategory)
        }
        val themesInCategory = remember(activePaletteKey, activeCats) {
            if (activePaletteKey == "solid") {
                listOf(
                    RemoteSurfaceTheme.FLAT_LIGHT,
                    RemoteSurfaceTheme.FLAT_DARK,
                    RemoteSurfaceTheme.FLAT_AMOLED,
                    RemoteSurfaceTheme.FLAT_MATERIAL,
                ) + RemoteSurfaceTheme.entries.filter {
                    it.category in activeCats &&
                        it != RemoteSurfaceTheme.FLAT_LIGHT &&
                        it != RemoteSurfaceTheme.FLAT_DARK &&
                        it != RemoteSurfaceTheme.FLAT_AMOLED
                }
            } else {
                RemoteSurfaceTheme.entries.filter { it.category in activeCats }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            themesInCategory.forEach { theme ->
                val isSelected = theme == selectedTheme &&
                    customBackground.mode == RemoteBackgroundMode.THEME_DEFAULT
                val bg = parseAccentColor(theme.bgHex)
                val accent = parseAccentColor(theme.accentHex)
                val border = if (isSelected) accent else parseAccentColor(theme.borderHex)
                val gradStops = listOfNotNull(
                    theme.gradientStartHex?.let { parseAccentColor(it) },
                    theme.gradientMidHex?.let { parseAccentColor(it) },
                    theme.gradientEndHex?.let { parseAccentColor(it) },
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .sizeIn(minWidth = 56.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val wasCustom = customBackground.mode != RemoteBackgroundMode.THEME_DEFAULT
                            onSelectTheme(theme)
                            if (wasCustom || customBackground.buttonProjection != null || customBackground.buttonShadow != null) {
                                onCustomBackgroundChange(
                                    customBackground.copy(
                                        mode = RemoteBackgroundMode.THEME_DEFAULT,
                                        buttonProjection = null,
                                        buttonShadow = null,
                                    ),
                                )
                            }
                            if (wasCustom) {
                                Toast.makeText(context, "Theme applied", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("theme_swatch_${theme.name.lowercase()}"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(42.dp)
                            .clip(CircleShape)
                            .then(
                                if (gradStops.size >= 2) {
                                    Modifier.background(Brush.verticalGradient(gradStops))
                                } else {
                                    Modifier.background(bg)
                                },
                            )
                            .border(if (isSelected) 2.5.dp else 1.5.dp, border, CircleShape),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = theme.displayName,
                                tint = if (theme.isDark) Color.Black else Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Text(
                        text = theme.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) colors.accent else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Custom Background Picker (directly under Theme!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Custom Background",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
            if (customBackground.mode != RemoteBackgroundMode.THEME_DEFAULT) {
                TextButton(
                    onClick = {
                        CustomBackgroundImageHelper.clearSavedPhoto(context)
                        onClearCustomBackground()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_custom_bg_button"),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RemoteBackgroundMode.entries.forEach { bgMode ->
                val isSelected = customBackground.mode == bgMode
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
                        .border(1.dp, if (isSelected) colors.accent else colors.buttonBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            if (bgMode == RemoteBackgroundMode.CUSTOM_PHOTO) {
                                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                onCustomBackgroundChange(customBackground.copy(mode = bgMode))
                            }
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("bg_mode_${bgMode.name.lowercase()}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (bgMode == RemoteBackgroundMode.CUSTOM_PHOTO) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = if (isSelected) colors.accent else colors.textPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = bgMode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) colors.accent else colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        when (customBackground.mode) {
            RemoteBackgroundMode.CUSTOM_COLOR -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CustomBackgroundConfig.COLOR_PRESETS.forEachIndexed { idx, hex ->
                        val active = customBackground.colorHex.equals(hex, ignoreCase = true)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseAccentColor(hex))
                                .border(if (active) 2.5.dp else 1.dp, if (active) colors.accent else colors.buttonBorder, CircleShape)
                                .clickable {
                                    onCustomBackgroundChange(customBackground.copy(colorHex = hex))
                                }
                                .testTag("custom_color_preset_$idx"),
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            RemoteBackgroundMode.CUSTOM_GRADIENT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        "Oceanic" to ("#0EA5E9" to "#1E1B4B"),
                        "Peach" to ("#FDBA74" to "#F472B6"),
                        "Mint" to ("#A7F3D0" to "#E0F2FE"),
                        "Aurora" to ("#0D9488" to "#4F46E5"),
                        "Ember" to ("#EF4444" to "#31102F"),
                        "Dusk" to ("#38BDF8" to "#818CF8"),
                    ).forEach { (name, pair) ->
                        val active = customBackground.gradientStartHex.equals(pair.first, true) &&
                            customBackground.gradientEndHex.equals(pair.second, true)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(parseAccentColor(pair.first), parseAccentColor(pair.second)),
                                    ),
                                )
                                .border(if (active) 2.5.dp else 1.dp, if (active) colors.accent else colors.buttonBorder, CircleShape)
                                .clickable {
                                    onCustomBackgroundChange(
                                        customBackground.copy(
                                            gradientStartHex = pair.first,
                                            gradientEndHex = pair.second,
                                        ),
                                    )
                                }
                                .testTag("custom_grad_${name.lowercase()}"),
                        ) {
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = name, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GradientDirection.entries.forEach { dir ->
                        val active = customBackground.gradientDirection == dir
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.accent else colors.buttonBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    onCustomBackgroundChange(customBackground.copy(gradientDirection = dir))
                                },
                        ) {
                            Text(dir.label, style = MaterialTheme.typography.labelMedium, color = if (active) colors.accent else colors.textPrimary)
                        }
                    }
                }
                ScrimSliderRow(
                    customBackground = customBackground,
                    accent = colors.accent,
                    onChange = onCustomBackgroundChange,
                )
            }

            RemoteBackgroundMode.CUSTOM_PHOTO -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.16f))
                            .border(1.dp, colors.accent, RoundedCornerShape(12.dp))
                            .clickable {
                                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("pick_custom_photo_button"),
                    ) {
                        Text(
                            text = if (customBackground.photoPath != null) "Change Photo" else "Choose Photo",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            maxLines = 1,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.buttonBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                val nextRot = (RemoteGridEngine.normalizeRotation(customBackground.photoRotationDeg) + 90) % 360
                                onCustomBackgroundChange(customBackground.copy(photoRotationDeg = nextRot))
                            }
                            .testTag("rotate_photo_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RotateRight,
                                contentDescription = "Rotate photo 90 degrees",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Rotate 90° (${customBackground.photoRotationDeg}°)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PhotoScaleMode.entries.forEach { scaleMode ->
                        val active = customBackground.photoScaleMode == scaleMode
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
                                .border(1.dp, if (active) colors.accent else colors.buttonBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    onCustomBackgroundChange(customBackground.copy(photoScaleMode = scaleMode))
                                }
                                .testTag("photo_scale_${scaleMode.name.lowercase()}"),
                        ) {
                            Text(
                                text = scaleMode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.accent else colors.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.buttonBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                onCustomBackgroundChange(customBackground.copy(overlayIsLight = !customBackground.overlayIsLight))
                            }
                            .testTag("toggle_photo_scrim_polarity"),
                    ) {
                        Text(
                            text = if (customBackground.overlayIsLight) "Light Scrim" else "Dark Scrim",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Photo Zoom", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Text(
                            text = "${String.format(Locale.US, "%.1f", customBackground.photoZoom)}×",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                        )
                    }
                    Slider(
                        value = customBackground.photoZoom.coerceIn(
                            CustomBackgroundConfig.MIN_PHOTO_ZOOM,
                            CustomBackgroundConfig.MAX_PHOTO_ZOOM,
                        ),
                        onValueChange = { onCustomBackgroundChange(customBackground.copy(photoZoom = it)) },
                        valueRange = CustomBackgroundConfig.MIN_PHOTO_ZOOM..CustomBackgroundConfig.MAX_PHOTO_ZOOM,
                        colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_zoom_slider"),
                    )
                }
                ScrimSliderRow(
                    customBackground = customBackground,
                    accent = colors.accent,
                    onChange = onCustomBackgroundChange,
                )
            }

            RemoteBackgroundMode.THEME_DEFAULT -> Unit
        }

        SurfaceFinishSlidersSection(
            selectedTheme = selectedTheme,
            customBackground = customBackground,
            accent = colors.accent,
            onChange = onCustomBackgroundChange,
        )
    }
}

/**
 * Reusable Look / D-Pad / 2-column Remote Screen Model / Bar Customizer picker.
 * Pass `showThemesAndBackground = false` inside Edit Mode dock to keep Themes in ONE home
 * while showing a compact `"Themes"` shortcut chip.
 */
@Composable
fun RemoteModelsAndThemesPicker(
    selectedModel: RemoteScreenModel,
    selectedTheme: RemoteSurfaceTheme,
    onSelectModel: (RemoteScreenModel) -> Unit,
    onSelectTheme: (RemoteSurfaceTheme) -> Unit,
    selectedDPadStyle: DPadStyle = DPadStyle.CLASSIC_CIRCLE,
    onSelectDPadStyle: (DPadStyle) -> Unit = {},
    customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    onCustomBackgroundChange: (CustomBackgroundConfig) -> Unit = {},
    onClearCustomBackground: () -> Unit = {},
    transportBarConfig: TransportBarConfig = TransportBarConfig(),
    modeTabBarConfig: ModeTabBarConfig = ModeTabBarConfig(),
    showMediaTab: Boolean = false,
    showNumpadTab: Boolean = false,
    onTransportBarConfigChange: (TransportBarConfig) -> Unit = {},
    onModeTabBarConfigChange: (ModeTabBarConfig) -> Unit = {},
    onToggleMediaTab: (Boolean) -> Unit = {},
    onToggleNumpadTab: (Boolean) -> Unit = {},
    onResetBars: () -> Unit = {},
    onSplitTransportChange: (Boolean) -> Unit = { split ->
        onTransportBarConfigChange(transportBarConfig.copy(isSplit = split))
    },
    onSplitModeChange: (Boolean) -> Unit = { split ->
        onModeTabBarConfigChange(modeTabBarConfig.copy(isSplit = split))
    },
    focusedBarTarget: String? = null,
    maxCanvasRows: Int = 8,
    showThemesAndBackground: Boolean = true,
    onOpenThemes: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (focusedBarTarget != null) {
            BarCustomizerSection(
                transportBarConfig = transportBarConfig,
                modeTabBarConfig = modeTabBarConfig,
                showMediaTab = showMediaTab,
                showNumpadTab = showNumpadTab,
                onTransportBarConfigChange = onTransportBarConfigChange,
                onModeTabBarConfigChange = onModeTabBarConfigChange,
                onToggleMediaTab = onToggleMediaTab,
                onToggleNumpadTab = onToggleNumpadTab,
                onResetBars = onResetBars,
                onSplitTransportChange = onSplitTransportChange,
                onSplitModeChange = onSplitModeChange,
                focusedBarTarget = focusedBarTarget,
                maxCanvasRows = maxCanvasRows,
            )
        }

        if (showThemesAndBackground) {
            ThemeAndBackgroundPicker(
                selectedTheme = selectedTheme,
                onSelectTheme = onSelectTheme,
                customBackground = customBackground,
                onCustomBackgroundChange = onCustomBackgroundChange,
                onClearCustomBackground = onClearCustomBackground,
            )
        } else if (onOpenThemes != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Color & Background",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .border(1.dp, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenThemes)
                        .padding(horizontal = 14.dp)
                        .testTag("edit_open_themes_shortcut"),
                ) {
                    Text(
                        text = "Themes",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent,
                        maxLines = 1,
                    )
                }
            }
        }

        Text(
            text = "D-Pad Shape",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DPadStyle.entries.forEach { dPad ->
                val isSelected = dPad == selectedDPadStyle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
                        .border(1.dp, if (isSelected) colors.accent else colors.buttonBorder, RoundedCornerShape(14.dp))
                        .clickable { onSelectDPadStyle(dPad) }
                        .padding(horizontal = 12.dp)
                        .testTag("dpad_style_${dPad.name.lowercase()}"),
                ) {
                    Text(
                        text = dPad.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) colors.accent else colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        Text(
            text = "Remote Model",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
        )
        val rows = RemoteScreenModel.entries.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { model ->
                    RemoteModelCard(
                        model = model,
                        theme = selectedTheme,
                        selected = model == selectedModel,
                        onClick = { onSelectModel(model) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (focusedBarTarget == null) {
            BarCustomizerSection(
                transportBarConfig = transportBarConfig,
                modeTabBarConfig = modeTabBarConfig,
                showMediaTab = showMediaTab,
                showNumpadTab = showNumpadTab,
                onTransportBarConfigChange = onTransportBarConfigChange,
                onModeTabBarConfigChange = onModeTabBarConfigChange,
                onToggleMediaTab = onToggleMediaTab,
                onToggleNumpadTab = onToggleNumpadTab,
                onResetBars = onResetBars,
                onSplitTransportChange = onSplitTransportChange,
                onSplitModeChange = onSplitModeChange,
                focusedBarTarget = focusedBarTarget,
                maxCanvasRows = maxCanvasRows,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BarCustomizerSection(
    transportBarConfig: TransportBarConfig,
    modeTabBarConfig: ModeTabBarConfig,
    showMediaTab: Boolean,
    showNumpadTab: Boolean,
    onTransportBarConfigChange: (TransportBarConfig) -> Unit,
    onModeTabBarConfigChange: (ModeTabBarConfig) -> Unit,
    onToggleMediaTab: (Boolean) -> Unit,
    onToggleNumpadTab: (Boolean) -> Unit,
    onResetBars: () -> Unit,
    onSplitTransportChange: (Boolean) -> Unit,
    onSplitModeChange: (Boolean) -> Unit,
    focusedBarTarget: String?,
    maxCanvasRows: Int,
) {
    val colors = JaasTheme.colors
    var editingBar by remember(focusedBarTarget) {
        mutableStateOf(if (focusedBarTarget == "MODE") "MODE" else "TRANSPORT")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bar_customizer_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Status & Mode Bars",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
            TextButton(
                onClick = onResetBars,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("reset_bars_button"),
            ) {
                Text("Reset Bars", style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "TRANSPORT" to "BT / Wi-Fi Bar",
                "MODE" to "Remote | Keys | Touch",
            ).forEach { (key, label) ->
                val active = editingBar == key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
                        .border(1.dp, if (active) colors.accent else colors.buttonBorder, RoundedCornerShape(14.dp))
                        .clickable { editingBar = key }
                        .padding(horizontal = 8.dp)
                        .testTag("bar_selector_${key.lowercase()}"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) colors.accent else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Compact live preview strip reacting immediately to every chip tap
        BarLivePreviewStrip(
            editingBar = editingBar,
            transportConfig = transportBarConfig,
            modeConfig = modeTabBarConfig,
            showMediaTab = showMediaTab,
            showNumpadTab = showNumpadTab,
        )

        if (editingBar == "TRANSPORT") {
            LabeledChipRow(label = "Layout") {
                BarOptionPill(
                    label = "Grouped",
                    selected = !transportBarConfig.isSplit,
                    onClick = { if (transportBarConfig.isSplit) onSplitTransportChange(false) },
                    testTag = "transport_bar_grouped_pill",
                )
                BarOptionPill(
                    label = "Separate",
                    selected = transportBarConfig.isSplit,
                    onClick = { if (!transportBarConfig.isSplit) onSplitTransportChange(true) },
                    testTag = "transport_bar_split_pill",
                )
                BarOptionPill(
                    label = if (transportBarConfig.visible) "Shown" else "Hidden",
                    selected = transportBarConfig.visible,
                    onClick = { onTransportBarConfigChange(transportBarConfig.copy(visible = !transportBarConfig.visible)) },
                    testTag = "transport_bar_visible_toggle",
                )
            }

            LabeledChipRow(label = "Display") {
                ModeTabDisplayStyle.entries.forEach { ds ->
                    BarOptionPill(
                        label = ds.label,
                        selected = transportBarConfig.displayStyle == ds,
                        onClick = {
                            onTransportBarConfigChange(
                                transportBarConfig.copy(displayStyle = ds),
                            )
                        },
                        testTag = "transport_bar_display_${ds.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Labels") {
                BarOptionPill(
                    label = if (transportBarConfig.showLatencyBadge) "Status Pill: ON" else "Status Pill: OFF",
                    selected = transportBarConfig.showLatencyBadge,
                    onClick = {
                        onTransportBarConfigChange(
                            transportBarConfig.copy(showLatencyBadge = !transportBarConfig.showLatencyBadge),
                        )
                    },
                    testTag = "transport_bar_latency_toggle",
                )
            }

            LabeledChipRow(label = "Size") {
                TransportBarSize.entries.forEach { sz ->
                    BarOptionPill(
                        label = sz.label,
                        selected = transportBarConfig.size == sz,
                        onClick = { onTransportBarConfigChange(transportBarConfig.copy(size = sz)) },
                        testTag = "transport_bar_size_${sz.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Shape") {
                BarShapeOption.entries.forEach { sh ->
                    BarOptionPill(
                        label = sh.label,
                        selected = transportBarConfig.shape == sh,
                        onClick = { onTransportBarConfigChange(transportBarConfig.copy(shape = sh)) },
                        testTag = "transport_bar_shape_${sh.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Style") {
                RemoteCanvasAppearance.entries.forEach { app ->
                    BarOptionPill(
                        label = app.label,
                        selected = transportBarConfig.appearance == app,
                        onClick = { onTransportBarConfigChange(transportBarConfig.copy(appearance = app)) },
                        testTag = "transport_bar_style_${app.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Position") {
                BarPlacement.entries.forEach { pos ->
                    BarOptionPill(
                        label = pos.label,
                        selected = transportBarConfig.placement == pos,
                        onClick = { onTransportBarConfigChange(transportBarConfig.copy(placement = pos)) },
                        testTag = "transport_bar_pos_${pos.name.lowercase()}",
                    )
                }
                if (transportBarConfig.placement == BarPlacement.MIDDLE) {
                    val safeMax = maxCanvasRows.coerceAtLeast(1)
                    BarOptionPill(
                        label = "Row −",
                        selected = false,
                        onClick = {
                            onTransportBarConfigChange(
                                transportBarConfig.copy(
                                    middleRowIndex = (transportBarConfig.middleRowIndex - 1).coerceIn(0, safeMax),
                                ),
                            )
                        },
                    )
                    Text(
                        text = "Row ${transportBarConfig.middleRowIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    BarOptionPill(
                        label = "Row +",
                        selected = false,
                        onClick = {
                            onTransportBarConfigChange(
                                transportBarConfig.copy(
                                    middleRowIndex = (transportBarConfig.middleRowIndex + 1).coerceIn(0, safeMax),
                                ),
                            )
                        },
                    )
                }
            }
        } else {
            LabeledChipRow(label = "Layout") {
                BarOptionPill(
                    label = "Grouped",
                    selected = !modeTabBarConfig.isSplit,
                    onClick = { if (modeTabBarConfig.isSplit) onSplitModeChange(false) },
                    testTag = "mode_bar_grouped_pill",
                )
                BarOptionPill(
                    label = "Separate",
                    selected = modeTabBarConfig.isSplit,
                    onClick = { if (!modeTabBarConfig.isSplit) onSplitModeChange(true) },
                    testTag = "mode_bar_split_pill",
                )
                BarOptionPill(
                    label = if (modeTabBarConfig.visible) "Shown" else "Hidden",
                    selected = modeTabBarConfig.visible,
                    onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(visible = !modeTabBarConfig.visible)) },
                    testTag = "mode_bar_visible_toggle",
                )
            }

            LabeledChipRow(label = "Labels") {
                ModeTabDisplayStyle.entries.forEach { ds ->
                    BarOptionPill(
                        label = ds.label,
                        selected = modeTabBarConfig.displayStyle == ds,
                        onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(displayStyle = ds)) },
                        testTag = "mode_bar_display_${ds.name.lowercase()}",
                    )
                }
                BarOptionPill(
                    label = "Remote",
                    selected = modeTabBarConfig.showRemoteTab,
                    onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(showRemoteTab = !modeTabBarConfig.showRemoteTab)) },
                    testTag = "mode_tab_toggle_remote",
                )
                BarOptionPill(
                    label = "Keys",
                    selected = modeTabBarConfig.showKeysTab,
                    onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(showKeysTab = !modeTabBarConfig.showKeysTab)) },
                    testTag = "mode_tab_toggle_keys",
                )
                BarOptionPill(
                    label = "Touch",
                    selected = modeTabBarConfig.showTouchTab,
                    onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(showTouchTab = !modeTabBarConfig.showTouchTab)) },
                    testTag = "mode_tab_toggle_touch",
                )
                BarOptionPill(
                    label = "Media",
                    selected = showMediaTab,
                    onClick = { onToggleMediaTab(!showMediaTab) },
                    testTag = "mode_tab_toggle_media",
                )
                BarOptionPill(
                    label = "123",
                    selected = showNumpadTab,
                    onClick = { onToggleNumpadTab(!showNumpadTab) },
                    testTag = "mode_tab_toggle_numpad",
                )
            }

            LabeledChipRow(label = "Size") {
                ModeBarSize.entries.forEach { sz ->
                    BarOptionPill(
                        label = "${sz.label} ${sz.heightDp}",
                        selected = modeTabBarConfig.size == sz,
                        onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(size = sz)) },
                        testTag = "mode_bar_size_${sz.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Shape") {
                BarShapeOption.entries.forEach { sh ->
                    BarOptionPill(
                        label = sh.label,
                        selected = modeTabBarConfig.shape == sh,
                        onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(shape = sh)) },
                        testTag = "mode_bar_shape_${sh.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Style") {
                RemoteCanvasAppearance.entries.forEach { app ->
                    BarOptionPill(
                        label = app.label,
                        selected = modeTabBarConfig.appearance == app,
                        onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(appearance = app)) },
                        testTag = "mode_bar_style_${app.name.lowercase()}",
                    )
                }
            }

            LabeledChipRow(label = "Position") {
                BarPlacement.entries.forEach { pos ->
                    BarOptionPill(
                        label = pos.label,
                        selected = modeTabBarConfig.placement == pos,
                        onClick = { onModeTabBarConfigChange(modeTabBarConfig.copy(placement = pos)) },
                        testTag = "mode_bar_pos_${pos.name.lowercase()}",
                    )
                }
                if (modeTabBarConfig.placement == BarPlacement.MIDDLE) {
                    val safeMax = maxCanvasRows.coerceAtLeast(1)
                    BarOptionPill(
                        label = "Row −",
                        selected = false,
                        onClick = {
                            onModeTabBarConfigChange(
                                modeTabBarConfig.copy(
                                    middleRowIndex = (modeTabBarConfig.middleRowIndex - 1).coerceIn(0, safeMax),
                                ),
                            )
                        },
                    )
                    Text(
                        text = "Row ${modeTabBarConfig.middleRowIndex + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    BarOptionPill(
                        label = "Row +",
                        selected = false,
                        onClick = {
                            onModeTabBarConfigChange(
                                modeTabBarConfig.copy(
                                    middleRowIndex = (modeTabBarConfig.middleRowIndex + 1).coerceIn(0, safeMax),
                                ),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledChipRow(
    label: String,
    content: @Composable () -> Unit,
) {
    val colors = JaasTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.width(52.dp),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
private fun BarLivePreviewStrip(
    editingBar: String,
    transportConfig: TransportBarConfig,
    modeConfig: ModeTabBarConfig,
    showMediaTab: Boolean,
    showNumpadTab: Boolean,
) {
    val colors = JaasTheme.colors
    val shapeOpt = if (editingBar == "TRANSPORT") transportConfig.shape else modeConfig.shape
    val previewShape = when (shapeOpt) {
        BarShapeOption.PILL -> RoundedCornerShape(22.dp)
        BarShapeOption.ROUNDED -> RoundedCornerShape(12.dp)
        BarShapeOption.SQUARE -> RoundedCornerShape(4.dp)
    }
    val placement = if (editingBar == "TRANSPORT") transportConfig.placement else modeConfig.placement
    val isGlass = if (editingBar == "TRANSPORT") {
        transportConfig.appearance == RemoteCanvasAppearance.LIQUID_GLASS
    } else {
        modeConfig.appearance == RemoteCanvasAppearance.LIQUID_GLASS
    }
    val isSplit = if (editingBar == "TRANSPORT") transportConfig.isSplit else modeConfig.isSplit
    val previewVisible = if (editingBar == "TRANSPORT") transportConfig.visible else modeConfig.visible

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.background.copy(alpha = if (colors.isDark) 0.55f else 0.75f))
            .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("bar_live_preview_strip"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Live Preview", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(
                text = if (!previewVisible) "Hidden" else "${placement.label} · ${if (isSplit) "Separate" else "Grouped"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
            )
        }
        val bg = if (isGlass) Color.White.copy(alpha = if (colors.isDark) 0.16f else 0.54f) else colors.surfaceElevated
        val borderCol = if (isGlass) Color.White.copy(alpha = if (colors.isDark) 0.45f else 0.90f) else colors.buttonBorder
        val stripHeight = if (editingBar == "TRANSPORT") {
            if (transportConfig.size == TransportBarSize.SLIM || transportConfig.size == TransportBarSize.COMPACT_DOTS) 28.dp else 36.dp
        } else {
            if (modeConfig.size == ModeBarSize.SLIM) 28.dp else 36.dp
        }

        if (!previewVisible) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().height(stripHeight),
            ) {
                Text("Bar hidden on remote", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            }
        } else if (editingBar == "TRANSPORT") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isSplit) 8.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSplit) {
                    listOf("BT", "Wi-Fi").forEachIndexed { idx, lbl ->
                        val previewText = when {
                            transportConfig.size == TransportBarSize.COMPACT_DOTS -> "●"
                            transportConfig.displayStyle == ModeTabDisplayStyle.ICON_ONLY -> "◉"
                            transportConfig.displayStyle == ModeTabDisplayStyle.TEXT_ONLY -> lbl
                            else -> "◉ $lbl"
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(stripHeight)
                                .clip(previewShape)
                                .background(if (idx == 0) colors.accent.copy(alpha = 0.22f) else bg)
                                .border(1.dp, if (idx == 0) colors.accent else borderCol, previewShape),
                        ) {
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx == 0) colors.accent else colors.textPrimary,
                            )
                        }
                    }
                } else {
                    val groupedPreviewText = when {
                        transportConfig.size == TransportBarSize.COMPACT_DOTS -> "●  ●"
                        transportConfig.displayStyle == ModeTabDisplayStyle.ICON_ONLY -> "◉  ◉"
                        transportConfig.displayStyle == ModeTabDisplayStyle.TEXT_ONLY -> "BT  ·  Wi-Fi"
                        else -> "◉ BT  ·  ◉ Wi-Fi"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(stripHeight)
                            .clip(previewShape)
                            .background(bg)
                            .border(1.dp, borderCol, previewShape)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = groupedPreviewText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                        )
                        if (transportConfig.showLatencyBadge) {
                            Text(
                                text = if (transportConfig.size == TransportBarSize.COMPACT_DOTS) "●" else "● Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.success,
                            )
                        }
                    }
                }
            }
        } else {
            val labels = buildList {
                if (modeConfig.showRemoteTab) add("Remote")
                if (modeConfig.showKeysTab) add("Keys")
                if (modeConfig.showTouchTab) add("Touch")
                if (showMediaTab) add("Media")
                if (showNumpadTab) add("123")
            }.ifEmpty { listOf("Remote") }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stripHeight)
                    .then(
                        if (!isSplit) {
                            Modifier.clip(previewShape).background(bg).border(1.dp, borderCol, previewShape).padding(3.dp)
                        } else Modifier,
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (isSplit) 6.dp else 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                labels.forEachIndexed { idx, lbl ->
                    val display = when (modeConfig.displayStyle) {
                        ModeTabDisplayStyle.ICON_ONLY -> "•"
                        ModeTabDisplayStyle.TEXT_ONLY -> lbl
                        ModeTabDisplayStyle.ICON_AND_TEXT -> "• $lbl"
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(stripHeight - if (isSplit) 0.dp else 6.dp)
                            .clip(previewShape)
                            .background(
                                when {
                                    idx == 0 -> colors.accent.copy(alpha = 0.22f)
                                    isSplit -> bg
                                    else -> Color.Transparent
                                },
                            )
                            .border(
                                if (isSplit || idx == 0) 1.dp else 0.dp,
                                if (idx == 0) colors.accent else if (isSplit) borderCol else Color.Transparent,
                                previewShape,
                            ),
                    ) {
                        Text(
                            text = display,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == 0) colors.accent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val colors = JaasTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.20f) else colors.surfaceElevated)
            .border(1.dp, if (selected) colors.accent else colors.buttonBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.accent else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScrimSliderRow(
    customBackground: CustomBackgroundConfig,
    accent: Color,
    onChange: (CustomBackgroundConfig) -> Unit,
) {
    val colors = JaasTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (customBackground.overlayIsLight) "Light Scrim" else "Dark Scrim",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Text(
                text = "${(customBackground.overlayDim * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
            )
        }
        Slider(
            value = customBackground.overlayDim.coerceIn(0f, CustomBackgroundConfig.MAX_OVERLAY_DIM),
            onValueChange = { onChange(customBackground.copy(overlayDim = it)) },
            valueRange = 0f..CustomBackgroundConfig.MAX_OVERLAY_DIM,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scrim_dim_slider"),
        )
    }
}

@Composable
private fun SurfaceFinishSlidersSection(
    selectedTheme: RemoteSurfaceTheme,
    customBackground: CustomBackgroundConfig,
    accent: Color,
    onChange: (CustomBackgroundConfig) -> Unit,
) {
    val colors = JaasTheme.colors
    val latestBg by rememberUpdatedState(customBackground)
    val safeOpacity = customBackground.buttonGlassOpacity.coerceIn(
        CustomBackgroundConfig.MIN_BUTTON_OPACITY,
        CustomBackgroundConfig.MAX_BUTTON_OPACITY,
    )
    val safeBlur = customBackground.bgBlurPercent.coerceIn(0f, 1f)
    val safeFrost = customBackground.buttonFrost.coerceIn(0f, 1f)
    val effectiveProjection = customBackground.effectiveButtonProjection(selectedTheme)
    val effectiveShadow = customBackground.effectiveButtonShadow(selectedTheme)
    val hasCustomFinish = safeBlur > 0.005f ||
        kotlin.math.abs(safeFrost - CustomBackgroundConfig.DEFAULT_BUTTON_FROST) > 0.005f ||
        customBackground.buttonProjection != null ||
        customBackground.buttonShadow != null ||
        kotlin.math.abs(safeOpacity - 0.85f) > 0.005f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.55f else 0.72f))
            .border(1.dp, colors.buttonBorder.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Surface & Glass Controls",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
            )
            if (hasCustomFinish) {
                TextButton(
                    onClick = {
                        onChange(
                            latestBg.copy(
                                buttonGlassOpacity = 0.85f,
                                bgBlurPercent = 0f,
                                buttonFrost = CustomBackgroundConfig.DEFAULT_BUTTON_FROST,
                                buttonProjection = null,
                                buttonShadow = null,
                            ),
                        )
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_surface_finish_button"),
                ) {
                    Text("Reset Finish", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        SurfaceSliderRow(
            label = "Button Opacity",
            value = safeOpacity,
            valueRange = CustomBackgroundConfig.MIN_BUTTON_OPACITY..CustomBackgroundConfig.MAX_BUTTON_OPACITY,
            valueText = "${(safeOpacity * 100f).roundToInt()}%",
            accent = accent,
            testTag = "button_opacity_slider",
            onValueChange = { onChange(latestBg.copy(buttonGlassOpacity = it)) },
        )
        SurfaceSliderRow(
            label = "BG Blur",
            value = safeBlur,
            valueRange = 0f..1f,
            valueText = "${(safeBlur * 100f).roundToInt()}%",
            accent = accent,
            testTag = "bg_blur_slider",
            onValueChange = { onChange(latestBg.copy(bgBlurPercent = it)) },
        )
        SurfaceSliderRow(
            label = "Button Frost",
            value = safeFrost,
            valueRange = 0f..1f,
            valueText = "${(safeFrost * 100f).roundToInt()}%",
            accent = accent,
            testTag = "button_frost_slider",
            onValueChange = { onChange(latestBg.copy(buttonFrost = it)) },
        )
        SurfaceSliderRow(
            label = "Button Projection",
            value = effectiveProjection,
            valueRange = 0f..1f,
            valueText = "${(effectiveProjection * 100f).roundToInt()}%",
            accent = accent,
            testTag = "button_projection_slider",
            onValueChange = { onChange(latestBg.copy(buttonProjection = it)) },
        )
        SurfaceSliderRow(
            label = "Button Shadow",
            value = effectiveShadow,
            valueRange = 0f..1f,
            valueText = "${(effectiveShadow * 100f).roundToInt()}%",
            accent = accent,
            testTag = "button_shadow_slider",
            onValueChange = { onChange(latestBg.copy(buttonShadow = it)) },
        )
    }
}

@Composable
private fun SurfaceSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    accent: Color,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    val colors = JaasTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

@Composable
private fun RemoteModelCard(
    model: RemoteScreenModel,
    theme: RemoteSurfaceTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JaasTheme.colors
    val previewBg = parseAccentColor(theme.bgHex)
    val previewBtn = parseAccentColor(theme.buttonHex)
    val previewAccent = parseAccentColor(theme.accentHex)
    val previewBorder = parseAccentColor(theme.borderHex)
    val gradStops = listOfNotNull(
        theme.gradientStartHex?.let { parseAccentColor(it) },
        theme.gradientMidHex?.let { parseAccentColor(it) },
        theme.gradientEndHex?.let { parseAccentColor(it) },
    )
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.surfaceElevated)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) colors.accent else colors.buttonBorder,
                shape = cardShape,
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("model_card_${model.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Live mini-preview drawn directly from the model's real 12-subcolumn integer grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(
                    if (gradStops.size >= 2) {
                        Modifier.background(Brush.verticalGradient(gradStops))
                    } else {
                        Modifier.background(previewBg)
                    },
                )
                .border(1.dp, previewBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(5.dp),
        ) {
            val previewItems = RemoteGridEngine.itemsForModel(model)
            val totalRows = (RemoteGridEngine.maxRowCount(previewItems)).coerceAtLeast(1)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gap = 2.dp.toPx()
                val cellW = (size.width + gap) / RemoteGridEngine.GRID_COLUMNS.toFloat()
                val cellH = (size.height - gap * (totalRows - 1)) / totalRows.toFloat()
                previewItems.forEach { item ->
                    val x = item.col * cellW
                    val y = item.row * (cellH + gap)
                    val w = (item.colSpan * cellW - gap).coerceAtLeast(1f)
                    val h = (item.rowSpan * cellH + (item.rowSpan - 1) * gap).coerceAtLeast(1f)
                    val fill = when {
                        item.action == RemoteGridEngine.NAV_DPAD ||
                            item.action == RemoteGridEngine.NAV_TRACKPAD ||
                            item.action == RemoteGridEngine.NAV_JOYSTICK -> previewAccent.copy(alpha = 0.38f)
                        item.accentColorHex != null -> parseAccentColor(item.accentColorHex).copy(alpha = 0.55f)
                        else -> previewBtn
                    }
                    val radius = when (item.shape) {
                        RemoteCanvasShape.CIRCLE, RemoteCanvasShape.PILL, RemoteCanvasShape.OVAL -> minOf(w, h) / 2f
                        RemoteCanvasShape.SQUARE -> 1.5.dp.toPx()
                        RemoteCanvasShape.SQUIRCLE -> 4.dp.toPx()
                        RemoteCanvasShape.ROUNDED_SQUARE -> 3.dp.toPx()
                    }
                    if (item.action == RemoteGridEngine.NAV_JOYSTICK) {
                        val side = minOf(w, h)
                        val cx = x + w / 2f
                        val cy = y + h / 2f
                        drawCircle(color = fill, radius = side / 2f, center = Offset(cx, cy))
                        drawCircle(color = previewAccent.copy(alpha = 0.85f), radius = side * 0.24f, center = Offset(cx, cy))
                    } else {
                        drawRoundRect(
                            color = fill,
                            topLeft = Offset(x, y),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = model.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = model.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Modal bottom sheet wrapping [RemoteModelsAndThemesPicker] for `⋮` menu access. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteModelsSheet(
    selectedModel: RemoteScreenModel,
    selectedTheme: RemoteSurfaceTheme,
    selectedDPadStyle: DPadStyle = DPadStyle.CLASSIC_CIRCLE,
    onSelectModel: (RemoteScreenModel) -> Unit,
    onSelectTheme: (RemoteSurfaceTheme) -> Unit,
    onSelectDPadStyle: (DPadStyle) -> Unit = {},
    customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    onCustomBackgroundChange: (CustomBackgroundConfig) -> Unit = {},
    onClearCustomBackground: () -> Unit = {},
    transportBarConfig: TransportBarConfig = TransportBarConfig(),
    modeTabBarConfig: ModeTabBarConfig = ModeTabBarConfig(),
    showMediaTab: Boolean = false,
    showNumpadTab: Boolean = false,
    onTransportBarConfigChange: (TransportBarConfig) -> Unit = {},
    onModeTabBarConfigChange: (ModeTabBarConfig) -> Unit = {},
    onToggleMediaTab: (Boolean) -> Unit = {},
    onToggleNumpadTab: (Boolean) -> Unit = {},
    onResetBars: () -> Unit = {},
    onSplitTransportChange: (Boolean) -> Unit = { split ->
        onTransportBarConfigChange(transportBarConfig.copy(isSplit = split))
    },
    onSplitModeChange: (Boolean) -> Unit = { split ->
        onModeTabBarConfigChange(modeTabBarConfig.copy(isSplit = split))
    },
    onDismiss: () -> Unit,
) {
    val colors = JaasTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Look, D-Pad & Models",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                    Text("Done")
                }
            }
            RemoteModelsAndThemesPicker(
                selectedModel = selectedModel,
                selectedTheme = selectedTheme,
                selectedDPadStyle = selectedDPadStyle,
                onSelectModel = onSelectModel,
                onSelectTheme = onSelectTheme,
                onSelectDPadStyle = onSelectDPadStyle,
                customBackground = customBackground,
                onCustomBackgroundChange = onCustomBackgroundChange,
                onClearCustomBackground = onClearCustomBackground,
                transportBarConfig = transportBarConfig,
                modeTabBarConfig = modeTabBarConfig,
                showMediaTab = showMediaTab,
                showNumpadTab = showNumpadTab,
                onTransportBarConfigChange = onTransportBarConfigChange,
                onModeTabBarConfigChange = onModeTabBarConfigChange,
                onToggleMediaTab = onToggleMediaTab,
                onToggleNumpadTab = onToggleNumpadTab,
                onResetBars = onResetBars,
                onSplitTransportChange = onSplitTransportChange,
                onSplitModeChange = onSplitModeChange,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Modal bottom sheet for adding a new control OR swapping an existing button's action/app. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FreeformAddOrSwapSheet(
    title: String,
    installedApps: List<TvAppItem>,
    savedMacros: List<InputCustomButton>,
    hiddenItems: List<RemoteCanvasItem>,
    excludeFullWidgets: Boolean = false,
    onPickShortcut: (
        label: String,
        action: String,
        iconKey: String,
        colSpan: Int,
        rowSpan: Int,
        shape: RemoteCanvasShape,
        accentHex: String?,
    ) -> Unit,
    onUnhideItem: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JaasTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                    Text("Close")
                }
            }

            if (hiddenItems.isNotEmpty()) {
                Text("Hidden", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    hiddenItems.forEach { hidden ->
                        AddSheetChip(
                            label = hidden.label,
                            icon = Icons.Rounded.Visibility,
                            accent = colors.warning,
                            onClick = {
                                onUnhideItem(hidden.id)
                                onDismiss()
                            },
                        )
                    }
                }
            }

            Text("Commands & Widgets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filteredBuiltIns = if (excludeFullWidgets) {
                    RemoteGridEngine.ADDABLE_BUILT_INS.filterNot {
                        it.action == RemoteGridEngine.NAV_DPAD ||
                            it.action == RemoteGridEngine.NAV_TRACKPAD ||
                            it.action == RemoteGridEngine.NAV_VOL_ROCKER ||
                            it.action == RemoteGridEngine.NAV_CH_ROCKER
                    }
                } else {
                    RemoteGridEngine.ADDABLE_BUILT_INS
                }
                filteredBuiltIns.forEach { entry ->
                    val isAppShortcut = TvAppIconResolver.isAppShortcutAction(
                        action = entry.action,
                        label = entry.label,
                        id = entry.id,
                    )
                    val isInput = TvAppIconResolver.isInputShortcut(
                        action = entry.action,
                        label = entry.label,
                        id = entry.id,
                    )
                    val cachedIconPath = remember(entry.action, entry.label, installedApps) {
                        if (isAppShortcut) {
                            TvAppIconResolver.resolveCachedIconPath(entry.action, entry.label, installedApps)
                        } else {
                            null
                        }
                    }
                    AddSheetChip(
                        label = entry.label,
                        icon = if (isInput) Icons.AutoMirrored.Rounded.Input else canvasIconForKey(entry.iconKey),
                        accent = entry.defaultAccentHex?.let { parseAccentColor(it) } ?: colors.accent,
                        leadingIcon = if (isAppShortcut) {
                            {
                                TvAppOriginalIcon(
                                    appName = entry.label,
                                    localIconPath = cachedIconPath,
                                    actionOrPackage = entry.action,
                                    size = 22.dp,
                                    cornerRadius = 6.dp,
                                    accentHex = entry.defaultAccentHex,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            onPickShortcut(
                                entry.label,
                                entry.action,
                                entry.iconKey,
                                entry.defaultColSpan,
                                entry.defaultRowSpan,
                                entry.defaultShape,
                                entry.defaultAccentHex,
                            )
                            onDismiss()
                        },
                    )
                }
            }

            if (savedMacros.isNotEmpty()) {
                Text("Saved Macros", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    savedMacros.forEach { macro ->
                        AddSheetChip(
                            label = macro.label,
                            icon = Icons.Rounded.Bolt,
                            accent = colors.accent,
                            onClick = {
                                onPickShortcut(
                                    macro.label,
                                    "${RemoteGridEngine.ACTION_MACRO_PREFIX}${macro.id}",
                                    "macro",
                                    6,
                                    1,
                                    RemoteCanvasShape.PILL,
                                    null,
                                )
                                onDismiss()
                            },
                        )
                    }
                }
            }

            if (installedApps.isNotEmpty()) {
                Text("Installed TV Apps", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    installedApps.take(40).forEach { app ->
                        AddSheetChip(
                            label = app.effectiveLabel,
                            icon = Icons.Rounded.Apps,
                            accent = app.accentColorHex?.let { parseAccentColor(it) } ?: colors.accent,
                            leadingIcon = {
                                TvAppOriginalIcon(
                                    appName = app.effectiveLabel,
                                    localIconPath = app.localIconPath,
                                    actionOrPackage = app.packageName,
                                    size = 22.dp,
                                    cornerRadius = 6.dp,
                                    accentHex = app.accentColorHex,
                                )
                            },
                            onClick = {
                                onPickShortcut(
                                    app.effectiveLabel,
                                    "${RemoteGridEngine.ACTION_APP_PREFIX}${app.packageName}",
                                    "app",
                                    6,
                                    1,
                                    RemoteCanvasShape.ROUNDED_SQUARE,
                                    app.accentColorHex,
                                )
                                onDismiss()
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AddSheetChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = JaasTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.background.copy(alpha = 0.55f))
            .border(1.dp, colors.buttonBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        } else {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
