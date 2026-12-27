package io.github.shourovrm.rowcraft.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.engine.WorkbookSessionInterface

/** What [read] answers, asked again whenever the workbook or the selection changes. */
@Composable
fun <T> engineValue(
    controller: WorkbookController,
    initial: T,
    read: WorkbookSessionInterface.() -> T
): T {
    val state by controller.state.collectAsStateWithLifecycle()
    val value by produceState(
        initial,
        state?.info?.revision,
        state?.info?.activeSheet,
        state?.selection
    ) {
        value = controller.query(read)
    }
    return value
}
