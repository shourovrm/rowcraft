package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ChartInfo

/** A new chart is no wider than a phone's screen, in sheet units. */
private const val CHART_WIDTH = 320
private const val CHART_HEIGHT = 200
private const val LAST_COLUMN = 16_383

enum class ChartType(val engineName: String) {
    COLUMN("column"),
    BAR("bar"),
    LINE("line"),
    PIE("pie")
}

/** The type of a chart as the file names it, such as `ColumnClustered`; null for other types. */
fun chartTypeOf(kind: String): ChartType? =
    ChartType.entries.firstOrNull { kind.startsWith(it.engineName, ignoreCase = true) }

/** Beside the data with one empty column between, so that it covers none of it. */
fun chartAnchor(data: CellRange): String {
    val column = (data.lastCol.toInt() + 2).coerceAtMost(LAST_COLUMN)
    return cellName(data.firstRow.toInt(), column)
}

fun newChartCommand(data: CellRange, type: ChartType): Command = command(
    "insert.chart",
    "range" to data.name(),
    "type" to type.engineName,
    "at" to chartAnchor(data),
    "width" to CHART_WIDTH,
    "height" to CHART_HEIGHT
)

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
