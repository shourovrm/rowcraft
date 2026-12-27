package io.github.shourovrm.rowcraft.files

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY = "recent_files"

class RecentStore(private val preferences: SharedPreferences) {
    private val _files =
        MutableStateFlow(decodeRecentFiles(preferences.getString(KEY, "").orEmpty()))
    val files: StateFlow<List<RecentFile>> = _files.asStateFlow()

    fun opened(file: RecentFile) = keep(_files.value.opened(file))

    fun remove(uri: String) = keep(_files.value.removed(uri))

    private fun keep(files: List<RecentFile>) {
        _files.value = files
        preferences.edit { putString(KEY, files.encoded()) }
    }
}
