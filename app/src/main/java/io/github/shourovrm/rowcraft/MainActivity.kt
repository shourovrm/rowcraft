package io.github.shourovrm.rowcraft

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.shourovrm.rowcraft.app.RowCraftApp
import io.github.shourovrm.rowcraft.app.RowCraftViewModel
import io.github.shourovrm.rowcraft.theme.RowCraftTheme

class MainActivity : ComponentActivity() {
    private val viewModel: RowCraftViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A recreated activity has already handled the intent that started it.
        if (savedInstanceState == null) viewModel.receive(intent)
        setContent {
            RowCraftTheme { RowCraftApp(viewModel) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.receive(intent)
    }

    // Not onStop: opening Recents only pauses the app, and swiping it away there kills it.
    override fun onPause() {
        super.onPause()
        viewModel.leftApp()
    }
}
