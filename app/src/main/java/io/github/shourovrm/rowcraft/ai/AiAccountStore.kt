package io.github.shourovrm.rowcraft.ai

import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.shourovrm.rowcraft.files.TextCipher

private const val IN_USE = "ai_in_use"
private const val ACCOUNT_ID = "ai_account_id"
private const val ENDING_LENGTH = 4

/** What is kept about the accounts. A key is stored only encrypted. */
internal class AiAccountStore(
    private val preferences: SharedPreferences,
    private val cipher: TextCipher
) {
    var inUse: AiProvider
        get() = preferences.getString(IN_USE, null)?.let(AiProvider::valueOf)
            ?: AiProvider.CLOUDFLARE
        set(provider) = preferences.edit { putString(IN_USE, provider.name) }

    var accountId: String
        get() = preferences.getString(ACCOUNT_ID, null).orEmpty()
        set(id) = preferences.edit { putString(ACCOUNT_ID, id) }

    fun key(provider: AiProvider): String? =
        preferences.getString(keyName(provider), null)?.let(cipher::decrypt)

    /** Enough of the key to know it by; empty when none is saved. */
    fun keyEnding(provider: AiProvider): String = key(provider).orEmpty().takeLast(ENDING_LENGTH)

    fun saveKey(provider: AiProvider, key: String) {
        preferences.edit { putString(keyName(provider), cipher.encrypt(key)) }
    }

    fun forget(provider: AiProvider) {
        preferences.edit {
            remove(keyName(provider))
            if (provider == AiProvider.CLOUDFLARE) remove(ACCOUNT_ID)
        }
    }

    fun model(provider: AiProvider): AiModel {
        val name = "ai_model_${provider.name}"
        val id = preferences.getString(name, null) ?: return provider.recommendedModels.first()
        return AiModel(
            id = id,
            name = preferences.getString("${name}_name", null) ?: id,
            inputUnits = units("${name}_input"),
            outputUnits = units("${name}_output")
        )
    }

    fun saveModel(provider: AiProvider, model: AiModel) {
        val name = "ai_model_${provider.name}"
        preferences.edit {
            putString(name, model.id)
            putString("${name}_name", model.name)
            putString("${name}_input", model.inputUnits?.toString())
            putString("${name}_output", model.outputUnits?.toString())
        }
    }

    private fun units(name: String): Int? = preferences.getString(name, null)?.toInt()

    private fun keyName(provider: AiProvider) = "ai_key_${provider.name}"
}
