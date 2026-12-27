package io.github.shourovrm.rowcraft.tools

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource

data class ToolbarButton(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val active: Boolean = false
)

/** Touching it leaves focus, the keyboard and the scroll position where they are. */
@Composable
fun ToolButton(button: ToolbarButton, onClick: () -> Unit) {
    IconToggleButton(
        checked = button.active,
        onCheckedChange = { onClick() },
        colors = IconButtonDefaults.iconToggleButtonColors(
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Icon(painterResource(button.icon), stringResource(button.label))
    }
}
