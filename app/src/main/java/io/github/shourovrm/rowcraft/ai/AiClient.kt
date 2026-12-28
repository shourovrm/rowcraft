package io.github.shourovrm.rowcraft.ai

import java.io.IOException
import kotlinx.coroutines.flow.Flow

/** The companies whose models can be used, each with the user's own account. */
enum class AiProvider { CLOUDFLARE, OPENAI, ANTHROPIC, OPENROUTER }

/** The units are Cloudflare's price for a million tokens; null where there is none or unknown. */
data class AiModel(
    val id: String,
    val name: String,
    val inputUnits: Int? = null,
    val outputUnits: Int? = null
)

data class AiMessage(val fromUser: Boolean, val text: String)

/** [instructions] is the system prompt; the last of [messages] is the user's. */
data class AiRequest(val instructions: String, val messages: List<AiMessage>)

enum class AiFailure {
    NOT_CONNECTED,
    OFFLINE,
    BAD_KEY,

    /** The free allowance or the account's credit is used up, or too many requests came. */
    LIMIT_REACHED,
    TOO_LONG,

    /** The answer stopped before its end, so it must not be applied. */
    CUT_SHORT,
    FAILED
}

/** [message] never holds a key or the workbook's text. */
class AiException(val failure: AiFailure, message: String) : IOException(message)

/** One connected account with its chosen model. */
interface AiClient {
    val provider: AiProvider
    val model: AiModel

    /** The answer in pieces as it is written. Fails with [AiException]; cancelling stops it. */
    fun answer(request: AiRequest): Flow<String>
}
