package io.github.shourovrm.rowcraft

import android.app.Application
import io.github.shourovrm.rowcraft.engine.WorkbookSession
import io.github.shourovrm.rowcraft.files.deleteOldFiles
import io.github.shourovrm.rowcraft.files.shareFolder
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/** Room for the engine's recursion through deeply nested formulas; the default is about 1 MB. */
private const val ENGINE_STACK_BYTES = 16L * 1024 * 1024

class RowCraftApplication : Application() {
    /** The one thread that changes the workbook. */
    val engineThread = threadWithRoom("engine")

    /** Reads the grid, so that it scrolls while the engine calculates. */
    val gridThread = threadWithRoom("grid")

    lateinit var session: Deferred<WorkbookSession>
        private set

    override fun onCreate() {
        super.onCreate()
        session = MainScope().async(engineThread) { WorkbookSession() }
        MainScope().launch(Dispatchers.IO) {
            deleteOldFiles(shareFolder(this@RowCraftApplication), System.currentTimeMillis())
        }
    }

    private fun threadWithRoom(name: String): CoroutineDispatcher = Executors
        .newSingleThreadExecutor { Thread(null, it, name, ENGINE_STACK_BYTES) }
        .asCoroutineDispatcher()
}
