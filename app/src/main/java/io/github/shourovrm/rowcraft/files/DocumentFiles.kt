package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.WorkbookController
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The bytes exist in the recovery folder but did not reach the chosen file. */
class WriteFailedException(cause: Exception) : IOException(cause.message, cause)

fun newDocumentId(): String = UUID.randomUUID().toString()

/**
 * Opens and saves the one open workbook. A lock makes these take turns, so one workbook's bytes
 * never land in another's file. The recovery copy is not held up by a slow save.
 */
class DocumentFiles(
    private val controller: WorkbookController,
    private val files: FileAccess,
    private val loader: DocumentLoader,
    private val keeper: RecoveryKeeper,
    private val io: CoroutineDispatcher
) {
    private val lock = Mutex()
    private val _document = MutableStateFlow<OpenDocument?>(null)
    val document: StateFlow<OpenDocument?> = _document.asStateFlow()

    /** There is something the workbook's file does not hold. */
    suspend fun needsSaving(): Boolean =
        _document.value?.unwritten == true || controller.query { info().dirty }

    suspend fun create(name: String, id: String = newDocumentId()) =
        lock.withLock { show(loader.create(name, id)) }

    suspend fun open(uri: String, password: String?, id: String = newDocumentId()) =
        lock.withLock { show(loader.open(uri, password, id)) }

    suspend fun recover(entry: RecoveryEntry, copy: File) =
        lock.withLock { show(loader.recover(entry, copy)) }

    /** A new name for a workbook that has no file yet. */
    fun rename(name: String) {
        val current = _document.value ?: return
        if (current.uri == null) _document.value = current.copy(name = saveName("$name.xlsx"))
    }

    /** Writes to [uri]; the workbook's own, or a place just chosen. */
    suspend fun saveTo(uri: String) = lock.withLock {
        val current = _document.value ?: return@withLock
        // Until the write is verified the recovery copy has to stay, though the engine calls
        // the workbook saved as soon as it has handed over the bytes.
        _document.value = current.copy(unwritten = true)
        val name = write(current, uri)
        _document.value = OpenDocument(current.id, name, uri, writable = true)
        keeper.update(document)
    }

    suspend fun autosave(settingOn: Boolean) {
        val current = _document.value ?: return
        val uri = current.uri ?: return
        if (current.canAutosave(settingOn) && controller.query { info().dirty }) saveTo(uri)
    }

    /** Call once the workbook is saved or the user has discarded its changes. */
    suspend fun close() = lock.withLock {
        val current = _document.value ?: return@withLock
        _document.value = null
        keeper.forget(current.id)
    }

    private suspend fun show(opened: OpenDocument) {
        // Read before the workbook is shown: a recovery run for it would drop the stored entry.
        val typed = keeper.storedEntry(opened.id)
        _document.value = opened
        if (typed != null) controller.entries.type(typed)
    }

    /** Returns the name of the file written. */
    private suspend fun write(current: OpenDocument, uri: String): String = try {
        val own = uri == current.uri
        val name = if (own) current.name else withContext(io) { files.describe(uri) }.name
        val bytes = controller.change { saveBytes(saveName(name), null) }
        withContext(io) { files.write(uri, bytes) }
        name
    } catch (e: IOException) {
        keepUnwritten(current)
        throw WriteFailedException(e)
    } catch (e: SecurityException) {
        keepUnwritten(current)
        throw WriteFailedException(e)
    }

    private suspend fun keepUnwritten(current: OpenDocument) {
        _document.value = current.copy(unwritten = true, writeFailed = true)
        keeper.update(document)
    }
}
