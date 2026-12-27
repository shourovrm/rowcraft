package io.github.shourovrm.rowcraft.files

const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
const val XLSM_MIME = "application/vnd.ms-excel.sheet.macroEnabled.12"
const val CSV_MIME = "text/csv"
const val PDF_MIME = "application/pdf"

private val extensionsByMime = mapOf(
    XLSX_MIME to "xlsx",
    XLSM_MIME to "xlsm",
    "application/vnd.ms-excel.sheet.macroenabled.12" to "xlsm",
    "application/vnd.ms-excel" to "xls",
    "application/vnd.ms-excel.sheet.binary.macroEnabled.12" to "xlsb",
    "application/vnd.ms-excel.sheet.binary.macroenabled.12" to "xlsb",
    "application/vnd.oasis.opendocument.spreadsheet" to "ods",
    CSV_MIME to "csv",
    "text/comma-separated-values" to "csv",
    "text/tab-separated-values" to "tsv"
)

/**
 * What the file picker offers: every type the engine opens. Some providers only call a file
 * `application/octet-stream`; its name then has to tell.
 */
val openMimeTypes: List<String> = extensionsByMime.keys.toList() + "application/octet-stream"

/**
 * The ending the engine picks its reader by, or null when this is no spreadsheet. Some providers
 * leave it out of the name.
 */
fun openExtension(name: String, mime: String?): String? {
    val fromName = extensionOf(name)
    if (fromName in extensionsByMime.values) return fromName
    return extensionsByMime[mime]
}

/** The engine can write this file as it is; other kinds are saved as a new file. */
fun savesInPlace(name: String): Boolean = extensionOf(name) in setOf("xlsx", "xlsm")

/** The engine reads only the data and the last results of these. */
fun opensAsValues(name: String): Boolean = extensionOf(name) in setOf("xlsb", "ods")

/** The name a workbook is saved under: .xlsm keeps its macros, everything else is .xlsx. */
fun saveName(name: String): String =
    if (extensionOf(name) == "xlsm") name else withExtension(name, "xlsx")

fun saveMime(name: String): String = if (extensionOf(name) == "xlsm") XLSM_MIME else XLSX_MIME

fun withExtension(name: String, extension: String): String {
    val stem = if ('.' in name) name.substringBeforeLast('.') else name
    return "$stem.$extension"
}

private fun extensionOf(name: String) = name.substringAfterLast('.', "").lowercase()
