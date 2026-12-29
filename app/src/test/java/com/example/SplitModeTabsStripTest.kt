package com.example

import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.ModeTabBarConfig
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasLabelMode
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteMode
import com.example.jaasremote.ui.components.extractSplitModeItemsForDisplay
import com.example.jaasremote.ui.components.findTopHoistableSplitModeItems
import com.example.jaasremote.ui.components.modeForSplitAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitModeTabsStripTest {

    private fun splitItem(
        id: String,
        action: String,
        label: String,
        row: Int,
        col: Int,
        shape: RemoteCanvasShape = RemoteCanvasShape.PILL,
        hidden: Boolean = false,
    ) = RemoteCanvasItem(
        id = id,
        label = label,
        action = action,
        iconKey = "remote",
        row = row,
        col = col,
        colSpan = 4,
        rowSpan = 1,
        shape = shape,
        appearance = RemoteCanvasAppearance.LIQUID_GLASS,
        labelMode = RemoteCanvasLabelMode.ICON_AND_TEXT,
        isHidden = hidden,
    )

    @Test
    fun hoistsRowZeroSplitModeItemsInGridViewMode() {
        val cfg = ModeTabBarConfig(isSplit = true)
        val items = listOf(
            splitItem("m3", RemoteGridEngine.BAR_MODE_TOUCH, "Touch", row = 0, col = 8),
            splitItem("m1", RemoteGridEngine.BAR_MODE_REMOTE, "Remote", row = 0, col = 0),
            splitItem("m2", RemoteGridEngine.BAR_MODE_KEYS, "Keys", row = 0, col = 4),
        )
        val hoisted = findTopHoistableSplitModeItems(items, cfg, CanvasLayoutMode.GRID, isEditMode = false)
        assertEquals(listOf("m1", "m2", "m3"), hoisted.map { it.id })
    }

    @Test
    fun doesNotHoistInEditModeOrFreeCanvasOrNonRowZero() {
        val cfg = ModeTabBarConfig(isSplit = true)
        val rowZero = listOf(
            splitItem("m1", RemoteGridEngine.BAR_MODE_REMOTE, "Remote", row = 0, col = 0),
            splitItem("m2", RemoteGridEngine.BAR_MODE_KEYS, "Keys", row = 0, col = 4),
        )
        val rowOne = listOf(
            splitItem("m1", RemoteGridEngine.BAR_MODE_REMOTE, "Remote", row = 1, col = 0),
            splitItem("m2", RemoteGridEngine.BAR_MODE_KEYS, "Keys", row = 1, col = 4),
        )
        val mixedRows = listOf(
            splitItem("m1", RemoteGridEngine.BAR_MODE_REMOTE, "Remote", row = 0, col = 0),
            splitItem("m2", RemoteGridEngine.BAR_MODE_KEYS, "Keys", row = 2, col = 4),
        )
        assertTrue(findTopHoistableSplitModeItems(rowZero, cfg, CanvasLayoutMode.GRID, isEditMode = true).isEmpty())
        assertTrue(findTopHoistableSplitModeItems(rowZero, cfg, CanvasLayoutMode.FREE, isEditMode = false).isEmpty())
        assertTrue(findTopHoistableSplitModeItems(rowOne, cfg, CanvasLayoutMode.GRID, isEditMode = false).isEmpty())
        assertTrue(findTopHoistableSplitModeItems(mixedRows, cfg, CanvasLayoutMode.GRID, isEditMode = false).isEmpty())
        assertTrue(
            findTopHoistableSplitModeItems(
                rowZero,
                ModeTabBarConfig(isSplit = false),
                CanvasLayoutMode.GRID,
                isEditMode = false,
            ).isEmpty(),
        )
    }

    @Test
    fun extractsCustomizedSplitItemsAndSynthesizesWhenMissing() {
        val cfg = ModeTabBarConfig(isSplit = true)
        val customItems = listOf(
            splitItem("custom_t", RemoteGridEngine.BAR_MODE_TOUCH, "Touch", row = 1, col = 8, shape = RemoteCanvasShape.SQUIRCLE),
            splitItem("custom_r", RemoteGridEngine.BAR_MODE_REMOTE, "Remote", row = 1, col = 0, shape = RemoteCanvasShape.OVAL),
            splitItem("custom_h", RemoteGridEngine.BAR_MODE_MEDIA, "Media", row = 1, col = 4, hidden = true),
        )
        val extracted = extractSplitModeItemsForDisplay(
            items = customItems,
            modeTabBarConfig = cfg,
            showMediaTab = false,
            showNumpadTab = false,
            isGlassStyle = true,
        )
        assertEquals(listOf("custom_r", "custom_t"), extracted.map { it.id })
        assertEquals(RemoteCanvasShape.OVAL, extracted[0].shape)
        assertEquals(RemoteCanvasShape.SQUIRCLE, extracted[1].shape)

        val fallback = extractSplitModeItemsForDisplay(
            items = emptyList(),
            modeTabBarConfig = cfg,
            showMediaTab = false,
            showNumpadTab = false,
            isGlassStyle = false,
        )
        assertEquals(3, fallback.size)
        assertEquals(RemoteMode.REMOTE, modeForSplitAction(fallback[0].action))
        assertEquals(RemoteMode.KEYBOARD, modeForSplitAction(fallback[1].action))
        assertEquals(RemoteMode.TOUCHPAD, modeForSplitAction(fallback[2].action))
    }
}
