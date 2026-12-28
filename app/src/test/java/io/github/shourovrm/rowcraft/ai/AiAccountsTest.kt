package io.github.shourovrm.rowcraft.ai

import io.github.shourovrm.rowcraft.files.FakeCipher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

private val JSON = FakeJson(
    mapOf(
        "hello" to mapOf(
            "choices" to listOf(
                mapOf("delta" to mapOf("content" to "Hello"), "finish_reason" to "stop")
            )
        ),
        "{accounts}" to mapOf("result" to listOf(mapOf("id" to "abc123")))
    )
)

class AiAccountsTest {
    private val preferences = FakePreferences()
    private val server = FakeServer {
        val accounts = it.requestURI.path == "/accounts"
        it.reply(if (accounts) "{accounts}" else "data: hello\n\n")
    }
    private val addresses = AiAddresses(server.url, server.url, server.url, server.url)

    private fun accounts() = AiAccounts(preferences, FakeCipher, JSON, addresses)

    @Test
    fun connectingSavesTheKeyEncryptedAndTestsIt() = server.use {
        val accounts = accounts()
        assertNull(accounts.client())
        runBlocking { accounts.connect(AiProvider.OPENAI, " sk-se cret\n", "") }
        val account = accounts.state.value.accounts.getValue(AiProvider.OPENAI)
        assertEquals(AiCheck.Passed("Hello"), account.check)
        assertEquals("cret", account.keyEnding)
        accounts.disconnect(AiProvider.OPENAI)
        assertEquals("", accounts.state.value.accounts.getValue(AiProvider.OPENAI).keyEnding)
        assertNull(accounts.client())
        runBlocking { accounts.connect(AiProvider.OPENAI, "sk-secret", "") }
        assertEquals(AiProvider.OPENAI, accounts.client()?.provider)
        assertFalse(preferences.values.values.any { "sk-secret" in it.toString() })
        assertEquals(AiProvider.OPENAI, accounts().state.value.inUse)
    }

    @Test
    fun theCloudflareAccountIdIsFoundByItself() = server.use {
        val accounts = accounts()
        runBlocking { accounts.connect(AiProvider.CLOUDFLARE, "token", "") }
        val account = accounts.state.value.accounts.getValue(AiProvider.CLOUDFLARE)
        assertEquals("abc123", account.accountId)
        assertNotNull(accounts.client())
    }

    @Test
    fun aKeyThatCannotBeDecryptedCountsAsNotConnected() = server.use {
        preferences.values["ai_key_CLOUDFLARE"] = "unreadable"
        preferences.values["ai_account_id"] = "abc123"
        val accounts = accounts()
        assertNull(accounts.client())
        assertFalse(accounts.state.value.accounts.getValue(AiProvider.CLOUDFLARE).connected)
    }

    @Test
    fun disconnectDeletesTheKeyAndKeepsTheModel() = server.use {
        val accounts = accounts()
        val model = AiModel("other", "Other", inputUnits = 1, outputUnits = 2)
        accounts.choose(AiProvider.OPENAI, model)
        runBlocking { accounts.connect(AiProvider.OPENAI, "key", "") }
        accounts.disconnect(AiProvider.OPENAI)
        assertNull(accounts.client())
        assertFalse("ai_key_OPENAI" in preferences.values)
        assertEquals(model, accounts().state.value.accounts.getValue(AiProvider.OPENAI).model)
    }
}
