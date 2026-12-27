package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.WorkbookController
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** The file is of a kind the engine does not open. */
class UnsupportedFileException(name: String) : IOException(name)

/** Puts a workbook into the engine and says where it came from. */
class DocumentLoader(
    private val controller: WorkbookController,
    private val files: FileAccess,
    private val workFolder: File,
    private val io: CoroutineDispatcher
) {
    suspend fun create(name: String, id: String): OpenDocument {
        controller.change { newWorkbook() }
        return OpenDocument(id, name)
    }

    /** The engine reads a private copy: it opens paths, not content URIs. */
    suspend fun open(uri: String, password: String?, id: String): OpenDocument {
        val details = withContext(io) { files.describe(uri) }
        val extension = openExtension(details.name, details.mime)
            ?: throw UnsupportedFileException(details.name)
        val work = File(workFolder, "open.$extension")
        try {
            withContext(io) { files.copyTo(uri, work) }
            controller.change { open(work.path, password) }
        } finally {
            work.delete()
        }
        // A name without its ending would not be saved back as the kind it is.
        val named = details.name.endsWith(".$extension", ignoreCase = true)
        val name = if (named) details.name else "${details.name}.$extension"
        return OpenDocument(id, name, uri, details.writable, losesPassword = password != null)
    }

    /** A file that is gone or no longer readable makes the recovery copy a new workbook. */
    suspend fun recover(entry: RecoveryEntry, copy: File): OpenDocument {
        controller.change { open(copy.path, null) }
        val details = entry.uri?.let { withContext(io) { describeOrNull(it) } }
        return OpenDocument(
            id = entry.id,
            name = entry.name,
            uri = entry.uri.takeIf { details != null },
            writable = details?.writable == true,
            unwritten = true,
            losesPassword = entry.losesPassword
        )
    }

    private fun describeOrNull(uri: String): FileDetails? = try {
        files.describe(uri)
    } catch (expected: IOException) {
        null
    } catch (expected: SecurityException) {
        null
    }
}
