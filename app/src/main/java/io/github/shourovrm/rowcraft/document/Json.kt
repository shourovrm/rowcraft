package io.github.shourovrm.rowcraft.document

/** An engine command's parameters as JSON. Pairs whose value is null are left out. */
fun jsonObject(vararg pairs: Pair<String, Any?>): String = jsonObject(pairs.asList())

fun jsonObject(pairs: List<Pair<String, Any?>>): String = pairs
    .filter { it.second != null }
    .joinToString(",", "{", "}") { (name, value) -> "${jsonString(name)}:${jsonValue(value)}" }

private fun jsonValue(value: Any?): String = when (value) {
    null -> "null"
    is Boolean, is Number, is UInt -> value.toString()
    is String -> jsonString(value)
    is List<*> -> value.joinToString(",", "[", "]") { jsonValue(it) }
    is Map<*, *> -> value.entries.joinToString(",", "{", "}") {
        "${jsonString(it.key.toString())}:${jsonValue(it.value)}"
    }
    else -> error("no JSON for ${value::class}")
}

private fun jsonString(text: String): String = buildString {
    append('"')
    for (char in text) {
        when {
            char == '"' || char == '\\' -> append('\\').append(char)
            char < ' ' -> append("\\u%04x".format(char.code))
            else -> append(char)
        }
    }
    append('"')
}
