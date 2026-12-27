package io.github.shourovrm.rowcraft.files

import java.io.File
import java.util.Properties

/** What a recovery copy is a copy of. */
data class RecoveryEntry(
    val id: String,
    val name: String,
    val uri: String?,
    /** The file had a password, which neither the copy nor a saved file keeps. */
    val losesPassword: Boolean = false,
    val savedAt: Long = 0
)

/**
 * Recovery copies in private storage: `<id>.xlsx` or `<id>.xlsm` with `<id>.properties`. Both are
 * written aside and renamed.
 */
class RecoveryStore(private val folder: File) {
    fun write(entry: RecoveryEntry, bytes: ByteArray) {
        val extension = saveName(entry.name).substringAfterLast('.').lowercase()
        val content = File(folder, "${entry.id}.$extension")
        replaceFile(content) { it.write(bytes) }
        // A workbook saved as the other kind must not leave its older copy behind.
        contentFiles(entry.id).filter { it.name != content.name }.forEach(::deleteFile)
        val properties = Properties()
        properties["name"] = entry.name
        entry.uri?.let { properties["uri"] = it }
        properties["losesPassword"] = entry.losesPassword.toString()
        replaceFile(detailsFile(entry.id)) { properties.store(it, null) }
    }

    fun contentFile(id: String): File =
        contentFiles(id).firstOrNull { it.exists() } ?: contentFiles(id).last()

    /** Newest first. */
    fun entries(): List<RecoveryEntry> = folder.listFiles().orEmpty()
        // An empty copy is what a power cut left; there is nothing in it to offer.
        .filter {
            it.extension == "properties" && contentFile(it.nameWithoutExtension).length() > 0
        }
        .map { read(it) }
        .sortedByDescending { it.savedAt }

    fun discard(id: String) {
        deleteFile(detailsFile(id))
        contentFiles(id).forEach(::deleteFile)
    }

    private fun contentFiles(id: String) =
        listOf(File(folder, "$id.xlsm"), File(folder, "$id.xlsx"))

    private fun detailsFile(id: String) = File(folder, "$id.properties")

    private fun read(file: File): RecoveryEntry {
        val properties = readProperties(file)
        val id = file.nameWithoutExtension
        val content = contentFile(id)
        return RecoveryEntry(
            id = id,
            // Details lost in a power cut must not hide the copy itself.
            name = properties.getProperty("name") ?: content.name,
            uri = properties.getProperty("uri"),
            losesPassword = properties.getProperty("losesPassword").toBoolean(),
            savedAt = content.lastModified()
        )
    }
}

/** Worth offering: the file has not been written since the copy, or cannot say. */
fun isNewerThanFile(entry: RecoveryEntry, fileModified: Long?): Boolean =
    fileModified == null || entry.savedAt > fileModified
