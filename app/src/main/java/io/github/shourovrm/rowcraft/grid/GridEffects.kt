package io.github.shourovrm.rowcraft.grid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Size
import io.github.shourovrm.rowcraft.document.Place
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.WorkbookState
import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull

/** Keeps the grid's memory in step with the workbook. */
@Composable
fun GridEffects(controller: WorkbookController, memory: GridMemory) {
    LaunchedEffect(controller) { followWorkbook(controller, memory) }
    LaunchedEffect(controller) { keepPlace(controller, memory) }
    LaunchedEffect(controller) { keepBlock(controller, memory) }
    LaunchedEffect(controller) {
        controller.reveals.collect { cells ->
            if (cells == null) {
                controller.showCell(memory, controller.activeCell())
            } else {
                controller.showCells(memory, cells)
            }
        }
    }
}

/** A newly opened workbook starts at its place; another sheet at its own. */
private suspend fun followWorkbook(controller: WorkbookController, memory: GridMemory) {
    controller.state.filterNotNull().collect { state ->
        if (memory.documentId == state.info.documentId) {
            memory.switchSheet(state.info.activeSheet.toInt())
        } else {
            restorePlace(controller, memory)
            memory.documentId = state.info.documentId
        }
    }
}

private suspend fun restorePlace(controller: WorkbookController, memory: GridMemory) {
    val place = controller.place
    memory.block = null
    memory.sheetViews.clear()
    memory.sheet = place.sheet
    memory.view = memory.view.copy(x = place.x, y = place.y, zoom = place.zoom)
    controller.edit {
        if (place.sheet < info().sheets.size) activateSheet(place.sheet.toUInt())
        execute("selection.set", jsonObject("range" to place.selection))
    }.join()
}

private suspend fun keepPlace(controller: WorkbookController, memory: GridMemory) {
    combine(
        snapshotFlow { memory.view },
        controller.state.filterNotNull(),
        controller.editing
    ) { view, state, editing ->
        placeOf(view, state, editing).takeIf {
            memory.documentId == state.info.documentId && memory.sheet == it.sheet
        }
    }.filterNotNull().collect { controller.place = it }
}

private fun placeOf(view: GridViewport, state: WorkbookState, editing: Boolean) = Place(
    sheet = state.info.activeSheet.toInt(),
    x = view.x,
    y = view.y,
    zoom = view.zoom,
    selection = state.selection.ranges.joinToString(",") { it.name() },
    editing = editing
)

/** Reads another block whenever the screen leaves this one or the workbook changes. */
private suspend fun keepBlock(controller: WorkbookController, memory: GridMemory) {
    // Forgetting the block, as for a new workbook, asks again for the same part.
    val screen = snapshotFlow {
        val visible = memory.layout().visible().takeIf { memory.view.screen != Size.Zero }
        visible?.let { it to (memory.block == null) }
    }
    combine(screen.filterNotNull(), controller.state.filterNotNull()) { (visible, _), state ->
        BlockWish(state.info.activeSheet.toInt(), state.info.revision, visible)
    }.conflate().collect { wish ->
        if (memory.block?.satisfies(wish) != true) {
            val read = controller.readBlock(wish.visible)
            // The sheet may have changed while this one was read.
            val active = controller.state.value?.info?.activeSheet?.toInt()
            if (read.sheet == active) memory.block = read
        }
    }
}

fun WorkbookController.activeCell(): CellId {
    val selection = state.value?.selection ?: return CellId(0, 0)
    return CellId(selection.activeRow.toInt(), selection.activeCol.toInt())
}

/** Scrolls just enough to show the cell. */
suspend fun WorkbookController.showCell(memory: GridMemory, cell: CellId) =
    showCells(memory, rangeBetween(cell, cell))

private suspend fun WorkbookController.showCells(memory: GridMemory, cells: CellRange) {
    val area = read {
        Area(
            colLeft(cells.firstCol),
            rowTop(cells.firstRow),
            colLeft(cells.lastCol + 1u),
            rowTop(cells.lastRow + 1u)
        )
    }
    memory.view = memory.layout().revealing(area)
}
