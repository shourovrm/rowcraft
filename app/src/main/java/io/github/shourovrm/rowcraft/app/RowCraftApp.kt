package io.github.shourovrm.rowcraft.app

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** The app's root: the start screen, or the editor when a workbook is open. */
@Composable
fun RowCraftApp(viewModel: RowCraftViewModel) {
    val snackbar = remember { SnackbarHostState() }
    Messages(viewModel, snackbar)
    val screen = ScreenHost(viewModel, rememberLaunchers(viewModel), snackbar)
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val workspace = viewModel.workspace
    val document = workspace?.documents?.document?.collectAsStateWithLifecycle()?.value
    when {
        showSettings -> {
            BackHandler { showSettings = false }
            SettingsRoute(screen) { showSettings = false }
        }

        workspace != null && document != null -> key(document.id) {
            EditorScreen(screen, workspace, document)
        }

        else -> StartScreen(screen) { showSettings = true }
    }
    AppDialogs(viewModel)
}

@Composable
private fun Messages(viewModel: RowCraftViewModel, snackbar: SnackbarHostState) {
    LaunchedEffect(viewModel) {
        viewModel.tasks.messages.collect { snackbar.showSnackbar(it) }
    }
    val controller = viewModel.workspace?.controller ?: return
    LaunchedEffect(controller) {
        controller.errors.collect { snackbar.showSnackbar(it) }
    }
}
