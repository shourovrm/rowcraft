package io.github.shourovrm.rowcraft.ai

import java.io.BufferedReader
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CONNECT_TIMEOUT_MS = 20_000
private const val SILENCE_TIMEOUT_MS = 60_000
private const val DATA_PREFIX = "data:"
private const val END_OF_STREAM = "[DONE]"

/** A request with a [body] is sent as POST, one without as GET. */
internal class AiHttpRequest(
    val url: String,
    val headers: Map<String, String>,
    val body: String? = null
)

/** One event of a streamed answer: its text, and whether the answer is now complete. */
internal data class AiPiece(val text: String = "", val complete: Boolean = false)

/** Sends [request] and gives the reply to [read]. Cancelling closes the connection at once. */
internal suspend fun <T> exchange(
    request: AiHttpRequest,
    json: AiJson,
    read: suspend (BufferedReader) -> T
): T = withContext(Dispatchers.IO) {
    val connection = URL(request.url).openConnection() as HttpURLConnection
    // Reading blocks its thread, so another coroutine has to close the connection.
    val closer = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            connection.disconnect()
        }
    }
    try {
        connection.send(request)
        connection.requireOk(json)
        connection.inputStream.bufferedReader().use { read(it) }
    } catch (error: AiException) {
        throw error
    } catch (error: IOException) {
        ensureActive()
        throw AiException(AiFailure.OFFLINE, "Network error").apply { initCause(error) }
    } finally {
        closer.cancel()
    }
}

/**
 * The text of a server-sent event stream; [piece] reads one event. A stream that ends before
 * [piece] has seen the answer's end was cut.
 */
internal fun streamAnswer(
    request: AiHttpRequest,
    json: AiJson,
    piece: (Map<String, Any?>) -> AiPiece
): Flow<String> = channelFlow {
    exchange(request, json) { reader ->
        var complete = false
        for (data in reader.eventData()) {
            val next = piece(json.read(data))
            if (next.text.isNotEmpty()) send(next.text)
            complete = complete || next.complete
        }
        if (!complete) throw AiException(AiFailure.CUT_SHORT, "The stream ended early")
    }
}

private fun BufferedReader.eventData(): Sequence<String> = lineSequence()
    .filter { it.startsWith(DATA_PREFIX) }
    .map { it.removePrefix(DATA_PREFIX).trim() }
    .takeWhile { it != END_OF_STREAM }

private fun HttpURLConnection.send(request: AiHttpRequest) {
    connectTimeout = CONNECT_TIMEOUT_MS
    readTimeout = SILENCE_TIMEOUT_MS
    // A redirect would carry the key to another address.
    instanceFollowRedirects = false
    request.headers.forEach(::setRequestProperty)
    val body = request.body ?: return
    requestMethod = "POST"
    doOutput = true
    setRequestProperty("Content-Type", "application/json")
    outputStream.use { it.write(body.toByteArray()) }
}

private fun HttpURLConnection.requireOk(json: AiJson) {
    val status = responseCode
    if (status == HttpURLConnection.HTTP_OK) return
    val body = errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
    throw httpFailure(status, readError(body, json))
}

/** An error page that is not JSON leaves only the status to go by. */
private fun readError(body: String, json: AiJson): Map<String, Any?> {
    if (!body.startsWith("{")) return emptyMap()
    return json.read(body)
}
