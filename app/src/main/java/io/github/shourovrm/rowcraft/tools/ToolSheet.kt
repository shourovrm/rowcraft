package io.github.shourovrm.rowcraft.tools

/** The sheets and dialogs of this package. */
sealed interface ToolSheet {
    data object Format : ToolSheet

    data object Borders : ToolSheet

    data object NumberFormat : ToolSheet

    data object Insert : ToolSheet

    data object ConditionalFormats : ToolSheet

    data object Validation : ToolSheet

    /** The active cell's drop-down list. */
    data object Choices : ToolSheet

    data object Sort : ToolSheet

    /** The filter of the column whose heading cell is at [row], [column]. */
    data class Filter(val row: Int, val column: Int) : ToolSheet

    data object Convert : ToolSheet

    data object NamedRanges : ToolSheet

    data object Link : ToolSheet

    data object Comments : ToolSheet

    data object Table : ToolSheet

    data object RowForm : ToolSheet

    data object PivotTable : ToolSheet

    data object NewChart : ToolSheet

    data class EditChart(val id: Int) : ToolSheet

    data class FullChart(val id: Int) : ToolSheet

    data object PageSetup : ToolSheet

    data object AllSheets : ToolSheet
}

/** What a sheet asks of the screen around it. */
data class ToolHooks(
    /** Shows another sheet, or none. */
    val show: (ToolSheet?) -> Unit,
    val message: (String) -> Unit
)
