package io.github.shourovrm.rowcraft.app

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorTopBar(editor: Editor) {
    val editing by editor.controller.editing.collectAsStateWithLifecycle()
    TopAppBar(
        title = { WorkbookTitle(editor) },
        navigationIcon = {
            BarButton(BarIcon(R.drawable.ic_app_close, R.string.app_close)) {
                editor.viewModel.closing.leave()
            }
        },
        actions = {
            if (editing) UndoRedo(editor.controller)
            EditButton(editor.controller, editing)
            EditorMenu(editor)
        },
        windowInsets = TopAppBarDefaults.windowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
        )
    )
}

@Composable
private fun WorkbookTitle(editor: Editor) {
    val document = editor.document
    val state by editor.controller.state.collectAsStateWithLifecycle()
    val dirty = state?.info?.dirty == true
    val status = saveStatus(document, dirty, editor.viewModel.closing.saving)
    // Only a workbook without a file is renamed; others are copied under another name.
    val rename = Modifier.clickable(
        enabled = document.uri == null,
        onClickLabel = stringResource(R.string.app_rename)
    ) { editor.panels.renaming = true }
    Column(rename) {
        Text(
            document.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            stringResource(status),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UndoRedo(controller: WorkbookController) {
    val state by controller.state.collectAsStateWithLifecycle()
    val undo = BarIcon(R.drawable.ic_app_undo, R.string.app_undo, state?.info?.canUndo == true)
    BarButton(undo) { step(controller, "edit.undo") }
    val redo = BarIcon(R.drawable.ic_app_redo, R.string.app_redo, state?.info?.canRedo == true)
    BarButton(redo) { step(controller, "edit.redo") }
}

private fun step(controller: WorkbookController, command: String) {
    // An open entry goes in first, so that undo takes it back and not the edit before it.
    controller.entries.commit()
    controller.run(command)
    controller.reveal()
}

@Composable
private fun EditButton(controller: WorkbookController, editing: Boolean) {
    TextButton(onClick = if (editing) controller::stopEditing else controller::startEditing) {
        Text(stringResource(if (editing) R.string.app_done else R.string.app_edit))
    }
}

private data class BarIcon(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val enabled: Boolean = true
)

@Composable
private fun BarButton(button: BarIcon, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = button.enabled) {
        Icon(painterResource(button.icon), stringResource(button.label))
    }
}
