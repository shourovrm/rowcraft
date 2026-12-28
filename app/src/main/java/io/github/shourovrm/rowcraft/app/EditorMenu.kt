package io.github.shourovrm.rowcraft.app

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.files.saveName
import io.github.shourovrm.rowcraft.tools.ToolSheet
import io.github.shourovrm.rowcraft.tools.opensInViewMode

private data class MenuEntry(@StringRes val label: Int, val choose: () -> Unit)

private val editingSheets = listOf(
    R.string.app_insert to ToolSheet.Insert,
    R.string.app_sort to ToolSheet.Sort,
    R.string.app_convert to ToolSheet.Convert,
    R.string.app_conditional_formats to ToolSheet.ConditionalFormats,
    R.string.app_validation to ToolSheet.Validation,
    R.string.app_named_ranges to ToolSheet.NamedRanges,
    R.string.app_comments to ToolSheet.Comments,
    R.string.app_table to ToolSheet.Table,
    R.string.app_row_form to ToolSheet.RowForm,
    R.string.app_pivot_table to ToolSheet.PivotTable,
    R.string.app_page_setup to ToolSheet.PageSetup
)

private val viewingSheets = editingSheets.filter { (_, sheet) -> sheet.opensInViewMode() }

@Composable
fun EditorMenu(editor: Editor) {
    var open by remember { mutableStateOf(false) }
    // The menu opens under its parent: the Box, not the whole row of top bar buttons.
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(R.drawable.ic_app_more), stringResource(R.string.app_more))
        }
        // Not focusable, so opening the menu leaves the keyboard up; it does not catch Back either.
        if (open) BackHandler { open = false }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            properties = PopupProperties(focusable = false)
        ) {
            for (entry in menuEntries(editor)) {
                DropdownMenuItem(
                    text = { Text(stringResource(entry.label)) },
                    onClick = {
                        open = false
                        entry.choose()
                    }
                )
            }
        }
    }
}

/** View mode offers only what changes nothing in the workbook. */
@Composable
private fun menuEntries(editor: Editor): List<MenuEntry> {
    val panels = editor.panels
    val editing by editor.controller.editing.collectAsStateWithLifecycle()
    val find = MenuEntry(R.string.app_find) { panels.finding = true }
    val askAi = MenuEntry(R.string.askai_title) { editor.workspace.askAi.open() }
    val sheets = (if (editing) editingSheets else viewingSheets)
        .map { (label, sheet) -> MenuEntry(label) { panels.sheet = sheet } }
    val password = MenuEntry(R.string.app_password_label) { panels.password = true }
    val protection = if (editing) listOf(password) else emptyList()
    return listOf(find, askAi) + sheets + fileEntries(editor) + protection
}

@Composable
private fun fileEntries(editor: Editor): List<MenuEntry> {
    val context = LocalContext.current
    val viewModel = editor.viewModel
    val entries = listOf(
        MenuEntry(R.string.app_save) { viewModel.closing.save() },
        MenuEntry(R.string.app_export) { editor.panels.exporting = true },
        MenuEntry(R.string.app_share) { viewModel.exporting.share(context, ExportKind.OWN) },
        MenuEntry(R.string.app_print) { editor.panels.printing = PagesFor.PRINTER },
        MenuEntry(R.string.app_save_copy) {
            editor.screen.launchers.saveCopy(saveName(editor.document.name))
        }
    )
    if (editor.document.uri != null) return entries
    return entries + MenuEntry(R.string.app_rename) { editor.panels.renaming = true }
}
