package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import io.github.shourovrm.rowcraft.engine.CellView
import io.github.shourovrm.rowcraft.engine.Edge
import io.github.shourovrm.rowcraft.engine.Stroke as LineKind

private const val THIN = 1f
private const val MEDIUM = 2f
private const val THICK = 3f
private const val HAIR = 0.5f
private const val DASH = 4f
private const val DOT = 1.5f

private val LineKind.width: Float
    get() = when (this) {
        LineKind.HAIR -> HAIR
        LineKind.THICK -> THICK
        LineKind.MEDIUM, LineKind.MEDIUM_DASHED, LineKind.MEDIUM_DASH_DOT,
        LineKind.MEDIUM_DASH_DOT_DOT, LineKind.SLANT_DASH_DOT -> MEDIUM
        else -> THIN
    }

/** The dash lengths in sheet units; none for a solid line. */
private val LineKind.dashes: List<Float>
    get() = when (this) {
        LineKind.DASHED, LineKind.MEDIUM_DASHED -> listOf(DASH, DOT)
        LineKind.DOTTED -> listOf(DOT, DOT)
        LineKind.DASH_DOT, LineKind.MEDIUM_DASH_DOT, LineKind.SLANT_DASH_DOT ->
            listOf(DASH, DOT, DOT, DOT)
        LineKind.DASH_DOT_DOT, LineKind.MEDIUM_DASH_DOT_DOT ->
            listOf(DASH, DOT, DOT, DOT, DOT, DOT)
        else -> emptyList()
    }

fun DrawScope.drawBorders(drawing: PaneDrawing, cell: CellView, box: Rect) {
    val sides = listOf(
        cell.left to (box.topLeft to box.bottomLeft),
        cell.top to (box.topLeft to box.topRight),
        cell.right to (box.topRight to box.bottomRight),
        cell.bottom to (box.bottomLeft to box.bottomRight)
    )
    for ((edge, ends) in sides) {
        if (edge != null) drawEdge(drawing, edge, ends)
    }
}

private fun DrawScope.drawEdge(drawing: PaneDrawing, edge: Edge, ends: Pair<Offset, Offset>) {
    val (from, to) = ends
    val scale = drawing.pane.scale
    val color = drawing.colors.onCell(edge.color, false)
    val width = edge.stroke.width * scale
    val dashes = edge.stroke.dashes
    val effect = if (dashes.isEmpty()) {
        null
    } else {
        PathEffect.dashPathEffect(FloatArray(dashes.size) { dashes[it] * scale })
    }
    if (edge.stroke == LineKind.DOUBLE) {
        val apart = if (from.x == to.x) Offset(width, 0f) else Offset(0f, width)
        drawLine(color, from - apart, to - apart, width)
        drawLine(color, from + apart, to + apart, width)
    } else {
        drawLine(color, from, to, width, pathEffect = effect)
    }
}
