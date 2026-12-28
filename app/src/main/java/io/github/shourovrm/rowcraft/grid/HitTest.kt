package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import io.github.shourovrm.rowcraft.engine.ObjectKind
import io.github.shourovrm.rowcraft.engine.OutlineGroupView
import kotlin.math.abs

/** Sizes of touch targets in dp. */
private const val HANDLE_REACH_DP = 20f
private const val EDGE_REACH_DP = 12f
private const val EDGE_SHARE_OF_ROW = 0.33f
const val CHOICE_ARROW_DP = 28f

/** A filter button's side, in sheet units. */
const val FILTER_BUTTON = 18.0

/** How far from its middle a checkbox can be tapped, in sheet units; the box is 14 wide. */
private const val CHECKBOX_REACH = 12.0

/** What a finger went down on. */
sealed interface Touched {
    /** Dragging it changes something; dragging anything else scrolls. */
    sealed interface Handle : Touched

    /** [onCheckbox] is a touch on the box itself, which a tap ticks in edit mode. */
    data class Cell(val id: CellId, val onCheckbox: Boolean = false) : Touched
    data class ColumnHeading(val index: Int) : Touched
    data class RowHeading(val index: Int) : Touched
    data object Corner : Touched
    data class ColumnEdge(val index: Int) : Handle
    data class RowEdge(val index: Int) : Handle

    /** A selection's corner; [fixed] is the cell at the opposite one. */
    data class SelectionHandle(val fixed: CellId) : Handle
    data object ReferenceHandle : Handle
    data class FilterButton(val id: CellId) : Touched
    data object ChoiceArrow : Touched
    data class Chart(val id: Int) : Touched
    data class Outline(val rows: Boolean, val group: OutlineGroupView) : Touched
    data object Nothing : Touched
}

/** A round handle on screen. */
data class HandleDot(val at: Offset, val touched: Touched.Handle)

/** Everything on screen that can be touched. */
data class Scene(
    val layout: GridLayout,
    val block: SheetBlock,
    val editing: Boolean,
    val handles: List<HandleDot> = emptyList(),
    val choiceArrow: Rect? = null,
    val outline: OutlineScene = OutlineScene()
)

/** The outline groups and the room their marks have, in pixels. */
data class OutlineScene(
    val rows: List<OutlineGroupView> = emptyList(),
    val columns: List<OutlineGroupView> = emptyList(),
    val gutter: Offset = Offset.Zero,
    val level: Float = 1f
)

/** What a tap at [at] is for. Round handles take only drags: they lie over cells and buttons. */
fun Scene.pressed(at: Offset): Touched =
    arrowAt(at) ?: outlineAt(at) ?: headingAt(at) ?: chartAt(at) ?: cellAt(at)

/** The round handle a drag from [at] moves. */
fun Scene.handleAt(at: Offset): Touched.Handle? {
    val reach = HANDLE_REACH_DP * layout.view.density
    return handles.lastOrNull { (it.at - at).getDistance() <= reach }?.touched
}

private fun Scene.arrowAt(at: Offset): Touched? =
    Touched.ChoiceArrow.takeIf { choiceArrow?.contains(at) == true }

private fun Scene.outlineAt(at: Offset): Touched? {
    val inRows = at.x < outline.gutter.x && at.y > layout.header.y
    val inColumns = at.y < outline.gutter.y && at.x > layout.header.x
    return if (editing && (inRows || inColumns)) outlineButtonAt(at, inRows) else null
}

/** The − / + button of a group, on the line after its last one. */
private fun Scene.outlineButtonAt(at: Offset, rows: Boolean): Touched? {
    val point = layout.sheetPoint(at)
    val line = if (rows) block.rows.lineAt(point.y) else block.columns.lineAt(point.x)
    val level = ((if (rows) at.x else at.y) / outline.level).toInt() + 1
    val groups = if (rows) outline.rows else outline.columns
    val group = groups.firstOrNull {
        it.level.toInt() == level && it.end.toInt() + 1 == line?.index?.toInt()
    }
    return group?.let { Touched.Outline(rows, it) }
}

private fun Scene.headingAt(at: Offset): Touched? {
    val top = at.y < layout.header.y
    val left = at.x < layout.header.x
    return when {
        top && left -> Touched.Corner
        top -> columnAt(at)
        left -> rowAt(at)
        else -> null
    }
}

private fun Scene.columnAt(at: Offset): Touched {
    val x = layout.sheetPoint(at).x
    val reach = EDGE_REACH_DP * layout.view.density / layout.view.scale
    val edge = block.columns.firstOrNull { editing && abs(it.end - x) <= reach }
    val line = block.columns.lineAt(x)
    return when {
        edge != null -> Touched.ColumnEdge(edge.index.toInt())
        line != null -> Touched.ColumnHeading(line.index.toInt())
        else -> Touched.Nothing
    }
}

private fun Scene.rowAt(at: Offset): Touched {
    val y = layout.sheetPoint(at).y
    val reach = EDGE_REACH_DP * layout.view.density / layout.view.scale
    val line = block.rows.lineAt(y)
    // A row is low: only its boundary's surroundings within a third of it count as the edge.
    val edge = block.rows.firstOrNull {
        editing && abs(it.end - y) <= minOf(reach, it.size * EDGE_SHARE_OF_ROW)
    }
    return when {
        edge != null -> Touched.RowEdge(edge.index.toInt())
        line != null -> Touched.RowHeading(line.index.toInt())
        else -> Touched.Nothing
    }
}

/** Where a chart or picture is on screen. */
fun GridLayout.objectRect(area: Area): Rect {
    val corner = screenPoint(SheetPoint(area.left, area.top), end = false)
    val size = Size(
        ((area.right - area.left) * view.scale).toFloat(),
        ((area.bottom - area.top) * view.scale).toFloat()
    )
    return Rect(corner, size)
}

private fun Scene.chartAt(at: Offset): Touched? = block.objects
    .lastOrNull { layout.objectRect(it.area).contains(at) }
    ?.takeIf { it.shape.kind == ObjectKind.CHART }
    ?.let { Touched.Chart(it.shape.id.toInt()) }

private fun Scene.cellAt(at: Offset): Touched {
    val point = layout.sheetPoint(at)
    val cell = block.cellAt(point) ?: return Touched.Nothing
    val area = block.cellArea(cell)
    val content = block.content.cells[cell]
    val onButton = content?.filterButton == true &&
        area != null &&
        point.x >= area.right - FILTER_BUTTON &&
        point.y >= area.bottom - FILTER_BUTTON
    val onCheckbox = editing &&
        content?.checkbox != null &&
        area?.isMiddle(point, CHECKBOX_REACH) == true
    return if (onButton) Touched.FilterButton(cell) else Touched.Cell(cell, onCheckbox)
}
