package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

private val outsideSchemes = listOf("http://", "https://", "mailto:")

/** Whether a link leaves the workbook for another app. */
fun leavesWorkbook(target: String): Boolean =
    outsideSchemes.any { target.startsWith(it, ignoreCase = true) }

fun linkCommand(target: String, text: String): Command = command(
    "insert.link",
    "target" to target.trim(),
    "text" to text.trim().ifEmpty { null }
)

fun removeLinkCommand(target: String): Command =
    command("insert.link", "target" to target, "remove" to true)

@Composable
fun LinkSheet(controller: WorkbookController, close: () -> Unit) {
    val current = engineValue<String?>(controller, null) { link() }
    val editing by controller.editing.collectAsStateWithLifecycle()
    SheetFrame(R.string.tool_link, close) {
        current?.let { target ->
            Text(target, Modifier.padding(horizontal = 16.dp))
            val open = linkOpener(controller)
            SheetAction(R.string.tool_open) {
                open(target)
                close()
            }
        }
        if (!editing) return@SheetFrame
        LinkForm(controller, current, close)
    }
}

/** Follows a link to another app or to its place in the workbook. */
@Composable
fun linkOpener(controller: WorkbookController): (String) -> Unit {
    val uris = LocalUriHandler.current
    val failed = stringResource(R.string.tool_link_failed)
    return { target ->
        if (leavesWorkbook(target)) {
            try {
                uris.openUri(target)
            } catch (expected: IllegalArgumentException) {
                controller.report(failed)
            }
        } else {
            controller.send(command("link.open", "url" to target))
            controller.reveal()
        }
    }
}

@Composable
private fun LinkForm(controller: WorkbookController, current: String?, close: () -> Unit) {
    var target by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    LaunchedEffect(current) { target = current.orEmpty() }
    SheetField(R.string.tool_link_address, target) { target = it }
    SheetField(R.string.tool_link_text, text) { text = it }
    ConfirmButton(R.string.tool_apply, target.isNotBlank()) {
        controller.send(linkCommand(target, text))
        close()
    }
    if (current != null) {
        SheetAction(R.string.tool_remove_link) {
            controller.send(removeLinkCommand(current))
            close()
        }
    }
}
