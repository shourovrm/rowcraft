package io.github.shourovrm.rowcraft.files

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintAttributes.MediaSize
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import io.github.shourovrm.rowcraft.engine.PrintPage
import io.github.shourovrm.rowcraft.engine.PrintPaper
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

private const val MILS_PER_INCH = 1000
private const val POINTS_PER_INCH = 72

// Not Letter: the engine also says Letter when a file names no paper, and A4 is likelier then.
private val namedPapers = listOf(MediaSize.ISO_A3, MediaSize.ISO_A5, MediaSize.NA_LEGAL)

/** In whole points, cut off as the print system does: a page of another size gets scaled. */
private fun MediaSize.paper() = PrintPaper(
    (widthMils * POINTS_PER_INCH / MILS_PER_INCH).toFloat(),
    (heightMils * POINTS_PER_INCH / MILS_PER_INCH).toFloat()
)

/** The paper the print screen starts with: that of [page] when it is a named one, or else A4. */
private fun startingPaper(page: PrintPage): MediaSize {
    val short = minOf(page.width, page.height).toInt().toFloat()
    val long = maxOf(page.width, page.height).toInt().toFloat()
    val named = namedPapers.find { it.paper() == PrintPaper(short, long) } ?: MediaSize.ISO_A4
    return if (page.width > page.height) named.asLandscape() else named
}

/**
 * Opens the print screen on the paper of [firstPage]. [draw] makes the PDF for the paper chosen
 * there. The context must be the activity: the print screen belongs to it.
 */
fun Context.printPages(name: String, firstPage: PrintPage, draw: suspend (PrintPaper) -> File) {
    val start = PrintAttributes.Builder().setMediaSize(startingPaper(firstPage)).build()
    val manager = getSystemService(PrintManager::class.java)
    val service = Intent(this, PrintingService::class.java)
    startService(service)
    manager.print(name, PagesPrintAdapter(name, draw) { stopService(service) }, start)
}

/** Draws the pages again for every paper, as Android would shrink or move those of another size. */
private class PagesPrintAdapter(
    private val name: String,
    private val draw: suspend (PrintPaper) -> File,
    private val finished: () -> Unit
) : PrintDocumentAdapter() {
    private val scope = MainScope()
    private var pdf: File? = null
    private var drawnFor: PrintPaper? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellation: CancellationSignal,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        val paper = checkNotNull(newAttributes.mediaSize).paper()
        val drawing = scope.launch {
            try {
                callback.onLayoutFinished(info(), drawFor(paper))
            } catch (e: IOException) {
                callback.onLayoutFailed(e.message)
            }
        }
        drawing.invokeOnCompletion { if (it is CancellationException) callback.onLayoutCancelled() }
        cancellation.setOnCancelListener { drawing.cancel() }
    }

    /** False when the pages were already drawn for [paper]. */
    private suspend fun drawFor(paper: PrintPaper): Boolean {
        if (paper == drawnFor) return false
        drawnFor = null
        pdf = draw(paper)
        drawnFor = paper
        return true
    }

    private fun info() = PrintDocumentInfo.Builder(name)
        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
        .build()

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellation: CancellationSignal,
        callback: WriteResultCallback
    ) {
        try {
            FileOutputStream(destination.fileDescriptor).use {
                Files.copy(checkNotNull(pdf).toPath(), it)
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        }
    }

    override fun onFinish() {
        scope.cancel()
        finished()
    }
}
