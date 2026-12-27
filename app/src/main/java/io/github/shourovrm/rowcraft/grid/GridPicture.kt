package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookState

/** Everything one frame of the grid is drawn from. */
data class GridPicture(
    val scene: Scene,
    val state: WorkbookState,
    val colors: GridColors,
    val entry: CellEntry?,
    val drag: HandleDrag?
)

fun DrawScope.drawGrid(picture: GridPicture) {
    val scene = picture.scene
    val sheet = picture.state.info.activeSheet.toInt()
    val shownName = picture.state.info.sheets.getOrNull(sheet)?.name
    val entry = picture.entry
    val references = entry?.let { outlinedReferences(it, sheet, shownName) }.orEmpty()
    for (pane in scene.layout.panes()) {
        val drawing = PaneDrawing(scene.block, pane, picture.colors, picture.state.sheet.gridlines)
        drawCells(drawing)
        val selection = if (entry == null) picture.state.selection.ranges else emptyList()
        drawOverlay(Overlay(drawing, selection, references, entry?.takeIf { it.sheet == sheet }))
    }
    drawFrozenEdges(picture)
    if (picture.state.sheet.headings) {
        drawHeadings(Headings(scene, picture.state, picture.colors))
    }
    drawOutline(Headings(scene, picture.state, picture.colors))
    drawControls(Headings(scene, picture.state, picture.colors), picture.drag)
}

/** The formula's references to cells of the sheet on screen, each in its colour. */
private fun outlinedReferences(entry: CellEntry, sheet: Int, name: String?): List<Outlined> =
    findReferences(entry.text).mapIndexedNotNull { index, reference ->
        val onSheet = reference.sheet?.equals(name, ignoreCase = true) ?: (entry.sheet == sheet)
        Outlined(reference.range, referenceColor(index)).takeIf { onSheet }
    }

private fun DrawScope.drawFrozenEdges(picture: GridPicture) {
    val layout = picture.scene.layout
    val color = picture.colors.headingText
    if (layout.frozen.x > 0) {
        val x = layout.header.x + layout.frozen.x * layout.view.scale
        drawLine(color, Offset(x, 0f), Offset(x, size.height))
    }
    if (layout.frozen.y > 0) {
        val y = layout.header.y + layout.frozen.y * layout.view.scale
        drawLine(color, Offset(0f, y), Offset(size.width, y))
    }
}
