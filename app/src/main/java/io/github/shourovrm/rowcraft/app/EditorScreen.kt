package io.github.shourovrm.rowcraft.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.ai.AskAiSheet
import io.github.shourovrm.rowcraft.files.OpenDocument
import io.github.shourovrm.rowcraft.grid.FormulaBar
import io.github.shourovrm.rowcraft.grid.GridPane
import io.github.shourovrm.rowcraft.tools.EditingToolbar
import io.github.shourovrm.rowcraft.tools.FindBar
import io.github.shourovrm.rowcraft.tools.SheetTabs
import io.github.shourovrm.rowcraft.tools.ToolHooks
import io.github.shourovrm.rowcraft.tools.ToolSheetHost

@Composable
fun EditorScreen(screen: ScreenHost, workspace: Workspace, document: OpenDocument) {
    val panels = remember { EditorPanels() }
    val editor = Editor(screen, workspace, document, panels)
    val controller = workspace.controller
    val editing by controller.editing.collectAsStateWithLifecycle()
    // The handler declared last wins: Find closes first, then edit mode, then the workbook.
    BackHandler { screen.viewModel.closing.leave() }
    BackHandler(enabled = editing, onBack = controller::stopEditing)
    BackHandler(enabled = panels.finding) { panels.finding = false }
    Scaffold(
        modifier = Modifier.onKeyEvent { pressShortcut(editor, it) },
        topBar = { EditorBar(editor) },
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        snackbarHost = { SnackbarHost(screen.snackbar, Modifier.imePadding()) }
    ) { padding ->
        EditorBody(
            editor,
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
        )
    }
    EditorOverlays(editor)
}

/** Ctrl+F finds and Ctrl+S saves, wherever the focus is. */
private fun pressShortcut(editor: Editor, event: KeyEvent): Boolean {
    val key = event.key.takeIf { event.type == KeyEventType.KeyDown && event.isCtrlPressed }
    if (key == Key.F) editor.panels.finding = true
    if (key == Key.S) editor.viewModel.closing.save()
    return key == Key.F || key == Key.S
}

@Composable
private fun EditorBody(editor: Editor, modifier: Modifier) {
    val controller = editor.controller
    val panels = editor.panels
    val editing by controller.editing.collectAsStateWithLifecycle()
    Column(modifier) {
        if (panels.finding) FindBar(controller, { panels.finding = false })
        FormulaBar(controller)
        GridPane(controller, { panels.sheet = it }, Modifier.weight(1f))
        // Find and the keyboard leave too little of the sheet to spare room for these.
        if (editing && !panels.finding) {
            EditingToolbar(controller, editor.workspace.askAi::open) { panels.sheet = it }
        }
        if (!panels.finding) SheetTabs(controller, { panels.sheet = it })
    }
}

/** Below this a window with the keyboard open, a landscape phone, has no room for the top bar. */
private val SHORT_WINDOW = 480.dp

fun showsTopBar(keyboardUp: Boolean, windowHeight: Dp) = !keyboardUp || windowHeight >= SHORT_WINDOW

@Composable
private fun EditorBar(editor: Editor) {
    val density = LocalDensity.current
    val keyboard = WindowInsets.ime
    // Derived, so the keyboard's animation does not recompose the bar on every frame.
    val keyboardUp by remember(keyboard, density) {
        derivedStateOf { keyboard.getBottom(density) > 0 }
    }
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    if (showsTopBar(keyboardUp, windowHeight)) EditorTopBar(editor)
}

@Composable
private fun EditorOverlays(editor: Editor) {
    val panels = editor.panels
    if (panels.renaming) RenameDialog(editor)
    if (panels.password) PasswordSettingDialog(editor)
    if (panels.exporting) ExportDialog(editor)
    panels.printing?.let { PrintSheet(editor, it) }
    PagesDialog(editor.viewModel.exporting)
    AskAiSheet(editor.workspace.askAi, editor.screen.openAskAiSettings)
    val sheet = panels.sheet ?: return
    val hooks = ToolHooks(
        show = { panels.sheet = it },
        message = editor.viewModel.tasks::show
    )
    ToolSheetHost(editor.controller, sheet, hooks)
}
