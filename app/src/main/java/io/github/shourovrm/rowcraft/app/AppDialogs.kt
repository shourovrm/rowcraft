package io.github.shourovrm.rowcraft.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.window.Dialog
import io.github.shourovrm.rowcraft.R

/** The questions that can come up on any screen. */
@Composable
fun AppDialogs(viewModel: RowCraftViewModel) {
    viewModel.opening.passwordRequest?.let { PasswordDialog(it, viewModel.opening) }
    if (viewModel.closing.unsavedQuestion != null) UnsavedDialog(viewModel.closing)
    viewModel.closing.passwordWarning?.let { PasswordLossDialog(it, viewModel.closing) }
    if (viewModel.opening.busy) {
        Dialog(onDismissRequest = {}) { CircularProgressIndicator() }
    }
}

@Composable
private fun PasswordDialog(request: PasswordRequest, opening: Opening) {
    var password by remember(request) { mutableStateOf("") }
    val message = if (request.wrong) R.string.app_password_wrong else R.string.app_password_needed
    AlertDialog(
        onDismissRequest = { opening.passwordRequest = null },
        title = { Text(stringResource(R.string.app_password_title)) },
        text = {
            Column {
                Text(stringResource(message))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text(stringResource(R.string.app_password_label)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { opening.open(request.uri, password) }) {
                Text(stringResource(R.string.app_open))
            }
        },
        dismissButton = {
            TextButton(onClick = { opening.passwordRequest = null }) {
                Text(stringResource(R.string.app_cancel))
            }
        }
    )
}

@Composable
private fun PasswordLossDialog(save: () -> Unit, closing: Closing) {
    AlertDialog(
        onDismissRequest = { closing.passwordWarning = null },
        title = { Text(stringResource(R.string.app_password_loss_title)) },
        text = { Text(stringResource(R.string.app_password_loss_body)) },
        confirmButton = {
            TextButton(
                onClick = {
                    closing.passwordWarning = null
                    save()
                }
            ) {
                Text(stringResource(R.string.app_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { closing.passwordWarning = null }) {
                Text(stringResource(R.string.app_cancel))
            }
        }
    )
}

@Composable
private fun UnsavedDialog(closing: Closing) {
    AlertDialog(
        onDismissRequest = closing::answerCancel,
        title = { Text(stringResource(R.string.app_unsaved_title)) },
        text = { Text(stringResource(R.string.app_unsaved_body)) },
        confirmButton = {
            TextButton(onClick = closing::answerSave) { Text(stringResource(R.string.app_save)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = closing::answerDiscard) {
                    Text(stringResource(R.string.app_discard))
                }
                TextButton(onClick = closing::answerCancel) {
                    Text(stringResource(R.string.app_cancel))
                }
            }
        }
    )
}
