package io.github.shourovrm.rowcraft.files

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The cache folder whose files may be handed to other apps; see res/xml/file_paths.xml. */
fun shareFolder(context: Context): File = File(context.cacheDir, "share")

/** A shared file stays a day: the app that got it may still be reading it. */
private const val SHARED_KEPT_MS = 24 * 60 * 60 * 1000L

/** A file that cannot be deleted stays for the next time. Reads files: not for the main thread. */
fun deleteOldFiles(folder: File, now: Long) {
    folder.listFiles().orEmpty()
        .filter { now - it.lastModified() > SHARED_KEPT_MS }
        .forEach { it.delete() }
}

/** [shareFolder], cleared of old files and ready for a new one. */
suspend fun readyShareFolder(context: Context): File = withContext(Dispatchers.IO) {
    shareFolder(context).also {
        deleteOldFiles(it, System.currentTimeMillis())
        it.mkdirs()
    }
}

/** Hands [file], which lies in [shareFolder], to the app the user picks. */
fun shareFile(context: Context, file: File, mime: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType(mime)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(file.name, uri)
    context.startActivity(Intent.createChooser(send, null))
}

/** [context] must be the activity: the print dialog belongs to it. */
fun printPdf(context: Context, name: String, pdf: ByteArray) {
    val manager = context.getSystemService(PrintManager::class.java)
    manager.print(name, PdfPrintAdapter(name, pdf), null)
}

/** Serves a finished PDF to the print system, which picks the pages itself. */
private class PdfPrintAdapter(private val name: String, private val pdf: ByteArray) :
    PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellation: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        val info = PrintDocumentInfo.Builder(name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .build()
        callback.onLayoutFinished(info, oldAttributes != newAttributes)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellation: CancellationSignal,
        callback: WriteResultCallback
    ) {
        try {
            FileOutputStream(destination.fileDescriptor).use { it.write(pdf) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        }
    }
}
