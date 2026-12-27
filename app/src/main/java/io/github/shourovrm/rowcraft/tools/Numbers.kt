package io.github.shourovrm.rowcraft.tools

import io.github.shourovrm.rowcraft.document.parseDecimal

private const val RGB_MASK = 0xFFFFFF

/** What the engine is given for a typed value: a number in its form, any other text unchanged. */
fun typedValue(text: String): String {
    val number = parseDecimal(text) ?: return text
    val whole = number.toLong()
    return if (number == whole.toDouble()) whole.toString() else number.toString()
}

/** `#RRGGBB` for an ARGB colour. */
fun hexColor(argb: Int): String = "#%06X".format(argb and RGB_MASK)
