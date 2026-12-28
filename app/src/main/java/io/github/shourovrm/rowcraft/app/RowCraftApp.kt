package io.github.shourovrm.rowcraft.app

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.tools.LocalMessages

/** The app's root: the start screen, or the editor when a workbook is open. */
@Composable
fun RowCraftApp(viewModel: RowCraftViewModel) {
    val snackbar = remember { SnackbarHostState() }
    Messages(viewModel, snackbar)
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAskAiSettings by rememberSaveable { mutableStateOf(false) }
    val openAskAiSettings = { showAskAiSettings = true }
    val screen = ScreenHost(viewModel, rememberLaunchers(viewModel), snackbar, openAskAiSettings)
    val workspace = viewModel.workspace
    val document = workspace?.documents?.document?.collectAsStateWithLifecycle()?.value
    when {
        // First, because it opens over the settings or the editor and goes back to them.
        showAskAiSettings -> {
            BackHandler { showAskAiSettings = false }
            AskAiSettingsRoute(viewModel) { showAskAiSettings = false }
        }

        showSettings -> {
            BackHandler { showSettings = false }
            SettingsRoute(screen, openAskAiSettings) { showSettings = false }
        }

        workspace != null && document != null -> key(document.id) {
            CompositionLocalProvider(LocalMessages provides snackbar) {
                EditorScreen(screen, workspace, document)
            }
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
