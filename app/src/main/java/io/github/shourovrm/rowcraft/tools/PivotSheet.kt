package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.PivotInfo

@Composable
fun PivotSheet(controller: WorkbookController, close: () -> Unit) {
    val pivot = engineValue<PivotInfo?>(controller, null) { pivotInfo() }
    val editing by controller.editing.collectAsStateWithLifecycle()
    SheetFrame(R.string.tool_pivot, close) {
        val info = pivot
        if (info == null) {
            Text(stringResource(R.string.tool_no_pivot), Modifier.padding(16.dp))
            return@SheetFrame
        }
        val text = stringResource(R.string.tool_pivot_info, info.name, info.layout, info.style)
        Text(text, Modifier.padding(horizontal = 16.dp))
        if (editing) {
            ConfirmButton(R.string.tool_refresh) { controller.send(Command("pivot.refresh")) }
        }
    }
}
