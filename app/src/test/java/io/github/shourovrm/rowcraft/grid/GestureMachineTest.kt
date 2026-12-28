package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureMachineTest {
    private val machine = GestureMachine(TouchLimits(8f, 4f, 32f, 300))
    private val start = Offset(100f, 100f)

    @Test
    fun `a finger that stays is a tap, a second one soon a double tap`() {
        machine.down(start, onHandle = false, stoppedFling = false)
        assertEquals(Gesture.Tap(start), machine.up(start, 0))
        machine.down(start, onHandle = false, stoppedFling = false)
        assertEquals(Gesture.DoubleTap(start), machine.up(start, 100))
    }

    @Test
    fun `a finger that moved never taps`() {
        machine.down(start, onHandle = false, stoppedFling = false)
        val moved = machine.move(listOf(start + Offset(0f, 30f)))
        assertEquals(Gesture.Scroll(Offset(0f, -30f)), moved)
        machine.move(listOf(start))
        assertEquals(Gesture.ScrollEnd, machine.up(start, 10))
    }

    @Test
    fun `a touch that stops a fling does nothing else`() {
        machine.down(start, onHandle = false, stoppedFling = true)
        assertNull(machine.longPress())
        assertNull(machine.up(start, 0))
    }

    @Test
    fun `a long press cannot turn into a scroll`() {
        machine.down(start, onHandle = false, stoppedFling = false)
        assertEquals(Gesture.LongPress(start), machine.longPress())
        assertNull(machine.move(listOf(start + Offset(50f, 0f))))
        assertNull(machine.up(start, 0))
    }

    @Test
    fun `a finger that starts to scroll slowly is no long press and no tap`() {
        machine.down(start, onHandle = false, stoppedFling = false)
        machine.move(listOf(start + Offset(6f, 0f)))
        assertNull(machine.longPress())
        val moved = machine.move(listOf(start + Offset(20f, 0f)))
        assertEquals(Gesture.Scroll(Offset(-20f, 0f)), moved)
        machine.up(start, 0)

        machine.down(start, onHandle = false, stoppedFling = false)
        machine.move(listOf(start + Offset(6f, 0f)))
        machine.longPress()
        assertNull(machine.up(start, 0))
    }

    @Test
    fun `a touch the system takes over is no tap`() {
        machine.down(start, onHandle = false, stoppedFling = false)
        assertNull(machine.cancel())

        machine.down(start, onHandle = false, stoppedFling = false)
        machine.move(listOf(start + Offset(0f, 30f)))
        assertEquals(Gesture.ScrollEnd, machine.cancel())
    }

    @Test
    fun `a handle is dragged, not scrolled`() {
        machine.down(start, onHandle = true, stoppedFling = false)
        val to = start + Offset(40f, 0f)
        assertEquals(Gesture.HandleMove(to), machine.move(listOf(to)))
        assertEquals(Gesture.HandleEnd, machine.up(to, 0))
    }

    @Test
    fun `two fingers pinch`() {
        machine.down(start, onHandle = false, stoppedFling = false)
        machine.move(listOf(start, start + Offset(100f, 0f)))
        val gesture = machine.move(listOf(start, start + Offset(200f, 0f)))
        assertTrue(gesture is Gesture.Pinch && gesture.factor == 2f)
    }
}
