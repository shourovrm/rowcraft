package io.github.shourovrm.rowcraft.ai

private val FIELD = Regex("(FORMULA|FORMAT|NOTE|CANNOT)\\s*:\\s*(.*)", RegexOption.IGNORE_CASE)
private val NUMBERED = Regex("(\\p{Nd}+)\\s*:\\s*(.*)")

private const val LONGEST_FORMAT = 50
private val LONG_FIELDS = setOf("NOTE", "CANNOT")

/** An answer about a formula. */
internal sealed interface AiReply {
    data class Cannot(val reason: String) : AiReply

    /** [formula] is null when the answer holds none; [note] is empty when it has none. */
    data class Lines(val formula: String?, val format: String, val note: String) : AiReply
}

/** The lines that say something: no code fences, surrounding backticks or blank lines. */
private fun meaningfulLines(answer: String): List<String> = answer.lines()
    .map { it.trim() }
    .filterNot { it.startsWith("```") }
    .map { it.trim('`').trim() }
    .filter { it.isNotEmpty() }

/** Null when the answer holds none of the lines asked for. */
internal fun readReply(answer: String): AiReply? {
    val fields = fields(meaningfulLines(answer))
    val cannot = fields["CANNOT"]
    val formula = fields["FORMULA"]?.takeIf { it.isNotEmpty() }
    val note = fields["NOTE"].orEmpty()
    val format = fields["FORMAT"]?.takeIf { it.length in 1..LONGEST_FORMAT } ?: "General"
    return when {
        cannot != null -> AiReply.Cannot(cannot)
        formula == null && note.isEmpty() -> null
        else -> AiReply.Lines(formula?.let { "=" + it.removePrefix("=") }, format, note)
    }
}

/** What follows each keyword. A note or reason may go on over further lines. */
private fun fields(lines: List<String>): Map<String, String> {
    val fields = mutableMapOf<String, String>()
    var keyword = ""
    for (line in lines) {
        val match = FIELD.matchEntire(line)
        when {
            match != null -> {
                keyword = match.groupValues[1].uppercase()
                fields.putIfAbsent(keyword, match.groupValues[2].trim('`').trim())
            }

            keyword in LONG_FIELDS -> fields[keyword] = "${fields[keyword]}\n$line".trim()
        }
    }
    return fields
}

/** The new texts by their numbers in the list sent. Null when the answer cannot be read. */
internal fun readNumbered(answer: String): Map<Int, String>? {
    val lines = meaningfulLines(answer)
    val found = lines.mapNotNull { NUMBERED.matchEntire(it) }
    val nothing = lines.any { it.trimEnd('.').equals("nothing to change", ignoreCase = true) }
    if (found.isEmpty() && !nothing) return null
    return found.mapNotNull { match ->
        val (number, text) = match.destructured
        number.toIntOrNull()?.let { it to text }
    }.toMap()
}
