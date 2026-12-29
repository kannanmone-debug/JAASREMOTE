package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.domain.model.AppSettings
import com.example.jaasremote.domain.model.DEFAULT_EDIT_INSPECTOR_SPLIT
import com.example.jaasremote.domain.model.EditorPanelDockPosition
import com.example.jaasremote.domain.model.MAX_EDIT_INSPECTOR_SPLIT
import com.example.jaasremote.domain.model.MIN_EDIT_INSPECTOR_SPLIT
import com.example.jaasremote.domain.model.clampEditInspectorSplitFraction
import com.example.jaasremote.domain.model.resolveEditInspectorVertical
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditInspectorWorkspaceTest {

    @Test
    fun `split fraction defaults and clamping enforce 0_25 to 0_70 range`() {
        val defaults = AppSettings()
        assertEquals(0.40f, defaults.editInspectorSplitFraction, 0.0001f)
        assertEquals(DEFAULT_EDIT_INSPECTOR_SPLIT, defaults.editInspectorSplitFraction, 0.0001f)
        assertFalse(defaults.editInspectorOnStart)
        assertNull(defaults.editInspectorVerticalMode)

        assertEquals(MIN_EDIT_INSPECTOR_SPLIT, clampEditInspectorSplitFraction(0.05f), 0.0001f)
        assertEquals(MIN_EDIT_INSPECTOR_SPLIT, clampEditInspectorSplitFraction(-1f), 0.0001f)
        assertEquals(MAX_EDIT_INSPECTOR_SPLIT, clampEditInspectorSplitFraction(0.95f), 0.0001f)
        assertEquals(MAX_EDIT_INSPECTOR_SPLIT, clampEditInspectorSplitFraction(2f), 0.0001f)
        assertEquals(0.48f, clampEditInspectorSplitFraction(0.48f), 0.0001f)
        assertEquals(DEFAULT_EDIT_INSPECTOR_SPLIT, clampEditInspectorSplitFraction(Float.NaN), 0.0001f)
        assertEquals(DEFAULT_EDIT_INSPECTOR_SPLIT, clampEditInspectorSplitFraction(Float.POSITIVE_INFINITY), 0.0001f)
    }

    @Test
    fun `auto fit preview scale respects height width and 0_45 to 1_0 bounds`() {
        assertEquals(
            1f,
            com.example.jaasremote.domain.model.computeEditPreviewFitScale(
                availableHeightPx = 900f,
                contentHeightPx = 700f,
                availableWidthPx = 400f,
                contentWidthPx = 400f,
            ),
            0.0001f,
        )
        assertEquals(
            0.60f,
            com.example.jaasremote.domain.model.computeEditPreviewFitScale(
                availableHeightPx = 480f,
                contentHeightPx = 800f,
                availableWidthPx = 400f,
                contentWidthPx = 400f,
            ),
            0.0001f,
        )
        assertEquals(
            0.45f,
            com.example.jaasremote.domain.model.computeEditPreviewFitScale(
                availableHeightPx = 200f,
                contentHeightPx = 1000f,
                availableWidthPx = 400f,
                contentWidthPx = 400f,
            ),
            0.0001f,
        )
        assertEquals(
            0.80f,
            com.example.jaasremote.domain.model.computeEditPreviewFitScale(
                availableHeightPx = 900f,
                contentHeightPx = 700f,
                availableWidthPx = 320f,
                contentWidthPx = 400f,
            ),
            0.0001f,
        )
        assertEquals(
            1f,
            com.example.jaasremote.domain.model.computeEditPreviewFitScale(
                availableHeightPx = 0f,
                contentHeightPx = 700f,
            ),
            0.0001f,
        )
    }

    @Test
    fun `orientation resolves auto by 600dp breakpoint and respects manual overrides`() {
        assertTrue(resolveEditInspectorVertical(null, 412f))
        assertTrue(resolveEditInspectorVertical(null, 599.9f))
        assertFalse(resolveEditInspectorVertical(null, 600f))
        assertFalse(resolveEditInspectorVertical(null, 840f))

        assertTrue(resolveEditInspectorVertical(true, 1024f))
        assertFalse(resolveEditInspectorVertical(false, 360f))
    }

    @Test
    fun `preferences store persists clamped split fraction side toggle and orientation`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = JaasPreferencesStore(context)

        store.setEditInspectorSplitFraction(0.10f)
        assertEquals(MIN_EDIT_INSPECTOR_SPLIT, store.settingsFlow.first().editInspectorSplitFraction, 0.0001f)

        store.setEditInspectorSplitFraction(0.90f)
        assertEquals(MAX_EDIT_INSPECTOR_SPLIT, store.settingsFlow.first().editInspectorSplitFraction, 0.0001f)

        store.setEditInspectorSplitFraction(0.55f)
        store.setEditInspectorOnStart(true)
        store.setEditInspectorVerticalMode(false)
        val updated = store.settingsFlow.first()
        assertEquals(0.55f, updated.editInspectorSplitFraction, 0.0001f)
        assertTrue(updated.editInspectorOnStart)
        assertEquals(EditorPanelDockPosition.TOP, updated.editorPanelDockPosition)
        assertEquals(false, updated.editInspectorVerticalMode)

        store.setEditInspectorOnStart(false)
        store.setEditInspectorVerticalMode(null)
        val reset = store.settingsFlow.first()
        assertFalse(reset.editInspectorOnStart)
        assertEquals(EditorPanelDockPosition.BOTTOM, reset.editorPanelDockPosition)
        assertNull(reset.editInspectorVerticalMode)
    }
}
