package com.example

import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.HapticIntensity
import com.example.jaasremote.domain.model.JoystickDirection
import com.example.jaasremote.domain.model.JoystickMath
import com.example.jaasremote.domain.model.JoystickMode
import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteCanvasCodec
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteCanvasShape
import com.example.jaasremote.domain.model.RemoteGridEngine
import com.example.jaasremote.domain.model.RemoteScreenModel
import com.example.jaasremote.domain.model.VolumeControlStyle
import com.example.jaasremote.domain.model.VolumeStepMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MegaControlsAndStylesTest {

    @Test
    fun allEnumsHaveExpectedCountsAndSafeDefaults() {
        assertEquals(5, VolumeControlStyle.entries.size)
        assertEquals(2, JoystickMode.entries.size)
        assertEquals(10, DPadStyle.entries.size)
        assertEquals(11, RemoteCanvasAppearance.entries.size)
        assertEquals(12, RemoteScreenModel.entries.size)
        assertEquals(3, HapticIntensity.entries.size)

        assertEquals(VolumeControlStyle.ROCKER, VolumeControlStyle.fromStored(null))
        assertEquals(VolumeControlStyle.ROCKER, VolumeControlStyle.fromStored("UNKNOWN"))
        assertEquals(JoystickMode.DPAD, JoystickMode.fromStored(null))
        assertEquals(JoystickMode.DPAD, JoystickMode.fromStored("BAD"))
        assertEquals(DPadStyle.CLASSIC_CIRCLE, DPadStyle.fromStored(null))
        assertEquals(DPadStyle.CLASSIC_CIRCLE, DPadStyle.fromStored("BAD"))
        assertEquals(RemoteCanvasAppearance.SOLID, RemoteCanvasAppearance.fromStored(null))
        assertEquals(RemoteCanvasAppearance.SOLID, RemoteCanvasAppearance.fromStored("BAD"))
        assertEquals(HapticIntensity.MEDIUM, HapticIntensity.fromStored(null))
        assertEquals(HapticIntensity.MEDIUM, HapticIntensity.fromStored("BAD"))

        VolumeControlStyle.entries.forEach { assertEquals(it, VolumeControlStyle.fromStored(it.name)) }
        JoystickMode.entries.forEach { assertEquals(it, JoystickMode.fromStored(it.name)) }
        DPadStyle.entries.forEach { assertEquals(it, DPadStyle.fromStored(it.name)) }
        RemoteCanvasAppearance.entries.forEach { assertEquals(it, RemoteCanvasAppearance.fromStored(it.name)) }
        HapticIntensity.entries.forEach { assertEquals(it, HapticIntensity.fromStored(it.name)) }
    }

    @Test
    fun codecRoundTripsNewStyleAndControlFieldsSafely() {
        val items = listOf(
            RemoteCanvasItem(
                id = "vol_gear",
                label = "Volume",
                action = RemoteGridEngine.NAV_VOL_ROCKER,
                iconKey = "vol_rocker",
                row = 0,
                col = 0,
                colSpan = 6,
                shape = RemoteCanvasShape.CIRCLE,
                appearance = RemoteCanvasAppearance.BRUSHED_METAL,
                volumeStyle = VolumeControlStyle.GEAR_DIAL,
            ),
            RemoteCanvasItem(
                id = "joy_mouse",
                label = "Joystick",
                action = RemoteGridEngine.NAV_JOYSTICK,
                iconKey = "gamepad",
                row = 0,
                col = 6,
                colSpan = 6,
                shape = RemoteCanvasShape.CIRCLE,
                appearance = RemoteCanvasAppearance.NEON_CYBER,
                joystickMode = JoystickMode.CURSOR,
            ),
        )
        val encoded = RemoteCanvasCodec.encode(items, CanvasLayoutMode.FREE)
        val decoded = RemoteCanvasCodec.decode(encoded)
        assertEquals(2, decoded.size)
        val decodedVol = decoded.first { it.id == "vol_gear" }
        val decodedJoy = decoded.first { it.id == "joy_mouse" }
        assertEquals(VolumeControlStyle.GEAR_DIAL, decodedVol.volumeStyle)
        assertEquals(RemoteCanvasAppearance.BRUSHED_METAL, decodedVol.appearance)
        assertEquals(JoystickMode.CURSOR, decodedJoy.joystickMode)
        assertEquals(RemoteCanvasAppearance.NEON_CYBER, decodedJoy.appearance)

        // Legacy payload missing volStyle/joyMode/new appearance decodes safely
        val legacyJson = """
            {"schema":3,"items":[{"id":"legacy_vol","label":"Vol","action":"NAV:VOL_ROCKER","iconKey":"vol_rocker","row":0,"col":0,"colSpan":6,"rowSpan":1,"appearance":"FUTURE_STYLE"}]}
        """.trimIndent()
        val legacyDecoded = RemoteCanvasCodec.decode(legacyJson)
        assertEquals(1, legacyDecoded.size)
        assertEquals(VolumeControlStyle.ROCKER, legacyDecoded.first().volumeStyle)
        assertEquals(JoystickMode.DPAD, legacyDecoded.first().joystickMode)
        assertEquals(RemoteCanvasAppearance.SOLID, legacyDecoded.first().appearance)
    }

    @Test
    fun volumeStepMathComputesSliderRotaryAndStepsAccurately() {
        assertEquals(5, VolumeStepMath.sliderDeltaSteps(0.25f, 0.50f, steps = 20))
        assertEquals(-4, VolumeStepMath.sliderDeltaSteps(0.60f, 0.40f, steps = 20))
        assertEquals(0, VolumeStepMath.sliderDeltaSteps(0.50f, 0.50f, steps = 20))

        // Wrap-around shortest angular delta
        assertEquals(20f, VolumeStepMath.shortestAngleDeltaDeg(170f, -170f), 0.01f)
        assertEquals(-20f, VolumeStepMath.shortestAngleDeltaDeg(-170f, 170f), 0.01f)

        val (notches, remainder) = VolumeStepMath.rotaryNotches(50f, degreesPerNotch = 22f)
        assertEquals(2, notches)
        assertEquals(6f, remainder, 0.01f)

        val (negNotches, negRem) = VolumeStepMath.rotaryNotches(-45f, degreesPerNotch = 22f)
        assertEquals(-2, negNotches)
        assertEquals(-1f, negRem, 0.01f)

        assertEquals(0.8f, VolumeStepMath.steppedBarTargetLevel(0.78f, barCount = 10), 0.001f)
    }

    @Test
    fun joystickMathRespectsDeadzonesRepeatIntervalsAndQuadraticCursor() {
        assertNull(JoystickMath.dpadDirection(0.10f, 0.10f))
        assertEquals(JoystickDirection.RIGHT, JoystickMath.dpadDirection(0.60f, 0.10f))
        assertEquals(JoystickDirection.LEFT, JoystickMath.dpadDirection(-0.60f, 0.05f))
        assertEquals(JoystickDirection.DOWN, JoystickMath.dpadDirection(0.05f, 0.70f))
        assertEquals(JoystickDirection.UP, JoystickMath.dpadDirection(-0.05f, -0.70f))

        assertEquals(JoystickMath.REPEAT_MID_ZONE_MS, JoystickMath.dpadRepeatIntervalMs(0.50f))
        assertEquals(JoystickMath.REPEAT_FULL_RIM_MS, JoystickMath.dpadRepeatIntervalMs(0.92f))

        assertEquals(0 to 0, JoystickMath.cursorVelocity(0.08f, 0.08f))
        val (midDx, midDy) = JoystickMath.cursorVelocity(0.55f, 0f)
        val (fullDx, fullDy) = JoystickMath.cursorVelocity(1.0f, 0f)
        assertEquals(0, midDy)
        assertEquals(0, fullDy)
        assertTrue("Quadratic velocity should accelerate sharply near rim", fullDx > midDx * 2)
    }

    @Test
    fun allTwelveRemoteScreenModelsHaveZeroOverlapsAndValidGridBounds() {
        RemoteScreenModel.entries.forEach { model ->
            val items = RemoteGridEngine.itemsForModel(model)
            assertTrue("Model $model should have controls", items.isNotEmpty())
            val ids = items.map { it.id }
            assertEquals("Duplicate IDs in $model", ids.size, ids.toSet().size)
            assertTrue("Blank IDs in $model", ids.all { it.isNotBlank() })

            val occupied = mutableSetOf<Pair<Int, Int>>()
            items.forEach { item ->
                assertTrue("Negative row in $model/${item.id}", item.row >= 0)
                assertTrue("Invalid col in $model/${item.id}", item.col in 0 until RemoteGridEngine.GRID_COLUMNS)
                assertTrue("Overflow colSpan in $model/${item.id}", item.col + item.colSpan <= RemoteGridEngine.GRID_COLUMNS)
                for (r in item.row until (item.row + item.rowSpan)) {
                    for (c in item.col until (item.col + item.colSpan)) {
                        assertTrue(
                            "Overlap in $model at ($r,$c) for ${item.id}",
                            occupied.add(r to c),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun freeModeMovePreservesShapeAndResizeLocksSquareAndTouchpadMinimums() {
        val initial = listOf(
            RemoteCanvasItem(
                id = "circle_btn",
                label = "Mute",
                action = "CMD:MUTE",
                iconKey = "mute",
                row = 0,
                col = 0,
                colSpan = 3,
                shape = RemoteCanvasShape.CIRCLE,
                cornerRadiusDp = 18f,
                freeXdp = 10f,
                freeYdp = 20f,
                freeWidthDp = 64f,
                freeHeightDp = 64f,
            ),
            RemoteCanvasItem(
                id = "dpad",
                label = "D-Pad",
                action = RemoteGridEngine.NAV_DPAD,
                iconKey = "dpad",
                row = 1,
                col = 0,
                colSpan = 12,
                rowSpan = 4,
                shape = RemoteCanvasShape.CIRCLE,
                freeXdp = 40f,
                freeYdp = 100f,
                freeWidthDp = 180f,
                freeHeightDp = 180f,
            ),
            RemoteCanvasItem(
                id = "joy",
                label = "Joystick",
                action = RemoteGridEngine.NAV_JOYSTICK,
                iconKey = "gamepad",
                row = 5,
                col = 0,
                colSpan = 6,
                rowSpan = 3,
                shape = RemoteCanvasShape.CIRCLE,
                freeXdp = 10f,
                freeYdp = 300f,
                freeWidthDp = 150f,
                freeHeightDp = 150f,
            ),
            RemoteCanvasItem(
                id = "gear_vol",
                label = "Vol",
                action = RemoteGridEngine.NAV_VOL_ROCKER,
                iconKey = "vol_rocker",
                row = 5,
                col = 6,
                colSpan = 6,
                shape = RemoteCanvasShape.PILL,
                volumeStyle = VolumeControlStyle.GEAR_DIAL,
                freeXdp = 180f,
                freeYdp = 300f,
                freeWidthDp = 96f,
                freeHeightDp = 96f,
            ),
            RemoteCanvasItem(
                id = "touch",
                label = "Touchpad",
                action = RemoteGridEngine.NAV_TOUCHPAD,
                iconKey = "mouse",
                row = 8,
                col = 0,
                colSpan = 6,
                freeXdp = 10f,
                freeYdp = 460f,
                freeWidthDp = 160f,
                freeHeightDp = 120f,
            ),
        )

        // Move preserves exact width/height/shape/cornerRadius
        val moved = RemoteGridEngine.moveFreeItem(initial, "circle_btn", newXdp = 120f, newYdp = 240f, canvasWidthDp = 360f)
        val movedBtn = moved.first { it.id == "circle_btn" }
        assertEquals(64f, movedBtn.freeWidthDp)
        assertEquals(64f, movedBtn.freeHeightDp)
        assertEquals(RemoteCanvasShape.CIRCLE, movedBtn.shape)
        assertEquals(18f, movedBtn.cornerRadiusDp)

        // CIRCLE tiles now unlock free horizontal/vertical oval stretching
        val stretchedCircle = RemoteGridEngine.resizeFreeItem(initial, "circle_btn", newWidthDp = 190f, newHeightDp = 100f, canvasWidthDp = 360f)
            .first { it.id == "circle_btn" }
        assertEquals(190f, stretchedCircle.freeWidthDp)
        assertEquals(100f, stretchedCircle.freeHeightDp)

        // Square lock strictly preserved on D-Pad, Joystick, GEAR_DIAL
        listOf("dpad", "joy", "gear_vol").forEach { id ->
            val resized = RemoteGridEngine.resizeFreeItem(initial, id, newWidthDp = 190f, newHeightDp = 140f, canvasWidthDp = 360f)
            val target = resized.first { it.id == id }
            assertEquals("Expected 1:1 square lock for $id", target.freeWidthDp, target.freeHeightDp)
        }

        // Touchpad minimum 120 x 100 dp
        val shrunkTouch = RemoteGridEngine.resizeFreeItem(initial, "touch", newWidthDp = 60f, newHeightDp = 50f, canvasWidthDp = 360f)
            .first { it.id == "touch" }
        assertEquals(RemoteGridEngine.FREE_MIN_TOUCHPAD_WIDTH_DP, shrunkTouch.freeWidthDp)
        assertEquals(RemoteGridEngine.FREE_MIN_TOUCHPAD_HEIGHT_DP, shrunkTouch.freeHeightDp)
    }

    @Test
    fun lightMintDefaultsAndClassicTvMockupLayoutAreConsistent() {
        val defaults = com.example.jaasremote.domain.model.AppSettings()
        assertEquals(com.example.jaasremote.domain.model.UiStyle.LIQUID_GLASS, defaults.uiStyle)
        assertEquals(com.example.jaasremote.domain.model.AppThemeMode.LIGHT, defaults.themeMode)
        assertEquals(com.example.jaasremote.domain.model.RemoteSurfaceTheme.MINT_BREEZE, defaults.remoteSurfaceTheme)
        assertEquals(com.example.jaasremote.domain.model.RemoteTransport.BLUETOOTH, defaults.preferredTransport)

        assertEquals("#F4FAF8", com.example.jaasremote.domain.model.RemoteSurfaceTheme.MINT_BREEZE.gradientStartHex)
        assertEquals("#EAF3F0", com.example.jaasremote.domain.model.RemoteSurfaceTheme.MINT_BREEZE.gradientMidHex)
        assertEquals("#E3EEEC", com.example.jaasremote.domain.model.RemoteSurfaceTheme.MINT_BREEZE.gradientEndHex)
        assertEquals("#146B54", com.example.jaasremote.domain.model.RemoteSurfaceTheme.MINT_BREEZE.accentHex)

        val classic = RemoteGridEngine.itemsForModel(RemoteScreenModel.CLASSIC_TV, isGlassStyle = true)
        val settingsItem = classic.first { it.id == "settings" }
        assertEquals("TV Settings", settingsItem.label)
        assertEquals("APP:com.android.tv.settings", settingsItem.action)
        assertEquals(0, settingsItem.row)
        assertEquals(46f, settingsItem.heightDp)

        assertEquals("#E53935", classic.first { it.id == "yt" }.accentColorHex)
        assertEquals("#C62828", classic.first { it.id == "nf" }.accentColorHex)
        assertEquals(236f, classic.first { it.id == "dpad" }.heightDp)
        assertEquals(RemoteCanvasShape.CIRCLE, classic.first { it.id == "back" }.shape)
        assertEquals(RemoteCanvasShape.CIRCLE, classic.first { it.id == "mic" }.shape)
        assertEquals(RemoteCanvasShape.CIRCLE, classic.first { it.id == "mute" }.shape)
        assertEquals(RemoteCanvasShape.CIRCLE, classic.first { it.id == "pp" }.shape)
        assertEquals(RemoteCanvasShape.PILL, classic.first { it.id == "vol" }.shape)
    }
}

