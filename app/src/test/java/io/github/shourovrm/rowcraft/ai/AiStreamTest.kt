package io.github.shourovrm.rowcraft.ai

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val REQUEST = AiRequest("Do it.", listOf(AiMessage(true, "Hi")))

private fun piece(text: String, reason: String? = null): Map<String, Any?> = mapOf(
    "choices" to listOf(mapOf("delta" to mapOf("content" to text), "finish_reason" to reason))
)

private val JSON = FakeJson(mapOf("one" to piece("Hel"), "two" to piece("lo", "stop")))

private fun client(url: String) =
    AiChatClient(AiProvider.OPENAI, AiModel("m", "m"), url, "key", JSON)

class AiStreamTest {
    private fun failureOf(url: String): AiFailure = runBlocking {
        try {
            client(url).answer(REQUEST).toList()
            error("The answer did not fail")
        } catch (error: AiException) {
            error.failure
        }
    }

    @Test
    fun theAnswerArrivesInPieces() = runBlocking {
        var authorization: String? = null
        FakeServer {
            authorization = it.requestHeaders.getFirst("Authorization")
            it.reply("data: one\n\n: keep-alive\n\ndata: two\n\ndata: [DONE]\n\n")
        }.use { server ->
            assertEquals(listOf("Hel", "lo"), client(server.url).answer(REQUEST).toList())
        }
        assertEquals("Bearer key", authorization)
    }

    @Test
    fun aStreamThatStopsEarlyIsCutShort() {
        FakeServer { it.reply("data: one\n\n") }.use {
            assertEquals(AiFailure.CUT_SHORT, failureOf(it.url))
        }
    }

    @Test
    fun aRefusedKeyAndAMissingServerAreTold() {
        val closed = FakeServer { it.reply("Unauthorized", status = 401) }
        closed.use { assertEquals(AiFailure.BAD_KEY, failureOf(it.url)) }
        assertEquals(AiFailure.OFFLINE, failureOf(closed.url))
    }

    @Test
    fun cancellingClosesTheConnectionAtOnce() = runBlocking {
        val closed = CountDownLatch(1)
        val arrived = CountDownLatch(1)
        FakeServer { exchange ->
            exchange.sendResponseHeaders(200, 0)
            exchange.responseBody.write("data: one\n\n".toByteArray())
            exchange.responseBody.flush()
            // Writing fails once the other end is gone.
            val gone = runCatching {
                repeat(500) {
                    Thread.sleep(20)
                    exchange.responseBody.write(": wait\n\n".toByteArray())
                    exchange.responseBody.flush()
                }
            }.isFailure
            if (gone) closed.countDown()
        }.use { server ->
            val reading = launch(Dispatchers.IO) {
                client(server.url).answer(REQUEST).collect { arrived.countDown() }
            }
            withContext(Dispatchers.IO) { assertTrue(arrived.await(5, TimeUnit.SECONDS)) }
            withTimeout(2_000) { reading.cancelAndJoin() }
            withContext(Dispatchers.IO) { assertTrue(closed.await(5, TimeUnit.SECONDS)) }
        }
    }
}
