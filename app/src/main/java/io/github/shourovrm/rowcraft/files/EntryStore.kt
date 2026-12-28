package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.CellEntry
import java.io.File
import java.util.Properties

/**
 * The half-typed entry of a workbook, in private storage: `<id>.entry`. Its text is encrypted, as
 * the workbook may have a password.
 */
class EntryStore(private val folder: File, private val cipher: TextCipher = KeystoreCipher) {
    fun write(id: String, entry: CellEntry) {
        val properties = Properties()
        properties["sheet"] = entry.sheet.toString()
        properties["row"] = entry.row.toString()
        properties["column"] = entry.column.toString()
        properties["caret"] = entry.caret.toString()
        properties["encrypted"] = cipher.encrypt(entry.text)
        replaceFile(file(id)) { properties.store(it, null) }
    }

    /** Null when nothing is stored, a power cut emptied what was, or it cannot be decrypted. */
    fun read(id: String): CellEntry? {
        val stored = file(id)
        // A missing file has no length either.
        if (stored.length() == 0L) return null
        val properties = readProperties(stored)
        return properties.getProperty("encrypted")?.let(cipher::decrypt)?.let { text ->
            CellEntry(
                sheet = properties.getProperty("sheet").toInt(),
                row = properties.getProperty("row").toInt(),
                column = properties.getProperty("column").toInt(),
                text = text,
                caret = properties.getProperty("caret").toInt()
            )
        }
    }

    fun discard(id: String) = deleteFile(file(id))

    private fun file(id: String) = File(folder, "$id.entry")
}
