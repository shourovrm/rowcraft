package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.ai.AiAccount
import io.github.shourovrm.rowcraft.ai.AiModel
import io.github.shourovrm.rowcraft.ai.AiProvider
import io.github.shourovrm.rowcraft.ai.recommendedModels

/** The chosen model; tapping it opens the list. */
@Composable
internal fun AskAiModelRow(provider: AiProvider, account: AiAccount, actions: AskAiAccountActions) {
    var picking by rememberSaveable { mutableStateOf(false) }
    ListItem(
        modifier = Modifier.clickable {
            picking = true
            actions.loadModels(provider)
        },
        headlineContent = { Text(stringResource(R.string.ai_model)) },
        supportingContent = { Text(account.model.name) }
    )
    if (!picking) return
    AlertDialog(
        onDismissRequest = { picking = false },
        title = { Text(stringResource(R.string.ai_model)) },
        text = {
            SearchableModels(provider.recommendedModels, account.models) {
                actions.choose(provider, it)
                picking = false
            }
        },
        confirmButton = {
            TextButton(onClick = { picking = false }) { Text(stringResource(R.string.app_close)) }
        }
    )
}

/** The recommended models first, then the provider's own list. */
@Composable
private fun SearchableModels(
    recommended: List<AiModel>,
    listed: List<AiModel>,
    choose: (AiModel) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val recommendedIds = recommended.map { it.id }
    val others = listed.filter { it.id !in recommendedIds }
    Column {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text(stringResource(R.string.ai_search_models)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn {
            models(R.string.ai_recommended, recommended.matching(search), choose)
            models(R.string.ai_all_models, others.matching(search), choose)
        }
    }
}

private fun List<AiModel>.matching(search: String): List<AiModel> = filter {
    it.name.contains(search, ignoreCase = true) || it.id.contains(search, ignoreCase = true)
}

private fun LazyListScope.models(title: Int, models: List<AiModel>, choose: (AiModel) -> Unit) {
    if (models.isEmpty()) return
    item { SectionTitle(title) }
    items(models) { model ->
        ListItem(
            modifier = Modifier.clickable { choose(model) },
            headlineContent = { Text(model.name) },
            supportingContent = { Text(model.id) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}
