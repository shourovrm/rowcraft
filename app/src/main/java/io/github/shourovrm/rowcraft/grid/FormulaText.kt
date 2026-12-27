package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange

/** A cell or range named in a formula, at `start` until `end` of its text. */
data class FormulaReference(
    val start: Int,
    val end: Int,
    /** `null` for the formula's own sheet. */
    val sheet: String?,
    val range: CellRange
)

/** A reference that a tap put into the formula, which a drag or another tap may change. */
data class PointedReference(
    val start: Int,
    val end: Int,
    val anchor: CellId,
    /** The sheet the cells are on. */
    val sheet: Int,
    val range: CellRange
)

private const val SHEET = "(?:('(?:[^']|'')+'|[\\p{L}_][\\p{L}\\p{M}\\p{N}_.]*)!)?"
private const val CELL = "(\\$?[A-Za-z]{1,3}\\$?[0-9]{1,7})"
private val REFERENCE = Regex(
    "(?<![\\p{L}\\p{N}_.!$])$SHEET$CELL(?::$CELL)?(?![\\p{L}\\p{N}_(!])"
)
private val STRING = Regex("\"[^\"]*(\"|$)")
private val PLAIN_SHEET = Regex("[\\p{L}_][\\p{L}\\p{M}\\p{N}_]*")
private const val OPERATORS = "=(,+-*/^&:<>"
private const val LETTERS = 26

/** The cells a formula names, text in quotes left out. */
fun findReferences(text: String): List<FormulaReference> {
    if (!text.startsWith("=")) return emptyList()
    val quoted = STRING.findAll(text).map { it.range }.toList()
    return REFERENCE.findAll(text)
        .filter { match -> quoted.none { match.range.first in it } }
        .map { reference(it) }
        .toList()
}

private fun reference(match: MatchResult): FormulaReference {
    val (sheet, firstName, lastName) = match.destructured
    val first = cellOf(firstName)
    val last = if (lastName.isEmpty()) first else cellOf(lastName)
    return FormulaReference(
        match.range.first,
        match.range.last + 1,
        sheet.removeSurrounding("'").replace("''", "'").ifEmpty { null },
        rangeBetween(first, last)
    )
}

/** The cell of a name such as `$B$3`. */
private fun cellOf(name: String): CellId {
    val plain = name.replace("$", "")
    val letters = plain.takeWhile { it.isLetter() }
    return CellId(plain.drop(letters.length).toInt() - 1, columnIndex(letters))
}

private fun columnIndex(letters: String): Int =
    letters.uppercase().fold(0) { total, letter -> total * LETTERS + (letter - 'A' + 1) } - 1

/** Whether a tapped cell's name may go in at [caret] of a formula. */
fun referenceFits(text: String, caret: Int): Boolean {
    if (!text.startsWith("=") || caret !in 1..text.length) return false
    val before = text.substring(0, caret)
    val inQuotes = before.count { it == '"' } % 2 == 1
    return !inQuotes && before.trimEnd().last() in OPERATORS
}

/** `Sheet2!`, in quotes when the name needs them. */
fun sheetPrefix(name: String): String =
    if (PLAIN_SHEET.matches(name)) "$name!" else "'${name.replace("'", "''")}'!"

/** The reference a tap may replace: the one just put in, with the caret still after it. */
fun CellEntry.replaceable(pointed: PointedReference?): PointedReference? =
    pointed?.takeIf { it.end == caret && it.end <= text.length }

/**
 * The entry with `pointed`'s cells written at its place, replacing `previous`. [prefix] is the
 * sheet's name when the cells are on another one.
 */
fun CellEntry.pointing(
    pointed: PointedReference,
    prefix: String,
    previous: PointedReference?
): Pair<CellEntry, PointedReference> {
    val from = previous?.start ?: caret
    val to = previous?.end ?: caret
    val name = prefix + pointed.range.name()
    val written = copy(text = text.replaceRange(from, to, name), caret = from + name.length)
    return written to pointed.copy(start = from, end = from + name.length)
}
