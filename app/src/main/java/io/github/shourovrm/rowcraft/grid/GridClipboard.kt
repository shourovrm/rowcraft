package io.github.shourovrm.rowcraft.grid

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.document.name
import io.github.shourovrm.rowcraft.engine.CellRange
import io.github.shourovrm.rowcraft.engine.EngineException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Cut, Copy and Paste between the engine and Android's clipboard. */
class GridClipboard(
    private val controller: WorkbookController,
    private val memory: GridMemory,
    private val clipboard: ClipboardManager,
    private val scope: CoroutineScope
) {
    private val text: String?
        get() = clipboard.primaryClip?.getItemAt(0)?.text?.toString()

    fun copy(range: CellRange) = take("edit.copy", range)

    fun cut(range: CellRange) = take("edit.cut", range)

    private fun take(command: String, range: CellRange) {
        scope.launch {
            try {
                // The workbook changes only when a cut is pasted.
                val result = controller.query {
                    execute(command, jsonObject("range" to range.name()))
                }
                val copied = copiedText(result)
                memory.lastCopied = copied
                clipboard.setPrimaryClip(ClipData.newPlainText("RowCraft", copied))
            } catch (e: EngineException) {
                controller.report(e.message.orEmpty())
            }
        }
    }

    /** The engine pastes its own copy when Android's text is still that one. */
    fun paste() {
        controller.run("edit.paste", "text" to text)
    }

    fun pasteValues() {
        val outside = text
        if (outside == null || sameCopy(outside, memory.lastCopied)) {
            controller.run("edit.pasteSpecial", "what" to "values")
        } else {
            controller.run("edit.paste", "text" to outside)
        }
    }
}

@Composable
fun rememberClipboard(grid: Grid): GridClipboard {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(grid) {
        val system = context.getSystemService(ClipboardManager::class.java)
        GridClipboard(grid.controller, grid.memory, system, scope)
    }
}

private fun copiedText(result: String): String = JSONObject(result).getString("text")

fun sameCopy(outside: String, copied: String?): Boolean =
    outside.trimEnd('\r', '\n') == copied?.trimEnd('\r', '\n')
