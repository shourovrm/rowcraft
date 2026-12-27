package io.github.shourovrm.rowcraft.app

import io.github.shourovrm.rowcraft.files.FileAccess
import io.github.shourovrm.rowcraft.files.RecentFile
import io.github.shourovrm.rowcraft.files.RecoveryEntry
import io.github.shourovrm.rowcraft.files.RecoveryStore
import io.github.shourovrm.rowcraft.files.isNewerThanFile
import java.io.IOException

data class RecentRow(val file: RecentFile, val missing: Boolean)

data class StartEntries(
    val recents: List<RecentRow> = emptyList(),
    val recoveries: List<RecoveryEntry> = emptyList()
)

/** What the start screen lists. Reads files, so not for the main thread. */
fun startEntries(
    files: FileAccess,
    recovery: RecoveryStore,
    recents: List<RecentFile>
): StartEntries = StartEntries(
    recents = recents.map { RecentRow(it, missing = !exists(files, it.uri)) },
    recoveries = recovery.entries().filter { entry ->
        isNewerThanFile(entry, entry.uri?.let { modified(files, it) })
    }
)

private fun exists(files: FileAccess, uri: String): Boolean = try {
    files.describe(uri)
    true
} catch (expected: IOException) {
    false
} catch (expected: SecurityException) {
    false
}

/** Null when the file cannot say or is gone: its recovery copy is then worth offering. */
private fun modified(files: FileAccess, uri: String): Long? = try {
    files.describe(uri).modified
} catch (expected: IOException) {
    null
} catch (expected: SecurityException) {
    null
}
