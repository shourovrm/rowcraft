package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.engine.ColumnOutline

/** What the user keeps from AI models in the open workbook. */
interface AiPrivacy {
    /** Ask AI may not be used on this workbook at all. */
    var blocked: Boolean

    /** The [key]s of the columns of [sheet] whose heading and contents are never sent. */
    fun privateColumns(sheet: String): Set<String>

    fun setPrivate(sheet: String, column: String, private: Boolean)
}

/** What a column is remembered by: its heading stays with it when columns are inserted. */
val ColumnOutline.key: String get() = heading.ifEmpty { name }
