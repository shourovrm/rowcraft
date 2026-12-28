package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import io.github.shourovrm.rowcraft.document.AfterEntry
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.WorkbookState
import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.tools.ToolSheet

/** What a tap, a double tap and a long press do. */
class Presses(
    private val controller: WorkbookController,
    private val memory: GridMemory,
    private val show: (ToolSheet) -> Unit
) {
    private val typing get() = memory.typing
    private val editing get() = controller.editing.value
    private val cells = CellPicks(controller, memory)

    fun tap(touched: Touched) {
        when (touched) {
            is Touched.Cell -> tapCell(touched)
            is Touched.ColumnHeading -> cells.selectHeading(HeadingLine(false, touched.index))
            is Touched.ColumnEdge -> cells.selectHeading(HeadingLine(false, touched.index))
            is Touched.RowHeading -> cells.selectHeading(HeadingLine(true, touched.index))
            is Touched.RowEdge -> cells.selectHeading(HeadingLine(true, touched.index))
            Touched.Corner -> cells.selectAll()
            else -> tapButton(touched)
        }
    }

    private fun tapCell(touched: Touched.Cell) {
        val typing = controller.entries.open.value != null
        cells.tap(touched.id)
        if (touched.onCheckbox && !typing) {
            val name = cellName(touched.id.row, touched.id.column)
            controller.run("cell.toggleCheckbox", "cell" to name)
        }
    }

    private fun tapButton(touched: Touched) {
        when (touched) {
            is Touched.FilterButton -> tapFilter(touched.id)
            Touched.ChoiceArrow -> show(ToolSheet.Choices)
            is Touched.Chart -> show(
                if (editing) ToolSheet.EditChart(touched.id) else ToolSheet.FullChart(touched.id)
            )
            is Touched.Outline -> toggle(touched)
            else -> Unit
        }
    }

    private fun tapFilter(cell: CellId) {
        if (editing) show(ToolSheet.Filter(cell.row, cell.column)) else cells.tap(cell)
    }

    private fun toggle(outline: Touched.Outline) {
        val first = outline.group.start.toInt()
        val last = outline.group.end.toInt()
        val lines = if (outline.rows) {
            "rows" to "${first + 1}:${last + 1}"
        } else {
            "cols" to columnNames(first, last)
        }
        val command = if (outline.group.collapsed) "data.showDetail" else "data.hideDetail"
        controller.run(command, lines)
    }

    /** Edit mode on the cell, its content in the field and the keyboard open. */
    fun doubleTap(touched: Touched) {
        // Two quick taps on a checkbox are two taps.
        if (touched !is Touched.Cell || touched.onCheckbox) return tap(touched)
        val cell = touched.id
        val open = controller.entries.open.value
        if (open != null && !cells.isEntryCell(open, cell)) return cells.tap(cell)
        controller.startEditing()
        if (open == null) {
            cells.select(cell)
            typing.replaceNext = false
            typing.picks++
            typing.numbers = startsWithNumbers(memory.block, cell)
        }
        typing.wantsKeyboard = true
    }

    fun longPress(touched: Touched, at: Offset) {
        val state = controller.state.value ?: return
        val menu = when (touched) {
            is Touched.Cell -> cellMenu(state, touched.id, at)
            is Touched.ColumnHeading -> headingMenu(state, HeadingLine(false, touched.index), at)
            is Touched.RowHeading -> headingMenu(state, HeadingLine(true, touched.index), at)
            else -> return
        }
        if (editing) controller.entries.commit(AfterEntry.STAY)
        memory.menu = menu
    }

    private fun cellMenu(state: WorkbookState, cell: CellId, at: Offset): MenuRequest {
        val selected = state.selection.ranges.firstOrNull { it.contains(cell) }
        if (selected == null && editing) cells.commitAndSelect(cell)
        val range = selected ?: memory.block?.mergedRange(cell) ?: cell.asRange()
        return MenuRequest(at, range, null)
    }

    private fun headingMenu(state: WorkbookState, line: HeadingLine, at: Offset): MenuRequest {
        val wanted = line.range(state.sheet)
        val selected = state.selection.ranges.firstOrNull { line.isIn(it, state.sheet) }
        if (selected == null && editing) cells.selectHeading(line)
        return MenuRequest(at, selected ?: wanted, line)
    }
}

/** Whether [entry] belongs to the cell. */
fun CellEntry.isAt(sheet: Int, cell: CellId): Boolean =
    this.sheet == sheet && row == cell.row && column == cell.column
