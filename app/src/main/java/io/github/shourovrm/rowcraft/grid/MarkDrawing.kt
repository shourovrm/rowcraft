package io.github.shourovrm.rowcraft.grid

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.shourovrm.rowcraft.engine.CellIcon
import io.github.shourovrm.rowcraft.engine.CellView

private const val COMMENT_UNITS = 6f
private const val ICON_UNITS = 12f
private const val BOX_UNITS = 14f
private const val USUAL_ICONS = 3
private const val GLYPH_SHARE = 0.75f
private const val LOW = 0xFFD93025
private const val MIDDLE = 0xFFF2A600
private const val HIGH = 0xFF188038
private const val NOTE = 0xFFD93025
private const val THREAD = 0xFF7B1FA2

/** A character centred on [at]. */
fun DrawScope.drawGlyph(glyph: String, at: Offset, paint: Paint) {
    paint.textAlign = Paint.Align.CENTER
    val y = at.y - (paint.ascent() + paint.descent()) / 2
    drawIntoCanvas { it.nativeCanvas.drawText(glyph, at.x, y, paint) }
}

fun glyphPaint(color: Color, size: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).also {
    it.color = color.toArgb()
    it.textSize = size
}

fun DrawScope.drawMarks(drawing: PaneDrawing, cell: CellView, box: Rect) {
    val scale = drawing.pane.scale
    cell.icon?.let { drawIcon(it, box, scale) }
    cell.checkbox?.let { drawCheckbox(drawing, box, it) }
    if (cell.comment) drawComment(box, cell.threadedComment, scale)
    if (cell.filterButton) drawFilterButton(drawing, box, cell.filtered)
    val id = CellId(cell.row.toInt(), cell.col.toInt())
    drawing.block.content.pictures[id]?.let {
        drawImage(
            it,
            dstOffset = IntOffset(box.left.toInt(), box.top.toInt()),
            dstSize = IntSize(box.width.toInt(), box.height.toInt())
        )
    }
}

private fun DrawScope.drawIcon(icon: CellIcon, box: Rect, scale: Float) {
    val count = icon.set.firstOrNull()?.digitToIntOrNull() ?: USUAL_ICONS
    val index = icon.index.toInt()
    val color = when (index) {
        0 -> Color(LOW)
        count - 1 -> Color(HIGH)
        else -> Color(MIDDLE)
    }
    val arrows = "Arrow" in icon.set
    val glyph = when {
        !arrows -> "●"
        index == 0 -> "↓"
        index == count - 1 -> "↑"
        else -> "→"
    }
    val size = ICON_UNITS * scale
    drawGlyph(glyph, Offset(box.left + size / 2, box.center.y), glyphPaint(color, size))
}

private fun DrawScope.drawCheckbox(drawing: PaneDrawing, box: Rect, ticked: Boolean) {
    val side = BOX_UNITS * drawing.pane.scale
    val corner = box.center - Offset(side / 2, side / 2)
    drawRect(drawing.colors.text, corner, Size(side, side), style = Stroke(2f))
    if (ticked) drawGlyph("✓", box.center, glyphPaint(drawing.colors.text, side))
}

private fun DrawScope.drawComment(box: Rect, threaded: Boolean, scale: Float) {
    val side = COMMENT_UNITS * scale
    val triangle = Path().apply {
        moveTo(box.right - side, box.top)
        lineTo(box.right, box.top)
        lineTo(box.right, box.top + side)
        close()
    }
    drawPath(triangle, Color(if (threaded) THREAD else NOTE))
}

private fun DrawScope.drawFilterButton(drawing: PaneDrawing, box: Rect, filtered: Boolean) {
    val side = FILTER_BUTTON.toFloat() * drawing.pane.scale
    val corner = Offset(box.right - side, box.bottom - side)
    val colors = drawing.colors
    drawRect(colors.heading, corner, Size(side, side))
    drawRect(colors.line, corner, Size(side, side), style = Stroke(1f))
    val color = if (filtered) colors.filtered else colors.headingText
    val glyph = if (filtered) "▼" else "▾"
    drawGlyph(glyph, corner + Offset(side / 2, side / 2), glyphPaint(color, side * GLYPH_SHARE))
}

fun DrawScope.drawSparklines(drawing: PaneDrawing) {
    for ((cell, steps) in drawing.block.content.sparklines) {
        val box = drawing.block.cellArea(cell)?.let { drawing.pane.rect(it) } ?: continue
        translate(box.left, box.top) { drawChart(steps, drawing.pane.scale) }
    }
}
