package io.github.shourovrm.rowcraft.app

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import io.github.shourovrm.rowcraft.R

/** A new password is typed twice, as it cannot be checked against anything. */
fun acceptsPassword(password: String, repeated: String): Boolean =
    password.isNotEmpty() && password == repeated

/** Sets, changes or removes the password of the open workbook. */
@Composable
fun PasswordSettingDialog(editor: Editor) {
    val exists = editor.document.password != null
    val password = remember { mutableStateOf("") }
    val repeated = remember { mutableStateOf("") }
    val close = { editor.panels.password = false }
    val apply = { chosen: String? ->
        close()
        editor.viewModel.tasks.launch {
            editor.workspace.documents.setPassword(chosen)
            editor.workspace.scheduler.edited()
        }
        Unit
    }
    val title = if (exists) R.string.app_password_change_title else R.string.app_password_set_title
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(title)) },
        text = { NewPasswordFields(password, repeated) },
        confirmButton = {
            val accepted = acceptsPassword(password.value, repeated.value)
            TextButton(enabled = accepted, onClick = { apply(password.value) }) {
                Text(stringResource(if (exists) R.string.app_change else R.string.app_set))
            }
        },
        dismissButton = {
            Row {
                if (exists) {
                    TextButton(onClick = { apply(null) }) {
                        Text(stringResource(R.string.app_remove_password))
                    }
                }
                TextButton(onClick = close) { Text(stringResource(R.string.app_cancel)) }
            }
        }
    )
}

@Composable
private fun NewPasswordFields(password: MutableState<String>, repeated: MutableState<String>) {
    var shown by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(R.string.app_password_forgotten))
        PasswordField(password, R.string.app_password_label, shown)
        PasswordField(repeated, R.string.app_password_repeat, shown)
        if (repeated.value.isNotEmpty() && repeated.value != password.value) {
            Text(stringResource(R.string.app_password_mismatch))
        }
        TextButton(onClick = { shown = !shown }) {
            val label = if (shown) R.string.app_password_hide else R.string.app_password_show
            Text(stringResource(label))
        }
    }
}

/**
 * The keyboard is told it is a password, so that it does not learn it. It is not a login: without
 * a data type of none, password managers offer to save it.
 */
@Composable
fun PasswordField(text: MutableState<String>, @StringRes label: Int, shown: Boolean) {
    val mask = if (shown) VisualTransformation.None else PasswordVisualTransformation()
    OutlinedTextField(
        value = text.value,
        onValueChange = { text.value = it },
        singleLine = true,
        visualTransformation = mask,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        label = { Text(stringResource(label)) },
        modifier = Modifier.semantics { contentDataType = ContentDataType.None }
    )
}
