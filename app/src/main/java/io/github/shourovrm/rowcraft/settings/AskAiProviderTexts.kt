package io.github.shourovrm.rowcraft.settings

import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiFailure
import io.github.shourovrm.rowcraft.ai.AiProvider

internal val AiProvider.title: Int
    get() = when (this) {
        AiProvider.CLOUDFLARE -> R.string.ai_cloudflare
        AiProvider.OPENAI -> R.string.ai_openai
        AiProvider.ANTHROPIC -> R.string.ai_anthropic
        AiProvider.OPENROUTER -> R.string.ai_openrouter
    }

internal val AiProvider.cost: Int
    get() = when (this) {
        AiProvider.CLOUDFLARE -> R.string.ai_cloudflare_cost
        AiProvider.OPENAI -> R.string.ai_openai_cost
        AiProvider.ANTHROPIC -> R.string.ai_anthropic_cost
        AiProvider.OPENROUTER -> R.string.ai_openrouter_cost
    }

/** What the company does with the text. */
internal val AiProvider.privacy: Int
    get() = when (this) {
        AiProvider.CLOUDFLARE -> R.string.ai_cloudflare_privacy
        AiProvider.OPENAI, AiProvider.ANTHROPIC -> R.string.ai_keeps_30_days
        AiProvider.OPENROUTER -> R.string.ai_openrouter_privacy
    }

internal val AiProvider.steps: Int
    get() = when (this) {
        AiProvider.CLOUDFLARE -> R.string.ai_cloudflare_steps
        AiProvider.OPENAI -> R.string.ai_openai_steps
        AiProvider.ANTHROPIC -> R.string.ai_anthropic_steps
        AiProvider.OPENROUTER -> R.string.ai_openrouter_steps
    }

/** The provider's page for making a key. */
internal val AiProvider.keyPage: String
    get() = when (this) {
        // Cloudflare documents no way to fill in a Workers AI permission in the token page's
        // address, so this opens the Workers AI page, which has its own "make a token" button.
        AiProvider.CLOUDFLARE -> "https://dash.cloudflare.com/?to=/:account/ai/workers-ai"
        AiProvider.OPENAI -> "https://platform.openai.com/api-keys"
        AiProvider.ANTHROPIC -> "https://platform.claude.com/settings/keys"
        AiProvider.OPENROUTER -> "https://openrouter.ai/settings/keys"
    }

internal val AiFailure.message: Int
    get() = when (this) {
        AiFailure.NOT_CONNECTED -> R.string.ai_not_connected
        AiFailure.OFFLINE -> R.string.ai_offline
        AiFailure.BAD_KEY -> R.string.ai_bad_key
        AiFailure.LIMIT_REACHED -> R.string.ai_limit_reached
        AiFailure.TOO_LONG -> R.string.ai_too_long
        AiFailure.CUT_SHORT -> R.string.ai_cut_short
        AiFailure.FAILED -> R.string.ai_failed
    }
