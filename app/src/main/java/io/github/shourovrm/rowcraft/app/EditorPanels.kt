package io.github.shourovrm.rowcraft.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.shourovrm.rowcraft.tools.ToolSheet

/** What is open over or beside the workbook. */
class EditorPanels {
    var sheet by mutableStateOf<ToolSheet?>(null)
    var finding by mutableStateOf(false)
    var renaming by mutableStateOf(false)
    var password by mutableStateOf(false)
    var exporting by mutableStateOf(false)
    var printing by mutableStateOf<PagesFor?>(null)
}
