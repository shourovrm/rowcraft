package io.github.shourovrm.rowcraft.files

import java.net.URLDecoder
import java.net.URLEncoder

data class RecentFile(val uri: String, val name: String, val folder: String, val openedAt: Long)

private const val KEPT = 30
private const val FIELDS = 4
private const val OPENED_AT = 3

/** [file] first, without an earlier entry for the same URI. */
fun List<RecentFile>.opened(file: RecentFile): List<RecentFile> =
    (listOf(file) + removed(file.uri)).take(KEPT)

fun List<RecentFile>.removed(uri: String): List<RecentFile> = filterNot { it.uri == uri }

/** One line per file, fields percent-encoded so names may hold anything. */
fun List<RecentFile>.encoded(): String = joinToString("\n") { file ->
    listOf(file.uri, file.name, file.folder, file.openedAt.toString())
        .joinToString("\t") { URLEncoder.encode(it, "UTF-8") }
}

fun decodeRecentFiles(text: String): List<RecentFile> = text.lines()
    .filter { it.isNotEmpty() }
    .map { line ->
        val fields = line.split('\t').map { URLDecoder.decode(it, "UTF-8") }
        require(fields.size == FIELDS) { "Damaged recent files entry: $line" }
        RecentFile(fields[0], fields[1], fields[2], fields[OPENED_AT].toLong())
    }
