package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.cellName
import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.engine.SheetTab

/** What the find bar holds. */
data class FindQuery(
    val what: String = "",
    val replacement: String = "",
    val matchCase: Boolean = false,
    val wholeCell: Boolean = false,
    val everySheet: Boolean = false
)

/** A cell, ordered by sheet, then row, then column. */
data class Hit(val sheet: Int, val row: Int, val column: Int) : Comparable<Hit> {
    override fun compareTo(other: Hit): Int =
        compareValuesBy(this, other, Hit::sheet, Hit::row, Hit::column)
}

private val cellPattern = Regex("""([A-Z]+)(\d+)""")
private const val LETTERS = 26

/** The row and column of a name such as `B3`; the inverse of [cellName]. */
fun parseCellName(name: String): Pair<Int, Int> {
    val (letters, digits) = requireNotNull(cellPattern.matchEntire(name)) { name }.destructured
    val column = letters.fold(0) { total, letter -> total * LETTERS + (letter - 'A' + 1) }
    return digits.toInt() - 1 to column - 1
}

/** The cells found, in order; those on hidden sheets cannot be shown and are left out. */
fun hitsOf(found: List<Pair<String, String>>, sheets: List<SheetTab>): List<Hit> =
    found.mapNotNull { (sheetName, cell) ->
        val sheet = sheets.indexOfFirst { it.name == sheetName && !it.hidden }
        val (row, column) = parseCellName(cell)
        Hit(sheet, row, column).takeIf { sheet >= 0 }
    }.sorted()

/** The hit after or before [from], going round at the ends; null without hits. */
fun neighbourHit(hits: List<Hit>, from: Hit, forward: Boolean): Hit? = if (forward) {
    hits.firstOrNull { it > from } ?: hits.firstOrNull()
} else {
    hits.lastOrNull { it < from } ?: hits.lastOrNull()
}

private fun FindQuery.params() = listOf(
    "what" to what,
    "matchCase" to matchCase,
    "wholeCell" to wholeCell,
    "within" to if (everySheet) "workbook" else "sheet"
)

fun findCommand(query: FindQuery): Command =
    Command("edit.find", jsonObject(query.params() + ("all" to true)))

/** Replaces in the active cell only, or in every match. */
fun replaceCommand(query: FindQuery, all: Boolean): Command {
    val change = listOf("with" to query.replacement, "all" to all)
    return Command("edit.replace", jsonObject(query.params() + change))
}
