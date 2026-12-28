package io.github.shourovrm.rowcraft.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

private val REQUEST = AiRequest("Do it.", listOf(AiMessage(true, "a"), AiMessage(false, "b")))

class AiRequestTest {
    @Test
    fun instructionsGoFirstAsTheSystemMessage() {
        val messages = chatBody(AiProvider.OPENAI, "gpt-6-luna", REQUEST)["messages"] as List<*>
        val roles = messages.map { (it as Map<*, *>)["role"] }
        assertEquals(listOf("system", "user", "assistant"), roles)
    }

    @Test
    fun eachProviderGetsItsOwnOptions() {
        val openAi = chatBody(AiProvider.OPENAI, "gpt-6-luna", REQUEST)
        assertEquals(false, openAi["store"])
        assertEquals("none", openAi["reasoning_effort"])
        assertFalse("temperature" in openAi)
        val router = chatBody(AiProvider.OPENROUTER, "x/y", REQUEST)
        assertEquals(mapOf("data_collection" to "deny", "zdr" to true), router["provider"])
        assertFalse("reasoning" in router)
        val llama = chatBody(AiProvider.CLOUDFLARE, "@cf/meta/llama-4-scout", REQUEST)
        assertEquals(8000, llama["max_tokens"])
        assertFalse("chat_template_kwargs" in llama)
        val gemma = chatBody(AiProvider.CLOUDFLARE, "@cf/google/gemma-4-26b-a4b-it", REQUEST)
        assertEquals(mapOf("enable_thinking" to false), gemma["chat_template_kwargs"])
    }

    @Test
    fun thinkingIsTurnedOffWhereTheModelAllowsItAndDownElsewhere() {
        for (model in listOf("claude-haiku-5-5", "claude-sonnet-5", "claude-opus-4-8")) {
            val thinking = anthropicBody(model, REQUEST)["thinking"]
            assertEquals(model, mapOf("type" to "disabled"), thinking)
        }
        for (model in listOf("claude-sonnet-5-6", "claude-opus-5-6", "claude-fable-5-2")) {
            val body = anthropicBody(model, REQUEST)
            assertEquals(model, mapOf("effort" to "low"), body["output_config"])
            assertFalse(model, "thinking" in body)
        }
    }

    @Test
    fun refusedRequestsSayWhy() {
        fun failure(status: Int, vararg error: Pair<String, Any>) =
            httpFailure(status, mapOf("error" to mapOf(*error))).failure

        assertEquals(AiFailure.BAD_KEY, failure(401))
        assertEquals(AiFailure.LIMIT_REACHED, failure(402))
        assertEquals(AiFailure.LIMIT_REACHED, failure(429))
        assertEquals(AiFailure.TOO_LONG, failure(413))
        assertEquals(AiFailure.TOO_LONG, failure(400, "code" to "context_length_exceeded"))
        val noCredit = failure(400, "message" to "Your credit balance is low")
        assertEquals(AiFailure.LIMIT_REACHED, noCredit)
        assertEquals(AiFailure.FAILED, failure(500))
    }

    @Test
    fun theProvidersMessageStaysOutOfTheException() {
        val body = mapOf("errors" to listOf(mapOf("message" to "secret words", "code" to "3036")))
        assertEquals("HTTP 429 3036", httpFailure(429, body).message)
    }

    @Test
    fun onlyAFinishedAnswerIsAccepted() {
        fun chunk(reason: String) = mapOf("choices" to listOf(mapOf("finish_reason" to reason)))

        assertEquals(AiPiece(complete = true), chatPiece(chunk("stop")))
        val cut = assertThrows(AiException::class.java) { chatPiece(chunk("length")) }
        assertEquals(AiFailure.CUT_SHORT, cut.failure)
        val midStream = mapOf("error" to mapOf("code" to 429))
        val limit = assertThrows(AiException::class.java) { chatPiece(midStream) }
        assertEquals(AiFailure.LIMIT_REACHED, limit.failure)
        val stop = mapOf("type" to "message_delta", "delta" to mapOf("stop_reason" to "max_tokens"))
        val anthropic = assertThrows(AiException::class.java) { anthropicPiece(stop) }
        assertEquals(AiFailure.CUT_SHORT, anthropic.failure)
    }

    @Test
    fun modelListsKeepOnlyTextModels() {
        val ids = listOf("gpt-6-luna", "whisper-1", "dall-e-3")
        val openAi = mapOf("data" to ids.map { mapOf("id" to it) })
        assertEquals(listOf("gpt-6-luna"), openAiModels(openAi).map { it.id })
        fun routed(id: String, output: String) =
            mapOf("id" to id, "architecture" to mapOf("output_modalities" to listOf(output)))
        val router = mapOf("data" to listOf(routed("a", "text"), routed("b", "image")))
        assertEquals(listOf("a"), openRouterModels(router).map { it.id })
    }

    @Test
    fun cloudflarePricesBecomeUnits() {
        val prices = listOf(
            mapOf("unit" to "per M input tokens", "price" to 0.1),
            mapOf("unit" to "per M output tokens", "price" to 0.3)
        )
        val entry = mapOf(
            "name" to "@cf/google/gemma-4-26b-a4b-it",
            "properties" to listOf(mapOf("property_id" to "price", "value" to prices))
        )
        val expected = AiModel("@cf/google/gemma-4-26b-a4b-it", "gemma-4-26b-a4b-it", 9091, 27273)
        assertEquals(expected, cloudflareModel(entry))
    }
}
