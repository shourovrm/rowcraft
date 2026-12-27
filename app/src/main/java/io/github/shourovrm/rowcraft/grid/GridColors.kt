package io.github.shourovrm.rowcraft.grid

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** The theme's part in the grid; cells keep the sheet's own colours. */
data class GridColors(
    val background: Color,
    val text: Color,
    val line: Color,
    val heading: Color,
    val headingText: Color,
    val accent: Color,
    val headingPicked: Color,
    val filtered: Color
) {
    val dark: Boolean get() = background.luminance() < HALF_BRIGHT

    /** Black is what files mean by no colour of their own, which a dark grid shows light. */
    fun onCell(colour: Int, filled: Boolean): Color =
        if (dark && !filled && Color(colour) == Color.Black) text else Color(colour)
}

private const val HALF_BRIGHT = 0.5f
private val FILTERED_LIGHT = Color(color = 0xFF1A5FD0)
private val FILTERED_DARK = Color(color = 0xFF8AB4F8)

@Composable
fun gridColors(): GridColors {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < HALF_BRIGHT
    return GridColors(
        background = scheme.surfaceContainerLowest,
        text = scheme.onSurface,
        line = scheme.outlineVariant,
        heading = scheme.surfaceContainer,
        headingText = scheme.onSurfaceVariant,
        accent = scheme.primary,
        headingPicked = scheme.primaryContainer,
        filtered = if (dark) FILTERED_DARK else FILTERED_LIGHT
    )
}
