package com.example

import com.example.jaasremote.domain.model.CanvasEditHistory
import com.example.jaasremote.domain.model.CanvasEditSnapshot
import com.example.jaasremote.domain.model.CanvasLayoutMode
import com.example.jaasremote.domain.model.DPadStyle
import com.example.jaasremote.domain.model.GridSpacingPreset
import com.example.jaasremote.domain.model.RemoteCanvasItem
import com.example.jaasremote.domain.model.RemoteScreenModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasEditHistoryTest {

    private fun snapshot(
        id: String,
        col: Int = 0,
        mode: CanvasLayoutMode = CanvasLayoutMode.GRID,
        dPadStyle: DPadStyle = DPadStyle.CLASSIC_CIRCLE,
        model: RemoteScreenModel = RemoteScreenModel.CLASSIC_TV,
        spacing: GridSpacingPreset = GridSpacingPreset.NORMAL,
    ): CanvasEditSnapshot = CanvasEditSnapshot(
        items = listOf(
            RemoteCanvasItem(
                id = id,
                label = "Item $id",
                action = "CMD_HOME",
                iconKey = "home",
                row = 0,
                col = col,
                colSpan = 4,
                rowSpan = 1,
            ),
        ),
        canvasLayoutMode = mode,
        dPadStyle = dPadStyle,
        remoteScreenModel = model,
        gridSpacing = spacing,
    )

    @Test
    fun multipleRecordUndoRedo_restoresExactSnapshotsInOrder() {
        val history = CanvasEditHistory()
        val s0 = snapshot("s0", col = 0, mode = CanvasLayoutMode.GRID, dPadStyle = DPadStyle.CLASSIC_CIRCLE)
        val s1 = snapshot("s1", col = 2, mode = CanvasLayoutMode.FREE, dPadStyle = DPadStyle.QUAD_CORNER)
        val s2 = snapshot("s2", col = 4, mode = CanvasLayoutMode.FREE, model = RemoteScreenModel.APPLE_TV_TOUCH)
        val s3 = snapshot("s3", col = 6, mode = CanvasLayoutMode.GRID, spacing = GridSpacingPreset.COMPACT)

        history.record(s0)
        history.record(s1)
        history.record(s2)

        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals(3, history.undoCount)

        val u1 = history.undo(current = s3)
        assertEquals(s2, u1)
        assertTrue(history.canRedo)
        assertEquals(1, history.redoCount)

        val u2 = history.undo(current = s2)
        assertEquals(s1, u2)

        val u3 = history.undo(current = s1)
        assertEquals(s0, u3)
        assertFalse(history.canUndo)
        assertNull(history.undo(current = s0))

        val r1 = history.redo(current = s0)
        assertEquals(s1, r1)

        val r2 = history.redo(current = s1)
        assertEquals(s2, r2)

        val r3 = history.redo(current = s2)
        assertEquals(s3, r3)
        assertFalse(history.canRedo)
        assertNull(history.redo(current = s3))
    }

    @Test
    fun recordingNewEditAfterUndo_clearsRedoStack() {
        val history = CanvasEditHistory()
        val s0 = snapshot("s0")
        val s1 = snapshot("s1")
        val s2 = snapshot("s2")
        val s3 = snapshot("s3")

        history.record(s0)
        history.record(s1)
        val undone = history.undo(current = s2)
        assertEquals(s1, undone)
        assertTrue(history.canRedo)

        history.record(s3)
        assertFalse(history.canRedo)
        assertEquals(0, history.redoCount)
        assertNull(history.redo(current = s3))
    }

    @Test
    fun duplicateConsecutiveSnapshots_areIgnored() {
        val history = CanvasEditHistory()
        val s0 = snapshot("s0", col = 0)
        val s0Copy = snapshot("s0", col = 0)
        val s1 = snapshot("s1", col = 3)

        history.record(s0)
        history.record(s0Copy)
        assertEquals(1, history.undoCount)

        history.record(s1)
        history.record(s1)
        assertEquals(2, history.undoCount)
    }

    @Test
    fun maxCapacity30_capsUndoStackAndDropsOldest() {
        val history = CanvasEditHistory(maxEntries = 30)
        for (i in 0 until 45) {
            history.record(snapshot("s$i", col = i % 8))
        }
        assertEquals(30, history.undoCount)

        val restored = mutableListOf<String>()
        var current = snapshot("final")
        while (history.canUndo) {
            val prev = history.undo(current)
            checkNotNull(prev)
            restored += prev.items.first().id
            current = prev
        }
        assertEquals(30, restored.size)
        assertEquals("s44", restored.first())
        assertEquals("s15", restored.last())
    }

    @Test
    fun clear_resetsBothStacks() {
        val history = CanvasEditHistory()
        val s0 = snapshot("s0")
        val s1 = snapshot("s1")
        history.record(s0)
        history.undo(current = s1)
        assertTrue(history.canRedo)

        history.clear()
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals(0, history.undoCount)
        assertEquals(0, history.redoCount)
    }

    @Test
    fun defensiveCopy_protectsStoredSnapshotFromMutation() {
        val history = CanvasEditHistory()
        val mutableItems = mutableListOf(
            RemoteCanvasItem(
                id = "a",
                label = "A",
                action = "CMD_HOME",
                iconKey = "home",
                row = 0,
                col = 0,
                colSpan = 4,
                rowSpan = 1,
            ),
        )
        history.record(CanvasEditSnapshot(items = mutableItems))
        mutableItems.clear()

        val restored = history.undo(current = snapshot("b"))
        assertEquals(1, restored?.items?.size)
        assertEquals("a", restored?.items?.first()?.id)
    }
}
