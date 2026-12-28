package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.EngineThreads
import io.github.shourovrm.rowcraft.document.FakeSession
import io.github.shourovrm.rowcraft.document.WorkbookController
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val HEADER = Offset(48f, 24f)

/** The middle of a cell on screen, at no scroll. */
private fun middleOf(row: Int, column: Int) = HEADER + Offset(column * 64f + 32f, row * 20f + 10f)

@OptIn(ExperimentalCoroutinesApi::class)
class GridGesturesTest {
    private val session = FakeSession()
    private val memory = GridMemory().also {
        it.block = testBlock()
        it.header = HEADER
        it.view = GridViewport(screen = Size(400f, 800f))
    }

    /** A finger on a grid showing [testBlock]. */
    private inner class Finger(val controller: WorkbookController) {
        private val machine = GestureMachine(TouchLimits(8f, 4f, 32f, 300))
        private val gestures = GridGestures(
            memory,
            Presses(controller, memory) {},
            Drags(controller, memory)
        ) {}
        private var time = 0L

        fun tap(at: Offset) {
            val touched = down(at)
            lift(at, touched)
        }

        fun swipe(from: Offset, to: Offset) {
            val touched = down(from)
            for (at in listOf((from + to) / 2f, to)) {
                machine.move(listOf(at))?.let { gestures.on(it, touched) }
            }
            lift(to, touched)
        }

        fun hold(at: Offset) {
            val touched = down(at)
            machine.longPress()?.let { gestures.on(it, touched) }
            lift(at, touched)
        }

        /** Long enough after the last touch not to make a double tap. */
        fun rest() {
            time += 1000
        }

        private fun down(at: Offset): Touched {
            val touched = gestures.down(controller, at)
            machine.down(at, touched is Touched.Handle, false)
            return touched
        }

        private fun lift(at: Offset, touched: Touched) {
            time += 10
            machine.up(at, time)?.let { gestures.on(it, touched) }
        }
    }

    private fun TestScope.finger(): Finger {
        val engine = StandardTestDispatcher(testScheduler)
        val main = CoroutineScope(
            backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)
        )
        val controller = WorkbookController(session, EngineThreads(engine, engine), main)
        controller.edit { }
        runCurrent()
        return Finger(controller)
    }

    private fun swipes(finger: Finger) {
        repeat(50) { turn ->
            val angle = turn * 2 * Math.PI / 50
            val way = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * 150f
            val from = middleOf(5 + turn % 20, turn % 5)
            finger.swipe(from, from + way)
            finger.rest()
        }
    }

    @Test
    fun `fifty swipes during an entry change neither the entry nor the selection`() = runTest {
        val finger = finger()
        val entry = CellEntry(0, 0, 0, "half typed")
        finger.controller.entries.type(entry)
        swipes(finger)
        runCurrent()
        assertEquals(entry, finger.controller.entries.open.value)
        assertEquals(0u, session.row)
        assertEquals(0u, session.column)
        assertTrue(session.cells.isEmpty())
        assertTrue(session.commands.isEmpty())
        assertFalse(memory.typing.wantsKeyboard)
    }

    @Test
    fun `swipes in view mode only scroll`() = runTest {
        val finger = finger()
        finger.swipe(middleOf(20, 2), middleOf(10, 2))
        runCurrent()
        assertTrue(memory.view.y > 0)
        assertEquals(0u, session.row)
        assertFalse(finger.controller.editing.value)
    }

    @Test
    fun `a tap selects a cell and starts no entry`() = runTest {
        val finger = finger()
        finger.tap(middleOf(2, 1))
        runCurrent()
        assertEquals(2u, session.row)
        assertEquals(1u, session.column)
        assertNull(finger.controller.entries.open.value)
        assertFalse(memory.typing.wantsKeyboard)
    }

    @Test
    fun `a tap beside the selection's handle selects the cell there`() = runTest {
        val finger = finger()
        val besideTheCorner = HEADER + Offset(68f, 24f)
        assertNotNull(memory.scene(finger.controller)?.handleAt(besideTheCorner))
        finger.tap(besideTheCorner)
        runCurrent()
        assertEquals(1u, session.row)
        assertEquals(1u, session.column)
    }

    @Test
    fun `a tap on another cell saves the entry and selects that cell`() = runTest {
        val finger = finger()
        finger.controller.entries.type(CellEntry(0, 0, 0, "5"))
        finger.tap(middleOf(2, 1))
        runCurrent()
        assertEquals("5", session.cells[Triple(0u, 0u, 0u)])
        assertEquals(2u, session.row)
        assertNull(finger.controller.entries.open.value)
    }

    @Test
    fun `a tap during a formula writes the cell's name, and another replaces it`() = runTest {
        val finger = finger()
        finger.controller.entries.type(CellEntry(0, 0, 0, "="))
        finger.tap(middleOf(2, 1))
        assertEquals("=B3", finger.controller.entries.open.value?.text)
        finger.rest()
        finger.tap(middleOf(3, 2))
        assertEquals("=C4", finger.controller.entries.open.value?.text)
        runCurrent()
        assertEquals(0u, session.row)
    }

    @Test
    fun `a double tap starts edit mode and asks for the keyboard`() = runTest {
        val finger = finger()
        finger.tap(middleOf(2, 1))
        finger.tap(middleOf(2, 1))
        runCurrent()
        assertTrue(finger.controller.editing.value)
        assertTrue(memory.typing.wantsKeyboard)
        assertNull(finger.controller.entries.open.value)
    }

    @Test
    fun `a long press in view mode shows a menu and changes nothing`() = runTest {
        val finger = finger()
        finger.hold(middleOf(2, 1))
        runCurrent()
        assertNotNull(memory.menu)
        assertEquals(0u, session.row)
        assertFalse(finger.controller.editing.value)
    }
}
