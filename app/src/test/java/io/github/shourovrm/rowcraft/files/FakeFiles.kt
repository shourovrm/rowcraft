package io.github.shourovrm.rowcraft.files

import java.io.File
import java.io.IOException

/** Files in memory, keyed by URI. */
class FakeFiles : FileAccess {
    val contents = mutableMapOf<String, ByteArray>()
    val modified = mutableMapOf<String, Long>()
    var writeFailure: Exception? = null

    /** Runs while a write is under way. */
    var duringWrite: () -> Unit = {}

    override fun describe(uri: String): FileDetails {
        if (uri !in contents) throw IOException("Nothing at $uri")
        val name = uri.substringAfterLast('/')
        return FileDetails(name, null, writable = true, folder = "Work", modified = modified[uri])
    }

    override fun copyTo(uri: String, target: File) {
        target.parentFile?.mkdirs()
        target.writeBytes(contents.getValue(uri))
    }

    override fun write(uri: String, bytes: ByteArray) {
        writeFailure?.let { throw it }
        duringWrite()
        contents[uri] = bytes
    }
}
