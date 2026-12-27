package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.document.AfterEntry
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CellRange

/** Picking cells by tapping: the selection, or a reference while a formula is typed. */
class CellPicks(private val controller: WorkbookController, private val memory: GridMemory) {
    private val typing get() = memory.typing
    private val sheet get() = controller.state.value?.info?.activeSheet?.toInt() ?: 0

    fun isEntryCell(entry: CellEntry, cell: CellId): Boolean = entry.isAt(sheet, cell)

    fun tap(cell: CellId) {
        val open = controller.entries.open.value
        val previous = open?.replaceable(typing.pointed)
        when {
            open == null -> select(cell)
            open.isFormula && (previous != null || referenceFits(open.text, open.caret)) ->
                point(open, cell, previous)
            !isEntryCell(open, cell) -> commitAndSelect(cell)
        }
    }

    private fun point(entry: CellEntry, cell: CellId, previous: PointedReference?) {
        val names = controller.state.value?.info?.sheets ?: return
        val range = memory.block?.mergedRange(cell) ?: cell.asRange()
        val prefix = if (entry.sheet == sheet) "" else sheetPrefix(names[sheet].name)
        val wanted = PointedReference(0, 0, cell, sheet, range)
        val (written, pointed) = entry.pointing(wanted, prefix, previous)
        typing.pointed = pointed
        controller.entries.type(written)
    }

    fun commitAndSelect(cell: CellId) {
        controller.finishEntry(typing, AfterEntry.STAY)
        select(cell)
    }

    /** Selects the cell, unless it is the selection already. */
    fun select(cell: CellId) {
        val selection = controller.state.value?.selection ?: return
        val range = memory.block?.mergedRange(cell) ?: cell.asRange()
        val same = typing.tapped == null && selection.ranges.singleOrNull() == range
        if (same && controller.entries.open.value == null) return
        typing.tapped = cell
        typing.replaceNext = true
        typing.picks++
        typing.numbers = startsWithNumbers(memory.block, cell)
        val shown = sheet.toUInt()
        val selecting = controller.edit {
            // Finishing an entry from another sheet has gone back there.
            if (info().activeSheet != shown) activateSheet(shown)
            select(cell.row.toUInt(), cell.column.toUInt(), false)
        }
        selecting.invokeOnCompletion { if (typing.tapped == cell) typing.tapped = null }
    }

    fun selectHeading(line: HeadingLine) {
        val view = controller.state.value?.sheet ?: return
        controller.finishEntry(typing, AfterEntry.STAY)
        controller.edit { selectRange(line.range(view)) }
    }

    fun selectAll() {
        val view = controller.state.value?.sheet ?: return
        controller.finishEntry(typing, AfterEntry.STAY)
        controller.edit {
            selectRange(CellRange(0u, 0u, view.maxRows - 1u, view.maxCols - 1u))
        }
    }
}
