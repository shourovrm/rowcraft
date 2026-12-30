package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.EngineException
import kotlinx.coroutines.flow.StateFlow

/**
 * The requests made while the panel is open. What the user wants hidden is replaced by labels in
 * everything sent, and put back in everything answered.
 */
internal class AiConversation(
    val reading: AiReading,
    private val controller: WorkbookController,
    private val preferences: StateFlow<AiPreferences>,
    private val privacy: AiPrivacy
) {
    private val hider = Hider()

    /** The last formula that could not be entered, sent along with the next request. */
    private var refused: AiResult.Formula? = null

    /** Exactly what sending [words] sends. */
    suspend fun request(task: AiTask, words: String): AiRequest {
        val material = if (task == AiTask.TIDY) columnMaterial() else sheetMaterial(task)
        val taskOnly = taskSentence(task, reading.cell.name)
        val sentence =
            if (task == AiTask.TIDY) taskOnly else "$taskOnly ${selectionSentence(reading.cell)}"
        val message = userMessage(sentence, hide(words), material)
        return AiRequest(AI_INSTRUCTIONS, listOf(AiMessage(fromUser = true, message)))
    }

    suspend fun ask(client: AiClient?, task: AiTask, words: String): AiPhase {
        if (client == null) return failed(AiFailure.NOT_CONNECTED)
        return try {
            answered(client, task, words)
        } catch (e: AiException) {
            failed(e.failure)
        }
    }

    private suspend fun answered(client: AiClient, task: AiTask, words: String): AiPhase {
        val sentAt = controller.query { info().revision }
        val answer = StringBuilder()
        client.answer(request(task, words)).collect { answer.append(it) }
        val result = if (task == AiTask.TIDY) {
            tidied(answer.toString())
        } else {
            formula(task, answer.toString())
        }
        return result?.let { AiPhase.Answered(it, sentAt) }
            ?: AiPhase.Failed(AiFailure.FAILED, R.string.askai_unreadable)
    }

    private fun hide(text: String): String =
        hider.hide(text, preferences.value, reading.privateHeadings(privacy))

    private suspend fun sheetMaterial(task: AiTask): String {
        val outline = outlineText(reading.outlines, privacy::privateColumns, ::hide)
        val lines = mutableListOf(outline)
        val cell = reading.cell
        if (task == AiTask.EXPLAIN) {
            lines += "Formula of ${cell.name}: ${hide(cell.formula)}"
            val tried = tryOut(cell.formula, null)
            if (tried.trial?.isError == true) lines += "It shows the error ${tried.trial.text}"
            if (tried.trial == null) lines += "Problem with it: ${hide(tried.problem)}"
        }
        refused?.let {
            lines += "Earlier formula: ${hide(it.formula)}"
            lines += "Problem with it: ${hide(it.problem)}"
        }
        return lines.joinToString("\n")
    }

    private fun columnMaterial(): String {
        val column = columnLine(reading.column, private = false, ::hide)
        val texts = reading.tidyTexts
            .mapIndexed { index, text -> "${index + 1}: ${hide(text.text)}" }
        return (listOf("Column $column") + texts).joinToString("\n")
    }

    private suspend fun formula(task: AiTask, answer: String): AiResult? =
        when (val reply = readReply(answer)) {
            null -> null
            is AiReply.Cannot -> AiResult.Note(hider.restore(reply.reason))
            is AiReply.Lines -> fromLines(task, reply)
        }

    /** Only an explanation and an answer about the sheet itself may come without a formula. */
    private suspend fun fromLines(task: AiTask, lines: AiReply.Lines): AiResult? {
        val note = hider.restore(lines.note)
        val formula = lines.formula?.let(hider::restore)
        if (formula == null) return AiResult.Note(note).takeIf { task != AiTask.FORMULA }
        val tried = tryOut(formula, lines.format).copy(note = note)
        refused = tried.takeIf { it.trial == null }
        return tried
    }

    private suspend fun tryOut(formula: String, format: String?): AiResult.Formula = try {
        val cell = reading.cell
        val trial = controller.query {
            tryFormula(formula, cell.row, cell.col, format ?: "General")
        }
        AiResult.Formula(formula, format, "", trial)
    } catch (e: EngineException) {
        AiResult.Formula(formula, format, "", null, e.message.orEmpty())
    }

    private fun tidied(answer: String): AiResult? {
        val numbered = readNumbered(answer) ?: return null
        val changes = reading.tidyTexts.mapIndexedNotNull { index, text ->
            val to = numbered[index + 1]?.let { hider.restore(it) }
            if (to.isNullOrEmpty() || to == text.text) return@mapIndexedNotNull null
            AiChange(text.text, to, text.cells, digits(text.text) != digits(to))
        }
        return AiResult.Tidy(reading.headingRow, changes)
    }
}

/** The digits' values, so that Bangla and western digits compare alike. */
private fun digits(text: String): List<Int> = text.filter { it.isDigit() }.map { it.digitToInt() }

private fun failed(failure: AiFailure) = AiPhase.Failed(failure, failureMessage(failure))

private fun failureMessage(failure: AiFailure): Int = when (failure) {
    AiFailure.NOT_CONNECTED -> R.string.askai_no_account
    AiFailure.OFFLINE -> R.string.askai_offline
    AiFailure.BAD_KEY -> R.string.askai_bad_key
    AiFailure.LIMIT_REACHED -> R.string.askai_limit
    AiFailure.TOO_LONG -> R.string.askai_too_long
    AiFailure.CUT_SHORT -> R.string.askai_cut_short
    AiFailure.FAILED -> R.string.askai_failed
}
