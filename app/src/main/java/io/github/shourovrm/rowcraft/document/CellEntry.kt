package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.EntryAlert

/** What the user has typed into a cell and not yet confirmed. The caret counts UTF-16 units. */
data class CellEntry(
    val sheet: Int,
    val row: Int,
    val column: Int,
    val text: String,
    val caret: Int = text.length
) {
    /** While a formula is typed, a tap on a cell inserts its name instead of leaving the cell. */
    val isFormula: Boolean get() = text.startsWith("=")
}

/** The cell's data validation objects to [entry], which stays open. */
data class RefusedEntry(val entry: CellEntry, val then: AfterEntry, val alert: EntryAlert)

/** Where the selection goes once an entry is in its cell. */
enum class AfterEntry(val engineName: String) {
    STAY("none"),
    DOWN("down"),
    RIGHT("right")
}
