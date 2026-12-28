package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The private storage that outlives the app. */
class RecoveryStores(
    val copies: RecoveryStore,
    val entries: EntryStore,
    val lastOpen: LastOpenStore
)

/**
 * Keeps what would be lost if the app ended now: the recovery copy, the half-typed entry and the
 * place. Copies and entries take turns separately, so typing never waits for a large workbook.
 */
class RecoveryKeeper(
    private val controller: WorkbookController,
    private val stores: RecoveryStores,
    private val io: CoroutineDispatcher
) {
    private val copyLock = Mutex()
    private val entryLock = Mutex()

    /** A workbook with a password; guarded by [entryLock]. */
    private var protectedId: String? = null

    /** Writes or drops the recovery copy of [document], read once it is this call's turn. */
    suspend fun update(document: StateFlow<OpenDocument?>) = copyLock.withLock {
        val current = document.value ?: return@withLock
        val typing = controller.entries.toKeep.value != null
        val dirty = controller.state.value?.info?.dirty == true
        if (current.unwritten || dirty || typing) {
            writeCopy(current)
        } else {
            withContext(io) { stores.copies.discard(current.id) }
        }
        // Only now does the copy or the file hold what had been typed.
        if (!typing) discardFinishedEntry(current.id)
    }

    suspend fun keepEntry(id: String, entry: CellEntry) = entryLock.withLock {
        if (id != protectedId) withContext(io) { stores.entries.write(id, entry) }
    }

    /**
     * The entry file is plain text, so what is typed into a workbook with a password is not stored
     * on disk: it is lost when the app ends before the entry is finished.
     */
    suspend fun protect(document: OpenDocument) = entryLock.withLock {
        protectedId = document.id.takeIf { document.password != null }
        if (protectedId != null) withContext(io) { stores.entries.discard(document.id) }
    }

    suspend fun storedEntry(id: String): CellEntry? = withContext(io) { stores.entries.read(id) }

    suspend fun rememberPlace(document: OpenDocument) {
        val place = controller.place.copy(editing = controller.editing.value)
        val last = LastOpen(document.id, document.name, document.uri, place)
        // One writer at a time: they share the file set aside.
        entryLock.withLock { withContext(io) { stores.lastOpen.write(last) } }
    }

    /** The workbook is saved, or the user has discarded its changes. */
    suspend fun forget(id: String) = copyLock.withLock {
        withContext(io) { stores.copies.discard(id) }
        entryLock.withLock {
            withContext(io) {
                stores.entries.discard(id)
                stores.lastOpen.clear()
            }
        }
    }

    private suspend fun writeCopy(document: OpenDocument) {
        // Read from the grid's snapshot, so a long calculation does not hold the copy back.
        val name = saveName(document.name)
        val password = document.passwordFor(name)
        val bytes = controller.read { exportBytes(name, password) }
        val entry = RecoveryEntry(document.id, document.name, document.uri, password != null)
        withContext(io) { stores.copies.write(entry, bytes) }
        rememberPlace(document)
    }

    private suspend fun discardFinishedEntry(id: String) = entryLock.withLock {
        // A new entry may have been begun while the copy was written.
        if (controller.entries.toKeep.value != null) return@withLock
        withContext(io) { stores.entries.discard(id) }
    }
}
