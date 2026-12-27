package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.TableInfo

private val styleChoices = listOf(
    "TableStyleLight1",
    "TableStyleLight9",
    "TableStyleMedium2",
    "TableStyleMedium4",
    "TableStyleMedium7",
    "TableStyleMedium9",
    "TableStyleDark1",
    "TableStyleDark3"
).map { it to it.removePrefix("TableStyle") }

private val totalFunctions = listOf(
    "none" to R.string.tool_total_none,
    "sum" to R.string.tool_sum,
    "average" to R.string.tool_average,
    "count" to R.string.tool_count,
    "max" to R.string.tool_largest,
    "min" to R.string.tool_smallest
)

fun newTableCommand(header: Boolean, style: String): Command =
    command("insert.table", "header" to header, "style" to style)

@Composable
fun TableSheet(controller: WorkbookController, hooks: ToolHooks) {
    val table = engineValue<TableInfo?>(controller, null) { tableInfo() }
    SheetFrame(R.string.tool_table, { hooks.show(null) }) {
        if (table == null) {
            NewTable(controller) { hooks.show(null) }
        } else {
            TableOptions(controller, table)
            SheetAction(R.string.tool_row_form) { hooks.show(ToolSheet.RowForm) }
        }
    }
}

@Composable
private fun NewTable(controller: WorkbookController, done: () -> Unit) {
    var header by remember { mutableStateOf(true) }
    var style by remember { mutableStateOf("TableStyleMedium2") }
    SwitchRow(R.string.tool_has_headings, header) { header = it }
    DropdownRow(Dropdown(R.string.tool_table_style, styleChoices, style)) { style = it }
    ConfirmButton(R.string.tool_create_table) {
        controller.send(newTableCommand(header, style))
        done()
    }
}

@Composable
private fun TableOptions(controller: WorkbookController, table: TableInfo) {
    Text(table.name, Modifier.padding(horizontal = 16.dp))
    DropdownRow(Dropdown(R.string.tool_table_style, styleChoices, table.style)) {
        controller.send(command("table.style", "style" to it))
    }
    TableSwitches(controller, table)
    table.totalColumn?.let { column ->
        SheetSection(R.string.tool_total_row)
        ChoiceChips(totalFunctions, table.totalFunction.ifEmpty { "none" }) {
            controller.send(command("table.totalFunction", "column" to column, "function" to it))
        }
    }
    SheetAction(R.string.tool_convert_to_range) {
        controller.send(Command("table.convertToRange"))
    }
}

@Composable
private fun TableSwitches(controller: WorkbookController, table: TableInfo) {
    fun set(id: String, on: Boolean) {
        controller.send(command(id, "on" to on))
    }
    SwitchRow(R.string.tool_header_row, table.headerRow) { set("table.headerRow", it) }
    SwitchRow(R.string.tool_total_row, table.totalsRow) { set("table.totalRow", it) }
    SwitchRow(R.string.tool_banded_rows, table.bandedRows) { set("table.bandedRows", it) }
    SwitchRow(R.string.tool_banded_columns, table.bandedCols) { set("table.bandedColumns", it) }
    SwitchRow(R.string.tool_first_column, table.firstCol) { set("table.firstColumn", it) }
    SwitchRow(R.string.tool_last_column, table.lastCol) { set("table.lastColumn", it) }
}
