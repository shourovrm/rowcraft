package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.shourovrm.rowcraft.engine.OutlineGroupView

private const val BUTTON = 0.8f

/** Where the groups of one level are drawn: a strip beside the row or column headings. */
private class Gutter(val headings: Headings, val rows: Boolean, groupLevel: Int) {
    private val scene = headings.scene
    val level = scene.outline.level
    val lines = if (rows) scene.block.rows else scene.block.columns
    private val across = (groupLevel - 1) * level + level / 2

    fun point(position: Double): Offset {
        val at = if (rows) SheetPoint(0.0, position) else SheetPoint(position, 0.0)
        val screen = scene.layout.screenPoint(at, end = false)
        return if (rows) Offset(across, screen.y) else Offset(screen.x, across)
    }

    /** Whether [end] of a bracket is still outside the headings' corner. */
    fun shows(end: Offset): Boolean {
        val corner = scene.layout.header
        return if (rows) end.y > corner.y else end.x > corner.x
    }
}

/** The brackets and − / + buttons of row and column groups, beside the headings. */
fun DrawScope.drawOutline(headings: Headings) {
    val outline = headings.scene.outline
    for (group in outline.rows) drawGroup(Gutter(headings, true, group.level.toInt()), group)
    for (group in outline.columns) drawGroup(Gutter(headings, false, group.level.toInt()), group)
}

private fun DrawScope.drawGroup(gutter: Gutter, group: OutlineGroupView) {
    val color = gutter.headings.colors.headingText
    gutter.lines.span(group.start.toInt(), group.end.toInt())?.let {
        val end = gutter.point(it.second)
        if (gutter.shows(end)) drawLine(color, gutter.point(it.first), end, 2f)
    }
    val after = gutter.lines.line(group.end.toInt() + 1) ?: return
    val sign = if (group.collapsed) "+" else "−"
    val center = gutter.point(after.start + after.size / 2)
    drawButton(sign, Rect(center, gutter.level * BUTTON / 2), color)
}

private fun DrawScope.drawButton(sign: String, button: Rect, color: Color) {
    drawRect(color, button.topLeft, button.size, style = Stroke(1f))
    drawGlyph(sign, button.center, glyphPaint(color, button.width))
}
