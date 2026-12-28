package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.settings.SettingsActions
import io.github.shourovrm.rowcraft.settings.SettingsScreen

/** Connects the settings screen to the stores. */
@Composable
fun SettingsRoute(host: ScreenHost, openAskAi: () -> Unit, onBack: () -> Unit) {
    val store = host.viewModel.settings
    val settings by store.settings.collectAsStateWithLifecycle()
    val accounts by host.viewModel.aiAccounts.state.collectAsStateWithLifecycle()
    val askAi = accounts.inUse.takeIf { accounts.accounts.getValue(it).connected }
    val actions = SettingsActions(store::change, onBack, host.snackbar, openAskAi)
    SettingsScreen(settings, askAi, actions)
}
