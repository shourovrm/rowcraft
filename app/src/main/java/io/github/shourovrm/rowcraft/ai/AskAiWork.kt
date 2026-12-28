package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.EngineException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * [AskAi] on the open workbook. It lives as long as [scope], so an answer goes on while the screen
 * is made again.
 */
class AskAiWork(
    private val controller: WorkbookController,
    private val client: () -> AiClient?,
    private val preferences: StateFlow<AiPreferences>,
    private val privacy: AiPrivacy,
    private val scope: CoroutineScope
) : AskAi {
    private val _state = MutableStateFlow<AskAiState?>(null)
    override val state: StateFlow<AskAiState?> = _state.asStateFlow()

    /** Null while the panel is closed. */
    private var conversation: AiConversation? = null

    /** The one piece of work under way. */
    private var job: Job? = null

    init {
        scope.launch {
            controller.state.collect { workbook ->
                val revision = workbook?.info?.revision ?: return@collect
                _state.update { it?.copy(revision = revision) }
            }
        }
    }

    override fun open() {
        close()
        val committing = controller.entries.commit()
        job = scope.launch {
            committing?.join()
            val reading = controller.query { readForAi() }
            conversation = AiConversation(reading, controller, preferences, privacy)
            val editing = controller.editing.value
            _state.value = AskAiState(
                cell = reading.cell,
                editing = editing,
                provider = client()?.provider,
                blocked = privacy.blocked,
                task = offeredTasks(editing, reading.cell).first(),
                columns = reading.columns(privacy),
                tidy = reading.tidyColumn(privacy),
                revision = reading.revision
            )
        }
    }

    override fun close() {
        job?.cancel()
        conversation = null
        _state.value = null
    }

    override fun choose(task: AiTask) {
        job?.cancel()
        _state.update { it?.copy(task = task, phase = AiPhase.Choosing, sent = null) }
    }

    override fun see(request: String?) {
        val now = _state.value ?: return
        val open = conversation ?: return
        scope.launch {
            val sent = request?.let { open.request(now.task, it) }
            _state.update { it?.copy(sent = sent) }
        }
    }

    override fun send(request: String) {
        val now = _state.value
            ?.takeIf { it.phase != AiPhase.Working && it.canSend(request) } ?: return
        val open = conversation ?: return
        _state.value = now.copy(phase = AiPhase.Working, sent = null)
        job = scope.launch {
            val phase = open.ask(client(), now.task, request)
            _state.update { it?.copy(phase = phase) }
        }
    }

    override fun stop() {
        job?.cancel()
        _state.update { it?.copy(phase = AiPhase.Choosing) }
    }

    override fun apply(chosen: Set<Int>) {
        val now = _state.value?.takeIf { it.canChange } ?: return
        val answered = now.phase as AiPhase.Answered
        close()
        scope.launch {
            try {
                controller.change { putAnswer(now.cell, answered, chosen) }
            } catch (e: EngineException) {
                controller.report(e.message.orEmpty())
            }
        }
    }

    override fun setPrivate(column: AiColumn, private: Boolean) {
        val open = conversation ?: return
        privacy.setPrivate(column.sheet, column.key, private)
        _state.update {
            it?.copy(
                columns = open.reading.columns(privacy),
                tidy = open.reading.tidyColumn(privacy),
                sent = null
            )
        }
    }

    override fun setBlocked(blocked: Boolean) {
        privacy.blocked = blocked
        stop()
        _state.update { it?.copy(blocked = blocked, sent = null) }
    }
}
