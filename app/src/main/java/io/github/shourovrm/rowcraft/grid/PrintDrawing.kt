package io.github.shourovrm.rowcraft.grid

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.engine.PrintPage
import io.github.shourovrm.rowcraft.engine.PrintText
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface
import java.io.File
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private val paperColors = GridColors(
    background = Color.White,
    text = Color.Black,
    line = Color.LightGray,
    heading = Color.White,
    headingText = Color.Black,
    accent = Color.Black,
    headingPicked = Color.White,
    filtered = Color.Black
)

/** The size of printed row numbers and column letters, in sheet units. */
private const val HEADING_UNITS = 12f

/**
 * Writes [pages] as a PDF, drawn as on the screen but on white paper; false when there are none.
 * Stops between two pages when the caller is cancelled.
 */
suspend fun WorkbookSessionInterface.writePdf(
    pages: List<PrintPage>,
    file: File,
    drawn: (Int, Int) -> Unit
): Boolean {
    if (pages.isEmpty()) return false
    val pdf = PdfDocument()
    try {
        for (sheetPages in pages.withIndex().groupBy { it.value.sheet }.values) {
            addSheet(sheetPages, pdf) { drawn(it, pages.size) }
        }
        file.outputStream().use { pdf.writeTo(it) }
    } finally {
        pdf.close()
    }
    return true
}

/** Adds one sheet's pages, each with its place in the whole PDF. */
private suspend fun WorkbookSessionInterface.addSheet(
    pages: List<IndexedValue<PrintPage>>,
    pdf: PdfDocument,
    drawn: (Int) -> Unit
) = frozenSheet(pages.first().value.sheet).use { sheet ->
    val objects = sheet.placedObjects()
    for ((index, page) in pages) {
        currentCoroutineContext().ensureActive()
        pdf.addPage(page, index + 1, sheet.drawings(page, objects))
        drawn(index + 1)
    }
}

private fun PdfDocument.addPage(page: PrintPage, number: Int, drawings: List<PaneDrawing>) {
    // Cut off, not rounded: the print system scales a page that is a point larger than its paper.
    val size = PdfDocument.PageInfo.Builder(page.width.toInt(), page.height.toInt(), number)
    val sheet = startPage(size.create())
    val paper = Size(page.width, page.height)
    // One unit of the drawing is one point of the page.
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(sheet.canvas), paper) {
        page.blocks.zip(drawings).forEach { (printed, drawing) ->
            drawCells(drawing)
            drawObjects(drawing)
            if (printed.letters) drawLetters(drawing, page.headingHeight)
            if (printed.numbers) drawNumbers(drawing, page.headingWidth)
        }
    }
    for (text in page.texts) sheet.canvas.drawText(text.text, text.x, text.y, text.paint())
    finishPage(sheet)
}

private fun WorkbookSessionInterface.drawings(
    page: PrintPage,
    objects: List<PlacedObject>
): List<PaneDrawing> = page.blocks.map { printed ->
    val block = printBlock(printed.cells, objects)
    val clip = Rect(printed.x, printed.y, printed.x + printed.width, printed.y + printed.height)
    val origin = SheetPoint(block.bounds.loaded.left, block.bounds.loaded.top)
    PaneDrawing(block, Pane(clip, origin, page.scale), paperColors, page.gridlines)
}

/** The column letters over the cells; nothing when they have no [height]. */
private fun DrawScope.drawLetters(drawing: PaneDrawing, height: Float) {
    if (height == 0f) return
    val top = drawing.pane.clip.top
    for (line in drawing.block.columns.filter { it.size > 0 }) {
        val cells = drawing.pane.rect(Area(line.start, 0.0, line.end, 0.0))
        val box = Rect(cells.left, top - height, cells.right, top)
        drawHeadingBox(drawing, box, columnName(line.index.toInt()))
    }
}

/** The row numbers left of the cells; nothing when they have no [width]. */
private fun DrawScope.drawNumbers(drawing: PaneDrawing, width: Float) {
    if (width == 0f) return
    val left = drawing.pane.clip.left
    for (line in drawing.block.rows.filter { it.size > 0 }) {
        val cells = drawing.pane.rect(Area(0.0, line.start, 0.0, line.end))
        val box = Rect(left - width, cells.top, left, cells.bottom)
        drawHeadingBox(drawing, box, (line.index + 1u).toString())
    }
}

private fun DrawScope.drawHeadingBox(drawing: PaneDrawing, box: Rect, label: String) {
    val colors = drawing.colors
    drawRect(colors.line, box.topLeft, box.size, style = Stroke(1f))
    val paint = glyphPaint(colors.headingText, HEADING_UNITS * drawing.pane.scale)
    drawGlyph(label, box.center, paint)
}

private fun PrintText.paint(): Paint {
    val style = (if (bold) Typeface.BOLD else 0) or (if (italic) Typeface.ITALIC else 0)
    val paint = Paint(TEXT_FLAGS)
    paint.typeface = Typeface.defaultFromStyle(style)
    paint.textSize = size
    paint.textAlign = across.paintAlign
    return paint
}
