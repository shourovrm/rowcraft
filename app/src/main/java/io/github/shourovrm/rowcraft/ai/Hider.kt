package io.github.shourovrm.rowcraft.ai

import java.text.Normalizer

private val EMAIL = Regex("[\\p{L}\\p{Nd}._%+-]+@[\\p{L}\\p{Nd}.-]+\\.\\p{L}{2,}")

/** Digits, maybe grouped by single spaces, hyphens or brackets, as phones and accounts are. */
private val DIGITS = Regex(
    "(?<![\\p{L}\\p{Nd}])(?<!\\p{Nd}[.,])" +
        // An opening bracket belongs to the number only when it closes within it.
        "\\+?(?:\\(\\p{Nd}+\\)[ -]?(?=\\p{Nd}))?" +
        "\\p{Nd}+(?:(?:-|\\)[ -]?| ?\\(|[ ](?=\\p{Nd}{3}))\\p{Nd}+)*" +
        "(?![\\p{Nd}%A-Za-z]|[.,]\\p{Nd})"
)
private val DATE_OR_YEARS = Regex(
    "\\p{Nd}{4}-\\p{Nd}{1,2}-\\p{Nd}{1,2}|\\p{Nd}{1,2}-\\p{Nd}{1,2}-\\p{Nd}{4}|" +
        "(?:19|20|১৯|২০)\\p{Nd}{2}(?:[ -](?:19|20|১৯|২০)\\p{Nd}{2})+"
)
private val MONEY_BEFORE = Regex("(?i)(?:৳|\\$|€|£|₹|\\btk\\.?|\\bbdt|\\busd|টাকা)\\s*$")
private val MONEY_AFTER = Regex("(?i)^\\s*(?:/-|taka\\b|tk\\b|bdt\\b|টাকা)")

private val LABEL = Regex(
    "\\[\\s*(EMAIL|PHONE|NUMBER|NAME|PRIVATE)[\\s_]*(\\p{Nd}+)\\s*]",
    RegexOption.IGNORE_CASE
)

/** Bangladeshi mobile numbers. */
private val PHONE_STARTS = listOf("01", "8801")

private const val SHORTEST_PHONE = 7
private const val SHORTEST_NUMBER = 8

/** The Bangla letters that Unicode also writes as two characters, which look the same. */
private val TWO_SPELLINGS = ('ঀ'..'৾').map { it.toString() }
    .associateWith { Normalizer.normalize(it, Normalizer.Form.NFD) }
    .filter { (one, two) -> one != two }

/** A pattern for [word], whichever way its Bangla letters are written. */
private fun inEitherSpelling(word: String): String {
    var pattern = word
    for ((one, two) in TWO_SPELLINGS) pattern = pattern.replace(two, one)
    pattern = Regex.escape(pattern)
    // Regex.escape puts the word in a literal stretch, which each choice interrupts.
    for ((one, two) in TWO_SPELLINGS) {
        pattern = pattern.replace(one, "\\E(?:$one|$two)\\Q")
    }
    return pattern
}

private data class Hidden(val range: IntRange, val kind: String)

/**
 * Puts labels in place of what must not leave the phone, and the values back into answers. One
 * [Hider] serves one conversation, so a value keeps its label from request to request.
 */
internal class Hider {
    private val labels = mutableMapOf<String, String>()
    private val values = mutableMapOf<String, String>()

    /** [privateWords] are hidden whatever the preferences say. */
    fun hide(
        text: String,
        preferences: AiPreferences,
        privateWords: Collection<String> = emptyList()
    ): String {
        var result = text
        val found = find(text, preferences, privateWords)
            .map { it to label(it.kind, text.substring(it.range)) }
        for ((hidden, label) in found.asReversed()) {
            result = result.replaceRange(hidden.range, label)
        }
        return result
    }

    /** Labels nobody gave out stay as they are. */
    fun restore(text: String): String = LABEL.replace(text) { match ->
        val (kind, number) = match.destructured
        values["[${kind.uppercase()} ${number.toIntOrNull()}]"] ?: match.value
    }

    private fun label(kind: String, value: String): String = labels.getOrPut(value) {
        val number = values.keys.count { it.startsWith("[$kind ") } + 1
        "[$kind $number]".also { values[it] = value }
    }

    /** In reading order, none overlapping another. */
    private fun find(
        text: String,
        preferences: AiPreferences,
        privateWords: Collection<String>
    ): List<Hidden> {
        val found = words(text, privateWords, "PRIVATE").toMutableList()
        if (preferences.hideNumbers) {
            found += EMAIL.findAll(text).map { Hidden(it.range, "EMAIL") }
        }
        if (preferences.hideWords) found += words(text, preferences.hiddenWords, "NAME")
        if (preferences.hideNumbers) found += numbers(text)

        val apart = mutableListOf<Hidden>()
        for (next in found) {
            val overlaps = apart.any {
                it.range.first <= next.range.last && next.range.first <= it.range.last
            }
            if (!overlaps) apart += next
        }
        return apart.sortedBy { it.range.first }
    }

    private fun words(text: String, words: Collection<String>, kind: String): List<Hidden> {
        val longestFirst = words.map { it.trim() }.filter { it.isNotEmpty() }
            .sortedByDescending { it.length }
        return longestFirst.flatMap { word ->
            // Bangla endings are written onto the name, as in রহিমের, so they may follow it.
            val name = Regex(
                "(?<![\\p{L}\\p{M}\\p{Nd}])${inEitherSpelling(word)}" +
                    "(?!(?!\\p{IsBengali})[\\p{L}\\p{M}\\p{Nd}])",
                RegexOption.IGNORE_CASE
            )
            name.findAll(text).map { Hidden(it.range, kind) }
        }
    }

    private fun numbers(text: String): List<Hidden> = DIGITS.findAll(text).mapNotNull { match ->
        kindOfNumber(text, match)?.let { Hidden(match.range, it) }
    }.toList()

    private fun isMoney(text: String, range: IntRange): Boolean =
        MONEY_BEFORE.containsMatchIn(text.substring(0, range.first)) ||
            MONEY_AFTER.containsMatchIn(text.substring(range.last + 1))

    /** Null for what stays: amounts of money, dates, years and short numbers. */
    private fun kindOfNumber(text: String, match: MatchResult): String? {
        val value = match.value
        if (isMoney(text, match.range) || DATE_OR_YEARS.matches(value)) return null

        val digits = value.filter { it.isDigit() }.map { it.digitToInt() }.joinToString("")
        val phone = value.startsWith("+") ||
            value.contains('(') ||
            PHONE_STARTS.any { digits.startsWith(it) }
        return when {
            phone && digits.length >= SHORTEST_PHONE -> "PHONE"
            digits.length >= SHORTEST_NUMBER -> "NUMBER"
            else -> null
        }
    }
}
