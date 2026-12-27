package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import io.github.shourovrm.rowcraft.engine.CellView
import io.github.shourovrm.rowcraft.engine.DataBar

private const val BAR_ALPHA = 0.55f

/** One pane's cells and what they are drawn with. */
data class PaneDrawing(
    val block: SheetBlock,
    val pane: Pane,
    val colors: GridColors,
    val gridlines: Boolean
) {
    /** The cells that reach into the pane, each with its box on screen. */
    val boxes: List<Pair<CellView, Rect>> = block.content.cells.mapNotNull { (id, cell) ->
        block.cellArea(id)
            ?.let { pane.rect(it) }
            ?.takeIf { it.overlaps(pane.clip) }
            ?.let { cell to it }
    }
}

/** Gridlines, fills and bars first, then texts, then borders and marks over them. */
fun DrawScope.drawCells(drawing: PaneDrawing) {
    val clip = drawing.pane.clip
    clipRect(clip.left, clip.top, clip.right, clip.bottom) {
        drawRect(drawing.colors.background, clip.topLeft, clip.size)
        if (drawing.gridlines) drawGridlines(drawing)
        drawMergedGround(drawing)
        for ((cell, box) in drawing.boxes) drawGround(cell, box)
        for ((cell, box) in drawing.boxes) {
            if (cell.text.isNotEmpty()) drawCellText(drawing, cell, box)
        }
        for ((cell, box) in drawing.boxes) {
            drawBorders(drawing, cell, box)
            drawMarks(drawing, cell, box)
        }
        drawSparklines(drawing)
    }
}

private fun DrawScope.drawGridlines(drawing: PaneDrawing) {
    val pane = drawing.pane
    val clip = pane.clip
    for (line in drawing.block.columns) {
        val x = pane.rect(Area(line.start, 0.0, line.end, 0.0)).right
        if (x in clip.left..clip.right) {
            drawLine(drawing.colors.line, Offset(x, clip.top), Offset(x, clip.bottom))
        }
    }
    for (line in drawing.block.rows) {
        val y = pane.rect(Area(0.0, line.start, 0.0, line.end)).bottom
        if (y in clip.top..clip.bottom) {
            drawLine(drawing.colors.line, Offset(clip.left, y), Offset(clip.right, y))
        }
    }
}

/** A merged block has no gridlines inside. */
private fun DrawScope.drawMergedGround(drawing: PaneDrawing) {
    for (merge in drawing.block.content.merges) {
        val box = drawing.block.area(merge)?.let { drawing.pane.rect(it) } ?: continue
        val inside = box.deflate(1f)
        drawRect(drawing.colors.background, inside.topLeft, inside.size)
    }
}

private fun DrawScope.drawGround(cell: CellView, box: Rect) {
    cell.fill?.let { drawRect(Color(it), box.topLeft, box.size) }
    cell.bar?.let { drawBar(it, box) }
}

private fun DrawScope.drawBar(bar: DataBar, box: Rect) {
    val inside = box.deflate(2f)
    val size = inside.size.copy(width = inside.width * bar.fraction)
    val color = Color(bar.color).copy(alpha = BAR_ALPHA)
    if (bar.gradient) {
        val brush = Brush.horizontalGradient(
            listOf(color, color.copy(alpha = 0f)),
            startX = inside.left,
            endX = inside.left + size.width
        )
        drawRect(brush, inside.topLeft, size)
    } else {
        drawRect(color, inside.topLeft, size)
    }
}
