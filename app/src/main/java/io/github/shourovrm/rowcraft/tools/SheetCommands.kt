package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.SheetTab

/** A formula stays open while another sheet is shown; anything else goes into its cell first. */
fun commitsEntry(entry: CellEntry?): Boolean = entry != null && !entry.isFormula

fun WorkbookController.switchSheet(index: Int) {
    if (commitsEntry(entries.open.value)) entries.commit()
    edit { activateSheet(index.toUInt()) }
}

/** A change to the sheets themselves finishes the open entry, formula or not. */
fun WorkbookController.changeSheets(command: Command) {
    entries.commit()
    send(command)
}

val newSheetCommand = Command("home.insertSheet")

fun renameSheetCommand(sheet: String, name: String): Command =
    command("sheet.rename", "sheet" to sheet, "name" to name.trim())

fun deleteSheetCommand(sheet: String): Command = command("home.deleteSheet", "sheet" to sheet)

fun hideSheetCommand(sheet: String): Command = command("sheet.hide", "sheet" to sheet)

fun unhideSheetCommand(sheet: String): Command = command("sheet.unhide", "sheet" to sheet)

/** The copy goes right after its original. */
fun duplicateSheetCommand(sheet: String, index: Int): Command =
    command("sheet.move", "sheet" to sheet, "to" to index + 1, "copy" to true)

/** Past the next visible sheet on that side; null at the end. */
fun moveSheetCommand(sheets: List<SheetTab>, index: Int, right: Boolean): Command? {
    val side = if (right) index + 1..sheets.lastIndex else index - 1 downTo 0
    val to = side.firstOrNull { !sheets[it].hidden } ?: return null
    return command("sheet.move", "sheet" to sheets[index].name, "to" to to)
}

/** [color] is `#RRGGBB`; null takes the colour off. */
fun tabColorCommand(sheet: String, color: String?): Command =
    command("sheet.tabColor", "sheet" to sheet, "color" to (color ?: "none"))
