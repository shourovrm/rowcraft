package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import io.github.shourovrm.rowcraft.document.WorkbookState
import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.engine.Line

private const val TEXT_DP = 12f

/** The row numbers and column letters. */
data class Headings(val scene: Scene, val state: WorkbookState, val colors: GridColors)

/** One column's letter or row's number in its box. */
private data class Heading(val box: Rect, val label: String, val picked: Boolean)

fun DrawScope.drawHeadings(headings: Headings) {
    val layout = headings.scene.layout
    val header = layout.header
    drawRect(headings.colors.heading, Offset.Zero, size.copy(height = header.y))
    drawRect(headings.colors.heading, Offset.Zero, size.copy(width = header.x))
    val split = Offset(
        header.x + layout.frozen.x * layout.view.scale,
        header.y + layout.frozen.y * layout.view.scale
    )
    // The scrolled headings first, then the frozen ones, each cut to its own part.
    val columns = headings.scene.block.columns.partition { it.start >= layout.frozen.x }
    drawColumnLetters(headings, columns.first, split.x to size.width)
    drawColumnLetters(headings, columns.second, header.x to split.x)
    val rows = headings.scene.block.rows.partition { it.start >= layout.frozen.y }
    drawRowNumbers(headings, rows.first, split.y to size.height)
    drawRowNumbers(headings, rows.second, header.y to split.y)
    drawLine(headings.colors.line, Offset(0f, header.y), Offset(size.width, header.y))
    drawLine(headings.colors.line, Offset(header.x, 0f), Offset(header.x, size.height))
}

private fun DrawScope.drawColumnLetters(
    headings: Headings,
    lines: List<Line>,
    span: Pair<Float, Float>
) {
    val layout = headings.scene.layout
    val bottom = layout.header.y
    val top = headings.scene.outline.gutter.y
    val picked = headings.state.selection.ranges
    clipRect(span.first, top, span.second, bottom) {
        for (line in lines) {
            val from = layout.screenPoint(SheetPoint(line.start, 0.0), end = false).x
            val to = layout.screenPoint(SheetPoint(line.end, 0.0), end = true).x
            val index = line.index.toInt()
            val box = Rect(from, top, to, bottom)
            val selected = picked.any { index in it.firstCol.toInt()..it.lastCol.toInt() }
            drawHeading(headings, Heading(box, columnName(index), selected))
        }
    }
}

private fun DrawScope.drawRowNumbers(
    headings: Headings,
    lines: List<Line>,
    span: Pair<Float, Float>
) {
    val layout = headings.scene.layout
    val right = layout.header.x
    val left = headings.scene.outline.gutter.x
    val picked = headings.state.selection.ranges
    val filtered = headings.state.sheet.filteredRows
    clipRect(left, span.first, right, span.second) {
        for (line in lines) {
            val from = layout.screenPoint(SheetPoint(0.0, line.start), end = false).y
            val to = layout.screenPoint(SheetPoint(0.0, line.end), end = true).y
            val box = Rect(left, from, right, to)
            val selected = picked.any { line.index in it.firstRow..it.lastRow }
            val blue = filtered != null && line.index in filtered.first..filtered.last
            val colors = headings.colors
            val shown = if (blue) colors.copy(headingText = colors.filtered) else colors
            val number = (line.index + 1u).toString()
            drawHeading(headings.copy(colors = shown), Heading(box, number, selected))
        }
    }
}

private fun DrawScope.drawHeading(headings: Headings, heading: Heading) {
    val colors = headings.colors
    val box = heading.box
    if (heading.picked) drawRect(colors.headingPicked, box.topLeft, box.size)
    drawLine(colors.line, box.topRight, box.bottomRight)
    drawLine(colors.line, box.bottomLeft, box.bottomRight)
    val size = TEXT_DP * headings.scene.layout.view.density
    drawGlyph(heading.label, box.center, glyphPaint(colors.headingText, size))
}
