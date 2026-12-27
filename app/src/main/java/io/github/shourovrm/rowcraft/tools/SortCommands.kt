package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.document.parseDecimal
import io.github.shourovrm.rowcraft.engine.CellRange

enum class SortBy(val engineName: String) {
    VALUES("values"),
    CELL_COLOR("cellColor"),
    FONT_COLOR("fontColor")
}

data class SortKey(val column: Int, val ascending: Boolean = true, val by: SortBy = SortBy.VALUES)

private fun order(ascending: Boolean): String = if (ascending) "asc" else "desc"

fun sortCommand(range: CellRange, header: Boolean, keys: List<SortKey>): Command = command(
    "data.sort",
    "range" to range.name(),
    "header" to header,
    "keys" to keys.map {
        mapOf(
            "column" to columnName(it.column),
            "order" to order(it.ascending),
            "by" to it.by.engineName
        )
    }
)

/** Sorts the block around the active cell, which is a heading, by its column. */
fun sortColumnCommand(column: Int, ascending: Boolean): Command = command(
    "data.sort",
    "header" to true,
    "keys" to listOf(mapOf("column" to columnName(column), "order" to order(ascending)))
)

/** A first row of words over the data is taken as headings. */
fun looksLikeHeadings(firstRow: List<String>): Boolean =
    firstRow.all { it.isNotBlank() && parseDecimal(it) == null }
