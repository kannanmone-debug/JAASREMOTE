package com.example.jaasremote.domain.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min
import kotlin.math.roundToInt

/** Six distinct button shapes selectable per-button or applied globally. */
enum class RemoteCanvasShape(val label: String) {
    CIRCLE("Round"),
    OVAL("Oval"),
    SQUARE("Square"),
    ROUNDED_SQUARE("Rounded"),
    PILL("Pill"),
    SQUIRCLE("Squircle");

    companion object {
        fun fromStored(raw: String?): RemoteCanvasShape =
            if (raw.isNullOrBlank()) ROUNDED_SQUARE
            else runCatching { valueOf(raw) }.getOrDefault(ROUNDED_SQUARE)
    }
}

/** Visual style options for grid Remote controls (4 classic + 6 rich tactile finishes). */
enum class RemoteCanvasAppearance(val label: String) {
    PLAIN_FLAT("Flat"),
    SOLID("Solid"),
    LIQUID_GLASS("Glass"),
    OUTLINE("Outline"),
    MINIMAL("Minimal"),
    NEUMORPHIC("Soft 3D"),
    BRUSHED_METAL("Metal"),
    NEON_CYBER("Neon Glow"),
    CERAMIC_GLOSS("Glossy"),
    CARBON_MATTE("Carbon"),
    RETRO_RUBBER("Retro");

    companion object {
        fun fromStored(raw: String?): RemoteCanvasAppearance =
            if (raw.isNullOrBlank()) SOLID
            else runCatching { valueOf(raw) }.getOrDefault(SOLID)
    }
}

/** Five interactive Volume / Channel control styles selectable in Edit Mode. */
enum class VolumeControlStyle(val displayName: String) {
    ROCKER("Rocker"),
    SLIDER("Slider"),
    GEAR_DIAL("Gear"),
    RADIO_SWITCH("Switch"),
    STEPPED_BARS("Steps");

    companion object {
        fun fromStored(raw: String?): VolumeControlStyle =
            if (raw.isNullOrBlank()) ROCKER
            else runCatching { valueOf(raw) }.getOrDefault(ROCKER)
    }
}

/** Dual operating modes for the Virtual Joystick / Thumb Puck control. */
enum class JoystickMode(val displayName: String) {
    DPAD("D-Pad"),
    CURSOR("Mouse");

    companion object {
        fun fromStored(raw: String?): JoystickMode =
            if (raw.isNullOrBlank()) DPAD
            else runCatching { valueOf(raw) }.getOrDefault(DPAD)
    }
}

/** Label visibility options for grid Remote controls. */
enum class RemoteCanvasLabelMode(val label: String) {
    ICON_AND_TEXT("Both"),
    ICON_ONLY("Icon"),
    TEXT_ONLY("Text"),
}

/** Internal content & multi-slot rocker orientation. */
enum class RemoteButtonOrientation(val label: String) {
    HORIZONTAL("Horizontal"),
    VERTICAL("Vertical");

    companion object {
        fun fromStored(raw: String?): RemoteButtonOrientation =
            if (raw.isNullOrBlank()) HORIZONTAL
            else runCatching { valueOf(raw) }.getOrDefault(HORIZONTAL)
    }
}

typealias RemoteControlOrientation = RemoteButtonOrientation

/** One-tap horizontal alignment targets inside the 12-subcolumn grid or Free Canvas. */
enum class RemoteGridHorizontalAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

/** Controls whether the remote canvas snaps to the 12-subcolumn grid or uses fixed-dp Free Canvas placement. */
enum class CanvasLayoutMode(val label: String) {
    GRID("Grid"),
    FREE("Free");

    companion object {
        fun fromStored(raw: String?): CanvasLayoutMode =
            if (raw.isNullOrBlank()) GRID
            else runCatching { valueOf(raw) }.getOrDefault(GRID)
    }
}

typealias RemoteCanvasMode = CanvasLayoutMode

/** Optional alignment guide coordinates flashed while dragging in Free Canvas mode. */
data class FreeAlignGuides(
    val verticalGuideXdp: Float? = null,
    val horizontalGuideYdp: Float? = null,
    val matchedNeighborId: String? = null,
    val sizeMatchLabel: String? = null,
)

/** Result of magnetic snap evaluation (`6.dp` threshold) while dragging in Free Canvas mode. */
data class FreeSnapResult(
    val snappedXdp: Float,
    val snappedYdp: Float,
    val guides: FreeAlignGuides,
)

/** Selectable spacing gap presets between remote controls. */
enum class GridSpacingPreset(val label: String, val shortLabel: String, val dpValue: Float) {
    TIGHT("Tight (2dp)", "Tight", 2f),
    COMPACT("Compact (4dp)", "Compact", 4f),
    NORMAL("Normal (8dp)", "Normal", 8f),
    SPACIOUS("Spacious (12dp)", "Spacious", 12f);

    companion object {
        fun fromStored(raw: String?): GridSpacingPreset =
            if (raw.isNullOrBlank()) NORMAL
            else runCatching { valueOf(raw) }.getOrDefault(NORMAL)
    }
}

/** Fixed, well-proportioned size presets for Edit Mode's Size tab and corner handle snapping. */
enum class RemoteButtonSizePreset(
    val label: String,
    val defaultColSpan: Int,
    val defaultRowSpan: Int,
    val heightDp: Float,
    val orientation: RemoteButtonOrientation = RemoteButtonOrientation.HORIZONTAL,
) {
    SMALL("Small", defaultColSpan = 3, defaultRowSpan = 1, heightDp = RemoteGridEngine.BASE_ROW_DP),
    MEDIUM("Medium", defaultColSpan = 6, defaultRowSpan = 1, heightDp = RemoteGridEngine.BASE_ROW_DP),
    WIDE("Wide", defaultColSpan = 12, defaultRowSpan = 1, heightDp = RemoteGridEngine.BASE_ROW_DP),
    TALL("Tall", defaultColSpan = 3, defaultRowSpan = 2, heightDp = 112f, orientation = RemoteButtonOrientation.VERTICAL),
    LARGE("Large", defaultColSpan = 9, defaultRowSpan = 4, heightDp = 216f),
}

/** Theme category grouping for clean visual browsing in Look / Themes picker. */
enum class ThemeCategory(val label: String) {
    DYNAMIC("Material You"),
    LIGHT("Light"),
    DARK("Dark"),
    GRADIENT("Gradient"),
}

/** Drives global button surface projection across all remote, bar, and studio controls. */
enum class ThemeButtonFinish(val label: String) {
    GLASS_PROJECTION("Glass Projection"),
    SOFT_FLAT("Soft Flat"),
    PLAIN_FLAT("Plain Flat");

    val isFlat: Boolean get() = this == PLAIN_FLAT || this == SOFT_FLAT
}

/** Twelve distinct built-in Remote Screen Models with live mini-preview cards. */
enum class RemoteScreenModel(val displayName: String, val subtitle: String) {
    CLASSIC_TV("Classic TV", "Balanced everyday remote"),
    REAL_TV_REMOTE("Real TV Remote", "Physical rocker layout"),
    APPLE_TV_TOUCH("Apple TV Touch", "Minimal swipe surface"),
    ONE_HAND_MINI("One-Hand Mini", "Thumb-zone controls"),
    TILE_DASHBOARD("Tile Dashboard", "Control-center grid"),
    CINEMA_NIGHT("Cinema Night", "Playback & theater"),
    SIRI_RING("Siri Ring", "Clickpad & slim bar"),
    GAMING_PAD("Gaming Pad", "Joystick & quick keys"),
    SENIOR_BIG("Senior Big", "Large clear buttons"),
    GLASS_FLOAT("Glass Float", "Airy floating pills"),
    MEDIA_HUB("Media Hub", "Playback & app dock"),
    TRACKPAD_PRO("Trackpad Pro", "Wide cursor & tools");

    companion object {
        fun fromStored(raw: String?): RemoteScreenModel =
            if (raw.isNullOrBlank()) CLASSIC_TV
            else runCatching { valueOf(raw) }.getOrDefault(CLASSIC_TV)
    }
}

/**
 * Curated theme collection usable with ANY Remote Screen Model:
 * 4 dedicated Plain Flat themes + Material You Dynamic + Light/Dark Solid (PLAIN_FLAT) + Glass/Gradient (GLASS_PROJECTION).
 */
enum class RemoteSurfaceTheme(
    val displayName: String,
    val shortName: String,
    val category: ThemeCategory,
    val bgHex: String,
    val surfaceHex: String,
    val buttonHex: String,
    val borderHex: String,
    val textHex: String,
    val mutedTextHex: String,
    val accentHex: String,
    val isDark: Boolean,
    val buttonFinish: ThemeButtonFinish = ThemeButtonFinish.PLAIN_FLAT,
    val isDynamic: Boolean = false,
    val gradientStartHex: String? = null,
    val gradientMidHex: String? = null,
    val gradientEndHex: String? = null,
) {
    // 1. Material You Dynamic
    DYNAMIC_LIGHT(
        displayName = "Dynamic Light",
        shortName = "Dyn Light",
        category = ThemeCategory.DYNAMIC,
        bgHex = "#F4F7FB",
        surfaceHex = "#FFFFFF",
        buttonHex = "#FFFFFF",
        borderHex = "#CFD9EA",
        textHex = "#141824",
        mutedTextHex = "#5A657A",
        accentHex = "#3B5BDB",
        isDark = false,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
        isDynamic = true,
    ),
    DYNAMIC_DARK(
        displayName = "Dynamic Dark",
        shortName = "Dyn Dark",
        category = ThemeCategory.DYNAMIC,
        bgHex = "#0B0F17",
        surfaceHex = "#141B29",
        buttonHex = "#1B2436",
        borderHex = "#2E3B54",
        textHex = "#F4F7FC",
        mutedTextHex = "#9AA8C2",
        accentHex = "#60A5FA",
        isDark = true,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
        isDynamic = true,
    ),
    FLAT_MATERIAL(
        displayName = "Flat Material",
        shortName = "Flat Mat",
        category = ThemeCategory.DYNAMIC,
        bgHex = "#F3F4F6",
        surfaceHex = "#ECEEF2",
        buttonHex = "#FFFFFF",
        borderHex = "#DCE0E6",
        textHex = "#111827",
        mutedTextHex = "#4B5563",
        accentHex = "#2563EB",
        isDark = false,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
        isDynamic = true,
    ),

    // 2. Dedicated Plain / Flat Themes (zero specular rim, zero bevel, zero shadow)
    FLAT_LIGHT(
        displayName = "Flat Light",
        shortName = "Flat Light",
        category = ThemeCategory.LIGHT,
        bgHex = "#F3F4F6",
        surfaceHex = "#ECEEF2",
        buttonHex = "#FFFFFF",
        borderHex = "#E1E4EA",
        textHex = "#111827",
        mutedTextHex = "#525A66",
        accentHex = "#2563EB",
        isDark = false,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),
    FLAT_DARK(
        displayName = "Flat Dark",
        shortName = "Flat Dark",
        category = ThemeCategory.DARK,
        bgHex = "#121316",
        surfaceHex = "#181A1F",
        buttonHex = "#1E2026",
        borderHex = "#2C3039",
        textHex = "#F3F4F6",
        mutedTextHex = "#9CA3AF",
        accentHex = "#60A5FA",
        isDark = true,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),
    FLAT_AMOLED(
        displayName = "Flat AMOLED",
        shortName = "Flat OLED",
        category = ThemeCategory.DARK,
        bgHex = "#000000",
        surfaceHex = "#0A0A0C",
        buttonHex = "#1C1C1E",
        borderHex = "#2C2C2E",
        textHex = "#F5F5F7",
        mutedTextHex = "#98989F",
        accentHex = "#38BDF8",
        isDark = true,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),

    // 3. Light Solid Themes (PLAIN_FLAT by default)
    LIGHT_FROST(
        displayName = "Light Frost",
        shortName = "Light",
        category = ThemeCategory.LIGHT,
        bgHex = "#F4F7FB",
        surfaceHex = "#EBF0F6",
        buttonHex = "#FFFFFF",
        borderHex = "#D4DCE8",
        textHex = "#111827",
        mutedTextHex = "#4B5565",
        accentHex = "#3B5BDB",
        isDark = false,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),
    WARM_SAND(
        displayName = "Warm Sand",
        shortName = "Sand",
        category = ThemeCategory.LIGHT,
        bgHex = "#F5EFE6",
        surfaceHex = "#EFE7DB",
        buttonHex = "#FFFDF9",
        borderHex = "#DDD2C0",
        textHex = "#292018",
        mutedTextHex = "#6E5F4E",
        accentHex = "#C26D2D",
        isDark = false,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),
    MINT_BREEZE(
        displayName = "Mint Breeze",
        shortName = "Mint",
        category = ThemeCategory.LIGHT,
        bgHex = "#EAF3F0",
        surfaceHex = "#E1EEEA",
        buttonHex = "#FFFFFF",
        borderHex = "#CFE0DC",
        textHex = "#1F2D2A",
        mutedTextHex = "#4D615C",
        accentHex = "#146B54",
        isDark = false,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
        gradientStartHex = "#F4FAF8",
        gradientMidHex = "#EAF3F0",
        gradientEndHex = "#E3EEEC",
    ),
    LAVENDER_MIST(
        displayName = "Lavender Mist",
        shortName = "Lavender",
        category = ThemeCategory.LIGHT,
        bgHex = "#F3F0FA",
        surfaceHex = "#EBE6F5",
        buttonHex = "#FCF9FF",
        borderHex = "#D8CEEE",
        textHex = "#1F1638",
        mutedTextHex = "#5E5180",
        accentHex = "#7C3AED",
        isDark = false,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),

    // 4. Dark Solid & Glass Themes
    MIDNIGHT_OLED(
        displayName = "Midnight OLED",
        shortName = "Midnight",
        category = ThemeCategory.DARK,
        bgHex = "#000000",
        surfaceHex = "#080A0F",
        buttonHex = "#151821",
        borderHex = "#262B38",
        textHex = "#F8FAFC",
        mutedTextHex = "#94A3B8",
        accentHex = "#22D3EE",
        isDark = true,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),
    SLATE_GLASS(
        displayName = "Slate Glass",
        shortName = "Slate",
        category = ThemeCategory.DARK,
        bgHex = "#0F172A",
        surfaceHex = "#1A2338",
        buttonHex = "#222E46",
        borderHex = "#3B4B6B",
        textHex = "#F1F5F9",
        mutedTextHex = "#A0B0C8",
        accentHex = "#60A5FA",
        isDark = true,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
    ),
    OCEAN_BLUE(
        displayName = "Ocean Blue",
        shortName = "Ocean",
        category = ThemeCategory.DARK,
        bgHex = "#081B33",
        surfaceHex = "#0E2747",
        buttonHex = "#15345C",
        borderHex = "#29568A",
        textHex = "#F0F9FF",
        mutedTextHex = "#93C5FD",
        accentHex = "#38BDF8",
        isDark = true,
        buttonFinish = ThemeButtonFinish.PLAIN_FLAT,
    ),

    // 5. Gradient Themes (4) — GLASS_PROJECTION
    SUNRISE(
        displayName = "Sunrise",
        shortName = "Sunrise",
        category = ThemeCategory.GRADIENT,
        bgHex = "#FFE8D6",
        surfaceHex = "#FFF8F3",
        buttonHex = "#FFFFFF",
        borderHex = "#EFC3B4",
        textHex = "#2D1624",
        mutedTextHex = "#6D4454",
        accentHex = "#E05A47",
        isDark = false,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
        gradientStartHex = "#FFD6BA",
        gradientMidHex = "#FFEAA8",
        gradientEndHex = "#E5D4FF",
    ),
    SKY_HORIZON(
        displayName = "Sky Horizon",
        shortName = "Horizon",
        category = ThemeCategory.GRADIENT,
        bgHex = "#E6F4FE",
        surfaceHex = "#F7FCFF",
        buttonHex = "#FFFFFF",
        borderHex = "#BDDFF4",
        textHex = "#0F2638",
        mutedTextHex = "#466882",
        accentHex = "#0284C7",
        isDark = false,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
        gradientStartHex = "#CDE9FF",
        gradientMidHex = "#E2F7FA",
        gradientEndHex = "#D8F5E5",
    ),
    AURORA(
        displayName = "Aurora",
        shortName = "Aurora",
        category = ThemeCategory.GRADIENT,
        bgHex = "#0B2438",
        surfaceHex = "#12294A",
        buttonHex = "#1B355C",
        borderHex = "#385B8E",
        textHex = "#F0FDFA",
        mutedTextHex = "#99E2DF",
        accentHex = "#2DD4BF",
        isDark = true,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
        gradientStartHex = "#0D4F5C",
        gradientMidHex = "#1E2B6B",
        gradientEndHex = "#3A1D6E",
    ),
    SUNSET_GLOW(
        displayName = "Sunset Glow",
        shortName = "Sunset",
        category = ThemeCategory.GRADIENT,
        bgHex = "#2B102E",
        surfaceHex = "#24112B",
        buttonHex = "#351A3E",
        borderHex = "#68356E",
        textHex = "#FFF1F5",
        mutedTextHex = "#F5B5CA",
        accentHex = "#FB7185",
        isDark = true,
        buttonFinish = ThemeButtonFinish.GLASS_PROJECTION,
        gradientStartHex = "#D94E5A",
        gradientMidHex = "#8C226D",
        gradientEndHex = "#120A24",
    );

    val defaultButtonProjection: Float
        get() = if (buttonFinish == ThemeButtonFinish.PLAIN_FLAT) 0f else 0.85f

    val defaultButtonShadow: Float
        get() = if (buttonFinish == ThemeButtonFinish.PLAIN_FLAT) 0f else 0.45f

    companion object {
        fun fromStored(raw: String?): RemoteSurfaceTheme = when {
            raw.isNullOrBlank() -> MIDNIGHT_OLED
            raw == "EMERALD_DARK" -> MINT_BREEZE
            else -> runCatching { valueOf(raw) }.getOrDefault(MIDNIGHT_OLED)
        }
    }
}

/** Custom background mode selectable right under Theme. */
enum class RemoteBackgroundMode(val label: String) {
    THEME_DEFAULT("Theme Default"),
    CUSTOM_COLOR("Custom Color"),
    CUSTOM_GRADIENT("Custom Gradient"),
    CUSTOM_PHOTO("Photo");

    companion object {
        fun fromStored(raw: String?): RemoteBackgroundMode =
            if (raw.isNullOrBlank()) THEME_DEFAULT
            else runCatching { valueOf(raw) }.getOrDefault(THEME_DEFAULT)
    }
}

enum class GradientDirection(val label: String) {
    VERTICAL("Vertical"),
    DIAGONAL("Diagonal");

    companion object {
        fun fromStored(raw: String?): GradientDirection =
            if (raw.isNullOrBlank()) VERTICAL
            else runCatching { valueOf(raw) }.getOrDefault(VERTICAL)
    }
}

enum class PhotoScaleMode(val label: String) {
    CROP("Crop"),
    FIT("Fit");

    companion object {
        fun fromStored(raw: String?): PhotoScaleMode =
            if (raw.isNullOrBlank()) CROP
            else runCatching { valueOf(raw) }.getOrDefault(CROP)
    }
}

/** Persisted Custom Color / Gradient / Photo background & live surface finish settings. */
data class CustomBackgroundConfig(
    val mode: RemoteBackgroundMode = RemoteBackgroundMode.THEME_DEFAULT,
    val colorHex: String = "#1E293B",
    val gradientStartHex: String = "#3B82F6",
    val gradientEndHex: String = "#7C3AED",
    val gradientDirection: GradientDirection = GradientDirection.VERTICAL,
    val photoPath: String? = null,
    val photoRotationDeg: Int = 0,
    val photoScaleMode: PhotoScaleMode = PhotoScaleMode.CROP,
    val photoZoom: Float = 1.0f,
    val overlayDim: Float = 0.25f,
    val overlayIsLight: Boolean = false,
    val buttonGlassOpacity: Float = 0.85f,
    val bgBlurPercent: Float = 0f,
    val buttonFrost: Float = DEFAULT_BUTTON_FROST,
    /** Nullable override (`0f..1f`); `null` defers to the active theme's [RemoteSurfaceTheme.defaultButtonProjection]. */
    val buttonProjection: Float? = null,
    /** Nullable override (`0f..1f`); `null` defers to the active theme's [RemoteSurfaceTheme.defaultButtonShadow]. */
    val buttonShadow: Float? = null,
) {
    fun effectiveButtonProjection(theme: RemoteSurfaceTheme): Float =
        (buttonProjection ?: theme.defaultButtonProjection).coerceIn(0f, 1f)

    fun effectiveButtonShadow(theme: RemoteSurfaceTheme): Float =
        (buttonShadow ?: theme.defaultButtonShadow).coerceIn(0f, 1f)

    fun clamped(): CustomBackgroundConfig = copy(
        photoRotationDeg = RemoteGridEngine.normalizeRotation(photoRotationDeg),
        photoZoom = photoZoom.coerceIn(MIN_PHOTO_ZOOM, MAX_PHOTO_ZOOM),
        overlayDim = overlayDim.coerceIn(0f, MAX_OVERLAY_DIM),
        buttonGlassOpacity = buttonGlassOpacity.coerceIn(MIN_BUTTON_OPACITY, MAX_BUTTON_OPACITY),
        bgBlurPercent = bgBlurPercent.coerceIn(0f, 1f),
        buttonFrost = buttonFrost.coerceIn(0f, 1f),
        buttonProjection = buttonProjection?.coerceIn(0f, 1f),
        buttonShadow = buttonShadow?.coerceIn(0f, 1f),
    )

    companion object {
        const val MIN_PHOTO_ZOOM = 1.0f
        const val MAX_PHOTO_ZOOM = 2.5f
        const val MAX_OVERLAY_DIM = 0.75f
        const val MIN_BUTTON_OPACITY = 0.20f
        const val MAX_BUTTON_OPACITY = 1.0f
        const val DEFAULT_BUTTON_FROST = 0.50f

        val COLOR_PRESETS: List<String> = listOf(
            "#F8FAFC", "#F5EFE6", "#E2F2EE", "#EFE8FB",
            "#000000", "#0F172A", "#081B33", "#1A2E26",
            "#2B193D", "#3B1D1A",
        )
    }
}

