package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pegasus.ai.device.DeviceActions
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine

/** Application control center — launches apps and system panels through official intents. */
@Composable
fun AppControlScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val apps = listOf(
        "WhatsApp" to "com.whatsapp",
        "Chrome" to "com.android.chrome",
        "YouTube" to "com.google.android.youtube",
        "Maps" to "com.google.android.apps.maps",
        "Gmail" to "com.google.android.gm",
        "Phone" to "com.android.dialer",
        "Messages" to "com.google.android.apps.messaging",
        "Play Store" to "com.android.vending",
        "Settings" to "com.android.settings",
    )

    androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        ScreenHeader("App Control Center", onBack)
        StatusLine("Apps open only if installed. Missing apps show an error instead of doing nothing.")
        AppGrid(apps) { packageName ->
            runCatching { DeviceActions.openApp(context, packageName) }
                .onFailure { DeviceActions.openBrowser(context, "https://play.google.com/store") }
        }
        StatusLine("System panels")
        AppGrid(listOf(
            "Camera" to "camera",
            "Wi-Fi" to "wifi",
            "Bluetooth" to "bluetooth",
            "Display" to "display",
            "Sound" to "sound",
            "This app's settings" to "self",
        )) { action ->
            when (action) {
                "camera" -> DeviceActions.launchCamera(context)
                "wifi" -> DeviceActions.openWifiSettings(context)
                "bluetooth" -> DeviceActions.openBluetoothSettings(context)
                "display" -> DeviceActions.openDisplaySettings(context)
                "sound" -> DeviceActions.openSoundSettings(context)
                else -> DeviceActions.openAppSettings(context)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppGrid(items: List<Pair<String, String>>, onAction: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (label, value) ->
            FilledTonalButton(onClick = { onAction(value) }) { Text(label) }
        }
    }
}
