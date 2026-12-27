package io.github.shourovrm.rowcraft.grid

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.RefusedEntry
import io.github.shourovrm.rowcraft.document.WorkbookController

/** Says why data validation refused an entry, which is open again. */
@Composable
fun RefusalDialog(controller: WorkbookController, memory: GridMemory) {
    var refused by remember(controller) { mutableStateOf<RefusedEntry?>(null) }
    LaunchedEffect(controller) {
        controller.entries.refusals.collect { refused = it }
    }
    val shown = refused ?: return
    AlertDialog(
        onDismissRequest = { refused = null },
        title = { Text(shown.alert.title.ifEmpty { stringResource(R.string.grid_refused) }) },
        text = { Text(shown.alert.message) },
        confirmButton = {
            TextButton(
                onClick = {
                    refused = null
                    memory.typing.wantsKeyboard = true
                }
            ) { Text(stringResource(R.string.grid_edit)) }
        },
        dismissButton = { RefusalChoices(controller, shown) { refused = null } }
    )
}

/** Keep the entry anyway, unless the rule forbids it, or discard it. */
@Composable
private fun RefusalChoices(
    controller: WorkbookController,
    refused: RefusedEntry,
    close: () -> Unit
) {
    Row {
        if (refused.alert.style != "stop") {
            TextButton(
                onClick = {
                    close()
                    controller.entries.commit(refused.then, warned = true)
                }
            ) { Text(stringResource(R.string.grid_keep)) }
        }
        TextButton(
            onClick = {
                close()
                controller.entries.drop()
            }
        ) { Text(stringResource(R.string.grid_discard)) }
    }
}

/** Back during an entry: an unchanged one closes, a changed one is asked about first. */
@Composable
fun EntryBackHandler(controller: WorkbookController, memory: GridMemory) {
    val entry by controller.entries.open.collectAsStateWithLifecycle()
    var asking by remember { mutableStateOf(false) }
    BackHandler(enabled = entry != null) {
        if (entry?.text == memory.typing.original) controller.entries.drop() else asking = true
    }
    if (!asking) return
    AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.grid_drop_title)) },
        confirmButton = {
            TextButton(
                onClick = {
                    asking = false
                    controller.entries.drop()
                }
            ) { Text(stringResource(R.string.grid_discard)) }
        },
        dismissButton = {
            TextButton(onClick = { asking = false }) {
                Text(stringResource(R.string.grid_keep_editing))
            }
        }
    )
}
