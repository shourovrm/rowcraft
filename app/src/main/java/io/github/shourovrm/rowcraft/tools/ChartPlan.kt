package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ChartInfo

/** A new chart is no wider than a phone's screen, in sheet units. */
private const val CHART_WIDTH = 320
private const val CHART_HEIGHT = 200
private const val CHART_COLUMNS = 5u
private const val CHART_ROWS = 10u
private const val LAST_COLUMN = 16_383u
private const val LAST_ROW = 1_048_575u
private const val COLOURFUL_STYLE = 2

enum class ChartType(val engineName: String) {
    COLUMN("column"),
    BAR("bar"),
    LINE("line"),
    PIE("pie")
}

/** The type of a chart as the file names it, such as `ColumnClustered`; null for other types. */
fun chartTypeOf(kind: String): ChartType? =
    ChartType.entries.firstOrNull { kind.startsWith(it.engineName, ignoreCase = true) }

/**
 * The cells a new chart covers when they have the usual size. It stands beside the data with one
 * empty column between, so that it covers none of it.
 */
fun chartCells(data: CellRange): CellRange {
    val column = (data.lastCol + 2u).coerceAtMost(LAST_COLUMN)
    return CellRange(
        firstRow = data.firstRow,
        firstCol = column,
        lastRow = (data.firstRow + CHART_ROWS - 1u).coerceAtMost(LAST_ROW),
        lastCol = (column + CHART_COLUMNS - 1u).coerceAtMost(LAST_COLUMN)
    )
}

fun newChartCommands(data: CellRange, type: ChartType): List<Command> {
    val cells = chartCells(data)
    val insert = command(
        "insert.chart",
        "range" to data.name(),
        "type" to type.engineName,
        "at" to cellName(cells.firstRow.toInt(), cells.firstCol.toInt()),
        "width" to CHART_WIDTH,
        "height" to CHART_HEIGHT
    )
    // The engine draws a new chart in greys. Without an id this is about the chart just added.
    return listOf(insert, command("chart.set", "style" to COLOURFUL_STYLE))
}

/** A chart's settings while its editor is open; [palette] stays null to keep the colours. */
data class ChartDraft(
    val type: ChartType?,
    val title: String,
    val legend: String,
    val xTitle: String,
    val yTitle: String,
    val palette: String? = null
)

fun chartDraft(info: ChartInfo) = ChartDraft(
    chartTypeOf(info.kind),
    info.title,
    info.legend,
    info.xTitle,
    info.yTitle
)

/** The type is sent only when it changed, so a stacked or other variant stays as it was. */
fun chartCommands(id: Int, info: ChartInfo, draft: ChartDraft): List<Command> {
    val set = command(
        "chart.set",
        "chart" to id,
        "type" to draft.type?.takeIf { it != chartTypeOf(info.kind) }?.engineName,
        "title" to draft.title,
        "legend" to draft.legend,
        "xTitle" to draft.xTitle,
        "yTitle" to draft.yTitle
    )
    val colors = draft.palette?.let {
        command("chart.changeColors", "chart" to id, "palette" to it)
    }
    return listOfNotNull(set, colors)
}

fun deleteChartCommand(id: Int): Command = command("chart.delete", "chart" to id)
