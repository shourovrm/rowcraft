package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.settings.SettingsActions
import io.github.shourovrm.rowcraft.settings.SettingsScreen

/** Connects the settings screen to the store. */
@Composable
fun SettingsRoute(host: ScreenHost, onBack: () -> Unit) {
    val store = host.viewModel.settings
    val settings by store.settings.collectAsStateWithLifecycle()
    SettingsScreen(settings, SettingsActions(store::change, onBack, host.snackbar))
}
