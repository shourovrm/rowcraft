package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiAccount
import io.github.shourovrm.rowcraft.ai.AiCheck
import io.github.shourovrm.rowcraft.ai.AiProvider

/** The saved key and what can be done with it, or the steps and fields that connect one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AskAiConnection(
    provider: AiProvider,
    account: AiAccount,
    actions: AskAiAccountActions
) {
    var changing by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (account.connected && !changing) {
            AskAiSavedKey(account)
            CheckResult(account.check)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { actions.test(provider) },
                    enabled = account.check != AiCheck.Running
                ) { Text(stringResource(R.string.ai_test)) }
                OutlinedButton(onClick = { changing = true }) {
                    Text(stringResource(R.string.ai_change_key))
                }
                RemoveKeyButton { actions.disconnect(provider) }
            }
            AskAiModelRow(provider, account, actions)
        } else {
            Steps(provider)
            KeyForm(provider, account) { key, accountId ->
                actions.connect(provider, key, accountId)
                changing = false
            }
            CheckResult(account.check)
            if (changing) {
                TextButton(onClick = { changing = false }) {
                    Text(stringResource(R.string.ai_keep_key))
                }
            }
        }
    }
}

@Composable
private fun Steps(provider: AiProvider) {
    val browser = LocalUriHandler.current
    Text(stringResource(provider.steps), style = MaterialTheme.typography.bodyMedium)
    OutlinedButton(onClick = { browser.openUri(provider.keyPage) }) {
        Text(stringResource(R.string.ai_open_key_page))
    }
}

@Composable
private fun KeyForm(
    provider: AiProvider,
    account: AiAccount,
    save: (key: String, accountId: String) -> Unit
) {
    // Not saved with the screen's state, and emptied as soon as it is handed over.
    var key by remember { mutableStateOf("") }
    var accountId by remember(account.accountId) { mutableStateOf(account.accountId) }
    if (provider == AiProvider.CLOUDFLARE) AccountIdField(accountId) { accountId = it }
    KeyField(key) { key = it }
    // The key is already saved when only the account ID was missing.
    val idWasMissing = account.check == AiCheck.NeedsAccountId && accountId.isNotBlank()
    Button(
        onClick = {
            save(key, accountId)
            key = ""
        },
        enabled = account.check != AiCheck.Running && (key.isNotBlank() || idWasMissing)
    ) {
        Text(stringResource(R.string.ai_save_and_test))
    }
}

/** Shows dots for the key; the eye shows it, to check what was pasted. */
@Composable
private fun KeyField(value: String, change: (String) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = change,
        label = { Text(stringResource(R.string.ai_key)) },
        visualTransformation = if (visible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painterResource(
                        if (visible) R.drawable.ic_app_eye_off else R.drawable.ic_app_eye
                    ),
                    stringResource(if (visible) R.string.ai_hide_key else R.string.ai_show_key)
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        // Not a login: without this, password managers offer to save it on leaving the screen.
        modifier = Modifier.fillMaxWidth().semantics { contentDataType = ContentDataType.None }
    )
}

@Composable
private fun AccountIdField(value: String, change: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = change,
        label = { Text(stringResource(R.string.ai_account_id)) },
        supportingText = { Text(stringResource(R.string.ai_account_id_detail)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun CheckResult(check: AiCheck?) {
    val text = when (check) {
        null -> return
        AiCheck.Running -> stringResource(R.string.ai_testing)
        AiCheck.NeedsAccountId -> stringResource(R.string.ai_needs_account_id)
        is AiCheck.Passed -> stringResource(R.string.ai_test_passed, check.answer)
        is AiCheck.Failed -> stringResource(check.failure.message)
    }
    val failed = check is AiCheck.Failed || check == AiCheck.NeedsAccountId
    val colors = MaterialTheme.colorScheme
    Text(text, color = if (failed) colors.error else colors.primary)
}
