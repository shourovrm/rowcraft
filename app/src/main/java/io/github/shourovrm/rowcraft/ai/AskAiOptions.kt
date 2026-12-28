package io.github.shourovrm.rowcraft.ai

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.tools.SheetAction
import io.github.shourovrm.rowcraft.tools.SheetSection
import io.github.shourovrm.rowcraft.tools.SwitchRow

/** The exact system prompt and message, after hiding. */
@Composable
internal fun SentSection(sent: AiRequest?, see: () -> Unit, putAway: () -> Unit) {
    if (sent == null) {
        SheetAction(R.string.askai_see_sent, see)
        return
    }
    SheetSection(R.string.askai_sent_instructions)
    PanelText(sent.instructions)
    SheetSection(R.string.askai_sent_message)
    for (message in sent.messages) PanelText(message.text)
    SheetAction(R.string.askai_hide_sent, putAway)
}

/** Optional, so it starts closed. */
@Composable
internal fun PrivateColumns(columns: List<AiColumn>, setPrivate: (AiColumn, Boolean) -> Unit) {
    if (columns.isEmpty()) return
    var open by rememberSaveable { mutableStateOf(false) }
    SheetAction(R.string.askai_private_columns) { open = !open }
    if (!open) return
    PanelText(stringResource(R.string.askai_private_explained))
    for (column in columns) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(column.private, role = Role.Checkbox) { setPrivate(column, it) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = column.private, onCheckedChange = null)
            Text(column.label, Modifier.padding(start = 12.dp))
        }
    }
}

@Composable
internal fun NeverSwitch(blocked: Boolean, change: (Boolean) -> Unit) {
    SwitchRow(R.string.askai_never, blocked, change)
}

/** Shown in place of everything else once the user has said never. */
@Composable
internal fun Blocked(askAi: AskAi) {
    PanelText(stringResource(R.string.askai_blocked))
    NeverSwitch(blocked = true, askAi::setBlocked)
}
