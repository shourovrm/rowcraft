package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.document.WorkbookController

private val viewingSheets = setOf(
    ToolSheet.AllSheets,
    ToolSheet.RowForm,
    ToolSheet.Comments,
    ToolSheet.NamedRanges,
    ToolSheet.Link,
    ToolSheet.PivotTable
)

/** Whether a sheet may be open in view mode; those listed here offer no change there. */
fun ToolSheet.opensInViewMode(): Boolean = this in viewingSheets || this is ToolSheet.FullChart

/** Shows [sheet] over the workbook. */
@Composable
fun ToolSheetHost(controller: WorkbookController, sheet: ToolSheet, hooks: ToolHooks) {
    val editing by controller.editing.collectAsStateWithLifecycle()
    if (!editing && !sheet.opensInViewMode()) {
        LaunchedEffect(sheet) { hooks.show(null) }
        return
    }
    val close = { hooks.show(null) }
    when (sheet) {
        ToolSheet.Format -> FormatSheet(controller, hooks)
        ToolSheet.Borders -> BordersSheet(controller, close)
        ToolSheet.NumberFormat -> NumberFormatSheet(controller, close)
        ToolSheet.PageSetup -> PageSetupSheet(controller, close)
        else -> DataSheet(controller, sheet, hooks)
    }
}

/** The sheets about the cells' data. */
@Composable
private fun DataSheet(controller: WorkbookController, sheet: ToolSheet, hooks: ToolHooks) {
    val close = { hooks.show(null) }
    when (sheet) {
        ToolSheet.ConditionalFormats -> CondFormatSheet(controller, close)
        ToolSheet.Validation -> ValidationSheet(controller, close)
        ToolSheet.Choices -> ChoicesSheet(controller, close)
        ToolSheet.Sort -> SortSheet(controller, close)
        is ToolSheet.Filter -> FilterSheet(controller, sheet, close)
        ToolSheet.Convert -> ConvertSheet(controller, hooks)
        ToolSheet.NamedRanges -> NamedRangesSheet(controller, close)
        else -> ObjectSheet(controller, sheet, hooks)
    }
}

/** The sheets about what the workbook holds besides values. */
@Composable
private fun ObjectSheet(controller: WorkbookController, sheet: ToolSheet, hooks: ToolHooks) {
    val close = { hooks.show(null) }
    when (sheet) {
        ToolSheet.Insert -> InsertSheet(controller, hooks)
        ToolSheet.Table -> TableSheet(controller, hooks)
        ToolSheet.RowForm -> RowFormSheet(controller, close)
        ToolSheet.PivotTable -> PivotSheet(controller, close)
        ToolSheet.Link -> LinkSheet(controller, close)
        ToolSheet.Comments -> CommentsSheet(controller, close)
        else -> ChartOrSheetList(controller, sheet, close)
    }
}

@Composable
private fun ChartOrSheetList(controller: WorkbookController, sheet: ToolSheet, close: () -> Unit) {
    when (sheet) {
        ToolSheet.NewChart -> NewChartSheet(controller, close)
        is ToolSheet.EditChart -> EditChartSheet(controller, sheet.id, close)
        is ToolSheet.FullChart -> FullChartSheet(controller, sheet.id, close)
        ToolSheet.AllSheets -> AllSheetsSheet(controller, close)
        else -> error("$sheet has no sheet of its own")
    }
}
