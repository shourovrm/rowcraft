package io.github.shourovrm.rowcraft.files

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.AssetFileDescriptor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.Process
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.OpenableColumns
import androidx.core.net.toUri
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

class ContentFileAccess(private val context: Context) : FileAccess {
    private val resolver = context.contentResolver

    override fun describe(uri: String): FileDetails {
        val content = uri.toUri()
        val row = readRow(content)
        val name = row[OpenableColumns.DISPLAY_NAME]
            ?: throw IOException("The provider gave no name for $uri")
        return FileDetails(
            name = name,
            mime = resolver.getType(content),
            writable = canWrite(content, row[Document.COLUMN_FLAGS]?.toInt()),
            folder = folderName(documentId(content), sourceName(content)),
            modified = row[Document.COLUMN_LAST_MODIFIED]?.toLong()
        )
    }

    override fun copyTo(uri: String, target: File) {
        target.parentFile?.mkdirs()
        val input = resolver.openInputStream(uri.toUri())
            ?: throw FileNotFoundException("Cannot read $uri")
        input.use { source -> target.outputStream().use { source.copyTo(it) } }
    }

    override fun write(uri: String, bytes: ByteArray) {
        val content = uri.toUri()
        val target = resolver.openFileDescriptor(content, "wt")
            ?: throw FileNotFoundException("Cannot write $uri")
        ParcelFileDescriptor.AutoCloseOutputStream(target).use {
            it.write(bytes)
            // The recovery copy goes after this, so the file has to be on the disk. A pipe to
            // another app's file has no size and nothing to wait for.
            if (target.statSize >= 0) it.fd.sync()
        }
        // Asked of the file itself: a provider's own record of the size may lag behind.
        val written = resolver.openAssetFileDescriptor(content, "r")?.use { it.length }
            ?: throw FileNotFoundException("Cannot read $uri back")
        if (written != AssetFileDescriptor.UNKNOWN_LENGTH && written != bytes.size.toLong()) {
            throw IOException("Only $written of ${bytes.size} bytes were written")
        }
    }

    /** Keeps access after the app closes; false when the sender did not offer that. */
    fun keepAccess(uri: Uri, grantFlags: Int): Boolean {
        if (grantFlags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION == 0) return false
        val access = grantFlags and
            (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        resolver.takePersistableUriPermission(uri, access)
        return true
    }

    /** The picker's grant carries no flags: write access is kept when the provider gives it. */
    fun keepPickedAccess(uri: Uri) {
        val read = Intent.FLAG_GRANT_READ_URI_PERMISSION
        try {
            resolver.takePersistableUriPermission(
                uri,
                read or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (expected: SecurityException) {
            resolver.takePersistableUriPermission(uri, read)
        }
    }

    fun hasKeptAccess(uri: String): Boolean =
        resolver.persistedUriPermissions.any { it.uri.toString() == uri }

    private fun readRow(uri: Uri): Map<String, String> {
        val cursor = resolver.query(uri, null, null, null, null)
            ?: throw FileNotFoundException("No answer for $uri")
        cursor.use {
            if (!it.moveToFirst()) throw FileNotFoundException("Nothing at $uri")
            return it.columnNames.indices
                .filterNot(it::isNull)
                .associate { column -> it.getColumnName(column) to it.getString(column) }
        }
    }

    private fun canWrite(uri: Uri, documentFlags: Int?): Boolean {
        val granted = context.checkUriPermission(
            uri,
            Process.myPid(),
            Process.myUid(),
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
        val supported = documentFlags == null || documentFlags and Document.FLAG_SUPPORTS_WRITE != 0
        return granted && supported
    }

    private fun documentId(uri: Uri): String? = if (DocumentsContract.isDocumentUri(context, uri)) {
        DocumentsContract.getDocumentId(uri)
    } else {
        null
    }

    private fun sourceName(uri: Uri): String {
        val packages = context.packageManager
        val provider = packages.resolveContentProvider(uri.authority.orEmpty(), 0)
        return provider?.loadLabel(packages)?.toString() ?: uri.authority.orEmpty()
    }
}
