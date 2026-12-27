package io.github.shourovrm.rowcraft.document

import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.engine.EntryAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CellEntriesTest {
    private val session = FakeSession()

    private fun TestScope.controller(): WorkbookController {
        val engine = StandardTestDispatcher(testScheduler)
        val main =
            CoroutineScope(
                backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)
            )
        return WorkbookController(session, EngineThreads(engine, engine), main)
    }

    @Test
    fun `an entry goes into its cell and the selection moves`() = runTest {
        val controller = controller()
        controller.entries.type(CellEntry(0, 2, 1, "5"))
        controller.entries.commit(AfterEntry.DOWN)
        runCurrent()
        assertEquals("5", session.cells[Triple(0u, 2u, 1u)])
        assertEquals(3u, controller.state.value?.selection?.activeRow)
        assertNull(controller.entries.open.value)
        assertNull(controller.entries.toKeep.value)
    }

    @Test
    fun `an entry on its way into the cell is still kept`() = runTest {
        val controller = controller()
        val entry = CellEntry(0, 0, 0, "5")
        controller.entries.type(entry)
        controller.entries.commit()
        assertNull(controller.entries.open.value)
        assertEquals(entry, controller.entries.toKeep.value)
    }

    @Test
    fun `a formula finished on another sheet goes into its own cell`() = runTest {
        val controller = controller()
        controller.entries.type(CellEntry(0, 4, 0, "=Sheet2!A1"))
        controller.edit { activateSheet(1u) }
        controller.entries.commit()
        runCurrent()
        assertEquals("=Sheet2!A1", session.cells[Triple(0u, 4u, 0u)])
    }

    @Test
    fun `an entry the engine refuses opens again`() = runTest {
        val controller = controller()
        val entry = CellEntry(0, 0, 0, "=SUM(")
        session.failure = EngineException.Command("A bracket is missing.")
        controller.entries.type(entry)
        controller.entries.commit()
        runCurrent()
        assertEquals(entry, controller.entries.open.value)
        assertEquals(entry, controller.entries.toKeep.value)
    }

    @Test
    fun `a refused entry does not replace one begun meanwhile`() = runTest {
        val controller = controller()
        session.failure = EngineException.Command("no")
        controller.entries.type(CellEntry(0, 0, 0, "=("))
        controller.entries.commit()
        val next = CellEntry(0, 1, 0, "2")
        controller.entries.type(next)
        runCurrent()
        assertEquals(next, controller.entries.open.value)
    }

    @Test
    fun `data validation keeps the entry open until its warning is accepted`() = runTest {
        val controller = controller()
        session.alert = EntryAlert("warning", "Not in the list", "Use it anyway?")
        var refused: RefusedEntry? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            refused = controller.entries.refusals.first()
        }
        controller.entries.type(CellEntry(0, 0, 0, "Maybe"))
        controller.entries.commit(AfterEntry.RIGHT)
        runCurrent()
        assertEquals(AfterEntry.RIGHT, refused?.then)
        assertTrue(session.cells.isEmpty())

        controller.entries.commit(AfterEntry.RIGHT, warned = true)
        runCurrent()
        assertEquals("Maybe", session.cells[Triple(0u, 0u, 0u)])
    }
}
