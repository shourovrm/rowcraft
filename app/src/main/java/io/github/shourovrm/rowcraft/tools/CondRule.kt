package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.parseDecimal
import io.github.shourovrm.rowcraft.engine.RuleItem

/** What a rule's editor asks for besides its colours. */
enum class CondInput { NONE, ONE, TWO }

/** `type` and `operator` are the engine's words; `key` is the parameter the first value goes in. */
enum class CondKind(
    val type: String,
    val input: CondInput = CondInput.ONE,
    val operator: String? = null,
    val key: String = "value"
) {
    GREATER("cellIs", operator = "greater"),
    LESS("cellIs", operator = "less"),
    EQUAL("cellIs", operator = "equal"),
    NOT_EQUAL("cellIs", operator = "notEqual"),
    GREATER_OR_EQUAL("cellIs", operator = "greaterOrEqual"),
    LESS_OR_EQUAL("cellIs", operator = "lessOrEqual"),
    BETWEEN("cellIs", CondInput.TWO, "between"),
    NOT_BETWEEN("cellIs", CondInput.TWO, "notBetween"),
    CONTAINS("containsText", key = "text"),
    NOT_CONTAINS("notContainsText", key = "text"),
    BEGINS("beginsWith", key = "text"),
    ENDS("endsWith", key = "text"),
    FORMULA("expression", key = "formula"),
    DUPLICATE("duplicate", CondInput.NONE),
    UNIQUE("unique", CondInput.NONE),
    BLANKS("blanks", CondInput.NONE),
    NOT_BLANKS("noBlanks", CondInput.NONE),
    TOP("top10", key = "rank"),
    BOTTOM("top10", key = "rank"),
    TOP_PERCENT("top10", key = "rank"),
    BOTTOM_PERCENT("top10", key = "rank"),
    ABOVE_AVERAGE("aboveAverage", CondInput.NONE),
    BELOW_AVERAGE("aboveAverage", CondInput.NONE),
    COLOR_SCALE("colorScale", CondInput.NONE),
    DATA_BAR("dataBar", CondInput.NONE);

    /** A colour scale and a data bar have colours of their own instead of a cell style. */
    val usesStyle: Boolean get() = this != COLOR_SCALE && this != DATA_BAR
}

private const val LIGHT_RED = 0xFFFFC7CE.toInt()
private const val GREEN = 0xFF63BE7B.toInt()
private const val YELLOW = 0xFFFFEB84.toInt()
private const val RED = 0xFFF8696B.toInt()
private const val BLUE = 0xFF638EC6.toInt()
private const val DEFAULT_RANK = 10

/** Lowest value first. */
val colorScales = listOf(
    listOf(RED, YELLOW, GREEN),
    listOf(GREEN, YELLOW, RED),
    listOf(-1, GREEN),
    listOf(-1, RED)
)

data class CondDraft(
    val kind: CondKind = CondKind.GREATER,
    val value: String = "",
    val value2: String = "",
    val fill: Int? = LIGHT_RED,
    val textColor: Int? = null,
    val scale: List<Int> = colorScales.first(),
    val bar: Int = BLUE,
    /** What the rule's style has besides the two colours above, and those until they change. */
    val style: Map<String, Any?> = emptyMap()
) {
    private val font: Map<*, *> get() = style["font"] as? Map<*, *> ?: emptyMap<String, Any?>()
    val bold: Boolean get() = font["bold"] == true
    val italic: Boolean get() = font["italic"] == true

    val complete: Boolean
        get() = when (kind.input) {
            CondInput.NONE -> true
            CondInput.ONE -> value.isNotBlank()
            CondInput.TWO -> value.isNotBlank() && value2.isNotBlank()
        }

    fun withFill(color: Int?): CondDraft = copy(fill = color, style = style - "fill")

    fun withTextColor(color: Int?): CondDraft =
        copy(textColor = color, style = style + ("font" to font - "color"))

    fun withBold(on: Boolean): CondDraft = withFont("bold", on)

    fun withItalic(on: Boolean): CondDraft = withFont("italic", on)

    private fun withFont(part: String, on: Boolean): CondDraft =
        copy(style = style + ("font" to font + (part to on)))

    fun wholeStyle(): Map<String, Any?> {
        val fillPart = fill?.let { mapOf("fill" to hexColor(it)) }.orEmpty()
        val colorPart = textColor?.let { mapOf("color" to hexColor(it)) }.orEmpty()
        val wholeFont = colorPart + font
        val fontPart = if (wholeFont.isEmpty()) emptyMap() else mapOf("font" to wholeFont)
        return fillPart + style + fontPart
    }
}

