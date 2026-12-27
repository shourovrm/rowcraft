package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.graphics.drawscope.DrawScope
import io.github.shourovrm.rowcraft.engine.ChartPrim

/** Draws a chart's steps from the current origin; one chart unit is [scale] pixels. */
fun DrawScope.drawChart(steps: List<ChartPrim>, scale: Float) = Unit
