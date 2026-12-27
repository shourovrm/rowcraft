package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Typing into a cell, from the first letter until the content is in the workbook. */
class CellEntries(private val controller: WorkbookController, private val scope: CoroutineScope) {
    private val _open = MutableStateFlow<CellEntry?>(null)

    /** The entry being typed; `null` when none is. */
    val open: StateFlow<CellEntry?> = _open.asStateFlow()

    private val _toKeep = MutableStateFlow<CellEntry?>(null)

    /** The entry that would be lost if the app ended now: [open], or one still on its way in. */
    val toKeep: StateFlow<CellEntry?> = _toKeep.asStateFlow()

    private val _refusals = messageFlow<RefusedEntry>()

    /** Entries the cell's data validation objects to. */
    val refusals: SharedFlow<RefusedEntry> = _refusals.asSharedFlow()

    /** Opens an entry, or changes the open one's text or caret. */
    fun type(entry: CellEntry) {
        controller.startEditing()
        _open.value = entry
        _toKeep.value = entry
    }

    fun drop() {
        _open.value = null
        _toKeep.value = null
    }

    /**
     * Puts the open entry into its cell. When the engine or the cell's data validation refuses it,
     * it opens again. [warned] is true once the user has accepted a validation warning.
     */
    fun commit(then: AfterEntry = AfterEntry.STAY, warned: Boolean = false): Job? {
        val typed = _open.value ?: return null
        _open.value = null
        return scope.launch {
            try {
                putIntoCell(typed, then, warned)
            } catch (e: EngineException) {
                reopen(typed)
                controller.report(e.message.orEmpty())
            }
            _toKeep.value = _open.value
        }
    }

    private suspend fun putIntoCell(typed: CellEntry, then: AfterEntry, warned: Boolean) {
        val alert = controller.change {
            goTo(typed)
            val alert = if (warned) null else checkEntry(typed.text)
            if (alert == null) commit(typed.text, then.engineName)
            alert
        } ?: return
        reopen(typed)
        _refusals.tryEmit(RefusedEntry(typed, then, alert))
    }

    /** A formula may have sent the user to other sheets and cells since the entry began. */
    private fun WorkbookSessionInterface.goTo(typed: CellEntry) {
        if (info().activeSheet.toInt() != typed.sheet) activateSheet(typed.sheet.toUInt())
        val active = selection()
        if (active.activeRow.toInt() != typed.row || active.activeCol.toInt() != typed.column) {
            select(typed.row.toUInt(), typed.column.toUInt(), false)
        }
    }

    /** Unless the user has begun typing elsewhere meanwhile. */
    private fun reopen(typed: CellEntry) {
        _open.compareAndSet(null, typed)
    }
}
