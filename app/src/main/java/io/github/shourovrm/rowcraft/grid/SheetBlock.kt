package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.CellView
import io.github.shourovrm.rowcraft.engine.ChartPrim
import io.github.shourovrm.rowcraft.engine.Line
import io.github.shourovrm.rowcraft.engine.SheetObject

/** A cell by its row and column, from 0. */
data class CellId(val row: Int, val column: Int)

/** What shows in a block of cells. */
data class BlockContent(
    val cells: Map<CellId, CellView> = emptyMap(),
    val merges: List<CellRange> = emptyList(),
    /** Where each merged block is, by its first cell: it may reach beyond the lines read. */
    val mergeAreas: Map<CellId, Area> = emptyMap(),
    val sparklines: Map<CellId, List<ChartPrim>> = emptyMap(),
    /** The pictures placed in cells. */
    val pictures: Map<CellId, ImageBitmap> = emptyMap()
)

/** A chart (its drawing steps) or a picture (its image) over the sheet. */
data class PlacedObject(
    val shape: SheetObject,
    val steps: List<ChartPrim> = emptyList(),
    val image: ImageBitmap? = null
) {
    val area = Area(shape.x, shape.y, shape.x + shape.width, shape.y + shape.height)
}

/** The rows and columns of one sheet, and where they are, hidden ones left out. */
data class BlockLines(val rows: List<Line>, val columns: List<Line>)

/** The part of one sheet that was read from the engine. */
data class SheetBlock(
    val sheet: Int,
    val revision: ULong,
    val lines: BlockLines,
    val content: BlockContent = BlockContent(),
    val objects: List<PlacedObject> = emptyList(),
    val bounds: BlockBounds
) {
    val rows: List<Line> get() = lines.rows
    val columns: List<Line> get() = lines.columns
}

/** The sheet's measures that go with a block, in sheet units. */
data class BlockBounds(
    /** The frozen columns' width and rows' height. */
    val frozen: Offset,
    /** The part of the scrolled cells that the block holds. */
    val loaded: Area,
    /** How far the sheet may be scrolled. */
    val end: SheetPoint
)

val Line.end: Double get() = start + size

/** The line that covers [position]; the lines are in order. */
fun List<Line>.lineAt(position: Double): Line? {
    val found = binarySearch { line ->
        when {
            line.end <= position -> -1
            line.start > position -> 1
            else -> 0
        }
    }
    return getOrNull(found)
}

fun List<Line>.line(index: Int): Line? =
    getOrNull(binarySearch { it.index.toInt().compareTo(index) })

/** Where the lines `first..last` that are here start and end; null when none of them is. */
fun List<Line>.span(first: Int, last: Int): Pair<Double, Double>? {
    val from = firstOrNull { it.index.toInt() >= first }
    val to = lastOrNull { it.index.toInt() <= last }
    if (from == null || to == null || from.start > to.start) return null
    return from.start to to.end
}

fun SheetBlock.area(range: CellRange): Area? {
    val down = rows.span(range.firstRow.toInt(), range.lastRow.toInt())
    val across = columns.span(range.firstCol.toInt(), range.lastCol.toInt())
    if (down == null || across == null) return null
    return Area(across.first, down.first, across.second, down.second)
}

fun CellRange.contains(cell: CellId): Boolean = cell.row in firstRow.toInt()..lastRow.toInt() &&
    cell.column in firstCol.toInt()..lastCol.toInt()

val CellRange.firstCell: CellId get() = CellId(firstRow.toInt(), firstCol.toInt())

fun CellId.asRange(): CellRange =
    CellRange(row.toUInt(), column.toUInt(), row.toUInt(), column.toUInt())

/** The block of cells with [first] and [second] at opposite corners. */
fun rangeBetween(first: CellId, second: CellId) = CellRange(
    minOf(first.row, second.row).toUInt(),
    minOf(first.column, second.column).toUInt(),
    maxOf(first.row, second.row).toUInt(),
    maxOf(first.column, second.column).toUInt()
)

/** The merged block [cell] is in, or the cell alone. */
fun SheetBlock.mergedRange(cell: CellId): CellRange =
    content.merges.firstOrNull { it.contains(cell) } ?: cell.asRange()

/** The cell at [point]; a merged block answers with its first cell. */
fun SheetBlock.cellAt(point: SheetPoint): CellId? {
    val row = rows.lineAt(point.y)
    val column = columns.lineAt(point.x)
    if (row == null || column == null) return null
    return mergedRange(CellId(row.index.toInt(), column.index.toInt())).firstCell
}

fun SheetBlock.cellArea(cell: CellId): Area? {
    val merged = mergedRange(cell)
    return content.mergeAreas[merged.firstCell] ?: area(merged)
}
