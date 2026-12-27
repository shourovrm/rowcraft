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

data class PasswordRequest(val uri: String, val wrong: Boolean)

/** A file to open, and the recovery id it is to have. */
data class FileRequest(
    val uri: String,
    val password: String? = null,
    val id: String = newDocumentId()
)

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

    fun recover(entry: RecoveryEntry) = show {
        documents.recover(entry, recoveryCopy(entry.id))
    }

    fun open(uri: String, password: String? = null) =
        show { load(this, FileRequest(uri, password)) }

    /** Opens the file at [uri], asking for its password when it needs one. */
    suspend fun load(ready: Workspace, request: FileRequest) {
        val uri = request.uri
        passwordRequest = null
        try {
            ready.documents.open(uri, request.password, request.id)
        } catch (expected: EngineException.NeedsPassword) {
            passwordRequest = PasswordRequest(uri, wrong = false)
            return
        } catch (expected: EngineException.WrongPassword) {
            passwordRequest = PasswordRequest(uri, wrong = true)
            return
        }
        remembered.add(uri)
        val name = ready.documents.document.value?.name.orEmpty()
        if (opensAsValues(name)) tasks.show(R.string.app_formulas_are_values)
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

    private fun show(action: suspend Workspace.() -> Unit) = tasks.launch {
        whileBusy {
            val ready = workspace.await()
            ready.controller.stopEditing()
            // Before loading: the grid reads it as soon as the workbook is there.
            ready.controller.place = Place()
            ready.action()
        }
    }
}
