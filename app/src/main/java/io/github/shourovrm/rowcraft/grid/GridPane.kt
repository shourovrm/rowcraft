package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.WorkbookState
import io.github.shourovrm.rowcraft.tools.ToolSheet

private const val ROW_HEADING_DP = 48f
private const val COLUMN_HEADING_DP = 24f
private const val EDGE_DP = 40f
private const val EDGE_SPEED_DP = 8f

/** The sheet itself: headings, cells, selection, charts and pictures, and all touch on them. */
@Composable
fun GridPane(
    controller: WorkbookController,
    show: (ToolSheet) -> Unit,
    modifier: Modifier = Modifier
) {
    val memory = remember(controller) { gridMemory(controller) }
    val state by controller.state.collectAsStateWithLifecycle()
    GridEffects(controller, memory)
    state?.let {
        HeadingSize(memory, it)
        ChoicesEffect(controller, memory, it)
    }
    TypingEffects(controller, memory)
    HandleScrolling(controller, memory)
    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            GridCanvas(Grid(controller, memory), show, Modifier.fillMaxSize())
            LinkChip(controller, Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
        Box { TypingRows(controller, memory) }
    }
    ResizeDialog(controller, memory)
    RefusalDialog(controller, memory)
}

/** The headings and the outline's gutters beside them. */
@Composable
private fun HeadingSize(memory: GridMemory, state: WorkbookState) {
    val density = LocalDensity.current.density
    LaunchedEffect(state.sheet, density) {
        val gutter = outlineScene(state, density).gutter
        val headings = Offset(ROW_HEADING_DP, COLUMN_HEADING_DP) * density
        memory.header = if (state.sheet.headings) gutter + headings else gutter
    }
}

/** Whether the active cell has a drop-down list, asked again when it or the workbook changes. */
@Composable
private fun ChoicesEffect(
    controller: WorkbookController,
    memory: GridMemory,
    state: WorkbookState
) {
    LaunchedEffect(state.selection, state.info.revision, state.info.activeSheet) {
        memory.hasChoices = controller.query { validation()?.items?.isNotEmpty() == true }
    }
}

/** The edited cell comes into sight when something is typed and when the keyboard opens. */
@Composable
private fun TypingEffects(controller: WorkbookController, memory: GridMemory) {
    val typing = memory.typing
    suspend fun showEdited() {
        val entry = controller.entries.open.value
        val sheet = controller.state.value?.info?.activeSheet?.toInt()
        if (entry == null) {
            controller.showCell(memory, controller.activeCell())
        } else if (entry.sheet == sheet) {
            controller.showCell(memory, CellId(entry.row, entry.column))
        }
    }
    LaunchedEffect(typing.typed) {
        if (typing.typed > 0) showEdited()
    }
    LaunchedEffect(memory.view.screen.height) {
        if (typing.focused) showEdited()
    }
}

/** A handle held at the screen's edge scrolls the sheet under it. */
@Composable
private fun HandleScrolling(controller: WorkbookController, memory: GridMemory) {
    val density = LocalDensity.current.density
    val drags = remember(controller, memory) { Drags(controller, memory) }
    val handle = memory.drag?.handle
    LaunchedEffect(handle) {
        val follows = handle is Touched.SelectionHandle || handle == Touched.ReferenceHandle
        if (handle == null || !follows) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val at = memory.drag?.at ?: break
            val push = Offset(
                edgePush(at.x - memory.header.x, at.x - memory.view.screen.width, density),
                edgePush(at.y - memory.header.y, at.y - memory.view.screen.height, density)
            )
            if (push != Offset.Zero && memory.scrollBy(push)) drags.move(handle, at)
        }
    }
}

/** [fromStart] and [fromEnd] are the finger's distances from the two edges, in pixels. */
private fun edgePush(fromStart: Float, fromEnd: Float, density: Float): Float = when {
    fromStart < EDGE_DP * density -> -EDGE_SPEED_DP * density
    fromEnd > -EDGE_DP * density -> EDGE_SPEED_DP * density
    else -> 0f
}
