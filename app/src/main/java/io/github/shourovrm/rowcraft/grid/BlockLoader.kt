package io.github.shourovrm.rowcraft.grid

import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CellAt
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ObjectKind
import io.github.shourovrm.rowcraft.engine.SheetObject
import io.github.shourovrm.rowcraft.engine.SheetView
import io.github.shourovrm.rowcraft.engine.Viewport
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

/** Rows and columns that may be scrolled into beyond the last used one. */
private const val SPARE_LINES = 60u

/** What the screen needs to be read for. */
data class BlockWish(val sheet: Int, val revision: ULong, val visible: Area)

fun SheetBlock.satisfies(wish: BlockWish): Boolean =
    sheet == wish.sheet && revision == wish.revision && bounds.loaded.contains(wish.visible)

/**
 * Reads the cells around [visible]: a screen's half more on every side, so that scrolling has
 * something to show while the next block is read.
 */
suspend fun WorkbookController.readBlock(visible: Area): SheetBlock = read { block(visible) }

private fun WorkbookSessionInterface.block(visible: Area): SheetBlock {
    val margin = SheetPoint((visible.right - visible.left) / 2, (visible.bottom - visible.top) / 2)
    val first = cellAt(visible.left - margin.x, visible.top - margin.y)
    val last = cellAt(visible.right + margin.x, visible.bottom + margin.y)
    val view = sheetView()
    val frozenRows = view.frozenRows.toInt()
    val frozenColumns = view.frozenCols.toInt()
    val rows = listOf(0 until frozenRows, first.row.toInt()..last.row.toInt())
    val columns = listOf(0 until frozenColumns, first.col.toInt()..last.col.toInt())
    val parts = rows.filter { !it.isEmpty() }.flatMap { down ->
        columns.filter { !it.isEmpty() }.map { across -> viewportOf(down, across) }
    }
    val lines = BlockLines(
        parts.flatMap { it.rows }.distinctBy { it.index }.sortedBy { it.index },
        parts.flatMap { it.cols }.distinctBy { it.index }.sortedBy { it.index }
    )
    return SheetBlock(
        sheet = parts.firstOrNull()?.sheet?.toInt() ?: 0,
        revision = parts.firstOrNull()?.revision ?: 0uL,
        lines = lines,
        content = content(parts),
        objects = placedObjects(),
        bounds = bounds(view, first, last)
    )
}

fun WorkbookSessionInterface.placedObjects(): List<PlacedObject> = objects().map { placed(it) }

/** The cells of one part of a printed page, without the buttons and marks for the screen. */
fun WorkbookSessionInterface.printBlock(cells: CellRange, objects: List<PlacedObject>): SheetBlock {
    val part = viewport(cells.firstRow, cells.firstCol, cells.lastRow, cells.lastCol, 0f)
    val printed = part.copy(
        cells = part.cells.map { it.copy(filterButton = false, comment = false) }
    )
    val area = areaOf(cells)
    return SheetBlock(
        sheet = part.sheet.toInt(),
        revision = part.revision,
        lines = BlockLines(part.rows, part.cols),
        content = content(listOf(printed)),
        objects = objects,
        bounds = BlockBounds(Offset.Zero, area, SheetPoint(area.right, area.bottom))
    )
}

private fun WorkbookSessionInterface.bounds(view: SheetView, first: CellAt, last: CellAt) =
    BlockBounds(
        frozen = Offset(colLeft(view.frozenCols).toFloat(), rowTop(view.frozenRows).toFloat()),
        loaded = Area(
            colLeft(first.col),
            rowTop(first.row),
            colLeft(last.col + 1u),
            rowTop(last.row + 1u)
        ),
        end = SheetPoint(
            colLeft(maxOf(view.usedCols, last.col) + SPARE_LINES),
            rowTop(maxOf(view.usedRows, last.row) + SPARE_LINES)
        )
    )

private fun WorkbookSessionInterface.viewportOf(rows: IntRange, columns: IntRange): Viewport =
    viewport(
        rows.first.toUInt(),
        columns.first.toUInt(),
        rows.last.toUInt(),
        columns.last.toUInt(),
        0f
    )

private fun WorkbookSessionInterface.content(parts: List<Viewport>): BlockContent {
    val cells = parts.flatMap { it.cells }.associateBy { CellId(it.row.toInt(), it.col.toInt()) }
    val sparklines = parts.flatMap { it.sparklines }
        .associate { CellId(it.row.toInt(), it.col.toInt()) to it.prims }
    val pictures = cells.filterValues { it.picture }.mapNotNull { (id, cell) ->
        decoded(cellPicture(cell.row, cell.col))?.let { id to it }
    }
    val merges = parts.flatMap { it.merges }.distinct()
    val mergeAreas = merges.associate { it.firstCell to areaOf(it) }
    return BlockContent(cells, merges, mergeAreas, sparklines, pictures.toMap())
}

private fun WorkbookSessionInterface.areaOf(cells: CellRange) = Area(
    colLeft(cells.firstCol),
    rowTop(cells.firstRow),
    colLeft(cells.lastCol + 1u),
    rowTop(cells.lastRow + 1u)
)

private fun WorkbookSessionInterface.placed(shape: SheetObject): PlacedObject = when (shape.kind) {
    ObjectKind.CHART -> PlacedObject(
        shape,
        steps = chartPrims(shape.index, shape.width.toFloat(), shape.height.toFloat())
    )
    ObjectKind.PICTURE -> PlacedObject(shape, image = decoded(imageBytes(shape.index)))
}

private fun decoded(bytes: ByteArray?): ImageBitmap? = bytes?.let {
    BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap()
}
