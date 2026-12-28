package io.github.shourovrm.rowcraft.ai

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val HIDE_NUMBERS = "ai_hide_numbers"
private const val HIDE_WORDS = "ai_hide_words"
private const val HIDDEN_WORDS = "ai_hidden_words"

data class AiPreferences(
    /** Phone, ID and account numbers and e-mail addresses. */
    val hideNumbers: Boolean = true,
    /** Whether [hiddenWords] are hidden. */
    val hideWords: Boolean = true,
    /** Names and other words the user never wants to send. */
    val hiddenWords: List<String> = emptyList()
)

class AiPreferencesStore(private val preferences: SharedPreferences) {
    private val _current = MutableStateFlow(read())
    val current: StateFlow<AiPreferences> = _current.asStateFlow()

    fun change(next: AiPreferences) {
        _current.value = next
        preferences.edit {
            putBoolean(HIDE_NUMBERS, next.hideNumbers)
            putBoolean(HIDE_WORDS, next.hideWords)
            // One per line: a word cannot hold a line break.
            putString(HIDDEN_WORDS, next.hiddenWords.joinToString("\n"))
        }
    }

    private fun read(): AiPreferences {
        val defaults = AiPreferences()
        return AiPreferences(
            hideNumbers = preferences.getBoolean(HIDE_NUMBERS, defaults.hideNumbers),
            hideWords = preferences.getBoolean(HIDE_WORDS, defaults.hideWords),
            hiddenWords = preferences.getString(HIDDEN_WORDS, "").orEmpty().lines()
                .filter { it.isNotBlank() }
        )
    }
}
