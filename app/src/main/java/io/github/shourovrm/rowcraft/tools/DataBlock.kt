package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.SelectionView
import io.github.shourovrm.rowcraft.engine.TableInfo
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

fun CellRange.isSingleCell(): Boolean = firstRow == lastRow && firstCol == lastCol

private fun TableInfo.withoutTotals(): CellRange =
    if (totalsRow) range.copy(lastRow = range.lastRow - 1u) else range

/**
 * The cells a data tool works on: the selected block, else the table or the block of data around
 * the active cell. The selection ends as it began.
 */
fun WorkbookSessionInterface.dataBlock(): CellRange {
    val before = selection()
    val chosen = before.ranges.lastOrNull()?.takeUnless { it.isSingleCell() }
    return chosen ?: tableInfo()?.withoutTotals() ?: regionAround(before)
}

private fun WorkbookSessionInterface.regionAround(before: SelectionView): CellRange {
    execute("selection.currentRegion", "{}")
    val region = selection().ranges.first()
    select(before.activeRow, before.activeCol, false)
    return region
}

/** Takes the sheet's filter off, or puts one over the whole block of data. */
fun WorkbookSessionInterface.toggleFilter() {
    if (sheetView().autofilter || tableInfo() != null) {
        execute("data.filter", "{}")
        return
    }
    val block = dataBlock()
    // An empty cell away from the data is a block of its own: filter all the data instead.
    val range = if (block.isSingleCell()) usedRange() else block.name()
    execute("data.filter", jsonObject("range" to range))
}

private fun WorkbookSessionInterface.usedRange(): String? {
    val info = info()
    val sheet = info.sheets[info.activeSheet.toInt()].name
    return parseUsedRange(execute("document.inspect", "{}"), sheet)
}
