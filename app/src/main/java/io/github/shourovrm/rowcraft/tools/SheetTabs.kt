package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.SelectionStats
import io.github.shourovrm.rowcraft.engine.WorkbookInfo

/** The sheets' tabs, and the sum of the selection when more than one cell is selected. */
@Composable
fun SheetTabs(
    controller: WorkbookController,
    show: (ToolSheet) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val info = state?.info ?: return
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            StatsRow(controller)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tabs(controller, info, Modifier.weight(1f))
                TabButtons(controller, show)
            }
        }
    }
}

@Composable
private fun StatsRow(controller: WorkbookController) {
    val stats = engineValue<SelectionStats?>(controller, null) { selectionStats() } ?: return
    val numbers = stringResource(
        R.string.tool_stats,
        stats.sum,
        stats.average,
        stats.min,
        stats.max
    )
    val count = stringResource(R.string.tool_stats_count, stats.count.toLong())
    Text(
        if (stats.numeric > 0uL) "$count   $numbers" else count,
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
        maxLines = 1,
        style = MaterialTheme.typography.labelMedium
    )
}

@Composable
private fun Tabs(controller: WorkbookController, info: WorkbookInfo, modifier: Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        info.sheets.forEachIndexed { index, sheet ->
            if (!sheet.hidden) {
                val active = index == info.activeSheet.toInt()
                TabSlot(controller, SheetMenu(info.sheets, index), active)
            }
        }
    }
}

/** A tap shows the sheet; in edit mode a tap on the shown one, or a long press, opens its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabSlot(controller: WorkbookController, menu: SheetMenu, active: Boolean) {
    val editing by controller.editing.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    val sheet = menu.sheets[menu.index]
    val background =
        if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    Box {
        Column(
            Modifier
                .width(IntrinsicSize.Max)
                .background(background)
                .combinedClickable(
                    onClick = {
                        if (active && editing) {
                            open = true
                        } else {
                            controller.switchSheet(menu.index)
                        }
                    },
                    onLongClick = { open = editing }
                )
                .semantics { selected = active }
        ) {
            Text(sheet.name, Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            val stripe = sheet.tabColor?.let { Color(it) } ?: Color.Transparent
            Box(Modifier.fillMaxWidth().height(3.dp).background(stripe))
        }
        if (open) SheetMenuItems(controller, menu) { open = false }
    }
}

@Composable
private fun TabButtons(controller: WorkbookController, show: (ToolSheet) -> Unit) {
    val editing by controller.editing.collectAsStateWithLifecycle()
    if (editing) {
        ToolButton(ToolbarButton(R.drawable.ic_tool_add, R.string.tool_new_sheet)) {
            controller.changeSheets(newSheetCommand)
        }
    }
    ToolButton(ToolbarButton(R.drawable.ic_tool_sheets, R.string.tool_all_sheets)) {
        show(ToolSheet.AllSheets)
    }
}
