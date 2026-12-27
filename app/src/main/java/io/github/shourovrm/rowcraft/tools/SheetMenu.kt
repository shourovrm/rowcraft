package io.github.shourovrm.rowcraft.tools

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.SheetTab

/** What a sheet's menu is asking before it acts. */
private enum class Asking { NAME, DELETE, COLOR }

/** The sheet at [index] of [sheets], whose menu is open. */
data class SheetMenu(val sheets: List<SheetTab>, val index: Int) {
    val name: String get() = sheets[index].name
}

@Composable
fun SheetMenuItems(controller: WorkbookController, menu: SheetMenu, close: () -> Unit) {
    var asking by remember { mutableStateOf<Asking?>(null) }
    fun act(command: Command) {
        controller.changeSheets(command)
        close()
    }
    DropdownMenu(expanded = asking == null, onDismissRequest = close) {
        MenuItem(R.string.tool_rename) { asking = Asking.NAME }
        MenuItem(R.string.tool_duplicate) {
            act(duplicateSheetCommand(menu.name, menu.index))
        }
        MenuItem(R.string.tool_delete) { asking = Asking.DELETE }
        MenuItem(R.string.tool_hide) { act(hideSheetCommand(menu.name)) }
        moveSheetCommand(menu.sheets, menu.index, false)?.let {
            MenuItem(R.string.tool_move_left) { act(it) }
        }
        moveSheetCommand(menu.sheets, menu.index, true)?.let {
            MenuItem(R.string.tool_move_right) { act(it) }
        }
        MenuItem(R.string.tool_tab_color) { asking = Asking.COLOR }
    }
    when (asking) {
        Asking.NAME -> RenameDialog(menu.name, { act(renameSheetCommand(menu.name, it)) }, close)
        Asking.DELETE -> QuestionDialog(
            stringResource(R.string.tool_delete_sheet_question, menu.name),
            { act(deleteSheetCommand(menu.name)) },
            close
        )
        Asking.COLOR -> SheetFrame(R.string.tool_tab_color, close) {
            ColorGrid(controller, R.string.tool_no_color) { swatch ->
                act(tabColorCommand(menu.name, swatch?.let { hexColor(it.argb) }))
            }
        }
        null -> Unit
    }
}

@Composable
private fun MenuItem(label: Int, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}

@Composable
private fun RenameDialog(current: String, confirm: (String) -> Unit, dismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = dismiss,
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.tool_name)) },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { confirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.tool_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(R.string.tool_cancel)) }
        }
    )
}
