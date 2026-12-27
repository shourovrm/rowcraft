package io.github.shourovrm.rowcraft.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val AUTOSAVE = "autosave"
private const val AUTHOR = "author"

class SettingsStore(private val preferences: SharedPreferences) {
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    fun change(settings: Settings) {
        _settings.value = settings
        preferences.edit {
            putBoolean(AUTOSAVE, settings.autosave)
            putString(AUTHOR, settings.author)
        }
    }

    private fun read(): Settings {
        val defaults = Settings()
        return Settings(
            autosave = preferences.getBoolean(AUTOSAVE, defaults.autosave),
            author = preferences.getString(AUTHOR, null) ?: defaults.author
        )
    }
}
