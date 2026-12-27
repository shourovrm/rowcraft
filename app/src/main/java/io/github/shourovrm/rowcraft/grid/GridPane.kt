package io.github.shourovrm.rowcraft.grid

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.tools.ToolSheet

/** The sheet itself: headings, cells, selection, charts and pictures, and all touch on them. */
@Composable
fun GridPane(
    controller: WorkbookController,
    show: (ToolSheet) -> Unit,
    modifier: Modifier = Modifier
) = Unit
