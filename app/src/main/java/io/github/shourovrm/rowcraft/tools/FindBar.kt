package io.github.shourovrm.rowcraft.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

/** Find and replace, above the grid. */
@Composable
fun FindBar(controller: WorkbookController, close: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val search = remember(controller) { FindSearch(controller, scope) }
    val editing by controller.editing.collectAsStateWithLifecycle()
    BackHandler(onBack = close)
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 8.dp)) {
            QueryRow(search, close)
            OptionRow(search)
            StatusRow(search)
            if (editing) ReplaceRow(search)
        }
    }
}

@Composable
private fun QueryRow(search: FindSearch, close: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextField(
            value = search.query.what,
            onValueChange = { search.query = search.query.copy(what = it) },
            label = { Text(stringResource(R.string.tool_find)) },
            singleLine = true,
            modifier = Modifier.weight(1f).focusRequester(focus)
        )
        IconToggleButton(
            checked = search.query.matchCase,
            onCheckedChange = { search.query = search.query.copy(matchCase = it) }
        ) {
            Icon(
                painterResource(R.drawable.ic_tool_match_case),
                stringResource(R.string.tool_match_case)
            )
        }
        IconButton(onClick = close) {
            Icon(painterResource(R.drawable.ic_tool_close), stringResource(R.string.tool_close))
        }
    }
}

@Composable
private fun OptionRow(search: FindSearch) {
    val query = search.query
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilterChip(
            selected = query.wholeCell,
            onClick = { search.query = query.copy(wholeCell = !query.wholeCell) },
            label = { Text(stringResource(R.string.tool_whole_cell)) },
            modifier = Modifier.padding(end = 8.dp)
        )
        FilterChip(
            selected = query.everySheet,
            onClick = { search.query = query.copy(everySheet = !query.everySheet) },
            label = { Text(stringResource(R.string.tool_every_sheet)) }
        )
    }
}

@Composable
private fun StatusRow(search: FindSearch) {
    val ready = search.query.what.isNotEmpty()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val status = search.status
        val text = status?.let { stringResource(it.message, it.first, it.second) }
        Text(text.orEmpty(), Modifier.weight(1f).padding(start = 8.dp))
        IconButton(onClick = { search.step(forward = false) }, enabled = ready) {
            Icon(painterResource(R.drawable.ic_tool_up), stringResource(R.string.tool_previous))
        }
        IconButton(onClick = { search.step(forward = true) }, enabled = ready) {
            Icon(painterResource(R.drawable.ic_tool_down), stringResource(R.string.tool_next))
        }
    }
}

@Composable
private fun ReplaceRow(search: FindSearch) {
    val ready = search.query.what.isNotEmpty()
    TextField(
        value = search.query.replacement,
        onValueChange = { search.query = search.query.copy(replacement = it) },
        label = { Text(stringResource(R.string.tool_replace_with)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Row {
        TextButton(onClick = search::replace, enabled = ready) {
            Text(stringResource(R.string.tool_replace))
        }
        TextButton(onClick = search::replaceAll, enabled = ready) {
            Text(stringResource(R.string.tool_replace_all))
        }
    }
}
