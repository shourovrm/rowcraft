package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.EngineException

private val namedFormats = listOf(
    "General" to R.string.tool_format_general,
    "Number" to R.string.tool_format_number,
    "Percentage" to R.string.tool_format_percent,
    "Scientific" to R.string.tool_format_scientific,
    "Short Date" to R.string.tool_format_date,
    "Long Date" to R.string.tool_format_long_date,
    "Time" to R.string.tool_format_time,
    "Text" to R.string.tool_format_text
)

private val currencies = listOf("৳", "$", "€", "£", "₹", "¥")

@Composable
fun NumberFormatSheet(controller: WorkbookController, close: () -> Unit) {
    val state by controller.state.collectAsStateWithLifecycle()
    val format = state?.format ?: return
    SheetFrame(R.string.tool_number_format, close) {
        ChoiceChips(namedFormats, format.numberKind) {
            controller.send(command("home.numberFormat", "format" to it))
        }
        CurrencySection(controller)
        CustomFormat(controller, format.numberCode, close)
    }
}

@Composable
private fun CurrencySection(controller: WorkbookController) {
    var symbol by remember { mutableStateOf(currencies.first()) }
    SheetSection(R.string.tool_format_currency)
    DropdownRow(Dropdown(R.string.tool_currency, currencies.map { it to it }, symbol)) {
        symbol = it
    }
    SheetAction(R.string.tool_format_currency) {
        controller.send(command("home.numberFormat", "code" to currencyCode(symbol)))
    }
    SheetAction(R.string.tool_format_accounting) {
        controller.send(command("home.accounting", "symbol" to symbol))
    }
}

@Composable
private fun CustomFormat(controller: WorkbookController, current: String, close: () -> Unit) {
    var code by rememberSaveable { mutableStateOf(current) }
    val sample by produceState("", code) {
        value = try {
            controller.query { formatPreview(code) }
        } catch (expected: EngineException) {
            // A half-typed code has no sample.
            ""
        }
    }
    SheetSection(R.string.tool_format_custom)
    SheetField(R.string.tool_format_code, code) { code = it }
    Text(
        stringResource(R.string.tool_format_sample, sample),
        Modifier.padding(horizontal = 16.dp)
    )
    ConfirmButton(R.string.tool_apply, code.isNotBlank()) {
        controller.send(command("home.numberFormat", "code" to code))
        close()
    }
}
