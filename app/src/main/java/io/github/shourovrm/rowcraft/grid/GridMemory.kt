package io.github.shourovrm.rowcraft.grid

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import io.github.shourovrm.rowcraft.document.WorkbookController
import java.util.WeakHashMap

/**
 * What the grid and the formula bar share and keep while either is off screen. One belongs to
 * each controller.
 */
class GridMemory {
    var view by mutableStateOf(GridViewport())
    var block by mutableStateOf<SheetBlock?>(null)

    /** The size of the headings and outline gutters, in pixels. */
    var header by mutableStateOf(Offset.Zero)
    var menu by mutableStateOf<MenuRequest?>(null)

    /** The row or column whose size a dialog asks for. */
    var resizing by mutableStateOf<HeadingLine?>(null)
    var drag by mutableStateOf<HandleDrag?>(null)

    /** The active cell has a drop-down list. */
    var hasChoices by mutableStateOf(false)
    val typing = Typing()

    /** The workbook and sheet on screen, and where each other sheet was left. */
    var documentId: ULong? = null
    var sheet = 0
    val sheetViews = mutableMapOf<Int, GridViewport>()

    /** The text of the last Copy or Cut made here. */
    var lastCopied: String? = null

    fun layout(): GridLayout {
        val frozen = block?.bounds?.frozen ?: Offset.Zero
        return GridLayout(view, header, usableFrozen(frozen, view, header))
    }

    /** True when the sheet moved. */
    fun scrollBy(pixels: Offset): Boolean {
        val end = block?.bounds?.end ?: return false
        val before = view
        view = before.scrolledBy(pixels, end)
        return view != before
    }

    /** Leaves the sheet on screen for [next], each at its own position. */
    fun switchSheet(next: Int) {
        if (next == sheet) return
        sheetViews[sheet] = view
        sheet = next
        val kept = sheetViews[next]
        view = view.copy(x = kept?.x ?: 0.0, y = kept?.y ?: 0.0, zoom = kept?.zoom ?: view.zoom)
    }
}

/** A workbook's grid: what it asks and what it keeps. */
data class Grid(val controller: WorkbookController, val memory: GridMemory)

private val memories = WeakHashMap<WorkbookController, GridMemory>()

fun gridMemory(controller: WorkbookController): GridMemory =
    memories.getOrPut(controller) { GridMemory() }
