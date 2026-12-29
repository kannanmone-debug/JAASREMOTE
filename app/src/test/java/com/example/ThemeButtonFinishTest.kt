package com.example

import com.example.jaasremote.domain.model.RemoteCanvasAppearance
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.ThemeButtonFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeButtonFinishTest {

    @Test
    fun `button finish flags distinguish flat and glass projection`() {
        assertTrue(ThemeButtonFinish.PLAIN_FLAT.isFlat)
        assertTrue(ThemeButtonFinish.SOFT_FLAT.isFlat)
        assertFalse(ThemeButtonFinish.GLASS_PROJECTION.isFlat)
        assertEquals("Plain Flat", ThemeButtonFinish.PLAIN_FLAT.label)
        assertEquals("Glass Projection", ThemeButtonFinish.GLASS_PROJECTION.label)
    }

    @Test
    fun `dedicated flat and solid themes default to plain flat finish`() {
        val flatThemes = listOf(
            RemoteSurfaceTheme.FLAT_MATERIAL,
            RemoteSurfaceTheme.FLAT_LIGHT,
            RemoteSurfaceTheme.FLAT_DARK,
            RemoteSurfaceTheme.FLAT_AMOLED,
            RemoteSurfaceTheme.LIGHT_FROST,
            RemoteSurfaceTheme.WARM_SAND,
            RemoteSurfaceTheme.MINT_BREEZE,
            RemoteSurfaceTheme.LAVENDER_MIST,
            RemoteSurfaceTheme.MIDNIGHT_OLED,
            RemoteSurfaceTheme.OCEAN_BLUE,
        )
        flatThemes.forEach { theme ->
            assertEquals(
                "${theme.name} should use PLAIN_FLAT",
                ThemeButtonFinish.PLAIN_FLAT,
                theme.buttonFinish,
            )
            assertTrue("${theme.name} should report isFlat = true", theme.buttonFinish.isFlat)
        }
    }

    @Test
    fun `glass liquid and gradient themes keep glass projection finish`() {
        val glassThemes = listOf(
            RemoteSurfaceTheme.DYNAMIC_LIGHT,
            RemoteSurfaceTheme.DYNAMIC_DARK,
            RemoteSurfaceTheme.SLATE_GLASS,
            RemoteSurfaceTheme.SUNRISE,
            RemoteSurfaceTheme.SKY_HORIZON,
            RemoteSurfaceTheme.AURORA,
            RemoteSurfaceTheme.SUNSET_GLOW,
        )
        glassThemes.forEach { theme ->
            assertEquals(
                "${theme.name} should use GLASS_PROJECTION",
                ThemeButtonFinish.GLASS_PROJECTION,
                theme.buttonFinish,
            )
            assertFalse("${theme.name} should report isFlat = false", theme.buttonFinish.isFlat)
        }
    }

    @Test
    fun `every surface theme is explicitly covered`() {
        val expectedCount = 17
        assertEquals(expectedCount, RemoteSurfaceTheme.entries.size)
    }

    @Test
    fun `new flat themes and plain flat appearance round trip cleanly`() {
        assertEquals(RemoteSurfaceTheme.FLAT_LIGHT, RemoteSurfaceTheme.fromStored("FLAT_LIGHT"))
        assertEquals(RemoteSurfaceTheme.FLAT_DARK, RemoteSurfaceTheme.fromStored("FLAT_DARK"))
        assertEquals(RemoteSurfaceTheme.FLAT_AMOLED, RemoteSurfaceTheme.fromStored("FLAT_AMOLED"))
        assertEquals(RemoteSurfaceTheme.FLAT_MATERIAL, RemoteSurfaceTheme.fromStored("FLAT_MATERIAL"))
        assertEquals(RemoteSurfaceTheme.MIDNIGHT_OLED, RemoteSurfaceTheme.fromStored("UNKNOWN_THEME"))

        assertEquals(RemoteCanvasAppearance.PLAIN_FLAT, RemoteCanvasAppearance.fromStored("PLAIN_FLAT"))
        assertEquals("Flat", RemoteCanvasAppearance.PLAIN_FLAT.label)
        assertEquals(RemoteCanvasAppearance.SOLID, RemoteCanvasAppearance.fromStored("UNKNOWN_LOOK"))
    }
}
