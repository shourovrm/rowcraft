package io.github.shourovrm.rowcraft.app

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.shourovrm.rowcraft.RowCraftApplication
import io.github.shourovrm.rowcraft.ai.AiAccounts
import io.github.shourovrm.rowcraft.ai.AiPreferencesStore
import io.github.shourovrm.rowcraft.ai.AskAiWork
import io.github.shourovrm.rowcraft.ai.WorkbookPrivacy
import io.github.shourovrm.rowcraft.document.EngineThreads
import io.github.shourovrm.rowcraft.document.WorkbookController
import io.github.shourovrm.rowcraft.files.ContentFileAccess
import io.github.shourovrm.rowcraft.files.DocumentFiles
import io.github.shourovrm.rowcraft.files.DocumentLoader
import io.github.shourovrm.rowcraft.files.EntryStore
import io.github.shourovrm.rowcraft.files.LastOpenStore
import io.github.shourovrm.rowcraft.files.RecentStore
import io.github.shourovrm.rowcraft.files.RecoveryKeeper
import io.github.shourovrm.rowcraft.files.RecoveryStore
import io.github.shourovrm.rowcraft.files.RecoveryStores
import io.github.shourovrm.rowcraft.files.SaveScheduler
import io.github.shourovrm.rowcraft.settings.SettingsStore
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RowCraftViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RowCraftApplication
    private val preferences = app.getSharedPreferences("rowcraft", Context.MODE_PRIVATE)
    private val ready = CompletableDeferred<Workspace>()
    private val recoveryFolder = File(app.filesDir, "recovery")

    val settings = SettingsStore(preferences)
    val aiAccounts = AiAccounts(preferences)
    val aiPreferences = AiPreferencesStore(preferences)

    /** What is kept from AI models in the workbook that is open now. */
    val aiPrivacy = WorkbookPrivacy(preferences) {
        val document = workspace?.documents?.document?.value
        setOfNotNull(document?.id, document?.uri)
    }
    val tasks = Tasks(viewModelScope, app)
    val files = ContentFileAccess(app)
    val stores = RecoveryStores(
        RecoveryStore(recoveryFolder),
        EntryStore(recoveryFolder),
        LastOpenStore(File(recoveryFolder, "last.open"))
    )
    val remembered = Remembered(RecentStore(preferences), files)

    /** Null while the engine is starting. */
    var workspace by mutableStateOf<Workspace?>(null)
        private set

    val opening = Opening(ready, tasks, remembered, stores.copies::contentFile)
    val closing = Closing(ready, tasks, settings, remembered)
    val exporting = Exporting(ready, tasks, files)

    init {
        viewModelScope.launch { start() }
    }

    fun receive(intent: Intent) {
        val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        val uri = incomingUri(intent.action, intent.dataString, stream?.toString()) ?: return
        tasks.launch { files.keepAccess(Uri.parse(uri), intent.flags) }
        closing.leave { opening.open(uri) }
    }

    fun leftApp() {
        val current = workspace ?: return
        val document = current.documents.document.value
        if (document != null) {
            tasks.launch {
                withContext(NonCancellable) { current.keeper.rememberPlace(document) }
            }
        }
        current.scheduler.leftApp()
    }

    private suspend fun start() {
        val threads = EngineThreads(app.engineThread, app.gridThread)
        val controller = WorkbookController(app.session.await(), threads, viewModelScope)
        val started = buildWorkspace(controller)
        started.followEdits(viewModelScope, tasks)
        workspace = started
        viewModelScope.launch { followWorkbookNames(started) }
        val reopening = Reopening(opening, stores.lastOpen, stores.copies, files)
        opening.whileBusy { tasks.report { reopening.reopen(started) } }
        // Only now: a file another app asks for must find the reopened workbook and ask about it.
        ready.complete(started)
        settings.settings.collect { controller.edit { setAuthor(it.author) } }
    }

    /** "Save as" gives the workbook a new name, which has to keep the privacy choices. */
    private suspend fun followWorkbookNames(workspace: Workspace) {
        workspace.documents.document
            .map { it?.uri }
            .distinctUntilChanged()
            .collect { aiPrivacy.followNames() }
    }

    private fun buildWorkspace(controller: WorkbookController): Workspace {
        val keeper = RecoveryKeeper(controller, stores, Dispatchers.IO)
        val workFolder = File(app.cacheDir, "work")
        val loader = DocumentLoader(controller, files, workFolder, Dispatchers.IO)
        val documents = DocumentFiles(controller, files, loader, keeper, Dispatchers.IO)
        val scheduler = SaveScheduler(
            scope = viewModelScope,
            updateRecovery = { tasks.report { keeper.update(documents.document) } },
            autosave = { tasks.report { documents.autosave(settings.settings.value.autosave) } }
        )
        val askAi = AskAiWork(
            controller,
            aiAccounts::client,
            aiPreferences.current,
            aiPrivacy,
            viewModelScope
        )
        return Workspace(controller, documents, keeper, scheduler, askAi)
    }
}
