package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.jsonObject
import io.github.shourovrm.rowcraft.document.latinDigits

// Margins in inches, as the desktop programs have them.
private const val NORMAL_SIDE = 0.7
private const val PAGE_EDGE = 0.75
private const val EDGE_TEXT = 0.3
private const val WIDE = 1.0
private const val WIDE_TEXT = 0.5
private const val NARROW = 0.25
private const val FULL_SCALE = 100

/** Left, right, top, bottom, header and footer. */
enum class Margins(val inches: List<Double>) {
    NORMAL(listOf(NORMAL_SIDE, NORMAL_SIDE, PAGE_EDGE, PAGE_EDGE, EDGE_TEXT, EDGE_TEXT)),
    WIDE_MARGINS(listOf(WIDE, WIDE, WIDE, WIDE, WIDE_TEXT, WIDE_TEXT)),
    NARROW_MARGINS(listOf(NARROW, NARROW, PAGE_EDGE, PAGE_EDGE, EDGE_TEXT, EDGE_TEXT))
}

private val marginNames = listOf("left", "right", "top", "bottom", "header", "footer")

enum class Fit(val params: List<Pair<String, Any>>) {
    ACTUAL_SIZE(listOf("fitToPage" to false, "scale" to FULL_SCALE)),
    ONE_PAGE(listOf("fitToPage" to true)),
    ONE_PAGE_WIDE(listOf("fitWidth" to 1, "fitHeight" to 0))
}

/**
 * Page setup changes. The engine cannot say what the sheet has now without writing it, so each
 * setting is null or blank to keep it.
 */
data class PageDraft(
    val orientation: String? = null,
    val paper: String? = null,
    val margins: Margins? = null,
    val fit: Fit? = null,
    /** A range, or blank to clear the area. */
    val printArea: String? = null,
    /** Such as `1:2`. */
    val headingRows: String = "",
    val gridlines: Boolean? = null
)

private val rowSpan = Regex("""\d+:\d+""")

fun headingRowsAreValid(typed: String): Boolean =
    typed.isBlank() || rowSpan.matches(latinDigits(typed.trim()))

/** Null when nothing was chosen. */
fun pageSetupCommand(draft: PageDraft): Command? {
    val margins = draft.margins?.let { marginNames.zip(it.inches).toMap() }
    val params = listOf(
        "orientation" to draft.orientation,
        "paper" to draft.paper,
        "margins" to margins,
        "printArea" to draft.printArea,
        "titleRows" to latinDigits(draft.headingRows.trim()).ifEmpty { null },
        "gridlines" to draft.gridlines
    ) + draft.fit?.params.orEmpty()
    val chosen = params.filter { it.second != null }
    if (chosen.isEmpty()) return null
    return Command("pageLayout.pageSetup", jsonObject(chosen))
}
