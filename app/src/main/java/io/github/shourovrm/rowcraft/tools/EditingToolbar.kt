package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shourovrm.rowcraft.document.WorkbookController

/** The row of buttons under the grid in edit mode. */
@Composable
fun EditingToolbar(
    controller: WorkbookController,
    show: (ToolSheet) -> Unit,
    modifier: Modifier = Modifier
) = Unit
