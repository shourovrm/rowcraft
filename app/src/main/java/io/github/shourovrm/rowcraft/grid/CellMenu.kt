package io.github.shourovrm.rowcraft.grid

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CellRange

/** The menu of a long press on a cell. */
fun cellEntries(
    controller: WorkbookController,
    clipboard: GridClipboard,
    range: CellRange
): List<MenuEntry> {
    val copy = MenuEntry(R.string.grid_copy) { clipboard.copy(range) }
    if (!controller.editing.value) return listOf(copy)
    return listOf(
        copy,
        MenuEntry(R.string.grid_cut) { clipboard.cut(range) },
        MenuEntry(R.string.grid_paste) { clipboard.paste() },
        MenuEntry(R.string.grid_paste_values) { clipboard.pasteValues() }
    ) + changeEntries(controller)
}

/** They work on the selection, which the long press has set. */
private fun changeEntries(controller: WorkbookController): List<MenuEntry> = listOf(
    R.string.grid_clear to "edit.clearContents",
    R.string.grid_fill_down to "edit.fillDown",
    R.string.grid_fill_right to "edit.fillRight",
    R.string.grid_insert_rows to "home.insertRows",
    R.string.grid_insert_columns to "home.insertColumns",
    R.string.grid_delete_rows to "home.deleteRows",
    R.string.grid_delete_columns to "home.deleteColumns"
).map { (label, command) -> MenuEntry(label) { controller.run(command) } }

/** A menu's line: what it says and what it does. */
data class MenuEntry(val label: Int, val action: () -> Unit)

@Composable
fun MenuLines(entries: List<MenuEntry>, close: () -> Unit) {
    for (entry in entries) {
        DropdownMenuItem(
            text = { Text(stringResource(entry.label)) },
            onClick = {
                close()
                entry.action()
            }
        )
    }
}
