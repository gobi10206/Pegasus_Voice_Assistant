package com.pegasus.ai.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pegasus.ai.device.DeviceActions
import com.pegasus.ai.ui.components.ScreenHeader
import com.pegasus.ai.ui.components.StatusLine

/** Smart automation: alarms, timers, volume, clipboard, sharing and message preparation. */
@Composable
fun AutomationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var alarmTime by remember { mutableStateOf("07:00") }
    var alarmMessage by remember { mutableStateOf("Pegasus alarm") }
    var timerMinutes by remember { mutableStateOf("5") }
    var shareText by remember { mutableStateOf("") }
    var waText by remember { mutableStateOf("") }
    var clipboard by remember { mutableStateOf(DeviceActions.readClipboard(context)) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        ScreenHeader("Automation Center", onBack)

        SectionTitle("Alarm")
        OutlinedTextField(value = alarmTime, onValueChange = { alarmTime = it }, label = { Text("Time HH:MM") },
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = alarmMessage, onValueChange = { alarmMessage = it }, label = { Text("Label") },
            modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val parts = alarmTime.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 7
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
            DeviceActions.setAlarm(context, alarmMessage, hour, minute)
        }) { Text("Set alarm (system dialog)") }

        SectionTitle("Timer")
        OutlinedTextField(value = timerMinutes, onValueChange = { timerMinutes = it },
            label = { Text("Minutes") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { DeviceActions.setTimer(context, timerMinutes.toIntOrNull() ?: 5) }) {
            Text("Start timer")
        }

        SectionTitle("Volume")
        Row {
            TextButton(onClick = { DeviceActions.adjustVolume(context, android.media.AudioManager.ADJUST_RAISE) }) {
                Text("Volume up")
            }
            TextButton(onClick = { DeviceActions.adjustVolume(context, android.media.AudioManager.ADJUST_LOWER) }) {
                Text("Volume down")
            }
        }

        SectionTitle("Clipboard")
        Text("Current clipboard: ${clipboard.ifBlank { "(empty)" }}")
        TextButton(onClick = { clipboard = DeviceActions.readClipboard(context) }) { Text("Refresh clipboard") }

        SectionTitle("Share text")
        OutlinedTextField(value = shareText, onValueChange = { shareText = it },
            label = { Text("Text to share") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { DeviceActions.shareText(context, shareText) }, enabled = shareText.isNotBlank()) {
            Text("Share via…")
        }

        SectionTitle("WhatsApp message")
        OutlinedTextField(value = waText, onValueChange = { waText = it },
            label = { Text("Message to prepare") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { DeviceActions.prepareWhatsAppMessage(context, waText) }, enabled = waText.isNotBlank()) {
            Text("Copy & open WhatsApp")
        }
        StatusLine("WhatsApp opens with the message on your clipboard — you review and send it yourself.")
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = com.pegasus.ai.ui.theme.GoldenYellow,
        style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
}
