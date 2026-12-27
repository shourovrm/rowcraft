package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.AfterEntry
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.document.WorkbookState
import kotlinx.coroutines.Dispatchers

private data class CellContent(val cell: CellId, val formula: String)

/** The field entries are typed in: the open entry's text, else the selected cell's content. */
@Composable
fun EntryField(grid: Grid, state: WorkbookState, modifier: Modifier = Modifier) {
    val (controller, memory) = grid
    val typing = memory.typing
    val entry by currentEntry(controller)
    val active = CellId(state.selection.activeRow.toInt(), state.selection.activeCol.toInt())
    val cell = typing.tapped ?: active
    val content = CellContent(cell, state.selection.formula)
    var local by rememberContent(typing, content, entry == null)
    val value = entry?.let { local.following(it) } ?: local
    val focus = remember { FocusRequester() }
    OpenKeyboard(typing, focus)
    val label = stringResource(R.string.grid_formula_bar)
    BasicTextField(
        value = value,
        onValueChange = { new ->
            local = new
            val moved = entry != null && new.selection.end != value.selection.end
            if (new.text != value.text || moved) {
                controller.typeText(typing, new.text, new.selection.end)
            }
        },
        modifier = modifier
            .padding(horizontal = 8.dp)
            .focusRequester(focus)
            .followFocus(memory, cell)
            .onPreviewKeyEvent { controller.confirmKey(typing, it) }
            .semantics { contentDescription = label },
        readOnly = !state.selection.editable,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        visualTransformation = referenceColoring,
        keyboardOptions = keyboardOptions(typing.numbers),
        keyboardActions = doneAction(controller, typing)
    )
}

/**
 * The open entry, without the frame's delay other readers have: a letter typed before the field had
 * the last one back would put older text into it.
 */
@Composable
private fun currentEntry(controller: WorkbookController) =
    controller.entries.open.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)

/** The cell's content as the field holds it until an entry opens. */
@Composable
private fun rememberContent(typing: Typing, content: CellContent, idle: Boolean) =
    remember(content, typing.picks, idle) {
        val formula = content.formula
        val start = if (typing.replaceNext) 0 else formula.length
        mutableStateOf(TextFieldValue(formula, TextRange(start, formula.length)))
    }

private fun Modifier.followFocus(memory: GridMemory, cell: CellId) = onFocusChanged {
    val typing = memory.typing
    if (it.isFocused && !typing.focused) typing.numbers = startsWithNumbers(memory.block, cell)
    typing.focused = it.isFocused
}

/** The keyboard's Done: confirms an entry and moves down, or closes the keyboard. */
@Composable
private fun doneAction(controller: WorkbookController, typing: Typing): KeyboardActions {
    val focusManager = LocalFocusManager.current
    return KeyboardActions(
        onDone = {
            if (controller.entries.open.value == null) {
                focusManager.clearFocus()
            } else {
                controller.finishEntry(typing, AfterEntry.DOWN)
            }
        }
    )
}

@Composable
private fun OpenKeyboard(typing: Typing, focus: FocusRequester) {
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(typing.wantsKeyboard) {
        if (typing.wantsKeyboard) {
            focus.requestFocus()
            keyboard?.show()
            typing.wantsKeyboard = false
        }
    }
    DisposableEffect(typing) {
        onDispose { typing.focused = false }
    }
}

/** The field's value once it shows [entry], whose text a key row or a tap may have changed. */
private fun TextFieldValue.following(entry: CellEntry): TextFieldValue =
    if (text == entry.text && selection.end == entry.caret) {
        this
    } else {
        TextFieldValue(entry.text, TextRange(entry.caret.coerceIn(0, entry.text.length)))
    }

/**
 * Autocorrection would change names and codes. These must not depend on the text: new options
 * restart the keyboard, which loses the letters typed meanwhile.
 */
private fun keyboardOptions(numbers: Boolean) = KeyboardOptions(
    autoCorrectEnabled = false,
    keyboardType = if (numbers) KeyboardType.Decimal else KeyboardType.Text,
    imeAction = ImeAction.Done
)

/** Enter and Tab of a physical keyboard. */
private fun WorkbookController.confirmKey(typing: Typing, event: KeyEvent): Boolean {
    val then = when (event.key) {
        Key.Enter, Key.NumPadEnter -> AfterEntry.DOWN
        Key.Tab -> AfterEntry.RIGHT
        else -> null
    }
    if (then == null || event.type != KeyEventType.KeyDown) return false
    finishEntry(typing, then)
    return true
}

/** Each reference of a formula in the colour its cells have on the grid. */
private val referenceColoring = VisualTransformation { text ->
    TransformedText(colored(text.text), OffsetMapping.Identity)
}

private fun colored(formula: String): AnnotatedString = buildAnnotatedString {
    append(formula)
    findReferences(formula).forEachIndexed { index, reference ->
        addStyle(SpanStyle(color = referenceColor(index)), reference.start, reference.end)
    }
}
