package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shourovrm.rowcraft.document.WorkbookController

/** The sheets' tabs, and the sum of the selection when more than one cell is selected. */
@Composable
fun SheetTabs(
    controller: WorkbookController,
    show: (ToolSheet) -> Unit,
    modifier: Modifier = Modifier
) = Unit
