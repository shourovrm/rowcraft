package io.github.shourovrm.rowcraft.grid

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.CellEntry
import io.github.shourovrm.rowcraft.document.WorkbookController

private val SYMBOLS = listOf("=", "(", ")", ":", ",", "+", "-", "*", "/", "$")

/** Above the keyboard: matching functions, then the signs a phone keyboard hides. */
@Composable
fun TypingRows(controller: WorkbookController, memory: GridMemory) {
    val editing by controller.editing.collectAsStateWithLifecycle()
    val typing = memory.typing
    if (!editing || !typing.focused) return
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth()) {
            FunctionRow(controller, typing)
            SymbolRow(controller, typing)
        }
    }
}

@Composable
private fun SymbolRow(controller: WorkbookController, typing: Typing) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            for (symbol in SYMBOLS) {
                TextButton(onClick = { controller.typeAtCaret(typing, symbol) }) {
                    Text(symbol, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        IconButton(onClick = { typing.numbers = !typing.numbers }) {
            val icon = if (typing.numbers) R.drawable.ic_grid_letters else R.drawable.ic_grid_hash
            val label = if (typing.numbers) R.string.grid_letters else R.string.grid_numbers
            Icon(painterResource(icon), stringResource(label))
        }
    }
}

/** The functions that start like the word being typed, else the arguments of the one around. */
@Composable
private fun FunctionRow(controller: WorkbookController, typing: Typing) {
    LaunchedEffect(controller) {
        if (typing.functions.isEmpty()) {
            typing.functions = parseFunctions(
                controller.query { execute("formulas.functions", "{}") }
            )
        }
    }
    val open by controller.entries.open.collectAsStateWithLifecycle()
    val entry = open ?: return
    val word = wordBeingTyped(entry.text, entry.caret)
    val matches = word?.let { suggestions(typing.functions, it) }.orEmpty()
    // A cell's name such as A1 is a word too, and matches no function.
    if (word == null || matches.isEmpty()) {
        Signature(entry, typing.functions)
    } else {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            for (function in matches) {
                SuggestionChip(
                    onClick = { controller.complete(typing, word, function.name) },
                    label = { Text(function.name) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun Signature(entry: CellEntry, functions: List<FunctionHelp>) {
    val name = functionAround(entry.text, entry.caret) ?: return
    val function = functions.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: return
    Text(
        "${function.signature}\n${function.description}",
        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )
}

/** Writes the chosen function over the [word] typed so far. */
private fun WorkbookController.complete(typing: Typing, word: String, name: String) {
    val entry = entries.open.value ?: return
    val start = (entry.caret - word.length).coerceAtLeast(0)
    val text = entry.text.replaceRange(start, entry.caret, "$name(")
    typeText(typing, text, start + name.length + 1)
}
