package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.engine.Line

/** A text wider than its cell, by how much it wants to grow to each side, in sheet units. */
data class Overflow(val left: Double, val right: Double)

/** The cell's area widened over the empty neighbours its text may run into. */
fun SheetBlock.spillArea(cell: CellId, area: Area, wanted: Overflow): Area {
    val at = columns.indexOfFirst { it.index.toInt() == cell.column }
    if (at < 0 || mergedRange(cell) != cell.asRange()) return area
    val before = columns.subList(0, at).asReversed()
    val after = columns.subList(at + 1, columns.size)
    return area.copy(
        left = area.left - emptyWidth(cell.row, before, wanted.left),
        right = area.right + emptyWidth(cell.row, after, wanted.right)
    )
}

/** The width of the empty cells along [lines], no more of them than [wanted] needs. */
private fun SheetBlock.emptyWidth(row: Int, lines: List<Line>, wanted: Double): Double {
    var width = 0.0
    for (line in lines) {
        if (width >= wanted || !isEmpty(CellId(row, line.index.toInt()))) break
        width += line.size
    }
    return width
}

private fun SheetBlock.isEmpty(cell: CellId): Boolean =
    content.cells[cell]?.text.isNullOrEmpty() && mergedRange(cell) == cell.asRange()
