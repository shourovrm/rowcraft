package io.github.shourovrm.rowcraft.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.files.RecoveryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartScreen(host: ScreenHost, onSettings: () -> Unit) {
    val newName = stringResource(R.string.app_untitled)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = { SettingsButton(onSettings) }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { host.viewModel.opening.create(newName) },
                icon = { Icon(painterResource(R.drawable.ic_app_new), null) },
                text = { Text(stringResource(R.string.app_new)) }
            )
        },
        snackbarHost = { SnackbarHost(host.snackbar) }
    ) { padding ->
        StartContent(host, Modifier.fillMaxSize().padding(padding))
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(R.drawable.ic_app_settings), stringResource(R.string.app_settings))
    }
}

@Composable
private fun StartContent(host: ScreenHost, modifier: Modifier) {
    val viewModel = host.viewModel
    val recents by viewModel.remembered.recents.files.collectAsStateWithLifecycle()
    var discards by remember { mutableIntStateOf(0) }
    // Read again once the engine is ready: opening at launch may have changed the copies.
    val entries by produceState(StartEntries(), recents, discards, viewModel.opening.busy) {
        value = withContext(Dispatchers.IO) {
            startEntries(viewModel.files, viewModel.stores.copies, recents)
        }
    }
    val actions = StartActions(
        openFile = host.launchers.openFile,
        open = { viewModel.closing.leave { viewModel.opening.open(it) } },
        remove = viewModel.remembered.recents::remove,
        recover = viewModel.opening::recover,
        discard = { entry ->
            viewModel.tasks.launch {
                discard(viewModel, entry)
                discards++
            }
        }
    )
    StartList(entries, actions, modifier)
}

private suspend fun discard(viewModel: RowCraftViewModel, entry: RecoveryEntry) =
    withContext(Dispatchers.IO) {
        viewModel.stores.copies.discard(entry.id)
        viewModel.stores.entries.discard(entry.id)
    }
