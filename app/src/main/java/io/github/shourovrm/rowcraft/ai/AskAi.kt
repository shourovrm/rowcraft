package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.engine.FormulaTrial
import kotlinx.coroutines.flow.StateFlow

enum class AiTask { FORMULA, EXPLAIN, ASK, TIDY }

/** The cell that was selected when the panel opened. */
data class AiCell(
    val sheet: UInt,
    val sheetName: String,
    val row: UInt,
    val col: UInt,
    val formula: String,
    /** The names of all the selected cells, such as `B2:B9, D4`. */
    val selected: String
) {
    val name: String get() = cellName(row.toInt(), col.toInt())

    val filled: Boolean get() = formula.isNotEmpty()
}

/** A column that can be marked private. */
data class AiColumn(val sheet: String, val key: String, val label: String, val private: Boolean)

/** What Tidy a column would send of the selected cell's column. */
data class AiTidyColumn(val texts: Int, val leftOut: Int, val private: Boolean)

/** A new text for [from], which [cells] cells hold. */
data class AiChange(val from: String, val to: String, val cells: UInt, val digitsDiffer: Boolean)

sealed interface AiResult {
    /**
     * [trial] is null when the formula cannot be entered, and [problem] then says why. Without a
     * [format] the cell keeps its own.
     */
    data class Formula(
        val formula: String,
        val format: String?,
        val note: String,
        val trial: FormulaTrial?,
        val problem: String = ""
    ) : AiResult

    /** An explanation with nothing to correct, or why the task cannot be done. */
    data class Note(val text: String) : AiResult

    data class Tidy(val headingRow: UInt?, val changes: List<AiChange>) : AiResult
}

sealed interface AiPhase {
    data object Choosing : AiPhase

    data object Working : AiPhase

    /** [sentAt] is the workbook's revision when the request was sent. */
    data class Answered(val result: AiResult, val sentAt: ULong) : AiPhase

    /** [message] is the string resource that tells the user. */
    data class Failed(val failure: AiFailure, val message: Int) : AiPhase
}

data class AskAiState(
    val cell: AiCell,
    /** False in view mode, where nothing can be changed. */
    val editing: Boolean,
    /** Null while no account is connected. */
    val provider: AiProvider?,
    /** The user has said never to use AI on this workbook. */
    val blocked: Boolean,
    val task: AiTask,
    val columns: List<AiColumn>,
    val tidy: AiTidyColumn,
    /** The workbook's revision now. */
    val revision: ULong,
    val phase: AiPhase = AiPhase.Choosing,
    /** Set while the user looks at what would be sent. */
    val sent: AiRequest? = null
) {
    /** Whether the workbook changed after the request of the answer shown was sent. */
    val outdated: Boolean
        get() = phase is AiPhase.Answered && phase.sentAt != revision

    /** Whether Insert and Apply are on. */
    val canChange: Boolean
        get() {
            val result = (phase as? AiPhase.Answered)?.result ?: return false
            val applicable = when (result) {
                is AiResult.Formula -> result.trial?.circular == false
                is AiResult.Tidy -> true
                is AiResult.Note -> false
            }
            return editing && !outdated && applicable
        }

    fun canSend(request: String): Boolean = when {
        blocked || task !in offeredTasks(editing, cell) -> false
        task == AiTask.EXPLAIN -> true
        task == AiTask.TIDY && (tidy.private || tidy.texts == 0) -> false
        else -> request.isNotBlank()
    }
}

internal fun offeredTasks(editing: Boolean, cell: AiCell): List<AiTask> = AiTask.entries.filter {
    when (it) {
        AiTask.FORMULA, AiTask.TIDY -> editing
        AiTask.EXPLAIN -> cell.formula.startsWith("=")
        AiTask.ASK -> true
    }
}

/** The work behind the Ask AI panel. Call it from the main thread. */
interface AskAi {
    /** Null while the panel is closed. */
    val state: StateFlow<AskAiState?>

    fun open()

    /** Also stops the request under way. */
    fun close()

    fun choose(task: AiTask)

    /** Shows what sending [request] would send; null puts it away again. */
    fun see(request: String?)

    fun send(request: String)

    fun stop()

    /** Insert, or Apply with the changes at [chosen] in the tidy result. Closes the panel. */
    fun apply(chosen: Set<Int> = emptySet())

    fun setPrivate(column: AiColumn, private: Boolean)

    fun setBlocked(blocked: Boolean)
}
