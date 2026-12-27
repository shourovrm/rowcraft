package io.github.shourovrm.rowcraft.grid

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import io.github.shourovrm.rowcraft.engine.ChartPrim
import io.github.shourovrm.rowcraft.engine.TextAnchor

private const val DASH = 4f
private const val QUARTER_TURN = 90f

/** An arc of a whole circle would draw nothing, so a full one stops just short. */
private const val ALMOST_FULL = 359.99f

/** Draws a chart's steps from the current origin; one chart unit is [scale] pixels. */
fun DrawScope.drawChart(steps: List<ChartPrim>, scale: Float) {
    for (step in steps) {
        when (step) {
            is ChartPrim.Rect -> drawBox(step, scale)
            is ChartPrim.Line -> drawSeries(step, scale)
            is ChartPrim.Polygon -> drawShape(step, scale)
            is ChartPrim.Wedge -> drawWedge(step, scale)
            is ChartPrim.Circle -> drawDot(step, scale)
            is ChartPrim.Text -> drawLabel(step, scale)
        }
    }
}

private fun DrawScope.drawBox(box: ChartPrim.Rect, scale: Float) {
    val corner = Offset(box.x * scale, box.y * scale)
    val size = Size(box.w * scale, box.h * scale)
    val radius = CornerRadius(box.radius * scale)
    box.fill?.let { drawRoundRect(Color(it), corner, size, radius) }
    box.stroke?.let {
        drawRoundRect(Color(it), corner, size, radius, style = Stroke(box.strokeWidth * scale))
    }
}

/** The path through flattened `x, y` pairs. */
private fun path(points: List<Float>, scale: Float) = Path().apply {
    if (points.isEmpty()) return@apply
    val corners = points.map { it * scale }.chunked(2)
    moveTo(corners.first()[0], corners.first()[1])
    for ((x, y) in corners.drop(1)) lineTo(x, y)
}

private fun DrawScope.drawSeries(line: ChartPrim.Line, scale: Float) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH * scale, DASH * scale))
    val style = Stroke(line.width * scale, pathEffect = dash.takeIf { line.dash })
    drawPath(path(line.points, scale), Color(line.color), style = style)
}

private fun DrawScope.drawShape(polygon: ChartPrim.Polygon, scale: Float) {
    val outline = path(polygon.points, scale).apply { close() }
    drawPath(outline, Color(polygon.fill))
    polygon.stroke?.let {
        drawPath(outline, Color(it), style = Stroke(polygon.strokeWidth * scale))
    }
}

private fun DrawScope.drawWedge(wedge: ChartPrim.Wedge, scale: Float) {
    val center = Offset(wedge.cx * scale, wedge.cy * scale)
    // The engine counts radians clockwise from 12 o'clock, Android degrees from 3.
    val start = Math.toDegrees(wedge.a0.toDouble()).toFloat() - QUARTER_TURN
    val sweep = Math.toDegrees((wedge.a1 - wedge.a0).toDouble()).toFloat()
        .coerceIn(-ALMOST_FULL, ALMOST_FULL)
    val slice = Path().apply {
        arcTo(Rect(center, wedge.rOuter * scale), start, sweep, true)
        if (wedge.rInner > 0) {
            arcTo(Rect(center, wedge.rInner * scale), start + sweep, -sweep, false)
        } else {
            lineTo(center.x, center.y)
        }
        close()
    }
    drawPath(slice, Color(wedge.fill))
    wedge.stroke?.let { drawPath(slice, Color(it), style = Stroke(wedge.strokeWidth * scale)) }
}

private fun DrawScope.drawDot(dot: ChartPrim.Circle, scale: Float) {
    val center = Offset(dot.cx * scale, dot.cy * scale)
    dot.fill?.let { drawCircle(Color(it), dot.r * scale, center) }
    dot.stroke?.let {
        drawCircle(Color(it), dot.r * scale, center, style = Stroke(dot.strokeWidth * scale))
    }
}

val TextAnchor.paintAlign: Paint.Align
    get() = when (this) {
        TextAnchor.START -> Paint.Align.LEFT
        TextAnchor.MIDDLE -> Paint.Align.CENTER
        TextAnchor.END -> Paint.Align.RIGHT
    }

private fun DrawScope.drawLabel(label: ChartPrim.Text, scale: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = label.color
    paint.textSize = label.size * scale
    if (label.bold) paint.typeface = Typeface.DEFAULT_BOLD
    paint.textAlign = label.across.paintAlign
    val x = label.x * scale
    val y = label.y * scale
    val baseline = y - when (label.down) {
        TextAnchor.START -> paint.ascent()
        TextAnchor.MIDDLE -> (paint.ascent() + paint.descent()) / 2
        TextAnchor.END -> paint.descent()
    }
    drawIntoCanvas {
        val canvas = it.nativeCanvas
        canvas.save()
        canvas.rotate(Math.toDegrees(label.rotation.toDouble()).toFloat(), x, y)
        canvas.drawText(label.text, x, baseline, paint)
        canvas.restore()
    }
}
