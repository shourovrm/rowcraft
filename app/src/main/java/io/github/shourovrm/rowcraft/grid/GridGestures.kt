package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import io.github.shourovrm.rowcraft.document.WorkbookController

/** Carries out what the fingers mean: a moving finger only scrolls, zooms or drags a handle. */
class GridGestures(
    private val memory: GridMemory,
    private val presses: Presses,
    private val drags: Drags,
    private val fling: (Offset) -> Unit
) {
    private val axis = ScrollAxis()

    /** What the finger last went down on, if it does not drag. */
    private var pressed: Touched = Touched.Nothing

    /** A finger went down at [at]. */
    fun down(controller: WorkbookController, at: Offset): Touched {
        axis.release()
        val scene = memory.scene(controller)
        pressed = scene?.pressed(at) ?: Touched.Nothing
        return scene?.handleAt(at) ?: pressed
    }

    /** [velocity] is the finger's speed, which a scroll that ends goes on with. */
    fun on(gesture: Gesture, touched: Touched, velocity: Offset = Offset.Zero) {
        when (gesture) {
            is Gesture.Scroll -> memory.scrollBy(axis.along(gesture.delta))
            Gesture.ScrollEnd -> fling(axis.along(velocity))
            is Gesture.Pinch -> pinch(gesture)
            is Gesture.HandleMove -> if (touched is Touched.Handle) drags.move(touched, gesture.at)
            Gesture.HandleEnd -> drags.end()
            Gesture.PinchEnd -> axis.release()
            is Gesture.Press -> press(gesture)
        }
    }

    private fun pinch(pinch: Gesture.Pinch) {
        memory.scrollBy(pinch.pan)
        memory.view = memory.view.zoomedBy(pinch.factor, pinch.focus - memory.header)
    }

    private fun press(press: Gesture.Press) {
        when (press) {
            is Gesture.Tap -> presses.tap(pressed)
            is Gesture.DoubleTap -> presses.doubleTap(pressed)
            is Gesture.LongPress -> presses.longPress(pressed, press.at)
        }
    }
}
