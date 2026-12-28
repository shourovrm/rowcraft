package io.github.shourovrm.rowcraft.settings

import androidx.compose.material3.SnackbarHostState

data class SettingsActions(
    val change: (Settings) -> Unit,
    val back: () -> Unit,
    val snackbar: SnackbarHostState,
    val openAskAi: () -> Unit
)
