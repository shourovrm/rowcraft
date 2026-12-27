package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ChartInfo

private val typeLabels = listOf(
    ChartType.COLUMN to R.string.tool_chart_column,
    ChartType.BAR to R.string.tool_chart_bar,
    ChartType.LINE to R.string.tool_chart_line,
    ChartType.PIE to R.string.tool_chart_pie
)

private val legendLabels = listOf(
    "none" to R.string.tool_legend_none,
    "top" to R.string.tool_legend_top,
    "bottom" to R.string.tool_legend_bottom,
    "left" to R.string.tool_legend_left,
    "right" to R.string.tool_legend_right
)

private val paletteLabels = listOf(
    "colorful" to R.string.tool_palette_colorful,
    "monochrome" to R.string.tool_palette_mono,
    "accent1" to R.string.tool_palette_1,
    "accent2" to R.string.tool_palette_2,
    "accent3" to R.string.tool_palette_3
)

@Composable
fun NewChartSheet(controller: WorkbookController, close: () -> Unit) {
    val data = engineValue<CellRange?>(controller, null) { dataBlock() }
    var type by remember { mutableStateOf(ChartType.COLUMN) }
    SheetFrame(R.string.tool_chart, close) {
        ChoiceChips(typeLabels, type) { type = it }
        val block = data ?: return@SheetFrame
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_tool_chart), null, Modifier.size(48.dp))
            Text(
                stringResource(R.string.tool_chart_data, block.name()),
                Modifier.padding(start = 16.dp)
            )
        }
        ConfirmButton(R.string.tool_insert, !block.isSingleCell()) {
            controller.entries.commit()
            val inserted = controller.sendTogether(newChartCommands(block, type))
            inserted.invokeOnCompletion { controller.reveal(chartCells(block)) }
            close()
        }
    }
}

@Composable
fun EditChartSheet(controller: WorkbookController, id: Int, close: () -> Unit) {
    var loaded by remember(id) { mutableStateOf<Pair<ChartInfo, ChartDraft>?>(null) }
    LaunchedEffect(id) {
        val info = controller.query { chartInfo(id.toUInt()) }
        loaded = info?.let { it to chartDraft(it) }
    }
    SheetFrame(R.string.tool_edit_chart, close) {
        val (info, draft) = loaded ?: return@SheetFrame
        ChartForm(draft) { loaded = info to it }
        ConfirmButton(R.string.tool_apply) {
            controller.sendTogether(chartCommands(id, info, draft))
            close()
        }
        SheetAction(R.string.tool_delete_chart) {
            controller.send(deleteChartCommand(id))
            close()
        }
    }
}

@Composable
private fun ChartForm(draft: ChartDraft, change: (ChartDraft) -> Unit) {
    ChoiceChips(typeLabels, draft.type) { change(draft.copy(type = it)) }
    SheetField(R.string.tool_title, draft.title) { change(draft.copy(title = it)) }
    SheetSection(R.string.tool_legend)
    ChoiceChips(legendLabels, draft.legend) { change(draft.copy(legend = it)) }
    SheetField(R.string.tool_x_title, draft.xTitle) { change(draft.copy(xTitle = it)) }
    SheetField(R.string.tool_y_title, draft.yTitle) { change(draft.copy(yTitle = it)) }
    SheetSection(R.string.tool_colors)
    ChoiceChips(paletteLabels, draft.palette) { change(draft.copy(palette = it)) }
}
