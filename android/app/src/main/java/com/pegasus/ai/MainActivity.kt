package com.pegasus.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.pegasus.ai.data.local.PegasusSettings
import com.pegasus.ai.di.ViewModelFactory
import com.pegasus.ai.ui.nav.PegasusNav
import com.pegasus.ai.ui.components.PegasusLogo
import com.pegasus.ai.ui.theme.PegasusTheme
import com.pegasus.ai.ui.vm.AssistantViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as PegasusApp).container
        setContent {
            PegasusTheme {
                val settings by container.settingsStore.settings.collectAsState(PegasusSettings())
                var unlocked by remember { mutableStateOf(false) }
                val lockRequired = settings.appLockEnabled && container.security.biometricAvailable()

                if (lockRequired && !unlocked) {
                    LockScreen(
                        onUnlock = { unlocked = true },
                        onBiometric = { callback ->
                            container.security.promptBiometric(
                                activity = this@MainActivity,
                                title = "Unlock PEGASUS AI",
                                onSuccess = { callback() },
                                onError = { },
                            )
                        },
                    )
                } else {
                    val navController = rememberNavController()
                    val assistant: AssistantViewModel = viewModel(factory = ViewModelFactory(container))
                    PegasusNav(navController, container, assistant)
                }
            }
        }
    }
}

@Composable
private fun LockScreen(onUnlock: () -> Unit, onBiometric: ((() -> Unit) -> Unit)) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PegasusLogo(size = 120.dp)
        Text("PEGASUS AI is locked", style = MaterialTheme.typography.titleLarge)
        Button(onClick = { onBiometric(onUnlock) }, modifier = Modifier.padding(top = 16.dp)) {
            Text("Unlock with biometrics")
        }
    }
}
