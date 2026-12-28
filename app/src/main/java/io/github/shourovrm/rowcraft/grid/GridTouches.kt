package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.util.VelocityTracker
import io.github.shourovrm.rowcraft.document.WorkbookController

/** How much farther apart than a drag the two taps of a double tap may land. */
private const val DOUBLE_TAP_SLOPS = 4

/** What the grid's touches go to. */
data class GridTouches(
    val controller: WorkbookController,
    val gestures: GridGestures,
    val motion: Motion,
    /** Called when the last finger has left. */
    val ended: () -> Unit
)

/** One touch from the first finger down to the last one up. */
private class Touch(val machine: GestureMachine, val gestures: GridGestures, val touched: Touched) {
    private val speed = FingerSpeed()

    fun on(gesture: Gesture?) {
        if (gesture != null) gestures.on(gesture, touched, speed.velocity())
    }

    fun read(event: PointerEvent) {
        val pressed = event.changes.filter { it.pressed }
        speed.add(pressed)
        if (pressed.isNotEmpty()) {
            on(machine.move(pressed.map { it.position }))
        } else {
            val last = event.changes.first()
            // Compose reports a cancelled touch as lifted fingers someone else has already used.
            val cancelled = last.isConsumed
            on(if (cancelled) machine.cancel() else machine.up(last.position, last.uptimeMillis))
        }
    }
}

/** Feeds the fingers to a [GestureMachine] and hands its answers to the gestures. */
suspend fun PointerInputScope.gridTouches(touches: GridTouches) {
    val machine = GestureMachine(
        TouchLimits(
            slop = viewConfiguration.touchSlop,
            stillness = viewConfiguration.touchSlop / 2,
            doubleTapSlop = viewConfiguration.touchSlop * DOUBLE_TAP_SLOPS,
            doubleTapMillis = viewConfiguration.doubleTapTimeoutMillis
        )
    )
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        val stopped = touches.motion.stop()
        val touched = touches.gestures.down(touches.controller, down.position)
        machine.down(down.position, touched is Touched.Handle, stopped)
        follow(Touch(machine, touches.gestures, touched), down)
        touches.ended()
    }
}

private suspend fun AwaitPointerEventScope.follow(touch: Touch, down: PointerInputChange) {
    val longPressAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
    var now = down.uptimeMillis
    do {
        val event = nextEvent(touch, longPressAt - now)
        now = event.changes.first().uptimeMillis
        touch.read(event)
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}

/** The next event; a finger held still for [remaining] milliseconds is a long press first. */
private suspend fun AwaitPointerEventScope.nextEvent(touch: Touch, remaining: Long): PointerEvent {
    if (touch.machine.awaitsLongPress) {
        val event = withTimeoutOrNull(remaining.coerceAtLeast(1)) { awaitPointerEvent() }
        if (event != null) return event
        touch.on(touch.machine.longPress())
    }
    return awaitPointerEvent()
}

/** How fast the first finger moves, for the fling. */
private class FingerSpeed {
    private var tracker = VelocityTracker()
    private var fingers = 1

    fun add(pressed: List<PointerInputChange>) {
        val first = pressed.firstOrNull() ?: return
        // Another finger would otherwise read as a jump of the first.
        if (pressed.size != fingers) tracker = VelocityTracker()
        fingers = pressed.size
        tracker.addPosition(first.uptimeMillis, first.position)
    }

    fun velocity(): Offset = tracker.calculateVelocity().asOffset()
}
