package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.Across
import io.github.shourovrm.rowcraft.engine.CellAt
import io.github.shourovrm.rowcraft.engine.CellFormat
import io.github.shourovrm.rowcraft.engine.CellKind
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.ChartInfo
import io.github.shourovrm.rowcraft.engine.ChartPrim
import io.github.shourovrm.rowcraft.engine.ColorChoices
import io.github.shourovrm.rowcraft.engine.ColumnText
import io.github.shourovrm.rowcraft.engine.CommandCall
import io.github.shourovrm.rowcraft.engine.CommentItem
import io.github.shourovrm.rowcraft.engine.CommentView
import io.github.shourovrm.rowcraft.engine.Converted
import io.github.shourovrm.rowcraft.engine.Down
import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.engine.EntryAlert
import io.github.shourovrm.rowcraft.engine.FilterColors
import io.github.shourovrm.rowcraft.engine.FilterValue
import io.github.shourovrm.rowcraft.engine.FitText
import io.github.shourovrm.rowcraft.engine.FormulaTrial
import io.github.shourovrm.rowcraft.engine.PivotInfo
import io.github.shourovrm.rowcraft.engine.PrintChoice
import io.github.shourovrm.rowcraft.engine.PrintPage
import io.github.shourovrm.rowcraft.engine.RuleItem
import io.github.shourovrm.rowcraft.engine.SelectionStats
import io.github.shourovrm.rowcraft.engine.SelectionView
import io.github.shourovrm.rowcraft.engine.SheetObject
import io.github.shourovrm.rowcraft.engine.SheetOutline
import io.github.shourovrm.rowcraft.engine.SheetTab
import io.github.shourovrm.rowcraft.engine.SheetView
import io.github.shourovrm.rowcraft.engine.TableCards
import io.github.shourovrm.rowcraft.engine.TableInfo
import io.github.shourovrm.rowcraft.engine.TextChange
import io.github.shourovrm.rowcraft.engine.ValidationRule
import io.github.shourovrm.rowcraft.engine.ValidationView
import io.github.shourovrm.rowcraft.engine.Viewport
import io.github.shourovrm.rowcraft.engine.WorkbookInfo
import io.github.shourovrm.rowcraft.engine.WorkbookSession
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

/** A workbook in memory, in place of the engine. Tests override what they need beyond this. */
open class FakeSession : WorkbookSessionInterface {
    /** What was typed, by sheet, row and column. */
    val cells = mutableMapOf<Triple<UInt, UInt, UInt>, String>()
    val commands = mutableListOf<Pair<String, String>>()
    val opened = mutableListOf<Pair<String, String?>>()

    /** The password of every file handed out, null for one without. */
    val exportPasswords = mutableListOf<String?>()
    var outlines = emptyList<SheetOutline>()

    /** What `execute` returns, by command id. */
    val results = mutableMapOf<String, String>()
    var sheets = listOf("Sheet1", "Sheet2")
    var activeSheet = 0u
    var row = 0u
    var column = 0u
    var revision = 0uL
    var savedRevision = 0uL

    /** Thrown by the next changes while set. */
    var failure: EngineException? = null

    /** What data validation says to every entry. */
    var alert: EntryAlert? = null

    override fun comment(): CommentView? = notFaked()

    override fun comments(): List<CommentItem> = notFaked()

    override fun link(): String? = notFaked()

    override fun setAuthor(name: String): Unit = notFaked()

    override fun filterColumn(row: UInt, col: UInt): List<FilterValue> = notFaked()

    override fun cellFormat(): CellFormat = CellFormat(
        font = "Calibri",
        size = 11f,
        bold = false,
        italic = false,
        underline = false,
        strike = false,
        across = Across.GENERAL,
        down = Down.BOTTOM,
        wrap = false,
        merged = false,
        rotation = 0,
        indent = 0u,
        numberKind = "General",
        numberCode = "General",
        rowHeight = 15f,
        colWidth = 8.43f
    )

    override fun colorChoices(): ColorChoices = notFaked()

    override fun fitTexts(firstCol: UInt, lastCol: UInt): List<FitText> = notFaked()

    override fun formatPreview(code: String): String = notFaked()

    override fun themeFonts(): List<String> = notFaked()

    override fun cellPicture(row: UInt, col: UInt): ByteArray? = notFaked()

    override fun viewport(
        firstRow: UInt,
        firstCol: UInt,
        lastRow: UInt,
        lastCol: UInt,
        digitWidth: Float
    ): Viewport = notFaked()

    override fun chartInfo(id: UInt): ChartInfo? = notFaked()

