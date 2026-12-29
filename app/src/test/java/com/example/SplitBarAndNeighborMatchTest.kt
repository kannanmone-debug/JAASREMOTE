package com.example

import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.VolumeControlStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitBarAndNeighborMatchTest {

    @Test
    fun splitTopBarButtonsUnlockAllShapesAndIndependentHorizontalVerticalResize() {
        val bt = RemoteCanvasItem(
            id = "split_bar_bt",
            label = "BT",
            action = RemoteGridEngine.BAR_TRANSPORT_BT,
            iconKey = "bluetooth",
            row = 0,
            col = 0,
            colSpan = 4,
            shape = RemoteCanvasShape.CIRCLE,
            freeXdp = 0f,
            freeYdp = 0f,
            freeWidthDp = 64f,
            freeHeightDp = 48f,
        )
        val remoteTab = RemoteCanvasItem(
            id = "split_mode_remote",
            label = "Remote",
            action = RemoteGridEngine.BAR_MODE_REMOTE,
            iconKey = "remote",
            row = 1,
            col = 0,
            colSpan = 4,
            shape = RemoteCanvasShape.PILL,
            freeXdp = 0f,
            freeYdp = 60f,
            freeWidthDp = 80f,
            freeHeightDp = 44f,
        )
        assertFalse(RemoteGridEngine.isSquareLocked(bt))
        assertFalse(RemoteGridEngine.isSquareLocked(remoteTab))

        // Every RemoteCanvasShape can be applied without forcing 1:1
        RemoteCanvasShape.entries.forEach { shape ->
            val shaped = bt.copy(shape = shape)
            assertFalse(RemoteGridEngine.isSquareLocked(shaped))
            val wide = RemoteGridEngine.resizeFreeItem(
                items = listOf(shaped),
                itemId = shaped.id,
                newWidthDp = 148f,
                newHeightDp = 46f,
                canvasWidthDp = 360f,
            ).first()
            assertEquals(148f, wide.freeWidthDp ?: -1f, 0.001f)
            assertEquals(46f, wide.freeHeightDp ?: -1f, 0.001f)
        }
    }

    @Test
    fun resizeBoundsClampRegularAndSplitButtonsWhilePreservingDpadLimits() {
        val btn = RemoteCanvasItem(
            id = "split_bar_wifi",
            label = "Wi-Fi",
            action = RemoteGridEngine.BAR_TRANSPORT_WIFI,
            iconKey = "wifi",
            row = 0,
            col = 0,
            colSpan = 4,
            shape = RemoteCanvasShape.PILL,
            freeXdp = 0f,
            freeYdp = 0f,
            freeWidthDp = 80f,
            freeHeightDp = 48f,
        )
        val dpad = RemoteCanvasItem(
            id = "dpad",
            label = "D-Pad",
            action = RemoteGridEngine.NAV_DPAD,
            iconKey = "dpad",
            row = 2,
            col = 3,
            colSpan = 6,
            rowSpan = 3,
            freeXdp = 40f,
            freeYdp = 140f,
            freeWidthDp = 220f,
            freeHeightDp = 220f,
        )
        val shrunk = RemoteGridEngine.resizeFreeItem(
            items = listOf(btn),
            itemId = btn.id,
            newWidthDp = 12f,
            newHeightDp = 10f,
            canvasWidthDp = 420f,
        ).first()
        assertEquals(40f, shrunk.freeWidthDp ?: -1f, 0.001f)
        assertEquals(34f, shrunk.freeHeightDp ?: -1f, 0.001f)

        val grown = RemoteGridEngine.resizeFreeItem(
            items = listOf(btn),
            itemId = btn.id,
            newWidthDp = 500f,
            newHeightDp = 400f,
            canvasWidthDp = 420f,
        ).first()
        assertEquals(320f, grown.freeWidthDp ?: -1f, 0.001f)
        assertEquals(180f, grown.freeHeightDp ?: -1f, 0.001f)

        // D-Pad retains larger square limit (> 180dp)
        val bigDpad = RemoteGridEngine.resizeFreeItem(
            items = listOf(dpad),
            itemId = dpad.id,
            newWidthDp = 300f,
            newHeightDp = 300f,
            canvasWidthDp = 420f,
        ).first()
        assertEquals(300f, bigDpad.freeWidthDp ?: -1f, 0.001f)
        assertEquals(300f, bigDpad.freeHeightDp ?: -1f, 0.001f)
        assertTrue(RemoteGridEngine.isSquareLocked(bigDpad))
    }

    @Test
    fun neighborAutoMatchAndOneTapCopyWorkAndExcludeSpecialWidgets() {
        val anchor = RemoteCanvasItem(
            id = "btn_a",
            label = "Home",
            action = "CMD:HOME",
            iconKey = "home",
            row = 1,
            col = 0,
            colSpan = 4,
            heightDp = 54f,
            shape = RemoteCanvasShape.PILL,
            cornerRadiusDp = 24f,
            freeXdp = 0f,
            freeYdp = 60f,
            freeWidthDp = 96f,
            freeHeightDp = 54f,
        )
        val closeButton = RemoteCanvasItem(
            id = "btn_b",
            label = "Back",
            action = "CMD:BACK",
            iconKey = "back",
            row = 1,
            col = 4,
            colSpan = 4,
            heightDp = 42f,
            shape = RemoteCanvasShape.SQUARE,
            cornerRadiusDp = 6f,
            freeXdp = 104f,
            freeYdp = 64f,
            freeWidthDp = 84f, // within 35% of 96f
            freeHeightDp = 42f,
        )
        val wideButton = RemoteCanvasItem(
            id = "btn_c",
            label = "Search",
            action = "CMD:SEARCH",
            iconKey = "search",
            row = 1,
            col = 4,
            colSpan = 8,
            heightDp = 40f,
            shape = RemoteCanvasShape.SQUARE,
            cornerRadiusDp = 6f,
            freeXdp = 104f,
            freeYdp = 64f,
            freeWidthDp = 200f, // > 35% wider than 96f
            freeHeightDp = 40f,
        )
        val dpad = RemoteCanvasItem(
            id = "dpad",
            label = "D-Pad",
            action = RemoteGridEngine.NAV_DPAD,
            iconKey = "dpad",
            row = 1,
            col = 6,
            colSpan = 6,
            rowSpan = 3,
            freeXdp = 120f,
            freeYdp = 60f,
            freeWidthDp = 200f,
            freeHeightDp = 200f,
        )
        val gearDial = RemoteCanvasItem(
            id = "gear_vol",
            label = "VOL",
            action = RemoteGridEngine.NAV_VOL_ROCKER,
            iconKey = "vol",
            volumeStyle = VolumeControlStyle.GEAR_DIAL,
            row = 1,
            col = 8,
            colSpan = 4,
            freeXdp = 220f,
            freeYdp = 60f,
            freeWidthDp = 88f,
            freeHeightDp = 88f,
        )

        // Snap guide surfaces live size-match hint when autoMatchSize=true
        val snapOn = RemoteGridEngine.snapFreePositionWithGuides(
            items = listOf(anchor, closeButton),
            movingId = "btn_b",
            rawXdp = 106f,
            rawYdp = 60f,
            widthDp = 84f,
            heightDp = 42f,
            autoMatchSize = true,
        )
        assertEquals("btn_a", snapOn.guides.matchedNeighborId)
        assertNotNull(snapOn.guides.sizeMatchLabel)

        val snapOff = RemoteGridEngine.snapFreePositionWithGuides(
            items = listOf(anchor, closeButton),
            movingId = "btn_b",
            rawXdp = 106f,
            rawYdp = 60f,
            widthDp = 84f,
            heightDp = 42f,
            autoMatchSize = false,
        )
        assertNull(snapOff.guides.matchedNeighborId)
        assertNull(snapOff.guides.sizeMatchLabel)

        // Close neighbor matches height, width, AND shape
        val autoClose = RemoteGridEngine.applyNeighborSizeAndShapeMatch(
            items = listOf(anchor, closeButton),
            targetId = "btn_b",
            neighborId = "btn_a",
            isFreeCanvas = true,
        ).first { it.id == "btn_b" }
        assertEquals(96f, autoClose.freeWidthDp ?: -1f, 0.001f)
        assertEquals(54f, autoClose.freeHeightDp ?: -1f, 0.001f)
        assertEquals(RemoteCanvasShape.PILL, autoClose.shape)

        // Far-apart width matches height only, keeping original width & shape
        val autoWide = RemoteGridEngine.applyNeighborSizeAndShapeMatch(
            items = listOf(anchor, wideButton),
            targetId = "btn_c",
            neighborId = "btn_a",
            isFreeCanvas = true,
        ).first { it.id == "btn_c" }
        assertEquals(200f, autoWide.freeWidthDp ?: -1f, 0.001f)
        assertEquals(54f, autoWide.freeHeightDp ?: -1f, 0.001f)
        assertEquals(RemoteCanvasShape.SQUARE, autoWide.shape)

        // One-tap copy copies exact width, height, and shape even when far apart
        val copied = RemoteGridEngine.copyNeighborSizeAndShape(
            items = listOf(anchor, wideButton),
            targetId = "btn_c",
            neighborId = "btn_a",
            isFreeCanvas = true,
        ).first { it.id == "btn_c" }
        assertEquals(96f, copied.freeWidthDp ?: -1f, 0.001f)
        assertEquals(54f, copied.freeHeightDp ?: -1f, 0.001f)
        assertEquals(RemoteCanvasShape.PILL, copied.shape)

        // Large special widgets (D-Pad, Gear Dial) are strictly excluded
        assertFalse(RemoteGridEngine.isEligibleForSizeMatch(dpad))
        assertFalse(RemoteGridEngine.isEligibleForSizeMatch(gearDial))
        val unchangedDpad = RemoteGridEngine.applyNeighborSizeAndShapeMatch(
            items = listOf(anchor, dpad),
            targetId = "btn_a",
            neighborId = "dpad",
            isFreeCanvas = true,
        ).first { it.id == "btn_a" }
        assertEquals(anchor, unchangedDpad)
        val unchangedCopy = RemoteGridEngine.copyNeighborSizeAndShape(
            items = listOf(anchor, dpad),
            targetId = "dpad",
            neighborId = "btn_a",
            isFreeCanvas = true,
        ).first { it.id == "dpad" }
        assertEquals(dpad, unchangedCopy)
    }
}
