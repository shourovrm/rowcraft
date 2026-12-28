package io.github.shourovrm.rowcraft.tools

import org.json.JSONArray
import org.json.JSONObject

// The engine's JSON answers. org.json is a stub in unit tests, so only reading lives here.

/** The hits of `edit.find` with `all`, as sheet name and cell name. */
fun parseFound(json: String): List<Pair<String, String>> =
    JSONObject(json).getJSONArray("results").objects()
        .map { it.getString("sheet") to it.getString("cell") }

fun parseReplaced(json: String): Int = JSONObject(json).optInt("replaced")

fun parseNames(json: String): List<NamedRange> = JSONArray(json).objects().map {
    NamedRange(it.getString("name"), it.getString("refersTo"), it.getString("scope"))
}

/** The used range of sheet `name` in `document.inspect`; null for an empty sheet. */
fun parseUsedRange(json: String, name: String): String? =
    JSONObject(json).getJSONArray("sheets").objects()
        .firstOrNull { it.getString("name") == name }
        ?.takeIf { !it.isNull("usedRange") }
        ?.getString("usedRange")

private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

/** A rule's cell style; empty for a rule without one. */
fun parseStyle(json: String): Map<String, Any?> =
    if (json.isEmpty()) emptyMap() else JSONObject(json).values()

private fun JSONObject.values(): Map<String, Any?> =
    keys().asSequence().associateWith { plain(get(it)) }

private fun plain(value: Any): Any? = when (value) {
    JSONObject.NULL -> null
    is JSONObject -> value.values()
    is JSONArray -> List(value.length()) { plain(value.get(it)) }
    else -> value
}
