package io.github.shourovrm.rowcraft.app

import androidx.compose.material3.AlertDialog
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

@Composable
fun RenameDialog(editor: Editor) {
    val panels = editor.panels
    var name by remember { mutableStateOf(editor.document.name.substringBeforeLast('.')) }
    AlertDialog(
        onDismissRequest = { panels.renaming = false },
        title = { Text(stringResource(R.string.app_rename_title)) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    // The name becomes a file name, so it cannot hold a path separator.
                    editor.workspace.documents.rename(name.trim().replace('/', '-'))
                    panels.renaming = false
                }
            ) {
                Text(stringResource(R.string.app_rename))
            }
        },
        dismissButton = {
            TextButton(onClick = { panels.renaming = false }) {
                Text(stringResource(R.string.app_cancel))
            }
        }
    )
}
