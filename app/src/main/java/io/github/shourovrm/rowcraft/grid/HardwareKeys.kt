package io.github.shourovrm.rowcraft.grid

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import io.github.shourovrm.rowcraft.document.AfterEntry
import io.github.shourovrm.rowcraft.document.WorkbookController

/** How far a key moves the selection: rows and columns. */
private val MOVES = mapOf(
    Key.DirectionUp to (-1 to 0),
    Key.DirectionDown to (1 to 0),
    Key.DirectionLeft to (0 to -1),
    Key.DirectionRight to (0 to 1),
    Key.Enter to (1 to 0),
    Key.NumPadEnter to (1 to 0),
    Key.Tab to (0 to 1)
)

/** A key pressed with Ctrl while the grid has the focus; true when it was used. */
fun WorkbookController.pressShortcut(clipboard: GridClipboard, event: KeyEvent): Boolean {
    if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return false
    val action = shortcut(clipboard, event)
    action?.invoke()
    return action != null
}

private fun WorkbookController.shortcut(clipboard: GridClipboard, event: KeyEvent): (() -> Unit)? {
    val range = state.value?.selection?.ranges?.lastOrNull() ?: return null
    val reading = mapOf<Key, () -> Unit>(
        Key.C to { clipboard.copy(range) },
        Key.A to { run("edit.selectAll") }
    )
    val changing = mapOf<Key, () -> Unit>(
        Key.X to { clipboard.cut(range) },
        Key.V to { clipboard.paste() },
        Key.Z to { step(if (event.isShiftPressed) "edit.redo" else "edit.undo") },
        Key.Y to { step("edit.redo") },
        Key.B to { run("home.bold") },
        Key.I to { run("home.italic") },
        Key.U to { run("home.underline") }
    )
    return reading[event.key] ?: changing[event.key].takeIf { editing.value }
}

/** A key of a physical keyboard while the grid has the focus; true when it was used. */
fun WorkbookController.pressKey(typing: Typing, event: KeyEvent): Boolean {
    if (!editing.value || !event.isPlainPress) return false
    val move = MOVES[event.key]
    return when {
        move != null -> moveBy(typing, move)
        event.key == Key.Delete || event.key == Key.Backspace -> clearCells()
        event.key == Key.F2 -> openKeyboard(typing)
        else -> typeKey(typing, event.utf16CodePoint)
    }
}

/** A key going down without Ctrl or Meta, which would make it a shortcut. */
private val KeyEvent.isPlainPress: Boolean
    get() = type == KeyEventType.KeyDown && !isCtrlPressed && !isMetaPressed

private fun WorkbookController.moveBy(typing: Typing, move: Pair<Int, Int>): Boolean {
    finishEntry(typing, AfterEntry.STAY)
    val moving = run("selection.move", "dr" to move.first, "dc" to move.second)
    moving.invokeOnCompletion { reveal() }
    return true
}

private fun WorkbookController.clearCells(): Boolean {
    run("edit.clearContents")
    return true
}

private fun openKeyboard(typing: Typing): Boolean {
    typing.replaceNext = false
    typing.picks++
    typing.wantsKeyboard = true
    return true
}

private fun WorkbookController.typeKey(typing: Typing, code: Int): Boolean {
    val letter = code.toChar()
    if (code == 0 || letter.isISOControl()) return false
    typeAtCaret(typing, letter.toString())
    typing.wantsKeyboard = true
    return true
}
