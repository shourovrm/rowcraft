package io.github.shourovrm.rowcraft.grid

private const val BANGLA_ZERO = '০'
private const val BANGLA_NINE = '৯'

/** A number typed in a dialog, where a comma may stand for the point and digits be Bangla. */
fun parseDecimal(text: String): Double? {
    val latin = text.trim().replace(',', '.')
        .map { if (it in BANGLA_ZERO..BANGLA_NINE) '0' + (it - BANGLA_ZERO) else it }
        .joinToString("")
    return latin.toDoubleOrNull()?.takeIf { it.isFinite() }
}
