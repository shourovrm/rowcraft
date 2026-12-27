package io.github.shourovrm.rowcraft.tools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.R

/** A labelled drop-down of `choices`, shown by their names. */
data class Dropdown<T>(val label: Int, val choices: List<Pair<T, String>>, val selected: T)

@Composable
fun <T> DropdownRow(dropdown: Dropdown<T>, choose: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val name = dropdown.choices.firstOrNull { it.first == dropdown.selected }?.second
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(dropdown.label), Modifier.weight(1f))
        Box {
            OutlinedButton(onClick = { open = true }) { Text(name.orEmpty()) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                for ((value, text) in dropdown.choices) {
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            open = false
                            choose(value)
                        }
                    )
                }
            }
        }
    }
}

data class Stepper(val label: Int, val value: String, val less: () -> Unit, val more: () -> Unit)

@Composable
fun StepperRow(stepper: Stepper) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(stepper.label), Modifier.weight(1f))
        IconButton(onClick = stepper.less) {
            Icon(painterResource(R.drawable.ic_tool_minus), stringResource(R.string.tool_less))
        }
        Text(stepper.value)
        IconButton(onClick = stepper.more) {
            Icon(painterResource(R.drawable.ic_tool_add), stringResource(R.string.tool_more_of))
        }
    }
}
