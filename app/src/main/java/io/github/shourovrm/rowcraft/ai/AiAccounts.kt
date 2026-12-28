package io.github.shourovrm.rowcraft.ai

import android.content.SharedPreferences
import io.github.shourovrm.rowcraft.files.KeystoreCipher
import io.github.shourovrm.rowcraft.files.TextCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.fold
import kotlinx.coroutines.flow.update

private val TEST_REQUEST =
    AiRequest("Reply with one short sentence.", listOf(AiMessage(fromUser = true, text = "Hi")))
private val ACCOUNT_ID_FORM = Regex("[A-Za-z0-9]+")

/** How the last test of an account went. */
sealed interface AiCheck {
    data object Running : AiCheck

    data class Passed(val answer: String) : AiCheck

    data class Failed(val failure: AiFailure) : AiCheck

    /** The key could not tell which Cloudflare account it belongs to. */
    data object NeedsAccountId : AiCheck
}

/** One provider's account as the settings show it. It never holds the whole key. */
data class AiAccount(
    val connected: Boolean,
    val model: AiModel,
    /** The provider's own list; empty until it is loaded, or when loading failed. */
    val models: List<AiModel> = emptyList(),
    val accountId: String = "",
    /** The saved key's last characters, by which the user knows it; empty when none is saved. */
    val keyEnding: String = "",
    val check: AiCheck? = null
)

data class AiAccountsState(val inUse: AiProvider, val accounts: Map<AiProvider, AiAccount>)

class AiAccounts(
    preferences: SharedPreferences,
    cipher: TextCipher = KeystoreCipher,
    private val json: AiJson = AndroidAiJson,
    private val addresses: AiAddresses = AiAddresses()
) {
    private val lists = AiProviderLists(addresses, json)
    private val store = AiAccountStore(preferences, cipher)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<AiAccountsState> = _state.asStateFlow()

    /** The client of the provider in use; null while it is not connected. */
    fun client(): AiClient? = client(store.inUse)

    fun use(provider: AiProvider) {
        store.inUse = provider
        _state.update { it.copy(inUse = provider) }
    }

    fun choose(provider: AiProvider, model: AiModel) {
        store.saveModel(provider, model)
        change(provider) { it.copy(model = model, check = null) }
    }

    fun disconnect(provider: AiProvider) {
        store.forget(provider)
        change(provider) { AiAccount(connected = false, model = it.model) }
    }

    /** Saves the pasted key, puts the provider in use and tests it. */
    suspend fun connect(provider: AiProvider, pastedKey: String, pastedAccountId: String) {
        // A blank field keeps the saved key: the account ID may be all that was missing.
        val key = pastedKey.filterNot(Char::isWhitespace).ifEmpty { store.key(provider) } ?: return
        change(provider) { it.copy(check = AiCheck.Running) }
        if (provider == AiProvider.CLOUDFLARE) {
            val id = pastedAccountId.trim().ifEmpty { lists.cloudflareAccountId(key).orEmpty() }
            // The key is kept so that only the ID is left to paste.
            store.accountId = id.takeIf(ACCOUNT_ID_FORM::matches).orEmpty()
        }
        store.saveKey(provider, key)
        change(provider) {
            it.copy(
                connected = isConnected(provider),
                accountId = store.accountId,
                keyEnding = store.keyEnding(provider)
            )
        }
        use(provider)
        test(provider)
    }

    /** Sends one short request and records the answer or why it failed. */
    suspend fun test(provider: AiProvider) {
        val client = client(provider)
        if (client == null) {
            change(provider) { it.copy(check = AiCheck.NeedsAccountId) }
            return
        }
        change(provider) { it.copy(check = AiCheck.Running) }
        val check = try {
            AiCheck.Passed(client.answer(TEST_REQUEST).fold("") { answer, piece -> answer + piece })
        } catch (error: AiException) {
            AiCheck.Failed(error.failure)
        }
        change(provider) { it.copy(check = check) }
    }

    /** Fills the provider's model list. On failure the recommended ones are still there. */
    suspend fun loadModels(provider: AiProvider) {
        val key = store.key(provider)?.takeIf { isConnected(provider) } ?: return
        try {
            val models = lists.models(provider, key, store.accountId)
            change(provider) { it.copy(models = models) }
        } catch (error: AiException) {
            change(provider) { it.copy(check = AiCheck.Failed(error.failure)) }
        }
    }

    private fun client(provider: AiProvider): AiClient? {
        val key = store.key(provider)?.takeIf { isConnected(provider) } ?: return null
        val model = store.model(provider)
        fun chat(url: String) = AiChatClient(provider, model, url, key, json)
        return when (provider) {
            AiProvider.CLOUDFLARE -> chat(
                "${addresses.cloudflare}/accounts/${store.accountId}/ai/v1/chat/completions"
            )

            AiProvider.OPENAI -> chat("${addresses.openAi}/chat/completions")
            AiProvider.OPENROUTER -> chat("${addresses.openRouter}/chat/completions")
            AiProvider.ANTHROPIC ->
                AnthropicClient(model, "${addresses.anthropic}/messages", key, json)
        }
    }

    private fun isConnected(provider: AiProvider): Boolean {
        if (store.key(provider) == null) return false
        return provider != AiProvider.CLOUDFLARE || store.accountId.isNotEmpty()
    }

    private fun change(provider: AiProvider, next: (AiAccount) -> AiAccount) {
        _state.update {
            it.copy(accounts = it.accounts + (provider to next(it.accounts.getValue(provider))))
        }
    }

    private fun read(): AiAccountsState {
        val accounts = AiProvider.entries.associateWith { provider ->
            AiAccount(
                connected = isConnected(provider),
                model = store.model(provider),
                accountId = if (provider == AiProvider.CLOUDFLARE) store.accountId else "",
                keyEnding = store.keyEnding(provider)
            )
        }
        return AiAccountsState(store.inUse, accounts)
    }
}
