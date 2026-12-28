package io.github.shourovrm.rowcraft.ai

import java.net.URLEncoder
import kotlin.math.roundToInt

/** Cloudflare charges 0.011 USD for 1,000 units. */
private const val UNITS_PER_USD = 1_000 / 0.011
private const val CLOUDFLARE_PAGE_SIZE = 100

/** Parts of the names of OpenAI's models that do not write text; its list does not say. */
private val OPENAI_NOT_TEXT = listOf(
    "embedding", "whisper", "tts", "transcribe", "dall-e", "image", "audio", "realtime",
    "moderation", "sora"
)

/** The addresses of the providers; tests point them at a local server. */
data class AiAddresses(
    val cloudflare: String = "https://api.cloudflare.com/client/v4",
    val openAi: String = "https://api.openai.com/v1",
    val anthropic: String = "https://api.anthropic.com/v1",
    val openRouter: String = "https://openrouter.ai/api/v1"
)

/** Shown first in the model picker; the first one is used until another is chosen. */
val AiProvider.recommendedModels: List<AiModel>
    get() = when (this) {
        AiProvider.CLOUDFLARE -> listOf(
            AiModel(
                "@cf/google/gemma-4-26b-a4b-it",
                "Gemma 4 26B",
                inputUnits = 9091,
                outputUnits = 27273
            ),
            AiModel(
                "@cf/meta/llama-4-scout-17b-16e-instruct",
                "Llama 4 Scout",
                inputUnits = 24545,
                outputUnits = 77273
            ),
            AiModel(
                "@cf/zai-org/glm-4.7-flash",
                "GLM 4.7 Flash",
                inputUnits = 5500,
                outputUnits = 36400
            )
        )

        AiProvider.OPENAI -> listOf(
            AiModel("gpt-6-luna", "GPT-6 Luna"),
            AiModel("gpt-6.1-terra", "GPT-6.1 Terra"),
            AiModel("gpt-6.2-sol", "GPT-6.2 Sol")
        )

        AiProvider.ANTHROPIC -> listOf(
            AiModel("claude-haiku-5-5", "Claude Haiku 5.5"),
            AiModel("claude-sonnet-5-6", "Claude Sonnet 5.6"),
            AiModel("claude-opus-5-6", "Claude Opus 5.6")
        )

        AiProvider.OPENROUTER -> listOf(
            AiModel("anthropic/claude-haiku-5.5", "Claude Haiku 5.5"),
            AiModel("openai/gpt-6-luna", "GPT-6 Luna"),
            AiModel("google/gemini-3.5-flash-lite", "Gemini 3.5 Flash Lite")
        )
    }

/** What a key can see at its provider. */
internal class AiProviderLists(private val addresses: AiAddresses, private val json: AiJson) {
    /** Every text model the provider lists for the account. */
    suspend fun models(provider: AiProvider, key: String, accountId: String): List<AiModel> {
        val bearer = bearer(key)
        return when (provider) {
            AiProvider.CLOUDFLARE -> cloudflareModels { page ->
                val task = URLEncoder.encode("Text Generation", "UTF-8")
                val search = "${addresses.cloudflare}/accounts/$accountId/ai/models/search"
                get("$search?task=$task&per_page=$CLOUDFLARE_PAGE_SIZE&page=$page", bearer)
            }

            AiProvider.OPENAI -> openAiModels(get("${addresses.openAi}/models", bearer))

            AiProvider.ANTHROPIC -> {
                val url = "${addresses.anthropic}/models?limit=1000"
                anthropicModels(get(url, anthropicHeaders(key)))
            }

            AiProvider.OPENROUTER ->
                openRouterModels(get("${addresses.openRouter}/models", bearer))
        }
    }

    /**
     * The one Cloudflare account the key belongs to. Null when the key may not list accounts,
     * as one limited to Workers AI may not, or sees several; the user then pastes the ID.
     */
    suspend fun cloudflareAccountId(key: String): String? = try {
        get("${addresses.cloudflare}/accounts", bearer(key))
            .children("result").singleOrNull()?.string("id")
    } catch (_: AiException) {
        null
    }

    private suspend fun get(url: String, headers: Map<String, String>): Map<String, Any?> =
        exchange(AiHttpRequest(url, headers), json) { json.read(it.readText()) }
}

internal fun bearer(key: String): Map<String, String> = mapOf("Authorization" to "Bearer $key")

private suspend fun cloudflareModels(page: suspend (Int) -> Map<String, Any?>): List<AiModel> {
    val models = mutableListOf<AiModel>()
    var number = 1
    do {
        val entries = page(number++).children("result")
        models += entries.mapNotNull(::cloudflareModel)
    } while (entries.size == CLOUDFLARE_PAGE_SIZE)
    return models
}

internal fun cloudflareModel(entry: Map<*, *>): AiModel? {
    val id = entry.string("name") ?: return null
    val price = entry.children("properties").firstOrNull { it.string("property_id") == "price" }
    val prices = price?.children("value").orEmpty()
    return AiModel(
        id = id,
        name = id.substringAfterLast('/'),
        inputUnits = units(prices, "per M input tokens"),
        outputUnits = units(prices, "per M output tokens")
    )
}

private fun units(prices: List<Map<*, *>>, unit: String): Int? {
    val price = prices.firstOrNull { it.string("unit") == unit }?.get("price") as? Number
    return price?.let { (it.toDouble() * UNITS_PER_USD).roundToInt() }
}

internal fun openAiModels(reply: Map<String, Any?>): List<AiModel> = reply.children("data")
    .mapNotNull { it.string("id") }
    .filter { id -> OPENAI_NOT_TEXT.none { it in id } }
    .sorted()
    .map { AiModel(it, it) }

internal fun anthropicModels(reply: Map<String, Any?>): List<AiModel> =
    reply.children("data").mapNotNull { entry ->
        val id = entry.string("id") ?: return@mapNotNull null
        AiModel(id, entry.string("display_name") ?: id)
    }

internal fun openRouterModels(reply: Map<String, Any?>): List<AiModel> =
    reply.children("data").mapNotNull { entry ->
        val id = entry.string("id") ?: return@mapNotNull null
        val outputs = entry.child("architecture")?.get("output_modalities")
        if (outputs != null && outputs != listOf("text")) return@mapNotNull null
        AiModel(id, entry.string("name") ?: id)
    }
