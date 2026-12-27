package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.CommentItem
import io.github.shourovrm.rowcraft.engine.CommentView

@Composable
fun CommentsSheet(controller: WorkbookController, close: () -> Unit) {
    val active = engineValue<CommentView?>(controller, null) { comment() }
    val all = engineValue(controller, emptyList<CommentItem>()) { comments() }
    val editing by controller.editing.collectAsStateWithLifecycle()
    SheetFrame(R.string.tool_comments, close) {
        if (active != null) {
            CommentThread(active)
            if (editing) ThreadActions(controller, active)
        } else if (editing) {
            NewComment(controller)
        }
        HorizontalDivider()
        for (item in all) {
            CommentRow(item) {
                controller.edit { select(item.row, item.col, false) }
                controller.reveal()
            }
        }
    }
}

@Composable
private fun CommentThread(comment: CommentView) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(comment.author, style = MaterialTheme.typography.titleSmall)
        Text(comment.text)
        for (reply in comment.replies) {
            Text(reply.author, style = MaterialTheme.typography.titleSmall)
            Text(reply.text)
        }
        if (comment.resolved) Text(stringResource(R.string.tool_resolved))
    }
}

@Composable
private fun ThreadActions(controller: WorkbookController, comment: CommentView) {
    var reply by remember { mutableStateOf("") }
    if (comment.threaded) {
        SheetField(R.string.tool_reply, reply) { reply = it }
        ConfirmButton(R.string.tool_reply, reply.isNotBlank()) {
            controller.send(command("review.replyComment", "text" to reply.trim()))
            reply = ""
        }
    }
    Row(Modifier.padding(horizontal = 4.dp)) {
        if (comment.threaded) {
            val label =
                if (comment.resolved) R.string.tool_reopen else R.string.tool_resolve
            SheetAction(label) {
                controller.send(
                    command("review.resolveComment", "resolved" to !comment.resolved)
                )
            }
        }
        SheetAction(R.string.tool_delete) { controller.send(Command("review.deleteComment")) }
    }
}

@Composable
private fun NewComment(controller: WorkbookController) {
    var text by remember { mutableStateOf("") }
    var id by remember { mutableStateOf("review.newComment") }
    ChoiceChips(
        listOf(
            "review.newComment" to R.string.tool_comment,
            "review.newNote" to R.string.tool_note
        ),
        id
    ) { id = it }
    SheetField(R.string.tool_text, text) { text = it }
    ConfirmButton(R.string.tool_add, text.isNotBlank()) {
        controller.send(command(id, "text" to text.trim()))
        text = ""
    }
}

@Composable
private fun CommentRow(item: CommentItem, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text("${item.cell} · ${item.author}", style = MaterialTheme.typography.titleSmall)
        Text(item.text)
    }
}
