package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.document.FakeSession
import io.github.shourovrm.rowcraft.engine.ColumnKind
import io.github.shourovrm.rowcraft.engine.ColumnOutline
import io.github.shourovrm.rowcraft.engine.ColumnText
import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.engine.FormulaTrial
import io.github.shourovrm.rowcraft.engine.SheetOutline
import io.github.shourovrm.rowcraft.engine.TextChange
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

fun column(col: Int, heading: String, kind: ColumnKind = ColumnKind.TEXT) =
    ColumnOutline(col.toUInt(), ('A' + col % 26).toString(), heading, kind, emptyList())

fun sheet(name: String, active: Boolean, columns: List<ColumnOutline>) =
    SheetOutline(name, active, 0u, 1u, 9u, columns)

class PanelSession : FakeSession() {
    var texts = emptyList<ColumnText>()

    /** What each formula gives; one that is missing is refused. */
    val trials = mutableMapOf<String, FormulaTrial>()
    var replaced = emptyList<TextChange>()

    override fun columnTexts(col: UInt, headingRow: UInt?) = texts

    override fun tryFormula(formula: String, row: UInt, col: UInt, format: String): FormulaTrial =
        trials[formula] ?: throw EngineException.Command("No such function")

    override fun replaceColumnTexts(col: UInt, headingRow: UInt?, changes: List<TextChange>): UInt {
        replaced = changes
        revision++
        return changes.size.toUInt()
    }
}

class FakeClient : AiClient {
    override val provider = AiProvider.OPENAI
    override val model = AiModel("m", "M")
    val requests = mutableListOf<AiRequest>()

    /** The next answers; when none is left, the request never ends. */
    val answers = ArrayDeque<String>()
    var failure: AiFailure? = null

    override fun answer(request: AiRequest): Flow<String> = flow {
        requests += request
        failure?.let { throw AiException(it, "failed") }
        val next = answers.removeFirstOrNull() ?: awaitCancellation()
        emit(next.take(3))
        emit(next.drop(3))
    }
}

class FakePrivacy : AiPrivacy {
    override var blocked = false
    private val private = mutableMapOf<String, Set<String>>()

    override fun privateColumns(sheet: String): Set<String> = private[sheet].orEmpty()

    override fun setPrivate(sheet: String, column: String, private: Boolean) {
        val columns = privateColumns(sheet)
        this.private[sheet] = if (private) columns + column else columns - column
    }
}
