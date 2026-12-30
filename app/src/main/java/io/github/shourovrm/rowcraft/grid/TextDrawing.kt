package io.github.shourovrm.rowcraft.grid

import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import io.github.shourovrm.rowcraft.engine.Across
import io.github.shourovrm.rowcraft.engine.CellView
import io.github.shourovrm.rowcraft.engine.Down

private const val PADDING_UNITS = 3f
private const val INDENT_UNITS = 9f
private const val STACKED = 255

/** Lines break at this one size, so that paper and the screen at any zoom break them alike. */
private const val LINES_SCALE = 4f

/** Where General text goes: numbers right, logical values and errors in the middle. */
val CellView.alignment: Across
    get() = when {
        across != Across.GENERAL -> across
        numeric -> Across.RIGHT
        centred -> Across.CENTER
        else -> Across.LEFT
    }

/** One cell's text on its way to the canvas: the cell's box and the paint. */
private data class CellText(
    val cell: CellView,
    val box: Rect,
    val paint: TextPaint,
    val scale: Float
) {
    val padding = PADDING_UNITS * scale
    val indent = cell.indent.toInt() * INDENT_UNITS * scale
    val width = box.width - 2 * padding - indent
}

fun DrawScope.drawCellText(drawing: PaneDrawing, cell: CellView, box: Rect) {
    val scale = drawing.pane.scale
    val paint = cell.look.paint(scale)
    val filled = cell.fill != null
    paint.color = if (cell.autoColor && !filled) {
        drawing.colors.text.toArgb()
    } else {
        drawing.colors.onCell(cell.color, filled).toArgb()
    }
    paint.isUnderlineText = cell.underline.toInt() > 0
    paint.isStrikeThruText = cell.strike
    val text = CellText(cell, box, paint, scale)
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val rotation = cell.rotation.toInt()
        when {
            rotation == STACKED -> drawLines(native, text, cell.text.toList().joinToString("\n"))
            rotation != 0 -> drawTurned(native, text)
            cell.wrap || '\n' in cell.text -> drawLines(native, text, cell.text)
            else -> drawOneLine(native, text, drawing)
        }
    }
}

private fun drawOneLine(canvas: Canvas, text: CellText, drawing: PaneDrawing) {
    val paint = text.paint
    var width = paint.measureText(text.cell.text)
    if (text.cell.shrink && width > text.width && width > 0) {
        paint.textSize *= text.width.coerceAtLeast(1f) / width
        width = paint.measureText(text.cell.text)
    }
    // A number cut short would read as a smaller one.
    val tooWide = text.cell.numeric && width > text.box.width
    val room = roomFor(text, width - text.width, drawing)
    val content = if (tooWide) hashes(text) else text.cell.text
    if (tooWide) width = paint.measureText(content)
    canvas.save()
    canvas.clipRect(room.left, room.top, room.right, room.bottom)
    canvas.drawText(content, startX(text, width), baseline(text), paint)
    canvas.restore()
}

private fun hashes(text: CellText): String =
    "#".repeat((text.width / text.paint.measureText("#")).toInt().coerceAtLeast(1))

/** The cell's box, widened when a text that is too long may run into its neighbours. */
private fun roomFor(text: CellText, missing: Float, drawing: PaneDrawing): Rect {
    val cell = text.cell
    val id = CellId(cell.row.toInt(), cell.col.toInt())
    val area = drawing.block.cellArea(id)
    if (missing <= 0 || cell.numeric || area == null) return text.box
    val units = missing.toDouble() / text.scale
    val wanted = when (cell.alignment) {
        Across.RIGHT -> Overflow(units, 0.0)
        Across.CENTER -> Overflow(units / 2, units / 2)
        else -> Overflow(0.0, units)
    }
    return drawing.pane.rect(drawing.block.spillArea(id, area, wanted))
}

private fun startX(text: CellText, width: Float): Float = when (text.cell.alignment) {
    Across.RIGHT -> text.box.right - text.padding - text.indent - width
    Across.CENTER, Across.OVER_SELECTION -> text.box.center.x - width / 2
    else -> text.box.left + text.padding + text.indent
}

private fun baseline(text: CellText): Float {
    val metrics = text.paint.fontMetrics
    return when (text.cell.down) {
        Down.TOP -> text.box.top - metrics.ascent
        Down.CENTER -> text.box.center.y - (metrics.ascent + metrics.descent) / 2
        else -> text.box.bottom - metrics.descent
    }
}

private fun drawLines(canvas: Canvas, text: CellText, content: String) {
    val shrink = text.scale / LINES_SCALE
    text.paint.textSize /= shrink
    val width = (text.width / shrink).toInt().coerceAtLeast(1)
    val alignment = when (text.cell.alignment) {
        Across.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        Across.CENTER -> Layout.Alignment.ALIGN_CENTER
        else -> Layout.Alignment.ALIGN_NORMAL
    }
    val layout = StaticLayout.Builder.obtain(content, 0, content.length, text.paint, width)
        .setAlignment(alignment)
        .build()
    val spare = text.box.height - layout.height * shrink
    val top = text.box.top + when (text.cell.down) {
        Down.TOP -> 0f
        Down.CENTER -> spare / 2
        else -> spare
    }.coerceAtLeast(0f)
    canvas.save()
    canvas.clipRect(text.box.left, text.box.top, text.box.right, text.box.bottom)
    canvas.translate(text.box.left + text.padding + text.indent, top)
    canvas.scale(shrink, shrink)
    layout.draw(canvas)
    canvas.restore()
}

private fun drawTurned(canvas: Canvas, text: CellText) {
    val center = text.box.center
    val metrics = text.paint.fontMetrics
    text.paint.textAlign = Paint.Align.CENTER
    canvas.save()
    canvas.clipRect(text.box.left, text.box.top, text.box.right, text.box.bottom)
    canvas.rotate(-text.cell.rotation.toFloat(), center.x, center.y)
    val y = center.y - (metrics.ascent + metrics.descent) / 2
    canvas.drawText(text.cell.text, center.x, y, text.paint)
    canvas.restore()
}
