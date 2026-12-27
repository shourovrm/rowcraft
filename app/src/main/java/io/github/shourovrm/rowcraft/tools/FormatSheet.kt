package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CellFormat

private const val SMALLEST_SIZE = 1f
private const val SLANT = 45
private const val UPRIGHT = 90
private val commonFonts =
    listOf("Calibri", "Arial", "Times New Roman", "Courier New", "Noto Sans Bengali")
private val rotations = listOf(
    0 to R.string.tool_rotate_none,
    SLANT to R.string.tool_rotate_up_45,
    UPRIGHT to R.string.tool_rotate_up,
    -SLANT to R.string.tool_rotate_down_45,
    -UPRIGHT to R.string.tool_rotate_down
)

@Composable
fun FormatSheet(controller: WorkbookController, hooks: ToolHooks) {
    val state by controller.state.collectAsStateWithLifecycle()
    val format = state?.format ?: return
    SheetFrame(R.string.tool_format, { hooks.show(null) }) {
        FontSection(controller, format)
        ColorsSection(controller)
        PlacementSection(controller, format)
        SheetAction(R.string.tool_borders) { hooks.show(ToolSheet.Borders) }
        SheetAction(R.string.tool_number_format) { hooks.show(ToolSheet.NumberFormat) }
        SheetAction(R.string.tool_clear_formatting) {
            controller.send(Command("edit.clearFormats"))
        }
    }
}

@Composable
private fun FontSection(controller: WorkbookController, format: CellFormat) {
    val theme = engineValue(controller, emptyList<String>()) { themeFonts() }
    val fonts = (listOf(format.font) + theme + commonFonts).distinct().map { it to it }
    DropdownRow(Dropdown(R.string.tool_font, fonts, format.font)) {
        controller.send(command("home.fontName", "name" to it))
    }
    fun resize(size: Float) = controller.send(
        command("home.fontSize", "size" to size.coerceAtLeast(SMALLEST_SIZE))
    )
    StepperRow(
        Stepper(
            R.string.tool_size,
            typedValue(format.size.toString()),
            { resize(format.size - 1) },
            { resize(format.size + 1) }
        )
    )
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        StyleButtons(controller, format)
    }
}

@Composable
private fun ColorsSection(controller: WorkbookController) {
    SheetSection(R.string.tool_text_color)
    ColorSection(controller, ColorTarget.TEXT)
    SheetSection(R.string.tool_fill_color)
    ColorSection(controller, ColorTarget.FILL)
}

@Composable
private fun PlacementSection(controller: WorkbookController, format: CellFormat) {
    SheetSection(R.string.tool_alignment)
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
        AlignmentButtons(controller, format)
    }
    ChoiceChips(
        listOf(true to R.string.tool_wrap, false to R.string.tool_overflow),
        format.wrap
    ) {
        controller.send(command("home.wrapText", "on" to it))
    }
    SheetSection(R.string.tool_rotation)
    ChoiceChips(rotations, format.rotation.toInt()) {
        controller.send(command("home.orientation", "angle" to it))
    }
    StepperRow(
        Stepper(
            R.string.tool_indent,
            format.indent.toString(),
            { controller.send(Command("home.decreaseIndent")) },
            { controller.send(Command("home.increaseIndent")) }
        )
    )
}
