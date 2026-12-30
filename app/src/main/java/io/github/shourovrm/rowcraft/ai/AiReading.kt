package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.document.columnName
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.ColumnKind
import io.github.shourovrm.rowcraft.engine.ColumnOutline
import io.github.shourovrm.rowcraft.engine.ColumnText
import io.github.shourovrm.rowcraft.engine.SheetOutline
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

private const val MOST_TEXTS = 200
private const val LONGEST_TEXT = 200
private const val MOST_RANGES = 10

/** What the panel read of the workbook when it opened. */
internal data class AiReading(
    val cell: AiCell,
    val sheetNames: List<String>,
    val outlines: List<SheetOutline>,
    /** The different texts of the cell's column. */
    val texts: List<ColumnText>,
    val revision: ULong
) {
    private val activeSheet = outlines.firstOrNull { it.active }

    val headingRow: UInt? = activeSheet?.headingRow

    /** The cell's column; a column without data is not in the outline. */
    val column: ColumnOutline = activeSheet?.columns?.firstOrNull { it.col == cell.col }
        ?: ColumnOutline(cell.col, columnName(cell.col.toInt()), "", ColumnKind.EMPTY, emptyList())

    /** The texts that Tidy sends. One with a line break would break the numbered list. */
    val tidyTexts: List<ColumnText> = texts
        .filter { it.text.length <= LONGEST_TEXT && '\n' !in it.text && '\r' !in it.text }
        .take(MOST_TEXTS)

    fun tidyColumn(privacy: AiPrivacy) = AiTidyColumn(
        texts = tidyTexts.size,
        leftOut = texts.size - tidyTexts.size,
        private = column.key in privacy.privateColumns(cell.sheetName)
    )

    fun columns(privacy: AiPrivacy): List<AiColumn> = outlines.flatMap { sheet ->
        val private = privacy.privateColumns(sheet.name)
        sheet.columns
            .filter { it.isListed }
            .map {
                val label = "${sheet.name}: ${it.name} ${it.heading}".trim()
                AiColumn(sheet.name, it.key, label, it.key in private)
            }
    }

    /** The headings that must not be sent wherever they turn up, in a formula for example. */
    fun privateHeadings(privacy: AiPrivacy): Set<String> = sheetNames.flatMap { name ->
        // A column without a heading is remembered by its letters, which are no secret.
        val letters = outlines.firstOrNull { it.name == name }?.columns.orEmpty()
            .filter { it.heading.isEmpty() }
            .map { it.name }
        privacy.privateColumns(name) - letters.toSet()
    }.toSet()
}

internal fun WorkbookSessionInterface.readForAi(): AiReading {
    val info = info()
    val selection = selection()
    val outlines = outline()
    val names = info.sheets.map { it.name }
    val cell = AiCell(
        sheet = info.activeSheet,
        sheetName = names[info.activeSheet.toInt()],
        row = selection.activeRow,
        col = selection.activeCol,
        formula = selection.formula,
        selected = selection.ranges.takeLast(MOST_RANGES).joinToString { it.name() }
    )
    val headingRow = outlines.firstOrNull { it.active }?.headingRow
    val texts = columnTexts(cell.col, headingRow)
    return AiReading(cell, names, outlines, texts, info.revision)
}
