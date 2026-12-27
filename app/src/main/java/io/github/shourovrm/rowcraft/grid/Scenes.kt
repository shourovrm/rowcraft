package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.WorkbookState
import io.github.shourovrm.rowcraft.engine.CellRange

private const val OUTLINE_LEVEL_DP = 14f

/** What can be touched now, or `null` while the sheet on screen has not been read. */
fun GridMemory.scene(controller: WorkbookController): Scene? {
    val state = controller.state.value ?: return null
    val shown = block?.takeIf { it.sheet == state.info.activeSheet.toInt() }
    return shown?.let { sceneOf(controller, state, it) }
}

private fun GridMemory.sceneOf(
    controller: WorkbookController,
    state: WorkbookState,
    shown: SheetBlock
): Scene {
    val layout = layout()
    val entryOpen = controller.entries.open.value != null
    val cell = CellId(state.selection.activeRow.toInt(), state.selection.activeCol.toInt())
    return Scene(
        layout = layout,
        block = shown,
        editing = controller.editing.value,
        handles = handles(layout, shown, state.takeUnless { entryOpen }),
        choiceArrow = choiceArrow(layout, shown, cell).takeIf { hasChoices && !entryOpen },
        outline = outlineScene(state, layout.view.density)
    )
}

/** The reference's handle during an entry, the selection's otherwise. */
private fun GridMemory.handles(
    layout: GridLayout,
    shown: SheetBlock,
    idle: WorkbookState?
): List<HandleDot> = if (idle == null) {
    referenceHandles(layout, shown)
} else {
    val range = idle.selection.ranges.lastOrNull()
    range?.let { selectionHandles(layout, shown, it) }.orEmpty()
}

private fun GridMemory.referenceHandles(layout: GridLayout, shown: SheetBlock): List<HandleDot> {
    val pointed = typing.pointed?.takeIf { it.sheet == shown.sheet }
    val area = pointed?.let { shown.area(it.range) } ?: return emptyList()
    val corner = layout.screenPoint(SheetPoint(area.right, area.bottom), end = true)
    return listOf(HandleDot(corner, Touched.ReferenceHandle))
}

fun outlineScene(state: WorkbookState, density: Float): OutlineScene {
    val level = OUTLINE_LEVEL_DP * density
    val sheet = state.sheet
    return OutlineScene(
        sheet.rowGroups,
        sheet.colGroups,
        Offset(sheet.rowLevels.toInt() * level, sheet.colLevels.toInt() * level),
        level
    )
}

/** The handles at the two corners of [range]. */
fun selectionHandles(layout: GridLayout, block: SheetBlock, range: CellRange): List<HandleDot> {
    val area = block.area(range) ?: return emptyList()
    val first = CellId(range.firstRow.toInt(), range.firstCol.toInt())
    val last = CellId(range.lastRow.toInt(), range.lastCol.toInt())
    val start = layout.screenPoint(SheetPoint(area.left, area.top), end = false)
    val end = layout.screenPoint(SheetPoint(area.right, area.bottom), end = true)
    return listOf(
        HandleDot(start, Touched.SelectionHandle(last)),
        HandleDot(end, Touched.SelectionHandle(first))
    )
}

/** The button right of a selected cell that opens its drop-down list. */
fun choiceArrow(layout: GridLayout, block: SheetBlock, cell: CellId): Rect? {
    val area = block.cellArea(cell) ?: return null
    val corner = layout.screenPoint(SheetPoint(area.right, area.top), end = true)
    val width = CHOICE_ARROW_DP * layout.view.density
    val height = ((area.bottom - area.top) * layout.view.scale).toFloat()
    return Rect(corner, Size(width, height))
}
