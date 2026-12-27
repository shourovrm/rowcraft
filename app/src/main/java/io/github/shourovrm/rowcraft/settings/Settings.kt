package io.github.shourovrm.rowcraft.settings

data class Settings(
    val autosave: Boolean = true,
    /** The name new comments carry. */
    val author: String = ""
)
