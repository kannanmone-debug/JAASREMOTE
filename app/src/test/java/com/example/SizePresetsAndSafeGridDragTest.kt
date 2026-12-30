package com.example

import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteButtonSizePreset
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SizePresetsAndSafeGridDragTest {

    @Test
    fun regularButton_staysLockedTo52dp_acrossSmallMediumWide_andRejectsTallOrLarge() {
        val base = listOf(
            RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 0, col = 0, colSpan = 6, heightDp = 52f),
        )

        val small = RemoteGridEngine.applySizePreset(base, "back", RemoteButtonSizePreset.SMALL).first()
        assertEquals(3, small.colSpan)
        assertEquals(1, small.rowSpan)
        assertEquals(52f, small.heightDp, 0.001f)
        assertEquals(1.0f, small.overallScale, 0.001f)

        val medium = RemoteGridEngine.applySizePreset(listOf(small), "back", RemoteButtonSizePreset.MEDIUM).first()
        assertEquals(6, medium.colSpan)
        assertEquals(1, medium.rowSpan)
        assertEquals(52f, medium.heightDp, 0.001f)

        val wide = RemoteGridEngine.applySizePreset(listOf(medium), "back", RemoteButtonSizePreset.WIDE).first()
        assertEquals(12, wide.colSpan)
        assertEquals(1, wide.rowSpan)
        assertEquals(52f, wide.heightDp, 0.001f)

        // Regular button cannot be turned into Tall or Large presets
        assertEquals(wide, RemoteGridEngine.applySizePreset(listOf(wide), "back", RemoteButtonSizePreset.TALL).first())
        assertEquals(wide, RemoteGridEngine.applySizePreset(listOf(wide), "back", RemoteButtonSizePreset.LARGE).first())

        // Corner drag snapping also keeps regular button height locked to 52dp
        val snappedHalf = RemoteGridEngine.snapCornerResizeGrid(
            items = base,
            itemId = "back",
            rawColSpan = 7,
            rawHeightDp = 165f,
        ).first()
        assertEquals(6, snappedHalf.colSpan)
        assertEquals(1, snappedHalf.rowSpan)
        assertEquals(52f, snappedHalf.heightDp, 0.001f)

        val snappedThird = RemoteGridEngine.snapCornerResizeGrid(
            items = base,
            itemId = "back",
            rawColSpan = 5,
            rawHeightDp = 140f,
        ).first()
        assertEquals(4, snappedThird.colSpan)
        assertEquals(1, snappedThird.rowSpan)
        assertEquals(52f, snappedThird.heightDp, 0.001f)
    }

    @Test
    fun draggingBackNearTrackpadAndVerticalVol_neverInheritsTallHeight_norKicksVolOrShiftsTrackpad() {
        val layout = listOf(
            RemoteCanvasItem("yt", "YouTube", "APP:com.google.android.youtube.tv", "play", row = 0, col = 0, colSpan = 6, heightDp = 52f),
            RemoteCanvasItem("nf", "Netflix", "APP:com.netflix.ninja", "movie", row = 0, col = 6, colSpan = 6, heightDp = 52f),
            RemoteCanvasItem("pad", "Swipe", RemoteGridEngine.NAV_TRACKPAD, "dpad", row = 1, col = 0, colSpan = 9, rowSpan = 4, heightDp = 216f),
            RemoteCanvasItem("vol", "Vol", RemoteGridEngine.NAV_VOL_ROCKER_VERT, "vol_rocker", row = 1, col = 9, colSpan = 3, rowSpan = 4, heightDp = 165f, orientation = RemoteButtonOrientation.VERTICAL, shape = RemoteCanvasShape.PILL),
            RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 5, col = 0, colSpan = 6, heightDp = 52f),
            RemoteCanvasItem("home", "TV Home", "CMD:HOME", "home", row = 5, col = 6, colSpan = 6, heightDp = 52f),
        )

        val pad = layout.first { it.id == "pad" }
        val vol = layout.first { it.id == "vol" }
        assertFalse("Vertical VOL must never be eligible for neighbor size match", RemoteGridEngine.isEligibleForSizeMatch(vol))
        assertFalse("Trackpad must never be eligible for neighbor size match", RemoteGridEngine.isEligibleForSizeMatch(pad))

        // Drag Back onto vertical VOL's row/col (row=1, col=9)
        val movedOntoVol = RemoteGridEngine.moveOrInsert(
            items = layout,
            itemId = "back",
            targetRow = 1,
            targetCol = 9,
            pointerCenterCol = 10.5f,
        )
        assertFalse("Grid must have zero overlaps", RemoteGridEngine.hasAnyOverlap(movedOntoVol))

        val ytAfter = movedOntoVol.first { it.id == "yt" }
        val padAfter = movedOntoVol.first { it.id == "pad" }
        val volAfter = movedOntoVol.first { it.id == "vol" }
        val backAfter = movedOntoVol.first { it.id == "back" }

        // YouTube stays at row 0; VOL is NOT kicked next to YouTube; Trackpad is NOT shifted sideways
        assertEquals(0, ytAfter.row)
        assertEquals(0, padAfter.col)
        assertEquals(9, volAfter.col)
        assertEquals(padAfter.row, volAfter.row)
        assertTrue("VOL must stay below YouTube row", volAfter.row > ytAfter.row)

        // Running auto-match against VOL must leave Back locked at 52dp
        val matched = RemoteGridEngine.applyNeighborSizeAndShapeMatch(
            items = movedOntoVol,
            targetId = "back",
            neighborId = "vol",
            isFreeCanvas = false,
        ).first { it.id == "back" }
        assertEquals(52f, matched.heightDp, 0.001f)
        assertEquals(1, matched.rowSpan)
        assertEquals(backAfter.heightDp, matched.heightDp, 0.001f)

        // Straddling Trackpad + VOL also inserts cleanly strictly above/below without disturbing either
        val movedAcrossBoth = RemoteGridEngine.moveOrInsert(
            items = layout,
            itemId = "back",
            targetRow = 2,
            targetCol = 6,
            pointerCenterCol = 9.0f,
        )
        assertFalse(RemoteGridEngine.hasAnyOverlap(movedAcrossBoth))
        val pad2 = movedAcrossBoth.first { it.id == "pad" }
        val vol2 = movedAcrossBoth.first { it.id == "vol" }
        assertEquals(0, pad2.col)
        assertEquals(9, vol2.col)
        assertEquals(pad2.row, vol2.row)
    }

    @Test
    fun volumeTallPreset_andLargeWidgetPreset_keepBalancedProportions() {
        val volItems = listOf(
            RemoteCanvasItem("vol", "Vol", RemoteGridEngine.NAV_VOL_ROCKER, "vol_rocker", row = 0, col = 0, colSpan = 6, heightDp = 52f),
        )
        val tallVol = RemoteGridEngine.applySizePreset(volItems, "vol", RemoteButtonSizePreset.TALL).first()
        assertEquals(3, tallVol.colSpan)
        assertEquals(2, tallVol.rowSpan)
        assertEquals(112f, tallVol.heightDp, 0.001f)
        assertEquals(RemoteButtonOrientation.VERTICAL, tallVol.orientation)

        val dpadItems = listOf(
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 0, col = 0, colSpan = 12, rowSpan = 4, heightDp = 260f, overallScale = 1.4f),
        )
        val resetDpad = RemoteGridEngine.applySizePreset(dpadItems, "dpad", RemoteButtonSizePreset.LARGE).first()
        assertEquals(12, resetDpad.colSpan)
        assertEquals(4, resetDpad.rowSpan)
        assertEquals(220f, resetDpad.heightDp, 0.001f)
        assertEquals(1.0f, resetDpad.overallScale, 0.001f)
    }
}
