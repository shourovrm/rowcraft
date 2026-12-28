package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.RuleItem

/** The rule being written; [index] is null for a new one. */
private data class OpenRule(val index: Int?, val draft: CondDraft)

private val kindLabels = listOf(
    CondKind.GREATER to R.string.tool_op_greater,
    CondKind.LESS to R.string.tool_op_less,
    CondKind.EQUAL to R.string.tool_op_equals,
    CondKind.NOT_EQUAL to R.string.tool_op_not_equals,
    CondKind.GREATER_OR_EQUAL to R.string.tool_op_greater_equal,
    CondKind.LESS_OR_EQUAL to R.string.tool_op_less_equal,
    CondKind.BETWEEN to R.string.tool_op_between,
    CondKind.NOT_BETWEEN to R.string.tool_op_not_between,
    CondKind.CONTAINS to R.string.tool_op_contains,
    CondKind.NOT_CONTAINS to R.string.tool_op_not_contains,
    CondKind.BEGINS to R.string.tool_op_begins,
    CondKind.ENDS to R.string.tool_op_ends,
    CondKind.FORMULA to R.string.tool_formula,
    CondKind.DUPLICATE to R.string.tool_duplicates,
    CondKind.UNIQUE to R.string.tool_unique,
    CondKind.BLANKS to R.string.tool_blanks,
    CondKind.NOT_BLANKS to R.string.tool_not_blanks,
    CondKind.TOP to R.string.tool_top,
    CondKind.BOTTOM to R.string.tool_bottom,
    CondKind.TOP_PERCENT to R.string.tool_top_percent,
    CondKind.BOTTOM_PERCENT to R.string.tool_bottom_percent,
    CondKind.ABOVE_AVERAGE to R.string.tool_above_average,
    CondKind.BELOW_AVERAGE to R.string.tool_below_average,
    CondKind.COLOR_SCALE to R.string.tool_color_scale,
    CondKind.DATA_BAR to R.string.tool_data_bar
)

@Composable
fun CondFormatSheet(controller: WorkbookController, close: () -> Unit) {
    var open by remember { mutableStateOf<OpenRule?>(null) }
    val rules = engineValue(controller, emptyList<RuleItem>()) { condFormats() }
    SheetFrame(R.string.tool_cond_formats, close) {
        val rule = open
        if (rule == null) {
            RuleList(controller, rules) { open = it }
        } else {
            RuleEditor(controller, rule.draft) { open = rule.copy(draft = it) }
            ConfirmButton(R.string.tool_apply, rule.draft.complete) {
                controller.send(ruleCommand(rule.draft, rule.index))
                open = null
            }
            SheetAction(R.string.tool_cancel) { open = null }
        }
    }
}

@Composable
private fun RuleList(
    controller: WorkbookController,
    rules: List<RuleItem>,
    open: (OpenRule) -> Unit
) {
    SheetAction(R.string.tool_new_rule) { open(OpenRule(null, CondDraft())) }
    rules.forEachIndexed { index, item ->
        RuleRow(item)
        Row(Modifier.padding(horizontal = 4.dp)) {
            draftOf(item)?.let { draft ->
                SheetAction(R.string.tool_edit) {
                    open(OpenRule(index, draft.copy(style = parseStyle(item.style))))
                }
            }
            SheetAction(R.string.tool_delete) { controller.send(deleteRuleCommand(index)) }
        }
    }
}

@Composable
private fun RuleRow(item: RuleItem) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.rule)
            Text(item.appliesTo, style = MaterialTheme.typography.bodySmall)
        }
        for (color in listOfNotNull(item.fill, item.text) + item.colors) {
            Box(Modifier.size(20.dp).background(Color(color)))
        }
    }
}

@Composable
private fun RuleEditor(
    controller: WorkbookController,
    draft: CondDraft,
    change: (CondDraft) -> Unit
) {
    val kinds = kindLabels.map { (kind, label) -> kind to stringResource(label) }
    DropdownRow(Dropdown(R.string.tool_condition, kinds, draft.kind)) {
        change(draft.copy(kind = it))
    }
    if (draft.kind.input != CondInput.NONE) {
        SheetField(R.string.tool_value, draft.value) { change(draft.copy(value = it)) }
    }
    if (draft.kind.input == CondInput.TWO) {
        SheetField(R.string.tool_value_2, draft.value2) { change(draft.copy(value2 = it)) }
    }
    when (draft.kind) {
        CondKind.COLOR_SCALE -> ScaleChoice(draft, change)
        CondKind.DATA_BAR -> {
            ColorPreview(draft.bar)
            ColorGrid(controller, R.string.tool_automatic) { swatch ->
                swatch?.let { change(draft.copy(bar = it.argb)) }
            }
        }
        else -> StyleChoice(controller, draft, change)
    }
}

@Composable
private fun StyleChoice(
    controller: WorkbookController,
    draft: CondDraft,
    change: (CondDraft) -> Unit
) {
    SheetSection(R.string.tool_fill_color)
    draft.fill?.let { ColorPreview(it) }
    ColorGrid(controller, R.string.tool_no_fill) { change(draft.withFill(it?.argb)) }
    SheetSection(R.string.tool_text_color)
    draft.textColor?.let { ColorPreview(it) }
    ColorGrid(controller, R.string.tool_automatic) { change(draft.withTextColor(it?.argb)) }
    SwitchRow(R.string.tool_bold, draft.bold) { change(draft.withBold(it)) }
    SwitchRow(R.string.tool_italic, draft.italic) { change(draft.withItalic(it)) }
}

@Composable
private fun ScaleChoice(draft: CondDraft, change: (CondDraft) -> Unit) {
    for (scale in colorScales) {
        Row(
            Modifier
                .clickable { change(draft.copy(scale = scale)) }
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            for (color in scale) {
                Box(Modifier.size(32.dp).background(Color(color)))
            }
            if (scale == draft.scale) {
                Text(stringResource(R.string.tool_chosen), Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ColorPreview(color: Int) {
    Box(Modifier.padding(horizontal = 16.dp).size(48.dp, 24.dp).background(Color(color)))
}
