package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.engine.CommandCall
import io.github.shourovrm.rowcraft.engine.TextChange
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

/**
 * Puts the answer into the workbook as one undo step, unless the workbook or the sheet shown is no
 * longer the one asked about.
 */
internal fun WorkbookSessionInterface.putAnswer(
    cell: AiCell,
    answered: AiPhase.Answered,
    chosen: Set<Int>
) {
    val info = info()
    if (info.revision != answered.sentAt || info.activeSheet != cell.sheet) return
    when (val result = answered.result) {
        is AiResult.Formula -> insert(cell, result)
        is AiResult.Tidy -> {
            val changes = result.changes.filterIndexed { index, _ -> index in chosen }
                .map { TextChange(it.from, it.to) }
            if (changes.isNotEmpty()) replaceColumnTexts(cell.col, result.headingRow, changes)
        }
        is AiResult.Note -> Unit
    }
}

private fun WorkbookSessionInterface.insert(cell: AiCell, result: AiResult.Formula) {
    val set = jsonObject("cell" to cell.name, "input" to result.formula)
    val calls = mutableListOf(CommandCall("cell.set", set))
    if (result.format != null) {
        val format = jsonObject("range" to cell.name, "code" to result.format)
        calls += CommandCall("home.numberFormat", format)
    }
    executeTogether(calls)
}
