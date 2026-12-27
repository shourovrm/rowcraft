package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.AfterEntry
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.cellName

/** The active cell's name and content, where entries are typed. */
@Composable
fun FormulaBar(controller: WorkbookController, modifier: Modifier = Modifier) {
    val memory = remember(controller) { gridMemory(controller) }
    val state by controller.state.collectAsStateWithLifecycle()
    val editing by controller.editing.collectAsStateWithLifecycle()
    val entry by controller.entries.open.collectAsStateWithLifecycle()
    val now = state ?: return
    val name = entry?.let { cellName(it.row, it.column) }
        ?: memory.typing.tapped?.let { cellName(it.row, it.column) }
        ?: now.selection.nameBox
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            name,
            Modifier.widthIn(min = 56.dp).padding(horizontal = 8.dp),
            style = MaterialTheme.typography.labelLarge
        )
        if (editing) {
            EntryField(Grid(controller, memory), now, Modifier.weight(1f))
        } else {
            Text(
                now.selection.formula,
                Modifier.weight(1f).padding(horizontal = 8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (entry != null) EntryButtons(controller, memory.typing)
    }
    EntryBackHandler(controller, memory)
}

/** Drop the entry, keep it, or keep it and go right. */
@Composable
private fun EntryButtons(controller: WorkbookController, typing: Typing) {
    IconButton(onClick = { controller.entries.drop() }) {
        Icon(painterResource(R.drawable.ic_grid_x), stringResource(R.string.grid_discard))
    }
    IconButton(onClick = { controller.finishEntry(typing, AfterEntry.STAY) }) {
        Icon(painterResource(R.drawable.ic_grid_check), stringResource(R.string.grid_confirm))
    }
    IconButton(onClick = { controller.finishEntry(typing, AfterEntry.RIGHT) }) {
        Icon(painterResource(R.drawable.ic_grid_next), stringResource(R.string.grid_next))
    }
}
