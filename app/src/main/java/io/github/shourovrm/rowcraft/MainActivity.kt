package io.github.shourovrm.rowcraft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.shourovrm.rowcraft.app.StartScreen
import io.github.shourovrm.rowcraft.engine.engineVersion
import io.github.shourovrm.rowcraft.theme.RowCraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RowCraftTheme { StartScreen(engineVersion()) }
        }
    }
}
