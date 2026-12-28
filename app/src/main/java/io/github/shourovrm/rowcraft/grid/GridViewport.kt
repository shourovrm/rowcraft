package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.abs

const val MIN_ZOOM = 0.5f
const val MAX_ZOOM = 3f

/** A point of the sheet, in sheet units from its top left corner. */
data class SheetPoint(val x: Double, val y: Double)

/** A block of the sheet, in sheet units. */
data class Area(val left: Double, val top: Double, val right: Double, val bottom: Double) {
    fun contains(other: Area): Boolean = other.left >= left &&
        other.top >= top &&
        other.right <= right &&
        other.bottom <= bottom

    /** Whether [point] is at most [reach] from the middle, across and down. */
    fun isMiddle(point: SheetPoint, reach: Double): Boolean =
        abs(point.x - (left + right) / 2) <= reach && abs(point.y - (top + bottom) / 2) <= reach
}

/**
 * What of the sheet is on screen: how far it is scrolled beyond any frozen part (`x`, `y`, in
 * sheet units) and the zoom. `screen` is the grid's size in pixels, headings included.
 */
data class GridViewport(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val zoom: Float = 1f,
    val screen: Size = Size.Zero,
    val density: Float = 1f
) {
    /** Pixels for one sheet unit. */
    val scale: Float get() = density * zoom

    /** Moved by [pixels], no further than [limit] sheet units, and never before the start. */
    fun scrolledBy(pixels: Offset, limit: SheetPoint): GridViewport = copy(
        x = (x + pixels.x / scale).coerceIn(0.0, maxOf(x, limit.x)),
        y = (y + pixels.y / scale).coerceIn(0.0, maxOf(y, limit.y))
    )

    /** Zoomed by [factor], keeping what is at [focus] (from the cells' top left) in place. */
    fun zoomedBy(factor: Float, focus: Offset): GridViewport {
        val next = copy(zoom = (zoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM))
        return next.copy(
            x = (x + focus.x / scale - focus.x / next.scale).coerceAtLeast(0.0),
            y = (y + focus.y / scale - focus.y / next.scale).coerceAtLeast(0.0)
        )
    }
}

/** One direction of the grid: the frozen length and the length the cells have, in sheet units. */
data class ScrollRoom(val frozen: Double, val body: Double)

/** The scroll along one direction that brings the sheet's [span], start and end, into sight. */
fun ScrollRoom.revealed(scroll: Double, span: Pair<Double, Double>): Double {
    val (start, end) = span
    return when {
        start < frozen -> scroll
        start - frozen < scroll -> start - frozen
        end > frozen + scroll + body -> minOf(end - frozen - body, start - frozen)
        else -> scroll
    }
}
