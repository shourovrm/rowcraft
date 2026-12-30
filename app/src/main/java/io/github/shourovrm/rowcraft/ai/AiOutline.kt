package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ColumnKind
import io.github.shourovrm.rowcraft.engine.ColumnOutline
import io.github.shourovrm.rowcraft.engine.SheetOutline

private const val MOST_SHEETS = 10
private const val MOST_COLUMNS = 60
private const val MOST_RUNS = 12

/**
 * The sheets as text, without any of their data, the active one first and with its formulas.
 * [privateColumns] gives a sheet's private column keys, and [hide] is applied to every name,
 * heading and formula.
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
        lines += columns.take(MOST_COLUMNS).flatMap {
            val isPrivate = it.key in private
            val runs = if (sheet.active && !isPrivate) runLines(it, hide) else emptyList()
            listOf(columnLine(it, isPrivate, hide)) + runs
        }
        if (columns.size > MOST_COLUMNS) lines += "Some columns of this sheet were left out."
    }
    if (sheets.size > MOST_SHEETS) lines += "Some sheets were left out."
    return lines.joinToString("\n")
}

/** An empty column without a heading has nothing to tell. */
internal val ColumnOutline.isListed: Boolean
    get() = heading.isNotEmpty() || kind != ColumnKind.EMPTY || runs.isNotEmpty()

internal fun columnLine(column: ColumnOutline, private: Boolean, hide: (String) -> String): String {
    // The label lets a request that names the column be matched to it.
    val heading = if (private) {
        "Private column ${hide(column.heading)}".trim()
    } else {
        hide(oneLine(column.heading))
    }
    val onlyErrors = column.kind == ColumnKind.EMPTY && column.runs.isNotEmpty()
    val kind = if (onlyErrors) "errors" else kindName(column.kind)
    return listOf(column.name, heading, "($kind)")
        .filter { it.isNotEmpty() }
        .joinToString(" ")
}

/** Which rows hold typed values and which a formula, so that totals are not taken for values. */
private fun runLines(column: ColumnOutline, hide: (String) -> String): List<String> {
    val lines = column.runs.take(MOST_RUNS).map { run ->
        val cells = CellRange(run.firstRow, column.col, run.lastRow, column.col).name()
        val formula = run.formula
        when {
            formula == null -> "  $cells: values"
            formula.isEmpty() -> "  $cells: hidden formula"
            run.firstRow == run.lastRow -> "  $cells: ${hide(oneLine(formula))}"
            else -> "  $cells: ${hide(oneLine(formula))}, copied down"
        }
    }
    return if (column.runs.size > MOST_RUNS) lines + "  More rows were left out." else lines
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
