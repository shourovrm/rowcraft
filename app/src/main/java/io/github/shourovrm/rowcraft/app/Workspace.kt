package io.github.shourovrm.rowcraft.app

import io.github.shourovrm.rowcraft.ai.AskAi
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.files.DocumentFiles
import io.github.shourovrm.rowcraft.files.RecoveryKeeper
import io.github.shourovrm.rowcraft.files.SaveScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** What exists once the engine has started. */
class Workspace(
    val controller: WorkbookController,
    val documents: DocumentFiles,
    val keeper: RecoveryKeeper,
    val scheduler: SaveScheduler,
    val askAi: AskAi
) {
    /** Sends every finished edit and every half-typed one on its way to private storage. */
    fun followEdits(scope: CoroutineScope, tasks: Tasks) {
        scope.launch {
            controller.state
                .map { state -> state?.info?.let { it.documentId to it.revision } }
                .distinctUntilChanged()
                .collect { scheduler.edited() }
        }
        scope.launch {
            controller.entries.toKeep.collect { entry ->
                val id = documents.document.value?.id
                // Reported one by one: a failed write must not end the following ones.
                if (entry != null && id != null) tasks.report { keeper.keepEntry(id, entry) }
            }
        }
        // A workbook with only a half-typed entry needs a copy too; a finished entry is dropped
        // once the next copy is written.
        scope.launch {
            controller.entries.toKeep
                .map { it != null }
                .distinctUntilChanged()
                .collect { scheduler.recoveryNeeded() }
        }
    }

    /**
     * Puts an open entry into its cell. False when the cell refused it: it is then open again and
     * whatever wanted the finished workbook has to wait.
     */
    suspend fun finishEntry(): Boolean {
        controller.entries.commit()?.join()
        return controller.entries.open.value == null
    }
}
