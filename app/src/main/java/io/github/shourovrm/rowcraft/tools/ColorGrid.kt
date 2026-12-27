package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.ColorChoices
import io.github.shourovrm.rowcraft.engine.Swatch

/** The workbook's theme colours and the standard ones; [none] is the label of "no colour". */
@Composable
fun ColorGrid(controller: WorkbookController, none: Int, choose: (Swatch?) -> Unit) {
    val choices = engineValue(controller, ColorChoices(emptyList(), emptyList())) {
        colorChoices()
    }
    Column(Modifier.padding(horizontal = 12.dp)) {
        TextButton(onClick = { choose(null) }) { Text(stringResource(none)) }
        for (row in choices.theme + listOf(choices.standard)) {
            Row {
                for (swatch in row) {
                    SwatchBox(swatch, Modifier.weight(1f)) { choose(swatch) }
                }
            }
        }
    }
}

@Composable
private fun SwatchBox(swatch: Swatch, modifier: Modifier, onClick: () -> Unit) {
    val description = stringResource(R.string.tool_color_swatch, hexColor(swatch.argb))
    Box(
        modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .background(Color(swatch.argb))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
    )
}
