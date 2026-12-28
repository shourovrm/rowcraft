package io.github.shourovrm.rowcraft.files

/**
 * Where the open workbook came from and whether its file holds what the engine calls saved.
 * [id] names its recovery copy.
 */
data class OpenDocument(
    val id: String,
    val name: String,
    val uri: String? = null,
    val writable: Boolean = false,
    /** The file lacks content even with no new edits: a recovered copy, or a failed write. */
    val unwritten: Boolean = false,
    val writeFailed: Boolean = false,
    /** Kept in memory only; saved files and recovery copies are encrypted with it. */
    val password: String? = null,
    /** The password was set, changed or removed since the file was written. */
    val newPassword: Boolean = false
) {
    /** Saving has to ask where: there is no file, or it cannot be written as it is. */
    val needsPlace: Boolean get() = uri == null || !writable || !savesInPlace(name)

    /** A failed write stops autosave until the user saves successfully. */
    fun canAutosave(settingOn: Boolean): Boolean = settingOn && !needsPlace && !writeFailed

    /** Only an Excel workbook can have a password. */
    fun passwordFor(fileName: String): String? = password.takeIf { savesInPlace(fileName) }

    // The generated one would put the password into a log or an error message.
    override fun toString(): String = "OpenDocument(id=$id, name=$name)"
}
