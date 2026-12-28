package io.github.shourovrm.rowcraft.ai

import kotlinx.coroutines.flow.Flow

private const val MAX_TOKENS = 16_000
internal const val ANTHROPIC_VERSION = "2023-06-01"

/** The models that let thinking be turned off; the others only let it be turned down. */
private val CAN_SKIP_THINKING = Regex("claude-(haiku-.*|(sonnet|opus)-4.*|sonnet-5(-\\d{8})?)")

/** The Messages API. No temperature is sent: the current models refuse it. */
internal class AnthropicClient(
    override val model: AiModel,
    private val url: String,
    private val key: String,
    private val json: AiJson
) : AiClient {
    override val provider = AiProvider.ANTHROPIC

    override fun answer(request: AiRequest): Flow<String> {
        val body = json.write(anthropicBody(model.id, request))
        return streamAnswer(AiHttpRequest(url, anthropicHeaders(key), body), json, ::anthropicPiece)
    }
}

internal fun anthropicHeaders(key: String): Map<String, String> =
    mapOf("x-api-key" to key, "anthropic-version" to ANTHROPIC_VERSION)

internal fun anthropicBody(model: String, request: AiRequest): Map<String, Any> {
    val common = mapOf(
        "model" to model,
        "max_tokens" to MAX_TOKENS,
        "system" to request.instructions,
        "messages" to request.messages.map {
            mapOf("role" to if (it.fromUser) "user" else "assistant", "content" to it.text)
        },
        "stream" to true
    )
    if (CAN_SKIP_THINKING.matches(model)) {
        return common + ("thinking" to mapOf("type" to "disabled"))
    }
    return common + ("output_config" to mapOf("effort" to "low"))
}

internal fun anthropicPiece(event: Map<String, Any?>): AiPiece = when (event.string("type")) {
    "content_block_delta" -> AiPiece(event.child("delta")?.string("text").orEmpty())
    "message_delta" -> anthropicEnd(event.child("delta")?.string("stop_reason"))
    "error" -> throw anthropicStreamError(event.child("error")?.string("type"))
    else -> AiPiece()
}

private fun anthropicEnd(reason: String?): AiPiece = when (reason) {
    null -> AiPiece()
    "end_turn", "stop_sequence" -> AiPiece(complete = true)
    "max_tokens", "model_context_window_exceeded" ->
        throw AiException(AiFailure.CUT_SHORT, "The answer reached its length limit")
    else -> throw AiException(AiFailure.FAILED, "The answer stopped: $reason")
}

private fun anthropicStreamError(type: String?): AiException {
    val failure = if (type == "rate_limit_error") AiFailure.LIMIT_REACHED else AiFailure.FAILED
    return AiException(failure, "Stream error: $type")
}
