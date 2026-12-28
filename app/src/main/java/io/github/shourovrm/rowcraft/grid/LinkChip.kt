package io.github.shourovrm.rowcraft.grid

import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.tools.engineValue
import io.github.shourovrm.rowcraft.tools.linkOpener

/** Opens the active cell's link. A tap on the cell itself only selects it. */
@Composable
fun LinkChip(controller: WorkbookController, modifier: Modifier = Modifier) {
    val link = engineValue<String?>(controller, null) { link() } ?: return
    val entry by controller.entries.open.collectAsStateWithLifecycle()
    if (entry != null) return
    val open = linkOpener(controller)
    ElevatedAssistChip(
        onClick = { open(link) },
        label = {
            Text(
                stringResource(R.string.grid_open_link, link),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier
    )
}
