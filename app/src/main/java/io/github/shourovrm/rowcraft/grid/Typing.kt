package io.github.shourovrm.rowcraft.grid

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.shourovrm.rowcraft.document.AfterEntry
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController

/** The state of the keyboard and of the entry that the workbook does not hold. */
class Typing {
    /** Set to open the keyboard on the formula bar's field. */
    var wantsKeyboard by mutableStateOf(false)

    /** The formula bar's field has the keyboard. */
    var focused by mutableStateOf(false)
    var numbers by mutableStateOf(false)

    /** The next letter replaces the cell's content rather than adding to it. */
    var replaceNext by mutableStateOf(true)

    /** Changes with every cell picked by a tap, so the field starts afresh. */
    var picks by mutableIntStateOf(0)

    /** The reference last put into the formula by a tap. */
    var pointed by mutableStateOf<PointedReference?>(null)

    /** Counts what has been typed, each time asking for the entry's cell to be in sight. */
    var typed by mutableIntStateOf(0)

    /** The engine's functions, read once. */
    var functions by mutableStateOf(emptyList<FunctionHelp>())

    /** The cell's content as it was when the open entry began. */
    var original: String? = null

    /** The cell a tap has picked and the engine has not yet selected. */
    var tapped by mutableStateOf<CellId?>(null)
}

/** The formula bar's or a key's new text and caret: opens or changes the entry. */
fun WorkbookController.typeText(typing: Typing, text: String, caret: Int = text.length) {
    typing.typed++
    val open = entries.open.value
    if (open != null) {
        if (open.text != text) typing.pointed = null
        entries.type(open.copy(text = text, caret = caret))
        return
    }
    val now = state.value ?: return
    val cell = typing.tapped
        ?: CellId(now.selection.activeRow.toInt(), now.selection.activeCol.toInt())
    typing.original = now.selection.formula.takeIf { typing.tapped == null }
    typing.pointed = null
    entries.type(CellEntry(now.info.activeSheet.toInt(), cell.row, cell.column, text, caret))
}

/** Types [inserted] in place of the open entry's caret. */
fun WorkbookController.typeAtCaret(typing: Typing, inserted: String) {
    val open = entries.open.value
    if (open == null) {
        typeText(typing, inserted)
    } else {
        val caret = open.caret.coerceIn(0, open.text.length)
        val text = open.text.substring(0, caret) + inserted + open.text.substring(caret)
        typeText(typing, text, caret + inserted.length)
    }
}

/** Enter, Tab or a tap elsewhere: the entry goes into its cell and the selection follows. */
fun WorkbookController.finishEntry(typing: Typing, then: AfterEntry) {
    typing.pointed = null
    typing.replaceNext = true
    // What is typed before the engine has moved the selection belongs to the next cell.
    val next = entries.open.value?.neighbour(then)
    typing.tapped = next
    val job = entries.commit(then) ?: return
    job.invokeOnCompletion {
        if (typing.tapped == next) typing.tapped = null
        if (then != AfterEntry.STAY) reveal()
    }
}

private fun CellEntry.neighbour(then: AfterEntry): CellId? = when (then) {
    AfterEntry.DOWN -> CellId(row + 1, column)
    AfterEntry.RIGHT -> CellId(row, column + 1)
    AfterEntry.STAY -> null
}
