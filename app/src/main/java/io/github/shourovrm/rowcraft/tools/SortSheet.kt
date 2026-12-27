package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

private data class SortData(val block: CellRange, val firstRow: List<String>)

private val orders = listOf(true to R.string.tool_ascending, false to R.string.tool_descending)

private val sortBys = listOf(
    SortBy.VALUES to R.string.tool_by_value,
    SortBy.CELL_COLOR to R.string.tool_by_cell_color,
    SortBy.FONT_COLOR to R.string.tool_by_font_color
)

private fun WorkbookSessionInterface.sortData(): SortData {
    val block = dataBlock()
    val sheet = info().activeSheet
    val firstRow = (block.firstCol..block.lastCol).map { cellText(sheet, block.firstRow, it) }
    return SortData(block, firstRow)
}

@Composable
fun SortSheet(controller: WorkbookController, close: () -> Unit) {
    val data = engineValue<SortData?>(controller, null) { sortData() }
    SheetFrame(R.string.tool_sort_filter, close) {
        SheetAction(R.string.tool_toggle_filter) {
            controller.edit { toggleFilter() }
            close()
        }
        if (data != null) SortForm(controller, data, close)
    }
}

@Composable
private fun SortForm(controller: WorkbookController, data: SortData, close: () -> Unit) {
    var header by remember(data.block) { mutableStateOf(looksLikeHeadings(data.firstRow)) }
    var keys by remember(data.block) {
        mutableStateOf(listOf(SortKey(data.block.firstCol.toInt())))
    }
    SwitchRow(R.string.tool_has_headings, header) { header = it }
    keys.forEachIndexed { index, key ->
        KeyRows(data, key) { changed ->
            keys = keys.toMutableList().also { it[index] = changed }
        }
    }
    SheetAction(R.string.tool_add_sort_column) { keys = keys + keys.last() }
    if (keys.size > 1) {
        SheetAction(R.string.tool_remove_sort_column) { keys = keys.dropLast(1) }
    }
    ConfirmButton(R.string.tool_sort) {
        controller.entries.commit()
        controller.send(sortCommand(data.block, header, keys))
        close()
    }
}

@Composable
private fun KeyRows(data: SortData, key: SortKey, change: (SortKey) -> Unit) {
    val columns = data.firstRow.mapIndexed { offset, text ->
        val column = data.block.firstCol.toInt() + offset
        column to "${columnName(column)}  $text"
    }
    DropdownRow(Dropdown(R.string.tool_column, columns, key.column)) {
        change(key.copy(column = it))
    }
    ChoiceChips(orders, key.ascending) { change(key.copy(ascending = it)) }
    ChoiceChips(sortBys, key.by) { change(key.copy(by = it)) }
    HorizontalDivider(Modifier.padding(16.dp))
}
