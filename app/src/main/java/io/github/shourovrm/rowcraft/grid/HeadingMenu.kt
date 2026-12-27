package io.github.shourovrm.rowcraft.grid

import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

/** What a heading's menu needs. */
data class HeadingMenu(
    val controller: WorkbookController,
    val memory: GridMemory,
    val request: MenuRequest,
    val line: HeadingLine,
    val width: TextWidth
) {
    private val span get() = line.span(request.range)

    fun entries(): List<MenuEntry> = sizeEntries() + groupEntries() + freezeEntry()

    private fun sizeEntries(): List<MenuEntry> {
        val rows = line.isRow
        val insert = if (rows) "home.insertRows" else "home.insertColumns"
        val delete = if (rows) "home.deleteRows" else "home.deleteColumns"
        val hide = if (rows) "home.hideRows" else "home.hideColumns"
        val unhide = if (rows) "home.unhideRows" else "home.unhideColumns"
        return listOf(
            command(R.string.grid_insert, insert, span),
            command(R.string.grid_delete, delete, span),
            command(R.string.grid_hide, hide, span),
            command(R.string.grid_unhide, unhide, span.withNeighbours(memory.block)),
            MenuEntry(R.string.grid_resize) { memory.resizing = line },
            MenuEntry(R.string.grid_autofit) { controller.autofit(span, width) }
        )
    }

    private fun groupEntries() = listOf(
        command(R.string.grid_group, "data.group", span),
        command(R.string.grid_ungroup, "data.ungroup", span)
    )

    private fun freezeEntry(): MenuEntry {
        val sheet = controller.state.value?.sheet
        val frozen = if (line.isRow) sheet?.frozenRows else sheet?.frozenCols
        return if (frozen == null || frozen == 0u) {
            MenuEntry(R.string.grid_freeze) { controller.freezeThrough(line) }
        } else {
            MenuEntry(R.string.grid_unfreeze) { controller.run("view.unfreezePanes") }
        }
    }

    private fun command(label: Int, id: String, on: HeadingSpan) =
        MenuEntry(label) { controller.run(id, on.parameter) }
}
