package io.github.shourovrm.rowcraft.app

import io.github.shourovrm.rowcraft.files.RecoveryEntry

data class StartActions(
    val openFile: () -> Unit,
    val open: (uri: String) -> Unit,
    val remove: (uri: String) -> Unit,
    val recover: (RecoveryEntry) -> Unit,
    val discard: (RecoveryEntry) -> Unit
)