object CustomBackgroundCodec {
    fun encode(config: CustomBackgroundConfig): String {
        val c = config.clamped()
        return JSONObject().apply {
            put("mode", c.mode.name)
            put("colorHex", c.colorHex)
            put("gradStart", c.gradientStartHex)
            put("gradEnd", c.gradientEndHex)
            put("gradDir", c.gradientDirection.name)
            c.photoPath?.let { put("photoPath", it) }
            put("photoRot", c.photoRotationDeg)
            put("photoScale", c.photoScaleMode.name)
            put("photoZoom", c.photoZoom.toDouble())
            put("overlayDim", c.overlayDim.toDouble())
            put("overlayLight", c.overlayIsLight)
            put("glassOpacity", c.buttonGlassOpacity.toDouble())
            put("bgBlur", c.bgBlurPercent.toDouble())
            put("btnFrost", c.buttonFrost.toDouble())
            c.buttonProjection?.let { put("btnProjection", it.toDouble()) }
            c.buttonShadow?.let { put("btnShadow", it.toDouble()) }
        }.toString()
    }

    fun decode(raw: String?): CustomBackgroundConfig {
        if (raw.isNullOrBlank()) return CustomBackgroundConfig()
        return runCatching {
            val obj = JSONObject(raw)
            val projection = if (obj.has("btnProjection") && !obj.isNull("btnProjection")) {
                obj.optDouble("btnProjection").toFloat().takeIf { !it.isNaN() }
            } else null
            val shadow = if (obj.has("btnShadow") && !obj.isNull("btnShadow")) {
                obj.optDouble("btnShadow").toFloat().takeIf { !it.isNaN() }
            } else null
            val blur = obj.optDouble("bgBlur", 0.0).toFloat().let { if (it.isNaN()) 0f else it }
            val frost = obj.optDouble("btnFrost", CustomBackgroundConfig.DEFAULT_BUTTON_FROST.toDouble())
                .toFloat()
                .let { if (it.isNaN()) CustomBackgroundConfig.DEFAULT_BUTTON_FROST else it }
            CustomBackgroundConfig(
                mode = RemoteBackgroundMode.fromStored(obj.optString("mode")),
                colorHex = obj.optString("colorHex", "#1E293B").ifBlank { "#1E293B" },
                gradientStartHex = obj.optString("gradStart", "#3B82F6").ifBlank { "#3B82F6" },
                gradientEndHex = obj.optString("gradEnd", "#7C3AED").ifBlank { "#7C3AED" },
                gradientDirection = GradientDirection.fromStored(obj.optString("gradDir")),
                photoPath = obj.optString("photoPath").takeIf { it.isNotBlank() },
                photoRotationDeg = obj.optInt("photoRot", 0),
                photoScaleMode = PhotoScaleMode.fromStored(obj.optString("photoScale")),
                photoZoom = obj.optDouble("photoZoom", 1.0).toFloat(),
                overlayDim = obj.optDouble("overlayDim", 0.25).toFloat(),
                overlayIsLight = obj.optBoolean("overlayLight", false),
                buttonGlassOpacity = obj.optDouble("glassOpacity", 0.85).toFloat(),
                bgBlurPercent = blur,
                buttonFrost = frost,
                buttonProjection = projection,
                buttonShadow = shadow,
            ).clamped()
        }.getOrDefault(CustomBackgroundConfig())
    }
}

/** Ten selectable D-Pad geometries shown in Customize -> Style and Remote Model switcher. */
enum class DPadStyle(val displayName: String, val subtitle: String) {
    CLASSIC_CIRCLE("Classic Circle", "Circular ring with OK center"),
    QUAD_CORNER("Quad Corner", "Rounded frame + 4 corners"),
    SQUIRCLE_TRACKPAD("Squircle Pad", "Soft swipe & tap pad"),
    CROSS_PLUS("Cross Plus", "Ergonomic + directional pad"),
    APPLE_TV_RING("Ring Clickpad", "Sleek outer ring + inner clickpad"),
    OCTAGON_PRO("Octagon Pro", "Beveled 8-side gaming pad"),
    FLOATING_ARROWS("Floating", "Frameless minimal arrow pills"),
    SPLIT_PILLS("Split Diamond", "4 separate directional keys"),
    JOYSTICK_PUCK("Thumb Puck", "Spring-back mini joystick"),
    RETRO_DISC("Retro Disc", "Concave classic TV disc");

    companion object {
        fun fromStored(raw: String?): DPadStyle =
            if (raw.isNullOrBlank()) CLASSIC_CIRCLE
            else runCatching { valueOf(raw) }.getOrDefault(CLASSIC_CIRCLE)
    }
}

/** Fixed ergonomic positions around the Quad Corner D-Pad frame. */
enum class QuadCornerSlot(
    val displayName: String,
    val defaultLabel: String,
    val defaultAction: String,
    val defaultIconKey: String,
) {
    TOP_LEFT("Top-Left", "Back", "CMD:BACK", "back"),
    TOP_RIGHT("Top-Right", "Home", "CMD:HOME", "home"),
    BOTTOM_LEFT("Bottom-Left", "Mute", "CMD:MUTE", "mute"),
    BOTTOM_RIGHT("Bottom-Right", "Mic", "NAV:VOICE", "mic"),
}

/** Independent persisted customization for each of the 4 Quad Corner D-Pad buttons. */
data class QuadCornerButton(
    val slot: QuadCornerSlot,
    val label: String = slot.defaultLabel,
    val action: String = slot.defaultAction,
    val iconKey: String = slot.defaultIconKey,
    val accentColorHex: String? = null,
    val isVisible: Boolean = true,
) {
    companion object {
        fun defaults(): List<QuadCornerButton> = QuadCornerSlot.entries.map { QuadCornerButton(slot = it) }
    }
}

