package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.name

private val orientations = listOf(
    "portrait" to R.string.tool_portrait,
    "landscape" to R.string.tool_landscape
)

private val papers = listOf("A4", "A5", "A3", "Letter", "Legal").map { it to it }

private val marginLabels = listOf(
    Margins.NORMAL to R.string.tool_margins_normal,
    Margins.WIDE_MARGINS to R.string.tool_margins_wide,
    Margins.NARROW_MARGINS to R.string.tool_margins_narrow
)

private val fitLabels = listOf(
    Fit.ACTUAL_SIZE to R.string.tool_fit_actual,
    Fit.ONE_PAGE to R.string.tool_fit_page,
    Fit.ONE_PAGE_WIDE to R.string.tool_fit_wide
)

private val gridlineChoices = listOf(true to R.string.tool_on, false to R.string.tool_off)

@Composable
fun PageSetupSheet(controller: WorkbookController, close: () -> Unit) {
    var draft by remember { mutableStateOf(PageDraft()) }
    val command = pageSetupCommand(draft)
    SheetFrame(R.string.tool_page_setup, close) {
        PaperSection(draft) { draft = it }
        PrintSection(controller, draft) { draft = it }
        ConfirmButton(
            R.string.tool_apply,
            command != null && headingRowsAreValid(draft.headingRows)
        ) {
            command?.let { controller.send(it) }
            close()
        }
    }
}

@Composable
private fun PaperSection(draft: PageDraft, change: (PageDraft) -> Unit) {
    SheetSection(R.string.tool_orientation)
    ChoiceChips(orientations, draft.orientation) { change(draft.copy(orientation = it)) }
    val keep = listOf(null to stringResource(R.string.tool_keep))
    val paper = Dropdown(R.string.tool_paper, keep + papers, draft.paper)
    DropdownRow(paper) { change(draft.copy(paper = it)) }
    SheetSection(R.string.tool_margins)
    ChoiceChips(marginLabels, draft.margins) { change(draft.copy(margins = it)) }
    SheetSection(R.string.tool_scale)
    ChoiceChips(fitLabels, draft.fit) { change(draft.copy(fit = it)) }
}

@Composable
private fun PrintSection(
    controller: WorkbookController,
    draft: PageDraft,
    change: (PageDraft) -> Unit
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val selected = state?.selection?.ranges?.lastOrNull()?.name()
    SheetSection(R.string.tool_print_area)
    SheetAction(R.string.tool_print_selection) { change(draft.copy(printArea = selected)) }
    SheetAction(R.string.tool_print_all) { change(draft.copy(printArea = "")) }
    draft.printArea?.let { area ->
        SheetField(R.string.tool_print_area, area) { change(draft.copy(printArea = it)) }
    }
    SheetField(R.string.tool_heading_rows, draft.headingRows) {
        change(draft.copy(headingRows = it))
    }
    SheetSection(R.string.tool_gridlines)
    ChoiceChips(gridlineChoices, draft.gridlines) { change(draft.copy(gridlines = it)) }
}
