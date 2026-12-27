package io.github.shourovrm.rowcraft.app

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.files.RecoveryEntry

/** Keeps the last row clear of the New button. */
private val roomForButton = 96.dp

@Composable
fun StartList(entries: StartEntries, actions: StartActions, modifier: Modifier = Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = roomForButton)) {
        items(entries.recoveries, key = { it.id }) { RecoveryCard(it, actions) }
        item {
            OutlinedButton(
                onClick = actions.openFile,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            ) {
                Icon(painterResource(R.drawable.ic_app_open), contentDescription = null)
                Text(stringResource(R.string.app_open_file), Modifier.padding(start = 8.dp))
            }
        }
        item {
            Text(
                stringResource(R.string.app_recents),
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(entries.recents, key = { it.file.uri }) { RecentListItem(it, actions) }
    }
}

@Composable
private fun RecoveryCard(entry: RecoveryEntry, actions: StartActions) {
    Card(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(entry.name, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.app_recovery_body))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { actions.discard(entry) }) {
                    Text(stringResource(R.string.app_discard))
                }
                TextButton(onClick = { actions.recover(entry) }) {
                    Text(stringResource(R.string.app_recover))
                }
            }
        }
    }
}

@Composable
private fun RecentListItem(row: RecentRow, actions: StartActions) {
    val opened = DateUtils.getRelativeTimeSpanString(row.file.openedAt).toString()
    val missing = stringResource(R.string.app_file_missing)
    ListItem(
        modifier = Modifier.clickable(enabled = !row.missing) { actions.open(row.file.uri) },
        leadingContent = { Icon(painterResource(R.drawable.ic_app_file), null) },
        headlineContent = {
            Text(row.file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            val where = if (row.missing) missing else row.file.folder
            Text(stringResource(R.string.app_recent_details, where, opened))
        },
        trailingContent = {
            IconButton(onClick = { actions.remove(row.file.uri) }) {
                Icon(
                    painterResource(R.drawable.ic_app_close),
                    stringResource(R.string.app_remove_recent, row.file.name)
                )
            }
        }
    )
}
