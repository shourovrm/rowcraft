package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.TableCards

/** A table's rows as forms, one row at a time. */
@Composable
fun RowFormSheet(controller: WorkbookController, close: () -> Unit) {
    val table = engineValue<TableCards?>(controller, null) { tableCards() }
    var index by remember { mutableIntStateOf(0) }
    SheetFrame(R.string.tool_row_form, close) {
        if (table == null || table.cards.isEmpty()) {
            Text(stringResource(R.string.tool_no_rows), Modifier.padding(16.dp))
            return@SheetFrame
        }
        val shown = index.coerceIn(0, table.cards.lastIndex)
        RowSteps(shown, table.cards.size) { index = it }
        RowFields(controller, table, shown)
    }
}

@Composable
private fun RowSteps(index: Int, count: Int, go: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { go(index - 1) }, enabled = index > 0) {
            Icon(painterResource(R.drawable.ic_tool_up), stringResource(R.string.tool_previous))
        }
        Text(stringResource(R.string.tool_row_of, index + 1, count))
        IconButton(onClick = { go(index + 1) }, enabled = index < count - 1) {
            Icon(painterResource(R.drawable.ic_tool_down), stringResource(R.string.tool_next))
        }
    }
}

@Composable
private fun RowFields(controller: WorkbookController, table: TableCards, index: Int) {
    val editing by controller.editing.collectAsStateWithLifecycle()
    val card = table.cards[index]
    var fields by remember(card) { mutableStateOf(card.values) }
    table.fields.forEachIndexed { column, name ->
        val value = fields.getOrElse(column) { "" }
        if (editing) {
            FormField(name, value) { typed ->
                fields = fields.toMutableList().also { it[column] = typed }
            }
        } else {
            Text("$name: $value", Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
    if (editing) {
        ConfirmButton(R.string.tool_save_row, fields != card.values) {
            val writes = rowWrites(table, card, fields)
            controller.edit { writes.forEach { execute(it.id, it.params) } }
        }
    }
}

@Composable
private fun FormField(name: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = change,
        label = { Text(name) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    )
}
