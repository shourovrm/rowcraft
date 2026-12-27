package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.SheetTab

/** Every sheet, the hidden ones too. */
@Composable
fun AllSheetsSheet(controller: WorkbookController, close: () -> Unit) {
    val state by controller.state.collectAsStateWithLifecycle()
    val sheets = state?.info?.sheets ?: return
    SheetFrame(R.string.tool_all_sheets, close) {
        sheets.forEachIndexed { index, sheet ->
            SheetRow(controller, sheet) {
                controller.switchSheet(index)
                close()
            }
        }
    }
}

@Composable
private fun SheetRow(controller: WorkbookController, sheet: SheetTab, open: () -> Unit) {
    val editing by controller.editing.collectAsStateWithLifecycle()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !sheet.hidden, onClick = open)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(sheet.name, Modifier.weight(1f).padding(vertical = 8.dp))
        if (sheet.hidden) {
            Text(stringResource(R.string.tool_hidden))
            if (editing) {
                SheetAction(R.string.tool_show) {
                    controller.changeSheets(unhideSheetCommand(sheet.name))
                }
            }
        }
    }
}
