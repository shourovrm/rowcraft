package io.github.shourovrm.rowcraft.app

import android.content.Context
import androidx.annotation.StringRes
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.engine.EngineException
import io.github.shourovrm.rowcraft.files.UnsupportedFileException
import io.github.shourovrm.rowcraft.files.WriteFailedException
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Runs the app's work and turns its failures into messages for the user. */
class Tasks(private val scope: CoroutineScope, private val context: Context) {
    private val queue = Channel<String>(Channel.BUFFERED)
    val messages = queue.receiveAsFlow()

    fun launch(block: suspend () -> Unit): Job = scope.launch { report(block) }

    suspend fun report(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: WriteFailedException) {
            show(context.getString(R.string.app_write_failed, e.message))
        } catch (e: UnsupportedFileException) {
            show(context.getString(R.string.app_not_spreadsheet, e.message))
        } catch (expected: FileNotFoundException) {
            show(R.string.app_file_gone)
        } catch (e: IOException) {
            show(context.getString(R.string.app_file_failed, e.message))
        } catch (expected: SecurityException) {
            show(R.string.app_file_gone)
        } catch (e: EngineException) {
            show(e.message.orEmpty())
        }
    }

    fun show(message: String) {
        queue.trySend(message)
    }

    fun show(@StringRes message: Int) = show(context.getString(message))
}
