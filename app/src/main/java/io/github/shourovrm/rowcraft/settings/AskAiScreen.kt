package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiAccountsState
import io.github.shourovrm.rowcraft.ai.AiPreferences
import io.github.shourovrm.rowcraft.ai.AiProvider

/** The row on the settings screen that opens [AskAiScreen]; [connected] is the one in use. */
@Composable
fun AskAiRow(connected: AiProvider?, open: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = open),
        headlineContent = { Text(stringResource(R.string.ai_title)) },
        supportingContent = {
            Text(stringResource(connected?.title ?: R.string.ai_row_not_connected))
        },
        trailingContent = { Icon(painterResource(R.drawable.ic_app_chevron_right), null) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskAiScreen(state: AiAccountsState, preferences: AiPreferences, actions: AskAiActions) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ai_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.back) {
                        Icon(
                            painterResource(R.drawable.ic_app_back),
                            stringResource(R.string.app_back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        val scrolled = Modifier.fillMaxSize().padding(padding).imePadding()
        Column(scrolled.verticalScroll(rememberScrollState())) {
            Text(stringResource(R.string.ai_privacy), Modifier.padding(horizontal = 16.dp))
            SectionTitle(R.string.ai_account)
            Accounts(state, actions.account)
            HorizontalDivider()
            AskAiPrivacySection(preferences, actions.change)
        }
    }
}

/** The four providers; the one tapped shows how to connect it. */
@Composable
private fun Accounts(state: AiAccountsState, actions: AskAiAccountActions) {
    var open by rememberSaveable { mutableStateOf<AiProvider?>(null) }
    for (provider in AiProvider.entries) {
        val account = state.accounts.getValue(provider)
        ListItem(
            modifier = Modifier.clickable { open = provider.takeIf { it != open } },
            leadingContent = {
                RadioButton(
                    selected = state.inUse == provider,
                    onClick = { actions.use(provider) },
                    enabled = account.connected
                )
            },
            headlineContent = { Text(stringResource(provider.title)) },
            supportingContent = { ProviderSummary(provider, account.connected) }
        )
        if (open == provider) AskAiConnection(provider, account, actions)
    }
}

@Composable
private fun ProviderSummary(provider: AiProvider, connected: Boolean) {
    Column {
        Text(stringResource(provider.cost))
        Text(stringResource(provider.privacy))
        if (connected) Text(stringResource(R.string.ai_connected))
    }
}
