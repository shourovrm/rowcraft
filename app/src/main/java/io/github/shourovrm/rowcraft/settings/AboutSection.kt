package io.github.shourovrm.rowcraft.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shourovrm.rowcraft.BuildConfig
import io.github.shourovrm.rowcraft.R
import io.github.shourovrm.rowcraft.engine.engineVersion

@Composable
fun AboutSection() {
    var showLicences by remember { mutableStateOf(false) }
    Column {
        SectionTitle(R.string.app_about)
        val line = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        Text(stringResource(R.string.app_version, BuildConfig.VERSION_NAME), line)
        Text(stringResource(R.string.app_engine_version, remember { engineVersion() }), line)
        Text(stringResource(R.string.app_independent), line)
        TextButton(
            onClick = { showLicences = true },
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(stringResource(R.string.app_licences))
        }
    }
    if (showLicences) LicencesDialog { showLicences = false }
}

@Composable
private fun LicencesDialog(onClose: () -> Unit) {
    val resources = LocalContext.current.resources
    val notice = remember {
        resources.openRawResource(R.raw.notice).bufferedReader().use { it.readText() }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.app_licences)) },
        text = {
            Text(
                notice,
                Modifier.verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.app_close)) }
        }
    )
}
