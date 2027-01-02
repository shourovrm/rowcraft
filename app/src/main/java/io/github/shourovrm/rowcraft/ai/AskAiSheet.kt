package io.github.shourovrm.rowcraft.ai

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.settings.title
import io.github.shourovrm.rowcraft.tools.ChoiceChips
import io.github.shourovrm.rowcraft.tools.ConfirmButton
import io.github.shourovrm.rowcraft.tools.SheetAction
import io.github.shourovrm.rowcraft.tools.SheetField
import io.github.shourovrm.rowcraft.tools.SheetFrame

/** The Ask AI panel, shown while [askAi] has a state. */
@Composable
fun AskAiSheet(askAi: AskAi, openSettings: () -> Unit) {
    val state = askAi.state.collectAsStateWithLifecycle().value ?: return
    SheetFrame(R.string.askai_title, askAi::close) {
        when {
            state.blocked -> Blocked(askAi)
            state.provider == null -> ConnectFirst {
                // The panel is opened afresh afterwards, with the account that is then there.
                askAi.close()
                openSettings()
            }
            else -> Panel(askAi, state, stringResource(state.provider.title))
        }
    }
}

@Composable
private fun ConnectFirst(connect: () -> Unit) {
    PanelText(stringResource(R.string.askai_no_account))
    ConfirmButton(R.string.askai_open_settings, onClick = connect)
}

@Composable
private fun Panel(askAi: AskAi, state: AskAiState, company: String) {
    var request by rememberSaveable { mutableStateOf("") }
    PanelText(stringResource(R.string.askai_cell, state.cell.name))
    val tasks = offeredTasks(state.editing, state.cell).map { it to taskLabel(it) }
    ChoiceChips(tasks, state.task, askAi::choose)
    if (state.task == AiTask.TIDY) {
        TidyNotice(state.tidy, company)
    } else {
        PanelText(stringResource(R.string.askai_sends, company))
    }
    SheetField(requestLabel(state.task), request) { request = it }
    if (state.phase == AiPhase.Working) {
        Working(askAi::stop)
    } else {
        ConfirmButton(R.string.askai_send, state.canSend(request)) { askAi.send(request) }
    }
    Answer(askAi, state)
    SentSection(state.sent, { askAi.see(request) }, { askAi.see(null) })
    PrivateColumns(state.columns, askAi::setPrivate)
    NeverSwitch(blocked = false, askAi::setBlocked)
}

@Composable
private fun TidyNotice(tidy: AiTidyColumn, company: String) {
    if (tidy.private) {
        PanelText(stringResource(R.string.askai_tidy_private))
        return
    }
    PanelText(pluralStringResource(R.plurals.askai_tidy_sends, tidy.texts, tidy.texts, company))
    if (tidy.leftOut > 0) {
        PanelText(pluralStringResource(R.plurals.askai_tidy_left_out, tidy.leftOut, tidy.leftOut))
    }
}

@Composable
private fun Working(stop: () -> Unit) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator()
        Text(
            stringResource(R.string.askai_working),
            Modifier.padding(start = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    SheetAction(R.string.askai_stop, stop)
}

@Composable
internal fun PanelText(text: String) {
    Text(
        text,
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium
    )
}

private fun taskLabel(task: AiTask): Int = when (task) {
    AiTask.FORMULA -> R.string.askai_task_formula
    AiTask.EXPLAIN -> R.string.askai_task_explain
    AiTask.ASK -> R.string.askai_task_ask
    AiTask.TIDY -> R.string.askai_task_tidy
}

private fun requestLabel(task: AiTask): Int = when (task) {
    AiTask.FORMULA -> R.string.askai_hint_formula
    AiTask.EXPLAIN -> R.string.askai_hint_explain
    AiTask.ASK -> R.string.askai_hint_ask
    AiTask.TIDY -> R.string.askai_hint_tidy
}
