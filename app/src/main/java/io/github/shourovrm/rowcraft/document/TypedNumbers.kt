package io.github.shourovrm.rowcraft.document

private const val BANGLA_ZERO = '০'
private const val BANGLA_NINE = '৯'
private val decimal = Regex("""-?(\d+(\.\d*)?|\.\d+)""")

/** `1,000` and `1,00,000.5`: the last group has three digits. */
private val grouped = Regex("""-?\d{1,3}(,\d{2,3})*,\d{3}(\.\d*)?""")

/** Bangla digits as Latin ones; everything else stays. */
fun latinDigits(text: String): String = text
    .map { if (it in BANGLA_ZERO..BANGLA_NINE) '0' + (it - BANGLA_ZERO) else it }
    .joinToString("")

/**
 * A number as people type it, in Latin or Bangla digits. A comma groups thousands where it can,
 * as it does in a cell; otherwise it stands before the decimals. Null when it is not a number.
 */
fun parseDecimal(text: String): Double? {
    val latin = latinDigits(text.trim())
    val plain = if (grouped.matches(latin)) latin.replace(",", "") else latin.replace(',', '.')
    return plain.takeIf(decimal::matches)?.toDouble()
}
