package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.engine.CellFormat

/** A colour the menus set, with the command's word for "none of the swatches". */
enum class ColorTarget(val commandId: String, val none: String) {
    TEXT("home.fontColor", "auto"),
    FILL("home.fillColor", "none")
}

/** [swatch] is the engine's own JSON for a colour, which keeps a theme colour a theme colour. */
fun colorCommand(target: ColorTarget, swatch: String?): Command =
    Command(target.commandId, """{"color":${swatch ?: "\"${target.none}\""}}""")

enum class BorderPreset(val engineName: String) {
    BOTTOM("bottom"),
    TOP("top"),
    LEFT("left"),
    RIGHT("right"),
    INNER("inside"),
    INNER_HORIZONTAL("insideHorizontal"),
    INNER_VERTICAL("insideVertical"),
    OUTER("outside"),
    ALL("all"),
    NONE("none")
}

data class BorderLine(val style: String = "thin", val color: String? = null)

fun borderCommand(preset: BorderPreset, line: BorderLine): Command {
    if (preset == BorderPreset.NONE) {
        return command("home.borders", "preset" to preset.engineName)
    }
    return command(
        "home.borders",
        "preset" to preset.engineName,
        "style" to line.style,
        "color" to line.color
    )
}

fun currencyCode(symbol: String): String = "\"$symbol\"#,##0.00"

fun mergeCommand(format: CellFormat): Command =
    command(if (format.merged) "home.unmergeCells" else "home.mergeCenter")
