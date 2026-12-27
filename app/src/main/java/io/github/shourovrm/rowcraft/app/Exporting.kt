package io.github.shourovrm.rowcraft.app

import android.content.Context
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.files.CSV_MIME
import io.github.shourovrm.rowcraft.files.FileAccess
import io.github.shourovrm.rowcraft.files.PDF_MIME
import io.github.shourovrm.rowcraft.files.XLSX_MIME
import io.github.shourovrm.rowcraft.files.printPdf
import io.github.shourovrm.rowcraft.files.saveMime
import io.github.shourovrm.rowcraft.files.saveName
import io.github.shourovrm.rowcraft.files.shareFile
import io.github.shourovrm.rowcraft.files.shareFolder
import io.github.shourovrm.rowcraft.files.withExtension
import io.github.shourovrm.rowcraft.grid.writePdf
import java.io.File
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What a copy of the workbook leaves the app as. */
enum class ExportKind { OWN, XLSX, CSV, PDF }

/** Copies of the open workbook that leave the app: shared, saved elsewhere, printed. */
class Exporting(
    private val workspace: Deferred<Workspace>,
    private val tasks: Tasks,
    private val files: FileAccess
) {
    fun share(activity: Context, kind: ExportKind) = tasks.launch {
        val name = finishedName() ?: return@launch
        val folder = shareFolder(activity)
        when (kind) {
            ExportKind.OWN -> shareFile(activity, copy(folder, saveName(name)), saveMime(name))

            ExportKind.XLSX ->
                shareFile(activity, copy(folder, withExtension(name, "xlsx")), XLSX_MIME)

            ExportKind.CSV ->
                shareFile(activity, copy(folder, withExtension(name, "csv")), CSV_MIME)

            ExportKind.PDF -> shareFile(activity, pdf(folder, name), PDF_MIME)
        }
    }

    fun print(activity: Context) = tasks.launch {
        val name = finishedName() ?: return@launch
        val file = pdf(shareFolder(activity), name)
        val bytes = withContext(Dispatchers.IO) { file.readBytes() }
        printPdf(activity, file.name, bytes)
    }

    /** Writes a copy to a place the user chose; the workbook stays with its own file. */
    fun saveCopy(uri: String) = tasks.launch {
        val name = finishedName() ?: return@launch
        val bytes = bytes(saveName(name))
        withContext(Dispatchers.IO) { files.write(uri, bytes) }
        tasks.show(R.string.app_copy_saved)
    }

    /** Null when there is no workbook, or an open entry was refused. */
    private suspend fun finishedName(): String? {
        val ready = workspace.await()
        if (!ready.finishEntry()) return null
        return ready.documents.document.value?.name
    }

    private suspend fun bytes(name: String) =
        workspace.await().controller.query { exportBytes(name) }

    private suspend fun copy(folder: File, name: String): File {
        val bytes = bytes(name)
        return withContext(Dispatchers.IO) {
            folder.mkdirs()
            File(folder, name.replace('/', '-')).apply { writeBytes(bytes) }
        }
    }

    /** The sheet on the screen, on the pages its page setup asks for. */
    private suspend fun pdf(folder: File, name: String): File {
        folder.mkdirs()
        val file = File(folder, withExtension(name, "pdf").replace('/', '-'))
        // Many pages take a while; the grid's thread must stay free to save recovery copies.
        val sheet = workspace.await().controller.read { frozen() }
        withContext(Dispatchers.Default) {
            sheet.use { file.outputStream().use { stream -> sheet.writePdf(name, stream) } }
        }
        return file
    }
}
