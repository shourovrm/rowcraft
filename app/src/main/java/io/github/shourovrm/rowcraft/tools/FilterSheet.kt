package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

/** A list longer than this is searched rather than scrolled. */
private const val SHOWN_VALUES = 200

private val conditionLabels = listOf(
    ConditionOp.EQUALS to R.string.tool_op_equals,
    ConditionOp.NOT_EQUALS to R.string.tool_op_not_equals,
    ConditionOp.GREATER to R.string.tool_op_greater,
    ConditionOp.GREATER_OR_EQUAL to R.string.tool_op_greater_equal,
    ConditionOp.LESS to R.string.tool_op_less,
    ConditionOp.LESS_OR_EQUAL to R.string.tool_op_less_equal,
    ConditionOp.BEGINS to R.string.tool_op_begins,
    ConditionOp.ENDS to R.string.tool_op_ends,
    ConditionOp.CONTAINS to R.string.tool_op_contains,
    ConditionOp.NOT_CONTAINS to R.string.tool_op_not_contains
)

@Composable
fun FilterSheet(controller: WorkbookController, filter: ToolSheet.Filter, close: () -> Unit) {
    var choices by remember(filter) { mutableStateOf<FilterChoices?>(null) }
    LaunchedEffect(filter) {
        // A table gets its filter when its values are first asked for.
        choices = filterChoices(
            controller.change { filterColumn(filter.row.toUInt(), filter.column.toUInt()) }
        )
    }
    fun applyAndClose(command: Command) {
        controller.edit {
            select(filter.row.toUInt(), filter.column.toUInt(), false)
            execute(command.id, command.params)
        }
        close()
    }
    SheetFrame(R.string.tool_filter, close) {
        SheetAction(R.string.tool_sort_ascending) {
            applyAndClose(sortColumnCommand(filter.column, true))
        }
        SheetAction(R.string.tool_sort_descending) {
            applyAndClose(sortColumnCommand(filter.column, false))
        }
        SheetAction(R.string.tool_clear_filter) { applyAndClose(clearFilterCommand(filter.column)) }
        ConditionSection(filter.column, ::applyAndClose)
        choices?.let { current ->
            ValueSection(current) { choices = it }
            ConfirmButton(R.string.tool_apply, current.ticked.isNotEmpty()) {
                applyAndClose(valuesCommand(filter.column, current))
            }
        }
    }
}

@Composable
private fun ConditionSection(column: Int, apply: (Command) -> Unit) {
    var conditions by remember { mutableStateOf(Conditions()) }
    SheetSection(R.string.tool_condition)
    ConditionRows(conditions.first) { conditions = conditions.copy(first = it) }
    ChoiceChips(
        listOf(true to R.string.tool_and, false to R.string.tool_or),
        conditions.both
    ) { conditions = conditions.copy(both = it) }
    ConditionRows(conditions.second) { conditions = conditions.copy(second = it) }
    ConfirmButton(R.string.tool_apply_condition, conditions.first.value.isNotBlank()) {
        apply(conditionCommand(column, conditions))
    }
}

@Composable
private fun ConditionRows(condition: Condition, change: (Condition) -> Unit) {
    val ops = conditionLabels.map { (op, label) -> op to stringResource(label) }
    DropdownRow(Dropdown(R.string.tool_condition, ops, condition.op)) {
        change(condition.copy(op = it))
    }
    SheetField(R.string.tool_value, condition.value) { change(condition.copy(value = it)) }
}

@Composable
private fun ValueSection(choices: FilterChoices, change: (FilterChoices) -> Unit) {
    SheetSection(R.string.tool_values)
    SheetField(R.string.tool_search, choices.search) { change(choices.copy(search = it)) }
    Row {
        SheetAction(R.string.tool_select_all) { change(choices.selectAll(true)) }
        SheetAction(R.string.tool_select_none) { change(choices.selectAll(false)) }
    }
    for (value in choices.matching.take(SHOWN_VALUES)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { change(choices.toggle(value)) }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(value in choices.ticked, { change(choices.toggle(value)) })
            Text(value)
        }
    }
}