/** Codec for persisting the 4 Quad Corner buttons strictly in JaasPreferencesStore. */
object QuadCornerCodec {
    fun encode(corners: List<QuadCornerButton>): String {
        val normalized = normalize(corners)
        val arr = JSONArray()
        normalized.forEach { corner ->
            arr.put(
                JSONObject().apply {
                    put("slot", corner.slot.name)
                    put("label", corner.label)
                    put("action", corner.action)
                    put("iconKey", corner.iconKey)
                    corner.accentColorHex?.let { put("accentColor", it) }
                    put("visible", corner.isVisible)
                },
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<QuadCornerButton> {
        if (raw.isNullOrBlank()) return QuadCornerButton.defaults()
        return runCatching {
            val arr = JSONArray(raw)
            val bySlot = mutableMapOf<QuadCornerSlot, QuadCornerButton>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val slot = runCatching { QuadCornerSlot.valueOf(obj.optString("slot")) }.getOrNull() ?: continue
                val action = obj.optString("action").takeIf { it.isNotBlank() } ?: slot.defaultAction
                val label = obj.optString("label").takeIf { it.isNotBlank() } ?: slot.defaultLabel
                val iconKey = obj.optString("iconKey").takeIf { it.isNotBlank() } ?: slot.defaultIconKey
                bySlot[slot] = QuadCornerButton(
                    slot = slot,
                    label = label,
                    action = action,
                    iconKey = iconKey,
                    accentColorHex = obj.optString("accentColor").takeIf { it.isNotBlank() },
                    isVisible = obj.optBoolean("visible", true),
                )
            }
            QuadCornerSlot.entries.map { bySlot[it] ?: QuadCornerButton(slot = it) }
        }.getOrDefault(QuadCornerButton.defaults())
    }

    fun normalize(corners: List<QuadCornerButton>): List<QuadCornerButton> {
        val bySlot = corners.associateBy { it.slot }
        return QuadCornerSlot.entries.map { bySlot[it] ?: QuadCornerButton(slot = it) }
    }
}

/**
 * Collision-free 12-subcolumn integer grid item.
 * (`1x1` = 3 subcols, `1/3` = 4, `2x1` = 6, `4x1` = 12, `slim` = 2)
 * Invariant: no two visible items occupy the same `(row, col)` subcell.
 * Persisted as schema v3 JSON strictly in `JaasPreferencesStore` (DataStore).
 */
data class RemoteCanvasItem(
    val id: String,
    val label: String,
    /** Prefix format: `CMD:<RemoteCommand>`, `NAV:<Target>`, `MACRO:<id>`, or `APP:<packageName>`. */
    val action: String,
    val iconKey: String,
    val row: Int,
    val col: Int,
    val colSpan: Int = 3,
    val rowSpan: Int = 1,
    val heightDp: Float = RemoteGridEngine.BASE_ROW_DP,
    val widthScale: Float = 1.0f,
    val overallScale: Float = 1.0f,
    val orientation: RemoteButtonOrientation = RemoteButtonOrientation.HORIZONTAL,
    val rotationDeg: Int = 0,
    val shape: RemoteCanvasShape = RemoteCanvasShape.ROUNDED_SQUARE,
    val appearance: RemoteCanvasAppearance = RemoteCanvasAppearance.SOLID,
    val labelMode: RemoteCanvasLabelMode = RemoteCanvasLabelMode.ICON_AND_TEXT,
    val iconColorHex: String? = null,
    val textColorHex: String? = null,
    val accentColorHex: String? = null,
    val cornerRadiusDp: Float = 14f,
    val opacity: Float = 1.0f,
    val isHidden: Boolean = false,
    val isBuiltIn: Boolean = true,
    /** Pixel-free dp coordinates used exclusively when [CanvasLayoutMode.FREE] is active. */
    val freeXdp: Float? = null,
    val freeYdp: Float? = null,
    val freeWidthDp: Float? = null,
    val freeHeightDp: Float? = null,
    /** Selected interactive style for volume / channel rocker items. */
    val volumeStyle: VolumeControlStyle = VolumeControlStyle.ROCKER,
    /** Selected operating mode for Virtual Joystick (`NAV:JOYSTICK`) items. */
    val joystickMode: JoystickMode = JoystickMode.DPAD,
)

/**
 * Pure 12-subcolumn grid layout engine guaranteeing zero overlaps across moves, swaps,
 * resizes, custom scaling, and all 6 built-in Remote Screen Models.
 */
object RemoteGridEngine {
    const val GRID_COLUMNS = 12
    const val MIN_COL_SPAN = 2
    const val MIN_DPAD_COL_SPAN = 6
    const val LEGACY_V2_SCHEMA = 2
    const val SCHEMA_VERSION = 4

    const val BASE_ROW_DP = 52f
    const val COMPACT_ROW_DP = 44f
    const val TALL_ROW_DP = 68f
    const val MIN_BUTTON_HEIGHT_DP = 34f
    const val MAX_BUTTON_HEIGHT_DP = 180f
    const val DEFAULT_DPAD_HEIGHT_DP = 208f
    const val MIN_DPAD_HEIGHT_DP = 160f
    const val MAX_DPAD_HEIGHT_DP = 300f

    const val MIN_WIDTH_SCALE = 0.55f
    const val MAX_WIDTH_SCALE = 1.60f
    const val MIN_OVERALL_SCALE = 0.60f
    const val MAX_OVERALL_SCALE = 1.60f

    const val GRID_GAP_DP = 8f
    const val MIN_CORNER_DP = 0f
    const val MAX_CORNER_DP = 32f
    const val MIN_OPACITY = 0.35f
    const val MAX_OPACITY = 1.0f

    const val MIN_ICON_DP = 14f
    const val MAX_ICON_DP = 38f
    const val MIN_FONT_SP = 10f
    const val MAX_FONT_SP = 20f

    const val FREE_CANVAS_MIN_HEIGHT_DP = 760f
    const val FREE_CANVAS_MAX_HEIGHT_DP = 2000f
    const val FREE_MIN_BUTTON_WIDTH_DP = 40f
    const val FREE_MAX_BUTTON_WIDTH_DP = 320f
    const val FREE_MIN_BUTTON_HEIGHT_DP = 34f
    const val FREE_MAX_BUTTON_HEIGHT_DP = 180f
    const val FREE_MIN_TOUCHPAD_WIDTH_DP = 120f
    const val FREE_MIN_TOUCHPAD_HEIGHT_DP = 100f
    const val FREE_MIN_DPAD_SIZE_DP = 132f
    const val FREE_MAX_DPAD_SIZE_DP = 360f
    const val FREE_DEFAULT_CANVAS_WIDTH_DP = 360f
    const val FREE_SNAP_THRESHOLD_DP = 6f
    const val NEIGHBOR_MATCH_CLOSE_RATIO = 0.35f

    const val ACTION_CMD_PREFIX = "CMD:"
    const val ACTION_NAV_PREFIX = "NAV:"
    const val ACTION_MACRO_PREFIX = "MACRO:"
    const val ACTION_APP_PREFIX = "APP:"
    const val ACTION_BAR_PREFIX = "BAR:"

    const val NAV_DPAD = "NAV:DPAD"
    const val NAV_TRACKPAD = "NAV:TRACKPAD"
    const val NAV_JOYSTICK = "NAV:JOYSTICK"
    const val NAV_VOL_ROCKER = "NAV:VOL_ROCKER"
    const val NAV_VOL_ROCKER_VERT = "NAV:VOL_ROCKER_VERT"
    const val NAV_CH_ROCKER = "NAV:CH_ROCKER"
    const val NAV_CH_ROCKER_VERT = "NAV:CH_ROCKER_VERT"
    const val NAV_KEYBOARD = "NAV:KEYBOARD"
    const val NAV_APPS = "NAV:APPS"
    const val NAV_TOUCHPAD = "NAV:TOUCHPAD"
    const val NAV_MEDIA = "NAV:MEDIA"
    const val NAV_NUMPAD = "NAV:NUMPAD"
    const val NAV_VOICE = "NAV:VOICE"

    const val BAR_TRANSPORT_BT = "BAR:TRANSPORT_BT"
    const val BAR_TRANSPORT_WIFI = "BAR:TRANSPORT_WIFI"
    const val BAR_TRANSPORT_STATUS = "BAR:TRANSPORT_STATUS"
    const val BAR_MODE_REMOTE = "BAR:MODE_REMOTE"
    const val BAR_MODE_KEYS = "BAR:MODE_KEYS"
    const val BAR_MODE_TOUCH = "BAR:MODE_TOUCH"
    const val BAR_MODE_MEDIA = "BAR:MODE_MEDIA"
    const val BAR_MODE_NUMPAD = "BAR:MODE_NUMPAD"

    val SPLIT_TRANSPORT_ACTIONS: Set<String> = setOf(
        BAR_TRANSPORT_BT,
        BAR_TRANSPORT_WIFI,
        BAR_TRANSPORT_STATUS,
    )

    val SPLIT_MODE_ACTIONS: Set<String> = setOf(
        BAR_MODE_REMOTE,
        BAR_MODE_KEYS,
        BAR_MODE_TOUCH,
        BAR_MODE_MEDIA,
        BAR_MODE_NUMPAD,
    )

    fun isSplitBarAction(action: String): Boolean = action.startsWith(ACTION_BAR_PREFIX)
    fun isSplitTransportAction(action: String): Boolean = action in SPLIT_TRANSPORT_ACTIONS
    fun isSplitModeAction(action: String): Boolean = action in SPLIT_MODE_ACTIONS

    data class Cell(val row: Int, val col: Int)

    fun isDpadOrPad(item: RemoteCanvasItem): Boolean =
        item.action == NAV_DPAD || item.action == NAV_TRACKPAD || item.action == NAV_JOYSTICK

    fun isJoystick(item: RemoteCanvasItem): Boolean = item.action == NAV_JOYSTICK

    fun isTouchpad(item: RemoteCanvasItem): Boolean =
        item.action == NAV_TRACKPAD || item.action == NAV_TOUCHPAD

    fun isVolumeOrChannelControl(item: RemoteCanvasItem): Boolean =
        item.action == NAV_VOL_ROCKER ||
            item.action == NAV_VOL_ROCKER_VERT ||
            item.action == NAV_CH_ROCKER ||
            item.action == NAV_CH_ROCKER_VERT

    /**
     * Controls that strictly enforce a 1:1 square bounding box in Free Canvas seeding & resizing.
     * Split top-bar buttons and `CIRCLE` tiles are intentionally unlocked so they can stretch freely
     * into horizontal/vertical ovals or capsules.
     */
    fun isSquareLocked(item: RemoteCanvasItem): Boolean =
        if (isSplitBarAction(item.action)) {
            false
        } else {
            isDpadOrPad(item) ||
                isJoystick(item) ||
                (isVolumeOrChannelControl(item) && item.volumeStyle == VolumeControlStyle.GEAR_DIAL)
        }

    /**
     * True for standard single-row horizontal buttons (e.g. `Back`, `TV Home`, `YouTube`, `Mic`, `Mute`)
     * that stay locked to [BASE_ROW_DP] (52.dp) height for a crisp, uniform rhythm.
     */
    fun isRegularButton(item: RemoteCanvasItem): Boolean =
        !isDpadOrPad(item) &&
            !isJoystick(item) &&
            item.action != NAV_TOUCHPAD &&
            item.rowSpan == 1 &&
            item.orientation == RemoteButtonOrientation.HORIZONTAL &&
            item.action != NAV_VOL_ROCKER_VERT &&
            item.action != NAV_CH_ROCKER_VERT &&
            item.heightDp <= TALL_ROW_DP &&
            !(isVolumeOrChannelControl(item) && item.volumeStyle == VolumeControlStyle.GEAR_DIAL)

    /**
     * True if [item] participates in smart neighbor size/shape matching.
     * Strictly excludes multi-row/tall widgets, vertical VOL/CH rockers, D-Pad, Trackpad, Joystick, and Gear Dial.
     */
    fun isEligibleForSizeMatch(item: RemoteCanvasItem): Boolean =
        isRegularButton(item)

    /** Returns the discrete fixed size presets applicable to [item]. */
    fun allowedSizePresets(item: RemoteCanvasItem): List<RemoteButtonSizePreset> = when {
        isDpadOrPad(item) || isJoystick(item) -> listOf(RemoteButtonSizePreset.LARGE)
        isVolumeOrChannelControl(item) -> listOf(
            RemoteButtonSizePreset.SMALL,
            RemoteButtonSizePreset.MEDIUM,
            RemoteButtonSizePreset.WIDE,
            RemoteButtonSizePreset.TALL,
        )
        else -> listOf(
            RemoteButtonSizePreset.SMALL,
            RemoteButtonSizePreset.MEDIUM,
            RemoteButtonSizePreset.WIDE,
        )
    }

    /** Returns the active [RemoteButtonSizePreset] matching [item]'s current dimensions. */
    fun activeSizePreset(item: RemoteCanvasItem): RemoteButtonSizePreset = when {
        isDpadOrPad(item) || isJoystick(item) -> RemoteButtonSizePreset.LARGE
        item.rowSpan > 1 ||
            item.orientation == RemoteButtonOrientation.VERTICAL ||
            item.action == NAV_VOL_ROCKER_VERT ||
            item.action == NAV_CH_ROCKER_VERT -> RemoteButtonSizePreset.TALL
        item.colSpan <= 4 -> RemoteButtonSizePreset.SMALL
        item.colSpan >= 10 -> RemoteButtonSizePreset.WIDE
        else -> RemoteButtonSizePreset.MEDIUM
    }

    /**
     * Applies one of the 5 fixed, well-proportioned [RemoteButtonSizePreset] values onto [itemId],
     * keeping regular horizontal buttons locked to [BASE_ROW_DP] (52.dp) height and scale 1.0f.
     */
    fun applySizePreset(
        items: List<RemoteCanvasItem>,
        itemId: String,
        preset: RemoteButtonSizePreset,
    ): List<RemoteCanvasItem> {
        val target = items.firstOrNull { it.id == itemId } ?: return items
        if (preset !in allowedSizePresets(target)) return items
        val (cols, rows, hDp, orient) = when (preset) {
            RemoteButtonSizePreset.SMALL -> Quad(3, 1, BASE_ROW_DP, RemoteButtonOrientation.HORIZONTAL)
            RemoteButtonSizePreset.MEDIUM -> Quad(6, 1, BASE_ROW_DP, RemoteButtonOrientation.HORIZONTAL)
            RemoteButtonSizePreset.WIDE -> Quad(12, 1, BASE_ROW_DP, RemoteButtonOrientation.HORIZONTAL)
            RemoteButtonSizePreset.TALL -> Quad(3, 2, 112f, RemoteButtonOrientation.VERTICAL)
            RemoteButtonSizePreset.LARGE -> when {
                target.action == NAV_JOYSTICK -> Quad(6, 3, 176f, RemoteButtonOrientation.HORIZONTAL)
                target.action == NAV_TRACKPAD -> Quad(9, 4, 216f, RemoteButtonOrientation.HORIZONTAL)
                else -> Quad(12, 4, 220f, RemoteButtonOrientation.HORIZONTAL)
            }
        }
        val normalized = items.map { item ->
            if (item.id == itemId) {
                item.copy(
                    orientation = orient,
                    heightDp = hDp,
                    widthScale = 1.0f,
                    overallScale = 1.0f,
                )
            } else {
                item
            }
        }
        return resizeItem(normalized, itemId, newColSpan = cols, newRowSpan = rows).map { item ->
            if (item.id == itemId) clampItem(item.copy(heightDp = hDp, widthScale = 1.0f, overallScale = 1.0f)) else item
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    /**
     * Snaps a direct corner resize drag in Grid mode to clean discrete column widths and fixed preset heights
     * so regular buttons always stay locked to [BASE_ROW_DP] (52.dp) and never explode in height.
     */
    fun snapCornerResizeGrid(
        items: List<RemoteCanvasItem>,
        itemId: String,
        rawColSpan: Int,
        rawHeightDp: Float,
    ): List<RemoteCanvasItem> {
        val target = items.firstOrNull { it.id == itemId } ?: return items
        val dpadLike = isDpadOrPad(target) || isJoystick(target)
        val isVolCh = isVolumeOrChannelControl(target)
        return when {
            dpadLike -> {
                val snappedCol = listOf(6, 8, 9, 12).minByOrNull { kotlin.math.abs(it - rawColSpan) } ?: 9
                val snappedH = listOf(168f, 196f, 224f).minByOrNull { kotlin.math.abs(it - rawHeightDp) } ?: 216f
                val snappedRows = if (snappedH <= 180f) 3 else 4
                val updated = items.map {
                    if (it.id == itemId) it.copy(heightDp = snappedH, widthScale = 1.0f, overallScale = 1.0f) else it
                }
                resizeItem(updated, itemId, newColSpan = snappedCol, newRowSpan = snappedRows).map {
                    if (it.id == itemId) clampItem(it.copy(heightDp = snappedH, widthScale = 1.0f, overallScale = 1.0f)) else it
                }
            }
            isVolCh && (target.orientation == RemoteButtonOrientation.VERTICAL || rawHeightDp >= 88f) -> {
                val snappedH = listOf(52f, 112f, 156f).minByOrNull { kotlin.math.abs(it - rawHeightDp) } ?: 112f
                val (snappedCol, snappedRows, orient) = when (snappedH) {
                    52f -> Triple(
                        listOf(3, 4, 6, 12).minByOrNull { kotlin.math.abs(it - rawColSpan) } ?: 6,
                        1,
                        RemoteButtonOrientation.HORIZONTAL,
                    )
                    112f -> Triple(3, 2, RemoteButtonOrientation.VERTICAL)
                    else -> Triple(3, 3, RemoteButtonOrientation.VERTICAL)
                }
                val updated = items.map {
                    if (it.id == itemId) it.copy(heightDp = snappedH, orientation = orient, widthScale = 1.0f, overallScale = 1.0f) else it
                }
                resizeItem(updated, itemId, newColSpan = snappedCol, newRowSpan = snappedRows).map {
                    if (it.id == itemId) clampItem(it.copy(heightDp = snappedH, orientation = orient, widthScale = 1.0f, overallScale = 1.0f)) else it
                }
            }
            else -> {
                val snappedCol = listOf(3, 4, 6, 12).minByOrNull { kotlin.math.abs(it - rawColSpan) } ?: 6
                val updated = items.map {
                    if (it.id == itemId) {
                        it.copy(
                            heightDp = BASE_ROW_DP,
                            orientation = RemoteButtonOrientation.HORIZONTAL,
                            widthScale = 1.0f,
                            overallScale = 1.0f,
                        )
                    } else it
                }
                resizeItem(updated, itemId, newColSpan = snappedCol, newRowSpan = 1).map {
                    if (it.id == itemId) {
                        clampItem(it.copy(heightDp = BASE_ROW_DP, widthScale = 1.0f, overallScale = 1.0f))
                    } else it
                }
            }
        }
    }

    fun normalizeRotation(deg: Int): Int {
        val m = ((deg % 360) + 360) % 360
        return when {
            m < 45 || m >= 315 -> 0
            m < 135 -> 90
            m < 225 -> 180
            else -> 270
        }
    }

    /** Proportional icon size (`14.dp`–`38.dp`) driven by rendered width/height and overallScale. */
    fun computeProportionalIconDp(
        renderedWidthDp: Float,
        renderedHeightDp: Float,
        overallScale: Float = 1f,
    ): Float {
        val wRatio = (renderedWidthDp / 80f).coerceIn(0.68f, 1.85f)
        val hRatio = (renderedHeightDp / BASE_ROW_DP).coerceIn(0.72f, 2.0f)
        val factor = min(wRatio, hRatio) * overallScale.coerceIn(MIN_OVERALL_SCALE, MAX_OVERALL_SCALE)
        return (19f * factor).coerceIn(MIN_ICON_DP, MAX_ICON_DP)
    }

    /** Proportional label font size (`10.sp`–`20.sp`) driven by rendered width/height and overallScale. */
    fun computeProportionalFontSp(
        renderedWidthDp: Float,
        renderedHeightDp: Float,
        overallScale: Float = 1f,
    ): Float {
        val wRatio = (renderedWidthDp / 84f).coerceIn(0.75f, 1.75f)
        val hRatio = (renderedHeightDp / BASE_ROW_DP).coerceIn(0.80f, 1.90f)
        val factor = min(wRatio, hRatio) * overallScale.coerceIn(MIN_OVERALL_SCALE, MAX_OVERALL_SCALE)
        return (12f * factor).coerceIn(MIN_FONT_SP, MAX_FONT_SP)
    }

    fun clampItem(item: RemoteCanvasItem): RemoteCanvasItem {
        val dpadLike = isDpadOrPad(item)
        val minCs = if (dpadLike) MIN_DPAD_COL_SPAN else MIN_COL_SPAN
        val cs = item.colSpan.coerceIn(minCs, GRID_COLUMNS)
        val rs = item.rowSpan.coerceIn(1, 4)
        val c = item.col.coerceIn(0, GRID_COLUMNS - cs)
        val r = item.row.coerceAtLeast(0)
        val rawH = if (dpadLike && item.heightDp < MIN_DPAD_HEIGHT_DP) {
            (rs * BASE_ROW_DP).coerceIn(MIN_DPAD_HEIGHT_DP, MAX_DPAD_HEIGHT_DP)
        } else {
            item.heightDp
        }
        val clampedH = if (dpadLike) {
            rawH.coerceIn(MIN_DPAD_HEIGHT_DP, MAX_DPAD_HEIGHT_DP)
        } else {
            rawH.coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP)
        }
        return item.copy(
            row = r,
            col = c,
            colSpan = cs,
            rowSpan = rs,
            heightDp = clampedH,
            widthScale = item.widthScale.coerceIn(MIN_WIDTH_SCALE, MAX_WIDTH_SCALE),
            overallScale = item.overallScale.coerceIn(MIN_OVERALL_SCALE, MAX_OVERALL_SCALE),
            rotationDeg = normalizeRotation(item.rotationDeg),
            cornerRadiusDp = item.cornerRadiusDp.coerceIn(MIN_CORNER_DP, MAX_CORNER_DP),
            opacity = item.opacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
        )
    }

    /** Returns every integer subcell `(row, col)` covered by [item]. */
    fun occupiedCells(item: RemoteCanvasItem): Set<Cell> = buildSet {
        for (r in item.row until item.row + item.rowSpan) {
            for (c in item.col until item.col + item.colSpan) {
                add(Cell(r, c))
            }
        }
    }

    fun overlaps(a: RemoteCanvasItem, b: RemoteCanvasItem): Boolean {
        val aRowEnd = a.row + a.rowSpan
        val bRowEnd = b.row + b.rowSpan
        val aColEnd = a.col + a.colSpan
        val bColEnd = b.col + b.colSpan
        return a.row < bRowEnd && b.row < aRowEnd && a.col < bColEnd && b.col < aColEnd
    }

    /** True if no two visible items overlap any `(row, col)` subcell and all stay within 0..11 columns. */
    fun hasAnyOverlap(items: List<RemoteCanvasItem>): Boolean {
        val seen = mutableSetOf<Cell>()
        for (item in items) {
            if (item.isHidden) continue
            if (item.row < 0 || item.col < 0 || item.colSpan < 1 || item.col + item.colSpan > GRID_COLUMNS) {
                return true
            }
            for (cell in occupiedCells(item)) {
                if (!seen.add(cell)) return true
            }
        }
        return false
    }

    fun maxRowCount(items: List<RemoteCanvasItem>): Int =
        items.filterNot { it.isHidden }.maxOfOrNull { it.row + it.rowSpan } ?: 0

    /** Finds the first empty rectangle of size `(colSpan, rowSpan)` scanning top-to-bottom, left-to-right. */
    fun firstEmptySpot(
        items: List<RemoteCanvasItem>,
        colSpan: Int,
        rowSpan: Int,
        startRow: Int = 0,
        excludeIds: Set<String> = emptySet(),
    ): Cell {
        val cs = colSpan.coerceIn(MIN_COL_SPAN, GRID_COLUMNS)
        val rs = rowSpan.coerceIn(1, 4)
        val occupied = mutableSetOf<Cell>()
        items.forEach { if (!it.isHidden && it.id !in excludeIds) occupied += occupiedCells(it) }
        var r = startRow.coerceAtLeast(0)
        while (r < 200) {
            for (c in 0..GRID_COLUMNS - cs) {
                var free = true
                for (dr in 0 until rs) {
                    for (dc in 0 until cs) {
                        if (Cell(r + dr, c + dc) in occupied) {
                            free = false
                            break
                        }
                    }
                    if (!free) break
                }
                if (free) return Cell(r, c)
            }
            r++
        }
        return Cell(maxRowCount(items), 0)
    }

    /**
     * Moves [itemId] to `(targetRow, targetCol)`:
     * - If target rectangle is empty: moves ONLY that button.
     * - If target hits exactly one occupied item AND swapping positions leaves zero overlaps: swaps them cleanly.
     * - Otherwise leaves the grid unchanged (preserving the strict non-overlap invariant!).
     */
    fun moveOrSwap(
        items: List<RemoteCanvasItem>,
        itemId: String,
        targetRow: Int,
        targetCol: Int,
    ): List<RemoteCanvasItem> {
        val idx = items.indexOfFirst { it.id == itemId }
        if (idx < 0) return items
        val moving = items[idx]
        val clampedCol = targetCol.coerceIn(0, GRID_COLUMNS - moving.colSpan)
        val clampedRow = targetRow.coerceAtLeast(0)
        if (moving.row == clampedRow && moving.col == clampedCol) return items

        val candidate = moving.copy(row = clampedRow, col = clampedCol)
        val collisions = items.filter { !it.isHidden && it.id != moving.id && overlaps(candidate, it) }

        if (collisions.isEmpty()) {
            return items.map { if (it.id == moving.id) candidate else it }
        }

        val pointerCenterCol = clampedCol + moving.colSpan / 2f

        // Same-row horizontal swap when moving strictly horizontally across a side-by-side neighbor
        val isSameRowHorizontal = clampedRow == moving.row
        if (isSameRowHorizontal && collisions.size == 1) {
            swapWithSingleCollision(items, moving, collisions[0], preferHorizontal = true)
                ?.let { return it }
        }

        // Universal side-by-side placement: if items fit horizontally within 12 subcolumns,
        // keep every control on its exact row with zero vertical kick/push!
        trySnapAdjacentFreeSlot(items, moving, clampedRow, clampedCol, collisions, pointerCenterCol)
            ?.let { return items.map { item -> if (item.id == moving.id) it else item } }
        tryHorizontalShiftSideBySide(items, moving, clampedRow, clampedCol, pointerCenterCol)
            ?.let { return it }

        if (collisions.size == 1) {
            swapWithSingleCollision(items, moving, collisions[0], preferHorizontal = isSameRowHorizontal)
                ?.let { return it }
        }

        // Row-band shift for multi-row / D-Pad / full-width blocks only when side-by-side cannot fit
        if (moving.rowSpan > 1 || isDpadOrPad(moving) || moving.colSpan == GRID_COLUMNS) {
            shiftRowBandForBlock(items, moving, clampedRow, clampedCol)?.let { return it }
            reflowForBlockMove(items, moving, clampedRow, clampedCol)?.let { return it }
        }

        // Single-row button colliding with a D-Pad/multi-row item that truly cannot fit side-by-side: insert row
        if (moving.rowSpan == 1 && collisions.any { it.rowSpan > 1 || isDpadOrPad(it) }) {
            insertRowAboveTarget(items, moving, clampedRow, clampedCol)?.let { return it }
        }

        return items
    }

    /**
     * Finds the closest overlap-free column immediately left/right of [collisions] on [targetRow]
     * without moving any neighboring control (keeping exact `row` and `col` of all neighbors).
     */
    private fun trySnapAdjacentFreeSlot(
        items: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        targetRow: Int,
        targetCol: Int,
        collisions: List<RemoteCanvasItem>,
        pointerCenterCol: Float,
    ): RemoteCanvasItem? {
        val maxCol = GRID_COLUMNS - moving.colSpan
        if (maxCol < 0) return null

        val candidateCols = linkedSetOf<Int>()
        for (c in collisions) {
            val rightCol = c.col + c.colSpan
            val leftCol = c.col - moving.colSpan
            val preferRight = pointerCenterCol >= (c.col + c.colSpan / 2f)
            if (preferRight) {
                if (rightCol in 0..maxCol) candidateCols += rightCol
                if (leftCol in 0..maxCol) candidateCols += leftCol
            } else {
                if (leftCol in 0..maxCol) candidateCols += leftCol
                if (rightCol in 0..maxCol) candidateCols += rightCol
            }
        }
        val ranked = candidateCols
            .sortedBy { kotlin.math.abs(it - targetCol) }
        for (col in ranked) {
            val trial = moving.copy(row = targetRow, col = col)
            if (items.none { !it.isHidden && it.id != moving.id && overlaps(trial, it) }) {
                return trial
            }
        }
        return null
    }

    /**
     * Places [moving] on [targetRow] beside colliding item(s) by shifting ONLY colliding neighbors
     * strictly horizontally within `0..11` (never changing any neighbor's `row`, `rowSpan`, or `colSpan`).
     * Returns the full zero-overlap layout with minimal total horizontal displacement, or `null`
     * if the band cannot fit horizontally inside `12` subcolumns.
     */
    private fun tryHorizontalShiftSideBySide(
        items: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        targetRow: Int,
        targetCol: Int,
        pointerCenterCol: Float,
    ): List<RemoteCanvasItem>? {
        val maxCol = GRID_COLUMNS - moving.colSpan
        if (maxCol < 0) return null

        val candidateCols = (0..maxCol).sortedWith(
            compareBy<Int> { kotlin.math.abs(it - targetCol) }
                .thenBy { kotlin.math.abs((it + moving.colSpan / 2f) - pointerCenterCol) },
        )

        var bestResult: List<RemoteCanvasItem>? = null
        var bestScore = Int.MAX_VALUE

        for (movingCol in candidateCols) {
            val anchorDist = kotlin.math.abs(movingCol - targetCol)
            // Never evaluate far-away columns once we already have a strictly better solution
            if (bestResult != null && anchorDist > bestScore) break

            val working = items.associateBy { it.id }.toMutableMap()
            val movingPlaced = moving.copy(row = targetRow, col = movingCol)
            working[moving.id] = movingPlaced
            val pinned = mutableSetOf(moving.id)
            val queue = ArrayDeque<String>()
            queue.addLast(moving.id)

            var valid = true
            var safety = 0
            while (queue.isNotEmpty() && valid) {
                safety++
                if (safety > 64) {
                    valid = false
                    break
                }
                val anchorId = queue.removeFirst()
                val anchor = working[anchorId] ?: continue
                val overlapping = working.values
                    .filter { !it.isHidden && it.id != anchor.id && overlaps(anchor, it) }
                    .sortedBy { it.col }
                for (other in overlapping) {
                    if (other.id in pinned) {
                        valid = false
                        break
                    }
                    val otherMaxCol = GRID_COLUMNS - other.colSpan
                    val pushRightCol = anchor.col + anchor.colSpan
                    val pushLeftCol = anchor.col - other.colSpan
                    val otherCenter = other.col + other.colSpan / 2f
                    val preferLeft = if (anchor.id == moving.id) {
                        pointerCenterCol >= otherCenter
                    } else {
                        other.col < anchor.col
                    }
                    val orderedChoices = if (preferLeft) {
                        listOf(pushLeftCol, pushRightCol)
                    } else {
                        listOf(pushRightCol, pushLeftCol)
                    }
                    val chosenCol = orderedChoices.firstOrNull { candCol ->
                        if (candCol !in 0..otherMaxCol) return@firstOrNull false
                        val trial = other.copy(col = candCol)
                        pinned.none { pinId ->
                            val p = working[pinId]
                            p != null && !p.isHidden && overlaps(trial, p)
                        }
                    }
                    if (chosenCol == null) {
                        valid = false
                        break
                    }
                    working[other.id] = other.copy(col = chosenCol)
                    pinned += other.id
                    queue.addLast(other.id)
                }
            }

            if (!valid) continue
            val candidateList = items.map { working[it.id] ?: it }
            if (hasAnyOverlap(candidateList)) continue
            val neighborShift = items.sumOf { orig ->
                if (orig.isHidden || orig.id == moving.id) 0
                else kotlin.math.abs((working[orig.id]?.col ?: orig.col) - orig.col)
            }
            val score = anchorDist * 2 + neighborShift
            if (score < bestScore) {
                bestScore = score
                bestResult = candidateList
            }
        }
        return bestResult
    }

    /**
     * Attempts a clean 2-item swap between [moving] and [other], supporting unequal-width
     * horizontal swaps (e.g. D-Pad `colSpan = 8` swapping sides with `Swipe` `colSpan = 4`).
     */
    private fun swapWithSingleCollision(
        items: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        other: RemoteCanvasItem,
        preferHorizontal: Boolean,
    ): List<RemoteCanvasItem>? {
        val standardMoving = moving.copy(
            row = other.row.coerceAtLeast(0),
            col = other.col.coerceIn(0, GRID_COLUMNS - moving.colSpan),
        )
        val standardOther = other.copy(
            row = moving.row.coerceAtLeast(0),
            col = moving.col.coerceIn(0, GRID_COLUMNS - other.colSpan),
        )
        val standardNext = items.map {
            when (it.id) {
                moving.id -> standardMoving
                other.id -> standardOther
                else -> it
            }
        }
        val standardValid = !hasAnyOverlap(standardNext)
        if (!preferHorizontal && standardValid) return standardNext

        // Opposite-side horizontal swap for side-by-side items (handles unequal widths cleanly)
        val sameBand = moving.row < other.row + other.rowSpan && other.row < moving.row + moving.rowSpan
        if (sameBand && moving.colSpan + other.colSpan <= GRID_COLUMNS) {
            val (mCol, oCol) = if (moving.col <= other.col) {
                val newM = (other.col + other.colSpan - moving.colSpan).coerceIn(0, GRID_COLUMNS - moving.colSpan)
                val newO = (newM - other.colSpan).coerceIn(0, GRID_COLUMNS - other.colSpan)
                newM to newO
            } else {
                val newM = other.col.coerceIn(0, GRID_COLUMNS - moving.colSpan)
                val newO = (newM + moving.colSpan).coerceIn(0, GRID_COLUMNS - other.colSpan)
                newM to newO
            }
            val horizNext = items.map {
                when (it.id) {
                    moving.id -> moving.copy(col = mCol)
                    other.id -> other.copy(col = oCol)
                    else -> it
                }
            }
            if (!hasAnyOverlap(horizNext)) return horizNext
        }

        return standardNext.takeIf { standardValid }
    }

    /**
     * Shifts crossed rows cleanly around a moving multi-row or full-width block [moving]
     * without ever overlapping or slicing multi-row items.
     */
    private fun shiftRowBandForBlock(
        items: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        targetRow: Int,
        targetCol: Int,
    ): List<RemoteCanvasItem>? {
        val oldRow = moving.row.coerceAtLeast(0)
        val clampedRow = targetRow.coerceAtLeast(0)
        val clampedCol = targetCol.coerceIn(0, GRID_COLUMNS - moving.colSpan)
        if (clampedRow == oldRow && clampedCol == moving.col) return null

        val rs = moving.rowSpan.coerceAtLeast(1)
        val movingCandidate = moving.copy(row = clampedRow, col = clampedCol)

        val shifted = if (clampedRow == oldRow) {
            // Horizontal move colliding with multiple items on same row band: push collided band down cleanly
            items.map { item ->
                when {
                    item.id == moving.id -> movingCandidate
                    !item.isHidden && overlaps(movingCandidate, item) ->
                        item.copy(row = (clampedRow + rs).coerceAtLeast(0))
                    !item.isHidden && item.row >= clampedRow + rs ->
                        item.copy(row = item.row + rs)
                    else -> item
                }
            }
        } else if (clampedRow < oldRow) {
            // Moving UP: items intersecting [clampedRow until oldRow] shift down by +rs
            val band = clampedRow until oldRow
            items.map { item ->
                when {
                    item.id == moving.id -> movingCandidate
                    !item.isHidden && (item.row until item.row + item.rowSpan).any { it in band } ->
                        item.copy(row = (item.row + rs).coerceAtLeast(0))
                    else -> item
                }
            }
        } else {
            // Moving DOWN: items intersecting [oldRow + rs until clampedRow + rs] shift up by -rs
            val bandStart = oldRow + rs
            val bandEnd = clampedRow + rs - 1
            val band = bandStart..bandEnd
            items.map { item ->
                when {
                    item.id == moving.id -> movingCandidate
                    !item.isHidden && (item.row until item.row + item.rowSpan).any { it in band } -> {
                        val candidateRow = item.row - rs
                        if (candidateRow < 0) return null
                        item.copy(row = candidateRow)
                    }
                    else -> item
                }
            }
        }

        val normalized = compactEmptyRowsBeforeDpad(shifted)
        return normalized.takeIf { !hasAnyOverlap(it) }
    }

    /**
     * Packs [group] of visible items starting at [startRow], preserving each item's exact
     * `col`, `colSpan`, `rowSpan`, and same-row sibling grouping with zero overlap.
     */
    private fun packRowsPreservingCols(
        group: List<RemoteCanvasItem>,
        startRow: Int,
    ): List<RemoteCanvasItem> {
        if (group.isEmpty()) return emptyList()
        val placed = mutableListOf<RemoteCanvasItem>()
        val buckets = group
            .groupBy { it.row.coerceAtLeast(0) }
            .toSortedMap()
        var minRow = startRow.coerceAtLeast(0)
        for ((_, bucket) in buckets) {
            var candidateRow = minRow
            while (candidateRow < 500) {
                val trial = bucket.map { it.copy(row = candidateRow) }
                val collidesWithPlaced = trial.any { cand -> placed.any { overlaps(cand, it) } }
                if (!collidesWithPlaced) {
                    placed += trial
                    minRow = candidateRow + 1
                    break
                }
                candidateRow++
            }
        }
        return placed
    }

    /**
     * Guaranteed non-overlapping fallback for moving a multi-row / D-Pad block [moving]
     * up, down past lower rows, or across a band shared with another tall widget (e.g., `Swipe`).
     * Preserves every item's exact `col` offset, `colSpan`, `rowSpan`, and keeps all `row >= 0`.
     */
    private fun reflowForBlockMove(
        items: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        targetRow: Int,
        targetCol: Int,
    ): List<RemoteCanvasItem>? {
        val oldRow = moving.row.coerceAtLeast(0)
        val clampedRow = targetRow.coerceAtLeast(0)
        val clampedCol = targetCol.coerceIn(0, GRID_COLUMNS - moving.colSpan)
        if (clampedRow == oldRow && clampedCol == moving.col) return null

        val rs = moving.rowSpan.coerceAtLeast(1)
        val hidden = items.filter { it.isHidden }
        val others = items.filter { !it.isHidden && it.id != moving.id }

        val (beforeGroup, afterGroup) = when {
            clampedRow > oldRow -> {
                // Moving DOWN: items starting before the bottom edge of target stay above [moving]
                val splitEnd = clampedRow + rs
                val before = others.filter { it.row < splitEnd }
                val after = others.filter { it.row >= splitEnd }
                before to after
            }
            clampedRow < oldRow -> {
                // Moving UP: only items ending completely before targetRow stay above [moving]
                val before = others.filter { it.row + it.rowSpan <= clampedRow }
                val after = others.filter { it.row + it.rowSpan > clampedRow }
                before to after
            }
            else -> {
                // Horizontal shift on same row: items above stay above, collided + lower go below
                val before = others.filter { it.row + it.rowSpan <= clampedRow }
                val after = others.filter { it.row + it.rowSpan > clampedRow }
                before to after
            }
        }

        val placedBefore = packRowsPreservingCols(beforeGroup, startRow = 0)
        val beforeEnd = placedBefore.maxOfOrNull { it.row + it.rowSpan } ?: 0
        val placedMovingRow = if (clampedRow > oldRow) maxOf(clampedRow, beforeEnd) else beforeEnd.coerceAtLeast(0)
        val placedMoving = moving.copy(row = placedMovingRow, col = clampedCol)
        val placedAfter = packRowsPreservingCols(afterGroup, startRow = placedMovingRow + rs)

        val merged = compactEmptyRowsBeforeDpad(placedBefore + placedMoving + placedAfter + hidden)
        return merged.takeIf { !hasAnyOverlap(it) && it.all { item -> item.isHidden || item.row >= 0 } }
    }

    /**
     * When a single-row item is moved onto a band occupied by a D-Pad/multi-row widget,
     * opens a clean row at [targetRow] by pushing items at `row >= targetRow` down by +1.
     */
    private fun insertRowAboveTarget(
        items: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        targetRow: Int,
        targetCol: Int,
    ): List<RemoteCanvasItem>? {
        val clampedRow = targetRow.coerceAtLeast(0)
        val clampedCol = targetCol.coerceIn(0, GRID_COLUMNS - moving.colSpan)
        val next = items.map { item ->
            when {
                item.id == moving.id -> item.copy(row = clampedRow, col = clampedCol)
                !item.isHidden && item.row >= clampedRow -> item.copy(row = item.row + 1)
                !item.isHidden && item.row < clampedRow && item.row + item.rowSpan > clampedRow ->
                    item.copy(row = item.row + 1)
                else -> item
            }
        }
        val normalized = compactEmptyRowsBeforeDpad(next)
        return normalized.takeIf { !hasAnyOverlap(it) }
    }

    /** Removes completely empty dead rows across the entire Grid canvas while keeping every item's row >= 0. */
    fun compactEmptyRows(items: List<RemoteCanvasItem>): List<RemoteCanvasItem> {
        val visible = items.filterNot { it.isHidden }
        if (visible.isEmpty()) return items
        val maxRow = visible.maxOf { (it.row.coerceAtLeast(0) + it.rowSpan.coerceAtLeast(1) - 1) }
        val rowHasItem = BooleanArray(maxRow + 1)
        visible.forEach { item ->
            val startR = item.row.coerceIn(0, maxRow)
            val endR = (startR + item.rowSpan.coerceAtLeast(1) - 1).coerceAtMost(maxRow)
            for (r in startR..endR) {
                rowHasItem[r] = true
            }
        }
        if (rowHasItem.all { it }) return items
        val remap = IntArray(maxRow + 1)
        var cursor = 0
        for (r in 0..maxRow) {
            remap[r] = cursor
            if (rowHasItem[r]) cursor++
        }
        return items.map { item ->
            if (item.isHidden) item
            else {
                val safeR = item.row.coerceIn(0, maxRow)
                val mappedR = remap[safeR].coerceAtLeast(0)
                if (mappedR != item.row) item.copy(row = mappedR) else item
            }
        }
    }

    /** Backwards-compatible delegate keeping existing engine calls concise. */
    private fun compactEmptyRowsBeforeDpad(items: List<RemoteCanvasItem>): List<RemoteCanvasItem> =
        compactEmptyRows(items)

    /**
     * Aligns [itemId] horizontally within its current row (`Left = 0`,
     * `Center = (12 - colSpan) / 2`, `Right = 12 - colSpan`) strictly when the target subcolumns are free.
     */
    fun alignItem(
        items: List<RemoteCanvasItem>,
        itemId: String,
        alignment: RemoteGridHorizontalAlign,
    ): List<RemoteCanvasItem> {
        val moving = items.firstOrNull { it.id == itemId } ?: return items
        val targetCol = when (alignment) {
            RemoteGridHorizontalAlign.LEFT -> 0
            RemoteGridHorizontalAlign.CENTER -> (GRID_COLUMNS - moving.colSpan) / 2
            RemoteGridHorizontalAlign.RIGHT -> GRID_COLUMNS - moving.colSpan
        }.coerceIn(0, GRID_COLUMNS - moving.colSpan)
        if (targetCol == moving.col) return items
        val candidate = moving.copy(col = targetCol)
        val collides = items.any { !it.isHidden && it.id != moving.id && overlaps(candidate, it) }
        return if (collides) items else items.map { if (it.id == moving.id) candidate else it }
    }

    /**
     * Nudges an item by `(dRow, dCol)` subcells across empty space (1 subcol at a time horizontally),
     * jumping cleanly over an adjacent neighbor when colliding without destroying unrelated gaps.
     */
    fun nudge(
        items: List<RemoteCanvasItem>,
        itemId: String,
        dRow: Int,
        dCol: Int,
    ): List<RemoteCanvasItem> {
        val moving = items.firstOrNull { it.id == itemId } ?: return items
        val nextRow = (moving.row + dRow).coerceAtLeast(0)
        val nextCol = (moving.col + dCol).coerceIn(0, GRID_COLUMNS - moving.colSpan)
        if (nextRow == moving.row && nextCol == moving.col) return items

        if (dRow == 0 && dCol != 0) {
            val candidate = moving.copy(col = nextCol)
            val collisions = items.filter { !it.isHidden && it.id != moving.id && overlaps(candidate, it) }
            if (collisions.isEmpty()) {
                return items.map { if (it.id == moving.id) candidate else it }
            }
            if (collisions.size == 1) {
                val other = collisions[0]
                val (newMovingCol, newOtherCol) = if (dCol > 0) {
                    val oCol = moving.col.coerceIn(0, GRID_COLUMNS - other.colSpan)
                    val mCol = (oCol + other.colSpan).coerceIn(0, GRID_COLUMNS - moving.colSpan)
                    mCol to oCol
                } else {
                    val mCol = other.col.coerceIn(0, GRID_COLUMNS - moving.colSpan)
                    val oCol = (mCol + moving.colSpan).coerceIn(0, GRID_COLUMNS - other.colSpan)
                    mCol to oCol
                }
                val adjacentSwap = items.map {
                    when (it.id) {
                        moving.id -> moving.copy(col = newMovingCol)
                        other.id -> other.copy(col = newOtherCol)
                        else -> it
                    }
                }
                if (!hasAnyOverlap(adjacentSwap)) return adjacentSwap
            }
        }
        return moveOrSwap(items, itemId, nextRow, nextCol)
    }

    /**
     * Returns contiguous free horizontal subcolumn ranges `[startCol..endCol]` on [targetRow]
     * after subtracting pinned multi-row blockers (and any explicit [pinnedIds]).
     */
    private fun openSegmentsOnRow(
        items: List<RemoteCanvasItem>,
        targetRow: Int,
        excludeIds: Set<String> = emptySet(),
        pinnedIds: Set<String> = emptySet(),
    ): List<IntRange> {
        val blocked = BooleanArray(GRID_COLUMNS)
        items.forEach { item ->
            if (item.isHidden || item.id in excludeIds) return@forEach
            val spansRow = item.row <= targetRow && targetRow < item.row + item.rowSpan
            if (spansRow && (item.rowSpan > 1 || item.id in pinnedIds)) {
                val start = item.col.coerceIn(0, GRID_COLUMNS - 1)
                val end = (item.col + item.colSpan - 1).coerceIn(start, GRID_COLUMNS - 1)
                for (c in start..end) blocked[c] = true
            }
        }
        val segments = mutableListOf<IntRange>()
        var c = 0
        while (c < GRID_COLUMNS) {
            if (blocked[c]) {
                c++
                continue
            }
            val start = c
            while (c < GRID_COLUMNS && !blocked[c]) c++
            segments += start..(c - 1)
        }
        return segments
    }

    /** Packs [orderedItems] tightly from [segment.first] without changing colSpans, or null if too wide. */
    private fun packSegment(
        segment: IntRange,
        targetRow: Int,
        orderedItems: List<RemoteCanvasItem>,
    ): List<RemoteCanvasItem>? {
        val segWidth = segment.last - segment.first + 1
        if (orderedItems.sumOf { it.colSpan } > segWidth) return null
        var cursor = segment.first
        return orderedItems.map { item ->
            val next = clampItem(
                item.copy(
                    row = targetRow,
                    col = cursor,
                    widthScale = 1.0f,
                ),
            )
            cursor += next.colSpan
            next
        }
    }

    /**
     * Resizes [itemId] to `(newColSpan, newRowSpan)` cleanly on the 12-subcolumn grid.
     * - Shrinks in place cleanly (freeing subcolumns right beside the button on the same row).
     * - When expanding on the same row, checks nearby columns and same-row packing before
     *   relocating to another row.
     */
    fun resizeItem(
        items: List<RemoteCanvasItem>,
        itemId: String,
        newColSpan: Int,
        newRowSpan: Int,
    ): List<RemoteCanvasItem> {
        val moving = items.firstOrNull { it.id == itemId } ?: return items
        val minCs = if (isDpadOrPad(moving)) MIN_DPAD_COL_SPAN else MIN_COL_SPAN
        val cs = newColSpan.coerceIn(minCs, GRID_COLUMNS)
        val rs = newRowSpan.coerceIn(1, 4)
        val fitCol = moving.col.coerceIn(0, GRID_COLUMNS - cs)
        val candidate = clampItem(
            moving.copy(
                col = fitCol,
                colSpan = cs,
                rowSpan = rs,
                widthScale = 1.0f,
            ),
        )
        val collides = items.any { !it.isHidden && it.id != moving.id && overlaps(candidate, it) }
        if (!collides) {
            return items.map { if (it.id == moving.id) candidate else it }
        }

        // Try shifting horizontally on the exact same row (nearest column first)
        val sameRowCols = (0..(GRID_COLUMNS - cs)).sortedBy { kotlin.math.abs(it - moving.col) }
        for (tryCol in sameRowCols) {
            val shifted = candidate.copy(col = tryCol)
            if (items.none { !it.isHidden && it.id != moving.id && overlaps(shifted, it) }) {
                return items.map { if (it.id == moving.id) shifted else it }
            }
        }

        // If single-row item, try packing its row segment cleanly without changing row
        if (rs == 1 && !moving.isHidden) {
            val segs = openSegmentsOnRow(items, moving.row, excludeIds = setOf(moving.id))
            val preferredSeg = segs.firstOrNull { moving.col in it } ?: segs.maxByOrNull { it.last - it.first + 1 }
            if (preferredSeg != null) {
                val segItems = items
                    .filter {
                        !it.isHidden &&
                            it.id != moving.id &&
                            it.row == moving.row &&
                            it.rowSpan == 1 &&
                            it.col in preferredSeg
                    }
                    .sortedBy { it.col }
                val insertAt = segItems.indexOfFirst { it.col > moving.col }.let { if (it < 0) segItems.size else it }
                val reordered = segItems.toMutableList().apply { add(insertAt, candidate) }
                val packed = packSegment(preferredSeg, moving.row, reordered)
                if (packed != null) {
                    val byId = packed.associateBy { it.id }
                    val next = items.map { byId[it.id] ?: it }
                    if (!hasAnyOverlap(next)) return next
                }
            }
        }

        val spot = firstEmptySpot(items, cs, rs, startRow = moving.row, excludeIds = setOf(moving.id))
        val relocated = candidate.copy(row = spot.row, col = spot.col)
        return items.map { if (it.id == moving.id) relocated else it }
    }

    sealed interface DragDropPlan {
        data class FreeDrop(val row: Int, val col: Int, val colSpan: Int) : DragDropPlan
        data class InsertBetween(
            val row: Int,
            val insertCol: Int,
            val fittedColSpan: Int,
            val seamSubCol: Int,
        ) : DragDropPlan
        data class SwapWith(val targetId: String, val row: Int, val col: Int, val colSpan: Int) : DragDropPlan
        data class RowFullHint(
            val row: Int,
            val seamSubCol: Int,
            val proposedCount: Int,
            val proposedColsEach: Int,
        ) : DragDropPlan
        data class ShiftRowBand(
            val row: Int,
            val col: Int,
            val colSpan: Int,
            val isInsertAbove: Boolean = false,
        ) : DragDropPlan
        data class SideBySide(
            val row: Int,
            val col: Int,
            val colSpan: Int,
            val rowSpan: Int,
            val resolvedItems: List<RemoteCanvasItem>,
        ) : DragDropPlan
        data object NoChange : DragDropPlan
    }

    /**
     * Evaluates a live drag over `(targetRow, targetCol, pointerCenterCol)` so the UI can show
     * either an empty slot highlight, a clean between-buttons insertion bar, a swap preview,
     * a clean row-band shift preview, or a non-destructive "Row full — Auto-Fit Row" hint.
     */
    fun planDragDrop(
        items: List<RemoteCanvasItem>,
        itemId: String,
        targetRow: Int,
        targetCol: Int,
        pointerCenterCol: Float,
    ): DragDropPlan {
        val moving = items.firstOrNull { it.id == itemId } ?: return DragDropPlan.NoChange
        val clampedRow = targetRow.coerceAtLeast(0)
        val clampedCol = targetCol.coerceIn(0, GRID_COLUMNS - moving.colSpan)

        // Multi-row widgets, D-Pads, or full-width items support empty drops, universal side-by-side placement, single swaps, AND row-band shifting
        if (moving.rowSpan > 1 || isDpadOrPad(moving)) {
            if (moving.row == clampedRow && moving.col == clampedCol) return DragDropPlan.NoChange
            val candidate = moving.copy(row = clampedRow, col = clampedCol)
            val collisions = items.filter { !it.isHidden && it.id != moving.id && overlaps(candidate, it) }
            if (collisions.isEmpty()) return DragDropPlan.FreeDrop(clampedRow, clampedCol, moving.colSpan)

            // Same-row horizontal swap when dragging an already side-by-side control across its neighbor
            if (clampedRow == moving.row && collisions.size == 1) {
                val other = collisions[0]
                val sameBand = moving.row < other.row + other.rowSpan && other.row < moving.row + moving.rowSpan
                if (sameBand && moving.colSpan + other.colSpan <= GRID_COLUMNS) {
                    val swapped = swapWithSingleCollision(
                        items = items,
                        moving = moving,
                        other = other,
                        preferHorizontal = true,
                    )
                    val swappedMoving = swapped?.firstOrNull { it.id == moving.id }
                    if (swappedMoving != null && (swappedMoving.row != moving.row || swappedMoving.col != moving.col)) {
                        return DragDropPlan.SwapWith(other.id, swappedMoving.row, swappedMoving.col, swappedMoving.colSpan)
                    }
                }
            }

            // Universal side-by-side snap WITHOUT pushing any neighbor vertically (D-Pad <-> VOL/CH/Touchpad/chips)
            trySnapAdjacentFreeSlot(items, moving, clampedRow, clampedCol, collisions, pointerCenterCol)?.let { snapped ->
                return if (snapped.row == moving.row && snapped.col == moving.col) {
                    DragDropPlan.NoChange
                } else {
                    DragDropPlan.FreeDrop(snapped.row, snapped.col, snapped.colSpan)
                }
            }
            tryHorizontalShiftSideBySide(items, moving, clampedRow, clampedCol, pointerCenterCol)?.let { shifted ->
                val placed = shifted.firstOrNull { it.id == moving.id }
                if (placed != null && (placed.row != moving.row || placed.col != moving.col)) {
                    return DragDropPlan.SideBySide(placed.row, placed.col, placed.colSpan, placed.rowSpan, shifted)
                }
            }

            if (collisions.size == 1) {
                val other = collisions[0]
                val swapped = swapWithSingleCollision(
                    items = items,
                    moving = moving,
                    other = other,
                    preferHorizontal = (clampedRow == moving.row),
                )
                val swappedMoving = swapped?.firstOrNull { it.id == moving.id }
                if (swappedMoving != null && (swappedMoving.row != moving.row || swappedMoving.col != moving.col)) {
                    return DragDropPlan.SwapWith(other.id, swappedMoving.row, swappedMoving.col, swappedMoving.colSpan)
                }
            }
            val shifted = shiftRowBandForBlock(items, moving, clampedRow, clampedCol)
                ?: reflowForBlockMove(items, moving, clampedRow, clampedCol)
            val shiftedMoving = shifted?.firstOrNull { it.id == moving.id }
            if (shiftedMoving != null && (shiftedMoving.row != moving.row || shiftedMoving.col != moving.col)) {
                return DragDropPlan.ShiftRowBand(
                    row = shiftedMoving.row,
                    col = shiftedMoving.col,
                    colSpan = shiftedMoving.colSpan,
                )
            }
            return DragDropPlan.NoChange
        }

        // Single-row button: inspect contiguous horizontal segment on targetRow containing pointerCenterCol
        val pointerColInt = pointerCenterCol.toInt().coerceIn(0, GRID_COLUMNS - 1)
        val segs = openSegmentsOnRow(items, clampedRow, excludeIds = setOf(moving.id))
        val seg = segs.firstOrNull { pointerColInt in it }
            ?: segs.minByOrNull { r ->
                minOf(kotlin.math.abs(pointerColInt - r.first), kotlin.math.abs(pointerColInt - r.last))
            }

        val candidate = moving.copy(row = clampedRow, col = clampedCol)
        val collisions = items.filter { !it.isHidden && it.id != moving.id && overlaps(candidate, it) }

        val rowItems = if (seg != null) {
            items.filter {
                !it.isHidden &&
                    it.id != moving.id &&
                    it.row == clampedRow &&
                    it.rowSpan == 1 &&
                    it.col in seg
            }.sortedBy { it.col }
        } else {
            emptyList()
        }

        // Check if pointer is hovering near the seam between adjacent buttons on this row (within 1.5 subcols)
        val seamCandidate = findHoveredSeam(rowItems, pointerCenterCol)

        // 1. Clean empty free-drop whenever target rectangle is completely empty (preserves intentional gaps!)
        if (collisions.isEmpty()) {
            return if (moving.row == clampedRow && moving.col == clampedCol) {
                DragDropPlan.NoChange
            } else {
                DragDropPlan.FreeDrop(clampedRow, clampedCol, moving.colSpan)
            }
        }

        // 1b. Side-slot snap when pointer is inside an open band next to a shrunken D-Pad / multi-row widget
        // (supports both empty open segments AND segments that already hold sibling chips fitting within 12 subcols!)
        if (seg != null && pointerColInt in seg && collisions.any { it.rowSpan > 1 || isDpadOrPad(it) }) {
            val segWidth = seg.last - seg.first + 1
            val usedCols = rowItems.sumOf { it.colSpan }
            val freeCols = segWidth - usedCols
            if (rowItems.isEmpty() && freeCols >= MIN_COL_SPAN) {
                val fitCols = minOf(moving.colSpan, freeCols).coerceIn(MIN_COL_SPAN, segWidth)
                val fitCol = clampedCol.coerceIn(seg.first, seg.last - fitCols + 1)
                val sideCandidate = moving.copy(row = clampedRow, col = fitCol, colSpan = fitCols)
                if (items.none { !it.isHidden && it.id != moving.id && overlaps(sideCandidate, it) }) {
                    return DragDropPlan.FreeDrop(clampedRow, fitCol, fitCols)
                }
            } else if (rowItems.isNotEmpty() && freeCols >= moving.colSpan) {
                trySnapAdjacentFreeSlot(items, moving, clampedRow, clampedCol, collisions, pointerCenterCol)?.let { snapped ->
                    return if (snapped.row == moving.row && snapped.col == moving.col) {
                        DragDropPlan.NoChange
                    } else {
                        DragDropPlan.FreeDrop(snapped.row, snapped.col, snapped.colSpan)
                    }
                }
                tryHorizontalShiftSideBySide(items, moving, clampedRow, clampedCol, pointerCenterCol)?.let { shifted ->
                    val placed = shifted.firstOrNull { it.id == moving.id }
                    if (placed != null && (placed.row != moving.row || placed.col != moving.col)) {
                        return DragDropPlan.SideBySide(placed.row, placed.col, placed.colSpan, placed.rowSpan, shifted)
                    }
                }
            }
        }

        // 2. Smart Insert on this row (near seam, straddling 2+ items, or pointer in open space beside a button)
        if (seg != null && rowItems.isNotEmpty()) {
            val segWidth = seg.last - seg.first + 1
            val usedCols = rowItems.sumOf { it.colSpan }
            val freeCols = segWidth - usedCols
            val pointerOutsideCollider = collisions.size == 1 &&
                (pointerCenterCol < collisions[0].col + 0.5f || pointerCenterCol > collisions[0].col + collisions[0].colSpan - 0.5f)
            val wantsInsert = seamCandidate != null || collisions.size >= 2 || pointerOutsideCollider

            val insertIdx = seamCandidate?.first ?: rowItems.indexOfFirst {
                (it.col + it.colSpan / 2f) > pointerCenterCol
            }.let { if (it < 0) rowItems.size else it }

            val seamSubCol = seamCandidate?.second ?: when {
                insertIdx == 0 -> rowItems.first().col
                insertIdx >= rowItems.size -> (rowItems.last().col + rowItems.last().colSpan).coerceAtMost(seg.last + 1)
                else -> rowItems[insertIdx].col
            }

            if (wantsInsert && freeCols >= moving.colSpan) {
                val previewItems = placeWithoutPackingLeft(seg, clampedRow, rowItems, moving, insertIdx, clampedCol)
                val placedMoving = previewItems?.firstOrNull { it.id == moving.id }
                if (placedMoving != null) {
                    return DragDropPlan.InsertBetween(
                        row = clampedRow,
                        insertCol = placedMoving.col,
                        fittedColSpan = placedMoving.colSpan,
                        seamSubCol = seamSubCol,
                    )
                }
            } else if (wantsInsert && freeCols >= 3) {
                val fitted = moving.copy(colSpan = freeCols)
                val reordered = rowItems.toMutableList().apply { add(insertIdx, fitted) }
                val packed = packSegment(seg, clampedRow, reordered)
                val placedMoving = packed?.firstOrNull { it.id == moving.id }
                if (placedMoving != null) {
                    return DragDropPlan.InsertBetween(
                        row = clampedRow,
                        insertCol = placedMoving.col,
                        fittedColSpan = freeCols,
                        seamSubCol = seamSubCol,
                    )
                }
            } else if (seamCandidate != null && segWidth / (rowItems.size + 1) >= MIN_COL_SPAN) {
                return DragDropPlan.RowFullHint(
                    row = clampedRow,
                    seamSubCol = seamCandidate.second,
                    proposedCount = rowItems.size + 1,
                    proposedColsEach = segWidth / (rowItems.size + 1),
                )
            }
        }

        // 3. Direct swap when hovering squarely over 1 occupied single-row button,
        //    or clean row insertion above/below multi-row widgets (NEVER shifting Trackpad/VOL sideways
        //    or swapping a single-row button with a tall multi-row widget!).
        if (collisions.size == 1) {
            val other = collisions[0]
            if (other.rowSpan > 1 || isDpadOrPad(other)) {
                val midRow = other.row + (other.rowSpan / 2).coerceAtLeast(1)
                val insertRow = if (clampedRow < midRow) other.row else (other.row + other.rowSpan)
                val shifted = insertRowAboveTarget(items, moving, insertRow, clampedCol)
                val placed = shifted?.firstOrNull { it.id == moving.id }
                if (placed != null) {
                    return DragDropPlan.ShiftRowBand(
                        row = placed.row,
                        col = placed.col,
                        colSpan = placed.colSpan,
                        isInsertAbove = true,
                    )
                }
                return DragDropPlan.NoChange
            }
            if (other.rowSpan == moving.rowSpan) {
                val swappedMoving = moving.copy(
                    row = other.row.coerceAtLeast(0),
                    col = other.col.coerceIn(0, GRID_COLUMNS - moving.colSpan),
                )
                val swappedOther = other.copy(
                    row = moving.row.coerceAtLeast(0),
                    col = moving.col.coerceIn(0, GRID_COLUMNS - other.colSpan),
                )
                val next = items.map {
                    when (it.id) {
                        moving.id -> swappedMoving
                        other.id -> swappedOther
                        else -> it
                    }
                }
                if (!hasAnyOverlap(next)) {
                    return DragDropPlan.SwapWith(other.id, swappedMoving.row, swappedMoving.col, swappedMoving.colSpan)
                }
            }
        }

        // 3b. Straddling multiple multi-row widgets (e.g. Trackpad + vertical VOL):
        //     insert cleanly strictly above or below their combined band without disturbing them.
        if (collisions.size >= 2 && collisions.all { it.rowSpan > 1 || isDpadOrPad(it) }) {
            val bandStart = collisions.minOf { it.row }
            val bandEnd = collisions.maxOf { it.row + it.rowSpan }
            val midRow = (bandStart + bandEnd) / 2
            val insertRow = if (clampedRow < midRow) bandStart else bandEnd
            val shifted = insertRowAboveTarget(items, moving, insertRow, clampedCol)
            val placed = shifted?.firstOrNull { it.id == moving.id }
            if (placed != null) {
                return DragDropPlan.ShiftRowBand(
                    row = placed.row,
                    col = placed.col,
                    colSpan = placed.colSpan,
                    isInsertAbove = true,
                )
            }
        }

        if (moving.colSpan == GRID_COLUMNS) {
            val shifted = shiftRowBandForBlock(items, moving, clampedRow, clampedCol)
            val placed = shifted?.firstOrNull { it.id == moving.id }
            if (placed != null) {
                return DragDropPlan.ShiftRowBand(placed.row, placed.col, placed.colSpan)
            }
        }

        return DragDropPlan.NoChange
    }

    /** Returns `(insertIndex, seamSubCol)` if [pointerCenterCol] hovers near a seam between two buttons on a row. */
    private fun findHoveredSeam(
        sortedRowItems: List<RemoteCanvasItem>,
        pointerCenterCol: Float,
    ): Pair<Int, Int>? {
        if (sortedRowItems.size < 2) return null
        var best: Pair<Int, Int>? = null
        var bestDist = 1.6f
        for (i in 0 until sortedRowItems.size - 1) {
            val left = sortedRowItems[i]
            val right = sortedRowItems[i + 1]
            val leftEnd = left.col + left.colSpan
            val rightStart = right.col
            val seamCenter = (leftEnd + rightStart) / 2f
            val dist = kotlin.math.abs(pointerCenterCol - seamCenter)
            // Either directly in the gap between left & right, or within 1.5 subcols of their shared seam
            val inOpenGap = rightStart > leftEnd && pointerCenterCol >= leftEnd - 0.5f && pointerCenterCol <= rightStart + 0.5f
            if (inOpenGap || dist <= bestDist) {
                bestDist = if (inOpenGap) 0f else dist
                best = (i + 1) to seamCenter.toInt().coerceIn(0, GRID_COLUMNS)
            }
        }
        return best
    }

    /**
     * Inserts [moving] at [insertIdx] within [rowItems] inside [seg] while preserving untouched side gaps
     * whenever the target side/gap already fits [moving] without pulling neighbors to `col = 0`.
     */
    private fun placeWithoutPackingLeft(
        seg: IntRange,
        targetRow: Int,
        rowItems: List<RemoteCanvasItem>,
        moving: RemoteCanvasItem,
        insertIdx: Int,
        preferredCol: Int = moving.col,
    ): List<RemoteCanvasItem>? {
        val leftNeighbors = rowItems.subList(0, insertIdx)
        val rightNeighbors = rowItems.subList(insertIdx, rowItems.size)
        val leftEnd = leftNeighbors.maxOfOrNull { it.col + it.colSpan } ?: seg.first
        val rightStart = rightNeighbors.minOfOrNull { it.col } ?: (seg.last + 1)
        if (rightStart - leftEnd >= moving.colSpan) {
            val placedCol = preferredCol.coerceIn(leftEnd, rightStart - moving.colSpan)
            val placed = clampItem(moving.copy(row = targetRow, col = placedCol, widthScale = 1.0f))
            return rowItems.toMutableList().apply { add(insertIdx, placed) }
        }
        val reordered = rowItems.toMutableList().apply { add(insertIdx, moving) }
        return packSegment(seg, targetRow, reordered)
    }

    /**
     * Inserts [itemId] onto [targetRow] at [pointerCenterCol] (packing neighbors on that row
     * cleanly around any multi-row blockers, shrinking only [itemId] if `3 <= freeCols < colSpan`),
     * or falls back cleanly to free drop / swap via [planDragDrop].
     */
    fun moveOrInsert(
        items: List<RemoteCanvasItem>,
        itemId: String,
        targetRow: Int,
        targetCol: Int,
        pointerCenterCol: Float = targetCol.toFloat() + (items.firstOrNull { it.id == itemId }?.colSpan ?: 3) / 2f,
    ): List<RemoteCanvasItem> {
        val moving = items.firstOrNull { it.id == itemId } ?: return items
        return when (val plan = planDragDrop(items, itemId, targetRow, targetCol, pointerCenterCol)) {
            is DragDropPlan.FreeDrop -> {
                val adjusted = if (plan.colSpan != moving.colSpan) {
                    items.map {
                        if (it.id == itemId) clampItem(it.copy(colSpan = plan.colSpan, widthScale = 1.0f))
                        else it
                    }
                } else {
                    items
                }
                moveOrSwap(adjusted, itemId, plan.row, plan.col)
            }
            is DragDropPlan.SideBySide -> plan.resolvedItems
            is DragDropPlan.SwapWith -> moveOrSwap(items, itemId, targetRow, targetCol)
            is DragDropPlan.ShiftRowBand -> {
                if (plan.isInsertAbove) {
                    insertRowAboveTarget(items, moving, plan.row, plan.col) ?: items
                } else {
                    shiftRowBandForBlock(items, moving, targetRow, targetCol)
                        ?: reflowForBlockMove(items, moving, targetRow, targetCol)
                        ?: items
                }
            }
            is DragDropPlan.InsertBetween -> insertOnRow(
                items = items,
                itemId = itemId,
                targetRow = plan.row,
                pointerCenterCol = pointerCenterCol,
                allowShrinkToFit = true,
                preferredCol = plan.insertCol,
            )
            is DragDropPlan.RowFullHint, DragDropPlan.NoChange -> items
        }
    }

    /**
     * Explicitly inserts [itemId] between buttons on [targetRow] at [pointerCenterCol].
     * Never silently bounces [itemId] to another row if the row cannot fit >= 3 subcolumns.
     */
    fun insertOnRow(
        items: List<RemoteCanvasItem>,
        itemId: String,
        targetRow: Int,
        pointerCenterCol: Float,
        allowShrinkToFit: Boolean = true,
        preferredCol: Int? = null,
    ): List<RemoteCanvasItem> {
        val moving = items.firstOrNull { it.id == itemId } ?: return items
        if (moving.rowSpan > 1 || isDpadOrPad(moving)) return items
        val clampedRow = targetRow.coerceAtLeast(0)
        val pointerColInt = pointerCenterCol.toInt().coerceIn(0, GRID_COLUMNS - 1)
        val segs = openSegmentsOnRow(items, clampedRow, excludeIds = setOf(moving.id))
        val seg = segs.firstOrNull { pointerColInt in it } ?: return items

        val rowItems = items.filter {
            !it.isHidden &&
                it.id != moving.id &&
                it.row == clampedRow &&
                it.rowSpan == 1 &&
                it.col in seg
        }.sortedBy { it.col }

        val insertIdx = rowItems.indexOfFirst {
            (it.col + it.colSpan / 2f) > pointerCenterCol
        }.let { if (it < 0) rowItems.size else it }

        val segWidth = seg.last - seg.first + 1
        val usedCols = rowItems.sumOf { it.colSpan }
        val freeCols = segWidth - usedCols

        val targetColSpan = when {
            freeCols >= moving.colSpan -> moving.colSpan
            allowShrinkToFit && freeCols >= 3 -> freeCols
            else -> return items
        }

        val adjustedMoving = moving.copy(colSpan = targetColSpan, widthScale = 1.0f)
        val placed = placeWithoutPackingLeft(
            seg = seg,
            targetRow = clampedRow,
            rowItems = rowItems,
            moving = adjustedMoving,
            insertIdx = insertIdx,
            preferredCol = preferredCol ?: (pointerCenterCol - targetColSpan / 2f).roundToInt(),
        ) ?: return items
        val byId = placed.associateBy { it.id }
        val next = items.map { byId[it.id] ?: it }
        return if (hasAnyOverlap(next)) items else next
    }

    /**
     * Evenly redistributes all single-row buttons on [targetRow] (optionally pulling in [extraItemId]
     * at [insertCenterCol]) across open subcolumns (`12 / count`, e.g., `4+4+4` or `3+3+3+3`).
     */
    fun autoFitRow(
        items: List<RemoteCanvasItem>,
        targetRow: Int,
        extraItemId: String? = null,
        insertCenterCol: Float? = null,
    ): List<RemoteCanvasItem> {
        val clampedRow = targetRow.coerceAtLeast(0)
        val extra = extraItemId?.let { id -> items.firstOrNull { it.id == id && !it.isHidden && it.rowSpan == 1 && !isDpadOrPad(it) } }
        val excludeSet = if (extra != null) setOf(extra.id) else emptySet()
        val pointerCol = (insertCenterCol ?: (extra?.let { it.col + it.colSpan / 2f } ?: 6f))
            .toInt()
            .coerceIn(0, GRID_COLUMNS - 1)

        val segs = openSegmentsOnRow(items, clampedRow, excludeIds = excludeSet)
        val seg = segs.firstOrNull { pointerCol in it } ?: segs.maxByOrNull { it.last - it.first + 1 } ?: return items
        val segWidth = seg.last - seg.first + 1

        val existing = items.filter {
            !it.isHidden &&
                it.id !in excludeSet &&
                it.row == clampedRow &&
                it.rowSpan == 1 &&
                it.col in seg
        }.sortedBy { it.col }.toMutableList()

        if (extra != null) {
            val idx = if (insertCenterCol != null) {
                existing.indexOfFirst { (it.col + it.colSpan / 2f) > insertCenterCol }
                    .let { if (it < 0) existing.size else it }
            } else {
                existing.size
            }
            existing.add(idx, extra)
        }

        if (existing.isEmpty()) return items
        val baseSpan = segWidth / existing.size
        if (baseSpan < MIN_COL_SPAN) return items
        val remainder = segWidth % existing.size

        var cursor = seg.first
        val fitted = existing.mapIndexed { i, item ->
            val span = baseSpan + if (i < remainder) 1 else 0
            val next = clampItem(
                item.copy(
                    row = clampedRow,
                    col = cursor,
                    colSpan = span,
                    widthScale = 1.0f,
                ),
            )
            cursor += span
            next
        }
        val byId = fitted.associateBy { it.id }
        val next = items.map { byId[it.id] ?: it }
        return if (hasAnyOverlap(next)) items else next
    }

    /** Updates custom widthScale / heightDp / overallScale with strict clamping. */
    fun updateItemDimensions(
        items: List<RemoteCanvasItem>,
        itemId: String,
        widthScale: Float? = null,
        heightDp: Float? = null,
        overallScale: Float? = null,
    ): List<RemoteCanvasItem> = items.map { item ->
        if (item.id != itemId) item
        else clampItem(
            item.copy(
                widthScale = widthScale ?: item.widthScale,
                heightDp = heightDp ?: item.heightDp,
                overallScale = overallScale ?: item.overallScale,
            ),
        )
    }

    /**
     * Resizes [itemId] from a direct drag-resize handle (`colSpan` 2..12 and/or `heightDp` + `rowSpan`),
     * preserving strict non-overlap invariants.
     */
    fun resizeItemFromHandle(
        items: List<RemoteCanvasItem>,
        itemId: String,
        newColSpan: Int? = null,
        newHeightDp: Float? = null,
        newRowSpan: Int? = null,
    ): List<RemoteCanvasItem> {
        val moving = items.firstOrNull { it.id == itemId } ?: return items
        val dpadLike = isDpadOrPad(moving)
        val minCs = if (dpadLike) MIN_DPAD_COL_SPAN else MIN_COL_SPAN
        val cs = (newColSpan ?: moving.colSpan).coerceIn(minCs, GRID_COLUMNS)
        val targetH = if (newHeightDp != null) {
            if (dpadLike) newHeightDp.coerceIn(MIN_DPAD_HEIGHT_DP, MAX_DPAD_HEIGHT_DP)
            else newHeightDp.coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP)
        } else {
            moving.heightDp
        }
        val inferredRs = newRowSpan ?: if (dpadLike) {
            ((targetH + GRID_GAP_DP) / (BASE_ROW_DP + GRID_GAP_DP)).roundToInt().coerceIn(2, 4)
        } else {
            when {
                targetH >= 96f -> 2
                else -> 1
            }
        }
        val resizedGrid = resizeItem(
            items = items.map { if (it.id == itemId) it.copy(heightDp = targetH) else it },
            itemId = itemId,
            newColSpan = cs,
            newRowSpan = inferredRs,
        )
        return resizedGrid.map { if (it.id == itemId) clampItem(it.copy(heightDp = targetH)) else it }
    }

    /**
     * Toggles [itemId] between [RemoteButtonOrientation.HORIZONTAL] and [RemoteButtonOrientation.VERTICAL],
     * swapping its logical grid footprint (`colSpan` <-> narrow `2-3` cols, `rowSpan` `1` <-> `2` rows,
     * and height `BASE_ROW_DP` <-> `112dp`) so rockers and buttons genuinely reshape cleanly without overlaps.
     */
    fun setItemOrientation(
        items: List<RemoteCanvasItem>,
        itemId: String,
        targetOrientation: RemoteButtonOrientation,
    ): List<RemoteCanvasItem> {
        val item = items.firstOrNull { it.id == itemId } ?: return items
        if (isDpadOrPad(item)) {
            return items
        }
        if (item.orientation == targetOrientation) return items

        val updated = if (targetOrientation == RemoteButtonOrientation.VERTICAL) {
            val targetCols = 3
            val targetRows = maxOf(item.rowSpan, 2)
            val targetHeight = maxOf(item.heightDp, BASE_ROW_DP * 2f + GRID_GAP_DP).coerceIn(112f, 132f)
            val oriented = item.copy(
                orientation = targetOrientation,
                heightDp = if (isVolumeOrChannelControl(item)) maxOf(item.heightDp, 112f) else targetHeight,
                widthScale = 1.0f,
                overallScale = 1.0f,
            )
            val withOrientation = items.map { if (it.id == itemId) oriented else it }
            resizeItem(withOrientation, itemId, newColSpan = targetCols, newRowSpan = targetRows)
        } else {
            val targetCols = if (item.colSpan <= 3) 6 else item.colSpan.coerceIn(4, GRID_COLUMNS)
            val targetHeight = BASE_ROW_DP
            val oriented = item.copy(
                orientation = targetOrientation,
                heightDp = targetHeight,
                widthScale = 1.0f,
                overallScale = 1.0f,
            )
            val withOrientation = items.map { if (it.id == itemId) oriented else it }
            resizeItem(withOrientation, itemId, newColSpan = targetCols, newRowSpan = 1)
        }
        return resolveNonOverlapping(updated)
    }

    /** Guarantees zero overlaps across any list (used on decode / unhide / add). */
    fun resolveNonOverlapping(items: List<RemoteCanvasItem>): List<RemoteCanvasItem> {
        val placed = mutableListOf<RemoteCanvasItem>()
        for (raw in items) {
            val item = clampItem(raw)
            if (item.isHidden) {
                placed += item
                continue
            }
            val collides = placed.any { !it.isHidden && overlaps(item, it) }
            if (!collides) {
                placed += item
            } else {
                val spot = firstEmptySpot(placed, item.colSpan, item.rowSpan, startRow = item.row)
                placed += item.copy(row = spot.row, col = spot.col)
            }
        }
        return placed
    }

    /** Computes effective inter-tile spacing in dp combining GridSpacingPreset with profile buttonSpacingDp. */
    fun effectiveGridGapDp(
        spacingPreset: GridSpacingPreset,
        customization: RemoteCustomizationConfig,
    ): Float {
        val safeBase = customization.buttonSpacingDp.coerceIn(6, 20).toFloat()
        val factor = spacingPreset.dpValue / GridSpacingPreset.NORMAL.dpValue
        return (safeBase * factor).coerceIn(2f, 24f)
    }

    /** Applies [RemoteCustomizationConfig] group toggles and hidden built-in IDs onto grid items. */
    fun applyCustomizationVisibility(
        items: List<RemoteCanvasItem>,
        customization: RemoteCustomizationConfig,
    ): List<RemoteCanvasItem> = items.map { item ->
        val builtInId = when {
            item.action == "CMD:POWER" -> BuiltInButtonId.POWER
            item.action == NAV_KEYBOARD -> BuiltInButtonId.KEYBOARD_BAR
            isDpadOrPad(item) -> BuiltInButtonId.DPAD
            item.action == "CMD:BACK" -> BuiltInButtonId.BACK
            item.action == "CMD:HOME" -> BuiltInButtonId.HOME
            item.action == NAV_VOICE || item.action == "CMD:VOICE" -> BuiltInButtonId.VOICE
            item.action == "CMD:MUTE" -> BuiltInButtonId.MUTE
            item.action == "CMD:PLAY_PAUSE" -> BuiltInButtonId.PLAY_PAUSE
            item.action == NAV_VOL_ROCKER ||
                item.action == NAV_VOL_ROCKER_VERT ||
                item.action == "CMD:VOLUME_UP" ||
                item.action == "CMD:VOLUME_DOWN" -> BuiltInButtonId.VOLUME_ROCKER
            item.isBuiltIn && item.action.startsWith(ACTION_APP_PREFIX) && item.id !in setOf("inp", "settings") ->
                BuiltInButtonId.FAVORITES_STRIP
            else -> null
        }
        val hiddenByConfig = builtInId != null && !customization.isVisible(builtInId)
        if (hiddenByConfig && !item.isHidden) item.copy(isHidden = true) else item
    }

    /**
     * Computes per-row dp heights from the actual rendered heights of items in each row band
     * so single-row buttons stay uniform and tall multi-row widgets (D-Pad, Trackpad, Joystick,
     * vertical VOL/CH sliders) never receive inflated dead vertical padding.
     */
    fun computeRowHeightsDp(
        items: List<RemoteCanvasItem>,
        gapDp: Float,
        buttonSizeScale: Float = 1.0f,
        dpadScale: Float = 1.0f,
    ): List<Float> {
        val safeBtnScale = buttonSizeScale.coerceIn(0.80f, 1.30f)
        val safeDpadScale = dpadScale.coerceIn(0.80f, 1.20f)
        val safeGap = gapDp.coerceAtLeast(0f)
        val totalRows = maxRowCount(items).coerceAtLeast(1)
        val visible = items.filterNot { it.isHidden }
        val singleRowItems = visible.filter { it.rowSpan == 1 && !isDpadOrPad(it) }
        val multiRowItems = visible.filter { it.rowSpan > 1 || isDpadOrPad(it) }

        val hasSingleRowItem = BooleanArray(totalRows)
        singleRowItems.forEach { item ->
            if (item.row in 0 until totalRows) {
                hasSingleRowItem[item.row] = true
            }
        }
        val hasMultiRowItem = BooleanArray(totalRows)
        multiRowItems.forEach { item ->
            val rStart = item.row.coerceIn(0, totalRows - 1)
            val rEnd = (item.row + item.rowSpan.coerceAtLeast(1) - 1).coerceIn(rStart, totalRows - 1)
            for (r in rStart..rEnd) {
                hasMultiRowItem[r] = true
            }
        }

        val defaultSingleRowH = (BASE_ROW_DP * safeBtnScale)
            .coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP * 1.25f)
        // Rows occupied solely by multi-row widgets start at the compact floor instead of
        // BASE_ROW_DP * safeBtnScale, so the band hugs the widget's actual desired height.
        val rowHeights = MutableList(totalRows) { r ->
            if (hasMultiRowItem[r] && !hasSingleRowItem[r]) MIN_BUTTON_HEIGHT_DP else defaultSingleRowH
        }

        singleRowItems.forEach { item ->
            val scaledH = (item.heightDp * item.overallScale * safeBtnScale)
                .coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP * 1.30f)
            if (item.row in 0 until totalRows) {
                rowHeights[item.row] = maxOf(rowHeights[item.row], scaledH)
            }
        }

        val desiredMultiHeights = multiRowItems.map { item ->
            val desiredH = if (isDpadOrPad(item)) {
                (item.heightDp * item.overallScale * safeDpadScale)
                    .coerceIn(MIN_DPAD_HEIGHT_DP * 0.80f, MAX_DPAD_HEIGHT_DP * 1.20f)
            } else {
                (item.heightDp * item.overallScale * safeBtnScale)
                    .coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP * 2f)
            }
            item to desiredH
        }.sortedByDescending { it.second }

