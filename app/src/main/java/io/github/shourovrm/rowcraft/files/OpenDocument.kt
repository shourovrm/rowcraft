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
    /** Opened with a password; the user has not yet agreed to save without it. */
    val losesPassword: Boolean = false
) {
    /** Saving has to ask where: there is no file, or it cannot be written as it is. */
    val needsPlace: Boolean get() = uri == null || !writable || !savesInPlace(name)

    /** A failed write stops autosave until the user saves successfully. */
    fun canAutosave(settingOn: Boolean): Boolean =
        settingOn && !needsPlace && !writeFailed && !losesPassword
}
