package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CellRange

@Composable
fun InsertSheet(controller: WorkbookController, hooks: ToolHooks) {
    val state by controller.state.collectAsStateWithLifecycle()
    val selection = state?.selection ?: return
    val range = selection.ranges.lastOrNull() ?: return
    fun insert(command: Command) {
        controller.entries.commit()
        controller.send(command)
        hooks.show(null)
    }
    SheetFrame(R.string.tool_insert, { hooks.show(null) }) {
        LineActions(range, ::insert)
        ObjectActions(hooks)
        GroupActions(range, ::insert)
    }
}

@Composable
private fun LineActions(range: CellRange, insert: (Command) -> Unit) {
    val sides = listOf(
        Side.ABOVE to R.string.tool_rows_above,
        Side.BELOW to R.string.tool_rows_below,
        Side.LEFT to R.string.tool_columns_left,
        Side.RIGHT to R.string.tool_columns_right
    )
    for ((side, label) in sides) {
        SheetAction(label) { insert(insertCommand(range, side)) }
    }
}

@Composable
private fun ObjectActions(hooks: ToolHooks) {
    val sheets = listOf(
        ToolSheet.Link to R.string.tool_link,
        ToolSheet.Comments to R.string.tool_comment_or_note,
        ToolSheet.NewChart to R.string.tool_chart,
        ToolSheet.Table to R.string.tool_table
    )
    for ((sheet, label) in sheets) {
        SheetAction(label) { hooks.show(sheet) }
    }
}

@Composable
private fun GroupActions(range: CellRange, insert: (Command) -> Unit) {
    SheetAction(R.string.tool_group_rows) { insert(groupRowsCommand(range, true)) }
    SheetAction(R.string.tool_ungroup_rows) { insert(groupRowsCommand(range, false)) }
    SheetAction(R.string.tool_group_columns) { insert(groupColumnsCommand(range, true)) }
    SheetAction(R.string.tool_ungroup_columns) { insert(groupColumnsCommand(range, false)) }
}
