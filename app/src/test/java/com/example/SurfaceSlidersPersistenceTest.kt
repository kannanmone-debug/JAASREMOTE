package com.example

import android.graphics.Bitmap
import android.graphics.Color
import com.example.jaasremote.data.preferences.CustomBackgroundImageHelper
import com.example.jaasremote.domain.model.CustomBackgroundCodec
import com.example.jaasremote.domain.model.CustomBackgroundConfig
import com.example.jaasremote.domain.model.RemoteBackgroundMode
import com.example.jaasremote.domain.model.RemoteSurfaceTheme
import com.example.jaasremote.domain.model.ThemeButtonFinish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SurfaceSlidersPersistenceTest {

    @Test
    fun `json round trip persists all live surface slider fields`() {
        val original = CustomBackgroundConfig(
            mode = RemoteBackgroundMode.CUSTOM_PHOTO,
            photoPath = "/tmp/bg.jpg",
            buttonGlassOpacity = 0.62f,
            bgBlurPercent = 0.45f,
            buttonFrost = 0.78f,
            buttonProjection = 0.30f,
            buttonShadow = 0.90f,
        )

        val encoded = CustomBackgroundCodec.encode(original)
        val decoded = CustomBackgroundCodec.decode(encoded)

        assertEquals(RemoteBackgroundMode.CUSTOM_PHOTO, decoded.mode)
        assertEquals(0.62f, decoded.buttonGlassOpacity, 0.001f)
        assertEquals(0.45f, decoded.bgBlurPercent, 0.001f)
        assertEquals(0.78f, decoded.buttonFrost, 0.001f)
        assertEquals(0.30f, decoded.buttonProjection ?: -1f, 0.001f)
        assertEquals(0.90f, decoded.buttonShadow ?: -1f, 0.001f)
    }

    @Test
    fun `clamped bounds out of range surface values safely`() {
        val extremeLow = CustomBackgroundConfig(
            buttonGlassOpacity = 0.05f,
            bgBlurPercent = -0.5f,
            buttonFrost = -1.0f,
            buttonProjection = -0.25f,
            buttonShadow = -0.8f,
        ).clamped()

        assertEquals(CustomBackgroundConfig.MIN_BUTTON_OPACITY, extremeLow.buttonGlassOpacity, 0.001f)
        assertEquals(0f, extremeLow.bgBlurPercent, 0.001f)
        assertEquals(0f, extremeLow.buttonFrost, 0.001f)
        assertEquals(0f, extremeLow.buttonProjection ?: -1f, 0.001f)
        assertEquals(0f, extremeLow.buttonShadow ?: -1f, 0.001f)

        val extremeHigh = CustomBackgroundConfig(
            buttonGlassOpacity = 1.5f,
            bgBlurPercent = 2.5f,
            buttonFrost = 3.0f,
            buttonProjection = 1.75f,
            buttonShadow = 2.0f,
        ).clamped()

        assertEquals(CustomBackgroundConfig.MAX_BUTTON_OPACITY, extremeHigh.buttonGlassOpacity, 0.001f)
        assertEquals(1f, extremeHigh.bgBlurPercent, 0.001f)
        assertEquals(1f, extremeHigh.buttonFrost, 0.001f)
        assertEquals(1f, extremeHigh.buttonProjection ?: -1f, 0.001f)
        assertEquals(1f, extremeHigh.buttonShadow ?: -1f, 0.001f)
    }

    @Test
    fun `missing json keys decode safely to defaults without forcing overrides`() {
        val legacyJson = """{"mode":"THEME_DEFAULT","glassOpacity":0.75}"""
        val decoded = CustomBackgroundCodec.decode(legacyJson)

        assertEquals(0.75f, decoded.buttonGlassOpacity, 0.001f)
        assertEquals(0f, decoded.bgBlurPercent, 0.001f)
        assertEquals(CustomBackgroundConfig.DEFAULT_BUTTON_FROST, decoded.buttonFrost, 0.001f)
        assertNull(decoded.buttonProjection)
        assertNull(decoded.buttonShadow)
    }

    @Test
    fun `plain flat and glass projection themes resolve expected default and overridden values`() {
        val defaultCfg = CustomBackgroundConfig()

        assertEquals(ThemeButtonFinish.PLAIN_FLAT, RemoteSurfaceTheme.FLAT_DARK.buttonFinish)
        assertEquals(0f, defaultCfg.effectiveButtonProjection(RemoteSurfaceTheme.FLAT_DARK), 0.001f)
        assertEquals(0f, defaultCfg.effectiveButtonShadow(RemoteSurfaceTheme.FLAT_DARK), 0.001f)

        assertEquals(ThemeButtonFinish.GLASS_PROJECTION, RemoteSurfaceTheme.DYNAMIC_LIGHT.buttonFinish)
        assertEquals(0.85f, defaultCfg.effectiveButtonProjection(RemoteSurfaceTheme.DYNAMIC_LIGHT), 0.001f)
        assertEquals(0.45f, defaultCfg.effectiveButtonShadow(RemoteSurfaceTheme.DYNAMIC_LIGHT), 0.001f)

        val morphedToGlass = CustomBackgroundConfig(buttonProjection = 1.0f, buttonShadow = 0.75f)
        assertEquals(1.0f, morphedToGlass.effectiveButtonProjection(RemoteSurfaceTheme.FLAT_DARK), 0.001f)
        assertEquals(0.75f, morphedToGlass.effectiveButtonShadow(RemoteSurfaceTheme.FLAT_DARK), 0.001f)

        val morphedToFlat = CustomBackgroundConfig(buttonProjection = 0f, buttonShadow = 0f)
        assertEquals(0f, morphedToFlat.effectiveButtonProjection(RemoteSurfaceTheme.DYNAMIC_LIGHT), 0.001f)
        assertEquals(0f, morphedToFlat.effectiveButtonShadow(RemoteSurfaceTheme.DYNAMIC_LIGHT), 0.001f)
    }

    @Test
    fun `fastBoxBlurBitmap blurs sharp edge smoothly without changing dimensions`() {
        val src = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        for (y in 0 until 32) {
            for (x in 0 until 32) {
                src.setPixel(x, y, if (x < 16) Color.BLACK else Color.WHITE)
            }
        }
        val blurred = CustomBackgroundImageHelper.fastBoxBlurBitmap(src, radius = 4, passes = 2)
        assertEquals(32, blurred.width)
        assertEquals(32, blurred.height)
        val edgeRed = Color.red(blurred.getPixel(15, 16))
        assertTrue("Expected edge pixel to blend above pure black, was $edgeRed", edgeRed in 20..235)
        src.recycle()
        blurred.recycle()
    }
}
