package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.ValidationView

/** A list this short needs no search. */
private const val SEARCH_FROM = 10

private const val SHOWN_CHOICES = 200

fun matchingChoices(items: List<String>, search: String): List<String> =
    items.filter { it.contains(search.trim(), ignoreCase = true) }

/** The active cell's drop-down list. */
@Composable
fun ChoicesSheet(controller: WorkbookController, close: () -> Unit) {
    val list = engineValue<ValidationView?>(controller, null) { validation() }
    var search by remember { mutableStateOf("") }
    SheetFrame(R.string.tool_choices, close) {
        val items = list?.items ?: return@SheetFrame
        if (list.message.isNotEmpty()) {
            Text(list.message, Modifier.padding(horizontal = 16.dp))
        }
        if (items.size > SEARCH_FROM) {
            SheetField(R.string.tool_search, search) { search = it }
        }
        for (item in matchingChoices(items, search).take(SHOWN_CHOICES)) {
            Text(
                item,
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        controller.entries.drop()
                        controller.edit { commit(item, "none") }
                        close()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}
