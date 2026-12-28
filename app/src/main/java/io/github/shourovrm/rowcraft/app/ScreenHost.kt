package io.github.shourovrm.rowcraft.app

import androidx.compose.material3.SnackbarHostState
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.files.OpenDocument

/** What every screen works with. */
data class ScreenHost(
    val viewModel: RowCraftViewModel,
    val launchers: Launchers,
    val snackbar: SnackbarHostState,
    val openAskAiSettings: () -> Unit
)

/** What the editor screen's parts work with. */
data class Editor(
    val screen: ScreenHost,
    val workspace: Workspace,
    val document: OpenDocument,
    val panels: EditorPanels
) {
    val viewModel: RowCraftViewModel get() = screen.viewModel
    val controller: WorkbookController get() = workspace.controller
}
