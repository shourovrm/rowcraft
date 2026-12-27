package io.github.shourovrm.rowcraft.grid

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.shourovrm.rowcraft.engine.PrintPage
import io.github.shourovrm.rowcraft.engine.PrintText
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface
import java.io.OutputStream
import kotlin.math.roundToInt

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

/** Writes the active sheet as a PDF, drawn as on the screen but on white paper. */
fun WorkbookSessionInterface.writePdf(fileName: String, to: OutputStream) {
    val pdf = PdfDocument()
    try {
        val objects = placedObjects()
        printPages(fileName).forEachIndexed { index, page ->
            val size = PdfDocument.PageInfo.Builder(
                page.width.roundToInt(),
                page.height.roundToInt(),
                index + 1
            )
            val sheet = pdf.startPage(size.create())
            val paper = Size(page.width, page.height)
            // One unit of the drawing is one point of the page.
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(sheet.canvas), paper) {
                for (drawing in drawings(page, objects)) {
                    drawCells(drawing)
                    drawObjects(drawing)
                }
            }
            for (text in page.texts) sheet.canvas.drawText(text.text, text.x, text.y, text.paint())
            pdf.finishPage(sheet)
        }
        pdf.writeTo(to)
    } finally {
        pdf.close()
    }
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

private fun PrintText.paint(): Paint {
    val style = (if (bold) Typeface.BOLD else 0) or (if (italic) Typeface.ITALIC else 0)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.typeface = Typeface.defaultFromStyle(style)
    paint.textSize = size
    paint.textAlign = across.paintAlign
    return paint
}
