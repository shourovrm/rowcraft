package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.columnName

private const val SMALLEST_LINE = 8.0

/** A handle under a finger: where the finger is, and the cell it last reached. */
data class HandleDrag(
    val handle: Touched.Handle,
    val at: Offset,
    val cell: CellId? = null,
    /** A heading edge's new width or height, in sheet units. */
    val size: Double? = null
)

/** Dragging a selection's corner, a reference's corner or a heading's edge. */
class Drags(private val controller: WorkbookController, private val memory: GridMemory) {
    fun move(handle: Touched.Handle, at: Offset) {
        val before = memory.drag
        val next = HandleDrag(handle, at, before?.cell, before?.size)
        memory.drag = when (handle) {
            is Touched.SelectionHandle -> next.reaching { selectTo(handle.fixed, it) }
            Touched.ReferenceHandle -> next.reaching { pointTo(it) }
            is Touched.ColumnEdge -> next.copy(size = width(handle.index, at))
            is Touched.RowEdge -> next.copy(size = height(handle.index, at))
        }
    }

    /** Calls [reached] when the finger has come to another cell. */
    private fun HandleDrag.reaching(reached: (CellId) -> Unit): HandleDrag {
        val under = memory.block?.cellAt(memory.layout().sheetPoint(at))
        if (under == null || under == cell) return this
        reached(under)
        return copy(cell = under)
    }

    private fun selectTo(fixed: CellId, to: CellId) {
        controller.edit { selectRange(rangeBetween(fixed, to)) }
    }

    private fun pointTo(to: CellId) {
        val entry = controller.entries.open.value
        val previous = entry?.replaceable(memory.typing.pointed)
        if (entry == null || previous == null) return
        val prefix = entry.text.substring(previous.start, previous.end)
            .substringBeforeLast('!', "")
        val (written, pointed) = entry.pointing(
            previous.copy(range = rangeBetween(previous.anchor, to)),
            if (prefix.isEmpty()) "" else "$prefix!",
            previous
        )
        memory.typing.pointed = pointed
        controller.entries.type(written)
    }

    private fun width(column: Int, at: Offset): Double? = memory.block?.columns?.line(column)
        ?.let { (memory.layout().sheetPoint(at).x - it.start).coerceAtLeast(SMALLEST_LINE) }

    private fun height(row: Int, at: Offset): Double? = memory.block?.rows?.line(row)
        ?.let { (memory.layout().sheetPoint(at).y - it.start).coerceAtLeast(SMALLEST_LINE) }

    fun end() {
        val drag = memory.drag
        memory.drag = null
        val size = drag?.size ?: return
        when (val handle = drag.handle) {
            is Touched.ColumnEdge -> {
                val name = columnName(handle.index)
                controller.run("home.columnWidth", "cols" to "$name:$name", "width" to size)
            }
            is Touched.RowEdge -> {
                val name = handle.index + 1
                controller.run("home.rowHeight", "rows" to "$name:$name", "height" to size)
            }
            else -> Unit
        }
    }
}
