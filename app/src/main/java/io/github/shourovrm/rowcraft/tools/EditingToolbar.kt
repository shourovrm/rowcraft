package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.Across
import io.github.shourovrm.rowcraft.engine.CellFormat
import io.github.shourovrm.rowcraft.engine.Down

/** The row of buttons under the grid in edit mode. Ask AI stays in place while the rest scrolls. */
@Composable
fun EditingToolbar(controller: WorkbookController, askAi: () -> Unit, show: (ToolSheet) -> Unit) {
    val state by controller.state.collectAsStateWithLifecycle()
    val format = state?.format ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AskAiButton(askAi)
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                StyleButtons(controller, format)
                ColorButtons(controller)
                AlignmentButtons(controller, format)
                NumberButtons(controller, show)
                SheetButtons(show)
            }
        }
    }
}

@Composable
private fun AskAiButton(onClick: () -> Unit) {
    FilledTonalIconButton(onClick, Modifier.padding(horizontal = 4.dp).size(36.dp)) {
        Icon(
            painterResource(R.drawable.ic_tool_ask_ai),
            stringResource(R.string.askai_title),
            Modifier.size(18.dp)
        )
    }
}

/** The buttons that open a sheet with more. */
@Composable
private fun SheetButtons(show: (ToolSheet) -> Unit) {
    ToolButton(ToolbarButton(R.drawable.ic_tool_borders, R.string.tool_borders)) {
        show(ToolSheet.Borders)
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_more, R.string.tool_format)) {
        show(ToolSheet.Format)
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_add, R.string.tool_insert)) {
        show(ToolSheet.Insert)
    }
}

@Composable
fun StyleButtons(controller: WorkbookController, format: CellFormat) {
    val buttons = listOf(
        "home.bold" to ToolbarButton(R.drawable.ic_tool_bold, R.string.tool_bold, format.bold),
        "home.italic" to
            ToolbarButton(R.drawable.ic_tool_italic, R.string.tool_italic, format.italic),
        "home.underline" to
            ToolbarButton(R.drawable.ic_tool_underline, R.string.tool_underline, format.underline),
        "home.strikethrough" to
            ToolbarButton(R.drawable.ic_tool_strikethrough, R.string.tool_strike, format.strike)
    )
    for ((id, button) in buttons) {
        ToolButton(button) { controller.send(Command(id)) }
    }
}

@Composable
private fun ColorButtons(controller: WorkbookController) {
    var picking by remember { mutableStateOf<ColorTarget?>(null) }
    ToolButton(ToolbarButton(R.drawable.ic_tool_text_color, R.string.tool_text_color)) {
        picking = ColorTarget.TEXT
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_fill_color, R.string.tool_fill_color)) {
        picking = ColorTarget.FILL
    }
    val target = picking ?: return
    val title =
        if (target == ColorTarget.TEXT) R.string.tool_text_color else R.string.tool_fill_color
    SheetFrame(title, { picking = null }) {
        ColorSection(controller, target) { picking = null }
    }
}

@Composable
fun ColorSection(controller: WorkbookController, target: ColorTarget, chosen: () -> Unit = {}) {
    val none = if (target == ColorTarget.TEXT) R.string.tool_automatic else R.string.tool_no_fill
    ColorGrid(controller, none) { swatch ->
        controller.send(colorCommand(target, swatch?.color))
        chosen()
    }
}

@Composable
fun AlignmentButtons(controller: WorkbookController, format: CellFormat) {
    val buttons = listOf(
        "home.alignLeft" to ToolbarButton(
            R.drawable.ic_tool_align_left,
            R.string.tool_align_left,
            format.across == Across.LEFT
        ),
        "home.alignCenter" to ToolbarButton(
            R.drawable.ic_tool_align_center,
            R.string.tool_align_center,
            format.across == Across.CENTER
        ),
        "home.alignRight" to ToolbarButton(
            R.drawable.ic_tool_align_right,
            R.string.tool_align_right,
            format.across == Across.RIGHT
        )
    ) + verticalButtons(format)
    for ((id, button) in buttons) {
        ToolButton(button) { controller.send(Command(id)) }
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_wrap, R.string.tool_wrap, format.wrap)) {
        controller.send(Command("home.wrapText"))
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_merge, R.string.tool_merge, format.merged)) {
        controller.send(mergeCommand(format))
    }
}

private fun verticalButtons(format: CellFormat) = listOf(
    "home.alignTop" to ToolbarButton(
        R.drawable.ic_tool_align_top,
        R.string.tool_align_top,
        format.down == Down.TOP
    ),
    "home.alignMiddle" to ToolbarButton(
        R.drawable.ic_tool_align_middle,
        R.string.tool_align_middle,
        format.down == Down.CENTER
    ),
    "home.alignBottom" to ToolbarButton(
        R.drawable.ic_tool_align_bottom,
        R.string.tool_align_bottom,
        format.down == Down.BOTTOM
    )
)

@Composable
private fun NumberButtons(controller: WorkbookController, show: (ToolSheet) -> Unit) {
    ToolButton(ToolbarButton(R.drawable.ic_tool_number_format, R.string.tool_number_format)) {
        show(ToolSheet.NumberFormat)
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_decimal_more, R.string.tool_decimal_more)) {
        controller.send(Command("home.increaseDecimal"))
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_decimal_less, R.string.tool_decimal_less)) {
        controller.send(Command("home.decreaseDecimal"))
    }
}
