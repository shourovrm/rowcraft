package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.settings.AskAiAccountActions
import io.github.shourovrm.rowcraft.settings.AskAiActions
import io.github.shourovrm.rowcraft.settings.AskAiScreen

/** Connects the Ask AI settings to the accounts. */
@Composable
fun AskAiSettingsRoute(viewModel: RowCraftViewModel, onBack: () -> Unit) {
    val accounts = viewModel.aiAccounts
    val tasks = viewModel.tasks
    val state by accounts.state.collectAsStateWithLifecycle()
    val preferences by viewModel.aiPreferences.current.collectAsStateWithLifecycle()
    val actions = AskAiAccountActions(
        use = accounts::use,
        connect = { provider, key, accountId ->
            tasks.launch { accounts.connect(provider, key, accountId) }
        },
        test = { tasks.launch { accounts.test(it) } },
        disconnect = accounts::disconnect,
        loadModels = { tasks.launch { accounts.loadModels(it) } },
        choose = accounts::choose
    )
    AskAiScreen(state, preferences, AskAiActions(actions, viewModel.aiPreferences::change, onBack))
}
