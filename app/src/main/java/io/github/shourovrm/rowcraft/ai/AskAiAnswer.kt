package io.github.shourovrm.rowcraft.ai

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.engine.FormulaTrial
import io.github.shourovrm.rowcraft.tools.ConfirmButton
import io.github.shourovrm.rowcraft.tools.SheetAction

@Composable
internal fun Answer(askAi: AskAi, state: AskAiState) {
    when (val phase = state.phase) {
        AiPhase.Choosing, AiPhase.Working -> Unit
        is AiPhase.Failed -> ErrorText(stringResource(phase.message))
        is AiPhase.Answered -> {
            if (state.editing && state.outdated) {
                PanelText(stringResource(R.string.askai_changed))
            }
            when (val result = phase.result) {
                is AiResult.Note -> {
                    PanelText(result.text)
                    CopyAction(result.text)
                }
                is AiResult.Formula -> FormulaAnswer(result, state) { askAi.apply() }
                is AiResult.Tidy -> TidyAnswer(result, state.canChange, askAi::apply)
            }
        }
    }
}

@Composable
private fun FormulaAnswer(result: AiResult.Formula, state: AskAiState, insert: () -> Unit) {
    PanelText(result.formula)
    val trial = result.trial
    if (trial == null) {
        ErrorText(stringResource(R.string.askai_formula_refused, result.problem))
    } else {
        val label = if (trial.isError) R.string.askai_result_error else R.string.askai_result
        PanelText(stringResource(label, trial.text))
    }
    if (result.note.isNotEmpty()) PanelText(result.note)
    // A refused formula is not offered: pasting it would get around the refusal.
    if (trial != null) CopyAction(result.formula)
    if (state.editing && trial != null) Insert(trial, state, insert)
}

@Composable
private fun CopyAction(text: String) {
    val context = LocalContext.current
    SheetAction(R.string.askai_copy) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("RowCraft", text))
    }
}

@Composable
private fun Insert(trial: FormulaTrial, state: AskAiState, insert: () -> Unit) {
    val cell = state.cell
    if (trial.circular) {
        ErrorText(stringResource(R.string.askai_circular, cell.name))
        return
    }
    if (cell.filled) PanelText(stringResource(R.string.askai_replaces, cell.name))
    val label = if (cell.filled) R.string.askai_replace else R.string.askai_insert
    ConfirmButton(label, state.canChange, insert)
}

@Composable
private fun TidyAnswer(result: AiResult.Tidy, canChange: Boolean, apply: (Set<Int>) -> Unit) {
    if (result.changes.isEmpty()) {
        PanelText(stringResource(R.string.askai_nothing_to_change))
        return
    }
    var chosen by remember(result) { mutableStateOf(result.changes.indices.toSet()) }
    for ((index, change) in result.changes.withIndex()) {
        ChangeRow(change, index in chosen) { on ->
            chosen = if (on) chosen + index else chosen - index
        }
    }
    ConfirmButton(R.string.askai_apply, canChange && chosen.isNotEmpty()) { apply(chosen) }
}

@Composable
private fun ChangeRow(change: AiChange, chosen: Boolean, choose: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(chosen, role = Role.Checkbox, onValueChange = choose)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = chosen, onCheckedChange = null)
        Column(Modifier.padding(start = 12.dp)) {
            val cells = change.cells.toInt()
            val count = pluralStringResource(R.plurals.askai_cells, cells, cells)
            Text(stringResource(R.string.askai_change, change.from, change.to, count))
            if (change.digitsDiffer) {
                Text(
                    stringResource(R.string.askai_digits_differ),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        color = MaterialTheme.colorScheme.error
    )
}
