package com.example.jaasremote.domain.model

/**
 * Immutable snapshot of editable remote layout state captured before a committed Edit Mode action.
 */
data class CanvasEditSnapshot(
    val items: List<RemoteCanvasItem>,
    val canvasLayoutMode: CanvasLayoutMode = CanvasLayoutMode.GRID,
    val dPadStyle: DPadStyle = DPadStyle.CLASSIC_CIRCLE,
    val quadCornerButtons: List<QuadCornerButton> = QuadCornerButton.defaults(),
    val transportBarConfig: TransportBarConfig = TransportBarConfig(),
    val modeTabBarConfig: ModeTabBarConfig = ModeTabBarConfig(),
    val remoteScreenModel: RemoteScreenModel = RemoteScreenModel.CLASSIC_TV,
    val gridSpacing: GridSpacingPreset = GridSpacingPreset.NORMAL,
)

/**
 * Pure, testable multi-step Undo / Redo history stack for Layout Edit Mode.
 *
 * Guarantees:
 * - Capped at [maxEntries] (default 30) snapshots to bound memory cleanly.
 * - Ignores duplicate consecutive snapshots so no-op taps/drags never waste history slots.
 * - Clears the redo stack whenever a new edit snapshot is recorded.
 * - Defensive copy of [CanvasEditSnapshot.items] / [CanvasEditSnapshot.quadCornerButtons] lists.
 */
class CanvasEditHistory(
    val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    private val undoStack = ArrayDeque<CanvasEditSnapshot>()
    private val redoStack = ArrayDeque<CanvasEditSnapshot>()

    init {
        require(maxEntries >= 1) { "maxEntries must be >= 1" }
    }

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    fun record(snapshot: CanvasEditSnapshot) {
        val copy = snapshot.immutableCopy()
        if (undoStack.lastOrNull() == copy) return
        undoStack.addLast(copy)
        while (undoStack.size > maxEntries) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    fun undo(current: CanvasEditSnapshot): CanvasEditSnapshot? {
        if (undoStack.isEmpty()) return null
        val previous = undoStack.removeLast()
        pushCapped(redoStack, current.immutableCopy())
        return previous
    }

    fun redo(current: CanvasEditSnapshot): CanvasEditSnapshot? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        pushCapped(undoStack, current.immutableCopy())
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    private fun pushCapped(stack: ArrayDeque<CanvasEditSnapshot>, snapshot: CanvasEditSnapshot) {
        if (stack.lastOrNull() == snapshot) return
        stack.addLast(snapshot)
        while (stack.size > maxEntries) {
            stack.removeFirst()
        }
    }

    private fun CanvasEditSnapshot.immutableCopy(): CanvasEditSnapshot = copy(
        items = items.toList(),
        quadCornerButtons = quadCornerButtons.toList(),
    )

    companion object {
        const val DEFAULT_MAX_ENTRIES = 30
    }
}
