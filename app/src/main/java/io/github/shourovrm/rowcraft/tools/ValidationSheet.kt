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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

private val kindLabels = listOf(
    ValidationKind.ANY to R.string.tool_valid_any,
    ValidationKind.WHOLE to R.string.tool_valid_whole,
    ValidationKind.DECIMAL to R.string.tool_valid_decimal,
    ValidationKind.LIST to R.string.tool_valid_list,
    ValidationKind.DATE to R.string.tool_valid_date,
    ValidationKind.TIME to R.string.tool_valid_time,
    ValidationKind.TEXT_LENGTH to R.string.tool_valid_length,
    ValidationKind.CUSTOM to R.string.tool_valid_custom
)

private val opLabels = listOf(
    ValidationOp.BETWEEN to R.string.tool_op_between,
    ValidationOp.NOT_BETWEEN to R.string.tool_op_not_between,
    ValidationOp.EQUAL to R.string.tool_op_equals,
    ValidationOp.NOT_EQUAL to R.string.tool_op_not_equals,
    ValidationOp.GREATER to R.string.tool_op_greater,
    ValidationOp.LESS to R.string.tool_op_less,
    ValidationOp.GREATER_OR_EQUAL to R.string.tool_op_greater_equal,
    ValidationOp.LESS_OR_EQUAL to R.string.tool_op_less_equal
)

private val errorStyles = listOf(
    "stop" to R.string.tool_error_stop,
    "warning" to R.string.tool_error_warning,
    "information" to R.string.tool_error_information
)

@Composable
fun ValidationSheet(controller: WorkbookController, close: () -> Unit) {
    var draft by remember { mutableStateOf<ValidationDraft?>(null) }
    LaunchedEffect(Unit) { draft = validationDraft(controller.query { validationRule() }) }
    SheetFrame(R.string.tool_validation, close) {
        val current = draft ?: return@SheetFrame
        RuleFields(current) { draft = it }
        MessageFields(current) { draft = it }
        ConfirmButton(R.string.tool_apply, current.isComplete()) {
            controller.send(validationCommand(current))
            close()
        }
        SheetAction(R.string.tool_remove_validation) {
            controller.send(clearValidationCommand)
            close()
        }
    }
}

@Composable
private fun RuleFields(draft: ValidationDraft, change: (ValidationDraft) -> Unit) {
    val kinds = kindLabels.map { (kind, label) -> kind to stringResource(label) }
    DropdownRow(Dropdown(R.string.tool_allow, kinds, draft.kind)) {
        change(draft.copy(kind = it))
    }
    if (draft.kind.compares) {
        val ops = opLabels.map { (op, label) -> op to stringResource(label) }
        DropdownRow(Dropdown(R.string.tool_condition, ops, draft.operator)) {
            change(draft.copy(operator = it))
        }
    }
    if (draft.kind != ValidationKind.ANY) FormulaFields(draft, change)
    SwitchRow(R.string.tool_ignore_blank, draft.ignoreBlank) {
        change(draft.copy(ignoreBlank = it))
    }
    if (draft.kind == ValidationKind.LIST) {
        SwitchRow(R.string.tool_in_cell_list, draft.dropdown) {
            change(draft.copy(dropdown = it))
        }
    }
}

@Composable
private fun FormulaFields(draft: ValidationDraft, change: (ValidationDraft) -> Unit) {
    val label =
        if (draft.kind == ValidationKind.LIST) R.string.tool_list_items else R.string.tool_value
    SheetField(label, draft.first) { change(draft.copy(first = it)) }
    if (draft.kind == ValidationKind.LIST) {
        Text(stringResource(R.string.tool_list_hint), Modifier.padding(horizontal = 16.dp))
    }
    if (draft.kind.compares && draft.operator.takesTwo) {
        SheetField(R.string.tool_value_2, draft.second) { change(draft.copy(second = it)) }
    }
}

@Composable
private fun MessageFields(draft: ValidationDraft, change: (ValidationDraft) -> Unit) {
    SheetSection(R.string.tool_input_message)
    SheetField(R.string.tool_title, draft.input.title) {
        change(draft.copy(input = draft.input.copy(title = it)))
    }
    SheetField(R.string.tool_message, draft.input.text) {
        change(draft.copy(input = draft.input.copy(text = it)))
    }
    SheetSection(R.string.tool_error_message)
    ChoiceChips(errorStyles, draft.errorStyle) { change(draft.copy(errorStyle = it)) }
    SheetField(R.string.tool_title, draft.error.title) {
        change(draft.copy(error = draft.error.copy(title = it)))
    }
    SheetField(R.string.tool_message, draft.error.text) {
        change(draft.copy(error = draft.error.copy(text = it)))
    }
}
