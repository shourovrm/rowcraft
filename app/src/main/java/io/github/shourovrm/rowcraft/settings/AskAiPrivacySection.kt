package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiPreferences

/** What is hidden before anything is sent. */
@Composable
internal fun AskAiPrivacySection(preferences: AiPreferences, change: (AiPreferences) -> Unit) {
    Column {
        SectionTitle(R.string.ai_before_sending)
        SwitchRow(R.string.ai_hide_numbers, preferences.hideNumbers) {
            change(preferences.copy(hideNumbers = it))
        }
        SwitchRow(R.string.ai_hide_words, preferences.hideWords) {
            change(preferences.copy(hideWords = it))
        }
        HiddenWords(preferences.hiddenWords) { change(preferences.copy(hiddenWords = it)) }
    }
}

@Composable
private fun SwitchRow(label: Int, on: Boolean, change: (Boolean) -> Unit) {
    ListItem(
        modifier = Modifier.toggleable(value = on, role = Role.Switch, onValueChange = change),
        headlineContent = { Text(stringResource(label)) },
        trailingContent = { Switch(checked = on, onCheckedChange = null) }
    )
}

@Composable
private fun HiddenWords(words: List<String>, change: (List<String>) -> Unit) {
    // The typed text is kept apart from the list, so that a new empty line stays on screen.
    var text by rememberSaveable { mutableStateOf(words.joinToString("\n")) }
    OutlinedTextField(
        value = text,
        onValueChange = { typed ->
            text = typed
            change(typed.lines().map(String::trim).filter(String::isNotEmpty))
        },
        label = { Text(stringResource(R.string.ai_hidden_words)) },
        supportingText = { Text(stringResource(R.string.ai_hidden_words_detail)) },
        minLines = 3,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
