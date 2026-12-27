package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.CellRange

private const val LETTERS = 26

/** `A` for column 0, `AA` for column 26. */
fun columnName(column: Int): String {
    val last = 'A' + column % LETTERS
    return if (column < LETTERS) "$last" else columnName(column / LETTERS - 1) + last
}

/** `B3` for row 2, column 1. */
fun cellName(row: Int, column: Int): String = columnName(column) + (row + 1)

/** `B3`, or `B3:C9` for more than one cell. */
fun CellRange.name(): String {
    val first = cellName(firstRow.toInt(), firstCol.toInt())
    val last = cellName(lastRow.toInt(), lastCol.toInt())
    return if (first == last) first else "$first:$last"
}
