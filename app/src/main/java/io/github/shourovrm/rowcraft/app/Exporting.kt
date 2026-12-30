package io.github.shourovrm.rowcraft.app

import android.content.Context
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.engine.PrintChoice
import io.github.shourovrm.rowcraft.files.CSV_MIME
import io.github.shourovrm.rowcraft.files.FileAccess
import io.github.shourovrm.rowcraft.files.OpenDocument
import io.github.shourovrm.rowcraft.files.PDF_MIME
import io.github.shourovrm.rowcraft.files.XLSX_MIME
import io.github.shourovrm.rowcraft.files.printPages
import io.github.shourovrm.rowcraft.files.readyShareFolder
import io.github.shourovrm.rowcraft.files.saveMime
import io.github.shourovrm.rowcraft.files.saveName
import io.github.shourovrm.rowcraft.files.shareFile
import io.github.shourovrm.rowcraft.files.withExtension
import io.github.shourovrm.rowcraft.grid.writePdf
import java.io.File
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** What a copy of the workbook leaves the app as. */
enum class ExportKind { OWN, XLSX, CSV }

/** The pages drawn so far of a print or a PDF. */
data class PagesDrawn(val done: Int, val total: Int)

/** Copies of the open workbook that leave the app: shared, saved elsewhere, printed. */
class Exporting(
    private val workspace: Deferred<Workspace>,
    private val tasks: Tasks,
    private val files: FileAccess
) {
    private var drawing: Job? = null
    private val _pages = MutableStateFlow<PagesDrawn?>(null)

    /** Null while nothing is being drawn. */
    val pages: StateFlow<PagesDrawn?> = _pages.asStateFlow()

    fun share(activity: Context, kind: ExportKind) = tasks.launch {
        val document = finishedDocument() ?: return@launch
        val name = document.name
        val folder = readyShareFolder(activity)
        val (target, mime) = when (kind) {
            ExportKind.OWN -> saveName(name) to saveMime(name)
            ExportKind.XLSX -> withExtension(name, "xlsx") to XLSX_MIME
            ExportKind.CSV -> withExtension(name, "csv") to CSV_MIME
        }
        shareFile(activity, copy(folder, document, target), mime)
    }

    fun sharePdf(activity: Context, choice: PrintChoice) = drawPages(activity, choice) { file ->
        shareFile(activity, file, PDF_MIME)
    }

    fun print(activity: Context, choice: PrintChoice) = tasks.launch {
        val name = finishedDocument()?.name ?: return@launch
        val pages = workspace.await().controller.query { printPages(name, choice) }
        if (pages.isEmpty()) {
            tasks.show(R.string.app_nothing_to_print)
        } else {
            activity.printPages(withExtension(name, "pdf"), pages.first()) { paper ->
                val folder = readyShareFolder(activity)
                checkNotNull(pdf(folder, name, choice.copy(paper = paper)))
            }
        }
    }

    fun stopPages() {
        drawing?.cancel()
    }

    private fun drawPages(activity: Context, choice: PrintChoice, use: suspend (File) -> Unit) {
        drawing?.cancel()
        drawing = tasks.launch {
            val name = finishedDocument()?.name ?: return@launch
            val file = pdf(readyShareFolder(activity), name, choice)
            if (file == null) tasks.show(R.string.app_nothing_to_print) else use(file)
        }
    }

    /** Writes a copy to a place the user chose; the workbook stays with its own file. */
    fun saveCopy(uri: String) = tasks.launch {
        val document = finishedDocument() ?: return@launch
        val bytes = bytes(document, saveName(document.name))
        withContext(Dispatchers.IO) { files.write(uri, bytes) }
        tasks.show(R.string.app_copy_saved)
    }

    /** Null when there is no workbook, or an open entry was refused. */
    private suspend fun finishedDocument(): OpenDocument? {
        val ready = workspace.await()
        if (!ready.finishEntry()) return null
        return ready.documents.document.value
    }

    private suspend fun bytes(document: OpenDocument, name: String) =
        workspace.await().controller.query { exportBytes(name, document.passwordFor(name)) }

    private suspend fun copy(folder: File, document: OpenDocument, name: String): File {
        val bytes = bytes(document, name)
        return withContext(Dispatchers.IO) {
            File(folder, name.replace('/', '-')).apply { writeBytes(bytes) }
        }
    }

    /** Null when what was chosen has nothing on it. */
    private suspend fun pdf(folder: File, name: String, choice: PrintChoice): File? {
        val file = File(folder, withExtension(name, "pdf").replace('/', '-'))
        // Many pages take a while; the grid's thread must stay free to save recovery copies.
        val sheet = workspace.await().controller.read { frozen() }
        try {
            val written = withContext(Dispatchers.Default) {
                sheet.use { it.writePdf(it.printPages(name, choice), file, ::pageDrawn) }
            }
            return file.takeIf { written }
        } finally {
            _pages.value = null
        }
    }

    private fun pageDrawn(done: Int, total: Int) {
        _pages.value = PagesDrawn(done, total)
    }
}
