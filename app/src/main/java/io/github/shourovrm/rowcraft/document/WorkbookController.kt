package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.CellFormat
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.engine.SelectionView
import io.github.shourovrm.rowcraft.engine.SheetView
import io.github.shourovrm.rowcraft.engine.WorkbookInfo
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The open workbook as the last finished engine call left it. */
data class WorkbookState(
    val info: WorkbookInfo,
    val selection: SelectionView,
    val format: CellFormat,
    val sheet: SheetView
)

/** The threads the engine is called on. */
data class EngineThreads(val engine: CoroutineDispatcher, val grid: CoroutineDispatcher)

/**
 * The one way screens reach the engine. Changes take their turn on the engine thread, in the
 * order they were made, so the main thread never waits for one.
 *
 * Call it from the main thread.
 */
class WorkbookController(
    private val session: WorkbookSessionInterface,
    private val threads: EngineThreads,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow<WorkbookState?>(null)

    /** `null` until a workbook has been opened. */
    val state: StateFlow<WorkbookState?> = _state.asStateFlow()

    private val _editing = MutableStateFlow(false)

    /** Edit mode; false is view mode, where nothing can be changed. */
    val editing: StateFlow<Boolean> = _editing.asStateFlow()

    /** The half-typed cell content. */
    val entries = CellEntries(this, scope)

    /** Kept up to date by the grid; set before a workbook opens, it is where that starts. */
    var place = Place()

    private val _errors = messageFlow<String>()

    /** Messages for the user from changes that failed. */
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    private val _reveals = messageFlow<CellRange?>()

    /** Asks the grid to scroll these cells into sight, or the active cell for `null`. */
    val reveals: SharedFlow<CellRange?> = _reveals.asSharedFlow()

    /** Asks the engine something in its turn; changes nothing. */
    suspend fun <T> query(block: WorkbookSessionInterface.() -> T): T =
        withContext(threads.engine) { session.block() }

    /** Reads the grid without waiting for the engine: only `viewport`, `sheetView`, `objects`,
     * `chartPrims`, `imageBytes`, `cellAt`, `rowTop`, `colLeft`, `frozen` and `exportBytes`. */
    suspend fun <T> read(block: WorkbookSessionInterface.() -> T): T =
        withContext(threads.grid) { session.block() }

    /** Runs [block] and publishes the new state. Throws what the engine throws. */
    suspend fun <T> change(block: WorkbookSessionInterface.() -> T): T =
        withContext(threads.engine) {
            try {
                session.block()
            } finally {
                _state.value = readState()
            }
        }

    /** Runs [block] in its turn without waiting for it; a failure goes to [errors]. */
    fun edit(block: WorkbookSessionInterface.() -> Unit): Job = scope.launch {
        try {
            change(block)
        } catch (e: EngineException) {
            report(e.message.orEmpty())
        }
    }

    /** Runs the engine command [id] in its turn; a failure goes to [errors]. */
    fun run(id: String, vararg params: Pair<String, Any?>): Job =
        edit { execute(id, jsonObject(*params)) }

    /** Undoes or redoes. An open entry goes in first, so that undo takes it back. */
    fun step(command: String) {
        entries.commit()
        run(command)
        reveal()
    }

    fun startEditing() {
        _editing.value = true
    }

    /** Back to view mode; a half-typed entry goes into its cell. */
    fun stopEditing() {
        entries.commit()
        _editing.value = false
    }

    fun reveal(cells: CellRange? = null) {
        _reveals.tryEmit(cells)
    }

    private fun readState() = WorkbookState(
        session.info(),
        session.selection(),
        session.cellFormat(),
        session.sheetView()
    )

    fun report(message: String) {
        _errors.tryEmit(message)
    }
}

/** For messages that nobody has to have seen: when they pile up, the oldest go. */
internal fun <T> messageFlow() =
    MutableSharedFlow<T>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
