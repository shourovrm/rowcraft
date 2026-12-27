package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

private const val PRESETS_PER_ROW = 2

private val presetLabels = mapOf(
    BorderPreset.BOTTOM to R.string.tool_border_bottom,
    BorderPreset.TOP to R.string.tool_border_top,
    BorderPreset.LEFT to R.string.tool_border_left,
    BorderPreset.RIGHT to R.string.tool_border_right,
    BorderPreset.INNER to R.string.tool_border_inner,
    BorderPreset.INNER_HORIZONTAL to R.string.tool_border_inner_horizontal,
    BorderPreset.INNER_VERTICAL to R.string.tool_border_inner_vertical,
    BorderPreset.OUTER to R.string.tool_border_outer,
    BorderPreset.ALL to R.string.tool_border_all,
    BorderPreset.NONE to R.string.tool_border_none
)

private val lineStyles = listOf(
    "thin" to R.string.tool_line_thin,
    "medium" to R.string.tool_line_medium,
    "thick" to R.string.tool_line_thick,
    "dashed" to R.string.tool_line_dashed,
    "dotted" to R.string.tool_line_dotted,
    "double" to R.string.tool_line_double
)

@Composable
fun BordersSheet(controller: WorkbookController, close: () -> Unit) {
    var line by remember { mutableStateOf(BorderLine()) }
    SheetFrame(R.string.tool_borders, close) {
        PresetButtons { controller.send(borderCommand(it, line)) }
        SheetSection(R.string.tool_line_style)
        ChoiceChips(lineStyles, line.style) { line = line.copy(style = it) }
        SheetSection(R.string.tool_line_color)
        line.color?.let { Text(it, Modifier.padding(horizontal = 16.dp)) }
        ColorGrid(controller, R.string.tool_automatic) { swatch ->
            line = line.copy(color = swatch?.let { hexColor(it.argb) })
        }
    }
}

@Composable
private fun PresetButtons(choose: (BorderPreset) -> Unit) {
    for (row in BorderPreset.entries.chunked(PRESETS_PER_ROW)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            for (preset in row) {
                OutlinedButton(
                    onClick = { choose(preset) },
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                ) {
                    Text(stringResource(presetLabels.getValue(preset)))
                }
            }
        }
    }
}
