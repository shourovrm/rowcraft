package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.SheetView

/** A whole row or column. */
data class HeadingLine(val isRow: Boolean, val index: Int) {
    fun range(sheet: SheetView): CellRange = if (isRow) {
        CellRange(index.toUInt(), 0u, index.toUInt(), sheet.maxCols - 1u)
    } else {
        CellRange(0u, index.toUInt(), sheet.maxRows - 1u, index.toUInt())
    }

    /** Whether [selected] holds this line whole. */
    fun isIn(selected: CellRange, sheet: SheetView): Boolean = if (isRow) {
        selected.firstCol == 0u &&
            selected.lastCol == sheet.maxCols - 1u &&
            index in selected.firstRow.toInt()..selected.lastRow.toInt()
    } else {
        selected.firstRow == 0u &&
            selected.lastRow == sheet.maxRows - 1u &&
            index in selected.firstCol.toInt()..selected.lastCol.toInt()
    }
}

/** A long press's menu at [at]: for cells, or for a heading when [line] is set. */
data class MenuRequest(val at: Offset, val range: CellRange, val line: HeadingLine?)

/** `B:D`. */
fun columnNames(first: Int, last: Int): String = "${columnName(first)}:${columnName(last)}"
