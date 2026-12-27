package io.github.shourovrm.rowcraft.app

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.github.shourovrm.rowcraft.files.XLSX_MIME
import io.github.shourovrm.rowcraft.files.openMimeTypes
import io.github.shourovrm.rowcraft.files.saveMime

/** The system pickers. Each takes what the picker should suggest and reports back itself. */
data class Launchers(
    val openFile: () -> Unit,
    val saveCopy: (name: String) -> Unit
)

/** Asks for a new file of the kind the suggested name says. */
private class CreateWorkbook : CreateDocument(XLSX_MIME) {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input).setType(saveMime(input))
}

@Composable
fun rememberLaunchers(viewModel: RowCraftViewModel): Launchers {
    val open = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.tasks.launch { viewModel.files.keepPickedAccess(uri) }
        viewModel.closing.leave { viewModel.opening.open(uri.toString()) }
    }
    val copy = rememberLauncherForActivityResult(CreateWorkbook()) { uri ->
        if (uri != null) viewModel.exporting.saveCopy(uri.toString())
    }
    SavePlacePicker(viewModel)
    return Launchers(
        openFile = { open.launch(openMimeTypes.toTypedArray()) },
        saveCopy = copy::launch
    )
}

/** Opens the picker whenever saving needs a place. */
@Composable
private fun SavePlacePicker(viewModel: RowCraftViewModel) {
    val create = rememberLauncherForActivityResult(CreateWorkbook()) { uri ->
        if (uri != null) viewModel.tasks.launch { viewModel.files.keepPickedAccess(uri) }
        viewModel.closing.placeChosen(uri?.toString())
    }
    val suggested = viewModel.closing.placeRequest
    LaunchedEffect(suggested) {
        if (suggested != null) create.launch(suggested)
    }
}