private fun MutableMap<String, Any?>.putValues(draft: CondDraft) {
    when (draft.kind.input) {
        CondInput.NONE -> Unit
        CondInput.ONE -> put(draft.kind.key, firstValue(draft))
        CondInput.TWO -> {
            put("value", typedValue(draft.value))
            put("value2", typedValue(draft.value2))
        }
    }
}

private fun firstValue(draft: CondDraft): Any = when (draft.kind.key) {
    "rank" -> parseDecimal(draft.value)?.toInt() ?: DEFAULT_RANK
    "value" -> typedValue(draft.value)
    else -> draft.value
}

private fun MutableMap<String, Any?>.putExtras(draft: CondDraft) {
    when (draft.kind) {
        CondKind.BOTTOM, CondKind.BOTTOM_PERCENT -> put("bottom", true)
        CondKind.BELOW_AVERAGE -> put("below", true)
        CondKind.COLOR_SCALE -> put("colors", draft.scale.map(::hexColor))
        CondKind.DATA_BAR -> put("color", hexColor(draft.bar))
        else -> Unit
    }
    if (draft.kind == CondKind.TOP_PERCENT || draft.kind == CondKind.BOTTOM_PERCENT) {
        put("percent", true)
    }
}

fun ruleParams(draft: CondDraft): Map<String, Any?> = buildMap {
    put("type", draft.kind.type)
    draft.kind.operator?.let { put("operator", it) }
    putValues(draft)
    putExtras(draft)
    if (draft.kind.usesStyle) put("style", draft.wholeStyle())
}

/** Adds a rule to the selection, or replaces the one at [index]. */
fun ruleCommand(draft: CondDraft, index: Int?): Command = if (index == null) {
    command("home.conditionalFormat", "rule" to ruleParams(draft))
} else {
    command("home.manageRules", "edit" to index, "rule" to ruleParams(draft))
}

fun deleteRuleCommand(index: Int): Command = command("home.manageRules", "delete" to index)

/** How the rules' words begin, longest first where one begins another. */
private val ruleWords = listOf(
    "Cell Value between " to CondKind.BETWEEN,
    "Cell Value not between " to CondKind.NOT_BETWEEN,
    "Cell Value contains " to CondKind.CONTAINS,
    "Cell Value does not contain " to CondKind.NOT_CONTAINS,
    "Cell Value begins with " to CondKind.BEGINS,
    "Cell Value ends with " to CondKind.ENDS,
    "Cell Value >= " to CondKind.GREATER_OR_EQUAL,
    "Cell Value <= " to CondKind.LESS_OR_EQUAL,
    "Cell Value <> " to CondKind.NOT_EQUAL,
    "Cell Value > " to CondKind.GREATER,
    "Cell Value < " to CondKind.LESS,
    "Cell Value = " to CondKind.EQUAL,
    "Formula: " to CondKind.FORMULA,
    "Duplicate Values" to CondKind.DUPLICATE,
    "Unique Values" to CondKind.UNIQUE,
    "No Blanks" to CondKind.NOT_BLANKS,
    "Blanks" to CondKind.BLANKS,
    "Above Average" to CondKind.ABOVE_AVERAGE,
    "Below Average" to CondKind.BELOW_AVERAGE,
    "Graded Color Scale" to CondKind.COLOR_SCALE,
    "Data Bar" to CondKind.DATA_BAR
)

private val ranked = Regex("""(Top|Bottom) (\d+)(%?)""")

private fun unquoted(value: String): String = value.removeSurrounding("\"")

private fun rankedDraft(match: MatchResult): CondDraft {
    val (side, rank, percent) = match.destructured
    val top = side == "Top"
    val kind = when {
        percent.isEmpty() -> if (top) CondKind.TOP else CondKind.BOTTOM
        else -> if (top) CondKind.TOP_PERCENT else CondKind.BOTTOM_PERCENT
    }
    return CondDraft(kind, value = rank)
}

private fun wordedDraft(rule: String): CondDraft? {
    val (words, kind) = ruleWords.firstOrNull { rule.startsWith(it.first) } ?: return null
    val rest = rule.removePrefix(words)
    val two = kind.input == CondInput.TWO
    return CondDraft(
        kind,
        value = unquoted(if (two) rest.substringBefore(" and ") else rest),
        value2 = if (two) unquoted(rest.substringAfter(" and ")) else ""
    )
}

/** The editor's start for a rule of the sheet; null for one it cannot write back. */
fun draftOf(item: RuleItem): CondDraft? {
    val draft = ranked.matchEntire(item.rule)?.let(::rankedDraft) ?: wordedDraft(item.rule)
    return draft?.copy(
        fill = item.fill,
        textColor = item.text,
        scale = item.colors.ifEmpty { colorScales.first() },
        bar = item.colors.firstOrNull() ?: BLUE
    )
}
