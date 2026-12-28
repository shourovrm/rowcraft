package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.Place
import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.files.RecoveryEntry
import io.github.shourovrm.rowcraft.files.newDocumentId
import io.github.shourovrm.rowcraft.files.opensAsValues
import java.io.File
import kotlinx.coroutines.Deferred

/** Something waits for its password; [answer] tries again with one. */
class PasswordRequest(val wrong: Boolean, val answer: (password: String) -> Unit)

/** Puts a workbook on the screen: a new one, a file, or a recovery copy. */
class Opening(
    private val workspace: Deferred<Workspace>,
    private val tasks: Tasks,
    private val remembered: Remembered,
    private val recoveryCopy: (id: String) -> File
) {
    var busy by mutableStateOf(false)
        private set
    var passwordRequest by mutableStateOf<PasswordRequest?>(null)

    fun create(name: String) = show {
        documents.create(name)
        controller.startEditing()
    }

    fun recover(entry: RecoveryEntry) = show { loadCopy(this, entry) }

    fun open(uri: String) = show { load(this, uri, newDocumentId()) }

    /** Opens the file at [uri] with the recovery id [id], asking for its password if it has one. */
    suspend fun load(ready: Workspace, uri: String, id: String) = openOrAsk(ready) { password ->
        ready.documents.open(uri, password, id)
        remembered.add(uri)
        val name = ready.documents.document.value?.name.orEmpty()
        if (opensAsValues(name)) tasks.show(R.string.app_formulas_are_values)
    }

    /** Opens a recovery copy; the copy stays whether or not its password is given. */
    suspend fun loadCopy(ready: Workspace, entry: RecoveryEntry) = openOrAsk(ready) { password ->
        ready.documents.recover(entry, recoveryCopy(entry.id), password)
    }

    /** Goes on in the mode the workbook was left in, once it is open. */
    fun resume(ready: Workspace, place: Place) {
        // Nothing is there when the file has gone, or it or its copy waits for a password.
        if (ready.documents.document.value == null) return
        if (place.editing) ready.controller.startEditing()
        ready.scheduler.recoveryNeeded()
    }

    private suspend fun openOrAsk(
        ready: Workspace,
        password: String? = null,
        open: suspend (password: String?) -> Unit
    ) {
        passwordRequest = null
        try {
            open(password)
        } catch (expected: EngineException.NeedsPassword) {
            ask(ready.controller.place, wrong = false, open)
        } catch (expected: EngineException.WrongPassword) {
            ask(ready.controller.place, wrong = true, open)
        }
    }

    private fun ask(place: Place, wrong: Boolean, open: suspend (password: String?) -> Unit) {
        passwordRequest = PasswordRequest(wrong) { password ->
            show(place) {
                openOrAsk(this, password, open)
                resume(this, place)
            }
        }
    }

    /** Shows the spinner, which also keeps the user from opening something else meanwhile. */
    suspend fun whileBusy(block: suspend () -> Unit) {
        busy = true
        try {
            block()
        } finally {
            busy = false
        }
    }

    private fun show(place: Place = Place(), action: suspend Workspace.() -> Unit) = tasks.launch {
        whileBusy {
            val ready = workspace.await()
            ready.askAi.close()
            ready.controller.stopEditing()
            // Before loading: the grid reads it as soon as the workbook is there.
            ready.controller.place = place
            ready.action()
        }
    }
}
