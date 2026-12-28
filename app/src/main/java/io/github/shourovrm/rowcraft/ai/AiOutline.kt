package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.engine.ColumnKind
import io.github.shourovrm.rowcraft.engine.ColumnOutline
import io.github.shourovrm.rowcraft.engine.SheetOutline

private const val MOST_SHEETS = 10
private const val MOST_COLUMNS = 60

/**
 * The sheets as text, without any of their data, the active one first. [privateColumns] gives a
 * sheet's private column keys, and [hide] is applied to every name and heading.
 */
internal fun outlineText(
    sheets: List<SheetOutline>,
    privateColumns: (String) -> Set<String>,
    hide: (String) -> String
): String {
    if (sheets.isEmpty()) return "The workbook is empty."
    val lines = mutableListOf<String>()
    val activeFirst = sheets.sortedByDescending { it.active }
    for (sheet in activeFirst.take(MOST_SHEETS)) {
        val active = if (sheet.active) " (active)" else ""
        val name = hide(oneLine(sheet.name))
        lines += "Sheet \"$name\"$active, data in rows ${sheet.firstRow + 1u} to " +
            "${sheet.lastRow + 1u}"
        val private = privateColumns(sheet.name)
        val columns = sheet.columns.filter { it.isListed }
        lines += columns.take(MOST_COLUMNS).map { columnLine(it, it.key in private, hide) }
        if (columns.size > MOST_COLUMNS) lines += "Some columns of this sheet were left out."
    }
    if (sheets.size > MOST_SHEETS) lines += "Some sheets were left out."
    return lines.joinToString("\n")
}

/** An empty column without a heading has nothing to tell. */
internal val ColumnOutline.isListed: Boolean
    get() = heading.isNotEmpty() || kind != ColumnKind.EMPTY

internal fun columnLine(column: ColumnOutline, private: Boolean, hide: (String) -> String): String {
    // The label lets a request that names the column be matched to it.
    val heading = if (private) {
        "Private column ${hide(column.heading)}".trim()
    } else {
        hide(oneLine(column.heading))
    }
    return listOf(column.name, heading, "(${kindName(column.kind)})")
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}

/** A line break in a name must not start a line of its own. */
private fun oneLine(text: String): String = text.replace('\n', ' ').replace('\r', ' ')

private fun kindName(kind: ColumnKind): String = when (kind) {
    ColumnKind.NUMBER -> "number"
    ColumnKind.DATE -> "date"
    ColumnKind.TEXT -> "text"
    ColumnKind.LOGICAL -> "true/false"
    ColumnKind.EMPTY -> "empty"
}
