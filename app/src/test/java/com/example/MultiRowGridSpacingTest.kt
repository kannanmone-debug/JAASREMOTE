package com.example

import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteScreenModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiRowGridSpacingTest {

    @Test
    fun trackpadAndVolumeBand_matchesActualWidgetHeight_withoutInflatedPadding() {
        val gapDp = 12f
        val items = RemoteGridEngine.itemsForModel(RemoteScreenModel.APPLE_TV_TOUCH)
        val pad = items.first { it.action == RemoteGridEngine.NAV_TRACKPAD }

        // Even when buttonSizeScale is bumped up (which used to inflate 4 * BASE_ROW_DP * 1.25 + 36 = 296dp),
        // the Trackpad + vertical VOL band must stay exactly at the Trackpad's desired height (224dp).
        val heights = RemoteGridEngine.computeRowHeightsDp(
            items = items,
            gapDp = gapDp,
            buttonSizeScale = 1.25f,
            dpadScale = 1.0f,
        )
        val bandHeight = (pad.row until pad.row + pad.rowSpan)
            .sumOf { heights[it].toDouble() }
            .toFloat() + (pad.rowSpan - 1) * gapDp

        assertEquals(
            "Trackpad + VOL row band must hug actual widget height without extra vertical dead space",
            pad.heightDp,
            bandHeight,
            0.01f,
        )
    }

    @Test
    fun compactEmptyRows_removesPhantomGapsBeforeAndAfterTrackpad_forUniformVerticalRhythm() {
        val gapDp = 10f
        // Intentional phantom empty rows: row 1 (between YouTube and Trackpad) and row 6 (between Trackpad and Back/Home)
        val itemsWithGhostRows = listOf(
            RemoteCanvasItem("yt", "YouTube", "APP:com.google.android.youtube.tv", "play", row = 0, col = 0, colSpan = 6, heightDp = 50f),
            RemoteCanvasItem("nf", "Netflix", "APP:com.netflix.ninja", "movie", row = 0, col = 6, colSpan = 6, heightDp = 50f),
            // row 1 intentionally empty
            RemoteCanvasItem("pad", "Touchpad", RemoteGridEngine.NAV_TRACKPAD, "dpad", row = 2, col = 0, colSpan = 9, rowSpan = 4, heightDp = 210f),
            RemoteCanvasItem("vol_v", "Vol", RemoteGridEngine.NAV_VOL_ROCKER_VERT, "vol_rocker", row = 2, col = 9, colSpan = 3, rowSpan = 4, heightDp = 52f, orientation = RemoteButtonOrientation.VERTICAL, shape = RemoteCanvasShape.PILL),
            // row 6 intentionally empty
            RemoteCanvasItem("back", "Back", "CMD:BACK", "back", row = 7, col = 0, colSpan = 6, heightDp = 52f),
            RemoteCanvasItem("home", "TV Home", "CMD:HOME", "home", row = 7, col = 6, colSpan = 6, heightDp = 52f),
        )

        val compacted = RemoteGridEngine.compactEmptyRows(itemsWithGhostRows)
        val yt = compacted.first { it.id == "yt" }
        val pad = compacted.first { it.id == "pad" }
        val vol = compacted.first { it.id == "vol_v" }
        val back = compacted.first { it.id == "back" }

        assertEquals(0, yt.row)
        assertEquals(1, pad.row)
        assertEquals(1, vol.row)
        assertEquals(5, back.row)

        val heights = RemoteGridEngine.computeRowHeightsDp(compacted, gapDp = gapDp)
        assertEquals(6, heights.size)

        // Compute row band offsets matching FreeformRemoteEditor
        val offsets = FloatArray(heights.size)
        var acc = 0f
        for (r in heights.indices) {
            offsets[r] = acc
            acc += heights[r] + gapDp
        }

        val ytBottom = offsets[yt.row] + heights[yt.row]
        val padTop = offsets[pad.row]
        val padBottom = offsets[pad.row + pad.rowSpan - 1] + heights[pad.row + pad.rowSpan - 1]
        val backTop = offsets[back.row]

        assertEquals(gapDp, padTop - ytBottom, 0.01f)
        assertEquals(gapDp, backTop - padBottom, 0.01f)
        assertEquals(pad.heightDp, padBottom - padTop, 0.01f)
    }

    @Test
    fun dpadAndJoystickBands_smallerThanRowSpanBase_doNotInflate() {
        val gapDp = 12f
        val items = listOf(
            RemoteCanvasItem("dpad", "D-Pad", RemoteGridEngine.NAV_DPAD, "dpad", row = 0, col = 0, colSpan = 12, rowSpan = 4, heightDp = 188f),
            RemoteCanvasItem("joy", "Joystick", RemoteGridEngine.NAV_JOYSTICK, "gamepad", row = 4, col = 0, colSpan = 6, rowSpan = 3, heightDp = 156f),
        )
        val heights = RemoteGridEngine.computeRowHeightsDp(items, gapDp = gapDp)

        val dpadBandH = (0..3).sumOf { heights[it].toDouble() }.toFloat() + 3 * gapDp
        val joyBandH = (4..6).sumOf { heights[it].toDouble() }.toFloat() + 2 * gapDp

        assertEquals(188f, dpadBandH, 0.01f)
        assertEquals(156f, joyBandH, 0.01f)
    }

    @Test
    fun freeCanvasSeed_preservesIntentionalFreeYPositions() {
        val items = listOf(
            RemoteCanvasItem(
                id = "yt",
                label = "YouTube",
                action = "APP:com.google.android.youtube.tv",
                iconKey = "play",
                row = 0,
                col = 0,
                colSpan = 6,
                freeXdp = 0f,
                freeYdp = 24f,
                freeWidthDp = 160f,
                freeHeightDp = 52f,
            ),
            RemoteCanvasItem(
                id = "pad",
                label = "Trackpad",
                action = RemoteGridEngine.NAV_TRACKPAD,
                iconKey = "dpad",
                row = 1,
                col = 0,
                colSpan = 9,
                rowSpan = 4,
                heightDp = 200f,
                freeXdp = 0f,
                freeYdp = 180f, // Intentional user-placed gap in Free Canvas
                freeWidthDp = 250f,
                freeHeightDp = 200f,
            ),
        )

        val seeded = RemoteGridEngine.seedFreePositionsFromGrid(items, canvasWidthDp = 360f, gapDp = 10f)
        val padFreeY = seeded.first { it.id == "pad" }.freeYdp ?: -1f
        assertEquals(24f, seeded.first { it.id == "yt" }.freeYdp ?: -1f, 0.001f)
        assertEquals(180f, padFreeY, 0.001f)
        assertTrue(padFreeY > 150f) // intentional gap intact
    }
}
