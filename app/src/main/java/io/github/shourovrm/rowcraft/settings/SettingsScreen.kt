package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: Settings, askAi: AiProvider?, actions: SettingsActions) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_settings)) },
                navigationIcon = { BackButton(actions.back) }
            )
        },
        snackbarHost = { SnackbarHost(actions.snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            EditingSection(settings, actions.change)
            HorizontalDivider()
            AskAiRow(askAi, actions.openAskAi)
            HorizontalDivider()
            AboutSection()
        }
    }
}

@Composable
private fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_app_back), stringResource(R.string.app_back))
    }
}

@Composable
private fun EditingSection(settings: Settings, change: (Settings) -> Unit) {
    Column {
        SectionTitle(R.string.app_editing)
        ListItem(
            modifier = Modifier.toggleable(value = settings.autosave, role = Role.Switch) {
                change(settings.copy(autosave = it))
            },
            headlineContent = { Text(stringResource(R.string.app_autosave)) },
            supportingContent = { Text(stringResource(R.string.app_autosave_detail)) },
            trailingContent = { Switch(checked = settings.autosave, onCheckedChange = null) }
        )
        OutlinedTextField(
            value = settings.author,
            onValueChange = { change(settings.copy(author = it)) },
            label = { Text(stringResource(R.string.app_your_name)) },
            supportingText = { Text(stringResource(R.string.app_your_name_detail)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}
