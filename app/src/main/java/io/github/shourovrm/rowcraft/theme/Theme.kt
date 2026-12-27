package io.github.shourovrm.rowcraft.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import io.github.shourovrm.rowcraft.R

@Composable
fun RowCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colorScheme(), content = content)
}

/** The scheme from colors.xml; Android picks the light or the night file. */
@Composable
private fun colorScheme(): ColorScheme {
    val base = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = colorResource(R.color.primary),
        onPrimary = colorResource(R.color.on_primary),
        primaryContainer = colorResource(R.color.primary_container),
        onPrimaryContainer = colorResource(R.color.on_primary_container),
        secondary = colorResource(R.color.secondary),
        onSecondary = colorResource(R.color.on_secondary),
        secondaryContainer = colorResource(R.color.secondary_container),
        onSecondaryContainer = colorResource(R.color.on_secondary_container),
        tertiary = colorResource(R.color.tertiary),
        tertiaryContainer = colorResource(R.color.tertiary_container),
        onTertiaryContainer = colorResource(R.color.on_tertiary_container),
        background = colorResource(R.color.background),
        onBackground = colorResource(R.color.on_background),
        surface = colorResource(R.color.surface),
        onSurface = colorResource(R.color.on_surface),
        surfaceVariant = colorResource(R.color.surface_variant),
        onSurfaceVariant = colorResource(R.color.on_surface_variant),
        surfaceContainerLowest = colorResource(R.color.surface_container_lowest),
        surfaceContainerLow = colorResource(R.color.surface_container_low),
        surfaceContainer = colorResource(R.color.surface_container),
        surfaceContainerHigh = colorResource(R.color.surface_container_high),
        surfaceContainerHighest = colorResource(R.color.surface_container_highest),
        outline = colorResource(R.color.outline),
        outlineVariant = colorResource(R.color.outline_variant),
        onTertiary = colorResource(R.color.on_tertiary),
        error = colorResource(R.color.error),
        onError = colorResource(R.color.on_error)
    )
}
