package io.github.shourovrm.rowcraft.files

/**
 * The folder shown under a recent file's name. A document id such as `primary:Work/budget.xlsx`
 * holds its path; other providers' ids do not, so [source], the providing app, is shown.
 */
fun folderName(documentId: String?, source: String): String {
    val path = documentId?.substringAfter(':', "").orEmpty()
    if ('/' !in path) return source
    return path.substringBeforeLast('/')
}
