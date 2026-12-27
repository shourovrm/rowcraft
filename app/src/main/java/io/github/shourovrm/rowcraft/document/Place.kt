package io.github.shourovrm.rowcraft.document

/** Where the user is in the workbook: the point at the grid's top left, in sheet units. */
data class Place(
    val sheet: Int = 0,
    val x: Double = 0.0,
    val y: Double = 0.0,
    val zoom: Float = 1f,
    /** The selected cells, such as `B2:C9`. */
    val selection: String = "A1",
    val editing: Boolean = false
)
