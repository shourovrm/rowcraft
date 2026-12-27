package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.shourovrm.rowcraft.files.saveName
import io.github.shourovrm.rowcraft.settings.SettingsStore
import kotlinx.coroutines.Deferred

/** Saving, and leaving the open workbook without losing what was typed. */
class Closing(
    private val workspace: Deferred<Workspace>,
    private val tasks: Tasks,
    private val settings: SettingsStore,
    private val remembered: Remembered
) {
    var saving by mutableStateOf(false)
        private set

    /** The suggested name while the user is to choose where to save. */
    var placeRequest by mutableStateOf<String?>(null)
        private set

    /** What happens after leaving, while the user is asked Save, Discard or Cancel. */
    var unsavedQuestion by mutableStateOf<(() -> Unit)?>(null)
        private set

    /** What saves the workbook, while the user is told that its password will not be kept. */
    var passwordWarning by mutableStateOf<(() -> Unit)?>(null)

    private var afterPlace: () -> Unit = {}

    /** Saves to the workbook's file, or asks where when there is none to write. */
    fun save(next: () -> Unit = {}) = tasks.launch {
        val ready = workspace.await()
        if (!ready.finishEntry()) return@launch
        val document = ready.documents.document.value ?: return@launch
        if (document.losesPassword) {
            passwordWarning = { saveNow(next) }
        } else {
            saveNow(next)
        }
    }

    /** [uri] is null when the user backed out of the picker. */
    fun placeChosen(uri: String?) {
        placeRequest = null
        val next = afterPlace
        afterPlace = {}
        if (uri != null) tasks.launch { write(uri, next) }
    }

    /** Closes the open workbook, saving or asking first, then runs [next]. */
    fun leave(next: () -> Unit = {}) = tasks.launch {
        val ready = workspace.await()
        val document = ready.documents.document.value
        if (document == null) {
            next()
            return@launch
        }
        if (!ready.finishEntry()) return@launch
        when {
            !ready.documents.needsSaving() -> close(next)
            document.canAutosave(settings.settings.value.autosave) -> save { discard(next) }
            else -> unsavedQuestion = next
        }
    }

    fun answerSave() {
        val next = unsavedQuestion ?: return
        unsavedQuestion = null
        save { discard(next) }
    }

    fun answerDiscard() {
        val next = unsavedQuestion ?: return
        unsavedQuestion = null
        discard(next)
    }

    fun answerCancel() {
        unsavedQuestion = null
    }

    private fun discard(next: () -> Unit) = tasks.launch { close(next) }

    private fun saveNow(next: () -> Unit) = tasks.launch {
        val document = workspace.await().documents.document.value ?: return@launch
        val uri = document.uri
        if (uri == null || document.needsPlace) {
            afterPlace = next
            placeRequest = saveName(document.name)
        } else {
            write(uri, next)
        }
    }

    private suspend fun close(next: () -> Unit) {
        val ready = workspace.await()
        ready.documents.close()
        ready.controller.entries.drop()
        ready.controller.stopEditing()
        next()
    }

    private suspend fun write(uri: String, next: () -> Unit) {
        saving = true
        try {
            workspace.await().documents.saveTo(uri)
        } finally {
            saving = false
        }
        remembered.add(uri)
        next()
    }
}