    override fun chartPrims(index: UInt, width: Float, height: Float): List<ChartPrim> = notFaked()

    override fun imageBytes(index: UInt): ByteArray? = notFaked()

    override fun objects(): List<SheetObject> = notFaked()

    override fun pivotInfo(): PivotInfo? = notFaked()

    override fun condFormats(): List<RuleItem> = notFaked()

    override fun commit(input: String, then: String): SelectionView {
        failure?.let { throw it }
        cells[Triple(activeSheet, row, column)] = input
        revision++
        if (then == "down") row++
        if (then == "right") column++
        return selection()
    }

    override fun select(row: UInt, col: UInt, extend: Boolean): SelectionView {
        this.row = row
        column = col
        return selection()
    }

    override fun selectRange(range: CellRange): SelectionView = notFaked()

    override fun selection(): SelectionView = SelectionView(
        activeRow = row,
        activeCol = column,
        ranges = listOf(CellRange(row, column, row, column)),
        nameBox = cellName(row.toInt(), column.toInt()),
        formula = cells[Triple(activeSheet, row, column)].orEmpty(),
        editable = true
    )

    override fun selectionStats(): SelectionStats? = notFaked()

    override fun disabledReason(id: String): String? = notFaked()

    override fun execute(id: String, params: String): String {
        failure?.let { throw it }
        commands += id to params
        revision++
        return results[id] ?: "null"
    }

    override fun executeTogether(commands: List<CommandCall>) {
        for (command in commands) execute(command.id, command.params)
    }

    override fun cellAt(x: Double, y: Double): CellAt = notFaked()

    override fun colLeft(col: UInt): Double = notFaked()

    override fun rowTop(row: UInt): Double = notFaked()

    override fun sheetView(): SheetView = SheetView(
        defaultColWidth = 64f,
        defaultRowHeight = 20f,
        frozenRows = 0u,
        frozenCols = 0u,
        usedRows = 0u,
        usedCols = 0u,
        maxRows = 1_048_576u,
        maxCols = 16_384u,
        gridlines = true,
        headings = true,
        rightToLeft = false,
        zoom = 100u,
        filteredRows = null,
        autofilter = false,
        showFormulas = false,
        rowLevels = 0u,
        colLevels = 0u,
        rowGroups = emptyList(),
        colGroups = emptyList()
    )

    override fun tableCards(): TableCards? = notFaked()

    override fun tableInfo(): TableInfo? = notFaked()

    override fun checkEntry(input: String): EntryAlert? = alert

    override fun validation(): ValidationView? = notFaked()

    override fun validationRule(): ValidationRule? = notFaked()

    override fun activateSheet(index: UInt) {
        activeSheet = index
    }

    override fun cellText(sheet: UInt, row: UInt, column: UInt): String = notFaked()

    override fun frozen(): WorkbookSession = notFaked()

    override fun frozenSheet(sheet: UInt): WorkbookSession = notFaked()

    override fun convertCells(kind: CellKind): Converted = notFaked()

    override fun filterColors(row: UInt, col: UInt): FilterColors = notFaked()

    override fun printPages(fileName: String, choice: PrintChoice): List<PrintPage> = emptyList()

    override fun exportBytes(name: String, password: String?): ByteArray {
        exportPasswords += password
        return "$name $revision".toByteArray()
    }

    override fun outline(): List<SheetOutline> = outlines

    override fun tryFormula(formula: String, row: UInt, col: UInt, format: String): FormulaTrial =
        notFaked()

    override fun columnTexts(col: UInt, headingRow: UInt?): List<ColumnText> = notFaked()

    override fun replaceColumnTexts(col: UInt, headingRow: UInt?, changes: List<TextChange>): UInt =
        notFaked()

    override fun info(): WorkbookInfo = WorkbookInfo(
        documentId = 1uL,
        revision = revision,
        title = "Book1",
        path = null,
        dirty = revision != savedRevision,
        canUndo = false,
        canRedo = false,
        undoLabel = null,
        redoLabel = null,
        sheets = sheets.map { SheetTab(it, false, false, false, null) },
        activeSheet = activeSheet,
        structureLocked = false,
        structurePassword = false,
        calcMode = "automatic"
    )

    override fun newWorkbook() {
        cells.clear()
        savedRevision = ++revision
    }

    override fun open(path: String, password: String?) {
        failure?.let { throw it }
        opened += path to password
        savedRevision = ++revision
    }

    override fun saveBytes(name: String, password: String?): ByteArray {
        savedRevision = revision
        return exportBytes(name, password)
    }

    private fun notFaked(): Nothing = error("not faked")
}
