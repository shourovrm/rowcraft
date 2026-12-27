package io.github.shourovrm.rowcraft.app

import io.github.shourovrm.rowcraft.files.ContentFileAccess
import io.github.shourovrm.rowcraft.files.RecentFile
import io.github.shourovrm.rowcraft.files.RecentStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keeps Recents to files the app can open again after it closes. */
class Remembered(val recents: RecentStore, private val files: ContentFileAccess) {
    suspend fun add(uri: String) {
        if (!files.hasKeptAccess(uri)) return
        val details = withContext(Dispatchers.IO) { files.describe(uri) }
        recents.opened(RecentFile(uri, details.name, details.folder, System.currentTimeMillis()))
    }
}
