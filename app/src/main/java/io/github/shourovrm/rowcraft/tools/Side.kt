package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.engine.CellRange

enum class Side { ABOVE, BELOW, LEFT, RIGHT }

private fun rows(first: UInt, last: UInt): String = "${first + 1u}:${last + 1u}"

private fun columns(first: UInt, last: UInt): String =
    "${columnName(first.toInt())}:${columnName(last.toInt())}"

/** As many new rows or columns as `range` has, on that side of it. */
fun insertCommand(range: CellRange, side: Side): Command {
    val height = range.lastRow - range.firstRow
    val width = range.lastCol - range.firstCol
    return when (side) {
        Side.ABOVE ->
            command("home.insertRows", "rows" to rows(range.firstRow, range.lastRow))
        Side.BELOW -> command(
            "home.insertRows",
            "rows" to rows(range.lastRow + 1u, range.lastRow + 1u + height)
        )
        Side.LEFT ->
            command("home.insertColumns", "cols" to columns(range.firstCol, range.lastCol))
        Side.RIGHT -> command(
            "home.insertColumns",
            "cols" to columns(range.lastCol + 1u, range.lastCol + 1u + width)
        )
    }
}

fun groupRowsCommand(range: CellRange, group: Boolean): Command = command(
    if (group) "data.group" else "data.ungroup",
    "rows" to rows(range.firstRow, range.lastRow)
)

fun groupColumnsCommand(range: CellRange, group: Boolean): Command = command(
    if (group) "data.group" else "data.ungroup",
    "cols" to columns(range.firstCol, range.lastCol)
)
