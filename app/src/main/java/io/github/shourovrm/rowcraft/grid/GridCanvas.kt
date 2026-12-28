package io.github.shourovrm.rowcraft.grid

import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.WorkbookState
import io.github.shourovrm.rowcraft.tools.ToolSheet

/** The drawn sheet and the fingers and keys on it. */
@Composable
fun GridCanvas(grid: Grid, show: (ToolSheet) -> Unit, modifier: Modifier = Modifier) {
    val (controller, memory) = grid
    val focus = remember { FocusRequester() }
    val touches = rememberTouches(grid, show) {
        if (!memory.typing.focused) focus.requestFocus()
    }
    val clipboard = rememberClipboard(grid)
    val density = LocalDensity.current.density
    val state by controller.state.collectAsStateWithLifecycle()
    val description = state?.let { describeActiveCell(it) }.orEmpty()
    Box(
        modifier
            .clipToBounds()
            .onSizeChanged {
                memory.view = memory.view.copy(screen = it.toSize(), density = density)
            }
            .pointerInput(touches) { gridTouches(touches) }
            .focusRequester(focus)
            .onKeyEvent {
                controller.pressShortcut(clipboard, it) || controller.pressKey(memory.typing, it)
            }
            .focusable()
            .semantics { contentDescription = description }
    ) {
        GridSurface(controller, memory)
        GridMenuPopup(grid, clipboard)
        FrozenNote(memory, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun rememberTouches(grid: Grid, show: (ToolSheet) -> Unit, ended: () -> Unit): GridTouches {
    val (controller, memory) = grid
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Float>()
    val currentShow by rememberUpdatedState(show)
    return remember(controller, memory) {
        val motion = Motion(scope, decay) { memory.scrollBy(it) }
        val presses = Presses(controller, memory) { currentShow(it) }
        val drags = Drags(controller, memory)
        val gestures = GridGestures(memory, presses, drags) { motion.fling(it) }
        GridTouches(controller, gestures, motion, ended)
    }
}

@Composable
private fun GridSurface(controller: WorkbookController, memory: GridMemory) {
    val state by controller.state.collectAsStateWithLifecycle()
    val entry by controller.entries.open.collectAsStateWithLifecycle()
    val editing by controller.editing.collectAsStateWithLifecycle()
    val colors = gridColors()
    Canvas(Modifier.fillMaxSize()) {
        val now = state ?: return@Canvas
        // Edit mode adds the heading edges' targets, so a change of it draws again.
        val scene = memory.scene(controller)?.copy(editing = editing)
        if (scene == null) {
            drawRect(colors.background)
        } else {
            drawGrid(GridPicture(scene, now, colors, entry, memory.drag))
        }
    }
}

/** For a screen reader: the active cell's name and content. */
private fun describeActiveCell(state: WorkbookState): String =
    "${state.selection.nameBox} ${state.selection.formula}"

@Composable
private fun FrozenNote(memory: GridMemory, modifier: Modifier) {
    val frozen = memory.block?.bounds?.frozen ?: return
    if (memory.layout().frozen == frozen) return
    Surface(
        modifier.padding(8.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.small
    ) {
        Text(stringResource(R.string.grid_frozen_scrolls), Modifier.padding(8.dp))
    }
}
