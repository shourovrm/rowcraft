package io.github.shourovrm.rowcraft.grid

import org.json.JSONArray

/** A function the engine knows. */
data class FunctionHelp(val name: String, val signature: String, val description: String)

/** The result of `formulas.functions`. */
fun parseFunctions(json: String): List<FunctionHelp> {
    val array = JSONArray(json)
    return List(array.length()) { index ->
        val function = array.getJSONObject(index)
        FunctionHelp(
            function.getString("name"),
            function.optString("signature"),
            function.optString("description")
        )
    }
}

private val WORD = Regex("(?<![\\p{L}\\p{N}_.!$'])[A-Za-z][A-Za-z0-9.]*$")
private val QUOTED = Regex("\"[^\"]*(\"|$)")

/** A closing bracket, or an opening one with the function name before it. */
private val BRACKETS = Regex("([\\p{L}\\p{N}.]*)\\(|\\)")
private const val MOST_SUGGESTIONS = 20

/** The function name being typed before [caret] of a formula, or `null`. */
fun wordBeingTyped(text: String, caret: Int): String? {
    if (!text.startsWith("=") || caret !in 1..text.length) return null
    val before = text.substring(0, caret)
    val inQuotes = before.count { it == '"' } % 2 == 1
    return if (inQuotes) null else WORD.find(before)?.value
}

fun suggestions(functions: List<FunctionHelp>, word: String): List<FunctionHelp> =
    functions.filter { it.name.startsWith(word, ignoreCase = true) }.take(MOST_SUGGESTIONS)

/** The name of the function whose brackets [caret] is inside, the innermost one; or `null`. */
fun functionAround(text: String, caret: Int): String? {
    if (!text.startsWith("=")) return null
    val open = ArrayDeque<String>()
    for (bracket in BRACKETS.findAll(text.take(caret).replace(QUOTED, ""))) {
        if (bracket.value == ")") open.removeLastOrNull() else open.addLast(bracket.groupValues[1])
    }
    return open.lastOrNull { it.isNotEmpty() }
}

/** Numbers for a number cell, letters for text, and for an empty cell like the cell above. */
fun startsWithNumbers(block: SheetBlock?, cell: CellId): Boolean {
    val cells = block?.content?.cells ?: return false
    val own = cells[cell]?.takeIf { it.text.isNotEmpty() }
    val from = own ?: cells[CellId(cell.row - 1, cell.column)]
    return from?.numeric == true
}
