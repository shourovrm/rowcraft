package io.github.shourovrm.rowcraft.ai

import kotlinx.coroutines.flow.Flow

private const val TEMPERATURE = 0.2
private const val CLOUDFLARE_MAX_TOKENS = 8_000
private const val OPENROUTER_MAX_TOKENS = 16_000

/** The models that take reasoning_effort "none". */
private val OPENAI_CAN_SKIP_REASONING = listOf("gpt-6-luna", "gpt-6.1-terra")
private val OPENROUTER_CAN_SKIP_REASONING =
    listOf("anthropic/claude-haiku-5.5", "openai/gpt-6-luna")

/** The Cloudflare models that take enable_thinking. */
private val CLOUDFLARE_CAN_SKIP_THINKING = listOf("gemma-4", "glm")

/** Cloudflare, OpenAI and OpenRouter, which accept the same chat completions request. */
internal class AiChatClient(
    override val provider: AiProvider,
    override val model: AiModel,
    private val url: String,
    private val key: String,
    private val json: AiJson
) : AiClient {
    override fun answer(request: AiRequest): Flow<String> {
        val body = json.write(chatBody(provider, model.id, request))
        return streamAnswer(AiHttpRequest(url, bearer(key), body), json, ::chatPiece)
    }
}

internal fun chatBody(provider: AiProvider, model: String, request: AiRequest): Map<String, Any> {
    val instructions = mapOf("role" to "system", "content" to request.instructions)
    val messages = request.messages.map {
        mapOf("role" to if (it.fromUser) "user" else "assistant", "content" to it.text)
    }
    val common = mapOf(
        "model" to model,
        "messages" to listOf(instructions) + messages,
        "stream" to true
    )
    return common + when (provider) {
        AiProvider.CLOUDFLARE -> cloudflareOptions(model)
        AiProvider.OPENAI -> openAiOptions(model)
        AiProvider.OPENROUTER -> openRouterOptions(model)
        AiProvider.ANTHROPIC -> error("Anthropic has its own client")
    }
}

private fun cloudflareOptions(model: String): Map<String, Any> {
    // Without a limit some models stop after 256 tokens.
    val options = mapOf("temperature" to TEMPERATURE, "max_tokens" to CLOUDFLARE_MAX_TOKENS)
    if (CLOUDFLARE_CAN_SKIP_THINKING.none { it in model }) return options
    return options + ("chat_template_kwargs" to mapOf("enable_thinking" to false))
}

private fun openAiOptions(model: String): Map<String, Any> {
    val options = mapOf<String, Any>("store" to false)
    return when {
        OPENAI_CAN_SKIP_REASONING.any(model::startsWith) -> options + ("reasoning_effort" to "none")
        // The newer reasoning models refuse any temperature but their own.
        model.startsWith("gpt-4") -> options + ("temperature" to TEMPERATURE)
        else -> options
    }
}

private fun openRouterOptions(model: String): Map<String, Any> {
    val options = mapOf(
        "temperature" to TEMPERATURE,
        "max_tokens" to OPENROUTER_MAX_TOKENS,
        "provider" to mapOf("data_collection" to "deny", "zdr" to true)
    )
    if (model !in OPENROUTER_CAN_SKIP_REASONING) return options
    return options + ("reasoning" to mapOf("effort" to "none"))
}

/** Reads one chunk. An error sent in the middle of a stream comes as a chunk too. */
internal fun chatPiece(event: Map<String, Any?>): AiPiece {
    event.child("error")?.let { error ->
        throw httpFailure((error["code"] as? Number)?.toInt() ?: 0, event)
    }
    val choice = event.children("choices").firstOrNull() ?: return AiPiece()
    val delta = choice.child("delta").orEmpty()
    if (delta.string("refusal") != null) {
        throw AiException(AiFailure.FAILED, "The model refused")
    }
    return chatEnd(delta.string("content").orEmpty(), choice.string("finish_reason"))
}

private fun chatEnd(text: String, reason: String?): AiPiece = when (reason) {
    null -> AiPiece(text)
    "stop" -> AiPiece(text, complete = true)
    "length" -> throw AiException(AiFailure.CUT_SHORT, "The answer reached its length limit")
    else -> throw AiException(AiFailure.FAILED, "The answer stopped: $reason")
}
