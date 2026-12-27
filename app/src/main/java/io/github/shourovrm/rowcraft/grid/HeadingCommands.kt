package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.FitText

/** The rows or columns a heading's menu works on, as engine commands name them. */
data class HeadingSpan(val isRow: Boolean, val first: Int, val last: Int) {
    /** The commands' parameter: `rows` as `2:5`, or `cols` as `B:D`. */
    val parameter: Pair<String, String> =
        if (isRow) "rows" to "${first + 1}:${last + 1}" else "cols" to columnNames(first, last)
}

fun HeadingLine.span(range: CellRange): HeadingSpan = if (isRow) {
    HeadingSpan(true, range.firstRow.toInt(), range.lastRow.toInt())
} else {
    HeadingSpan(false, range.firstCol.toInt(), range.lastCol.toInt())
}

/** With the lines next to the span that show, so that what is hidden between comes back. */
fun HeadingSpan.withNeighbours(block: SheetBlock?): HeadingSpan {
    val lines = block?.let { if (isRow) it.rows else it.columns }.orEmpty()
    val before = lines.lastOrNull { it.index.toInt() < first }?.index?.toInt()
    val after = lines.firstOrNull { it.index.toInt() > last }?.index?.toInt()
    // Lines hidden at the very start have no neighbour before them.
    return copy(first = before ?: 0, last = after ?: last)
}

fun WorkbookController.resize(line: HeadingLine, size: Double) {
    val span = HeadingSpan(line.isRow, line.index, line.index)
    val measure = if (line.isRow) "height" else "width"
    val command = if (line.isRow) "home.rowHeight" else "home.columnWidth"
    run(command, span.parameter, measure to size)
}

/** Freezes the rows or columns up to the one pressed, leaving the other direction as it is. */
fun WorkbookController.freezeThrough(line: HeadingLine) {
    val sheet = state.value?.sheet ?: return
    val row = if (line.isRow) line.index + 1 else sheet.frozenRows.toInt()
    val column = if (line.isRow) sheet.frozenCols.toInt() else line.index + 1
    run("view.freezePanes", "cell" to cellName(row, column))
}

/** A text's width in sheet units, for autofit. */
fun interface TextWidth {
    fun of(text: FitText): Float
}

/** The width each column needs: its widest text and the room around it. */
fun fittedWidths(texts: List<FitText>, width: TextWidth): Map<Int, Float> =
    texts.groupBy { it.col.toInt() }.mapValues { (_, column) ->
        column.maxOf { width.of(it) + it.extra }
    }

fun WorkbookController.autofit(span: HeadingSpan, width: TextWidth) {
    if (span.isRow) {
        run("home.autofitRowHeight", span.parameter)
        return
    }
    edit {
        val texts = fitTexts(span.first.toUInt(), span.last.toUInt())
        for ((column, needed) in fittedWidths(texts, width)) {
            val cols = columnNames(column, column)
            execute("home.columnWidth", jsonObject("cols" to cols, "width" to needed))
        }
    }
}
