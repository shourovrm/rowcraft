package io.github.shourovrm.rowcraft.app

import io.github.shourovrm.rowcraft.files.FileAccess
import io.github.shourovrm.rowcraft.files.LastOpen
import io.github.shourovrm.rowcraft.files.LastOpenStore
import io.github.shourovrm.rowcraft.files.RecoveryStore
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** After the app has ended with a workbook open: the same workbook, place and mode again. */
class Reopening(
    private val opening: Opening,
    private val lastOpen: LastOpenStore,
    private val recovery: RecoveryStore,
    private val files: FileAccess
) {
    suspend fun reopen(workspace: Workspace) {
        val last = withContext(Dispatchers.IO) { lastOpen.take() } ?: return
        workspace.controller.place = last.place
        try {
            load(workspace, last)
        } catch (e: CancellationException) {
            // The app was left while the workbook loaded: it is still the one to open next time.
            withContext(NonCancellable + Dispatchers.IO) { lastOpen.write(last) }
            throw e
        }
        opening.resume(workspace, last.place)
    }

    private suspend fun load(workspace: Workspace, last: LastOpen) {
        val unsaved = withContext(Dispatchers.IO) {
            startEntries(files, recovery, emptyList()).recoveries.find { it.id == last.id }
        }
        when {
            unsaved != null -> opening.loadCopy(workspace, unsaved)

            last.uri != null -> opening.load(workspace, last.uri, last.id)
            // A new workbook nothing was finished in; a half-typed entry comes back with its id.
            else -> workspace.documents.create(last.name, last.id)
        }
    }
}