        desiredMultiHeights.forEach { (item, desiredH) ->
            val rStart = item.row.coerceIn(0, totalRows - 1)
            val rEnd = (item.row + item.rowSpan.coerceAtLeast(1) - 1).coerceIn(rStart, totalRows - 1)
            val spanRows = rEnd - rStart + 1
            val currentSpanH = (rStart..rEnd).sumOf { rowHeights[it].toDouble() }.toFloat() +
                (spanRows - 1).coerceAtLeast(0) * safeGap
            if (desiredH > currentSpanH) {
                val extraPerRow = (desiredH - currentSpanH) / spanRows.toFloat()
                for (r in rStart..rEnd) {
                    rowHeights[r] += extraPerRow
                }
            }
        }
        return rowHeights
    }

    data class AddableShortcut(
        val id: String,
        val label: String,
        val action: String,
        val iconKey: String,
        val defaultColSpan: Int = 3,
        val defaultRowSpan: Int = 1,
        val defaultShape: RemoteCanvasShape = RemoteCanvasShape.ROUNDED_SQUARE,
        val defaultAccentHex: String? = null,
    )

    val ADDABLE_BUILT_INS: List<AddableShortcut> = listOf(
        AddableShortcut("back", "Back", "CMD:BACK", "back", 3, 1),
        AddableShortcut("home", "Home", "CMD:HOME", "home", 3, 1),
        AddableShortcut("mic", "Mic", NAV_VOICE, "mic", 3, 1, RemoteCanvasShape.PILL),
        AddableShortcut("mute", "Mute", "CMD:MUTE", "mute", 3, 1),
        AddableShortcut("menu", "Menu", "CMD:MENU", "menu", 3, 1),
        AddableShortcut("info", "Info", "CMD:MENU", "info", 3, 1),
        AddableShortcut("captions", "Captions", "CMD:MENU", "menu", 6, 1),
        AddableShortcut("power", "Power", "CMD:POWER", "power", 3, 1, RemoteCanvasShape.CIRCLE, "#EF4444"),
        AddableShortcut("play_pause", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", 6, 1),
        AddableShortcut("rewind", "Rew 10s", "CMD:MEDIA_REWIND", "rewind", 3, 1),
        AddableShortcut("ff", "FF 10s", "CMD:MEDIA_FAST_FORWARD", "ff", 3, 1),
        AddableShortcut("prev", "Prev", "CMD:MEDIA_PREVIOUS", "prev", 3, 1),
        AddableShortcut("next", "Next", "CMD:MEDIA_NEXT", "next", 3, 1),
        AddableShortcut("vol_up", "Vol +", "CMD:VOLUME_UP", "vol_up", 3, 1),
        AddableShortcut("vol_down", "Vol −", "CMD:VOLUME_DOWN", "vol_down", 3, 1),
        AddableShortcut("ch_up", "Channel +", "CMD:UP", "ch_rocker", 3, 1),
        AddableShortcut("ch_down", "Channel −", "CMD:DOWN", "ch_rocker", 3, 1),
        AddableShortcut("vol_rocker", "Vol −/+", NAV_VOL_ROCKER, "vol_rocker", 6, 1, RemoteCanvasShape.PILL),
        AddableShortcut("vol_rocker_vert", "Vol ↕", NAV_VOL_ROCKER_VERT, "vol_rocker", 3, 2, RemoteCanvasShape.PILL),
        AddableShortcut("ch_rocker", "Ch −/+", NAV_CH_ROCKER, "ch_rocker", 6, 1, RemoteCanvasShape.PILL),
        AddableShortcut("ch_rocker_vert", "Ch ↕", NAV_CH_ROCKER_VERT, "ch_rocker", 3, 2, RemoteCanvasShape.PILL),
        AddableShortcut("keyboard", "Keyboard", NAV_KEYBOARD, "keyboard", 6, 1),
        AddableShortcut("apps", "All Apps", NAV_APPS, "apps", 6, 1),
        AddableShortcut("touchpad", "Touchpad", NAV_TOUCHPAD, "mouse", 6, 1),
        AddableShortcut("media", "Media", NAV_MEDIA, "media", 6, 1),
        AddableShortcut("numpad", "Numpad", NAV_NUMPAD, "numpad", 6, 1),
        AddableShortcut("dpad", "D-Pad", NAV_DPAD, "dpad", 12, 4, RemoteCanvasShape.CIRCLE),
        AddableShortcut("trackpad", "Trackpad", NAV_TRACKPAD, "dpad", 9, 3, RemoteCanvasShape.ROUNDED_SQUARE),
        AddableShortcut("joystick", "Joystick", NAV_JOYSTICK, "gamepad", 6, 3, RemoteCanvasShape.CIRCLE),
        AddableShortcut("tv_settings", "TV Settings", "APP:com.android.tv.settings", "settings", 6, 1, defaultAccentHex = "#64748B"),
        AddableShortcut("input_source", "Input", "APP:com.android.tv.settings", "settings", 6, 1, defaultAccentHex = "#64748B"),
        AddableShortcut("youtube", "YouTube", "APP:com.google.android.youtube.tv", "play", 6, 1, defaultAccentHex = "#EF4444"),
        AddableShortcut("netflix", "Netflix", "APP:com.netflix.ninja", "movie", 6, 1, defaultAccentHex = "#E50914"),
        AddableShortcut("prime", "Prime Video", "APP:com.amazon.amazonvideo.livingroom", "movie", 6, 1, defaultAccentHex = "#00A8E1"),
        AddableShortcut("hotstar", "JioHotstar", "APP:in.startv.hotstar", "app", 6, 1, defaultAccentHex = "#2563EB"),
    )

    val COLOR_SWATCHES: List<Pair<String, String>> = listOf(
        "Auto" to "",
        "Cyan" to "#22D3EE",
        "Blue" to "#3B82F6",
        "Indigo" to "#6366F1",
        "Purple" to "#8B5CF6",
        "Red" to "#EF4444",
        "Amber" to "#F59E0B",
        "Emerald" to "#10B981",
        "White" to "#F8FAFC",
        "Slate" to "#64748B",
    )

    /** Builds a clean, strictly non-overlapping 12-subcolumn layout for any of the 6 Remote Screen Models. */
    fun itemsForModel(
        model: RemoteScreenModel,
        installedApps: List<TvAppItem> = emptyList(),
        isGlassStyle: Boolean = false,
    ): List<RemoteCanvasItem> {
        val appearance = if (isGlassStyle) RemoteCanvasAppearance.LIQUID_GLASS else RemoteCanvasAppearance.SOLID
        val hotstar = QuickTvAppShortcut.resolveHotstarPackage(installedApps)
        val hotstarPkg = hotstar?.packageName ?: QuickTvAppShortcut.HOTSTAR.packageName
        val hotstarLabel = hotstar?.effectiveLabel?.takeIf { it.isNotBlank() } ?: "Hotstar"

        val raw = when (model) {
            RemoteScreenModel.CLASSIC_TV -> listOf(
                RemoteCanvasItem("settings", "TV Settings", "APP:${QuickTvAppShortcut.TV_SETTINGS.packageName}", "settings", row = 0, col = 0, colSpan = 6, heightDp = 46f, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("apps", "TV Apps", NAV_APPS, "apps", row = 0, col = 6, colSpan = 6, heightDp = 46f, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 1, col = 0, colSpan = 6, heightDp = 46f, appearance = appearance, shape = RemoteCanvasShape.PILL, accentColorHex = "#E53935"),
                RemoteCanvasItem("nf", "Netflix", "APP:${QuickTvAppShortcut.NETFLIX.packageName}", "movie", row = 1, col = 6, colSpan = 6, heightDp = 46f, appearance = appearance, shape = RemoteCanvasShape.PILL, accentColorHex = "#C62828"),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 2, col = 0, colSpan = 12, rowSpan = 4, heightDp = 236f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 6, col = 0, colSpan = 3, heightDp = 52f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 6, col = 3, colSpan = 6, heightDp = 52f, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mic", "Mic", NAV_VOICE, "mic", row = 6, col = 9, colSpan = 3, heightDp = 52f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 7, col = 0, colSpan = 3, heightDp = 52f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play", "CMD:PLAY_PAUSE", "play_pause", row = 7, col = 3, colSpan = 3, heightDp = 52f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol", "Vol −/+", NAV_VOL_ROCKER, "vol_rocker", row = 7, col = 6, colSpan = 6, heightDp = 52f, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
            )

            RemoteScreenModel.REAL_TV_REMOTE -> listOf(
                RemoteCanvasItem("pwr", "Power", "CMD:POWER", "power", row = 0, col = 0, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY, accentColorHex = "#EF4444"),
                RemoteCanvasItem("inp", "Input", "APP:com.android.tv.settings", "settings", row = 0, col = 3, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 0, col = 9, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 1, col = 0, colSpan = 12, rowSpan = 3, heightDp = 188f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol_v", "Vol", NAV_VOL_ROCKER_VERT, "vol_rocker", row = 4, col = 0, colSpan = 3, rowSpan = 2, heightDp = 112f, orientation = RemoteButtonOrientation.VERTICAL, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 4, col = 3, colSpan = 6, heightDp = 54f, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 5, col = 3, colSpan = 6, heightDp = 54f, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("ch_v", "Ch", NAV_CH_ROCKER_VERT, "ch_rocker", row = 4, col = 9, colSpan = 3, rowSpan = 2, heightDp = 112f, orientation = RemoteButtonOrientation.VERTICAL, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("rew", "Rew", "CMD:MEDIA_REWIND", "rewind", row = 6, col = 0, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play", "CMD:PLAY_PAUSE", "play_pause", row = 6, col = 3, colSpan = 6, appearance = appearance),
                RemoteCanvasItem("ff", "FF", "CMD:MEDIA_FAST_FORWARD", "ff", row = 6, col = 9, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 7, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#EF4444"),
                RemoteCanvasItem("nf", "Netflix", "APP:${QuickTvAppShortcut.NETFLIX.packageName}", "movie", row = 7, col = 6, colSpan = 6, appearance = appearance, accentColorHex = "#E50914"),
            )

            RemoteScreenModel.APPLE_TV_TOUCH -> listOf(
                RemoteCanvasItem("pad", "Touchpad", NAV_TRACKPAD, "dpad", row = 0, col = 0, colSpan = 9, rowSpan = 4, heightDp = 224f, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.SQUIRCLE, cornerRadiusDp = 28f, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol_v", "Vol", NAV_VOL_ROCKER_VERT, "vol_rocker", row = 0, col = 9, colSpan = 3, rowSpan = 4, orientation = RemoteButtonOrientation.VERTICAL, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL, cornerRadiusDp = 32f),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 4, col = 0, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("home", "TV Home", "CMD:HOME", "home", row = 4, col = 6, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("mic", "Mic", NAV_VOICE, "mic", row = 5, col = 0, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 5, col = 3, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", row = 5, col = 6, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL),
            )

            RemoteScreenModel.ONE_HAND_MINI -> listOf(
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 0, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#EF4444"),
                RemoteCanvasItem("nf", "Netflix", "APP:${QuickTvAppShortcut.NETFLIX.packageName}", "movie", row = 0, col = 6, colSpan = 6, appearance = appearance, accentColorHex = "#E50914"),
                RemoteCanvasItem("pv", "Prime Video", "APP:${QuickTvAppShortcut.PRIME_VIDEO.packageName}", "movie", row = 1, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#00A8E1"),
                RemoteCanvasItem("apps", "All Apps", NAV_APPS, "apps", row = 1, col = 6, colSpan = 6, appearance = appearance),
                // Row 2 intentionally left open as thumb-zone breathing space.
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 3, col = 0, colSpan = 12, rowSpan = 3, heightDp = 188f, appearance = appearance, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 6, col = 0, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 6, col = 3, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 6, col = 9, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", row = 7, col = 0, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("vol", "Vol −/+", NAV_VOL_ROCKER, "vol_rocker", row = 7, col = 6, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
            )

            RemoteScreenModel.TILE_DASHBOARD -> listOf(
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 0, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#EF4444"),
                RemoteCanvasItem("nf", "Netflix", "APP:${QuickTvAppShortcut.NETFLIX.packageName}", "movie", row = 0, col = 6, colSpan = 6, appearance = appearance, accentColorHex = "#E50914"),
                RemoteCanvasItem("pv", "Prime Video", "APP:${QuickTvAppShortcut.PRIME_VIDEO.packageName}", "movie", row = 1, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#00A8E1"),
                RemoteCanvasItem("hs", hotstarLabel, "APP:$hotstarPkg", "app", row = 1, col = 6, colSpan = 6, appearance = appearance, accentColorHex = "#2563EB"),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 2, col = 0, colSpan = 6, rowSpan = 3, heightDp = 172f, appearance = appearance, shape = RemoteCanvasShape.SQUIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol", "Vol −/+", NAV_VOL_ROCKER, "vol_rocker", row = 2, col = 6, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.ROUNDED_SQUARE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("ch", "Ch −/+", NAV_CH_ROCKER, "ch_rocker", row = 3, col = 6, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.ROUNDED_SQUARE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 4, col = 6, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mic", "Mic", NAV_VOICE, "mic", row = 4, col = 9, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", row = 5, col = 0, colSpan = 6, appearance = appearance),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 5, col = 6, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 5, col = 9, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("settings", "TV Settings", "APP:com.android.tv.settings", "settings", row = 6, col = 0, colSpan = 4, appearance = appearance),
                RemoteCanvasItem("kb", "Keyboard", NAV_KEYBOARD, "keyboard", row = 6, col = 4, colSpan = 4, appearance = appearance),
                RemoteCanvasItem("apps", "TV Apps", NAV_APPS, "apps", row = 6, col = 8, colSpan = 4, appearance = appearance),
            )

            RemoteScreenModel.CINEMA_NIGHT -> listOf(
                RemoteCanvasItem("pp", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", row = 0, col = 0, colSpan = 6, appearance = appearance, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("rew", "Rew 10s", "CMD:MEDIA_REWIND", "rewind", row = 0, col = 6, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("ff", "FF 10s", "CMD:MEDIA_FAST_FORWARD", "ff", row = 0, col = 9, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 1, col = 0, colSpan = 3, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol", "Vol −/+", NAV_VOL_ROCKER, "vol_rocker", row = 1, col = 3, colSpan = 9, appearance = appearance, shape = RemoteCanvasShape.PILL, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("cc", "Captions", "CMD:MENU", "menu", row = 2, col = 0, colSpan = 6, appearance = appearance),
                RemoteCanvasItem("info", "Info", "CMD:MENU", "info", row = 2, col = 6, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.TEXT_ONLY),
                RemoteCanvasItem("audio", "Audio", NAV_MEDIA, "media", row = 2, col = 9, colSpan = 3, appearance = appearance, labelMode = RemoteCanvasLabelMode.TEXT_ONLY),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 3, col = 0, colSpan = 12, rowSpan = 3, heightDp = 188f, appearance = appearance, shape = RemoteCanvasShape.SQUIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("nf", "Netflix", "APP:${QuickTvAppShortcut.NETFLIX.packageName}", "movie", row = 6, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#E50914"),
                RemoteCanvasItem("pv", "Prime Video", "APP:${QuickTvAppShortcut.PRIME_VIDEO.packageName}", "movie", row = 6, col = 6, colSpan = 6, appearance = appearance, accentColorHex = "#00A8E1"),
                RemoteCanvasItem("hs", hotstarLabel, "APP:$hotstarPkg", "app", row = 7, col = 0, colSpan = 6, appearance = appearance, accentColorHex = "#2563EB"),
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 7, col = 6, colSpan = 6, appearance = appearance, accentColorHex = "#EF4444"),
            )

            RemoteScreenModel.SIRI_RING -> listOf(
                RemoteCanvasItem("pwr", "Power", "CMD:POWER", "power", row = 0, col = 0, colSpan = 3, appearance = RemoteCanvasAppearance.CERAMIC_GLOSS, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY, accentColorHex = "#EF4444"),
                RemoteCanvasItem("mic", "Voice", NAV_VOICE, "mic", row = 0, col = 9, colSpan = 3, appearance = RemoteCanvasAppearance.CERAMIC_GLOSS, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 1, col = 0, colSpan = 12, rowSpan = 4, heightDp = 216f, appearance = RemoteCanvasAppearance.CERAMIC_GLOSS, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 5, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("home", "TV Home", "CMD:HOME", "home", row = 5, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("pp", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", row = 6, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("vol", "Volume", NAV_VOL_ROCKER, "vol_rocker", row = 6, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.SLIDER),
            )

            RemoteScreenModel.GAMING_PAD -> listOf(
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 0, col = 0, colSpan = 4, appearance = RemoteCanvasAppearance.CARBON_MATTE, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 0, col = 4, colSpan = 4, appearance = RemoteCanvasAppearance.CARBON_MATTE, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("menu", "Menu", "CMD:MENU", "menu", row = 0, col = 8, colSpan = 4, appearance = RemoteCanvasAppearance.CARBON_MATTE, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("joy", "Joystick", NAV_JOYSTICK, "gamepad", row = 1, col = 0, colSpan = 6, rowSpan = 3, heightDp = 176f, appearance = RemoteCanvasAppearance.NEON_CYBER, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("ok", "OK", "CMD:OK", "ok", row = 1, col = 6, colSpan = 6, rowSpan = 1, heightDp = 56f, appearance = RemoteCanvasAppearance.NEON_CYBER, shape = RemoteCanvasShape.PILL, accentColorHex = "#22D3EE"),
                RemoteCanvasItem("pp", "Play", "CMD:PLAY_PAUSE", "play_pause", row = 2, col = 6, colSpan = 3, appearance = RemoteCanvasAppearance.CARBON_MATTE, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 2, col = 9, colSpan = 3, appearance = RemoteCanvasAppearance.CARBON_MATTE, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol", "Volume", NAV_VOL_ROCKER, "vol_rocker", row = 3, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.CARBON_MATTE, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.STEPPED_BARS),
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 4, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.CARBON_MATTE, accentColorHex = "#EF4444"),
                RemoteCanvasItem("apps", "TV Apps", NAV_APPS, "apps", row = 4, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.CARBON_MATTE),
            )

            RemoteScreenModel.SENIOR_BIG -> listOf(
                RemoteCanvasItem("pwr", "Power", "CMD:POWER", "power", row = 0, col = 0, colSpan = 6, heightDp = 64f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.ROUNDED_SQUARE, accentColorHex = "#EF4444"),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 0, col = 6, colSpan = 6, heightDp = 64f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.ROUNDED_SQUARE),
                RemoteCanvasItem("vol", "Volume", NAV_VOL_ROCKER, "vol_rocker", row = 1, col = 0, colSpan = 12, heightDp = 64f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.ROCKER),
                RemoteCanvasItem("ch", "Channel", NAV_CH_ROCKER, "ch_rocker", row = 2, col = 0, colSpan = 12, heightDp = 64f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.ROCKER),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 3, col = 0, colSpan = 12, rowSpan = 4, heightDp = 228f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 7, col = 0, colSpan = 6, heightDp = 64f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.ROUNDED_SQUARE),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 7, col = 6, colSpan = 6, heightDp = 64f, appearance = RemoteCanvasAppearance.SOLID, shape = RemoteCanvasShape.ROUNDED_SQUARE),
            )

            RemoteScreenModel.GLASS_FLOAT -> listOf(
                RemoteCanvasItem("mic", "Mic", NAV_VOICE, "mic", row = 0, col = 0, colSpan = 4, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("kb", "Keys", NAV_KEYBOARD, "keyboard", row = 0, col = 4, colSpan = 4, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("apps", "Apps", NAV_APPS, "apps", row = 0, col = 8, colSpan = 4, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 1, col = 0, colSpan = 12, rowSpan = 4, heightDp = 220f, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 5, col = 0, colSpan = 3, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 5, col = 3, colSpan = 6, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 5, col = 9, colSpan = 3, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play", "CMD:PLAY_PAUSE", "play_pause", row = 6, col = 0, colSpan = 4, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("vol", "Volume", NAV_VOL_ROCKER, "vol_rocker", row = 6, col = 4, colSpan = 8, appearance = RemoteCanvasAppearance.LIQUID_GLASS, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.SLIDER),
            )

            RemoteScreenModel.MEDIA_HUB -> listOf(
                RemoteCanvasItem("rew", "Rew", "CMD:MEDIA_REWIND", "rewind", row = 0, col = 0, colSpan = 3, appearance = RemoteCanvasAppearance.NEUMORPHIC, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("pp", "Play/Pause", "CMD:PLAY_PAUSE", "play_pause", row = 0, col = 3, colSpan = 6, appearance = RemoteCanvasAppearance.NEUMORPHIC, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("ff", "FF", "CMD:MEDIA_FAST_FORWARD", "ff", row = 0, col = 9, colSpan = 3, appearance = RemoteCanvasAppearance.NEUMORPHIC, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("vol", "Volume", NAV_VOL_ROCKER, "vol_rocker", row = 1, col = 0, colSpan = 9, appearance = RemoteCanvasAppearance.NEUMORPHIC, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.STEPPED_BARS),
                RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 1, col = 9, colSpan = 3, appearance = RemoteCanvasAppearance.NEUMORPHIC, shape = RemoteCanvasShape.CIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("dpad", "D-Pad", NAV_DPAD, "dpad", row = 2, col = 0, colSpan = 12, rowSpan = 3, heightDp = 188f, appearance = RemoteCanvasAppearance.NEUMORPHIC, shape = RemoteCanvasShape.SQUIRCLE, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("yt", "YouTube", "APP:${QuickTvAppShortcut.YOUTUBE.packageName}", "play", row = 5, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.NEUMORPHIC, accentColorHex = "#EF4444"),
                RemoteCanvasItem("nf", "Netflix", "APP:${QuickTvAppShortcut.NETFLIX.packageName}", "movie", row = 5, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.NEUMORPHIC, accentColorHex = "#E50914"),
                RemoteCanvasItem("pv", "Prime Video", "APP:${QuickTvAppShortcut.PRIME_VIDEO.packageName}", "movie", row = 6, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.NEUMORPHIC, accentColorHex = "#00A8E1"),
                RemoteCanvasItem("hs", hotstarLabel, "APP:$hotstarPkg", "app", row = 6, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.NEUMORPHIC, accentColorHex = "#2563EB"),
            )

            RemoteScreenModel.TRACKPAD_PRO -> listOf(
                RemoteCanvasItem("pad", "Trackpad", NAV_TRACKPAD, "dpad", row = 0, col = 0, colSpan = 12, rowSpan = 4, heightDp = 216f, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.SQUIRCLE, cornerRadiusDp = 24f, labelMode = RemoteCanvasLabelMode.ICON_ONLY),
                RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 4, col = 0, colSpan = 4, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 4, col = 4, colSpan = 4, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("kb", "Keyboard", NAV_KEYBOARD, "keyboard", row = 4, col = 8, colSpan = 4, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("vol", "Volume", NAV_VOL_ROCKER, "vol_rocker", row = 5, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL, volumeStyle = VolumeControlStyle.SLIDER),
                RemoteCanvasItem("touch", "Air Mouse", NAV_TOUCHPAD, "mouse", row = 5, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL, shape = RemoteCanvasShape.PILL),
                RemoteCanvasItem("apps", "TV Apps", NAV_APPS, "apps", row = 6, col = 0, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL),
                RemoteCanvasItem("settings", "TV Settings", "APP:com.android.tv.settings", "settings", row = 6, col = 6, colSpan = 6, appearance = RemoteCanvasAppearance.BRUSHED_METAL),
            )
        }
        return resolveNonOverlapping(raw)
    }

    /** Backwards-compatible default helper for Classic TV. */
    fun defaultCanvasItems(
        installedApps: List<TvAppItem> = emptyList(),
        isGlassStyle: Boolean = false,
    ): List<RemoteCanvasItem> = itemsForModel(RemoteScreenModel.CLASSIC_TV, installedApps, isGlassStyle)

    /**
     * When [DPadStyle.QUAD_CORNER] is active, deduplicates bottom-row controls that already live
     * inside visible D-Pad corner slots (by default Back, Home, Mute, Mic) and compacts ONLY dead rows
     * left by removed corner items, preserving custom left/center/right `col` offsets and gaps.
     */
    fun adjustBottomControlsForDPadStyle(
        items: List<RemoteCanvasItem>,
        dPadStyle: DPadStyle,
        cornerButtons: List<QuadCornerButton>,
    ): List<RemoteCanvasItem> {
        if (dPadStyle != DPadStyle.QUAD_CORNER) return resolveNonOverlapping(items)
        val dpad = items.firstOrNull { !it.isHidden && isDpadOrPad(it) }
            ?: return resolveNonOverlapping(items)
        val dpadBottomRow = dpad.row + dpad.rowSpan
        val activeCornerActions = cornerButtons.filter { it.isVisible }.map { it.action }.toSet()

        val removedFromBottom = items.filter { !it.isHidden && it.row >= dpadBottomRow && it.action in activeCornerActions }
        if (removedFromBottom.isEmpty()) return resolveNonOverlapping(items)

        val aboveOrDpad = items.filter { it.isHidden || it.row < dpadBottomRow }
        val remainingBottom = items
            .filter { !it.isHidden && it.row >= dpadBottomRow && it.action !in activeCornerActions }
            .sortedWith(compareBy<RemoteCanvasItem> { it.row }.thenBy { it.col })

        val removedRows = removedFromBottom.map { it.row }.toSet()
        val remainingRows = remainingBottom.map { it.row }.toSet()
        val deadCornerRows = removedRows - remainingRows

        fun shiftedRowFor(rawRow: Int): Int =
            rawRow - deadCornerRows.count { it < rawRow }

        val compactedBottom = if (remainingBottom.size == 2) {
            val play = remainingBottom.firstOrNull { it.action == "CMD:PLAY_PAUSE" }
            val vol = remainingBottom.firstOrNull { it.action == NAV_VOL_ROCKER }
            if (play != null && vol != null && play.col == 3 && play.colSpan == 3 && vol.col == 6 && vol.colSpan == 6) {
                val targetRow = shiftedRowFor(play.row).coerceAtLeast(dpadBottomRow)
                listOf(
                    play.copy(row = targetRow, col = 0, colSpan = 6),
                    vol.copy(row = targetRow, col = 6, colSpan = 6),
                )
            } else {
                remainingBottom.map { it.copy(row = shiftedRowFor(it.row).coerceAtLeast(dpadBottomRow)) }
            }
        } else {
            remainingBottom.map { it.copy(row = shiftedRowFor(it.row).coerceAtLeast(dpadBottomRow)) }
        }
        return resolveNonOverlapping(aboveOrDpad + compactedBottom)
    }

    private fun barShapeToCanvasShape(barShape: BarShapeOption): RemoteCanvasShape = when (barShape) {
        BarShapeOption.PILL -> RemoteCanvasShape.PILL
        BarShapeOption.ROUNDED -> RemoteCanvasShape.ROUNDED_SQUARE
        BarShapeOption.SQUARE -> RemoteCanvasShape.SQUARE
    }

    private fun safeInsertionRowOutsideMultiRow(
        items: List<RemoteCanvasItem>,
        desiredRow: Int,
    ): Int {
        val maxR = maxRowCount(items)
        val clamped = desiredRow.coerceIn(0, maxR)
        val blocker = items.firstOrNull { !it.isHidden && it.rowSpan > 1 && clamped > it.row && clamped < it.row + it.rowSpan }
        return if (blocker != null) {
            val distTop = clamped - blocker.row
            val distBot = (blocker.row + blocker.rowSpan) - clamped
            if (distTop <= distBot) blocker.row else (blocker.row + blocker.rowSpan).coerceAtMost(maxR)
        } else {
            clamped
        }
    }

    private fun insertRowBandForSplitBar(
        items: List<RemoteCanvasItem>,
        insertRow: Int,
        newRowItems: List<RemoteCanvasItem>,
    ): List<RemoteCanvasItem> {
        val safeRow = insertRow.coerceAtLeast(0)
        val shifted = items.map { item ->
            if (!item.isHidden && item.row >= safeRow) {
                item.copy(row = item.row + 1)
            } else {
                item
            }
        }
        val placed = newRowItems.map { clampItem(it.copy(row = safeRow)) }
        return compactEmptyRowsBeforeDpad(resolveNonOverlapping(shifted + placed))
    }

    /**
     * Converts the BT / Wi-Fi / Status bar into individual movable & resizable 12-subcolumn grid buttons.
     * Idempotent: strips any existing split transport items first and guarantees zero overlap.
     */
    fun splitTransportBarItems(
        items: List<RemoteCanvasItem>,
        config: TransportBarConfig,
        isGlassStyle: Boolean = false,
    ): List<RemoteCanvasItem> {
        val base = items.filterNot { isSplitTransportAction(it.action) }
        val shape = barShapeToCanvasShape(config.shape)
        val transportBtnShape = if (config.displayStyle == ModeTabDisplayStyle.ICON_ONLY && config.shape == BarShapeOption.PILL) {
            RemoteCanvasShape.CIRCLE
        } else {
            shape
        }
        val transportLabelMode = when (config.displayStyle) {
            ModeTabDisplayStyle.ICON_ONLY -> RemoteCanvasLabelMode.ICON_ONLY
            ModeTabDisplayStyle.TEXT_ONLY -> RemoteCanvasLabelMode.TEXT_ONLY
            ModeTabDisplayStyle.ICON_AND_TEXT -> RemoteCanvasLabelMode.ICON_AND_TEXT
        }
        val height = config.size.heightDp.toFloat().coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP)
        val appearance = if (isGlassStyle && config.appearance == RemoteCanvasAppearance.SOLID) {
            RemoteCanvasAppearance.LIQUID_GLASS
        } else {
            config.appearance
        }
        val cornerRadius = config.shape.cornerDp.toFloat().coerceIn(MIN_CORNER_DP, MAX_CORNER_DP)
        val insertRow = when (config.placement) {
            BarPlacement.TOP -> 0
            BarPlacement.MIDDLE -> safeInsertionRowOutsideMultiRow(base, config.middleRowIndex)
            BarPlacement.BOTTOM -> maxRowCount(base)
        }

        val barButtons = if (config.showLatencyBadge) {
            listOf(
                RemoteCanvasItem(
                    id = "split_bar_bt",
                    label = "BT",
                    action = BAR_TRANSPORT_BT,
                    iconKey = "bluetooth",
                    row = insertRow,
                    col = 0,
                    colSpan = 4,
                    heightDp = height,
                    shape = transportBtnShape,
                    appearance = appearance,
                    labelMode = transportLabelMode,
                    cornerRadiusDp = cornerRadius,
                    isBuiltIn = true,
                ),
                RemoteCanvasItem(
                    id = "split_bar_wifi",
                    label = "Wi-Fi",
                    action = BAR_TRANSPORT_WIFI,
                    iconKey = "wifi",
                    row = insertRow,
                    col = 4,
                    colSpan = 4,
                    heightDp = height,
                    shape = transportBtnShape,
                    appearance = appearance,
                    labelMode = transportLabelMode,
                    cornerRadiusDp = cornerRadius,
                    isBuiltIn = true,
                ),
                RemoteCanvasItem(
                    id = "split_bar_status",
                    label = "Status",
                    action = BAR_TRANSPORT_STATUS,
                    iconKey = "status",
                    row = insertRow,
                    col = 8,
                    colSpan = 4,
                    heightDp = height,
                    shape = shape,
                    appearance = appearance,
                    cornerRadiusDp = cornerRadius,
                    isBuiltIn = true,
                ),
            )
        } else {
            listOf(
                RemoteCanvasItem(
                    id = "split_bar_bt",
                    label = "BT",
                    action = BAR_TRANSPORT_BT,
                    iconKey = "bluetooth",
                    row = insertRow,
                    col = 0,
                    colSpan = 6,
                    heightDp = height,
                    shape = transportBtnShape,
                    appearance = appearance,
                    labelMode = transportLabelMode,
                    cornerRadiusDp = cornerRadius,
                    isBuiltIn = true,
                ),
                RemoteCanvasItem(
                    id = "split_bar_wifi",
                    label = "Wi-Fi",
                    action = BAR_TRANSPORT_WIFI,
                    iconKey = "wifi",
                    row = insertRow,
                    col = 6,
                    colSpan = 6,
                    heightDp = height,
                    shape = transportBtnShape,
                    appearance = appearance,
                    labelMode = transportLabelMode,
                    cornerRadiusDp = cornerRadius,
                    isBuiltIn = true,
                ),
            )
        }

        return insertRowBandForSplitBar(base, insertRow, barButtons)
    }

    /** Removes split BT / Wi-Fi / Status grid buttons and compacts empty rows cleanly. */
    fun regroupTransportBarItems(items: List<RemoteCanvasItem>): List<RemoteCanvasItem> {
        val remaining = items.filterNot { isSplitTransportAction(it.action) }
        return compactEmptyRowsBeforeDpad(resolveNonOverlapping(remaining))
    }

    /**
     * Converts the Remote | Keys | Touch (+ optional Media | 123) bar into individual grid buttons.
     * Distributes 12 subcolumns evenly across active tabs with zero overlap.
     */
    fun splitModeBarItems(
        items: List<RemoteCanvasItem>,
        config: ModeTabBarConfig,
        showMediaTab: Boolean = false,
        showNumpadTab: Boolean = false,
        isGlassStyle: Boolean = false,
    ): List<RemoteCanvasItem> {
        val base = items.filterNot { isSplitModeAction(it.action) }
        val safeConfig = config.clamped()
        data class TabSpec(val id: String, val label: String, val action: String, val iconKey: String)

        val tabs = buildList {
            if (safeConfig.showRemoteTab) add(TabSpec("split_mode_remote", "Remote", BAR_MODE_REMOTE, "remote"))
            if (safeConfig.showKeysTab) add(TabSpec("split_mode_keys", "Keys", BAR_MODE_KEYS, "keyboard"))
            if (safeConfig.showTouchTab) add(TabSpec("split_mode_touch", "Touch", BAR_MODE_TOUCH, "touch"))
            if (showMediaTab) add(TabSpec("split_mode_media", "Media", BAR_MODE_MEDIA, "media"))
            if (showNumpadTab) add(TabSpec("split_mode_numpad", "123", BAR_MODE_NUMPAD, "numpad"))
        }.ifEmpty {
            listOf(TabSpec("split_mode_remote", "Remote", BAR_MODE_REMOTE, "remote"))
        }

        val count = tabs.size.coerceAtLeast(1)
        val baseSpan = GRID_COLUMNS / count
        val remainder = GRID_COLUMNS % count
        val shape = barShapeToCanvasShape(safeConfig.shape)
        val height = safeConfig.size.heightDp.toFloat().coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP)
        val labelMode = when (safeConfig.displayStyle) {
            ModeTabDisplayStyle.ICON_AND_TEXT -> RemoteCanvasLabelMode.ICON_AND_TEXT
            ModeTabDisplayStyle.ICON_ONLY -> RemoteCanvasLabelMode.ICON_ONLY
            ModeTabDisplayStyle.TEXT_ONLY -> RemoteCanvasLabelMode.TEXT_ONLY
        }
        val appearance = if (isGlassStyle && safeConfig.appearance == RemoteCanvasAppearance.SOLID) {
            RemoteCanvasAppearance.LIQUID_GLASS
        } else {
            safeConfig.appearance
        }
        val cornerRadius = safeConfig.shape.cornerDp.toFloat().coerceIn(MIN_CORNER_DP, MAX_CORNER_DP)

        val hasSplitTransportTop = base.any { !it.isHidden && isSplitTransportAction(it.action) && it.row == 0 }
        val insertRow = when (safeConfig.placement) {
            BarPlacement.TOP -> if (hasSplitTransportTop) 1 else 0
            BarPlacement.MIDDLE -> safeInsertionRowOutsideMultiRow(base, safeConfig.middleRowIndex)
            BarPlacement.BOTTOM -> maxRowCount(base)
        }

        var cursorCol = 0
        val barButtons = tabs.mapIndexed { idx, spec ->
            val span = (baseSpan + if (idx < remainder) 1 else 0).coerceAtLeast(MIN_COL_SPAN)
            val col = cursorCol.coerceIn(0, GRID_COLUMNS - span)
            cursorCol += span
            RemoteCanvasItem(
                id = spec.id,
                label = spec.label,
                action = spec.action,
                iconKey = spec.iconKey,
                row = insertRow,
                col = col,
                colSpan = span,
                heightDp = height,
                shape = shape,
                appearance = appearance,
                labelMode = labelMode,
                cornerRadiusDp = cornerRadius,
                isBuiltIn = true,
            )
        }

        return insertRowBandForSplitBar(base, insertRow, barButtons)
    }

    /** Removes split Mode bar grid buttons and compacts empty rows cleanly. */
    fun regroupModeBarItems(items: List<RemoteCanvasItem>): List<RemoteCanvasItem> {
        val remaining = items.filterNot { isSplitModeAction(it.action) }
        return compactEmptyRowsBeforeDpad(resolveNonOverlapping(remaining))
    }

    /**
     * Seeds missing `(freeXdp, freeYdp, freeWidthDp, freeHeightDp)` directly from each item's
     * current Grid slot so switching `Grid -> Free` produces zero visual jump.
     * Existing Free coordinates are preserved verbatim.
     */
    fun seedFreePositionsFromGrid(
        items: List<RemoteCanvasItem>,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        gapDp: Float = GRID_GAP_DP,
        buttonSizeScale: Float = 1.0f,
        dpadScale: Float = 1.0f,
        rowOffsetsDpOverride: List<Float>? = null,
        rowHeightsDpOverride: List<Float>? = null,
        forceReseed: Boolean = false,
    ): List<RemoteCanvasItem> {
        val safeWidth = canvasWidthDp.coerceAtLeast(180f)
        val safeGap = gapDp.coerceAtLeast(0f)
        val rowHeights = rowHeightsDpOverride?.takeIf { it.isNotEmpty() }
            ?: computeRowHeightsDp(items, safeGap, buttonSizeScale, dpadScale)
        val totalRows = rowHeights.size.coerceAtLeast(1)
        val rowOffsets = if (rowOffsetsDpOverride != null && rowOffsetsDpOverride.size >= totalRows) {
            rowOffsetsDpOverride
        } else {
            buildList(totalRows) {
                var acc = 0f
                for (r in 0 until totalRows) {
                    add(acc)
                    acc += rowHeights[r] + safeGap
                }
            }
        }
        val subColUnitDp = ((safeWidth + safeGap) / GRID_COLUMNS.toFloat()).coerceAtLeast(1f)
        return items.map { item ->
            val hasFree = item.freeXdp != null && item.freeYdp != null &&
                item.freeWidthDp != null && item.freeHeightDp != null
            if (hasFree && !forceReseed) {
                item
            } else {
                val startRow = item.row.coerceIn(0, totalRows - 1)
                val endRow = (item.row + item.rowSpan - 1).coerceIn(startRow, totalRows - 1)
                val slotX = item.col * subColUnitDp
                val slotW = (item.colSpan * subColUnitDp - safeGap).coerceAtLeast(
                    if (isDpadOrPad(item)) FREE_MIN_DPAD_SIZE_DP else FREE_MIN_BUTTON_WIDTH_DP,
                )
                val slotY = rowOffsets.getOrElse(startRow) { 0f }
                val slotH = ((rowOffsets.getOrElse(endRow) { slotY } + rowHeights.getOrElse(endRow) { BASE_ROW_DP }) - slotY)
                    .coerceAtLeast(MIN_BUTTON_HEIGHT_DP)
                val desiredH = if (isDpadOrPad(item)) {
                    (item.heightDp * item.overallScale * dpadScale.coerceIn(0.80f, 1.20f))
                        .coerceIn(MIN_DPAD_HEIGHT_DP * 0.80f, MAX_DPAD_HEIGHT_DP * 1.20f)
                } else {
                    (item.heightDp * item.overallScale * buttonSizeScale.coerceIn(0.80f, 1.30f))
                        .coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP * 1.30f)
                }
                val isSquare = isSquareLocked(item)
                val minW = when {
                    isDpadOrPad(item) -> FREE_MIN_DPAD_SIZE_DP
                    item.action == NAV_TOUCHPAD -> FREE_MIN_TOUCHPAD_WIDTH_DP
                    else -> FREE_MIN_BUTTON_WIDTH_DP
                }
                val minH = when {
                    isDpadOrPad(item) -> FREE_MIN_DPAD_SIZE_DP
                    item.action == NAV_TOUCHPAD -> FREE_MIN_TOUCHPAD_HEIGHT_DP
                    else -> MIN_BUTTON_HEIGHT_DP
                }
                val squareSide = minOf(slotW, desiredH)
                val renderW = (if (isSquare) squareSide else slotW)
                    .coerceIn(minW, safeWidth)
                val renderH = if (isSquare) {
                    renderW
                } else {
                    desiredH.coerceIn(minH, FREE_MAX_DPAD_SIZE_DP)
                }
                val centeredX = (slotX + (slotW - renderW) / 2f)
                    .coerceIn(0f, (safeWidth - renderW).coerceAtLeast(0f))
                val safeSlotH = maxOf(slotH, renderH)
                val centeredY = (slotY + (safeSlotH - renderH) / 2f)
                    .coerceIn(0f, (FREE_CANVAS_MAX_HEIGHT_DP - renderH).coerceAtLeast(0f))
                item.copy(
                    freeXdp = centeredX,
                    freeYdp = centeredY,
                    freeWidthDp = renderW,
                    freeHeightDp = renderH,
                )
            }
        }
    }

    /**
     * Moves ONLY [itemId] to exact `(newXdp, newYdp)` clamped inside the Free Canvas bounds.
     * Never bounces, never snaps, and NEVER mutates any other item.
     */
    fun moveFreeItem(
        items: List<RemoteCanvasItem>,
        itemId: String,
        newXdp: Float,
        newYdp: Float,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        maxCanvasHeightDp: Float = FREE_CANVAS_MAX_HEIGHT_DP,
    ): List<RemoteCanvasItem> {
        val safeCanvasW = canvasWidthDp.coerceAtLeast(FREE_MIN_BUTTON_WIDTH_DP)
        val safeCanvasH = maxCanvasHeightDp.coerceAtLeast(FREE_CANVAS_MIN_HEIGHT_DP)
        return items.map { item ->
            if (item.id != itemId) item
            else {
                val itemW = (item.freeWidthDp ?: safeCanvasW * 0.25f).coerceIn(FREE_MIN_BUTTON_WIDTH_DP, safeCanvasW)
                val itemH = (item.freeHeightDp ?: item.heightDp).coerceIn(MIN_BUTTON_HEIGHT_DP, safeCanvasH)
                val clampedX = newXdp.coerceIn(0f, (safeCanvasW - itemW).coerceAtLeast(0f))
                val clampedY = newYdp.coerceIn(0f, (safeCanvasH - itemH).coerceAtLeast(0f))
                item.copy(
                    freeXdp = clampedX,
                    freeYdp = clampedY,
                    freeWidthDp = itemW,
                    freeHeightDp = itemH,
                )
            }
        }
    }

    /**
     * Resizes ONLY [itemId] to exact `(newWidthDp, newHeightDp)` clamped inside Free Canvas bounds.
     * Never mutates any neighboring control.
     */
    fun resizeFreeItem(
        items: List<RemoteCanvasItem>,
        itemId: String,
        newWidthDp: Float? = null,
        newHeightDp: Float? = null,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        maxCanvasHeightDp: Float = FREE_CANVAS_MAX_HEIGHT_DP,
    ): List<RemoteCanvasItem> {
        val safeCanvasW = canvasWidthDp.coerceAtLeast(FREE_MIN_BUTTON_WIDTH_DP)
        val safeCanvasH = maxCanvasHeightDp.coerceAtLeast(FREE_CANVAS_MIN_HEIGHT_DP)
        return items.map { item ->
            if (item.id != itemId) item
            else {
                val dpadLike = isDpadOrPad(item)
                val squareLocked = isSquareLocked(item)
                val touchpadLike = item.action == NAV_TOUCHPAD
                val curX = (item.freeXdp ?: 0f).coerceIn(0f, safeCanvasW)
                val curY = (item.freeYdp ?: 0f).coerceIn(0f, safeCanvasH)
                val minW = when {
                    dpadLike -> FREE_MIN_DPAD_SIZE_DP
                    touchpadLike -> FREE_MIN_TOUCHPAD_WIDTH_DP
                    else -> FREE_MIN_BUTTON_WIDTH_DP
                }
                val maxW = if (dpadLike || touchpadLike) {
                    (safeCanvasW - curX).coerceAtLeast(minW).coerceAtMost(safeCanvasW)
                } else {
                    minOf(safeCanvasW - curX, FREE_MAX_BUTTON_WIDTH_DP)
                        .coerceAtLeast(minW)
                        .coerceAtMost(safeCanvasW)
                }
                val minH = when {
                    dpadLike -> FREE_MIN_DPAD_SIZE_DP
                    touchpadLike -> FREE_MIN_TOUCHPAD_HEIGHT_DP
                    else -> FREE_MIN_BUTTON_HEIGHT_DP
                }
                val maxH = when {
                    dpadLike -> FREE_MAX_DPAD_SIZE_DP
                    touchpadLike -> 300f
                    else -> FREE_MAX_BUTTON_HEIGHT_DP
                }
                val targetW: Float
                val targetH: Float
                if (squareLocked) {
                    val maxSide = minOf(maxW, maxH)
                    val minSide = maxOf(minW, minH).coerceAtMost(maxSide)
                    val requestedSide = when {
                        newWidthDp != null && newHeightDp != null -> maxOf(newWidthDp, newHeightDp)
                        newWidthDp != null -> newWidthDp
                        newHeightDp != null -> newHeightDp
                        else -> minOf(item.freeWidthDp ?: minSide, item.freeHeightDp ?: minSide)
                    }
                    val lockedSide = requestedSide.coerceIn(minSide, maxSide)
                    targetW = lockedSide
                    targetH = lockedSide
                } else {
                    targetW = (newWidthDp ?: item.freeWidthDp ?: minW).coerceIn(minW, maxW)
                    targetH = (newHeightDp ?: item.freeHeightDp ?: item.heightDp).coerceIn(minH, maxH)
                }
                item.copy(
                    freeXdp = curX.coerceIn(0f, (safeCanvasW - targetW).coerceAtLeast(0f)),
                    freeYdp = curY.coerceIn(0f, (safeCanvasH - targetH).coerceAtLeast(0f)),
                    freeWidthDp = targetW,
                    freeHeightDp = targetH,
                )
            }
        }
    }

    /** Aligns ONLY [itemId] horizontally within `canvasWidthDp` (`Center = (canvasWidthDp - widthDp) / 2`). */
    fun alignFreeItem(
        items: List<RemoteCanvasItem>,
        itemId: String,
        alignment: RemoteGridHorizontalAlign,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
    ): List<RemoteCanvasItem> {
        val safeCanvasW = canvasWidthDp.coerceAtLeast(FREE_MIN_BUTTON_WIDTH_DP)
        return items.map { item ->
            if (item.id != itemId) item
            else {
                val itemW = (item.freeWidthDp ?: safeCanvasW * 0.25f).coerceIn(FREE_MIN_BUTTON_WIDTH_DP, safeCanvasW)
                val nextX = when (alignment) {
                    RemoteGridHorizontalAlign.LEFT -> 0f
                    RemoteGridHorizontalAlign.CENTER -> ((safeCanvasW - itemW) / 2f).coerceAtLeast(0f)
                    RemoteGridHorizontalAlign.RIGHT -> (safeCanvasW - itemW).coerceAtLeast(0f)
                }
                item.copy(freeXdp = nextX, freeWidthDp = itemW)
            }
        }
    }

    /** Nudges ONLY [itemId] by `(dxDp, dyDp)` clamped inside Free Canvas bounds. */
    fun nudgeFreeItem(
        items: List<RemoteCanvasItem>,
        itemId: String,
        dxDp: Float,
        dyDp: Float,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        maxCanvasHeightDp: Float = FREE_CANVAS_MAX_HEIGHT_DP,
    ): List<RemoteCanvasItem> {
        val cur = items.firstOrNull { it.id == itemId } ?: return items
        return moveFreeItem(
            items = items,
            itemId = itemId,
            newXdp = (cur.freeXdp ?: 0f) + dxDp,
            newYdp = (cur.freeYdp ?: 0f) + dyDp,
            canvasWidthDp = canvasWidthDp,
            maxCanvasHeightDp = maxCanvasHeightDp,
        )
    }

    /**
     * Fixed minimum scrollable height (`760.dp`, growing dynamically if items go lower).
     * Never depends on Customize panel open/closed state or viewport height!
     */
    fun computeFreeCanvasHeightDp(
        items: List<RemoteCanvasItem>,
        minHeightDp: Float = FREE_CANVAS_MIN_HEIGHT_DP,
        extraBottomPadDp: Float = 120f,
    ): Float {
        val maxBottom = items
            .filterNot { it.isHidden }
            .maxOfOrNull { (it.freeYdp ?: 0f) + (it.freeHeightDp ?: it.heightDp) }
            ?: 0f
        return maxOf(minHeightDp, maxBottom + extraBottomPadDp).coerceAtMost(FREE_CANVAS_MAX_HEIGHT_DP)
    }

    /**
     * Evaluates magnetic alignment snap guides within [thresholdDp] (default `6.dp`) while dragging in
     * Free Canvas mode against canvas centerline plus left/center/right and top/center/bottom edges
     * of other visible items. Never modifies any neighbor.
     */
    fun snapFreePositionWithGuides(
        items: List<RemoteCanvasItem>,
        movingId: String,
        rawXdp: Float,
        rawYdp: Float,
        widthDp: Float,
        heightDp: Float,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        thresholdDp: Float = FREE_SNAP_THRESHOLD_DP,
        autoMatchSize: Boolean = true,
    ): FreeSnapResult {
        val maxX = (canvasWidthDp - widthDp).coerceAtLeast(0f)
        val clampedX = rawXdp.coerceIn(0f, maxX)
        val clampedY = rawYdp.coerceAtLeast(0f)
        val canvasCx = canvasWidthDp / 2f

        val movingXOffsets = listOf(0f, widthDp / 2f, widthDp) // left, center, right
        val movingYOffsets = listOf(0f, heightDp / 2f, heightDp) // top, center, bottom

        var bestVGuide: Float? = null
        var bestVDist = thresholdDp
        var snappedX = clampedX

        // Canvas vertical centerline snaps moving item's horizontal center
        val centerDist = kotlin.math.abs((clampedX + widthDp / 2f) - canvasCx)
        if (centerDist <= bestVDist) {
            val candX = (canvasCx - widthDp / 2f).coerceIn(0f, maxX)
            bestVDist = centerDist
            bestVGuide = canvasCx
            snappedX = candX
        }

        var bestHGuide: Float? = null
        var bestHDist = thresholdDp
        var snappedY = clampedY

        items.forEach { other ->
            if (other.isHidden || other.id == movingId) return@forEach
            val ox = other.freeXdp ?: return@forEach
            val oy = other.freeYdp ?: return@forEach
            val ow = other.freeWidthDp ?: return@forEach
            val oh = other.freeHeightDp ?: return@forEach

            listOf(ox, ox + ow / 2f, ox + ow).forEach { targetX ->
                movingXOffsets.forEach { offset ->
                    val d = kotlin.math.abs((clampedX + offset) - targetX)
                    if (d <= bestVDist) {
                        val candX = targetX - offset
                        if (candX in 0f..maxX) {
                            bestVDist = d
                            bestVGuide = targetX
                            snappedX = candX
                        }
                    }
                }
            }
            listOf(oy, oy + oh / 2f, oy + oh).forEach { targetY ->
                movingYOffsets.forEach { offset ->
                    val d = kotlin.math.abs((clampedY + offset) - targetY)
                    if (d <= bestHDist) {
                        val candY = targetY - offset
                        if (candY >= 0f) {
                            bestHDist = d
                            bestHGuide = targetY
                            snappedY = candY
                        }
                    }
                }
            }
        }

        val movingItem = items.firstOrNull { it.id == movingId }
        var matchedNeighborId: String? = null
        var sizeMatchLabel: String? = null
        if (autoMatchSize && movingItem != null && isEligibleForSizeMatch(movingItem)) {
            val neighbor = findNearestRowNeighborFree(
                items = items,
                targetId = movingId,
                xDp = snappedX,
                yDp = snappedY,
                widthDp = widthDp,
                heightDp = heightDp,
                rowToleranceDp = 24f,
                maxHorizontalGapDp = 64f,
            )
            val nwRaw = neighbor?.freeWidthDp
            if (neighbor != null && nwRaw != null) {
                val nw = nwRaw.coerceIn(FREE_MIN_BUTTON_WIDTH_DP, FREE_MAX_BUTTON_WIDTH_DP)
                val nh = (neighbor.freeHeightDp ?: neighbor.heightDp).coerceIn(FREE_MIN_BUTTON_HEIGHT_DP, FREE_MAX_BUTTON_HEIGHT_DP)
                val wDiffRatio = kotlin.math.abs(widthDp - nw) / maxOf(widthDp, nw).coerceAtLeast(1f)
                val matchW = wDiffRatio <= NEIGHBOR_MATCH_CLOSE_RATIO
                matchedNeighborId = neighbor.id
                sizeMatchLabel = if (matchW) {
                    "Match ${nw.roundToInt()}×${nh.roundToInt()}dp · ${neighbor.shape.label}"
                } else {
                    "Match ${nh.roundToInt()}dp H"
                }
            }
        }

        return FreeSnapResult(
            snappedXdp = snappedX,
            snappedYdp = snappedY,
            guides = FreeAlignGuides(
                verticalGuideXdp = bestVGuide,
                horizontalGuideYdp = bestHGuide,
                matchedNeighborId = matchedNeighborId,
                sizeMatchLabel = sizeMatchLabel,
            ),
        )
    }

    /** Finds optional alignment hairlines when dragging in Free Canvas mode. */
    fun findFreeAlignGuides(
        items: List<RemoteCanvasItem>,
        movingId: String,
        xDp: Float,
        yDp: Float,
        widthDp: Float,
        heightDp: Float,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        thresholdDp: Float = FREE_SNAP_THRESHOLD_DP,
    ): FreeAlignGuides = snapFreePositionWithGuides(
        items = items,
        movingId = movingId,
        rawXdp = xDp,
        rawYdp = yDp,
        widthDp = widthDp,
        heightDp = heightDp,
        canvasWidthDp = canvasWidthDp,
        thresholdDp = thresholdDp,
    ).guides

    /**
     * Finds the closest visible eligible neighbor on roughly the same horizontal band in Free Canvas mode.
     * Excludes large special widgets (D-Pad, Trackpad, Joystick, Gear Dial).
     */
    fun findNearestRowNeighborFree(
        items: List<RemoteCanvasItem>,
        targetId: String,
        xDp: Float,
        yDp: Float,
        widthDp: Float,
        heightDp: Float,
        rowToleranceDp: Float = 28f,
        maxHorizontalGapDp: Float = 72f,
    ): RemoteCanvasItem? {
        val targetCy = yDp + heightDp / 2f
        val targetLeft = xDp
        val targetRight = xDp + widthDp
        var best: RemoteCanvasItem? = null
        var bestGap = Float.MAX_VALUE
        items.forEach { other ->
            if (other.isHidden || other.id == targetId || !isEligibleForSizeMatch(other)) return@forEach
            val ox = other.freeXdp ?: return@forEach
            val oy = other.freeYdp ?: return@forEach
            val ow = other.freeWidthDp ?: return@forEach
            val oh = other.freeHeightDp ?: other.heightDp
            val otherCy = oy + oh / 2f
            if (kotlin.math.abs(targetCy - otherCy) > rowToleranceDp) return@forEach
            val hGap = when {
                targetRight < ox -> ox - targetRight
                ox + ow < targetLeft -> targetLeft - (ox + ow)
                else -> 0f
            }
            if (hGap <= maxHorizontalGapDp && hGap < bestGap) {
                bestGap = hGap
                best = other
            }
        }
        return best
    }

    /**
     * Finds the closest visible eligible neighbor on the same row in Grid mode.
     * Excludes large special widgets (D-Pad, Trackpad, Joystick, Gear Dial).
     */
    fun findNearestRowNeighborGrid(
        items: List<RemoteCanvasItem>,
        targetId: String,
    ): RemoteCanvasItem? {
        val target = items.firstOrNull { it.id == targetId && !it.isHidden } ?: return null
        if (!isEligibleForSizeMatch(target)) return null
        val targetStart = target.col
        val targetEnd = target.col + target.colSpan
        return items
            .filter { other ->
                !other.isHidden &&
                    other.id != targetId &&
                    isEligibleForSizeMatch(other) &&
                    other.row == target.row
            }
            .minByOrNull { other ->
                val oStart = other.col
                val oEnd = other.col + other.colSpan
                when {
                    targetEnd <= oStart -> oStart - targetEnd
                    oEnd <= targetStart -> targetStart - oEnd
                    else -> 0
                }
            }
    }

    /**
     * Softly matches [targetId]'s height (and optionally width & shape when within [closeRatio])
     * to [neighborId] without mutating any neighbor. Large special widgets are always excluded.
     */
    fun applyNeighborSizeAndShapeMatch(
        items: List<RemoteCanvasItem>,
        targetId: String,
        neighborId: String,
        isFreeCanvas: Boolean,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
        closeRatio: Float = NEIGHBOR_MATCH_CLOSE_RATIO,
    ): List<RemoteCanvasItem> {
        val target = items.firstOrNull { it.id == targetId } ?: return items
        val neighbor = items.firstOrNull { it.id == neighborId } ?: return items
        if (!isEligibleForSizeMatch(target) || !isEligibleForSizeMatch(neighbor)) return items

        return if (isFreeCanvas) {
            val curW = (target.freeWidthDp ?: FREE_MIN_BUTTON_WIDTH_DP).coerceIn(FREE_MIN_BUTTON_WIDTH_DP, FREE_MAX_BUTTON_WIDTH_DP)
            val nw = (neighbor.freeWidthDp ?: curW).coerceIn(FREE_MIN_BUTTON_WIDTH_DP, FREE_MAX_BUTTON_WIDTH_DP)
            val nh = (neighbor.freeHeightDp ?: neighbor.heightDp).coerceIn(FREE_MIN_BUTTON_HEIGHT_DP, FREE_MAX_BUTTON_HEIGHT_DP)
            val wDiffRatio = kotlin.math.abs(curW - nw) / maxOf(curW, nw).coerceAtLeast(1f)
            val matchWidthAndShape = wDiffRatio <= closeRatio
            val nextW = if (matchWidthAndShape) nw else curW
            val resized = resizeFreeItem(
                items = items,
                itemId = targetId,
                newWidthDp = nextW,
                newHeightDp = nh,
                canvasWidthDp = canvasWidthDp,
            )
            if (matchWidthAndShape) {
                resized.map { item ->
                    if (item.id == targetId) {
                        item.copy(
                            shape = neighbor.shape,
                            cornerRadiusDp = neighbor.cornerRadiusDp,
                            heightDp = nh.coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP),
                        )
                    } else item
                }
            } else {
                resized.map { item ->
                    if (item.id == targetId) item.copy(heightDp = nh.coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP)) else item
                }
            }
        } else {
            val wDiffRatio = kotlin.math.abs(target.colSpan - neighbor.colSpan).toFloat() /
                maxOf(target.colSpan, neighbor.colSpan).coerceAtLeast(1).toFloat()
            val matchShape = wDiffRatio <= closeRatio
            items.map { item ->
                if (item.id == targetId) {
                    // Lock regular buttons in Grid mode strictly to BASE_ROW_DP (52.dp) and rowSpan 1.
                    clampItem(
                        item.copy(
                            heightDp = BASE_ROW_DP,
                            rowSpan = 1,
                            overallScale = 1.0f,
                            shape = if (matchShape) neighbor.shape else item.shape,
                            cornerRadiusDp = if (matchShape) neighbor.cornerRadiusDp else item.cornerRadiusDp,
                        ),
                    )
                } else {
                    item
                }
            }
        }
    }

    /**
     * One-tap exact copy of [neighborId]'s width, height, and shape onto [targetId].
     * Large special widgets (D-Pad, Trackpad, Joystick, Gear Dial) are always excluded.
     */
    fun copyNeighborSizeAndShape(
        items: List<RemoteCanvasItem>,
        targetId: String,
        neighborId: String,
        isFreeCanvas: Boolean,
        canvasWidthDp: Float = FREE_DEFAULT_CANVAS_WIDTH_DP,
    ): List<RemoteCanvasItem> {
        val target = items.firstOrNull { it.id == targetId } ?: return items
        val neighbor = items.firstOrNull { it.id == neighborId } ?: return items
        if (!isEligibleForSizeMatch(target) || !isEligibleForSizeMatch(neighbor)) return items

        return if (isFreeCanvas) {
            val nw = (neighbor.freeWidthDp ?: target.freeWidthDp ?: FREE_MIN_BUTTON_WIDTH_DP)
                .coerceIn(FREE_MIN_BUTTON_WIDTH_DP, FREE_MAX_BUTTON_WIDTH_DP)
            val nh = (neighbor.freeHeightDp ?: neighbor.heightDp)
                .coerceIn(FREE_MIN_BUTTON_HEIGHT_DP, FREE_MAX_BUTTON_HEIGHT_DP)
            val resized = resizeFreeItem(
                items = items,
                itemId = targetId,
                newWidthDp = nw,
                newHeightDp = nh,
                canvasWidthDp = canvasWidthDp,
            )
            resized.map { item ->
                if (item.id == targetId) {
                    clampItem(
                        item.copy(
                            shape = neighbor.shape,
                            cornerRadiusDp = neighbor.cornerRadiusDp,
                            heightDp = nh.coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP),
                        ),
                    )
                } else item
            }
        } else {
            val targetH = neighbor.heightDp.coerceIn(MIN_BUTTON_HEIGHT_DP, MAX_BUTTON_HEIGHT_DP)
            val resized = resizeItemFromHandle(
                items = items,
                itemId = targetId,
                newColSpan = neighbor.colSpan,
                newHeightDp = targetH,
            )
            resized.map { item ->
                if (item.id == targetId) {
                    clampItem(
                        item.copy(
                            heightDp = targetH,
                            shape = neighbor.shape,
                            cornerRadiusDp = neighbor.cornerRadiusDp,
                        ),
                    )
                } else item
            }
        }
    }

    /** Clears all saved Free Canvas coordinates so items cleanly return to default Grid mode. */
    fun clearFreePositions(items: List<RemoteCanvasItem>): List<RemoteCanvasItem> =
        items.map { it.copy(freeXdp = null, freeYdp = null, freeWidthDp = null, freeHeightDp = null) }
}

/**
 * Schema v3 JSON codec for persisting collision-free 12-subcolumn grid items.
 * Seamlessly upgrades schema v2 (4-col) payloads via `col * 3` & `colSpan * 3`.
 * Legacy v1 bare array / schema < 2 payloads reset cleanly to emptyList().
 */
object RemoteCanvasCodec {
    fun encode(
        items: List<RemoteCanvasItem>,
        canvasMode: CanvasLayoutMode = CanvasLayoutMode.GRID,
    ): String {
        val safeItems = RemoteGridEngine.resolveNonOverlapping(items)
        val arr = JSONArray()
        safeItems.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("action", item.action)
                    put("iconKey", item.iconKey)
                    put("row", item.row)
                    put("col", item.col)
                    put("colSpan", item.colSpan)
                    put("rowSpan", item.rowSpan)
                    put("h", item.heightDp.toDouble())
                    put("wScale", item.widthScale.toDouble())
                    put("oScale", item.overallScale.toDouble())
                    put("orient", item.orientation.name)
                    put("rot", item.rotationDeg)
                    put("shape", item.shape.name)
                    put("appearance", item.appearance.name)
                    put("labelMode", item.labelMode.name)
                    item.iconColorHex?.let { put("iconColor", it) }
                    item.textColorHex?.let { put("textColor", it) }
                    item.accentColorHex?.let { put("accentColor", it) }
                    put("radius", item.cornerRadiusDp.toDouble())
                    put("opacity", item.opacity.toDouble())
                    put("hidden", item.isHidden)
                    put("builtIn", item.isBuiltIn)
                    item.freeXdp?.let { put("fx", it.toDouble()) }
                    item.freeYdp?.let { put("fy", it.toDouble()) }
                    item.freeWidthDp?.let { put("fw", it.toDouble()) }
                    item.freeHeightDp?.let { put("fh", it.toDouble()) }
                    put("volStyle", item.volumeStyle.name)
                    put("joyMode", item.joystickMode.name)
                },
            )
        }
        return JSONObject().apply {
            put("schema", RemoteGridEngine.SCHEMA_VERSION)
            put("canvasMode", canvasMode.name)
            put("items", arr)
        }.toString()
    }

    fun decodeMode(json: String): CanvasLayoutMode {
        if (json.isBlank()) return CanvasLayoutMode.GRID
        return runCatching {
            val trimmed = json.trim()
            if (!trimmed.startsWith("{")) return@runCatching CanvasLayoutMode.GRID
            val root = JSONObject(trimmed)
            CanvasLayoutMode.fromStored(root.optString("canvasMode"))
        }.getOrDefault(CanvasLayoutMode.GRID)
    }

    fun decode(json: String): List<RemoteCanvasItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val trimmed = json.trim()
            if (!trimmed.startsWith("{")) return@runCatching emptyList()
            val root = JSONObject(trimmed)
            val schema = root.optInt("schema", 1)
            if (schema < RemoteGridEngine.LEGACY_V2_SCHEMA) return@runCatching emptyList()
            val colScale = if (schema == RemoteGridEngine.LEGACY_V2_SCHEMA) 3 else 1
            val arr = root.optJSONArray("items") ?: return@runCatching emptyList()
            val parsed = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val action = obj.optString("action").takeIf { it.isNotBlank() } ?: continue
                    val shape = RemoteCanvasShape.fromStored(obj.optString("shape"))
                    val appearance = RemoteCanvasAppearance.fromStored(obj.optString("appearance"))
                    val labelMode = runCatching {
                        RemoteCanvasLabelMode.valueOf(obj.optString("labelMode", RemoteCanvasLabelMode.ICON_AND_TEXT.name))
                    }.getOrDefault(RemoteCanvasLabelMode.ICON_AND_TEXT)
                    val orientation = RemoteButtonOrientation.fromStored(obj.optString("orient"))
                    val volumeStyle = VolumeControlStyle.fromStored(obj.optString("volStyle"))
                    val joystickMode = JoystickMode.fromStored(obj.optString("joyMode"))
                    add(
                        RemoteCanvasItem(
                            id = id,
                            label = obj.optString("label", id),
                            action = action,
                            iconKey = obj.optString("iconKey", "app"),
                            row = obj.optInt("row", 0),
                            col = obj.optInt("col", 0) * colScale,
                            colSpan = obj.optInt("colSpan", 1) * colScale,
                            rowSpan = obj.optInt("rowSpan", 1),
                            heightDp = obj.optDouble("h", RemoteGridEngine.BASE_ROW_DP.toDouble()).toFloat(),
                            widthScale = obj.optDouble("wScale", 1.0).toFloat(),
                            overallScale = obj.optDouble("oScale", 1.0).toFloat(),
                            orientation = orientation,
                            rotationDeg = obj.optInt("rot", 0),
                            shape = shape,
                            appearance = appearance,
                            labelMode = labelMode,
                            iconColorHex = obj.optString("iconColor").takeIf { it.isNotBlank() },
                            textColorHex = obj.optString("textColor").takeIf { it.isNotBlank() },
                            accentColorHex = obj.optString("accentColor").takeIf { it.isNotBlank() },
                            cornerRadiusDp = obj.optDouble("radius", 14.0).toFloat(),
                            opacity = obj.optDouble("opacity", 1.0).toFloat(),
                            isHidden = obj.optBoolean("hidden", false),
                            isBuiltIn = obj.optBoolean("builtIn", true),
                            freeXdp = if (obj.has("fx") && !obj.isNull("fx")) obj.optDouble("fx").toFloat() else null,
                            freeYdp = if (obj.has("fy") && !obj.isNull("fy")) obj.optDouble("fy").toFloat() else null,
                            freeWidthDp = if (obj.has("fw") && !obj.isNull("fw")) obj.optDouble("fw").toFloat() else null,
                            freeHeightDp = if (obj.has("fh") && !obj.isNull("fh")) obj.optDouble("fh").toFloat() else null,
                            volumeStyle = volumeStyle,
                            joystickMode = joystickMode,
                        ),
                    )
                }
            }
            RemoteGridEngine.resolveNonOverlapping(parsed)
        }.getOrDefault(emptyList())
    }
}
