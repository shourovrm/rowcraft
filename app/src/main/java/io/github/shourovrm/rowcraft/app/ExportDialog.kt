package io.github.shourovrm.rowcraft.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.shourovrm.rowcraft.R

@Composable
fun ExportDialog(editor: Editor) {
    val context = LocalContext.current
    val close = { editor.panels.exporting = false }
    val export = { kind: ExportKind ->
        close()
        editor.viewModel.exporting.share(context, kind)
        Unit
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.app_export)) },
        text = {
            Column {
                Choice(R.string.app_export_csv, R.string.app_export_csv_detail) {
                    export(ExportKind.CSV)
                }
                Choice(R.string.app_export_xlsx, R.string.app_export_xlsx_detail) {
                    export(ExportKind.XLSX)
                }
                Choice(R.string.app_export_pdf, R.string.app_export_pdf_detail) {
                    close()
                    editor.panels.printing = PagesFor.PDF_FILE
                }
            }
        },
        confirmButton = {
            TextButton(onClick = close) { Text(stringResource(R.string.app_cancel)) }
        }
    )
}

@Composable
private fun Choice(label: Int, detail: Int, choose: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = choose),
        headlineContent = { Text(stringResource(label)) },
        supportingContent = { Text(stringResource(detail)) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}
