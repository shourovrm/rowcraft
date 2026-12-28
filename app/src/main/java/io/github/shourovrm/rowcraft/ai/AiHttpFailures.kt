package io.github.shourovrm.rowcraft.ai

import java.net.HttpURLConnection

private const val PAYMENT_REQUIRED = 402
private const val TOO_MANY_REQUESTS = 429

/** Codes and types that say the request was too long, at any of the providers. */
private val TOO_LONG_CODES =
    setOf("context_length_exceeded", "max_tokens_exceeded", "request_too_large")

/**
 * What a refused request means. [body] is the provider's error reply. Its message is only
 * searched, never kept, because it can quote what was sent.
 */
internal fun httpFailure(status: Int, body: Map<String, Any?>): AiException {
    val error = body.child("error") ?: body.children("errors").firstOrNull().orEmpty()
    val codes = listOfNotNull(
        error.string("code"),
        error.string("type"),
        error.child("metadata")?.string("error_type")
    )
    val message = error.string("message").orEmpty()
    val failure = when {
        codes.any { it in TOO_LONG_CODES } -> AiFailure.TOO_LONG
        "prompt is too long" in message -> AiFailure.TOO_LONG
        // Anthropic answers 400 when the account has no credit left.
        "credit balance" in message -> AiFailure.LIMIT_REACHED
        else -> statusFailure(status)
    }
    return AiException(failure, (listOf("HTTP $status") + codes).joinToString(" "))
}

private fun statusFailure(status: Int): AiFailure = when (status) {
    HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_FORBIDDEN -> AiFailure.BAD_KEY
    PAYMENT_REQUIRED, TOO_MANY_REQUESTS -> AiFailure.LIMIT_REACHED
    HttpURLConnection.HTTP_ENTITY_TOO_LARGE -> AiFailure.TOO_LONG
    else -> AiFailure.FAILED
}
