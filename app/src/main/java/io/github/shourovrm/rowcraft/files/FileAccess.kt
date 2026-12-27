package io.github.shourovrm.rowcraft.files

import java.io.File
import java.io.IOException

data class FileDetails(
    val name: String,
    val mime: String?,
    val writable: Boolean,
    /** The folder, or the app the file comes from. */
    val folder: String,
    val modified: Long?
)

/** The files behind content URIs. */
interface FileAccess {
    /** Throws [IOException] when the file is gone or unreadable. */
    fun describe(uri: String): FileDetails

    fun copyTo(uri: String, target: File)

    /** Replaces the file's content; throws unless all of [bytes] arrived. */
    fun write(uri: String, bytes: ByteArray)
}
