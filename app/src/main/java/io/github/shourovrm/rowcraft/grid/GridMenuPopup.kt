package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/** The long press's menu, at the finger. */
@Composable
fun GridMenuPopup(grid: Grid, clipboard: GridClipboard) {
    val (controller, memory) = grid
    val width = remember { PaintedWidth() }
    val request = memory.menu ?: return
    val at = IntOffset(request.at.x.toInt(), request.at.y.toInt())
    Box(Modifier.offset { at }) {
        DropdownMenu(expanded = true, onDismissRequest = { memory.menu = null }) {
            val line = request.line
            val entries = if (line != null && controller.editing.value) {
                HeadingMenu(controller, memory, request, line, width).entries()
            } else {
                cellEntries(controller, clipboard, request.range)
            }
            MenuLines(entries) { memory.menu = null }
        }
    }
}
