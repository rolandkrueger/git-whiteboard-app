package history

/**
 * Bounded undo and redo stacks (ADR 0010). Holds opaque entries; knows nothing about the canvas.
 * An entry on the undo stack is the state to return to; the entry on the redo stack is the state that was undone.
 */
class UndoHistory<E>(private val capacity: Int = DEFAULT_CAPACITY) {
    private val undoStack = ArrayDeque<E>()
    private val redoStack = ArrayDeque<E>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoSize: Int get() = undoStack.size
    val redoSize: Int get() = redoStack.size

    fun peekUndo(): E? = undoStack.lastOrNull()
    fun peekRedo(): E? = redoStack.lastOrNull()

    /** Records a new undoable action; the redo stack is cleared and the oldest entry dropped beyond capacity. */
    fun push(entry: E) {
        undoStack.addLast(entry)
        trim(undoStack)
        redoStack.clear()
    }

    /** Pops the entry to return to and keeps [current] on the redo stack; null when there is nothing to undo. */
    fun undo(current: E): E? {
        val target = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(current)
        trim(redoStack)
        return target
    }

    /** Mirror of [undo]: pops the redo entry and keeps [current] on the undo stack. */
    fun redo(current: E): E? {
        val target = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(current)
        trim(undoStack)
        return target
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }

    private fun trim(stack: ArrayDeque<E>) {
        while (stack.size > capacity) stack.removeFirst()
    }

    companion object {
        const val DEFAULT_CAPACITY = 50
    }
}
