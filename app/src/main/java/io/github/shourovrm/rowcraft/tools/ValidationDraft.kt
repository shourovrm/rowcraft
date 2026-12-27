package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.ValidationRule

enum class ValidationKind(val engineName: String) {
    ANY("any"),
    WHOLE("whole"),
    DECIMAL("decimal"),
    LIST("list"),
    DATE("date"),
    TIME("time"),
    TEXT_LENGTH("textLength"),
    CUSTOM("custom");

    val compares: Boolean get() = this != ANY && this != LIST && this != CUSTOM
}

enum class ValidationOp(val engineName: String) {
    BETWEEN("between"),
    NOT_BETWEEN("notBetween"),
    EQUAL("equal"),
    NOT_EQUAL("notEqual"),
    GREATER("greater"),
    LESS("less"),
    GREATER_OR_EQUAL("greaterOrEqual"),
    LESS_OR_EQUAL("lessOrEqual");

    val takesTwo: Boolean get() = this == BETWEEN || this == NOT_BETWEEN
}

/** A list's items are typed one to a line; a range of cells is typed as `=A1:A5`. */
data class ValidationDraft(
    val kind: ValidationKind = ValidationKind.ANY,
    val operator: ValidationOp = ValidationOp.BETWEEN,
    val first: String = "",
    val second: String = "",
    val ignoreBlank: Boolean = true,
    val dropdown: Boolean = true,
    val input: Message = Message(),
    val error: Message = Message(),
    val errorStyle: String = "stop"
)

data class Message(val title: String = "", val text: String = "")

fun ValidationDraft.isComplete(): Boolean = when {
    kind == ValidationKind.ANY -> true
    first.isBlank() -> false
    kind.compares && operator.takesTwo -> second.isNotBlank()
    else -> true
}

/** The engine takes a comma-separated list, or a reference or formula as it is. */
private fun listSource(typed: String): String =
    if (typed.startsWith("=")) {
        typed
    } else {
        typed.lines().map(String::trim).filter(String::isNotEmpty).joinToString(",")
    }

private fun ValidationDraft.firstFormula(): String = when (kind) {
    ValidationKind.LIST -> listSource(first)
    ValidationKind.CUSTOM -> first
    else -> typedValue(first)
}

fun validationCommand(draft: ValidationDraft): Command = command(
    "data.validation",
    "type" to draft.kind.engineName,
    "operator" to draft.operator.engineName,
    "formula1" to draft.firstFormula(),
    "formula2" to typedValue(draft.second).takeIf { draft.operator.takesTwo },
    "ignoreBlank" to draft.ignoreBlank,
    "dropdown" to draft.dropdown,
    "inputTitle" to draft.input.title,
    "inputMessage" to draft.input.text,
    "errorStyle" to draft.errorStyle,
    "errorTitle" to draft.error.title,
    "errorMessage" to draft.error.text
)

val clearValidationCommand = command("data.validation", "clear" to true)

private fun draftText(kind: ValidationKind, formula: String): String {
    val typedItems = kind == ValidationKind.LIST && !formula.startsWith("=")
    return if (typedItems) formula.replace(',', '\n') else formula
}

fun validationDraft(rule: ValidationRule?): ValidationDraft {
    if (rule == null) return ValidationDraft()
    val kind = ValidationKind.entries.firstOrNull { it.engineName == rule.kind }
        ?: ValidationKind.ANY
    return ValidationDraft(
        kind = kind,
        operator = ValidationOp.entries.firstOrNull { it.engineName == rule.operator }
            ?: ValidationOp.BETWEEN,
        first = draftText(kind, rule.formula1),
        second = rule.formula2,
        ignoreBlank = rule.ignoreBlank,
        dropdown = rule.dropdown,
        input = Message(rule.inputTitle, rule.inputMessage),
        error = Message(rule.errorTitle, rule.errorMessage),
        errorStyle = rule.errorStyle
    )
}
