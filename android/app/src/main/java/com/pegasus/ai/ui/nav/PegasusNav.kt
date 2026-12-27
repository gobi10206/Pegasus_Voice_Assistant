package com.pegasus.ai.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pegasus.ai.data.local.PegasusSettings
import com.pegasus.ai.device.DeviceActions
import com.pegasus.ai.di.AppContainer
import com.pegasus.ai.di.ViewModelFactory
import com.pegasus.ai.ui.screens.AgentScreen
import com.pegasus.ai.ui.screens.AppControlScreen
import com.pegasus.ai.ui.screens.AutomationScreen
import com.pegasus.ai.ui.screens.ChatScreen
import com.pegasus.ai.ui.screens.FilesScreen
import com.pegasus.ai.ui.screens.HistoryScreen
import com.pegasus.ai.ui.screens.HomeScreen
import com.pegasus.ai.ui.screens.MemoryScreen
import com.pegasus.ai.ui.screens.SettingsScreen
import com.pegasus.ai.ui.screens.SplashScreen
import com.pegasus.ai.ui.screens.VoiceScreen
import com.pegasus.ai.ui.screens.VoiceSettingsScreen
import com.pegasus.ai.ui.screens.WebSearchScreen
import com.pegasus.ai.ui.vm.AgentViewModel
import com.pegasus.ai.ui.vm.AssistantViewModel
import com.pegasus.ai.ui.vm.FilesViewModel
import com.pegasus.ai.ui.vm.HistoryViewModel
import com.pegasus.ai.ui.vm.MemoryViewModel
import com.pegasus.ai.ui.vm.SearchViewModel
import com.pegasus.ai.ui.vm.SettingsViewModel
import com.pegasus.ai.voice.ACTION_WAKE_WORD

@Composable
fun PegasusNav(
    navController: NavHostController,
    container: AppContainer,
    assistant: AssistantViewModel,
) {
    val context = LocalContext.current
    val factory = ViewModelFactory(container)
    val settings by container.settingsStore.settings.collectAsState(PegasusSettings())

    DisposableEffect(Unit) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                navController.navigate("voice")
                assistant.startListening()
            }
        }
        ContextCompat.registerReceiver(
            context, receiver, android.content.IntentFilter(ACTION_WAKE_WORD),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    NavHost(navController, startDestination = "splash") {
        composable("splash") {
            SplashScreen(onFinished = {
                navController.navigate("home") { popUpTo("splash") { inclusive = true } }
            })
        }
        composable("home") {
            HomeScreen(
                assistant = assistant,
                battery = DeviceActions.batteryLevel(context),
                connectivity = DeviceActions.connectivity(context),
                onNavigate = navController::navigate,
            )
        }
        composable("voice") { VoiceScreen(assistant, onBack = navController::popBackStack) }
        composable("chat") {
            ChatScreen(assistant, onBack = navController::popBackStack, privateMode = settings.privateMode)
        }
        composable("memory") {
            MemoryScreen(viewModel<MemoryViewModel>(factory = factory), navController::popBackStack)
        }
        composable("apps") { AppControlScreen(navController::popBackStack) }
        composable("automation") { AutomationScreen(navController::popBackStack) }
        composable("agent") {
            AgentScreen(viewModel<AgentViewModel>(factory = factory), navController::popBackStack)
        }
        composable("search") {
            WebSearchScreen(viewModel<SearchViewModel>(factory = factory), navController::popBackStack)
        }
        composable("files") {
            FilesScreen(viewModel<FilesViewModel>(factory = factory), navController::popBackStack)
        }
        composable("settings") {
            SettingsScreen(viewModel<SettingsViewModel>(factory = factory), navController::popBackStack)
        }
        composable("voice_settings") {
            VoiceSettingsScreen(viewModel<SettingsViewModel>(factory = factory), navController::popBackStack)
        }
        composable("history") {
            HistoryScreen(viewModel<HistoryViewModel>(factory = factory), navController::popBackStack)
        }
    }
}
