package io.github.shourovrm.rowcraft.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R

/** Fewer pages than this are drawn before a dialog could be read. */
private const val MANY_PAGES = 20

/** How far a long print or PDF has come, and the way to stop it. */
@Composable
fun PagesDialog(exporting: Exporting) {
    val progress by exporting.pages.collectAsStateWithLifecycle()
    val pages = progress ?: return
    if (pages.total < MANY_PAGES) return
    AlertDialog(
        onDismissRequest = {},
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.app_pages_done, pages.done, pages.total))
                LinearProgressIndicator(
                    progress = { pages.done.toFloat() / pages.total },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = exporting::stopPages) {
                Text(stringResource(R.string.app_cancel))
            }
        }
    )
}
