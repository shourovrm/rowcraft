package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.shourovrm.rowcraft.engine.OutlineGroupView

private const val BUTTON = 0.8f

/** The brackets and − / + buttons of row and column groups, beside the headings. */
fun DrawScope.drawOutline(headings: Headings) {
    val outline = headings.scene.outline
    for (group in outline.rows) drawGroup(headings, group, true)
    for (group in outline.columns) drawGroup(headings, group, false)
}

private fun DrawScope.drawGroup(headings: Headings, group: OutlineGroupView, rows: Boolean) {
    val scene = headings.scene
    val layout = scene.layout
    val lines = if (rows) scene.block.rows else scene.block.columns
    val level = scene.outline.level
    val across = (group.level.toInt() - 1) * level + level / 2
    fun point(position: Double): Offset {
        val at = if (rows) SheetPoint(0.0, position) else SheetPoint(position, 0.0)
        val screen = layout.screenPoint(at, end = false)
        return if (rows) Offset(across, screen.y) else Offset(screen.x, across)
    }
    val color = headings.colors.headingText
    lines.span(group.start.toInt(), group.end.toInt())?.let {
        val from = point(it.first)
        val to = point(it.second)
        val visible = if (rows) to.y > layout.header.y else to.x > layout.header.x
        if (visible) drawLine(color, from, to, 2f)
    }
    val after = lines.line(group.end.toInt() + 1) ?: return
    val center = point(after.start + after.size / 2)
    val side = level * BUTTON
    drawRect(color, center - Offset(side / 2, side / 2), Size(side, side), style = Stroke(1f))
    val sign = if (group.collapsed) "+" else "−"
    drawGlyph(sign, center, glyphPaint(color, side))
}
