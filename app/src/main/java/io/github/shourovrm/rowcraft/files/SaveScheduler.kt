package io.github.shourovrm.rowcraft.files

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val AUTOSAVE_PAUSE_MS = 3_000L

/**
 * Decides when to write: the recovery copy at once after every finished edit, autosave after a
 * pause in editing or on leaving the app. A write never overlaps itself; requests made while it
 * runs become one more run. A write that has begun is finished even when the app is swiped away.
 * [updateRecovery] and [autosave] report their own failures.
 */
class SaveScheduler(
    private val scope: CoroutineScope,
    updateRecovery: suspend () -> Unit,
    autosave: suspend () -> Unit
) {
    private val recoveryRequests = requestsFor(updateRecovery)
    private val autosaveRequests = requestsFor(autosave)
    private var autosavePause: Job? = null

    fun edited() {
        recoveryNeeded()
        autosavePause?.cancel()
        autosavePause = scope.launch {
            delay(AUTOSAVE_PAUSE_MS)
            autosaveRequests.trySend(Unit)
        }
    }

    fun recoveryNeeded() {
        recoveryRequests.trySend(Unit)
    }

    fun leftApp() {
        autosavePause?.cancel()
        recoveryNeeded()
        autosaveRequests.trySend(Unit)
    }

    private fun requestsFor(write: suspend () -> Unit): Channel<Unit> {
        val requests = Channel<Unit>(Channel.CONFLATED)
        scope.launch {
            requests.consumeEach { withContext(NonCancellable) { write() } }
        }
        return requests
    }
}
