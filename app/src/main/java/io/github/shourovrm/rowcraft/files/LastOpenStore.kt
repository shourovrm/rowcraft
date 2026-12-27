package io.github.shourovrm.rowcraft.files

import io.github.shourovrm.rowcraft.document.Place
import java.io.File
import java.util.Properties

/** The workbook that was open, and where the user was in it. */
data class LastOpen(val id: String, val name: String, val uri: String?, val place: Place)

/** What to open again after the app has ended with a workbook on the screen. */
class LastOpenStore(private val file: File) {
    fun write(last: LastOpen) {
        val properties = Properties()
        properties["id"] = last.id
        properties["name"] = last.name
        last.uri?.let { properties["uri"] = it }
        properties["sheet"] = last.place.sheet.toString()
        properties["x"] = last.place.x.toString()
        properties["y"] = last.place.y.toString()
        properties["zoom"] = last.place.zoom.toString()
        properties["selection"] = last.place.selection
        properties["editing"] = last.place.editing.toString()
        replaceFile(file) { properties.store(it, null) }
    }

    /**
     * Reads and forgets: a workbook that crashes the app must not be opened at every launch. It is
     * written again when the app is next left or the workbook changes.
     */
    fun take(): LastOpen? {
        // A missing file has no length either; an emptied one holds nothing to open.
        if (file.length() == 0L) return null
        val properties = readProperties(file)
        deleteFile(file)
        return LastOpen(
            id = properties.getProperty("id"),
            name = properties.getProperty("name"),
            uri = properties.getProperty("uri"),
            place = Place(
                sheet = properties.getProperty("sheet").toInt(),
                x = properties.getProperty("x").toDouble(),
                y = properties.getProperty("y").toDouble(),
                zoom = properties.getProperty("zoom").toFloat(),
                selection = properties.getProperty("selection"),
                editing = properties.getProperty("editing").toBoolean()
            )
        )
    }

    fun clear() = deleteFile(file)
}
