package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset

/** What a touch turned out to mean. */
sealed interface Gesture {
    /** Something done at one place. */
    sealed interface Press : Gesture {
        val at: Offset
    }

    data class Tap(override val at: Offset) : Press
    data class DoubleTap(override val at: Offset) : Press
    data class LongPress(override val at: Offset) : Press

    /** The finger moved by `delta`; the content is to move against it. */
    data class Scroll(val delta: Offset) : Gesture
    data class HandleMove(val at: Offset) : Gesture
    data class Pinch(val factor: Float, val focus: Offset, val pan: Offset) : Gesture

    /** A scroll ended: the caller may fling. */
    data object ScrollEnd : Gesture
    data object HandleEnd : Gesture
    data object PinchEnd : Gesture
}

/**
 * The system's numbers that tell a tap from a drag and two taps from a double tap. A long press may
 * stray only by [stillness], less than the [slop]: a finger further off is starting to scroll.
 */
data class TouchLimits(
    val slop: Float,
    val stillness: Float,
    val doubleTapSlop: Float,
    val doubleTapMillis: Long
)

/**
 * Gives each touch exactly one meaning: fed the fingers' positions, it answers what they mean.
 * A touch that became a drag, a pinch or a long press can never turn back into a tap.
 */
class GestureMachine(private val limits: TouchLimits) {
    /** STOPPED: it can still drag but not tap. HELD: it was a long press and does nothing more. */
    private enum class State { IDLE, PENDING, STOPPED, HELD, DRAGGING, PINCHING }

    private var state = State.IDLE
    private var onHandle = false
    private var start = Offset.Zero
    private var fingers = emptyList<Offset>()
    private var lastTap: Pair<Offset, Long>? = null

    /** Whether holding still now would be a long press. */
    val awaitsLongPress: Boolean get() = state == State.PENDING && !onHandle

    /** [stoppedFling]: this touch stopped a fling, so it does nothing else unless it drags. */
    fun down(at: Offset, onHandle: Boolean, stoppedFling: Boolean) {
        state = if (stoppedFling) State.STOPPED else State.PENDING
        this.onHandle = onHandle
        start = at
        fingers = listOf(at)
    }

    /** The finger has been down for as long as a long press takes. */
    fun longPress(): Gesture? {
        if (!awaitsLongPress) return null
        val still = (fingers.first() - start).getDistance() <= limits.stillness
        state = if (still) State.HELD else State.STOPPED
        lastTap = null
        return if (still) Gesture.LongPress(start) else null
    }

    /** All fingers now down, the first one first. */
    fun move(now: List<Offset>): Gesture? {
        val before = fingers
        fingers = now
        if (now.size >= 2) return pinch(before, now)
        return now.firstOrNull()?.let { oneFinger(before.first(), it) }
    }

    private fun oneFinger(before: Offset, at: Offset): Gesture? = when (state) {
        State.DRAGGING -> drag(before, at)
        State.PENDING, State.STOPPED -> startDrag(at)
        // One finger left after a pinch scrolls on.
        State.PINCHING -> endPinch()
        State.HELD, State.IDLE -> null
    }

    fun up(at: Offset, time: Long): Gesture? {
        val ended = state
        state = State.IDLE
        return when (ended) {
            State.PENDING -> tap(at, time)
            State.DRAGGING -> if (onHandle) Gesture.HandleEnd else Gesture.ScrollEnd
            State.PINCHING -> Gesture.PinchEnd
            State.STOPPED, State.HELD, State.IDLE -> null
        }
    }

    /** The system took the touch over, as for its Back gesture: it was no tap. */
    fun cancel(): Gesture? {
        if (state == State.PENDING) state = State.STOPPED
        return up(start, 0)
    }

    private fun startDrag(at: Offset): Gesture? {
        if ((at - start).getDistance() <= limits.slop) return null
        state = State.DRAGGING
        lastTap = null
        return drag(start, at)
    }

    private fun drag(from: Offset, to: Offset): Gesture =
        if (onHandle) Gesture.HandleMove(to) else Gesture.Scroll(from - to)

    private fun pinch(before: List<Offset>, now: List<Offset>): Gesture? {
        val continued = state == State.PINCHING && before.size >= 2
        state = State.PINCHING
        lastTap = null
        return if (continued) spread(before, now) else null
    }

    private fun endPinch(): Gesture {
        state = State.DRAGGING
        onHandle = false
        return Gesture.PinchEnd
    }

    private fun tap(at: Offset, time: Long): Gesture {
        val previous = lastTap
        val double = previous != null &&
            time - previous.second <= limits.doubleTapMillis &&
            (at - previous.first).getDistance() <= limits.doubleTapSlop
        lastTap = if (double) null else at to time
        return if (double) Gesture.DoubleTap(at) else Gesture.Tap(at)
    }
}

/** What two fingers did between [before] and [now]. */
private fun spread(before: List<Offset>, now: List<Offset>): Gesture? {
    val old = (before[0] - before[1]).getDistance()
    val new = (now[0] - now[1]).getDistance()
    if (old == 0f || new == 0f) return null
    val focus = (now[0] + now[1]) / 2f
    return Gesture.Pinch(new / old, focus, (before[0] + before[1]) / 2f - focus)
}
