package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.parseDecimal

/** Asks for a row's height or a column's width. */
@Composable
fun ResizeDialog(controller: WorkbookController, memory: GridMemory) {
    val line = memory.resizing ?: return
    val block = memory.block
    val now = (if (line.isRow) block?.rows else block?.columns)?.line(line.index)?.size
    var text by remember(line) { mutableStateOf(now?.toInt()?.toString().orEmpty()) }
    val size = parseDecimal(text)?.takeIf { it > 0 }
    val title = if (line.isRow) R.string.grid_row_height else R.string.grid_column_width
    AlertDialog(
        onDismissRequest = { memory.resizing = null },
        title = { Text(stringResource(title)) },
        text = { SizeField(text) { text = it } },
        confirmButton = {
            TextButton(
                enabled = size != null,
                onClick = {
                    size?.let { controller.resize(line, it) }
                    memory.resizing = null
                }
            ) { Text(stringResource(R.string.grid_ok)) }
        },
        dismissButton = {
            TextButton(onClick = { memory.resizing = null }) {
                Text(stringResource(R.string.grid_cancel))
            }
        }
    )
}

@Composable
private fun SizeField(text: String, change: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = change,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}
