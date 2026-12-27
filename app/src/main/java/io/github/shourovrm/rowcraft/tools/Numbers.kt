package io.github.shourovrm.rowcraft.tools

private const val BANGLA_ZERO = '০'
private const val BANGLA_NINE = '৯'
private const val RGB_MASK = 0xFFFFFF
private val decimal = Regex("""-?(\d+(\.\d*)?|\.\d+)""")

/** Bangla digits as Latin ones; everything else stays. */
fun latinDigits(text: String): String = text
    .map { if (it in BANGLA_ZERO..BANGLA_NINE) '0' + (it - BANGLA_ZERO) else it }
    .joinToString("")

/**
 * A number as people type it: a comma or a point before the decimals, Latin or Bangla digits.
 * Null when it is not a number.
 */
fun parseDecimal(text: String): Double? {
    val latin = latinDigits(text.trim()).replace(',', '.')
    return latin.takeIf(decimal::matches)?.toDouble()
}

/** What the engine is given for a typed value: a number in its form, any other text unchanged. */
fun typedValue(text: String): String {
    val number = parseDecimal(text) ?: return text
    val whole = number.toLong()
    return if (number == whole.toDouble()) whole.toString() else number.toString()
}

/** `#RRGGBB` for an ARGB colour. */
fun hexColor(argb: Int): String = "#%06X".format(argb and RGB_MASK)
