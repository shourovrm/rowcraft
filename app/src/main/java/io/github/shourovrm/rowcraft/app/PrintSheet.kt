package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.PrintChoice
import io.github.shourovrm.rowcraft.engine.PrintFit
import io.github.shourovrm.rowcraft.engine.PrintWhat
import io.github.shourovrm.rowcraft.tools.ChoiceChips
import io.github.shourovrm.rowcraft.tools.ConfirmButton
import io.github.shourovrm.rowcraft.tools.Dropdown
import io.github.shourovrm.rowcraft.tools.DropdownRow
import io.github.shourovrm.rowcraft.tools.SheetFrame
import io.github.shourovrm.rowcraft.tools.SheetSection

/** Where the pages go. */
enum class PagesFor(val title: Int, val confirm: Int) {
    PRINTER(R.string.app_print, R.string.app_print),
    PDF_FILE(R.string.app_export_pdf, R.string.app_make_pdf)
}

enum class PrintPart { PRINT_AREA, SELECTION, SHEET, WORKBOOK }

private val parts = listOf(
    PrintPart.PRINT_AREA to R.string.app_print_area,
    PrintPart.SELECTION to R.string.app_print_selection,
    PrintPart.SHEET to R.string.app_print_sheet,
    PrintPart.WORKBOOK to R.string.app_print_workbook
)

// Null stands for what the page setup says.
private val fits = listOf(
    null to R.string.app_as_page_setup,
    PrintFit.ACTUAL_SIZE to R.string.tool_fit_actual,
    PrintFit.PAGE_WIDE to R.string.tool_fit_wide,
    PrintFit.ONE_PAGE to R.string.tool_fit_page
)

private val orientations = listOf(
    null to R.string.app_as_page_setup,
    false to R.string.tool_portrait,
    true to R.string.tool_landscape
)

private val switches = listOf(
    null to R.string.app_as_page_setup,
    true to R.string.tool_on,
    false to R.string.tool_off
)

private val asPageSetup = PrintChoice(
    what = PrintWhat.PrintArea,
    fit = null,
    landscape = null,
    paper = null,
    gridlines = null,
    headings = null
)

fun printWhat(part: PrintPart, selection: List<CellRange>): PrintWhat = when (part) {
    PrintPart.PRINT_AREA -> PrintWhat.PrintArea
    PrintPart.SELECTION -> PrintWhat.Cells(selection)
    PrintPart.SHEET -> PrintWhat.Sheet
    PrintPart.WORKBOOK -> PrintWhat.Workbook
}

/** What to print and how, for this time only: the sheet's page setup stays as it is. */
@Composable
fun PrintSheet(editor: Editor, target: PagesFor) {
    var part by remember { mutableStateOf(PrintPart.PRINT_AREA) }
    var choice by remember { mutableStateOf(asPageSetup) }
    val context = LocalContext.current
    val close = { editor.panels.printing = null }
    SheetFrame(target.title, close) {
        SheetSection(R.string.app_print_what)
        ChoiceChips(parts, part) { part = it }
        SheetSection(R.string.app_print_how)
        PageChoices(choice) { choice = it }
        ConfirmButton(target.confirm) {
            val selection = editor.controller.state.value?.selection?.ranges.orEmpty()
            val chosen = choice.copy(what = printWhat(part, selection))
            when (target) {
                PagesFor.PRINTER -> editor.viewModel.exporting.print(context, chosen)
                PagesFor.PDF_FILE -> editor.viewModel.exporting.sharePdf(context, chosen)
            }
            close()
        }
    }
}

@Composable
private fun PageChoices(choice: PrintChoice, change: (PrintChoice) -> Unit) {
    DropdownRow(Dropdown(R.string.tool_scale, named(fits), choice.fit)) {
        change(choice.copy(fit = it))
    }
    DropdownRow(Dropdown(R.string.tool_orientation, named(orientations), choice.landscape)) {
        change(choice.copy(landscape = it))
    }
    DropdownRow(Dropdown(R.string.tool_gridlines, named(switches), choice.gridlines)) {
        change(choice.copy(gridlines = it))
    }
    DropdownRow(Dropdown(R.string.app_print_headings, named(switches), choice.headings)) {
        change(choice.copy(headings = it))
    }
}

@Composable
private fun <T> named(choices: List<Pair<T, Int>>): List<Pair<T, String>> =
    choices.map { (value, label) -> value to stringResource(label) }
