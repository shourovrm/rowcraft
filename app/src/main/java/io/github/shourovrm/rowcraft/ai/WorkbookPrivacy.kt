package io.github.shourovrm.rowcraft.ai

import android.content.SharedPreferences
import androidx.core.content.edit

private const val BLOCKED = "ai_blocked_workbooks"
private const val PRIVATE_COLUMNS = "ai_private_columns "

/** [names] gives every name the open workbook is known by. */
class WorkbookPrivacy(
    private val preferences: SharedPreferences,
    private val names: () -> Set<String>
) : AiPrivacy {
    override var blocked: Boolean
        get() = names().any { it in read(BLOCKED) }
        set(value) {
            val workbooks = if (value) read(BLOCKED) + names() else read(BLOCKED) - names()
            preferences.edit { putStringSet(BLOCKED, workbooks) }
        }

    override fun privateColumns(sheet: String): Set<String> = privateEntries()
        .filter { it.startsWith(entry(sheet, "")) }
        .map { it.removePrefix(entry(sheet, "")) }
        .toSet()

    override fun setPrivate(sheet: String, column: String, private: Boolean) {
        val entry = entry(sheet, column)
        save(if (private) privateEntries() + entry else privateEntries() - entry)
    }

    /** Keeps what was chosen under a name the workbook was just given. */
    fun followNames() {
        if (blocked) blocked = true
        val entries = privateEntries()
        if (entries.isNotEmpty()) save(entries)
    }

    // A sheet's name holds no line break, so the first one ends it; a heading may hold more.
    private fun entry(sheet: String, column: String) = "$sheet\n$column"

    private fun privateEntries(): Set<String> =
        names().flatMap { read(PRIVATE_COLUMNS + it) }.toSet()

    private fun save(entries: Set<String>) {
        preferences.edit { names().forEach { putStringSet(PRIVATE_COLUMNS + it, entries) } }
    }

    private fun read(key: String): Set<String> = preferences.getStringSet(key, null).orEmpty()
}
