package io.github.shourovrm.rowcraft.files

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SaveSchedulerTest {
    private var recoveries = 0
    private var autosaves = 0

    private fun TestScope.scheduler() =
        SaveScheduler(backgroundScope, { recoveries++ }, { autosaves++ })

    private fun TestScope.pass(milliseconds: Long) {
        advanceTimeBy(milliseconds)
        runCurrent()
    }

    @Test
    fun `the recovery copy follows an edit at once and autosave a pause`() = runTest {
        val scheduler = scheduler()
        scheduler.edited()
        runCurrent()
        assertEquals(1, recoveries)
        pass(AUTOSAVE_PAUSE_MS - 1)
        assertEquals(0, autosaves)
        pass(1)
        assertEquals(1, autosaves)
    }

    @Test
    fun `autosave waits while editing goes on`() = runTest {
        val scheduler = scheduler()
        repeat(10) {
            scheduler.edited()
            pass(1_000)
        }
        assertEquals(10, recoveries)
        assertEquals(0, autosaves)
    }

    @Test
    fun `leaving the app writes at once and only once`() = runTest {
        val scheduler = scheduler()
        scheduler.edited()
        runCurrent()
        scheduler.leftApp()
        runCurrent()
        assertEquals(2, recoveries)
        assertEquals(1, autosaves)
        pass(5_000)
        assertEquals(1, autosaves)
    }

    @Test
    fun `requests during a slow write become one more run`() = runTest {
        val slow = CompletableDeferred<Unit>()
        var started = 0
        val scheduler = SaveScheduler(
            backgroundScope,
            updateRecovery = {
                started++
                slow.await()
            },
            autosave = {}
        )
        repeat(4) {
            scheduler.edited()
            runCurrent()
        }
        assertEquals(1, started)
        slow.complete(Unit)
        runCurrent()
        assertEquals(2, started)
    }
}
