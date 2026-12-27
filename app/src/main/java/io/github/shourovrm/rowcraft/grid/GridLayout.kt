package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/** Where sheet points are on the screen: headings, then frozen cells, then scrolled cells. */
data class GridLayout(
    val view: GridViewport,
    /** The headings' width and height in pixels. */
    val header: Offset,
    /** The frozen columns' width and rows' height, in sheet units. */
    val frozen: Offset
) {
    private val scale get() = view.scale

    /** The part of the sheet that the scrolled pane shows. */
    fun visible(): Area {
        val left = frozen.x + view.x
        val top = frozen.y + view.y
        val width = (view.screen.width - header.x) / scale - frozen.x
        val height = (view.screen.height - header.y) / scale - frozen.y
        return Area(left, top, left + width, top + height)
    }

    fun sheetPoint(at: Offset): SheetPoint {
        val x = ((at.x - header.x) / scale).toDouble()
        val y = ((at.y - header.y) / scale).toDouble()
        return SheetPoint(
            if (x < frozen.x) x else x + view.x,
            if (y < frozen.y) y else y + view.y
        )
    }

    /** [end] is true for a right or bottom edge, which on the frozen line stays frozen. */
    fun screenPoint(point: SheetPoint, end: Boolean): Offset {
        val frozenX = if (end) point.x <= frozen.x else point.x < frozen.x
        val frozenY = if (end) point.y <= frozen.y else point.y < frozen.y
        val x = if (frozenX) point.x else point.x - view.x
        val y = if (frozenY) point.y else point.y - view.y
        return Offset(header.x + (x * scale).toFloat(), header.y + (y * scale).toFloat())
    }

    /** The scrolled pane first, so that the frozen ones are drawn over it. */
    fun panes(): List<Pane> {
        val split = Offset(header.x + frozen.x * scale, header.y + frozen.y * scale)
        val columns = listOf(
            Span(split.x, view.screen.width, frozen.x + view.x),
            Span(header.x, split.x, 0.0)
        )
        val rows = listOf(
            Span(split.y, view.screen.height, frozen.y + view.y),
            Span(header.y, split.y, 0.0)
        )
        return rows.flatMap { row -> columns.map { column -> pane(column, row) } }
            .filter { !it.clip.isEmpty }
    }

    private fun pane(column: Span, row: Span) = Pane(
        Rect(column.from, row.from, column.to, row.to),
        SheetPoint(column.origin, row.origin),
        scale
    )

    /** The viewport that shows [cell] whole, or its start when it is too big. */
    fun revealing(cell: Area): GridViewport {
        val across = ScrollRoom(frozen.x.toDouble(), visible().let { it.right - it.left })
        val down = ScrollRoom(frozen.y.toDouble(), visible().let { it.bottom - it.top })
        return view.copy(
            x = across.revealed(view.x, cell.left to cell.right).coerceAtLeast(0.0),
            y = down.revealed(view.y, cell.top to cell.bottom).coerceAtLeast(0.0)
        )
    }

    private data class Span(val from: Float, val to: Float, val origin: Double)
}

/** One scrolling part of the screen: [clip] shows the sheet from [origin]. */
data class Pane(val clip: Rect, val origin: SheetPoint, val scale: Float) {
    fun rect(area: Area): Rect = Rect(
        clip.left + ((area.left - origin.x) * scale).toFloat(),
        clip.top + ((area.top - origin.y) * scale).toFloat(),
        clip.left + ((area.right - origin.x) * scale).toFloat(),
        clip.top + ((area.bottom - origin.y) * scale).toFloat()
    )
}

/** Frozen lines that would cover more than half of the cells' room scroll instead. */
fun usableFrozen(frozen: Offset, view: GridViewport, header: Offset): Offset {
    val halfWidth = (view.screen.width - header.x) / 2
    val halfHeight = (view.screen.height - header.y) / 2
    return Offset(
        if (frozen.x * view.scale > halfWidth) 0f else frozen.x,
        if (frozen.y * view.scale > halfHeight) 0f else frozen.y
    )
}
