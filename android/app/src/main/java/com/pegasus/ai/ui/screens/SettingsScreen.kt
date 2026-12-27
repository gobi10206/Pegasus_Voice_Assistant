package com.pegasus.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForPermissionResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine
import com.pegasus.ai.ui.theme.GoldenYellow
import com.pegasus.ai.ui.vm.SettingsViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    var backendUrl by remember { mutableStateOf(settings.backendUrl) }
    var apiKey by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForPermissionResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { /* status refreshed on recomposition */ }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        ScreenHeader("Settings & Permissions", onBack)

        Section("Backend")
        OutlinedTextField(value = backendUrl, onValueChange = { backendUrl = it },
            label = { Text("Backend URL") }, modifier = Modifier.fillMaxWidth())
        Row {
            TextButton(onClick = { viewModel.setBackendUrl(backendUrl) }) { Text("Save URL") }
            TextButton(onClick = { viewModel.testConnection(context) }) { Text("Test connection") }
        }
        StatusLine(connectionStatus)
        OutlinedTextField(value = apiKey, onValueChange = { apiKey = it },
            label = { Text("Backend API key (stored encrypted)") }, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = { viewModel.saveApiKey(apiKey); apiKey = "" }) { Text("Save API key") }

        Section("Privacy & Security")
        ToggleRow("Biometric app lock", settings.appLockEnabled, viewModel.biometricAvailable) {
            viewModel.setAppLockEnabled(it)
        }
        ToggleRow("Private conversation mode", settings.privateMode, true) {
            viewModel.setPrivateMode(it)
        }

        Section("Permissions")
        PermissionRow(context, Manifest.permission.RECORD_AUDIO, "Microphone") { granted ->
            if (!granted) permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        }
        PermissionRow(context, Manifest.permission.ACCESS_FINE_LOCATION, "Location") { granted ->
            if (!granted) permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
        }
        PermissionRow(context, Manifest.permission.POST_NOTIFICATIONS, "Notifications") { granted ->
            if (!granted) permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
        val listenerEnabled = viewModel.notificationListenerEnabled(context)
        StatusLine("Notification reader: ${if (listenerEnabled) "enabled" else "not enabled"}")
        TextButton(onClick = { viewModel.openNotificationListenerSettings(context) }) {
            Text("Notification listener settings")
        }

        Section("About")
        Text("PEGASUS AI 1.0.0 — Think. Speak. Command. Execute.", color = GoldenYellow)
        StatusLine("All sensitive actions require your confirmation. No permission is ever bypassed.")
    }
}

@Composable
private fun Section(title: String) {
    Text(title, color = GoldenYellow,
        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
    if (!enabled) StatusLine("No biometric hardware enrolled on this device.")
}

@Composable
private fun PermissionRow(context: android.content.Context, permission: String, label: String, onRequest: (Boolean) -> Unit) {
    val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("$label: ${if (granted) "granted" else "not granted"}", modifier = Modifier.weight(1f))
        if (!granted) {
            TextButton(onClick = { onRequest(false) }) { Text("Grant") }
        }
    }
}
