package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.ChartPrim
import io.github.shourovrm.rowcraft.engine.ObjectKind
import io.github.shourovrm.rowcraft.engine.SheetObject
import io.github.shourovrm.rowcraft.grid.drawChart

private const val SMALLEST_ZOOM = 0.5f
private const val LARGEST_ZOOM = 8f

/** The chart on the whole screen, to pinch and pan. */
@Composable
fun FullChartSheet(controller: WorkbookController, id: Int, close: () -> Unit) {
    val chart = engineValue<SheetObject?>(controller, null) {
        objects().firstOrNull { it.kind == ObjectKind.CHART && it.id.toInt() == id }
    }
    val wholeScreen = DialogProperties(usePlatformDefaultWidth = false)
    Dialog(onDismissRequest = close, properties = wholeScreen) {
        Surface(Modifier.fillMaxSize()) {
            Box {
                chart?.let { ZoomedChart(controller, it) }
                IconButton(onClick = close, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(
                        painterResource(R.drawable.ic_tool_close),
                        stringResource(R.string.tool_close)
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomedChart(controller: WorkbookController, chart: SheetObject) {
    val width = chart.width.toFloat()
    val height = chart.height.toFloat()
    val steps by produceState(emptyList<ChartPrim>(), chart) {
        value = controller.read { chartPrims(chart.index, width, height) }
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    Canvas(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectTransformGestures { _, moved, pinched, _ ->
                zoom = (zoom * pinched).coerceIn(SMALLEST_ZOOM, LARGEST_ZOOM)
                pan += moved
            }
        }
    ) {
        val scale = minOf(size.width / width, size.height / height) * zoom
        val left = (size.width - width * scale) / 2 + pan.x
        val top = (size.height - height * scale) / 2 + pan.y
        translate(left, top) { drawChart(steps, scale) }
    }
}
