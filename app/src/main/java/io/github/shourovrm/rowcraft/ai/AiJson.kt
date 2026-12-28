package io.github.shourovrm.rowcraft.ai

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * JSON as plain maps and lists. It is an interface because org.json comes with Android and
 * does nothing in unit tests.
 */
interface AiJson {
    fun write(value: Map<String, Any>): String

    fun read(text: String): Map<String, Any?>
}

object AndroidAiJson : AiJson {
    override fun write(value: Map<String, Any>): String = JSONObject(value).toString()

    override fun read(text: String): Map<String, Any?> = try {
        JSONObject(text).toMap()
    } catch (_: JSONException) {
        // The parser's message quotes the text, which may be part of an answer.
        throw AiException(AiFailure.FAILED, "The reply is not JSON")
    }

    private fun JSONObject.toMap(): Map<String, Any?> =
        keys().asSequence().associateWith { plain(get(it)) }

    private fun plain(value: Any?): Any? = when (value) {
        is JSONObject -> value.toMap()
        is JSONArray -> List(value.length()) { plain(value.get(it)) }
        JSONObject.NULL -> null
        else -> value
    }
}

internal fun Map<*, *>.child(key: String): Map<*, *>? = get(key) as? Map<*, *>

internal fun Map<*, *>.string(key: String): String? = get(key) as? String

internal fun Map<*, *>.children(key: String): List<Map<*, *>> =
    (get(key) as? List<*>).orEmpty().filterIsInstance<Map<*, *>>()
