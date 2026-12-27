package io.github.shourovrm.rowcraft.tools

/** A defined name. [scope] is `Workbook` or a sheet's name. */
data class NamedRange(val name: String, val refersTo: String, val scope: String) {
    /** What `edit.goTo` calls it. */
    val reference: String get() = if (scope == "Workbook") name else "$scope!$name"
}

/** The form for a name; [old] is null for a new one, and blank cells mean the selection. */
data class NameForm(val old: NamedRange?, val name: String, val refersTo: String)

fun defineNameCommand(form: NameForm): Command = command(
    "formulas.defineName",
    "name" to form.name.trim(),
    "refersTo" to form.refersTo.trim().ifEmpty { null },
    "scope" to form.old?.scope,
    "oldName" to form.old?.name,
    "oldScope" to form.old?.scope
)

fun deleteNameCommand(range: NamedRange): Command =
    command("formulas.deleteName", "name" to range.name, "scope" to range.scope)
