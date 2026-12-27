package io.github.shourovrm.rowcraft.files

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * Writes [target] aside and renames it into place, so a crash or a power cut while writing leaves
 * the earlier file.
 */
fun replaceFile(target: File, write: (OutputStream) -> Unit) {
    val folder = target.absoluteFile.parentFile ?: throw IOException("No folder for $target")
    if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Cannot create $folder")
    val aside = File(folder, "${target.name}.new")
    aside.outputStream().use {
        write(it)
        // Renamed before it is on the disk, it could be empty after a power cut.
        it.fd.sync()
    }
    Files.move(aside.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
}

fun deleteFile(file: File) {
    if (file.exists() && !file.delete()) throw IOException("Cannot delete $file")
}

fun readProperties(file: File): Properties {
    val properties = Properties()
    file.inputStream().use { properties.load(it) }
    return properties
}
