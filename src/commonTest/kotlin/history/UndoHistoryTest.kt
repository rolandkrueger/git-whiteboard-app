package history

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UndoHistoryTest {
    @Test
    fun startsEmpty() {
        val h = UndoHistory<Int>()
        assertFalse(h.canUndo)
        assertFalse(h.canRedo)
        assertNull(h.undo(1))
        assertNull(h.redo(1))
    }

    @Test
    fun pushThenUndoReturnsEntryAndEnablesRedo() {
        val h = UndoHistory<Int>()
        h.push(1)
        assertTrue(h.canUndo)
        assertEquals(1, h.undo(2))
        assertFalse(h.canUndo)
        assertTrue(h.canRedo)
        assertEquals(2, h.peekRedo())
    }

    @Test
    fun redoMirrorsUndo() {
        val h = UndoHistory<Int>()
        h.push(1)
        h.undo(2)
        assertEquals(2, h.redo(1))
        assertTrue(h.canUndo)
        assertFalse(h.canRedo)
        assertEquals(1, h.peekUndo())
    }

    @Test
    fun pushClearsRedo() {
        val h = UndoHistory<Int>()
        h.push(1)
        h.undo(2)
        assertTrue(h.canRedo)
        h.push(3)
        assertFalse(h.canRedo)
    }

    @Test
    fun capacityDropsOldest() {
        val h = UndoHistory<Int>(capacity = 50)
        for (i in 1..60) h.push(i)
        assertEquals(50, h.undoSize)
        var last = 0
        var current = 100
        while (h.canUndo) { last = h.undo(current)!!; current++ }
        assertEquals(11, last)
    }

    @Test
    fun redoStackIsBoundedToo() {
        val h = UndoHistory<Int>(capacity = 3)
        for (i in 1..3) h.push(i)
        for (i in 1..3) h.undo(i * 10)
        assertEquals(3, h.redoSize)
        h.redo(0)
        h.undo(99)
        assertEquals(3, h.redoSize)
    }

    @Test
    fun clearEmptiesBothStacks() {
        val h = UndoHistory<Int>()
        h.push(1)
        h.push(2)
        h.undo(3)
        h.clear()
        assertFalse(h.canUndo)
        assertFalse(h.canRedo)
    }
}
