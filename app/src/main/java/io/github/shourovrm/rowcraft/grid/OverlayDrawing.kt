package io.github.shourovrm.rowcraft.grid

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.engine.CellRange

private const val SELECTION_ALPHA = 0.12f
private const val HANDLE_DP = 6f
private const val ENTRY_TEXT_POINTS = 11f
private const val ENTRY_PADDING_UNITS = 3f
private const val ARROW_SHARE = 0.66f
private val REFERENCE_COLORS = listOf(
    Color(color = 0xFF1A73E8),
    Color(color = 0xFFD93025),
    Color(color = 0xFF9334E6),
    Color(color = 0xFF188038),
    Color(color = 0xFFE8710A),
    Color(color = 0xFF007B83)
)

fun referenceColor(index: Int): Color = REFERENCE_COLORS[index % REFERENCE_COLORS.size]

/** A range outlined on the grid in its colour. */
data class Outlined(val range: CellRange, val color: Color)

/** What lies over one pane's cells: charts, pictures, selection, references and the entry. */
data class Overlay(
    val drawing: PaneDrawing,
    val selection: List<CellRange>,
    val references: List<Outlined>,
    /** The entry whose cell is on this sheet. */
    val entry: CellEntry?
)

fun DrawScope.drawOverlay(overlay: Overlay) {
    val clip = overlay.drawing.pane.clip
    clipRect(clip.left, clip.top, clip.right, clip.bottom) {
        drawObjects(overlay.drawing)
        val accent = overlay.drawing.colors.accent
        for (range in overlay.selection) drawRange(overlay.drawing, Outlined(range, accent))
        for (reference in overlay.references) drawRange(overlay.drawing, reference)
        overlay.entry?.let { drawEntry(overlay.drawing, it) }
    }
}

private fun DrawScope.drawObjects(drawing: PaneDrawing) {
    for (placed in drawing.block.objects) {
        val box = drawing.pane.rect(placed.area)
        if (!box.overlaps(drawing.pane.clip)) continue
        val image = placed.image
        if (image != null) {
            drawImage(
                image,
                dstOffset = IntOffset(box.left.toInt(), box.top.toInt()),
                dstSize = IntSize(box.width.toInt(), box.height.toInt())
            )
        } else {
            drawRect(Color.White, box.topLeft, box.size)
            translate(box.left, box.top) { drawChart(placed.steps, drawing.pane.scale) }
        }
    }
}

private fun DrawScope.drawRange(drawing: PaneDrawing, outlined: Outlined) {
    val box: Rect = drawing.block.area(outlined.range)?.let { drawing.pane.rect(it) } ?: return
    drawRect(outlined.color.copy(alpha = SELECTION_ALPHA), box.topLeft, box.size)
    drawRect(outlined.color, box.topLeft, box.size, style = Stroke(2 * density))
}

/** The typed text, live in its cell and as long as it is. */
private fun DrawScope.drawEntry(drawing: PaneDrawing, entry: CellEntry) {
    val id = CellId(entry.row, entry.column)
    val box = drawing.block.cellArea(id)?.let { drawing.pane.rect(it) } ?: return
    val paint = glyphPaint(drawing.colors.text, 0f)
    paint.textSize = ENTRY_TEXT_POINTS * UNITS_PER_POINT * drawing.pane.scale
    paint.textAlign = Paint.Align.LEFT
    val padding = ENTRY_PADDING_UNITS * drawing.pane.scale
    val wide = maxOf(box.width, paint.measureText(entry.text) + 2 * padding)
    val grown = Rect(box.left, box.top, box.left + wide, box.bottom)
    drawRect(drawing.colors.background, grown.topLeft, grown.size)
    drawRect(drawing.colors.accent, grown.topLeft, grown.size, style = Stroke(2 * density))
    paint.color = drawing.colors.text.toArgb()
    val y = grown.center.y - (paint.ascent() + paint.descent()) / 2
    drawIntoCanvas { it.nativeCanvas.drawText(entry.text, grown.left + padding, y, paint) }
}

/** The handles, the drop-down arrow and the line a heading edge is dragged to. */
fun DrawScope.drawControls(headings: Headings, drag: HandleDrag?) {
    val scene = headings.scene
    val colors = headings.colors
    val radius = HANDLE_DP * density
    for (handle in scene.handles) {
        drawCircle(colors.background, radius, handle.at)
        drawCircle(colors.accent, radius, handle.at, style = Stroke(2 * density))
    }
    scene.choiceArrow?.let {
        drawRect(colors.heading, it.topLeft, it.size)
        drawGlyph("▾", it.center, glyphPaint(colors.headingText, it.width * ARROW_SHARE))
    }
    if (drag?.size == null) return
    if (drag.handle is Touched.ColumnEdge) {
        drawLine(colors.accent, Offset(drag.at.x, 0f), Offset(drag.at.x, size.height), 2 * density)
    } else {
        drawLine(colors.accent, Offset(0f, drag.at.y), Offset(size.width, drag.at.y), 2 * density)
    }
}
