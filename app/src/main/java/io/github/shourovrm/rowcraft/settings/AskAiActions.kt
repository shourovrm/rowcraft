package io.github.shourovrm.rowcraft.settings

import io.github.shourovrm.rowcraft.ai.AiModel
import io.github.shourovrm.rowcraft.ai.AiPreferences
import io.github.shourovrm.rowcraft.ai.AiProvider

/** What the user can do with one provider's account. */
data class AskAiAccountActions(
    val use: (AiProvider) -> Unit,
    /** With the pasted key and, for Cloudflare, account ID; either may be blank. */
    val connect: (AiProvider, String, String) -> Unit,
    val test: (AiProvider) -> Unit,
    val disconnect: (AiProvider) -> Unit,
    val loadModels: (AiProvider) -> Unit,
    val choose: (AiProvider, AiModel) -> Unit
)

data class AskAiActions(
    val account: AskAiAccountActions,
    val change: (AiPreferences) -> Unit,
    val back: () -> Unit
)
