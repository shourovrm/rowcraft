package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.engine.FilterValue

/** How the engine names the empty cells in a filter's list. */
private const val BLANKS = "(Blanks)"

/** The ticks of a filter's value list before they are applied. */
data class FilterChoices(
    val values: List<String>,
    val ticked: Set<String>,
    val search: String = ""
) {
    val matching: List<String> get() = values.filter { it.contains(search, ignoreCase = true) }

    fun toggle(value: String): FilterChoices =
        copy(ticked = if (value in ticked) ticked - value else ticked + value)

    /** Select all and none work on what the search leaves. */
    fun selectAll(on: Boolean): FilterChoices =
        copy(ticked = if (on) ticked + matching else ticked - matching.toSet())
}

fun filterChoices(values: List<FilterValue>) = FilterChoices(
    values.map { it.text },
    values.filter { it.shown }.map { it.text }.toSet()
)

fun valuesCommand(column: Int, choices: FilterChoices): Command {
    if (choices.ticked.containsAll(choices.values)) return clearFilterCommand(column)
    return command(
        "data.filterBy",
        "column" to columnName(column),
        "values" to choices.values.filter { it in choices.ticked && it != BLANKS },
        "blanks" to (BLANKS in choices.ticked)
    )
}

/** Shows the rows whose cells have this fill; null is no fill. */
fun fillFilterCommand(column: Int, color: Int?): Command = command(
    "data.filterBy",
    "column" to columnName(column),
    "fillColor" to (color?.let(::hexColor) ?: "none")
)

/** Shows the rows whose text has this colour; null is the automatic one. */
fun textFilterCommand(column: Int, color: Int?): Command = command(
    "data.filterBy",
    "column" to columnName(column),
    "fontColor" to (color?.let(::hexColor) ?: "automatic")
)

fun clearFilterCommand(column: Int): Command =
    command("data.filterBy", "column" to columnName(column), "clear" to true)

enum class ConditionOp(val op: String, val before: String = "", val after: String = "") {
    EQUALS("="),
    NOT_EQUALS("<>"),
    GREATER(">"),
    GREATER_OR_EQUAL(">="),
    LESS("<"),
    LESS_OR_EQUAL("<="),
    BEGINS("=", after = "*"),
    ENDS("=", before = "*"),
    CONTAINS("=", before = "*", after = "*"),
    NOT_CONTAINS("<>", before = "*", after = "*");

    fun operand(typed: String): String = before + typedValue(typed) + after
}

data class Condition(val op: ConditionOp = ConditionOp.EQUALS, val value: String = "")

/** [second] counts only when it has a value; [both] is "and" rather than "or". */
data class Conditions(
    val first: Condition = Condition(),
    val second: Condition = Condition(),
    val both: Boolean = true
)

fun conditionCommand(column: Int, conditions: Conditions): Command {
    val (first, second, both) = conditions
    val custom = buildMap {
        put("op", first.op.op)
        put("value", first.op.operand(first.value))
        if (second.value.isNotBlank()) {
            put("op2", second.op.op)
            put("value2", second.op.operand(second.value))
            put("and", both)
        }
    }
    return command("data.filterBy", "column" to columnName(column), "custom" to custom)
}
