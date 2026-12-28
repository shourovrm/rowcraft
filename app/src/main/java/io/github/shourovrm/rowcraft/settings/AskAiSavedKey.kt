package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiAccount

/** Which key is saved: enough of it to know it by, never all of it. */
@Composable
internal fun AskAiSavedKey(account: AiAccount) {
    Column {
        Text(
            stringResource(R.string.ai_key_saved, account.keyEnding),
            style = MaterialTheme.typography.titleMedium
        )
        if (account.accountId.isNotEmpty()) {
            Text(
                stringResource(R.string.ai_saved_account_id, account.accountId),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** Asks before it removes the key. */
@Composable
internal fun RemoveKeyButton(remove: () -> Unit) {
    var asking by rememberSaveable { mutableStateOf(false) }
    TextButton(
        onClick = { asking = true },
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
    ) { Text(stringResource(R.string.ai_remove_key)) }
    if (!asking) return
    AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.ai_remove_key_title)) },
        text = { Text(stringResource(R.string.ai_remove_key_text)) },
        confirmButton = {
            TextButton(
                onClick = {
                    asking = false
                    remove()
                }
            ) { Text(stringResource(R.string.ai_remove_key)) }
        },
        dismissButton = {
            TextButton(onClick = { asking = false }) { Text(stringResource(R.string.ai_keep_key)) }
        }
    )
}
