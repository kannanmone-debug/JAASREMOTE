package com.example

import android.content.Context
import android.media.ExifInterface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.preferences.CustomBackgroundImageHelper
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.domain.model.BarPlacement
import com.example.jaasremote.domain.model.BarShapeOption
import com.example.jaasremote.domain.model.CustomBackgroundCodec
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.EditorPanelDockPosition
import com.example.jaasremote.domain.model.GradientDirection
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.ModeBarSize
import com.example.jaasremote.domain.model.ModeTabBarCodec
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.ModeTabDisplayStyle
import com.example.jaasremote.domain.model.PhotoScaleMode
import com.example.jaasremote.domain.model.QuadCornerButton
import com.example.jaasremote.domain.model.QuadCornerCodec
import com.example.jaasremote.domain.model.QuadCornerSlot
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCanvasCodec
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasLabelMode
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteGridHorizontalAlign
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.ThemeCategory
import com.example.jaasremote.domain.model.TransportBarCodec
import com.example.jaasremote.domain.model.TransportBarConfig
import com.example.jaasremote.domain.model.TransportBarSize
import com.example.jaasremote.domain.model.parseAccentColor
import com.example.ui.theme.resolveEffectiveRemoteDark
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RemoteCanvasLayoutTest {

    @Test
    fun `all six remote screen models have zero cell overlaps and stay within 12 subcolumns`() {
        RemoteScreenModel.entries.forEach { model ->
            val items = RemoteGridEngine.itemsForModel(model)
            assertTrue("Model $model should not be empty", items.isNotEmpty())
            assertFalse(
                "Model $model must have zero overlapping cells",
                RemoteGridEngine.hasAnyOverlap(items),
            )
            items.forEach { item ->
                assertTrue("row >= 0 for ${item.id} in $model", item.row >= 0)
                assertTrue("col >= 0 for ${item.id} in $model", item.col >= 0)
                assertTrue(
                    "col + colSpan <= 12 for ${item.id} in $model",
                    item.col + item.colSpan <= RemoteGridEngine.GRID_COLUMNS,
                )
            }
        }
    }

    @Test
    fun `move swap nudge and resize preserve non-overlapping 12-subcolumn invariant`() {
        val grid = listOf(
            RemoteCanvasItem("a", "A", "CMD:BACK", "back", row = 0, col = 0, colSpan = 3, rowSpan = 1),
            RemoteCanvasItem("b", "B", "CMD:HOME", "home", row = 0, col = 3, colSpan = 3, rowSpan = 1),
            RemoteCanvasItem("c", "C", "CMD:MUTE", "mute", row = 1, col = 0, colSpan = 6, rowSpan = 1),
        )

        // Move to empty cell moves ONLY that item
        val moved = RemoteGridEngine.moveOrSwap(grid, itemId = "a", targetRow = 0, targetCol = 9)
        assertFalse(RemoteGridEngine.hasAnyOverlap(moved))
        assertEquals(0, moved.first { it.id == "a" }.row)
        assertEquals(9, moved.first { it.id == "a" }.col)
        assertEquals(3, moved.first { it.id == "b" }.col)

        // Move onto single occupied cell swaps cleanly
        val swapped = RemoteGridEngine.moveOrSwap(grid, itemId = "a", targetRow = 0, targetCol = 3)
        assertFalse(RemoteGridEngine.hasAnyOverlap(swapped))
        assertEquals(3, swapped.first { it.id == "a" }.col)
        assertEquals(0, swapped.first { it.id == "b" }.col)

        // Nudge right swaps A & B cleanly
        val nudged = RemoteGridEngine.nudge(grid, itemId = "a", dRow = 0, dCol = 3)
        assertFalse(RemoteGridEngine.hasAnyOverlap(nudged))
        assertEquals(3, nudged.first { it.id == "a" }.col)

        // Resize across subcolumn presets (1x1=3, 2x1=6, 4x1=12, 2x2=6x2, slim=2)
        listOf(3 to 1, 6 to 1, 12 to 1, 6 to 2, 2 to 1).forEach { (cs, rs) ->
            val resized = RemoteGridEngine.resizeItem(grid, itemId = "a", newColSpan = cs, newRowSpan = rs)
            assertFalse("Resize ($cs x $rs) must never overlap", RemoteGridEngine.hasAnyOverlap(resized))
            val a = resized.first { it.id == "a" }
            assertEquals(cs, a.colSpan)
            assertEquals(rs, a.rowSpan)
        }
    }

    @Test
    fun `schema v3 json persists all 6 shapes orientation rotation scaling and upgrades schema v2`() {
        val original = listOf(
            RemoteCanvasItem(
                id = "custom_yt",
                label = "YouTube",
                action = "APP:com.google.android.youtube.tv",
                iconKey = "play",
                row = 0,
                col = 0,
                colSpan = 6,
                rowSpan = 1,
                heightDp = 76f,
                widthScale = 1.25f,
                overallScale = 1.15f,
                orientation = RemoteButtonOrientation.VERTICAL,
                rotationDeg = 90,
                shape = RemoteCanvasShape.SQUIRCLE,
                appearance = RemoteCanvasAppearance.OUTLINE,
                labelMode = RemoteCanvasLabelMode.ICON_AND_TEXT,
                iconColorHex = "#EF4444",
                textColorHex = "#F8FAFC",
                accentColorHex = "#EF4444",
                cornerRadiusDp = 14f,
                opacity = 0.85f,
                isHidden = false,
                isBuiltIn = false,
            ),
            RemoteCanvasItem(
                id = "btn_back",
                label = "Back",
                action = "CMD:BACK",
                iconKey = "back",
                row = 1,
                col = 6,
                colSpan = 3,
                rowSpan = 1,
                shape = RemoteCanvasShape.OVAL,
                appearance = RemoteCanvasAppearance.LIQUID_GLASS,
                labelMode = RemoteCanvasLabelMode.ICON_ONLY,
                rotationDeg = 270,
                cornerRadiusDp = 24f,
                opacity = 0.70f,
                isHidden = true,
                isBuiltIn = true,
            ),
        )

        val encoded = RemoteCanvasCodec.encode(original)
        val decoded = RemoteCanvasCodec.decode(encoded)

        assertEquals(2, decoded.size)
        assertFalse(RemoteGridEngine.hasAnyOverlap(decoded))
        val first = decoded[0]
        assertEquals("custom_yt", first.id)
        assertEquals(0, first.row)
        assertEquals(0, first.col)
        assertEquals(6, first.colSpan)
        assertEquals(1, first.rowSpan)
        assertEquals(76f, first.heightDp, 0.01f)
        assertEquals(1.25f, first.widthScale, 0.01f)
        assertEquals(1.15f, first.overallScale, 0.01f)
        assertEquals(RemoteButtonOrientation.VERTICAL, first.orientation)
        assertEquals(90, first.rotationDeg)
        assertEquals(RemoteCanvasShape.SQUIRCLE, first.shape)
        assertEquals(RemoteCanvasAppearance.OUTLINE, first.appearance)
        assertEquals(RemoteCanvasLabelMode.ICON_AND_TEXT, first.labelMode)
        assertEquals("#EF4444", first.iconColorHex)
        assertEquals("#F8FAFC", first.textColorHex)
        assertEquals("#EF4444", first.accentColorHex)
        assertEquals(14f, first.cornerRadiusDp, 0.01f)
        assertEquals(0.85f, first.opacity, 0.001f)
        assertFalse(first.isHidden)
        assertFalse(first.isBuiltIn)

        val second = decoded[1]
        assertTrue(second.isHidden)
        assertEquals(RemoteCanvasShape.OVAL, second.shape)
        assertEquals(270, second.rotationDeg)
        assertEquals(RemoteCanvasAppearance.LIQUID_GLASS, second.appearance)
        assertEquals(RemoteCanvasLabelMode.ICON_ONLY, second.labelMode)

        // All 6 shapes survive codec round-trip cleanly
        RemoteCanvasShape.entries.forEach { shape ->
            val roundTrip = RemoteCanvasCodec.decode(
                RemoteCanvasCodec.encode(listOf(first.copy(id = "s_${shape.name}", shape = shape))),
            )
            assertEquals(shape, roundTrip.first().shape)
        }

        // Schema v2 (4-column) automatically scales col & colSpan x3 to 12-subcolumn grid
        val schemaV2Payload = """{"schema":2,"items":[{"id":"yt","label":"YouTube","action":"APP:yt","iconKey":"play","row":0,"col":1,"colSpan":2,"rowSpan":1,"shape":"RECTANGLE"}]}"""
        val upgradedV2 = RemoteCanvasCodec.decode(schemaV2Payload)
        assertEquals(1, upgradedV2.size)
        assertEquals(3, upgradedV2[0].col)
        assertEquals(6, upgradedV2[0].colSpan)
        assertEquals(RemoteCanvasShape.ROUNDED_SQUARE, upgradedV2[0].shape)

        // Legacy v1 bare array or schema < 2 resets cleanly to emptyList()
        val legacyBareArray = """[{"id":"old","label":"Old","action":"CMD:OK","iconKey":"ok","x":0.5,"y":0.5}]"""
        val legacySchemaOne = """{"schema":1,"items":[{"id":"old","label":"Old","action":"CMD:OK","iconKey":"ok"}]}"""
        assertTrue(RemoteCanvasCodec.decode(legacyBareArray).isEmpty())
        assertTrue(RemoteCanvasCodec.decode(legacySchemaOne).isEmpty())
        assertTrue(RemoteCanvasCodec.decode("").isEmpty())
        assertTrue(RemoteCanvasCodec.decode("{invalid").isEmpty())
    }

    @Test
    fun `13 surface themes have balanced light dark dynamic and gradient luminance`() {
        assertEquals(13, RemoteSurfaceTheme.entries.size)
        assertEquals(2, RemoteSurfaceTheme.entries.count { it.category == ThemeCategory.DYNAMIC })
        assertEquals(4, RemoteSurfaceTheme.entries.count { it.category == ThemeCategory.LIGHT })
        assertEquals(3, RemoteSurfaceTheme.entries.count { it.category == ThemeCategory.DARK })
        assertEquals(4, RemoteSurfaceTheme.entries.count { it.category == ThemeCategory.GRADIENT })

        // All 4 dedicated Light themes have genuine airy background luminance > 0.7f
        listOf(
            RemoteSurfaceTheme.LIGHT_FROST,
            RemoteSurfaceTheme.WARM_SAND,
            RemoteSurfaceTheme.MINT_BREEZE,
            RemoteSurfaceTheme.LAVENDER_MIST,
        ).forEach { lightTheme ->
            assertFalse("$lightTheme must have isDark = false", lightTheme.isDark)
            assertTrue(
                "$lightTheme bgHex luminance should be > 0.7f",
                parseAccentColor(lightTheme.bgHex).luminance() > 0.7f,
            )
            assertFalse(resolveEffectiveRemoteDark(lightTheme, CustomBackgroundConfig()))
        }

        // Midnight OLED stays pure black #000000
        assertEquals("#000000", RemoteSurfaceTheme.MIDNIGHT_OLED.bgHex)
        assertTrue(resolveEffectiveRemoteDark(RemoteSurfaceTheme.MIDNIGHT_OLED, CustomBackgroundConfig()))

        // Custom Color / Gradient / Photo override dark/light polarity cleanly
        assertFalse(
            resolveEffectiveRemoteDark(
                RemoteSurfaceTheme.MIDNIGHT_OLED,
                CustomBackgroundConfig(mode = RemoteBackgroundMode.CUSTOM_COLOR, colorHex = "#F8FAFC"),
            ),
        )
        assertTrue(
            resolveEffectiveRemoteDark(
                RemoteSurfaceTheme.LIGHT_FROST,
                CustomBackgroundConfig(mode = RemoteBackgroundMode.CUSTOM_COLOR, colorHex = "#0F172A"),
            ),
        )
        assertFalse(
            resolveEffectiveRemoteDark(
                RemoteSurfaceTheme.MIDNIGHT_OLED,
                CustomBackgroundConfig(mode = RemoteBackgroundMode.CUSTOM_PHOTO, overlayIsLight = true),
            ),
        )
    }

    @Test
    fun `proportional scaling clamps icon font height and computes non-overlapping row heights`() {
        val grid = listOf(
            RemoteCanvasItem("tall", "Tall", "CMD:HOME", "home", row = 0, col = 0, colSpan = 6, heightDp = 110f),
            RemoteCanvasItem("short", "Short", "CMD:BACK", "back", row = 0, col = 6, colSpan = 6, heightDp = 40f),
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 1, col = 0, colSpan = 12, rowSpan = 3, heightDp = 280f),
        )
        val clamped = RemoteGridEngine.updateItemDimensions(
            items = grid,
            itemId = "tall",
            widthScale = 2.0f,
            heightDp = 140f,
            overallScale = 2.0f,
        ).first { it.id == "tall" }
        assertEquals(RemoteGridEngine.MAX_WIDTH_SCALE, clamped.widthScale, 0.001f)
        assertEquals(RemoteGridEngine.MAX_BUTTON_HEIGHT_DP, clamped.heightDp, 0.001f)
        assertEquals(RemoteGridEngine.MAX_OVERALL_SCALE, clamped.overallScale, 0.001f)

        val dpadClamped = RemoteGridEngine.updateItemDimensions(
            items = grid,
            itemId = "dpad",
            heightDp = 100f,
        ).first { it.id == "dpad" }
        assertEquals(RemoteGridEngine.MIN_DPAD_HEIGHT_DP, dpadClamped.heightDp, 0.001f)

        val rowHeights = RemoteGridEngine.computeRowHeightsDp(grid, gapDp = 8f)
        assertTrue(rowHeights[0] >= 110f)
        assertTrue(rowHeights.subList(1, 4).sum() + 16f >= 280f)

        val smallIcon = RemoteGridEngine.computeProportionalIconDp(48f, 36f, 0.6f)
        val largeIcon = RemoteGridEngine.computeProportionalIconDp(200f, 120f, 1.6f)
        assertTrue(smallIcon >= RemoteGridEngine.MIN_ICON_DP)
        assertTrue(largeIcon <= RemoteGridEngine.MAX_ICON_DP)
        assertTrue(largeIcon > smallIcon)

        val smallFont = RemoteGridEngine.computeProportionalFontSp(48f, 36f, 0.6f)
        val largeFont = RemoteGridEngine.computeProportionalFontSp(200f, 120f, 1.6f)
        assertTrue(smallFont >= RemoteGridEngine.MIN_FONT_SP)
        assertTrue(largeFont <= RemoteGridEngine.MAX_FONT_SP)
        assertTrue(largeFont > smallFont)

        assertEquals(0, RemoteGridEngine.normalizeRotation(360))
        assertEquals(90, RemoteGridEngine.normalizeRotation(85))
        assertEquals(180, RemoteGridEngine.normalizeRotation(180))
        assertEquals(270, RemoteGridEngine.normalizeRotation(-90))
    }

    @Test
    fun `remote screen model and surface theme enum fallback cleanly`() {
        RemoteScreenModel.entries.forEach { model ->
            assertEquals(model, RemoteScreenModel.fromStored(model.name))
        }
        assertEquals(RemoteScreenModel.CLASSIC_TV, RemoteScreenModel.fromStored(null))
        assertEquals(RemoteScreenModel.CLASSIC_TV, RemoteScreenModel.fromStored("UNKNOWN_MODEL"))

        RemoteSurfaceTheme.entries.forEach { theme ->
            assertEquals(theme, RemoteSurfaceTheme.fromStored(theme.name))
        }
        assertEquals(RemoteSurfaceTheme.MIDNIGHT_OLED, RemoteSurfaceTheme.fromStored(null))
        assertEquals(RemoteSurfaceTheme.MIDNIGHT_OLED, RemoteSurfaceTheme.fromStored("UNKNOWN_THEME"))
    }

    @Test
    fun `dpad style enum falls back cleanly to classic circle`() {
        DPadStyle.entries.forEach { style ->
            assertEquals(style, DPadStyle.fromStored(style.name))
        }
        assertEquals(DPadStyle.CLASSIC_CIRCLE, DPadStyle.fromStored(null))
        assertEquals(DPadStyle.CLASSIC_CIRCLE, DPadStyle.fromStored("BAD_STYLE"))
    }

    @Test
    fun `quad corner buttons codec round trips swaps tints visibility and falls back safely`() {
        val defaults = QuadCornerButton.defaults()
        assertEquals(4, defaults.size)
        assertEquals("CMD:BACK", defaults.first { it.slot == QuadCornerSlot.TOP_LEFT }.action)
        assertEquals("CMD:HOME", defaults.first { it.slot == QuadCornerSlot.TOP_RIGHT }.action)
        assertEquals("CMD:MUTE", defaults.first { it.slot == QuadCornerSlot.BOTTOM_LEFT }.action)
        assertEquals(RemoteGridEngine.NAV_VOICE, defaults.first { it.slot == QuadCornerSlot.BOTTOM_RIGHT }.action)

        val customized = defaults.map { corner ->
            when (corner.slot) {
                QuadCornerSlot.TOP_RIGHT -> corner.copy(
                    label = "Netflix",
                    action = "APP:com.netflix.ninja",
                    iconKey = "movie",
                    accentColorHex = "#E50914",
                )
                QuadCornerSlot.BOTTOM_RIGHT -> corner.copy(isVisible = false)
                else -> corner
            }
        }
        val decoded = QuadCornerCodec.decode(QuadCornerCodec.encode(customized))
        assertEquals(4, decoded.size)
        val topRight = decoded.first { it.slot == QuadCornerSlot.TOP_RIGHT }
        assertEquals("Netflix", topRight.label)
        assertEquals("APP:com.netflix.ninja", topRight.action)
        assertEquals("movie", topRight.iconKey)
        assertEquals("#E50914", topRight.accentColorHex)
        assertFalse(decoded.first { it.slot == QuadCornerSlot.BOTTOM_RIGHT }.isVisible)

        assertEquals(QuadCornerButton.defaults(), QuadCornerCodec.decode(""))
        assertEquals(QuadCornerButton.defaults(), QuadCornerCodec.decode("not-json"))
    }

    @Test
    fun `quad corner deduplicates and compacts bottom row without overlaps`() {
        val classic = RemoteGridEngine.itemsForModel(RemoteScreenModel.CLASSIC_TV)
        assertEquals(8, RemoteGridEngine.maxRowCount(classic))

        val adjusted = RemoteGridEngine.adjustBottomControlsForDPadStyle(
            items = classic,
            dPadStyle = DPadStyle.QUAD_CORNER,
            cornerButtons = QuadCornerButton.defaults(),
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(adjusted))
        assertFalse(adjusted.any { it.action == "CMD:BACK" })
        assertFalse(adjusted.any { it.action == "CMD:HOME" })
        assertFalse(adjusted.any { it.action == "CMD:MUTE" })
        assertFalse(adjusted.any { it.action == RemoteGridEngine.NAV_VOICE })
        val play = adjusted.first { it.action == "CMD:PLAY_PAUSE" }
        val vol = adjusted.first { it.action == RemoteGridEngine.NAV_VOL_ROCKER }
        assertEquals(play.row, vol.row)
        assertEquals(6, play.colSpan)
        assertEquals(6, vol.colSpan)
        assertEquals(7, RemoteGridEngine.maxRowCount(adjusted))

        val unadjusted = RemoteGridEngine.adjustBottomControlsForDPadStyle(
            items = classic,
            dPadStyle = DPadStyle.CLASSIC_CIRCLE,
            cornerButtons = QuadCornerButton.defaults(),
        )
        assertEquals(classic, unadjusted)
    }

    @Test
    fun `cinema night model allocates comfortable 3-row dpad and stays overlap-free with quad corner`() {
        val cinema = RemoteGridEngine.itemsForModel(RemoteScreenModel.CINEMA_NIGHT)
        val dpad = cinema.first { it.action == RemoteGridEngine.NAV_DPAD }
        assertTrue("Cinema Night D-Pad should have rowSpan >= 3 for arrow visibility", dpad.rowSpan >= 3)
        val adjusted = RemoteGridEngine.adjustBottomControlsForDPadStyle(
            items = cinema,
            dPadStyle = DPadStyle.QUAD_CORNER,
            cornerButtons = QuadCornerButton.defaults(),
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(adjusted))
    }

    @Test
    fun `preferences store round trips model theme spacing custom background dpad style and schema v3 layout`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = JaasPreferencesStore(context)

        store.setRemoteScreenModel(RemoteScreenModel.TILE_DASHBOARD)
        store.setRemoteSurfaceTheme(RemoteSurfaceTheme.LIGHT_FROST)
        store.setGridSpacing(GridSpacingPreset.TIGHT)
        store.setCustomBackground(
            CustomBackgroundConfig(
                mode = RemoteBackgroundMode.CUSTOM_GRADIENT,
                gradientStartHex = "#0EA5E9",
                gradientEndHex = "#1E1B4B",
                gradientDirection = GradientDirection.DIAGONAL,
                overlayDim = 0.35f,
                overlayIsLight = false,
                buttonGlassOpacity = 0.72f,
            ),
        )
        store.setDPadStyle(DPadStyle.QUAD_CORNER)
        val corners = QuadCornerButton.defaults().map {
            if (it.slot == QuadCornerSlot.TOP_LEFT) it.copy(label = "Menu", action = "CMD:MENU", iconKey = "menu")
            else it
        }
        store.setQuadCornerButtons(corners)
        val layout = RemoteGridEngine.itemsForModel(RemoteScreenModel.TILE_DASHBOARD)
        store.saveRemoteCanvasLayout(layout)

        val loadedSettings = store.settingsFlow.first()
        val loadedLayout = store.remoteCanvasLayoutFlow.first()

        assertEquals(RemoteScreenModel.TILE_DASHBOARD, loadedSettings.remoteScreenModel)
        assertEquals(RemoteSurfaceTheme.LIGHT_FROST, loadedSettings.remoteSurfaceTheme)
        assertEquals(GridSpacingPreset.TIGHT, loadedSettings.gridSpacing)
        assertEquals(RemoteBackgroundMode.CUSTOM_GRADIENT, loadedSettings.customBackground.mode)
        assertEquals(GradientDirection.DIAGONAL, loadedSettings.customBackground.gradientDirection)
        assertEquals(0.35f, loadedSettings.customBackground.overlayDim, 0.01f)
        assertEquals(0.72f, loadedSettings.customBackground.buttonGlassOpacity, 0.01f)
        assertEquals(DPadStyle.QUAD_CORNER, loadedSettings.dPadStyle)
        assertEquals("CMD:MENU", loadedSettings.quadCornerButtons.first { it.slot == QuadCornerSlot.TOP_LEFT }.action)
        assertEquals(layout.size, loadedLayout.size)
        assertFalse(RemoteGridEngine.hasAnyOverlap(loadedLayout))
        assertFalse(loadedSettings.showMediaTab)
        assertFalse(loadedSettings.showNumpadTab)

        // Reset custom background clears cleanly back to THEME_DEFAULT
        store.clearCustomBackground()
        val afterClear = store.settingsFlow.first()
        assertEquals(RemoteBackgroundMode.THEME_DEFAULT, afterClear.customBackground.mode)
        assertNull(afterClear.customBackground.photoPath)

        // CustomBackgroundCodec round trip check
        val decodedBg = CustomBackgroundCodec.decode(
            CustomBackgroundCodec.encode(
                CustomBackgroundConfig(
                    mode = RemoteBackgroundMode.CUSTOM_PHOTO,
                    photoPath = "/tmp/custom_remote_bg.jpg",
                    overlayDim = 0.9f, // clamped to 0.75f
                    overlayIsLight = true,
                    buttonGlassOpacity = 0.1f, // clamped to 0.20f
                ),
            ),
        )
        assertEquals(RemoteBackgroundMode.CUSTOM_PHOTO, decodedBg.mode)
        assertEquals("/tmp/custom_remote_bg.jpg", decodedBg.photoPath)
        assertEquals(0.75f, decodedBg.overlayDim, 0.001f)
        assertTrue(decodedBg.overlayIsLight)
        assertEquals(0.20f, decodedBg.buttonGlassOpacity, 0.001f)
    }

    @Test
    fun `shrinking two buttons to 4 cols lets third 4-col button insert between them on same row without bouncing`() {
        val initial = listOf(
            RemoteCanvasItem("kb", "Keyboard", RemoteGridEngine.NAV_KEYBOARD, "keyboard", row = 0, col = 0, colSpan = 6),
            RemoteCanvasItem("apps", "TV Apps", RemoteGridEngine.NAV_APPS, "apps", row = 0, col = 6, colSpan = 6),
            RemoteCanvasItem("nf", "Netflix", "APP:com.netflix.ninja", "movie", row = 1, col = 0, colSpan = 6),
            RemoteCanvasItem("yt", "YouTube", "APP:com.google.android.youtube.tv", "play", row = 1, col = 6, colSpan = 6),
        )

        // Resize Keyboard, Netflix, YouTube to 1/3 (4 subcols each)
        var grid = RemoteGridEngine.resizeItem(initial, "kb", newColSpan = 4, newRowSpan = 1)
        grid = RemoteGridEngine.resizeItem(grid, "nf", newColSpan = 4, newRowSpan = 1)
        grid = RemoteGridEngine.resizeItem(grid, "yt", newColSpan = 4, newRowSpan = 1)

        assertFalse(RemoteGridEngine.hasAnyOverlap(grid))
        assertEquals(4, grid.first { it.id == "nf" }.colSpan)
        assertEquals(4, grid.first { it.id == "yt" }.colSpan)
        assertEquals(4, grid.first { it.id == "kb" }.colSpan)

        // Drag Keyboard right onto the seam between Netflix (0..3) and YouTube (6..9) on row 1
        val plan = RemoteGridEngine.planDragDrop(
            items = grid,
            itemId = "kb",
            targetRow = 1,
            targetCol = 3,
            pointerCenterCol = 5.0f,
        )
        assertTrue("Expected InsertBetween plan, got $plan", plan is RemoteGridEngine.DragDropPlan.InsertBetween)

        val inserted = RemoteGridEngine.moveOrInsert(
            items = grid,
            itemId = "kb",
            targetRow = 1,
            targetCol = 3,
            pointerCenterCol = 5.0f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(inserted))
        val nf = inserted.first { it.id == "nf" }
        val kb = inserted.first { it.id == "kb" }
        val yt = inserted.first { it.id == "yt" }
        assertEquals(1, nf.row)
        assertEquals(1, kb.row)
        assertEquals(1, yt.row)
        assertEquals(0, nf.col)
        assertEquals(4, kb.col)
        assertEquals(8, yt.col)
        assertEquals(12, nf.colSpan + kb.colSpan + yt.colSpan)
    }

    @Test
    fun `four quarter-width buttons and three third-width buttons share single rows cleanly`() {
        val rowOfFour = listOf(
            RemoteCanvasItem("b1", "B1", "CMD:BACK", "back", row = 0, col = 0, colSpan = 3),
            RemoteCanvasItem("b2", "B2", "CMD:HOME", "home", row = 0, col = 3, colSpan = 3),
            RemoteCanvasItem("b3", "B3", "CMD:MUTE", "mute", row = 0, col = 6, colSpan = 3),
            RemoteCanvasItem("b4", "B4", "CMD:MENU", "menu", row = 1, col = 0, colSpan = 3),
        )
        val fourOnOneRow = RemoteGridEngine.moveOrInsert(
            items = rowOfFour,
            itemId = "b4",
            targetRow = 0,
            targetCol = 9,
            pointerCenterCol = 10.5f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(fourOnOneRow))
        assertTrue(fourOnOneRow.all { it.row == 0 && it.colSpan == 3 })

        // Resize b1 from 2..12 subcolumns cleanly without overlap
        for (cols in RemoteGridEngine.MIN_COL_SPAN..RemoteGridEngine.GRID_COLUMNS) {
            val resized = RemoteGridEngine.resizeItem(rowOfFour, "b1", newColSpan = cols, newRowSpan = 1)
            assertFalse("colSpan=$cols must never overlap", RemoteGridEngine.hasAnyOverlap(resized))
            assertEquals(cols, resized.first { it.id == "b1" }.colSpan)
        }
    }

    @Test
    fun `insert shrinks only larger button when 3-to-5 subcols free and autoFitRow evenly splits full rows`() {
        val rowWith4Free = listOf(
            RemoteCanvasItem("a", "A", "CMD:BACK", "back", row = 0, col = 0, colSpan = 4),
            RemoteCanvasItem("b", "B", "CMD:HOME", "home", row = 0, col = 4, colSpan = 4),
            RemoteCanvasItem("c", "C", "CMD:MUTE", "mute", row = 1, col = 0, colSpan = 6),
        )
        // Dropping C(colSpan=6) at seam col=4 between A(0..3) and B(4..7) shrinks ONLY C to 4 subcols
        val fitted = RemoteGridEngine.moveOrInsert(
            items = rowWith4Free,
            itemId = "c",
            targetRow = 0,
            targetCol = 1,
            pointerCenterCol = 4.0f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(fitted))
        assertEquals(0, fitted.first { it.id == "c" }.row)
        assertEquals(4, fitted.first { it.id == "c" }.col)
        assertEquals(4, fitted.first { it.id == "c" }.colSpan)
        assertEquals(8, fitted.first { it.id == "b" }.col)

        // Full row [Netflix(6), YouTube(6)] + Keyboard(6): seam drag emits RowFullHint, autoFitRow makes 4+4+4
        val fullRow = listOf(
            RemoteCanvasItem("nf", "Netflix", "APP:com.netflix.ninja", "movie", row = 0, col = 0, colSpan = 6),
            RemoteCanvasItem("yt", "YouTube", "APP:com.google.android.youtube.tv", "play", row = 0, col = 6, colSpan = 6),
            RemoteCanvasItem("kb", "Keyboard", RemoteGridEngine.NAV_KEYBOARD, "keyboard", row = 1, col = 0, colSpan = 6),
        )
        val fullPlan = RemoteGridEngine.planDragDrop(
            items = fullRow,
            itemId = "kb",
            targetRow = 0,
            targetCol = 3,
            pointerCenterCol = 6.0f,
        )
        assertTrue("Expected RowFullHint, got $fullPlan", fullPlan is RemoteGridEngine.DragDropPlan.RowFullHint)

        val autoFitted3 = RemoteGridEngine.autoFitRow(
            items = fullRow,
            targetRow = 0,
            extraItemId = "kb",
            insertCenterCol = 6.0f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(autoFitted3))
        assertEquals(0, autoFitted3.first { it.id == "nf" }.row)
        assertEquals(0, autoFitted3.first { it.id == "kb" }.row)
        assertEquals(0, autoFitted3.first { it.id == "yt" }.row)
        assertEquals(4, autoFitted3.first { it.id == "kb" }.col)
        assertEquals(4, autoFitted3.first { it.id == "kb" }.colSpan)
        assertEquals(4, autoFitted3.first { it.id == "nf" }.colSpan)
        assertEquals(4, autoFitted3.first { it.id == "yt" }.colSpan)

        // All 6 models remain valid after autoFitRow and resize
        RemoteScreenModel.entries.forEach { model ->
            val modelItems = RemoteGridEngine.itemsForModel(model)
            val firstSingle = modelItems.firstOrNull { it.rowSpan == 1 && !RemoteGridEngine.isDpadOrPad(it) }
            if (firstSingle != null) {
                val r = RemoteGridEngine.resizeItem(modelItems, firstSingle.id, newColSpan = 4, newRowSpan = 1)
                assertFalse("Model $model overlapped after resize", RemoteGridEngine.hasAnyOverlap(r))
                val f = RemoteGridEngine.autoFitRow(r, firstSingle.row)
                assertFalse("Model $model overlapped after autoFitRow", RemoteGridEngine.hasAnyOverlap(f))
            }
        }
    }

    @Test
    fun `exif orientation maps all 8 exif tags to exact rotation and flip`() {
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(0, flipHorizontal = false),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_NORMAL),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(0, flipHorizontal = true),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_FLIP_HORIZONTAL),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(180, flipHorizontal = false),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_ROTATE_180),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(180, flipHorizontal = true),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_FLIP_VERTICAL),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(90, flipHorizontal = true),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_TRANSPOSE),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(90, flipHorizontal = false),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_ROTATE_90),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(270, flipHorizontal = true),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_TRANSVERSE),
        )
        assertEquals(
            CustomBackgroundImageHelper.ExifTransform(270, flipHorizontal = false),
            CustomBackgroundImageHelper.exifTransformForOrientation(ExifInterface.ORIENTATION_ROTATE_270),
        )
    }

    @Test
    fun `custom photo rotation framing zoom and 20pct transparency persist and reset cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = JaasPreferencesStore(context)

        listOf(0, 90, 180, 270).forEach { rot ->
            val config = CustomBackgroundConfig(
                mode = RemoteBackgroundMode.CUSTOM_PHOTO,
                photoPath = "/tmp/portrait.jpg",
                photoRotationDeg = rot,
                photoScaleMode = if (rot == 90 || rot == 270) PhotoScaleMode.FIT else PhotoScaleMode.CROP,
                photoZoom = 1.65f,
                overlayDim = 0.40f,
                overlayIsLight = true,
                buttonGlassOpacity = 0.20f,
            )
            store.setCustomBackground(config)
            val loaded = store.settingsFlow.first().customBackground
            assertEquals(rot, loaded.photoRotationDeg)
            assertEquals(config.photoScaleMode, loaded.photoScaleMode)
            assertEquals(1.65f, loaded.photoZoom, 0.01f)
            assertEquals(0.40f, loaded.overlayDim, 0.01f)
            assertTrue(loaded.overlayIsLight)
            assertEquals(0.20f, loaded.buttonGlassOpacity, 0.01f)
        }

        val clamped = CustomBackgroundCodec.decode(
            CustomBackgroundCodec.encode(
                CustomBackgroundConfig(
                    mode = RemoteBackgroundMode.CUSTOM_PHOTO,
                    photoRotationDeg = 45,
                    photoZoom = 5.0f,
                    buttonGlassOpacity = 0.05f,
                ),
            ),
        )
        assertEquals(90, clamped.photoRotationDeg)
        assertEquals(CustomBackgroundConfig.MAX_PHOTO_ZOOM, clamped.photoZoom, 0.001f)
        assertEquals(CustomBackgroundConfig.MIN_BUTTON_OPACITY, clamped.buttonGlassOpacity, 0.001f)

        store.clearCustomBackground()
        val reset = store.settingsFlow.first().customBackground
        assertEquals(CustomBackgroundConfig(), reset)
        assertEquals(0, reset.photoRotationDeg)
        assertEquals(PhotoScaleMode.CROP, reset.photoScaleMode)
        assertEquals(1.0f, reset.photoZoom, 0.001f)
    }

    @Test
    fun `moving dpad to top or moving home onto dpad preserves row bands without slicing or overlap`() {
        val classic = RemoteGridEngine.itemsForModel(RemoteScreenModel.CLASSIC_TV)
        val dpad = classic.first { it.action == RemoteGridEngine.NAV_DPAD }
        val home = classic.first { it.action == "CMD:HOME" }

        // Move D-Pad straight to top row (row = 0)
        val dpadAtTop = RemoteGridEngine.moveOrInsert(
            items = classic,
            itemId = dpad.id,
            targetRow = 0,
            targetCol = 0,
        )
        assertFalse("D-Pad moved to row 0 must have zero overlaps", RemoteGridEngine.hasAnyOverlap(dpadAtTop))
        val movedDpad = dpadAtTop.first { it.id == dpad.id }
        assertEquals(0, movedDpad.row)
        assertTrue(dpadAtTop.all { it.row >= 0 })
        val rowHeightsTop = RemoteGridEngine.computeRowHeightsDp(dpadAtTop, gapDp = 8f)
        assertTrue(rowHeightsTop.all { it >= RemoteGridEngine.MIN_BUTTON_HEIGHT_DP })

        // Move Home onto upper half of D-Pad (must insert cleanly ABOVE D-Pad)
        val homeAboveDpad = RemoteGridEngine.moveOrInsert(
            items = classic,
            itemId = home.id,
            targetRow = dpad.row,
            targetCol = home.col,
            pointerCenterCol = home.col + home.colSpan / 2f,
        )
        assertFalse("Home inserted above D-Pad must have zero overlaps", RemoteGridEngine.hasAnyOverlap(homeAboveDpad))
        val nextHome = homeAboveDpad.first { it.id == home.id }
        val nextDpad = homeAboveDpad.first { it.id == dpad.id }
        assertTrue("Home row must be strictly above D-Pad", nextHome.row + nextHome.rowSpan <= nextDpad.row)
    }

    @Test
    fun `orientation toggle swaps footprint and drag resize handle clamps cleanly`() {
        val classic = RemoteGridEngine.itemsForModel(RemoteScreenModel.CLASSIC_TV)
        val vol = classic.first { it.action == RemoteGridEngine.NAV_VOL_ROCKER }
        assertEquals(RemoteButtonOrientation.HORIZONTAL, vol.orientation)

        val verticalGrid = RemoteGridEngine.setItemOrientation(
            items = classic,
            itemId = vol.id,
            targetOrientation = RemoteButtonOrientation.VERTICAL,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(verticalGrid))
        val verticalVol = verticalGrid.first { it.id == vol.id }
        assertEquals(RemoteButtonOrientation.VERTICAL, verticalVol.orientation)
        assertTrue("Vertical rocker colSpan should narrow (<=3)", verticalVol.colSpan <= 3)
        assertTrue("Vertical rocker rowSpan should expand (>=2)", verticalVol.rowSpan >= 2)

        val restoredGrid = RemoteGridEngine.setItemOrientation(
            items = verticalGrid,
            itemId = vol.id,
            targetOrientation = RemoteButtonOrientation.HORIZONTAL,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(restoredGrid))
        val horizVol = restoredGrid.first { it.id == vol.id }
        assertEquals(RemoteButtonOrientation.HORIZONTAL, horizVol.orientation)
        assertEquals(1, horizVol.rowSpan)
        assertTrue("Horizontal rocker colSpan should widen (>=4)", horizVol.colSpan >= 4)

        val home = restoredGrid.first { it.action == "CMD:HOME" }
        val resizedHome = RemoteGridEngine.resizeItemFromHandle(
            items = restoredGrid,
            itemId = home.id,
            newColSpan = 1, // clamped to MIN_COL_SPAN (2)
            newHeightDp = 98f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(resizedHome))
        val hAfter = resizedHome.first { it.id == home.id }
        assertEquals(RemoteGridEngine.MIN_COL_SPAN, hAfter.colSpan)
        assertEquals(98f, hAfter.heightDp, 0.01f)
        assertEquals(2, hAfter.rowSpan)
    }

    @Test
    fun `transport and mode bar codecs and preferences persist and reset cleanly`() = runBlocking {
        val transportCustom = TransportBarConfig(
            visible = false,
            showLatencyBadge = false,
            size = TransportBarSize.COMPACT_DOTS,
            shape = BarShapeOption.SQUARE,
            appearance = RemoteCanvasAppearance.OUTLINE,
            placement = BarPlacement.MIDDLE,
            middleRowIndex = 4,
        )
        val modeCustom = ModeTabBarConfig(
            visible = true,
            showRemoteTab = true,
            showKeysTab = false,
            showTouchTab = true,
            displayStyle = ModeTabDisplayStyle.ICON_ONLY,
            size = ModeBarSize.SLIM,
            shape = BarShapeOption.ROUNDED,
            appearance = RemoteCanvasAppearance.LIQUID_GLASS,
            placement = BarPlacement.BOTTOM,
            middleRowIndex = 1,
        )

        assertEquals(transportCustom, TransportBarCodec.decode(TransportBarCodec.encode(transportCustom)))
        assertEquals(modeCustom, ModeTabBarCodec.decode(ModeTabBarCodec.encode(modeCustom)))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = JaasPreferencesStore(context)
        store.setTransportBarConfig(transportCustom)
        store.setModeTabBarConfig(modeCustom)

        val loaded = store.settingsFlow.first()
        assertEquals(transportCustom, loaded.transportBarConfig)
        assertEquals(modeCustom, loaded.modeTabBarConfig)

        store.resetBarsToDefault()
        val afterReset = store.settingsFlow.first()
        assertEquals(TransportBarConfig(), afterReset.transportBarConfig)
        assertEquals(ModeTabBarConfig(), afterReset.modeTabBarConfig)
        assertFalse(afterReset.showMediaTab)
        assertFalse(afterReset.showNumpadTab)
    }

    @Test
    fun `split and regroup transport and mode bars create valid non-overlapping 12-col buttons and persist dock`() = runBlocking {
        val base = RemoteGridEngine.itemsForModel(RemoteScreenModel.CLASSIC_TV)
        val baseMaxRow = RemoteGridEngine.maxRowCount(base)

        // 1. Split Transport bar (3 items: BT, Wi-Fi, Status) at TOP -> row 0, remaining items shift +1
        val tCfg = TransportBarConfig(showLatencyBadge = true, placement = BarPlacement.TOP, isSplit = true)
        val withSplitTransport = RemoteGridEngine.splitTransportBarItems(base, tCfg)
        assertFalse(RemoteGridEngine.hasAnyOverlap(withSplitTransport))
        val tItems = withSplitTransport.filter { RemoteGridEngine.isSplitTransportAction(it.action) }
        assertEquals(3, tItems.size)
        assertTrue(tItems.all { it.row == 0 && it.colSpan == 4 })
        assertEquals(baseMaxRow + 1, RemoteGridEngine.maxRowCount(withSplitTransport))

        // 2. Split Mode bar (5 tabs with Media + 123 enabled) at TOP -> row 1 right under Transport
        val mCfg = ModeTabBarConfig(placement = BarPlacement.TOP, isSplit = true)
        val withBothSplit = RemoteGridEngine.splitModeBarItems(
            items = withSplitTransport,
            config = mCfg,
            showMediaTab = true,
            showNumpadTab = true,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(withBothSplit))
        val mItems = withBothSplit.filter { RemoteGridEngine.isSplitModeAction(it.action) }
        assertEquals(5, mItems.size)
        assertTrue(mItems.all { it.row == 1 && it.colSpan >= RemoteGridEngine.MIN_COL_SPAN })
        assertEquals(12, mItems.sumOf { it.colSpan })
        assertEquals(baseMaxRow + 2, RemoteGridEngine.maxRowCount(withBothSplit))

        // 3. Split Transport without latency badge -> 2 x 6-col items
        val noLatencySplit = RemoteGridEngine.splitTransportBarItems(
            base,
            TransportBarConfig(showLatencyBadge = false, placement = BarPlacement.BOTTOM, isSplit = true),
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(noLatencySplit))
        val twoItems = noLatencySplit.filter { RemoteGridEngine.isSplitTransportAction(it.action) }
        assertEquals(2, twoItems.size)
        assertTrue(twoItems.all { it.colSpan == 6 && it.row == baseMaxRow })

        // 4. Regroup both restores exact row count and removes BAR:* actions cleanly
        val regroupedT = RemoteGridEngine.regroupTransportBarItems(withBothSplit)
        val regroupedAll = RemoteGridEngine.regroupModeBarItems(regroupedT)
        assertFalse(RemoteGridEngine.hasAnyOverlap(regroupedAll))
        assertFalse(regroupedAll.any { RemoteGridEngine.isSplitBarAction(it.action) })
        assertEquals(baseMaxRow, RemoteGridEngine.maxRowCount(regroupedAll))

        // 5. Codec + DataStore persistence for isSplit and EditorPanelDockPosition
        assertEquals(tCfg, TransportBarCodec.decode(TransportBarCodec.encode(tCfg)))
        assertEquals(mCfg, ModeTabBarCodec.decode(ModeTabBarCodec.encode(mCfg)))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = JaasPreferencesStore(context)
        assertEquals(EditorPanelDockPosition.BOTTOM, store.settingsFlow.first().editorPanelDockPosition)

        store.setTransportBarConfig(tCfg)
        store.setModeTabBarConfig(mCfg)
        store.setEditorPanelDockPosition(EditorPanelDockPosition.TOP)

        val saved = store.settingsFlow.first()
        assertTrue(saved.transportBarConfig.isSplit)
        assertTrue(saved.modeTabBarConfig.isSplit)
        assertEquals(EditorPanelDockPosition.TOP, saved.editorPanelDockPosition)

        store.setEditorPanelDockPosition(EditorPanelDockPosition.BOTTOM)
        assertEquals(EditorPanelDockPosition.BOTTOM, store.settingsFlow.first().editorPanelDockPosition)
    }

    @Test
    fun `horizontal alignment math and empty side gaps are preserved across moves nudges and quad corner`() {
        // Verify Center = (12 - colSpan) / 2, Left = 0, Right = 12 - colSpan across multiple widths
        listOf(2, 3, 4, 6, 8, 9).forEach { span ->
            val single = listOf(
                RemoteCanvasItem("btn", "Btn", "CMD:HOME", "home", row = 0, col = 0, colSpan = span),
            )
            val centered = RemoteGridEngine.alignItem(single, "btn", RemoteGridHorizontalAlign.CENTER)
            assertEquals((12 - span) / 2, centered.first().col)

            val rightAligned = RemoteGridEngine.alignItem(centered, "btn", RemoteGridHorizontalAlign.RIGHT)
            assertEquals(12 - span, rightAligned.first().col)

            val leftAligned = RemoteGridEngine.alignItem(rightAligned, "btn", RemoteGridHorizontalAlign.LEFT)
            assertEquals(0, leftAligned.first().col)
        }

        // Occupied target refuses overwrite (preserves non-overlap)
        val occupiedRow = listOf(
            RemoteCanvasItem("left_blocker", "L", "CMD:BACK", "back", row = 0, col = 0, colSpan = 4),
            RemoteCanvasItem("right_btn", "R", "CMD:HOME", "home", row = 0, col = 8, colSpan = 4),
        )
        val blockedLeft = RemoteGridEngine.alignItem(occupiedRow, "right_btn", RemoteGridHorizontalAlign.LEFT)
        assertEquals(8, blockedLeft.first { it.id == "right_btn" }.col)
        assertFalse(RemoteGridEngine.hasAnyOverlap(blockedLeft))

        // Center-aligned (col=4) & Right-aligned (col=8) buttons survive drag-drop and QUAD_CORNER adjustment without packing left
        val dpadAndCustomBottom = listOf(
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 0, col = 0, colSpan = 12, rowSpan = 3, heightDp = 188f),
            RemoteCanvasItem("center_btn", "Keyboard", RemoteGridEngine.NAV_KEYBOARD, "keyboard", row = 3, col = 0, colSpan = 4),
            RemoteCanvasItem("right_btn", "Apps", RemoteGridEngine.NAV_APPS, "apps", row = 4, col = 0, colSpan = 4),
        )
        val droppedCenter = RemoteGridEngine.moveOrInsert(dpadAndCustomBottom, "center_btn", targetRow = 3, targetCol = 4, pointerCenterCol = 6.0f)
        val droppedRight = RemoteGridEngine.moveOrInsert(droppedCenter, "right_btn", targetRow = 4, targetCol = 8, pointerCenterCol = 10.0f)
        assertEquals(4, droppedRight.first { it.id == "center_btn" }.col)
        assertEquals(8, droppedRight.first { it.id == "right_btn" }.col)

        val quadAdjusted = RemoteGridEngine.adjustBottomControlsForDPadStyle(
            items = droppedRight,
            dPadStyle = DPadStyle.QUAD_CORNER,
            cornerButtons = QuadCornerButton.defaults(),
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(quadAdjusted))
        assertEquals(4, quadAdjusted.first { it.id == "center_btn" }.col)
        assertEquals(8, quadAdjusted.first { it.id == "right_btn" }.col)

        // 1-subcolumn horizontal nudge glides cleanly across empty gap without jumping
        var nudged = RemoteGridEngine.nudge(quadAdjusted, "center_btn", dRow = 0, dCol = 1)
        assertEquals(5, nudged.first { it.id == "center_btn" }.col)
        nudged = RemoteGridEngine.nudge(nudged, "center_btn", dRow = 0, dCol = -1)
        assertEquals(4, nudged.first { it.id == "center_btn" }.col)
    }

    @Test
    fun `dpad shrinks to 9 or 8 cols and shares exact same rows beside vertical vol rocker cleanly`() {
        val classic = RemoteGridEngine.itemsForModel(RemoteScreenModel.CLASSIC_TV)
        val dpad = classic.first { it.action == RemoteGridEngine.NAV_DPAD }
        val vol = classic.first { it.action == RemoteGridEngine.NAV_VOL_ROCKER }

        // Shrink D-Pad from 12 to 9 subcolumns (cols 0..8)
        var grid = RemoteGridEngine.resizeItem(classic, dpad.id, newColSpan = 9, newRowSpan = dpad.rowSpan)
        assertFalse(RemoteGridEngine.hasAnyOverlap(grid))
        val shrunkDpad = grid.first { it.id == dpad.id }
        assertEquals(9, shrunkDpad.colSpan)
        assertEquals(0, shrunkDpad.col)

        // Convert Vol rocker to Vertical (3 cols x 2 rows) and place right beside D-Pad at (row = dpad.row, col = 9)
        grid = RemoteGridEngine.setItemOrientation(grid, vol.id, RemoteButtonOrientation.VERTICAL)
        val verticalVol = grid.first { it.id == vol.id }
        assertEquals(3, verticalVol.colSpan)
        assertTrue(verticalVol.rowSpan >= 2)

        val sideBySide = RemoteGridEngine.moveOrInsert(
            items = grid,
            itemId = vol.id,
            targetRow = shrunkDpad.row,
            targetCol = 9,
            pointerCenterCol = 10.5f,
        )
        assertFalse("D-Pad (9 cols) beside vertical VOL (3 cols) must have zero overlaps", RemoteGridEngine.hasAnyOverlap(sideBySide))
        val placedDpad = sideBySide.first { it.id == dpad.id }
        val placedVol = sideBySide.first { it.id == vol.id }
        assertEquals(placedDpad.row, placedVol.row)
        assertEquals(0, placedDpad.col)
        assertEquals(9, placedDpad.colSpan)
        assertEquals(9, placedVol.col)
        assertEquals(3, placedVol.colSpan)

        // Dragging an overlapping 3-col rocker slightly over the D-Pad right edge snaps cleanly into cols 9..11
        val snappedSide = RemoteGridEngine.moveOrInsert(
            items = grid,
            itemId = vol.id,
            targetRow = shrunkDpad.row,
            targetCol = 8, // overlaps D-Pad by 1 col while pointer is on the right side
            pointerCenterCol = 10.0f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(snappedSide))
        assertEquals(shrunkDpad.row, snappedSide.first { it.id == vol.id }.row)
        assertEquals(9, snappedSide.first { it.id == vol.id }.col)

        // Nudge Vol left over D-Pad swaps D-Pad (right) and Vol (left) cleanly without overlap
        val swappedLeft = RemoteGridEngine.nudge(sideBySide, vol.id, dRow = 0, dCol = -1)
        assertFalse(RemoteGridEngine.hasAnyOverlap(swappedLeft))
        assertEquals(0, swappedLeft.first { it.id == vol.id }.col)
        assertEquals(3, swappedLeft.first { it.id == dpad.id }.col)

        // Also verify D-Pad shrinks cleanly to 8 subcolumns
        val eightColDpad = RemoteGridEngine.resizeItem(sideBySide, dpad.id, newColSpan = 8, newRowSpan = dpad.rowSpan)
        assertFalse(RemoteGridEngine.hasAnyOverlap(eightColDpad))
        assertEquals(8, eightColDpad.first { it.id == dpad.id }.colSpan)
    }

    @Test
    fun `dpad beside swipe drags freely past lower rows and up to top with zero overlaps`() {
        val layout = listOf(
            RemoteCanvasItem("power", "Power", "CMD:POWER", "power", row = 0, col = 0, colSpan = 4),
            RemoteCanvasItem("source", "Source", "CMD:INPUT", "input", row = 0, col = 8, colSpan = 4),
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 2, col = 0, colSpan = 8, rowSpan = 4, heightDp = 188f),
            RemoteCanvasItem("swipe", "Swipe", RemoteGridEngine.NAV_TRACKPAD, "touch", row = 2, col = 8, colSpan = 4, rowSpan = 3),
            RemoteCanvasItem("touchpad", "Touchpad", RemoteGridEngine.NAV_TOUCHPAD, "touch", row = 6, col = 0, colSpan = 6),
            RemoteCanvasItem("youtube", "YouTube", "APP:youtube", "youtube", row = 6, col = 6, colSpan = 6),
            RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 7, col = 0, colSpan = 4),
            RemoteCanvasItem("home", "Home", "CMD:HOME", "home", row = 7, col = 4, colSpan = 4),
            RemoteCanvasItem("mic", "Mic", RemoteGridEngine.NAV_VOICE, "mic", row = 7, col = 8, colSpan = 4),
            RemoteCanvasItem("mute", "Mute", "CMD:MUTE", "mute", row = 8, col = 0, colSpan = 4),
            RemoteCanvasItem("play", "Play", "CMD:PLAY_PAUSE", "play", row = 8, col = 4, colSpan = 4),
            RemoteCanvasItem("vol", "VOL", RemoteGridEngine.NAV_VOL_ROCKER, "vol", row = 8, col = 8, colSpan = 4),
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(layout))

        // Drag D-Pad down onto row 6 (Touchpad | YouTube band)
        val planDown6 = RemoteGridEngine.planDragDrop(layout, "dpad", targetRow = 6, targetCol = 0, pointerCenterCol = 4.0f)
        assertTrue("Expected non-NoChange plan when dragging D-Pad down to row 6, got $planDown6", planDown6 !is RemoteGridEngine.DragDropPlan.NoChange)
        val movedDown6 = RemoteGridEngine.moveOrInsert(layout, "dpad", targetRow = 6, targetCol = 0, pointerCenterCol = 4.0f)
        assertFalse("Zero overlaps after dragging D-Pad down to row 6", RemoteGridEngine.hasAnyOverlap(movedDown6))
        assertTrue("All items must stay row >= 0", movedDown6.all { it.row >= 0 })
        assertTrue("D-Pad must move down past row 2", movedDown6.first { it.id == "dpad" }.row > 2)

        // Drag D-Pad straight past Mute | Play | VOL (row 9)
        val planPastBottom = RemoteGridEngine.planDragDrop(layout, "dpad", targetRow = 9, targetCol = 0, pointerCenterCol = 4.0f)
        assertTrue("Expected non-NoChange plan when dragging D-Pad past bottom row, got $planPastBottom", planPastBottom !is RemoteGridEngine.DragDropPlan.NoChange)
        val movedPastBottom = RemoteGridEngine.moveOrInsert(layout, "dpad", targetRow = 9, targetCol = 0, pointerCenterCol = 4.0f)
        assertFalse("Zero overlaps after dragging D-Pad past bottom row", RemoteGridEngine.hasAnyOverlap(movedPastBottom))
        assertTrue("All items must stay row >= 0", movedPastBottom.all { it.row >= 0 })
        assertTrue("D-Pad must land below Mute/Play/VOL", movedPastBottom.first { it.id == "dpad" }.row >= 6)

        // Drag D-Pad up to row 0
        val planUp0 = RemoteGridEngine.planDragDrop(layout, "dpad", targetRow = 0, targetCol = 0, pointerCenterCol = 4.0f)
        assertTrue("Expected non-NoChange plan when dragging D-Pad up to row 0, got $planUp0", planUp0 !is RemoteGridEngine.DragDropPlan.NoChange)
        val movedUp0 = RemoteGridEngine.moveOrInsert(layout, "dpad", targetRow = 0, targetCol = 0, pointerCenterCol = 4.0f)
        assertFalse("Zero overlaps after dragging D-Pad up to row 0", RemoteGridEngine.hasAnyOverlap(movedUp0))
        assertTrue("All items must stay row >= 0", movedUp0.all { it.row >= 0 })
        assertEquals(0, movedUp0.first { it.id == "dpad" }.row)
    }

    @Test
    fun `unequal width dpad and swipe swap horizontally both ways and align left center right exactly`() {
        val layout = listOf(
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 2, col = 0, colSpan = 8, rowSpan = 4, heightDp = 188f),
            RemoteCanvasItem("swipe", "Swipe", RemoteGridEngine.NAV_TRACKPAD, "touch", row = 2, col = 8, colSpan = 4, rowSpan = 3),
            RemoteCanvasItem("solo", "Apps", RemoteGridEngine.NAV_APPS, "apps", row = 7, col = 0, colSpan = 4),
        )

        // Drag D-Pad (col=0, span=8) right onto Swipe (col=8, span=4)
        val planRight = RemoteGridEngine.planDragDrop(layout, "dpad", targetRow = 2, targetCol = 4, pointerCenterCol = 8.5f)
        assertTrue("Expected non-NoChange plan when swapping D-Pad right with Swipe, got $planRight", planRight !is RemoteGridEngine.DragDropPlan.NoChange)
        val swappedRight = RemoteGridEngine.moveOrInsert(layout, "dpad", targetRow = 2, targetCol = 4, pointerCenterCol = 8.5f)
        assertFalse("Zero overlaps after swapping D-Pad right with Swipe", RemoteGridEngine.hasAnyOverlap(swappedRight))
        assertEquals(4, swappedRight.first { it.id == "dpad" }.col)
        assertEquals(0, swappedRight.first { it.id == "swipe" }.col)

        // Drag D-Pad (col=4, span=8) back left onto Swipe (col=0, span=4)
        val planLeft = RemoteGridEngine.planDragDrop(swappedRight, "dpad", targetRow = 2, targetCol = 0, pointerCenterCol = 3.5f)
        assertTrue("Expected non-NoChange plan when swapping D-Pad left with Swipe, got $planLeft", planLeft !is RemoteGridEngine.DragDropPlan.NoChange)
        val swappedLeft = RemoteGridEngine.moveOrInsert(swappedRight, "dpad", targetRow = 2, targetCol = 0, pointerCenterCol = 3.5f)
        assertFalse("Zero overlaps after swapping D-Pad left with Swipe", RemoteGridEngine.hasAnyOverlap(swappedLeft))
        assertEquals(0, swappedLeft.first { it.id == "dpad" }.col)
        assertEquals(8, swappedLeft.first { it.id == "swipe" }.col)

        // Verify exact Left / Center / Right alignment math for solo 4-col item and 8-col D-Pad
        val soloCenter = RemoteGridEngine.alignItem(layout, "solo", RemoteGridHorizontalAlign.CENTER)
        assertEquals(4, soloCenter.first { it.id == "solo" }.col) // (12 - 4) / 2
        val soloRight = RemoteGridEngine.alignItem(soloCenter, "solo", RemoteGridHorizontalAlign.RIGHT)
        assertEquals(8, soloRight.first { it.id == "solo" }.col) // 12 - 4
        val soloLeft = RemoteGridEngine.alignItem(soloRight, "solo", RemoteGridHorizontalAlign.LEFT)
        assertEquals(0, soloLeft.first { it.id == "solo" }.col)

        val dpadOnly = listOf(layout.first { it.id == "dpad" })
        assertEquals(0, RemoteGridEngine.alignItem(dpadOnly, "dpad", RemoteGridHorizontalAlign.LEFT).first().col)
        assertEquals(2, RemoteGridEngine.alignItem(dpadOnly, "dpad", RemoteGridHorizontalAlign.CENTER).first().col) // (12 - 8) / 2
        assertEquals(4, RemoteGridEngine.alignItem(dpadOnly, "dpad", RemoteGridHorizontalAlign.RIGHT).first().col) // 12 - 8
    }

    @Test
    fun `dpad and vertical vol place cleanly side by side on row 2 in both directions without vertical kick`() {
        // Case 1: VOL at (row=2, col=0, 3x2), D-Pad starts below at (row=4, col=0, 8x3)
        val volFirstLayout = listOf(
            RemoteCanvasItem("power", "Power", "CMD:POWER", "power", row = 0, col = 0, colSpan = 4),
            RemoteCanvasItem("vol", "VOL", RemoteGridEngine.NAV_VOL_ROCKER_VERT, "vol", row = 2, col = 0, colSpan = 3, rowSpan = 2),
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 4, col = 0, colSpan = 8, rowSpan = 3, heightDp = 188f),
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(volFirstLayout))

        // Exact drop: D-Pad (8x3) -> (row=2, col=3) right beside VOL (0..2)
        val exactPlan = RemoteGridEngine.planDragDrop(volFirstLayout, "dpad", targetRow = 2, targetCol = 3, pointerCenterCol = 7.0f)
        assertTrue("Expected FreeDrop(2, 3, 8), got $exactPlan", exactPlan is RemoteGridEngine.DragDropPlan.FreeDrop && exactPlan.row == 2 && exactPlan.col == 3)
        val exactDrop = RemoteGridEngine.moveOrInsert(volFirstLayout, "dpad", targetRow = 2, targetCol = 3, pointerCenterCol = 7.0f)
        assertFalse(RemoteGridEngine.hasAnyOverlap(exactDrop))
        assertEquals(2, exactDrop.first { it.id == "vol" }.row)
        assertEquals(0, exactDrop.first { it.id == "vol" }.col)
        assertEquals(2, exactDrop.first { it.id == "dpad" }.row)
        assertEquals(3, exactDrop.first { it.id == "dpad" }.col)

        // Slight overlap drop onto right side of VOL: D-Pad (8x3) -> (row=2, col=2, center=6.0)
        // Must snap cleanly to (row=2, col=3) beside VOL without kicking VOL to another row!
        val overlapPlan = RemoteGridEngine.planDragDrop(volFirstLayout, "dpad", targetRow = 2, targetCol = 2, pointerCenterCol = 6.0f)
        assertTrue("Expected FreeDrop(2, 3, 8) snapping beside VOL, got $overlapPlan", overlapPlan is RemoteGridEngine.DragDropPlan.FreeDrop && overlapPlan.row == 2 && overlapPlan.col == 3)
        val overlapDrop = RemoteGridEngine.moveOrInsert(volFirstLayout, "dpad", targetRow = 2, targetCol = 2, pointerCenterCol = 6.0f)
        assertFalse(RemoteGridEngine.hasAnyOverlap(overlapDrop))
        assertEquals(2, overlapDrop.first { it.id == "vol" }.row)
        assertEquals(0, overlapDrop.first { it.id == "vol" }.col)
        assertEquals(2, overlapDrop.first { it.id == "dpad" }.row)
        assertEquals(3, overlapDrop.first { it.id == "dpad" }.col)

        // Case 2: D-Pad at (row=2, col=3, 8x3), VOL starts at (row=0, col=0, 3x2) -> drag VOL to (row=2, col=0)
        val dpadFirstLayout = listOf(
            RemoteCanvasItem("vol", "VOL", RemoteGridEngine.NAV_VOL_ROCKER_VERT, "vol", row = 0, col = 0, colSpan = 3, rowSpan = 2),
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 2, col = 3, colSpan = 8, rowSpan = 3, heightDp = 188f),
        )
        val volDropExact = RemoteGridEngine.moveOrInsert(dpadFirstLayout, "vol", targetRow = 2, targetCol = 0, pointerCenterCol = 1.5f)
        assertFalse(RemoteGridEngine.hasAnyOverlap(volDropExact))
        assertEquals(2, volDropExact.first { it.id == "vol" }.row)
        assertEquals(0, volDropExact.first { it.id == "vol" }.col)
        assertEquals(2, volDropExact.first { it.id == "dpad" }.row)
        assertEquals(3, volDropExact.first { it.id == "dpad" }.col)

        // Case 3: Centered D-Pad at (row=2, col=2, 8x3), VOL starts at (row=0, col=0, 3x2) -> drag VOL to (row=2, col=0)
        // Must shift D-Pad 1 col right to col=3 (SideBySide) so BOTH stay on row=2!
        val centeredDpadLayout = listOf(
            RemoteCanvasItem("vol", "VOL", RemoteGridEngine.NAV_VOL_ROCKER_VERT, "vol", row = 0, col = 0, colSpan = 3, rowSpan = 2),
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 2, col = 2, colSpan = 8, rowSpan = 3, heightDp = 188f),
        )
        val sidePlan = RemoteGridEngine.planDragDrop(centeredDpadLayout, "vol", targetRow = 2, targetCol = 0, pointerCenterCol = 1.5f)
        assertTrue("Expected SideBySide plan shifting centered D-Pad right, got $sidePlan", sidePlan is RemoteGridEngine.DragDropPlan.SideBySide && sidePlan.row == 2 && sidePlan.col == 0)
        val sideDrop = RemoteGridEngine.moveOrInsert(centeredDpadLayout, "vol", targetRow = 2, targetCol = 0, pointerCenterCol = 1.5f)
        assertFalse(RemoteGridEngine.hasAnyOverlap(sideDrop))
        assertEquals(2, sideDrop.first { it.id == "vol" }.row)
        assertEquals(0, sideDrop.first { it.id == "vol" }.col)
        assertEquals(2, sideDrop.first { it.id == "dpad" }.row)
        assertEquals(3, sideDrop.first { it.id == "dpad" }.col)
    }

    @Test
    fun `regular 1x1 and 2x1 chips stay on exact same row beside each other and beside dpad when sum fits in 12`() {
        val base = listOf(
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 2, col = 0, colSpan = 8, rowSpan = 3, heightDp = 188f),
            RemoteCanvasItem("chipA", "BT", RemoteGridEngine.BAR_TRANSPORT_BT, "bt", row = 2, col = 8, colSpan = 2, rowSpan = 1),
            RemoteCanvasItem("chipB", "Wi-Fi", RemoteGridEngine.BAR_TRANSPORT_WIFI, "wifi", row = 5, col = 0, colSpan = 2, rowSpan = 1),
            RemoteCanvasItem("chipC", "Back", "CMD:BACK", "back", row = 6, col = 0, colSpan = 2, rowSpan = 1),
            RemoteCanvasItem("chipD", "Home", "CMD:HOME", "home", row = 6, col = 3, colSpan = 2, rowSpan = 1),
            RemoteCanvasItem("chipE", "Mic", RemoteGridEngine.NAV_VOICE, "mic", row = 7, col = 0, colSpan = 2, rowSpan = 1),
        )

        // Drag chipB (2x1) beside D-Pad (8) and chipA (2) at (row=2, col=9) overlapping chipA by 1 col:
        // Total width = 8 + 2 + 2 = 12 -> must snap cleanly to col=10 on row=2 without pushing anything vertically!
        val withChipB = RemoteGridEngine.moveOrInsert(base, "chipB", targetRow = 2, targetCol = 9, pointerCenterCol = 10.0f)
        assertFalse(RemoteGridEngine.hasAnyOverlap(withChipB))
        assertEquals(2, withChipB.first { it.id == "dpad" }.row)
        assertEquals(0, withChipB.first { it.id == "dpad" }.col)
        assertEquals(2, withChipB.first { it.id == "chipA" }.row)
        assertEquals(8, withChipB.first { it.id == "chipA" }.col)
        assertEquals(2, withChipB.first { it.id == "chipB" }.row)
        assertEquals(10, withChipB.first { it.id == "chipB" }.col)

        // Drag chipB (2x1) to (row=2, col=8) when chipA sits at (row=2, col=9): must push chipA horizontally to col=10
        val shiftedOnDpadRow = RemoteGridEngine.moveOrInsert(
            base.map { if (it.id == "chipA") it.copy(col = 9) else it },
            itemId = "chipB",
            targetRow = 2,
            targetCol = 8,
            pointerCenterCol = 8.5f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(shiftedOnDpadRow))
        assertEquals(2, shiftedOnDpadRow.first { it.id == "dpad" }.row)
        assertEquals(2, shiftedOnDpadRow.first { it.id == "chipA" }.row)
        assertEquals(2, shiftedOnDpadRow.first { it.id == "chipB" }.row)

        // Drag chipE (2x1) onto row 6 beside chipC (0..1) and chipD (3..4) at col=5 -> all 3 stay on row=6!
        val chipsTogether = RemoteGridEngine.moveOrInsert(withChipB, "chipE", targetRow = 6, targetCol = 5, pointerCenterCol = 6.0f)
        assertFalse(RemoteGridEngine.hasAnyOverlap(chipsTogether))
        assertEquals(6, chipsTogether.first { it.id == "chipC" }.row)
        assertEquals(6, chipsTogether.first { it.id == "chipD" }.row)
        assertEquals(6, chipsTogether.first { it.id == "chipE" }.row)
        assertEquals(5, chipsTogether.first { it.id == "chipE" }.col)
    }
}
