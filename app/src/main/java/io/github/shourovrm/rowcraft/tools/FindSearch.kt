package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.EngineException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the last search or replacement did. */
data class FindStatus(val message: Int, val first: Int = 0, val second: Int = 0)

private val notFound = FindStatus(R.string.tool_find_none)

/** The searches of an open find bar. */
class FindSearch(
    private val controller: WorkbookController,
    private val scope: CoroutineScope
) {
    var query by mutableStateOf(FindQuery())

    var status by mutableStateOf<FindStatus?>(null)
        private set

    fun step(forward: Boolean) {
        scope.launch { status = move(forward) }
    }

    /** Replaces the active cell when it matches, then goes on to the next one. */
    fun replace() {
        controller.entries.commit()
        controller.send(replaceCommand(query, all = false))
        step(forward = true)
    }

    fun replaceAll() {
        controller.entries.commit()
        scope.launch {
            status = try {
                val command = replaceCommand(query, all = true)
                val answer = controller.change { execute(command.id, command.params) }
                FindStatus(R.string.tool_find_replaced, parseReplaced(answer))
            } catch (expected: EngineException) {
                controller.report(expected.message.orEmpty())
                null
            }
        }
    }

    private suspend fun move(forward: Boolean): FindStatus {
        val hits = hits()
        val here = activeCell()
        val target = here?.let { neighbourHit(hits, it, forward) } ?: return notFound
        controller.change {
            if (target.sheet != here.sheet) activateSheet(target.sheet.toUInt())
            select(target.row.toUInt(), target.column.toUInt(), false)
        }
        controller.reveal()
        return FindStatus(R.string.tool_find_count, hits.indexOf(target) + 1, hits.size)
    }

    private fun activeCell(): Hit? = controller.state.value?.let {
        Hit(
            it.info.activeSheet.toInt(),
            it.selection.activeRow.toInt(),
            it.selection.activeCol.toInt()
        )
    }

    /** The engine reports "nothing found" as a failure. */
    private suspend fun hits(): List<Hit> = try {
        val command = findCommand(query)
        controller.query {
            hitsOf(parseFound(execute(command.id, command.params)), info().sheets)
        }
    } catch (expected: EngineException) {
        emptyList()
    }
}
