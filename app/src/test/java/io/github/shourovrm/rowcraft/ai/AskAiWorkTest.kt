package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.EngineThreads
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.ColumnKind
import io.github.shourovrm.rowcraft.engine.ColumnText
import io.github.shourovrm.rowcraft.engine.FormulaTrial
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SUM = "FORMULA: =SUM(B2:B9)\nFORMAT: 0.00\nNOTE: Adds."

@OptIn(ExperimentalCoroutinesApi::class)
class AskAiWorkTest {
    private val client = FakeClient()
    private val privacy = FakePrivacy()
    private val session = PanelSession().apply {
        outlines = listOf(
            sheet("Sheet1", true, listOf(column(0, "City"), column(1, "Pay", ColumnKind.NUMBER)))
        )
        trials["=SUM(B2:B9)"] = FormulaTrial("12.00", false, false)
    }
    private lateinit var controller: WorkbookController

    private fun TestScope.open(editing: Boolean = true): AskAiWork {
        val engine = StandardTestDispatcher(testScheduler)
        val main = CoroutineScope(
            backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)
        )
        controller = WorkbookController(session, EngineThreads(engine, engine), main)
        if (editing) controller.startEditing()
        val preferences = MutableStateFlow(AiPreferences())
        val work = AskAiWork(controller, { client }, preferences, privacy, main)
        work.open()
        runCurrent()
        return work
    }

    private fun AskAiWork.now() = state.value!!

    private fun AskAiWork.result() = (now().phase as AiPhase.Answered).result

    private fun TestScope.send(work: AskAiWork, answer: String, request: String = "total") {
        client.answers += answer
        work.send(request)
        runCurrent()
    }

    @Test
    fun `a formula is tried, then inserted with its format`() = runTest {
        val work = open()
        send(work, SUM)
        val result = work.result() as AiResult.Formula
        assertEquals("12.00", result.trial?.text)
        assertEquals("Adds.", result.note)
        assertTrue(work.now().canChange)
        work.apply()
        runCurrent()
        assertNull(work.state.value)
        assertEquals(
            listOf(
                "cell.set" to "{\"cell\":\"A1\",\"input\":\"=SUM(B2:B9)\"}",
                "home.numberFormat" to "{\"range\":\"A1\",\"code\":\"0.00\"}"
            ),
            session.commands
        )
    }

    @Test
    fun `a refused formula is not inserted and goes along with the next request`() = runTest {
        val work = open()
        send(work, "FORMULA: =NOPE()")
        val result = work.result() as AiResult.Formula
        assertEquals("No such function", result.problem)
        work.apply()
        runCurrent()
        assertTrue(session.commands.isEmpty())
        send(work, SUM)
        val message = client.requests.last().messages.single().text
        assertTrue("Earlier formula: =NOPE()\nProblem with it: No such function" in message)
    }

    @Test
    fun `a formula that uses its own cell shows its result but is not inserted`() = runTest {
        session.trials["=SUM(A1:A9)"] = FormulaTrial("12.00", isError = false, circular = true)
        val work = open()
        send(work, "FORMULA: =SUM(A1:A9)")
        assertEquals("12.00", (work.result() as AiResult.Formula).trial?.text)
        assertFalse(work.now().canChange)
        work.apply()
        runCurrent()
        assertTrue(session.commands.isEmpty())
    }

    @Test
    fun `an unreadable answer and a failed request say so`() = runTest {
        val work = open()
        send(work, "It is 12.")
        assertEquals(
            AiPhase.Failed(AiFailure.FAILED, R.string.askai_unreadable),
            work.now().phase
        )
        client.failure = AiFailure.OFFLINE
        send(work, SUM)
        assertEquals(AiPhase.Failed(AiFailure.OFFLINE, R.string.askai_offline), work.now().phase)
    }

    @Test
    fun `a change to the workbook turns Insert off`() = runTest {
        val work = open()
        send(work, SUM)
        controller.run("edit.undo")
        runCurrent()
        assertFalse(work.now().canChange)
        session.commands.clear()
        work.apply()
        runCurrent()
        assertTrue(session.commands.isEmpty())
    }

    @Test
    fun `view mode offers explain and ask and never inserts`() = runTest {
        session.cells[Triple(0u, 0u, 0u)] = "=SUM(B2:B9)"
        val work = open(editing = false)
        assertEquals(listOf(AiTask.EXPLAIN, AiTask.ASK), offeredTasks(false, work.now().cell))
        work.choose(AiTask.ASK)
        send(work, SUM)
        assertFalse(work.now().canChange)
        work.choose(AiTask.FORMULA)
        assertFalse(work.now().canSend("total"))
    }

    @Test
    fun `an explanation is sent the formula and error without private headings`() = runTest {
        session.cells[Triple(0u, 0u, 0u)] = "=Table1[Pay]/0"
        session.trials["=Table1[Pay]/0"] = FormulaTrial("#DIV/0!", true, false)
        privacy.setPrivate("Sheet1", "Pay", true)
        val work = open()
        work.choose(AiTask.EXPLAIN)
        send(work, "NOTE: [PRIVATE 1] is divided by zero.", request = "")
        val message = client.requests.single().messages.single().text
        assertFalse("Pay" in message)
        assertTrue("Formula of A1: =Table1[[PRIVATE 1]]/0\nIt shows the error #DIV/0!" in message)
        assertTrue("B Private column [PRIVATE 1] (number)" in message)
        assertEquals(AiResult.Note("Pay is divided by zero."), work.result())
    }

    @Test
    fun `what is sent can be seen before anything is sent`() = runTest {
        val work = open()
        work.see("call 01712345678")
        runCurrent()
        val sent = work.now().sent!!
        assertEquals(AI_INSTRUCTIONS, sent.instructions)
        assertTrue("Request: call [PHONE 1]" in sent.messages.single().text)
        assertTrue(client.requests.isEmpty())
    }

    @Test
    fun `tidy lists the changes, warns about digits and applies the chosen ones`() = runTest {
        session.texts = listOf(
            ColumnText("Dahka", 2u),
            ColumnText("Road 5", 1u),
            ColumnText("Bogura", 1u),
            ColumnText("x".repeat(201), 1u)
        )
        val work = open()
        work.choose(AiTask.TIDY)
        assertEquals(AiTidyColumn(3, 1, false), work.now().tidy)
        send(work, "1: Dhaka\n2: Road 6\n3: Bogura\n9: Sylhet")
        val result = work.result() as AiResult.Tidy
        assertEquals(
            listOf(
                AiChange("Dahka", "Dhaka", 2u, false),
                AiChange("Road 5", "Road 6", 1u, true)
            ),
            result.changes
        )
        work.apply(setOf(0))
        runCurrent()
        assertEquals("Dahka" to "Dhaka", session.replaced.single().let { it.from to it.to })
    }

    @Test
    fun `a private column is not tidied`() = runTest {
        session.texts = listOf(ColumnText("Dahka", 2u))
        val work = open()
        work.choose(AiTask.TIDY)
        work.setPrivate(work.now().columns.first(), true)
        assertTrue(work.now().tidy.private)
        assertFalse(work.now().canSend("fix"))
    }

    @Test
    fun `every request about the sheet says what is selected`() = runTest {
        val work = open()
        for (task in listOf(AiTask.FORMULA, AiTask.ASK)) {
            work.choose(task)
            send(work, SUM, "sum this column")
            val message = client.requests.last().messages.single().text
            assertTrue("selected A1 on the active sheet" in message)
            assertTrue("\"this column\" means column A" in message)
        }
    }

    @Test
    fun `a question may be answered in words`() = runTest {
        val work = open()
        work.choose(AiTask.ASK)
        send(work, "NOTE: The sum leaves out row 9.", "is the sum right?")
        assertEquals(AiResult.Note("The sum leaves out row 9."), work.result())
    }

    @Test
    fun `stop and close end the request`() = runTest {
        val work = open()
        work.send("total")
        runCurrent()
        work.stop()
        client.answers += SUM
        runCurrent()
        assertEquals(AiPhase.Choosing, work.now().phase)
        work.send("total")
        work.close()
        runCurrent()
        assertNull(work.state.value)
    }

    @Test
    fun `a blocked workbook sends nothing`() = runTest {
        val work = open()
        work.setBlocked(true)
        work.send("total")
        runCurrent()
        assertTrue(privacy.blocked)
        assertTrue(client.requests.isEmpty())
    }
}
