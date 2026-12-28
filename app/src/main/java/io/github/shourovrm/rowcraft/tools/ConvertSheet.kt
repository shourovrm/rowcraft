package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CellKind

private val kinds = listOf(
    CellKind.NUMBER to R.string.tool_format_number,
    CellKind.DAY_FIRST to R.string.tool_day_first,
    CellKind.MONTH_FIRST to R.string.tool_month_first,
    CellKind.YEAR_FIRST to R.string.tool_year_first,
    CellKind.TEXT to R.string.tool_text
)

private val separators = listOf(
    "," to R.string.tool_comma,
    ";" to R.string.tool_semicolon,
    " " to R.string.tool_space,
    "\t" to R.string.tool_tab,
    null to R.string.tool_other
)

/** Splits the selected column's texts at [separator] into the columns from it to the right. */
fun splitCommand(separator: String): Command = command(
    "data.textToColumns",
    "delimiters" to emptyList<String>(),
    "other" to separator,
    // Several spaces in a row are one gap between words.
    "treatConsecutive" to (separator == " ")
)

/** Turns the selected cells' contents into another kind, or splits them into columns. */
@Composable
fun ConvertSheet(controller: WorkbookController, hooks: ToolHooks) {
    val close = { hooks.show(null) }
    SheetFrame(R.string.tool_convert, close) {
        KindSection { kind, report ->
            controller.entries.commit()
            controller.edit {
                val converted = convertCells(kind)
                hooks.message(report.format(converted.cells.toInt(), converted.left.toInt()))
            }
            close()
        }
        SplitSection { separator ->
            controller.entries.commit()
            controller.send(splitCommand(separator))
            close()
        }
    }
}

@Composable
private fun KindSection(convert: (CellKind, String) -> Unit) {
    var kind by remember { mutableStateOf(CellKind.NUMBER) }
    val report = stringResource(R.string.tool_converted)
    SheetSection(R.string.tool_convert_to)
    ChoiceChips(kinds, kind) { kind = it }
    ConfirmButton(R.string.tool_convert_selection) { convert(kind, report) }
}

@Composable
private fun SplitSection(split: (String) -> Unit) {
    var chosen by remember { mutableStateOf<String?>(",") }
    var other by remember { mutableStateOf("") }
    val separator = chosen ?: other
    SheetSection(R.string.tool_split)
    ChoiceChips(separators, chosen) { chosen = it }
    if (chosen == null) SheetField(R.string.tool_separator, other) { other = it.take(1) }
    Text(
        stringResource(R.string.tool_split_warning),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        style = MaterialTheme.typography.bodySmall
    )
    ConfirmButton(R.string.tool_split_selection, separator.isNotEmpty()) { split(separator) }
}
