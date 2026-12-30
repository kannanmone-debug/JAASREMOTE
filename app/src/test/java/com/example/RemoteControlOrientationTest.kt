package com.example

import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.RemoteButtonOrientation
import com.example.jaasremote.domain.model.RemoteCanvasCodec
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteControlOrientation
import com.example.jaasremote.domain.model.RemoteGridEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemoteControlOrientationTest {

    @Test
    fun `orientation json round-trips and defaults missing or invalid values to horizontal`() {
        val vertical = RemoteCanvasItem(
            id = "yt_vert",
            label = "YouTube",
            action = "APP:com.google.android.youtube.tv",
            iconKey = "app",
            row = 0,
            col = 0,
            colSpan = 3,
            rowSpan = 2,
            heightDp = 112f,
            orientation = RemoteControlOrientation.VERTICAL,
        )
        val encoded = RemoteCanvasCodec.encode(listOf(vertical), CanvasLayoutMode.GRID)
        val decoded = RemoteCanvasCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals(RemoteButtonOrientation.VERTICAL, decoded.first().orientation)

        val missingOrientJson = """{"schema":3,"canvasMode":"GRID","items":[{"id":"ok","action":"CMD:OK","label":"OK","row":0,"col":0,"colSpan":6,"rowSpan":1}]}"""
        assertEquals(
            RemoteButtonOrientation.HORIZONTAL,
            RemoteCanvasCodec.decode(missingOrientJson).first().orientation,
        )

        val invalidOrientJson = """{"schema":3,"canvasMode":"GRID","items":[{"id":"ok","action":"CMD:OK","label":"OK","row":0,"col":0,"colSpan":6,"rowSpan":1,"orient":"DIAGONAL"}]}"""
        assertEquals(
            RemoteButtonOrientation.HORIZONTAL,
            RemoteCanvasCodec.decode(invalidOrientJson).first().orientation,
        )
    }

    @Test
    fun `regular button flips cleanly between 52dp horizontal and 112dp vertical`() {
        val btn = RemoteCanvasItem(
            id = "back_btn",
            label = "Back",
            action = "CMD:BACK",
            iconKey = "back",
            row = 0,
            col = 0,
            colSpan = 6,
            rowSpan = 1,
            heightDp = RemoteGridEngine.BASE_ROW_DP,
            orientation = RemoteControlOrientation.HORIZONTAL,
        )

        val vertical = RemoteGridEngine.setItemOrientation(
            items = listOf(btn),
            itemId = btn.id,
            targetOrientation = RemoteControlOrientation.VERTICAL,
        ).first()
        assertEquals(RemoteButtonOrientation.VERTICAL, vertical.orientation)
        assertEquals(3, vertical.colSpan)
        assertEquals(2, vertical.rowSpan)
        assertEquals(112f, vertical.heightDp, 0.01f)

        val backToHorizontal = RemoteGridEngine.setItemOrientation(
            items = listOf(vertical),
            itemId = btn.id,
            targetOrientation = RemoteControlOrientation.HORIZONTAL,
        ).first()
        assertEquals(RemoteButtonOrientation.HORIZONTAL, backToHorizontal.orientation)
        assertEquals(6, backToHorizontal.colSpan)
        assertEquals(1, backToHorizontal.rowSpan)
        assertEquals(RemoteGridEngine.BASE_ROW_DP, backToHorizontal.heightDp, 0.01f)
    }

    @Test
    fun `volume rocker flips cleanly and dpad trackpad joystick stay untouched`() {
        val vol = RemoteCanvasItem(
            id = "vol_1",
            label = "Volume",
            action = RemoteGridEngine.NAV_VOL_ROCKER,
            iconKey = "vol",
            row = 0,
            col = 0,
            colSpan = 6,
            rowSpan = 1,
            heightDp = RemoteGridEngine.BASE_ROW_DP,
            orientation = RemoteControlOrientation.HORIZONTAL,
        )
        val volVert = RemoteGridEngine.setItemOrientation(
            items = listOf(vol),
            itemId = vol.id,
            targetOrientation = RemoteControlOrientation.VERTICAL,
        ).first()
        assertEquals(RemoteButtonOrientation.VERTICAL, volVert.orientation)
        assertEquals(3, volVert.colSpan)
        assertEquals(2, volVert.rowSpan)
        assertEquals(112f, volVert.heightDp, 0.01f)

        val volHoriz = RemoteGridEngine.setItemOrientation(
            items = listOf(volVert),
            itemId = vol.id,
            targetOrientation = RemoteControlOrientation.HORIZONTAL,
        ).first()
        assertEquals(RemoteButtonOrientation.HORIZONTAL, volHoriz.orientation)
        assertEquals(6, volHoriz.colSpan)
        assertEquals(1, volHoriz.rowSpan)
        assertEquals(RemoteGridEngine.BASE_ROW_DP, volHoriz.heightDp, 0.01f)

        val pads = listOf(
            RemoteGridEngine.NAV_DPAD,
            RemoteGridEngine.NAV_TRACKPAD,
            RemoteGridEngine.NAV_JOYSTICK,
        ).mapIndexed { idx, action ->
            RemoteCanvasItem(
                id = "pad_$idx",
                label = "Pad $idx",
                action = action,
                iconKey = "dpad",
                row = idx * 4,
                col = 0,
                colSpan = 8,
                rowSpan = 3,
                heightDp = 180f,
                orientation = RemoteControlOrientation.HORIZONTAL,
            )
        }
        pads.forEach { pad ->
            val result = RemoteGridEngine.setItemOrientation(
                items = listOf(pad),
                itemId = pad.id,
                targetOrientation = RemoteControlOrientation.VERTICAL,
            ).first()
            assertEquals(pad, result)
        }
    }
}
