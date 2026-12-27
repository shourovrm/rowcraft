package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController

@Composable
fun NamedRangesSheet(controller: WorkbookController, close: () -> Unit) {
    val names = engineValue(controller, emptyList<NamedRange>()) {
        parseNames(execute("formulas.nameManager", "{}"))
    }
    val editing by controller.editing.collectAsStateWithLifecycle()
    var form by remember { mutableStateOf<NameForm?>(null) }
    fun goTo(range: NamedRange) {
        controller.send(command("edit.goTo", "reference" to range.reference))
        controller.reveal()
        close()
    }
    SheetFrame(R.string.tool_names, close) {
        val open = form
        if (open != null) {
            NameFields(open) { form = it }
            ConfirmButton(R.string.tool_apply, open.name.isNotBlank()) {
                controller.send(defineNameCommand(open))
                form = null
            }
            SheetAction(R.string.tool_cancel) { form = null }
            return@SheetFrame
        }
        if (editing) {
            SheetAction(R.string.tool_new_name) { form = NameForm(null, "", "") }
        }
        for (range in names) {
            NameRow(range, ::goTo)
            if (editing) {
                NameActions(controller, range) {
                    form = NameForm(range, range.name, range.refersTo)
                }
            }
        }
    }
}

@Composable
private fun NameRow(range: NamedRange, goTo: (NamedRange) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable { goTo(range) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(range.name)
        Text(range.refersTo, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun NameActions(controller: WorkbookController, range: NamedRange, edit: () -> Unit) {
    Row(Modifier.padding(horizontal = 4.dp)) {
        SheetAction(R.string.tool_edit, edit)
        SheetAction(R.string.tool_delete) { controller.send(deleteNameCommand(range)) }
    }
}

@Composable
private fun NameFields(form: NameForm, change: (NameForm) -> Unit) {
    SheetField(R.string.tool_name, form.name) { change(form.copy(name = it)) }
    SheetField(R.string.tool_refers_to, form.refersTo) { change(form.copy(refersTo = it)) }
}
